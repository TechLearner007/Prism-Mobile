// Prism Mobile integration layer. Upstream engine is retained under the MIT license.
use jni::{JNIEnv, objects::{JClass, JString}, sys::jstring};
use prism_engine::{DownloadHandle, DownloadRequest, Engine, EngineConfig, EngineError, ResumeState, Url, ExpectedChecksum, ChecksumAlgo};
use serde::{Deserialize, Serialize};
use serde_json::{Value, json};
use std::{collections::HashMap, fs, io::Write, path::PathBuf, sync::{Mutex, OnceLock}, time::Duration};
use tokio::runtime::Runtime;
use uuid::Uuid;

#[derive(Clone, Serialize, Deserialize)]
struct Record {
    id: String, req: DownloadRequest, status: String, name: String, downloaded: u64,
    total: Option<u64>, resume: Option<ResumeState>, path: Option<PathBuf>, error: Option<String>,
    added: u64, #[serde(default)] uri: Option<String>, #[serde(default)] category: String,
}
struct State {
    records: Vec<Record>, active: HashMap<String, DownloadHandle>,
    speeds: HashMap<String, Vec<u64>>, db: PathBuf, downloads: PathBuf, concurrency: usize,
}
static STATE: OnceLock<Mutex<State>> = OnceLock::new();
static RT: OnceLock<Runtime> = OnceLock::new();
static ENGINE: OnceLock<Engine> = OnceLock::new();
fn rt() -> &'static Runtime { RT.get_or_init(|| tokio::runtime::Builder::new_multi_thread().worker_threads(4).enable_all().build().unwrap()) }
fn engine() -> &'static Engine { ENGINE.get_or_init(|| Engine::new(EngineConfig { memory_budget: 32*1024*1024, ..Default::default() })) }
fn state() -> &'static Mutex<State> { STATE.get().expect("initialized") }
fn save(s: &State) -> Result<(), String> {
    let tmp = s.db.with_extension("tmp");
    let mut f=fs::File::create(&tmp).map_err(|e|e.to_string())?;
    serde_json::to_writer(&mut f, &s.records).map_err(|e|e.to_string())?;
    f.flush().and_then(|_| f.sync_all()).map_err(|e|e.to_string())?;
    fs::rename(&tmp,&s.db).map_err(|e|e.to_string())?;
    if let Some(parent)=s.db.parent() { let _=fs::File::open(parent).and_then(|d|d.sync_all()); }
    Ok(())
}
fn init(base: String, downloads: String) -> Result<Value,String> {
    if STATE.get().is_some() { return Ok(json!({"ok":true})); }
    let db=PathBuf::from(base).join("prism-mobile.json");
    let downloads=PathBuf::from(downloads);
    fs::create_dir_all(&downloads).map_err(|e|e.to_string())?;
    let mut records:Vec<Record>=match fs::read(&db) {
        Ok(b)=>serde_json::from_slice(&b).map_err(|e| format!("History could not be read: {e}"))?,
        Err(e) if e.kind()==std::io::ErrorKind::NotFound => vec![],
        Err(e)=>return Err(e.to_string())
    };
    for r in &mut records {
        if matches!(r.status.as_str(),"queued"|"downloading"|"probing"|"pausing"|"finalizing") {
            r.status="paused".into();
            r.downloaded=r.resume.as_ref().map(|r|r.downloaded()).unwrap_or(0);
        }
    }
    let s=State{records,active:HashMap::new(),speeds:HashMap::new(),db,downloads,concurrency:2};
    save(&s)?; let _=STATE.set(Mutex::new(s)); let _=rt(); Ok(json!({"ok":true}))
}
fn filename(u:&Url)->String {
    u.path_segments().and_then(|mut s|s.next_back()).filter(|s|!s.is_empty()).unwrap_or("download").to_owned()
}
fn valid_url(t:&str)->Result<Url,String> {
    let u=Url::parse(t.trim()).map_err(|_|"Enter a valid direct download URL".to_owned())?;
    if !matches!(u.scheme(),"http"|"https"|"ftp"|"ftps") || u.host_str().is_none() {return Err("Use a direct HTTP, HTTPS, FTP or FTPS address".into());}
    Ok(u)
}
fn category(n:&str)->String {
    match n.rsplit('.').next().unwrap_or("").to_ascii_lowercase().as_str() {
        "mp4"|"mkv"|"mov"|"webm"|"avi"=>"video",
        "mp3"|"m4a"|"flac"|"wav"|"ogg"=>"music",
        "zip"|"rar"|"7z"|"tar"|"gz"=>"compressed",
        "apk"|"exe"|"msi"|"dmg"|"deb"=>"programs",
        "pdf"|"doc"|"docx"|"txt"|"csv"|"xlsx"=>"documents",
        "jpg"|"jpeg"|"png"|"webp"|"gif"=>"images",
        _=>"other"
    }.into()
}
fn pump() {
    let mut s=state().lock().unwrap();
    while s.active.len()<s.concurrency {
        let Some(i)=s.records.iter().position(|r|r.status=="queued") else {break};
        let r=&mut s.records[i];r.status="probing".into();r.error=None;
        let id=r.id.clone(); let req=r.req.clone(); let resume=r.resume.clone();
        let handle={let _g=rt().enter();engine().start(req,resume,vec![])};
        s.active.insert(id.clone(),handle.clone()); let _=save(&s);
        rt().spawn(async move { monitor(id,handle).await; });
    }
}
async fn monitor(id:String,h:DownloadHandle) {
    let mut interval=tokio::time::interval(Duration::from_secs(1));
    let mut ticks=0;
    loop {
        tokio::select! {
            res=h.wait()=>{
                let mut s=state().lock().unwrap();
                if let Some(r)=s.records.iter_mut().find(|r|r.id==id) {
                    let snap=h.snapshot();
                    r.downloaded=snap.downloaded;r.total=snap.total;
                    if let Some(n)=snap.file_name {r.name=n;}
                    r.category=category(&r.name);
                    r.resume=h.resume_state();
                    match res {
                        Ok(done)=>{r.status="completed".into();r.name=done.path.file_name().unwrap_or_default().to_string_lossy().into_owned();r.path=Some(done.path);r.downloaded=done.size;r.total=Some(done.size);r.resume=None;r.error=done.warning;},
                        Err(EngineError::Paused)=>{r.status="paused".into();r.error=None;},
                        Err(EngineError::Cancelled)=>{r.status="cancelled".into();r.resume=None;r.error=None;r.downloaded=0;},
                        Err(e)=>{r.status="failed".into();r.error=Some(e.user_message().to_string());}
                    }
                }
                s.active.remove(&id);let _=save(&s);drop(s);pump();break;
            }
            _=interval.tick()=>{
                ticks+=1;
                let snap=h.snapshot();
                let checkpoint=if ticks%3==0 { h.checkpoint().await } else {None};
                let mut s=state().lock().unwrap();
                let v=s.speeds.entry(id.clone()).or_default();v.push(snap.speed);if v.len()>60 {v.remove(0);}
                if let Some(r)=s.records.iter_mut().find(|r|r.id==id) {
                    r.downloaded=snap.downloaded;r.total=snap.total;
                    if let Some(n)=snap.file_name {r.name=n;r.category=category(&r.name);}
                    if let Some(c)=checkpoint {r.resume=Some(c);}
                    if r.status!="pausing" {r.status=serde_json::to_value(snap.state).unwrap().as_str().unwrap_or("downloading").into();}
                }
                if ticks%3==0 {let _=save(&s);}
            }
        }
    }
}
fn list() -> Value {
    let s=state().lock().unwrap();
    let jobs:Vec<Value>=s.records.iter().rev().map(|r|{
        let snap=s.active.get(&r.id).map(|h|h.snapshot());
        let status=if r.status=="pausing" {"pausing".to_owned()} else if let Some(p)=&snap {serde_json::to_value(p.state).unwrap().as_str().unwrap_or("downloading").to_owned()} else {r.status.clone()};
        json!({"id":r.id,"name":r.name,"url":r.req.url.as_str(),"status":status,
            "downloaded":snap.as_ref().map(|p|p.downloaded).unwrap_or(r.downloaded),
            "total":snap.as_ref().and_then(|p|p.total).or(r.total),"speed":snap.as_ref().map(|p|p.speed).unwrap_or(0),
            "connections":snap.as_ref().map(|p|p.active_connections).unwrap_or(0),"target":r.req.connections,
            "eta":snap.as_ref().and_then(|p|p.eta).map(|d|d.as_secs()),"segments":snap.as_ref().map(|p|serde_json::to_value(&p.segments).unwrap()).unwrap_or_else(|| json!([])),
            "history":s.speeds.get(&r.id),"resumable":snap.as_ref().map(|p|p.resumable).unwrap_or_else(||r.resume.as_ref().is_some_and(|x|x.resumable)),
            "error":r.error,"path":r.path,"uri":r.uri,"added":r.added,"category":r.category,"limit":r.req.speed_limit})
    }).collect();
    json!({"ok":true,"jobs":jobs,"active":s.active.len(),"queued":s.records.iter().filter(|r|r.status=="queued").count(),"concurrency":s.concurrency})
}
fn command(v:Value)->Result<Value,String>{
    if STATE.get().is_none(){return Err("Download engine is not initialized".into());}
    let op=v["op"].as_str().unwrap_or("");
    if op=="list" {return Ok(list())}
    if op=="add" {
        let u=valid_url(v["url"].as_str().unwrap_or(""))?; let id=Uuid::new_v4().to_string();
        let mut s=state().lock().unwrap();
        let dir=s.downloads.join(&id);
        let mut req=DownloadRequest::new(u.clone(),dir);
        req.connections=v["connections"].as_u64().unwrap_or(8).clamp(1,32) as u8;
        req.speed_limit=v["limit"].as_u64().unwrap_or(0);
        if let Some(n)=v["name"].as_str().filter(|x|!x.trim().is_empty()) {
            if n.contains('/')||n.contains('\\')||n=="."||n==".." {return Err("Use a file name, not a path".into());}
            req.destination.file_name=Some(n.trim().to_owned());
        }
        if let Some(hash)=v["sha256"].as_str().filter(|x|!x.is_empty()) {
            if hash.len()!=64||!hash.bytes().all(|x|x.is_ascii_hexdigit()){return Err("SHA-256 must contain 64 hexadecimal characters".into())}
            req.checksum=Some(ExpectedChecksum{algo:ChecksumAlgo::Sha256,hex:hash.to_owned()});
        }
        let name=req.destination.file_name.clone().unwrap_or_else(||filename(&u));
        let added=std::time::SystemTime::now().duration_since(std::time::UNIX_EPOCH).unwrap_or_default().as_secs();
        s.records.push(Record {id:id.clone(),req,status:"queued".into(),category:category(&name),name,downloaded:0,total:None,resume:None,path:None,error:None,added,uri:None});
        save(&s)?;drop(s);pump();return Ok(json!({"ok":true,"id":id}));
    }
    let mut s=state().lock().unwrap();
    if op=="concurrency" {s.concurrency=v["value"].as_u64().unwrap_or(2).clamp(1,8) as usize;drop(s);pump();return Ok(json!({"ok":true}))}
    if op=="pauseAll" {
        for h in s.active.values(){h.request_pause();}
        for r in &mut s.records {if r.status=="queued"{r.status="paused".into();}else if matches!(r.status.as_str(),"probing"|"downloading"|"finalizing"){r.status="pausing".into();}}
        save(&s)?; return Ok(json!({"ok":true}));
    }
    let id=v["id"].as_str().unwrap_or("");
    let i=s.records.iter().position(|r|r.id==id).ok_or("Unknown download")?;
    let handle=s.active.get(id).cloned();
    match op {
        "pause"=>{if let Some(h)=handle {h.request_pause();s.records[i].status="pausing".into();}else if s.records[i].status=="queued"{s.records[i].status="paused".into();}},
        "resume"=>{if handle.is_none() && matches!(s.records[i].status.as_str(),"paused"|"failed"|"cancelled"){s.records[i].status="queued".into();s.records[i].error=None;}},
        "cancel"=>{if let Some(h)=handle{h.cancel(true);}else if s.records[i].status!="completed"{let _=fs::remove_dir_all(&s.records[i].req.destination.dir);s.records[i].status="cancelled".into();s.records[i].resume=None;s.records[i].downloaded=0;}},
        "remove"=>{if handle.is_some(){return Err("Pause or cancel this download before removing it".into())} let r=s.records.remove(i);let _=fs::remove_dir_all(r.req.destination.dir);s.speeds.remove(id);},
        "limit"=>{let value=v["value"].as_u64().unwrap_or(0);if let Some(h)=handle{h.set_speed_limit(value);}s.records[i].req.speed_limit=value;},
        "connections"=>{let value=v["value"].as_u64().unwrap_or(8).clamp(1,32) as u8;if let Some(h)=handle{h.set_connections(value);}s.records[i].req.connections=value;},
        "published"=>{if s.records[i].status!="completed" {return Err("File is not completed".into())}s.records[i].uri=v["uri"].as_str().map(str::to_owned);},
        "restart"=>{if handle.is_some(){return Err("Stop the active download first".into())} if s.records[i].status=="completed"{return Err("Completed download cannot be restarted here".into())}let _=fs::remove_dir_all(&s.records[i].req.destination.dir);s.records[i].resume=None;s.records[i].downloaded=0;s.records[i].status="queued".into();s.records[i].error=None;},
        _=>return Err("Unsupported command".into())
    }
    save(&s)?;drop(s);pump();Ok(json!({"ok":true}))
}
fn result(env:&mut JNIEnv, data:Result<Value,String>)->jstring {
    let v=data.unwrap_or_else(|error|json!({"ok":false,"error":error}));
    env.new_string(v.to_string()).map(|v|v.into_raw()).unwrap_or(std::ptr::null_mut())
}
#[unsafe(no_mangle)]
pub extern "system" fn Java_dev_prism_mobile_NativeEngine_init(mut env:JNIEnv,_:JClass,a:JString,b:JString)->jstring {
    let aa=env.get_string(&a).map(|s|s.into());let bb=env.get_string(&b).map(|s|s.into());
    let v=match (aa,bb){(Ok(a),Ok(b))=>init(a,b),_=>Err("Invalid storage path".into())};result(&mut env,v)
}
#[unsafe(no_mangle)]
pub extern "system" fn Java_dev_prism_mobile_NativeEngine_command(mut env:JNIEnv,_:JClass,arg:JString)->jstring {
    let v=(||{let val:String=env.get_string(&arg).map_err(|e|e.to_string())?.into();let parsed=serde_json::from_str(&val).map_err(|e|e.to_string())?;command(parsed)})();result(&mut env,v)
}

#[cfg(test)]
mod tests {
    use super::*;
    use std::net::{TcpListener, TcpStream};
    use std::io::{BufRead, BufReader};
    use std::sync::Arc;
    fn serve(mut stream:TcpStream, data:Arc<Vec<u8>>) {
        let mut request=BufReader::new(stream.try_clone().unwrap());let mut line=String::new();
        if request.read_line(&mut line).is_err(){return}
        let mut bounds=None;
        loop {let mut h=String::new();if request.read_line(&mut h).unwrap_or(0)==0||h.trim().is_empty(){break}
            if let Some(v)=h.to_ascii_lowercase().strip_prefix("range: bytes="){
                let (a,b)=v.trim().split_once('-').unwrap_or(("0",""));
                let start=a.parse::<usize>().unwrap_or(0);let end=b.parse::<usize>().unwrap_or(data.len()-1).min(data.len()-1);bounds=Some((start,end));
            }
        }
        let (a,b)=bounds.unwrap_or((0,data.len()-1));
        if a>b||b>=data.len(){let _=stream.write_all(b"HTTP/1.1 416 Range Not Satisfiable\r\nContent-Length: 0\r\nConnection: close\r\n\r\n");return}
        let code=if bounds.is_some(){"206 Partial Content"}else{"200 OK"};
        let range=if bounds.is_some(){format!("Content-Range: bytes {a}-{b}/{}\r\n",data.len())}else{String::new()};
        let header=format!("HTTP/1.1 {code}\r\n{range}Content-Length: {}\r\nContent-Type: application/octet-stream\r\nAccept-Ranges: bytes\r\nETag: \"prism-mobile-test-v1\"\r\nConnection: close\r\n\r\n",b-a+1);
        if stream.write_all(header.as_bytes()).is_err(){return}
        if line.starts_with("HEAD"){return}
        for chunk in data[a..=b].chunks(16*1024){if stream.write_all(chunk).is_err(){break}std::thread::sleep(Duration::from_millis(4));}
    }
    fn wait_for(id:&str,condition:impl Fn(&Value)->bool)->Value{
        for _ in 0..500 {let l=list();if let Some(r)=l["jobs"].as_array().unwrap().iter().find(|r|r["id"]==id) {
            if condition(r){return r.clone()}
            if r["status"]=="failed"{panic!("Transfer failed: {}",r["error"])}
        }std::thread::sleep(Duration::from_millis(50));}
        panic!("Timed out: {}",list());
    }
    #[test]
    fn range_download_pause_resume_integrity(){
        let root=std::env::temp_dir().join(format!("prism-mobile-test-{}",Uuid::new_v4()));
        fs::create_dir_all(&root).unwrap();
        init(root.to_string_lossy().into_owned(),root.join("transfers").to_string_lossy().into_owned()).unwrap();
        let data=Arc::new((0..12*1024*1024).map(|i|(i%251) as u8).collect::<Vec<_>>());
        let listener=TcpListener::bind("127.0.0.1:0").unwrap();let addr=listener.local_addr().unwrap();
        let serve_data=data.clone();
        std::thread::spawn(move||{for stream in listener.incoming().flatten(){let d=serve_data.clone();std::thread::spawn(move||serve(stream,d));}});
        let added=command(json!({"op":"add","url":format!("http://{addr}/file.bin"),"connections":4,"limit":1048576})).unwrap();let id=added["id"].as_str().unwrap();
        let before=wait_for(id,|r|r["downloaded"].as_u64().unwrap_or(0)>256*1024&&r["status"]=="downloading");
        assert!(before["resumable"].as_bool().unwrap_or(false));
        command(json!({"op":"pause","id":id})).unwrap();
        let paused=wait_for(id,|r|r["status"]=="paused");assert!(paused["downloaded"].as_u64().unwrap_or(0)>0);
        command(json!({"op":"limit","id":id,"value":0})).unwrap();command(json!({"op":"resume","id":id})).unwrap();
        let finished=wait_for(id,|r|r["status"]=="completed");
        let path=finished["path"].as_str().unwrap();
        assert_eq!(fs::read(path).unwrap(),*data);
        let persisted:Vec<Record>=serde_json::from_slice(&fs::read(root.join("prism-mobile.json")).unwrap()).unwrap();
        assert_eq!(persisted[0].status,"completed");
        let _=fs::remove_dir_all(&root);
    }
}

package dev.prism.mobile;

import android.content.Context;
import android.net.Uri;
import android.util.AtomicFile;
import org.json.*;
import org.libtorrent4j.*;
import org.libtorrent4j.alerts.*;
import org.libtorrent4j.swig.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** An independent, lazy libtorrent session. Existing HTTP/FTP JNI is untouched.
 * All persistent input, resume data and partial files stay beneath the app's own directories. */
final class TorrentEngine {
    private static final int MAX_META=8*1024*1024;
    private static volatile TorrentEngine instance;
    static synchronized TorrentEngine get(Context c){if(instance==null)instance=new TorrentEngine(c.getApplicationContext());return instance;}
    static TorrentEngine current(){return instance;}
    static boolean magnet(String s){return s!=null&&s.length()<=32768&&s.regionMatches(true,0,"magnet:?",0,8);}
    static boolean imported(String s){return s!=null&&s.matches("torrent-file:[a-f0-9-]{36}");}
    static boolean id(String s){return s!=null&&s.matches("torrent-[a-f0-9-]{36}");}
    private final Context context;
    private final File root,imports;
    private final AtomicFile state;
    private final LinkedHashMap<String,JSONObject> jobs=new LinkedHashMap<>();
    private final Map<String,TorrentHandle> handles=new HashMap<>();
    private final Map<String,String> byHash=new HashMap<>();
    private final Set<String> finalizing=new HashSet<>(),metadataValidated=new HashSet<>();
    private final Map<String,Long> startedAt=new HashMap<>();
    private SessionManager session;
    private int concurrency=2;
    private long lastSave=0,lastTick=0;
    private TorrentEngine(Context c){
        context=c;
        File ext=c.getExternalFilesDir("torrents");root=ext==null?new File(c.getFilesDir(),"torrents"):ext;
        imports=new File(c.getFilesDir(),"torrent-imports");root.mkdirs();imports.mkdirs();
        state=new AtomicFile(new File(c.getFilesDir(),"spectradown-torrents.json"));
        try(InputStream in=state.openRead()){
            JSONArray arr=new JSONArray(new String(read(in,32*1024*1024),StandardCharsets.UTF_8));
            for(int n=0;n<arr.length();n++){
                JSONObject j=arr.getJSONObject(n);String id=j.optString("id");
                if(!id(id))continue;
                if(isActive(j)||"queued".equals(j.optString("status")))j.put("status","paused").put("speed",0).put("connections",0).put("eta",JSONObject.NULL);
                jobs.put(id,j);
            }
        }catch(FileNotFoundException ignored){}catch(Exception e){android.util.Log.e("SpectraTorrent","Torrent history could not be read",e);}
    }
    private static byte[] read(InputStream in,int max)throws IOException{
        if(in==null)throw new IOException("Cannot open torrent file");
        ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[65536];int n;
        while((n=in.read(b))!=-1){if(out.size()+n>max)throw new IOException("Torrent metadata is too large");out.write(b,0,n);}return out.toByteArray();
    }
    private static byte[] read(File file,int max)throws IOException{try(InputStream in=new FileInputStream(file)){return read(in,max);}}
    private static void atomic(File file,byte[] bytes)throws IOException{
        AtomicFile a=new AtomicFile(file);FileOutputStream out=a.startWrite();try{out.write(bytes);a.finishWrite(out);}catch(IOException e){a.failWrite(out);throw e;}
    }
    private void save() throws IOException {
        JSONArray a=new JSONArray();for(JSONObject j:jobs.values())a.put(j);
        FileOutputStream out=state.startWrite();try{out.write(a.toString().getBytes(StandardCharsets.UTF_8));state.finishWrite(out);}catch(IOException e){state.failWrite(out);throw e;}
    }
    private void saveQuiet(){try{save();}catch(Exception e){android.util.Log.e("SpectraTorrent","Could not save torrent state",e);}}
    private static JSONObject good(){try{return new JSONObject().put("ok",true);}catch(Exception ignored){return new JSONObject();}}
    private static String msg(Throwable e){String m=e.getMessage();return m==null?e.getClass().getSimpleName():m;}
    private File dir(String id){return new File(root,id);}
    private File data(String id){return new File(dir(id),"data");}
    private File resumeFile(String id){return new File(dir(id),"resume.dat");}
    private static String safeName(String s){s=s==null?"Torrent":s.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]","_").trim();if(s.isEmpty()||s.equals(".")||s.equals(".."))s="Torrent";return s.length()>120?s.substring(0,120):s;}
    String importDocument(Uri uri)throws Exception{
        // ACTION_OPEN_DOCUMENT grants a scoped URI; copy now rather than retain access indefinitely.
        String token=UUID.randomUUID().toString();File f=new File(imports,token+".torrent");
        byte[] bytes;try(InputStream in=context.getContentResolver().openInputStream(uri)){bytes=read(in,MAX_META);}
        TorrentInfo ti=new TorrentInfo(bytes);if(!ti.isValid())throw new IOException("Invalid torrent file");
        validate(ti,new File(root,"validation"));
        atomic(f,bytes);return "torrent-file:"+token;
    }
    JSONObject review(String source){
        try{
            if(!imported(source))throw new IOException("Invalid torrent selection");
            File f=new File(imports,source.substring(13)+".torrent");
            TorrentInfo ti=new TorrentInfo(read(f,MAX_META));return good().put("name",safeName(ti.name())).put("total",ti.totalSize()).put("files",ti.numFiles());
        }catch(Throwable e){return NativeEngine.error(msg(e));}
    }
    private void startSession(){
        if(session!=null&&session.isRunning()){session.resume();return;}
        SettingsPack p=new SettingsPack().connectionsLimit(100).activeDownloads(8).activeLimit(8).activeSeeds(0);
        p.setEnableDht(true);p.setEnableLsd(false);p.setMaxMetadataSize(MAX_META);
        p.setBoolean(settings_pack.bool_types.enable_upnp.swigValue(),false);
        p.setBoolean(settings_pack.bool_types.enable_natpmp.swigValue(),false);
        p.setBoolean(settings_pack.bool_types.validate_https_trackers.swigValue(),true);
        p.setBoolean(settings_pack.bool_types.ssrf_mitigation.swigValue(),true);
        p.listenInterfaces("0.0.0.0:0,[::]:0");
        session=new SessionManager(false);
        session.addListener(new AlertListener(){
            public int[] types(){return new int[]{AlertType.SAVE_RESUME_DATA.swig(),AlertType.SAVE_RESUME_DATA_FAILED.swig(),AlertType.TORRENT_ERROR.swig()};}
            public void alert(Alert<?> alert){onAlert(alert);}
        });
        session.start(new SessionParams(p));
    }
    private synchronized void onAlert(Alert<?> alert){
        try{
            TorrentHandle h=((TorrentAlert<?>)alert).handle();if(h==null||!h.isValid())return;
            String id=byHash.get(h.infoHash().toHex());JSONObject j=jobs.get(id);if(j==null||!handles.containsKey(id))return;
            if(alert instanceof SaveResumeDataAlert){
                SaveResumeDataAlert a=(SaveResumeDataAlert)alert;
                atomic(resumeFile(id),AddTorrentParams.writeResumeDataBuf(a.params()));
                if(finalizing.remove(id)){
                    h.pause();session.remove(h);handles.remove(id);byHash.values().remove(id);metadataValidated.remove(id);startedAt.remove(id);
                    j.put("status","completed").put("downloaded",j.optLong("total")).put("speed",0).put("connections",0).put("eta",0);
                    saveQuiet();schedule();
                }
            }else if(alert.type()==AlertType.SAVE_RESUME_DATA_FAILED&&finalizing.remove(id)){
                fail(id,"Could not flush torrent data; resume to retry");
            }else if(alert instanceof TorrentErrorAlert){fail(id,((TorrentErrorAlert)alert).error().getMessage());}
        }catch(Throwable e){android.util.Log.e("SpectraTorrent","Torrent alert processing failed",e);}
    }
    /** Reject unsafe paths or symlink torrents; libtorrent also sanitizes file paths. */
    static JSONArray validate(TorrentInfo ti,File base)throws Exception{
        if(!ti.isValid()||ti.numFiles()<1||ti.numFiles()>10000)throw new IOException("Invalid or excessively large torrent file list");
        FileStorage files=ti.files();String root=base.getCanonicalPath()+File.separator;JSONArray out=new JSONArray();Set<String> names=new HashSet<>();
        for(int n=0;n<files.numFiles();n++){
            if(files.padFileAt(n))continue;
            String path=files.filePath(n);
            if(files.fileAbsolutePath(n)||files.fileFlags(n).and_(FileStorage.FLAG_SYMLINK).non_zero()||path.isEmpty()||path.contains("\\")||path.contains("\u0000")||path.startsWith("/")||path.length()>2048)throw new IOException("Unsafe torrent file path");
            for(String part:path.split("/",-1)){if(part.isEmpty()||part.equals(".")||part.equals("..")||part.length()>255)throw new IOException("Unsafe torrent folder name");}
            File file=new File(base,path);if(!file.getCanonicalPath().startsWith(root)||!names.add(path))throw new IOException("Invalid duplicate or unsafe torrent path");
            out.put(new JSONObject().put("path",path).put("size",files.fileSize(n)).put("uri",JSONObject.NULL));
        }
        if(out.length()==0)throw new IOException("Torrent contains no downloadable files");return out;
    }
    synchronized JSONObject add(JSONObject request){
        String source=request.optString("url"),id="torrent-"+UUID.randomUUID();
        try{
            if(!StorageAccess.info(context).optBoolean("ready"))throw new IOException("Choose a writable download folder first");
            if(!magnet(source)&&!imported(source))throw new IOException("Use a magnet link or select a .torrent file");
            String hash,name;long total=0;JSONArray files=new JSONArray();
            File local=null;
            if(imported(source)){
                local=new File(imports,source.substring(13)+".torrent");
                TorrentInfo ti=new TorrentInfo(read(local,MAX_META));files=validate(ti,data(id));hash=ti.infoHashes().getBest().toHex();name=safeName(ti.name());total=ti.totalSize();
            }else{
                AddTorrentParams p=AddTorrentParams.parseMagnetUri(source);
                hash=p.getInfoHashes().getBest().toHex();if(p.getInfoHashes().getBest().isAllZeros())throw new IOException("Magnet link has no valid info hash");
                name=safeName(p.getName().isEmpty()?"Magnet "+hash.substring(0,12):p.getName());
            }
            for(JSONObject j:jobs.values())if(hash.equals(j.optString("infoHash")))throw new IOException("This torrent is already in Downloads");
            if(!data(id).mkdirs())throw new IOException("Could not create private staging folder");
            if(local!=null)atomic(new File(dir(id),"source.torrent"),read(local,MAX_META));
            JSONObject j=new JSONObject().put("id",id).put("name",name).put("url",local==null?source:"Local .torrent file").put("torrent",true).put("infoHash",hash)
                .put("category","torrent").put("status","queued").put("downloaded",0).put("total",total>0?total:JSONObject.NULL)
                .put("speed",0).put("eta",JSONObject.NULL).put("connections",0).put("target",Math.max(8,Math.min(100,request.optInt("connections",40))))
                .put("limit",Math.max(0,request.optInt("limit"))).put("seeds",0).put("uploadSpeed",0)
                .put("segments",new JSONArray()).put("history",new JSONArray()).put("resumable",true).put("error",JSONObject.NULL).put("path",JSONObject.NULL).put("uri",JSONObject.NULL).put("files",files);
            jobs.put(id,j);save();if(local!=null)local.delete();schedule();return good().put("id",id);
        }catch(Throwable e){if(!jobs.containsKey(id))clear(dir(id));return NativeEngine.error("Torrent: "+msg(e));}
    }
    private void launch(String id,JSONObject j)throws Exception{
        startSession();
        TorrentHandle existing=handles.get(id);
        if(existing!=null&&existing.isValid()){
            existing.unsetFlags(TorrentFlags.AUTO_MANAGED);existing.resume();j.put("status","probing").put("error",JSONObject.NULL);saveQuiet();return;
        }
        AddTorrentParams p=null;File resume=resumeFile(id),source=new File(dir(id),"source.torrent");
        if(resume.isFile()){
            try{
                error_code ec=new error_code();add_torrent_params raw=libtorrent.read_resume_data_ex(Vectors.bytes2byte_vector(read(resume,MAX_META*3)),ec);
                if(ec.value()==0){AddTorrentParams candidate=new AddTorrentParams(raw);if(candidate.getInfoHashes().getBest().toHex().equals(j.optString("infoHash")))p=candidate;}
            }catch(Throwable ignored){}
        }
        if(p==null){if(source.isFile()){p=new AddTorrentParams();p.setTorrentInfo(new TorrentInfo(read(source,MAX_META)));}else p=AddTorrentParams.parseMagnetUri(j.getString("url"));}
        TorrentInfo ti=p.getTorrentInfo();
        if(ti!=null&&ti.isValid()){
            j.put("files",validate(ti,data(id))).put("name",safeName(ti.name())).put("total",ti.totalSize());
            p.filePriorities(Priority.array(Priority.DEFAULT,ti.numFiles()));metadataValidated.add(id);
        }
        p.setSavePath(data(id).getAbsolutePath());p.setMaxConnections(j.optInt("target",40));p.setDownloadLimit(j.optInt("limit"));p.setUploadLimit(256*1024);
        torrent_flags_t flags=p.getFlags().and_(TorrentFlags.PAUSED.inv()).and_(TorrentFlags.AUTO_MANAGED.inv()).or_(TorrentFlags.DUPLICATE_IS_ERROR);
        if(!metadataValidated.contains(id))flags=flags.or_(TorrentFlags.DEFAULT_DONT_DOWNLOAD);
        else flags=flags.and_(TorrentFlags.DEFAULT_DONT_DOWNLOAD.inv());
        p.setFlags(flags);
        error_code ec=new error_code();TorrentHandle h=new TorrentHandle(session.swig().add_torrent(p.swig(),ec));
        if(ec.value()!=0||!h.isValid())throw new IOException("Unable to start torrent: "+ec.message());
        handles.put(id,h);byHash.put(h.infoHash().toHex(),id);startedAt.put(id,System.currentTimeMillis());h.resume();
        j.put("status","probing").put("error",JSONObject.NULL);saveQuiet();
    }
    private void schedule(){
        int running=0;for(JSONObject j:jobs.values())if(isActive(j))running++;
        for(Map.Entry<String,JSONObject> e:jobs.entrySet()){
            if(running>=concurrency)break;
            if(!"queued".equals(e.getValue().optString("status")))continue;
            try{launch(e.getKey(),e.getValue());running++;}
            catch(Throwable x){fail(e.getKey(),"Torrent engine: "+msg(x));}
        }
        if(running==0&&session!=null&&session.isRunning())session.pause();
    }
    private static boolean isActive(JSONObject j){return Arrays.asList("downloading","probing","finalizing","pausing").contains(j.optString("status"));}
    private void fail(String id,String reason){
        JSONObject j=jobs.get(id);if(j==null)return;
        try{TorrentHandle h=handles.get(id);if(h!=null&&h.isValid()){h.pause();h.saveResumeData(TorrentHandle.SAVE_INFO_DICT.or_(TorrentHandle.FLUSH_DISK_CACHE));}
            finalizing.remove(id);j.put("status","failed").put("error",reason).put("speed",0).put("connections",0).put("eta",JSONObject.NULL);
        }catch(Throwable ignored){}saveQuiet();
    }
    synchronized void tick(){
        long now=System.currentTimeMillis();if(now-lastTick<800)return;lastTick=now;
        boolean changed=false;
        for(String id:new ArrayList<>(handles.keySet())){
            JSONObject j=jobs.get(id);TorrentHandle h=handles.get(id);
            if(j==null||h==null||!isActive(j)||finalizing.contains(id))continue;
            try{
                if(!h.isValid())throw new IOException("Torrent handle lost");
                TorrentStatus s=h.status(true);
                if(s.errorCode().isError())throw new IOException(s.errorCode().getMessage());
                if(s.hasMetadata()&&!metadataValidated.contains(id)){
                    TorrentInfo ti=h.torrentFile();if(ti==null)continue;
                    JSONArray list=validate(ti,data(id));j.put("files",list).put("name",safeName(ti.name())).put("total",ti.totalSize());
                    metadataValidated.add(id);h.unsetFlags(TorrentFlags.DEFAULT_DONT_DOWNLOAD);h.prioritizeFiles(Priority.array(Priority.DEFAULT,ti.numFiles()));
                    h.saveResumeData(TorrentHandle.SAVE_INFO_DICT);changed=true;continue;
                }
                boolean known=metadataValidated.contains(id)&&s.hasMetadata();
                long total=known?s.totalWanted():0,got=known?s.totalWantedDone():0;int speed=Math.max(0,s.downloadPayloadRate());
                j.put("status",known?"downloading":"probing").put("downloaded",got).put("total",total>0?total:JSONObject.NULL).put("speed",speed)
                    .put("connections",s.numPeers()).put("seeds",s.numSeeds()).put("uploadSpeed",s.uploadPayloadRate()).put("eta",speed>0&&total>0?(total-got)/speed:JSONObject.NULL);
                JSONArray history=j.optJSONArray("history");if(history==null)history=new JSONArray();history.put(speed);while(history.length()>60)history.remove(0);j.put("history",history);
                if(known&&s.isFinished()&&s.totalWantedDone()>=s.totalWanted()){
                    // Save verified pieces and flush native disk cache before exposing files.
                    j.put("status","finalizing");finalizing.add(id);h.pause();h.saveResumeData(TorrentHandle.SAVE_INFO_DICT.or_(TorrentHandle.FLUSH_DISK_CACHE));changed=true;
                }else if(now-lastSave>15000){h.saveResumeData(TorrentHandle.SAVE_INFO_DICT.or_(TorrentHandle.ONLY_IF_MODIFIED));changed=true;}
            }catch(Throwable e){fail(id,msg(e));changed=true;}
        }
        if(now-lastSave>15000){lastSave=now;changed=true;}
        if(changed)saveQuiet();schedule();
    }
    private void pause(String id,JSONObject j)throws Exception{
        if(finalizing.contains(id))throw new IOException("Torrent is finalizing");
        TorrentHandle h=handles.get(id);if(h!=null&&h.isValid()){h.pause();h.saveResumeData(TorrentHandle.SAVE_INFO_DICT.or_(TorrentHandle.FLUSH_DISK_CACHE));}
        j.put("status","paused").put("speed",0).put("connections",0).put("eta",JSONObject.NULL);saveQuiet();schedule();
    }
    synchronized void pauseAll(){
        for(JSONObject j:jobs.values())if("queued".equals(j.optString("status")))try{j.put("status","paused");}catch(Exception ignored){}
        for(Map.Entry<String,JSONObject> e:jobs.entrySet())if(isActive(e.getValue()))try{pause(e.getKey(),e.getValue());}catch(Exception ignored){}
        saveQuiet();schedule();
    }
    synchronized void concurrency(int n){concurrency=Math.max(1,Math.min(8,n));schedule();}
    private void detach(String id){
        TorrentHandle h=handles.remove(id);finalizing.remove(id);metadataValidated.remove(id);startedAt.remove(id);byHash.values().remove(id);
        if(h!=null&&h.isValid()){h.pause();session.remove(h);}
    }
    private static void clear(File f){if(f==null||!f.exists())return;if(f.isDirectory()&&!java.nio.file.Files.isSymbolicLink(f.toPath())){File[] cs=f.listFiles();if(cs!=null)for(File x:cs)clear(x);}f.delete();}
    synchronized JSONObject command(JSONObject r){
        String id=r.optString("id"),op=r.optString("op");JSONObject j=jobs.get(id);
        if(j==null)return NativeEngine.error("Torrent not found");
        try{
            String status=j.optString("status");TorrentHandle h=handles.get(id);
            switch(op){
                case "pause":if(isActive(j)||status.equals("queued"))pause(id,j);break;
                case "resume":
                    if(status.equals("completed"))throw new IOException("Torrent already completed");
                    if(!isActive(j)){j.put("status","queued").put("error",JSONObject.NULL);saveQuiet();schedule();}break;
                case "cancel":case "restart":
                    if(status.equals("completed")||finalizing.contains(id))throw new IOException("Use delete options for this torrent");
                    detach(id);clear(data(id));if(!data(id).mkdirs())throw new IOException("Could not reset torrent staging");clear(resumeFile(id));
                    j.put("status",op.equals("restart")?"queued":"cancelled").put("downloaded",0).put("speed",0).put("connections",0).put("error",JSONObject.NULL);saveQuiet();schedule();break;
                case "connections":
                    int peers=Math.max(8,Math.min(100,r.optInt("value",40)));j.put("target",peers);if(h!=null&&h.isValid())h.swig().set_max_connections(peers);saveQuiet();break;
                case "limit":
                    int limit=Math.max(0,r.optInt("value"));j.put("limit",limit);if(h!=null&&h.isValid())h.setDownloadLimit(limit);saveQuiet();break;
                default:throw new IOException("Unsupported torrent operation");
            }
            return good();
        }catch(Throwable e){return NativeEngine.error(msg(e));}
    }
    synchronized JSONObject job(String id){JSONObject j=jobs.get(id);try{return j==null?null:new JSONObject(j.toString());}catch(Exception e){return null;}}
    synchronized JSONObject merge(JSONObject base){
        tick();try{
            JSONArray a=base.optJSONArray("jobs");if(a==null)return base;int active=base.optInt("active"),queued=base.optInt("queued");
            for(JSONObject j:jobs.values()){a.put(new JSONObject(j.toString()));if(isActive(j))active++;else if("queued".equals(j.optString("status")))queued++;}
            base.put("jobs",a).put("active",active).put("queued",queued);
        }catch(Exception ignored){}return base;
    }
    synchronized void recordUri(String id,int index,String uri)throws Exception{
        JSONObject j=jobs.get(id);JSONArray files=j.getJSONArray("files");JSONObject file=files.getJSONObject(index);file.put("uri",uri);
        boolean done=true;for(int n=0;n<files.length();n++)if(files.getJSONObject(n).isNull("uri"))done=false;
        if(done)j.put("uri",files.getJSONObject(0).getString("uri"));
        try{save();}catch(IOException e){file.put("uri",JSONObject.NULL);j.put("uri",JSONObject.NULL);throw e;}
    }
    synchronized void remove(String id)throws Exception{
        JSONObject j=jobs.get(id);if(j==null)throw new IOException("Torrent not found");if(finalizing.contains(id))throw new IOException("Torrent is finalizing. Try again shortly.");detach(id);clear(dir(id));
        if(dir(id).exists())throw new IOException("Torrent data could not be removed");jobs.remove(id);save();schedule();
    }
    File staging(String id,String relative)throws IOException{
        File d=data(id),f=new File(d,relative);if(!f.getCanonicalPath().startsWith(d.getCanonicalPath()+File.separator)||!f.isFile()||java.nio.file.Files.isSymbolicLink(f.toPath()))throw new IOException("Missing or unsafe torrent file");return f;
    }
}

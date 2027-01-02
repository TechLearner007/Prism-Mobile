import React,{useState,useEffect,useMemo,useRef} from "react";
import {createRoot} from "react-dom/client";
import {AnimatePresence,motion} from "motion/react";
import {Icon,type IconName} from "./design/icons";
import {BrandTile} from "./LogoMark";
import {BrowserPage} from "./BrowserPage";
import {ProgressBar,SpeedChart,FileMap,ConnectionLanes} from "./MobileVisuals";
import {formatBytes,formatSpeed,formatDuration} from "./mobile-format";
import "./design/fonts.css";
import "./design/tokens.css";
import "./design/base.css";
import "./design/components.css";
import "./shell.css";
import "./mobile.css";

type Job={id:string;name:string;url:string;status:string;downloaded:number;total:number|null;speed:number;connections:number;target:number;eta:number|null;segments:{start:number;end:number;pos:number;speed:number;status:string}[];history:number[]|null;resumable:boolean;error:string|null;path:string|null;uri:string|null;category:string;limit:number;deleting?:boolean;saving?:boolean;saveError?:string;torrent?:boolean;seeds?:number;uploadSpeed?:number;files?:{path:string,size:number,uri:string|null}[]};
type Storage={ok:boolean;custom:boolean;ready:boolean;location:string;hint:string};
type Snap={storage?:Storage;ok:boolean;jobs:Job[];active:number;queued:number;concurrency:number;error?:string};
declare global {interface Window {PrismAndroid?:{command:(json:string)=>string};prismCapture?:(url:string)=>void;__incomingPrism?:string;prismBack?:()=>boolean;}}
const initial:Snap={ok:true,jobs:[],active:0,queued:0,concurrency:2};
function command(obj:any){if(!window.PrismAndroid)return {ok:false,error:"Android engine unavailable in browser preview"};try{return JSON.parse(window.PrismAndroid.command(JSON.stringify(obj)));}catch(e){return {ok:false,error:String(e)};}}
const active=(j:Job)=>["probing","downloading","finalizing","pausing"].includes(j.status);
const resumable=(j:Job)=>["paused","failed","cancelled"].includes(j.status);
const label=(s:string)=>({probing:"Connecting",downloading:"Downloading",finalizing:"Finalizing",pausing:"Pausing",queued:"Queued",paused:"Paused",completed:"Completed",failed:"Failed",cancelled:"Cancelled"}[s]??s);
const tone=(s:string)=>s==="completed"?"completed":s==="failed"?"error":s==="paused"||s==="cancelled"?"paused":s==="queued"?"queued":"active";
const pct=(j:Job)=>j.total&&j.total>0?Math.min(1,j.downloaded/j.total):j.status==="completed"?1:null;
const catIcon:Record<string,IconName>={video:"file-video",music:"file-audio",documents:"file-document",compressed:"file-archive",programs:"file-exe",images:"file-image",other:"file",torrent:"file-archive"};
const catTint:Record<string,string>={video:"--type-video",music:"--type-audio",documents:"--type-document",compressed:"--type-archive",programs:"--type-program",images:"--type-image",other:"--type-other"};
function Tile({j,size=42}:{j:Job,size?:number}){return <span className="file-tile" style={{"--tint":`var(${catTint[j.category]??"--type-other"})`,width:size,height:size,borderRadius:Math.round(size*.29)} as React.CSSProperties}><Icon name={catIcon[j.category]??"file"} size={size*.54}/></span>}
function IconBtn({icon,label,onClick,primary=false}:{icon:IconName,label:string,onClick:()=>void,primary?:boolean}){return <button className={"micon "+(primary?"primary":"")} aria-label={label} title={label} onClick={e=>{e.stopPropagation();onClick()}}><Icon name={icon} size={21}/></button>}
function Status({j}:{j:Job}){return <span className={"status-pill "+tone(j.status)}><i/>{label(j.status)}</span>}
const defaults={theme:"dark",accent:"prism",blur:true,connections:8,concurrency:2,limit:0,browser:false,adblock:true,browserFullscreen:false};
type Page="downloads"|"browser"|"integration"|"settings";
const VERSION="1.0.0-beta.5";
function getSettings(){try{return {...defaults,...JSON.parse(localStorage.getItem("prism.mobile.settings")||"{}")}}catch{return defaults}}
function App(){
  const [snap,setSnap]=useState<Snap>(initial),[settings,setSettings]=useState(getSettings);
  const [page,setPage]=useState<Page>("downloads");
  const [welcome,setWelcome]=useState(()=>{try{return localStorage.getItem("prism.mobile.welcomed")!=="yes"}catch{return true}});
  const [direction,setDirection]=useState(1);
  const [updates,setUpdates]=useState<any>(null),[checking,setChecking]=useState(false);
  const release=useMemo(()=>command({op:"releaseInfo"}),[]);
  const navItems=useMemo(()=>[
    {id:"downloads" as Page,icon:"download" as IconName,label:"Downloads"},
    ...(settings.browser?[{id:"browser" as Page,icon:"globe" as IconName,label:"Browser"}]:[]),
    {id:"integration" as Page,icon:"browser" as IconName,label:"Integration"},
    {id:"settings" as Page,icon:"settings" as IconName,label:"Settings"}
  ],[settings.browser]);
  const navIndex=Math.max(0,navItems.findIndex(t=>t.id===page));
  const touch=useRef<{x:number,y:number}|null>(null),skipClick=useRef(0);
  const choosePage=(next:Page)=>{const i=navItems.findIndex(t=>t.id===next);if(i<0)return;setDirection(i>=navIndex?1:-1);setDetail(null);setPage(next)};
  const startSwipe=(e:React.TouchEvent,footer=false)=>{if(!footer&&(e.target as HTMLElement).closest("button,input,textarea,select,.filters,[role=button]"))return;const t=e.touches[0];if(t)touch.current={x:t.clientX,y:t.clientY}};
  const endSwipe=(e:React.TouchEvent)=>{const t=e.changedTouches[0],a=touch.current;touch.current=null;if(!t||!a)return;const dx=t.clientX-a.x,dy=t.clientY-a.y;if(Math.abs(dx)<40||Math.abs(dx)<Math.abs(dy)*1.4)return;const i=Math.max(0,Math.min(navItems.length-1,navIndex+(dx<0?1:-1)));if(i!==navIndex){skipClick.current=Date.now()+350;choosePage(navItems[i].id)}};

  const [filter,setFilter]=useState("all"),[search,setSearch]=useState("");
  const [dialog,setDialog]=useState<"add"|"batch"|null>(null),[detail,setDetail]=useState<string|null>(null);
  const [torrentReview,setTorrentReview]=useState<any>(null);
  const [url,setUrl]=useState(""),[name,setName]=useState(""),[connections,setConnections]=useState(settings.connections),[hash,setHash]=useState(""),[advanced,setAdvanced]=useState(false);
  const [deleteId,setDeleteId]=useState<string|null>(null),[pendingDelete,setPendingDelete]=useState<string|null>(null);
  // A touch release that opened the sheet must not activate any of its controls.
  const deletePress=useRef<EventTarget|null>(null);
  const deleteClickTarget=(target:EventTarget|null)=>target instanceof Element?(target.closest("button")??target):null;
  const hold=useRef<{id:string;x:number;y:number;timer:number}|null>(null),held=useRef(false);
  const clearHold=()=>{if(hold.current){clearTimeout(hold.current.timer);hold.current=null}};
  const startHold=(e:React.PointerEvent,j:Job)=>{clearHold();held.current=false;if(j.deleting||(e.target as HTMLElement).closest("button"))return;const id=j.id;hold.current={id,x:e.clientX,y:e.clientY,timer:window.setTimeout(()=>{held.current=true;hold.current=null;setDeleteId(id)},550)}};
  const moveHold=(e:React.PointerEvent)=>{const h=hold.current;if(h&&Math.hypot(e.clientX-h.x,e.clientY-h.y)>12)clearHold()};
  const openDetail=(id:string)=>{if(!held.current)setDetail(id);held.current=false};
  const storage=snap.storage??{ok:true,ready:true,custom:false,location:"Downloads/SpectraDown",hint:"Completed files are saved outside Android/data."};
  const deleteJob=snap.jobs.find(j=>j.id===deleteId);
  useEffect(()=>{deletePress.current=null},[deleteId]);
  const [toast,setToast]=useState(""),[busy,setBusy]=useState(false);
  const notify=(s:string)=>{setToast(s);window.setTimeout(()=>setToast(t=>t===s?"":t),3400)};
  const refresh=()=>{const r=command({op:"list"});if(r.ok)setSnap(r);else if(r.error&&!window.PrismAndroid)setSnap(initial)};
  const act=(op:string,id?:string,extra:any={})=>{let r=command({op,id,...extra});if(!r.ok)notify(r.error||"Operation failed");refresh();return r.ok};
  const requestDeletion=(keep:boolean)=>{if(!deleteJob)return;const id=deleteJob.id;let r=command({op:"deleteJob",id,keep});if(!r.ok){notify(r.error||"Could not start deletion");return}setPendingDelete(id);setDeleteId(null);notify(keep?"Removing from list…":"Deleting download…");refresh()};
  useEffect(()=>{if(!pendingDelete)return;const t=setInterval(()=>{let r=command({op:"deleteState",id:pendingDelete});if(r.pending)return;setPendingDelete(null);if(r.ok){notify("Deletion complete");setDetail(d=>d===pendingDelete?null:d)}else notify(r.error||"Deletion failed");refresh()},350);return()=>clearInterval(t)},[pendingDelete]);
  useEffect(()=>()=>clearHold(),[]);
  const chooseFolder=()=>{act("chooseFolder")};
  useEffect(()=>{refresh();let i=setInterval(refresh,500);return()=>clearInterval(i)},[]);
  useEffect(()=>{document.documentElement.dataset.theme=settings.theme;document.documentElement.dataset.accent=settings.accent;document.documentElement.classList.toggle("no-blur",!settings.blur);localStorage.setItem("prism.mobile.settings",JSON.stringify(settings));command({op:"theme",light:settings.theme==="light"});command({op:"concurrency",value:settings.concurrency})},[settings]);
  useEffect(()=>{command({op:"browserConfig",enabled:settings.browser,block:settings.adblock});if(!settings.browser&&page==="browser")setPage("downloads")},[settings.browser,settings.adblock]);
  useEffect(()=>{if(!checking)return;const t=setInterval(()=>{const r=command({op:"updateState"});if(!r.checking&&!r.idle){setUpdates(r);setChecking(false)}},550);return()=>clearInterval(t)},[checking]);
  const checkUpdate=()=>{setUpdates(null);const r=command({op:"checkUpdate"});if(r.ok)setChecking(true);else setUpdates(r)};
  const openAdd=(u="",expectedHash="")=>{setTorrentReview(u.startsWith("torrent-file:")?command({op:"torrentReview",url:u}):null);setPage("downloads");setDetail(null);setUrl(u);setName("");setHash(expectedHash);setConnections(settings.connections);setAdvanced(false);setDialog("add")};
  useEffect(()=>{window.prismCapture=openAdd;if(window.__incomingPrism){openAdd(window.__incomingPrism);delete window.__incomingPrism}window.prismBack=()=>{if(welcome){return true}if(deleteId){setDeleteId(null);return true}if(dialog){setDialog(null);return true}if(detail){setDetail(null);return true}if(page==="browser"&&settings.browserFullscreen){setSettings({...settings,browserFullscreen:false});return true}if(page!=="downloads"){setPage("downloads");return true}return false};return()=>{window.prismCapture=undefined;window.prismBack=undefined}},[dialog,detail,page,settings,welcome,deleteId]);
  const torrentInput=dialog==="add"&&(/^(magnet:\?|torrent-file:)/i.test(url.trim()));
  const localTorrent=torrentInput&&url.startsWith("torrent-file:");
  const current=snap.jobs.find(j=>j.id===detail);
  const jobs=useMemo(()=>snap.jobs.filter(j=>(filter==="all"||(filter==="active"?active(j)||j.status==="queued":filter==="unfinished"?j.status!=="completed":filter==="completed"?j.status==="completed":j.category===filter))&&(!search||j.name.toLowerCase().includes(search.toLowerCase())||j.url.toLowerCase().includes(search.toLowerCase()))),[snap,filter,search]);
  const totalSpeed=snap.jobs.reduce((n,j)=>n+j.speed,0),completed=snap.jobs.filter(j=>j.status==="completed").length;
  function add(){if(!storage.ready){notify("Choose a writable download folder first");chooseFolder();return}let links=dialog==="batch"?url.split(/\r?\n/).map(x=>x.trim()).filter(Boolean):[url.trim()];if(!links.length){notify("Enter at least one direct URL");return}if(links.length>100){notify("Maximum 100 links per batch");return}setBusy(true);let success=0;for(let link of links){let r=command({op:"add",url:link,name:dialog==="add"?name:"",connections:/^(magnet:\?|torrent-file:)/i.test(link)?40:connections,sha256:dialog==="add"?hash:"",limit:settings.limit*1024});if(r.ok)success++;else{notify(r.error||"Download could not be added");break}}setBusy(false);refresh();if(success===links.length){setDialog(null);notify(success===1?"Download added":success+" downloads queued")}}
  const paste=()=>{const r=command({op:"clipboard"});if(r.ok&&r.text)setUrl(r.text.trim());else notify("Clipboard is empty")};
  const quickPaste=()=>{const r=command({op:"clipboard"});if(r.ok&&r.text)openAdd(r.text.trim());else{openAdd();notify("Clipboard is empty")}};
  const finishWelcome=()=>{try{localStorage.setItem("prism.mobile.welcomed","yes")}catch{}setWelcome(false)};

  return <div className={"app-mobile "+(page==="browser"&&settings.browserFullscreen?"browser-fullscreen":"")}>
    <header className="mheader glass edge-bottom">
      <div className="brand"><BrandTile size={38}/><div><strong>SpectraDown</strong><span>Download Manager</span></div></div>
      <div className="head-actions"><IconBtn icon="add-url" label="Add URL" onClick={()=>openAdd()} primary/><IconBtn icon="clipboard" label="Paste a link" onClick={quickPaste}/></div>
    </header>
    <motion.main key={page} className={"page-mobile "+(page==="browser"?"browser-active":"")} initial={page==="browser"?{opacity:1}:{opacity:.45,x:direction*22}} animate={{opacity:1,x:0}} transition={{duration:.24,ease:[.2,.8,.2,1]}} onTouchStart={e=>{if(page!=="browser")startSwipe(e)}} onTouchEnd={endSwipe} onTouchCancel={()=>{touch.current=null}}>
    {page==="downloads"&& !current && <>
      <section className="overview glass-subtle">
        <div><span className="stat-label">Download speed</span><strong className="speed-number tnum">{formatSpeed(totalSpeed)}</strong></div>
        <div className="stat-right"><span><i className="active-dot"/>{snap.active} active</span><span>{snap.queued} queued</span></div>
        <div className="overview-track"><div style={{width:snap.jobs.length?`${100*completed/snap.jobs.length}%`:"0%"}}/></div>
      </section>
      <nav className="toolbar glass"><button className="toolbaritem primary" onClick={()=>openAdd()}><Icon name="add-url" size={20}/> Add URL</button>
        <button className="toolbaritem" onClick={()=>{setUrl("");setConnections(settings.connections);setDialog("batch")}}><Icon name="batch" size={19}/> Batch</button>
        <button className="toolbaritem" onClick={()=>act("pauseAll")}><Icon name="pause" size={19}/> Pause all</button>
      </nav>
      <section className="content-panel">
        <div className="panel-title"><h2>Downloads <span>{jobs.length}</span></h2><button className="link-action" onClick={()=>{setPage("integration");setDetail(null)}}><Icon name="browser" size={17}/> Integration</button></div>
        <div className="filters">{[["all","All"],["active","Active"],["unfinished","Unfinished"],["completed","Completed"],["torrent","Torrents"],["video","Video"],["music","Music"],["compressed","Compressed"],["programs","Programs"],["documents","Documents"]].map(([id,text])=><button key={id} className={filter===id?"selected":""} onClick={()=>setFilter(id)}>{text}</button>)}</div>
        <div className="searchbox"><Icon name="search" size={17}/><input placeholder="Search downloads" value={search} onChange={e=>setSearch(e.target.value)}/>{search&&<IconBtn icon="close" label="Clear search" onClick={()=>setSearch("")}/>}</div>
        <div className="download-list">
          {jobs.length===0?<div className="empty"><BrandTile size={76}/><h2>{snap.jobs.length?"No matching downloads":"No downloads yet"}</h2><p>{snap.jobs.length?"Try another filter or search.":"Add a URL, magnet link or .torrent file."}</p>{!snap.jobs.length&&<button className="primary big-button" onClick={()=>openAdd()}><Icon name="add-url" size={19}/> Add URL</button>}</div>:
          <AnimatePresence initial={false}>{jobs.map(j=><motion.article layout="position" initial={{opacity:0,y:6}} animate={{opacity:1,y:0}} exit={{opacity:0}} className={"dl-row"+(j.deleting?" deleting":"")} key={j.id} onPointerDown={e=>startHold(e,j)} onPointerMove={moveHold} onPointerUp={clearHold} onPointerCancel={clearHold} onPointerLeave={clearHold} onContextMenu={e=>{if((e.target as HTMLElement).closest("button"))return;e.preventDefault();clearHold();held.current=true;if(!j.deleting)setDeleteId(j.id)}}>
            <div className="dl-top" onClick={()=>openDetail(j.id)} role="button" tabIndex={0} onKeyDown={e=>{if(e.key==="Enter")openDetail(j.id)}}>
              <Tile j={j}/><div className="dl-title"><strong>{j.name}</strong><span>{j.torrent?"Torrent · ":""}{formatBytes(j.downloaded)} / {formatBytes(j.total)}</span></div>{j.deleting?<span className="muted">Deleting…</span>:active(j)?<IconBtn icon="pause" label="Pause" onClick={()=>act("pause",j.id)}/>:resumable(j)?<IconBtn icon="play" label="Resume" onClick={()=>act("resume",j.id)}/>:<IconBtn icon="chevron-right" label="Details" onClick={()=>setDetail(j.id)}/>}
            </div>
            <div className="dl-progress" onClick={()=>openDetail(j.id)}><ProgressBar value={pct(j)} state={tone(j.status)} size="thick"/><span className="tnum">{pct(j)!=null?Math.floor((pct(j)??0)*100)+"%":"—"}</span></div>
            <div className="dl-meta"><Status j={j}/><span>{active(j)?formatSpeed(j.speed)+" · "+formatDuration(j.eta):j.status==="completed"?(j.uri?"Saved":j.saving?"Saving…":j.saveError?"Save failed · tap details":"Ready to save"):j.resumable?"Resumable":""}</span></div>
          </motion.article>)}</AnimatePresence>}
        </div>
      </section>
    </>}
    {page==="downloads"&&current&&<section className="detail-page content-panel">
      <div className="panel-title"><button className="link-action" onClick={()=>setDetail(null)}><Icon name="arrow-left" size={20}/> Downloads</button><Status j={current}/></div>
      <div className="details-hero"><div className="dl-top"><Tile j={current} size={52}/><div className="dl-title"><strong>{current.name}</strong><span>{current.torrent?"BitTorrent transfer":current.resumable?"Resumable transfer":"Direct download"}</span></div></div>
       <p className="url-line">{current.url}</p>
       <div className="hero-progress"><strong className="percent tnum">{pct(current)!=null?(100*(pct(current)??0)).toFixed(1):"—"}<small>%</small></strong><span>{formatBytes(current.downloaded)} of {formatBytes(current.total)}</span></div>
       <ProgressBar value={pct(current)} state={tone(current.status)} size="xl"/>
       {!current.torrent&&<><div className="file-map-label"><span>File map</span><span>{current.segments.length} segments</span></div>
       <FileMap segments={current.segments.filter(s=>current.total&&s.end<=current.total).map(s=>({...s,state:s.status}))} size={current.total??0}/></>}
       <div className="kpis"><div><span>Speed</span><b>{formatSpeed(current.speed)}</b></div><div><span>Time left</span><b>{formatDuration(current.eta)}</b></div><div><span>{current.torrent?"Peers / seeds":"Connections"}</span><b>{current.connections} / {current.torrent?(current.seeds??0):current.target}</b></div></div>
      </div>
      <div className="detail-group"><div className="sectionlabel">Speed <small>Last 60 seconds</small></div><SpeedChart samples={current.history??[]} height={148}/></div>
      {current.torrent?<div className="detail-group"><div className="sectionlabel">Torrent files <small>{current.files?.length??0}</small></div><p>Upload speed: {formatSpeed(current.uploadSpeed??0)} · stops seeding when complete</p>{current.files?.slice(0,100).map((f,i)=><div className="torrent-file-row" key={i}><span>{f.path}</span><small>{formatBytes(f.size)}{f.uri?" · Saved":""}</small></div>)}{(current.files?.length??0)>100&&<p className="muted">Showing first 100 files. All files are saved.</p>}</div>:<div className="detail-group"><div className="sectionlabel">Connections</div><ConnectionLanes segments={current.segments.filter(s=>s.end<Number.MAX_SAFE_INTEGER).map(s=>({...s,state:s.status}))} max={32}/></div>}
      <div className="detail-group"><div className="sectionlabel">Transfer controls</div><label className="setting-row">{current.torrent?"Max peers":"Connections"} <select value={current.target} onChange={e=>act("connections",current.id,{value:+e.target.value})}>{(current.torrent?[8,16,24,32,40,50,60,80,100]:Array.from({length:32},(_,i)=>i+1)).map(n=><option key={n}>{n}</option>)}</select></label><label className="setting-row">Speed limit (KB/s)<input type="number" min="0" key={current.id+"limit"} defaultValue={Math.round(current.limit/1024)} onBlur={e=>act("limit",current.id,{value:Math.max(0,+e.target.value)*1024})}/></label></div>
      {current.saveError&&<div className="error-note">{current.saveError}</div>}
      {current.error&&<div className="error-note">{current.error}</div>}
      <div className="detail-actions">
       {active(current)&&<button className="primary big-button" onClick={()=>act("pause",current.id)}><Icon name="pause" size={18}/> Pause</button>}
       {resumable(current)&&<button className="primary big-button" onClick={()=>act("resume",current.id)}><Icon name="play" size={18}/> Resume</button>}
       {current.status==="completed"&&<button className="primary big-button" onClick={()=>act("open",current.id)}><Icon name="folder-open" size={18}/> {current.uri?"Open":current.saving?"Saving…":"Save file"}</button>}
       {current.status!=="completed"&&current.status!=="cancelled"&&<button className="big-button" onClick={()=>{if(confirm("Cancel the transfer and delete partial data?"))act("cancel",current.id)}}>Cancel</button>}
       {(current.status==="failed"||current.status==="paused")&&<button className="big-button" onClick={()=>{if(confirm("Discard temporary data and restart?"))act("restart",current.id)}}>Restart</button>}
       <button className="big-button danger-button" disabled={!!current.deleting||!!pendingDelete} onClick={()=>setDeleteId(current.id)}><Icon name="delete" size={18}/> Delete options</button>
      </div>
    </section>}
    {page==="settings"&&<section className="content-panel settings"><div className="panel-title"><h2>Settings</h2><IconBtn icon="close" label="Close settings" onClick={()=>setPage("downloads")}/></div>
      <div className="detail-group"><div className="sectionlabel"><Icon name="sun" size={20}/> Appearance</div>
        <label className="setting-row">Theme <select value={settings.theme} onChange={e=>setSettings({...settings,theme:e.target.value})}><option value="dark">Dark · Obsidian</option><option value="light">Light · Porcelain</option></select></label>
        <div className="setting-block"><span>Accent colour</span><div className="accents">{[["prism","#8b7bff"],["cyan","#2fcbe6"],["emerald","#2ed3a9"],["amber","#f2c14e"],["rose","#ff7f8f"],["graphite","#8a8fa0"]].map(([n,c])=><button key={n} className={settings.accent===n?"on":""} style={{"--swatch":c} as React.CSSProperties} onClick={()=>setSettings({...settings,accent:n})} aria-label={n} title={n}>{settings.accent===n&&<Icon name="check" size={17}/>}</button>)}</div></div>
        <label className="setting-row">Glass effects <input className="toggle" type="checkbox" role="switch" checked={settings.blur} onChange={e=>setSettings({...settings,blur:e.target.checked})}/></label>
      </div>
      <div className="detail-group"><div className="sectionlabel"><Icon name="download" size={20}/> Downloads</div>
        <label className="setting-row">Default connections <select value={settings.connections} onChange={e=>setSettings({...settings,connections:+e.target.value})}>{Array.from({length:32},(_,i)=>i+1).map(n=><option key={n}>{n}</option>)}</select></label>
        <label className="setting-row">Simultaneous downloads <select value={settings.concurrency} onChange={e=>setSettings({...settings,concurrency:+e.target.value})}>{Array.from({length:8},(_,i)=>i+1).map(n=><option key={n}>{n}</option>)}</select></label>
        <label className="setting-row">Default limit (KB/s)<input type="number" min="0" value={settings.limit} onChange={e=>setSettings({...settings,limit:Math.max(0,+e.target.value)})}/></label>
        <div className="setting-block storage-block"><div className="sectionlabel">Download location</div><p className="folder-location">{storage.location}</p><p className="muted">{storage.hint} Temporary segments remain private until the transfer completes.</p><button className="big-button" onClick={chooseFolder}><Icon name="folder-open" size={18}/> Choose folder</button>{storage.custom&&<button className="big-button" onClick={()=>act("defaultFolder")}>Use default Downloads folder</button>}</div>
      </div>
      <div className="detail-group"><div className="sectionlabel"><Icon name="globe" size={20}/> Optional browser</div><label className="setting-row">Built-in browser <input className="toggle" type="checkbox" role="switch" checked={settings.browser} onChange={e=>setSettings({...settings,browser:e.target.checked})}/></label><p className="muted">Enable the Browser tab in the bottom navigation. When off, the browser is closed and its tab disappears.</p>
      {settings.browser&&<><label className="setting-row">Ad &amp; tracker blocker <input className="toggle" type="checkbox" role="switch" checked={settings.adblock} onChange={e=>setSettings({...settings,adblock:e.target.checked})}/></label><button className="big-button" onClick={()=>choosePage("browser")}>Open browser <Icon name="chevron-right" size={17}/></button></>}
      </div>
      <div className="detail-group"><div className="sectionlabel"><Icon name="browser" size={20}/> Browser integration</div><button className="big-button" onClick={()=>choosePage("integration")}>Manage browser integration <Icon name="chevron-right" size={17}/></button></div>
      <div className="detail-group update-section"><div className="sectionlabel"><Icon name="download-again" size={20}/> App updates</div><p>Version {VERSION} · ARM64</p><p className="muted">Updates use a lightweight manifest from the Android port's GitHub repository: {release.repo||"TechLearner007/Prism-Mobile"}.</p><button className="big-button" disabled={checking} onClick={checkUpdate}><Icon name="download-again" size={18}/>{checking?"Checking…":"Check for updates"}</button>
       {updates&&<div className="update-result" role="status">{!updates.ok?<p>{updates.error||"Update check failed"}</p>:updates.available?<><strong>New version: {updates.tag}</strong><p>Review the release and download its compatible APK. Open the downloaded APK to install it manually; Android checks its signing certificate.</p><div className="update-actions"><button className="primary big-button" onClick={()=>openAdd(updates.apk,updates.sha256||"")}>Review APK download</button><button className="big-button" onClick={()=>command({op:"openUpdate",url:updates.page})}>Release notes</button></div></>:<p>You're using the latest available compatible release.</p>}{updates.warning&&<p className="muted">{updates.warning}</p>}{updates.cached&&!updates.warning&&<p className="muted">Recently checked · cached result</p>}</div>}
       <button className="big-button" onClick={()=>act("openUpdate",undefined,{url:release.page||"https://github.com/TechLearner007/Prism-Mobile/releases"})}>Open official Releases <Icon name="external" size={17}/></button>
      </div>
      <div className="detail-group about-section"><div className="sectionlabel"><Icon name="info" size={20}/> About SpectraDown</div><div className="about-brand"><BrandTile size={52}/><div><strong>SpectraDown</strong><span>Version {VERSION} · Unofficial Android port</span></div></div><p><b>Original developer:</b> Jan Sechovec and Prism contributors — FortoGraphy/prism-download-manager, MIT license.</p><p><b>Developer / maintainer:</b> Tharan Brad. <b>AI development assistance:</b> ChatGPT.</p><p className="muted">Built from the original Prism design and Rust engine, with libtorrent4j and libtorrent for BitTorrent. No in-app advertising or telemetry. Source and licensing notices included.</p></div>
    </section>}
    {page==="integration"&&<section className="content-panel settings"><div className="panel-title"><h2>Browser integration</h2><IconBtn icon="close" label="Close" onClick={()=>setPage("downloads")}/></div><div className="integration-hero"><Icon name="browser" size={42}/><h2>Connect your browser</h2><p>Capture links from the browser you already use.</p></div>
      <div className="detail-group"><div className="sectionlabel">Android Share</div><p>In Chrome, Edge, Firefox or other browsers, choose Share or long-press a direct download link, then select SpectraDown. Review the URL before starting.</p><span className="status-pill completed"><i/> Available</span></div>
      <div className="detail-group"><div className="sectionlabel">Firefox extension</div><p>The companion SpectraDown extension opens a direct link in this app using the Android link-hand-off protocol. It must be installed in a compatible Firefox build. The supplied extension is a development package and has not been store-signed.</p><span className="status-pill queued"><i/> External installation required</span></div>
      <div className="detail-group"><div className="sectionlabel">Chrome / Edge</div><p>Use Share to SpectraDown when browser extensions are unavailable. Desktop native messaging and silent auto-interception are not enabled on Android.</p></div>
    </section>}
    {page==="browser"&&settings.browser&&<BrowserPage command={command} visible={!dialog&&!welcome&&!deleteId} notify={notify} fullscreen={settings.browserFullscreen} onFullscreen={()=>setSettings(s=>({...s,browserFullscreen:!s.browserFullscreen}))}/>}
    </motion.main>
    <footer className="bottom-nav glass edge-top" onTouchStart={e=>startSwipe(e,true)} onTouchEnd={endSwipe} onTouchCancel={()=>{touch.current=null}}>
      <div className="nav-track"><motion.div className="nav-indicator" initial={false} animate={{width:`${100/navItems.length}%`,left:`${100*navIndex/navItems.length}%`}} transition={{type:"spring",stiffness:380,damping:34,mass:.75}}/>
      {navItems.map(({id,icon,label})=><button className={page===id?"on":""} aria-current={page===id?"page":undefined} key={id} onClick={()=>{if(Date.now()>=skipClick.current)choosePage(id)}}><Icon name={icon} size={22}/><span>{label}</span></button>)}</div>
    </footer>
    <AnimatePresence>{welcome&&<motion.div className="welcome-overlay" initial={{opacity:0}} animate={{opacity:1}} exit={{opacity:0}}><motion.section className="welcome-card glass-strong" initial={{y:24,opacity:0}} animate={{y:0,opacity:1}} transition={{duration:.3}} role="dialog" aria-modal="true" aria-label="Welcome to SpectraDown">
      <BrandTile size={86}/><h1>Welcome to SpectraDown</h1><p className="muted">A powerful download manager, built for Android.</p>
      <div className="welcome-feature"><Icon name="download" size={22}/><div><b>Fast, resumable downloads</b><span>Manage parallel transfers using the original Prism engine.</span></div></div>
      <div className="welcome-feature"><Icon name="globe" size={22}/><div><b>Browser when you want it</b><span>Enable an optional browser with ad and tracker protection.</span></div><input aria-label="Enable optional browser" className="toggle" type="checkbox" role="switch" checked={settings.browser} onChange={e=>setSettings({...settings,browser:e.target.checked})}/></div>
      <div className="welcome-credit"><p><b>Original developer</b><br/>Jan Sechovec and Prism contributors</p><p><b>Application rebuilt and ported by</b><br/>GPT / Tharan</p><small>Unofficial MIT-licensed Android adaptation · {VERSION}</small></div>
      <button className="primary big-button welcome-start" onClick={finishWelcome}>Get started <Icon name="arrow-right" size={20}/></button>
    </motion.section></motion.div>}</AnimatePresence>
    <AnimatePresence>{dialog&&<motion.div initial={{opacity:0}} animate={{opacity:1}} exit={{opacity:0}} className="scrim-mobile" onClick={()=>setDialog(null)}><motion.div initial={{y:40,opacity:0}} animate={{y:0,opacity:1}} exit={{y:40,opacity:0}} className="add-sheet glass-strong" onClick={e=>e.stopPropagation()} role="dialog" aria-modal="true"><div className="sheet-handle"/><div className="panel-title"><h2>{dialog==="batch"?"Batch download":torrentInput?"Download torrent":"Download file"}</h2><IconBtn icon="close" label="Close" onClick={()=>setDialog(null)}/></div>{dialog==="add"&&<button className="big-button torrent-picker" onClick={()=>act("chooseTorrent")}><Icon name="folder-open" size={17}/> Choose .torrent file</button>}
      {localTorrent?<div className="torrent-preview"><strong>{torrentReview?.name||"Selected .torrent file"}</strong><small>{torrentReview?.ok?formatBytes(torrentReview.total)+" · "+torrentReview.files+" files":torrentReview?.error||"Ready to review"}</small><button className="link-action" onClick={()=>{setUrl("");setTorrentReview(null)}}>Choose another link</button></div>:<label className="field">Download address <div className="input-paste"><textarea rows={dialog==="batch"?5:3} placeholder={dialog==="batch"?"One URL or magnet link per line":"Paste URL or magnet link"} value={url} onChange={e=>setUrl(e.target.value)} autoFocus/><IconBtn icon="clipboard" label="Paste link" onClick={paste}/></div></label>}
      {dialog==="add"&&!torrentInput&&<label className="field">File name (optional)<input placeholder="Automatic" value={name} onChange={e=>setName(e.target.value)}/></label>}
      <div className="setting-row folder-row"><div><span>Save to</span><small>{storage.location}{!storage.ready?" · permission required":""}</small></div><button type="button" className="link-action" onClick={chooseFolder}>Change</button></div>
      {torrentInput?<p className="torrent-note">BitTorrent shares pieces with peers while downloading. Your IP may be visible to peers. Only download and share content you have permission to use.</p>:<label className="setting-row">Connections <select value={connections} onChange={e=>setConnections(+e.target.value)}>{Array.from({length:32},(_,i)=>i+1).map(n=><option key={n}>{n}</option>)}</select></label>}
      {dialog==="add"&&!torrentInput&&<><button className="link-action" onClick={()=>setAdvanced(!advanced)}><Icon name={advanced?"chevron-up":"chevron-down"} size={16}/> Advanced options</button>{advanced&&<label className="field">Expected SHA-256 (optional)<input value={hash} onChange={e=>setHash(e.target.value)} placeholder="64 hexadecimal characters"/></label>}</>}
      <div className="sheet-actions"><button className="big-button" onClick={()=>setDialog(null)}>Cancel</button><button className="primary big-button" disabled={busy||!url.trim()||(localTorrent&&!torrentReview?.ok)} onClick={add}><Icon name="download" size={19}/> {dialog==="batch"?"Download batch":"Start download"}</button></div>
    </motion.div></motion.div>}</AnimatePresence>
    <AnimatePresence>{deleteJob&&<motion.div className="scrim-mobile" initial={{opacity:0}} animate={{opacity:1}} exit={{opacity:0}} onPointerDownCapture={e=>{deletePress.current=deleteClickTarget(e.target)}} onPointerCancelCapture={()=>{deletePress.current=null}} onClickCapture={e=>{const pressed=deletePress.current;deletePress.current=null;if(e.detail!==0&&pressed!==deleteClickTarget(e.target)){e.preventDefault();e.stopPropagation()}}} onClick={()=>setDeleteId(null)}><motion.section className="add-sheet glass-strong delete-sheet" role="dialog" aria-modal="true" aria-label="Delete download" initial={{y:40,opacity:0}} animate={{y:0,opacity:1}} exit={{y:40,opacity:0}} onClick={e=>e.stopPropagation()}><div className="sheet-handle"/><div className="panel-title"><h2>Delete download?</h2><IconBtn icon="close" label="Close" onClick={()=>setDeleteId(null)}/></div><p className="delete-filename">{deleteJob.name}</p><p className="muted">{deleteJob.uri?"Choose whether to keep the saved file or delete it from your device.":"This stops the transfer and permanently deletes its temporary or completed file."}</p><div className="delete-actions">{deleteJob.status==="completed"&&deleteJob.uri&&<button className="big-button" disabled={!!pendingDelete} onClick={()=>requestDeletion(true)}>Remove from list · keep file</button>}<button className="big-button danger-button" disabled={!!pendingDelete} onClick={()=>requestDeletion(false)}><Icon name="delete" size={18}/>{deleteJob.uri?"Delete file & remove":"Delete download & file"}</button><button className="big-button" onClick={()=>setDeleteId(null)}>Cancel</button></div></motion.section></motion.div>}</AnimatePresence>
  <AnimatePresence>{toast&&<motion.div className="mobile-toast glass-strong" initial={{opacity:0,y:15}} animate={{opacity:1,y:0}} exit={{opacity:0,y:15}} role="status">{toast}</motion.div>}</AnimatePresence>
  </div>
}
createRoot(document.getElementById("root")!).render(<App/>);

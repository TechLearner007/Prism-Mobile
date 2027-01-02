import React,{useEffect,useRef,useState} from "react";
import {Icon,type IconName} from "./design/icons";
import {BrandTile} from "./LogoMark";
export type BrowserState={ok:boolean;url:string;title:string;loading:boolean;back:boolean;forward:boolean;blocked:number;blocking:boolean;siteAllowed:boolean;domainCount:number;custom:string};
const empty:BrowserState={ok:true,url:"",title:"",loading:false,back:false,forward:false,blocked:0,blocking:true,siteAllowed:false,domainCount:0,custom:""};
export function BrowserPage({command,visible,notify,fullscreen,onFullscreen}:{command:(obj:any)=>any,visible:boolean,notify:(s:string)=>void,fullscreen:boolean,onFullscreen:()=>void}){
 const [state,setState]=useState<BrowserState>(empty),[address,setAddress]=useState(""),[menu,setMenu]=useState(false),[custom,setCustom]=useState(""),[editing,setEditing]=useState(false);
 const viewport=useRef<HTMLDivElement>(null),lastUrl=useRef(""),editingRef=useRef(false),lastLayout=useRef("");
 const refresh=()=>{const r=command({op:"browserState"});if(r.ok&&typeof r.url==="string"){setState(r);if(r.url!==lastUrl.current){lastUrl.current=r.url;if(!editingRef.current)setAddress(r.url);}}};
 useEffect(()=>{refresh();const interval=setInterval(refresh,350);return()=>clearInterval(interval)},[]);
 useEffect(()=>{
  const updateLayout=()=>{
   const el=viewport.current;if(!el)return;
   const rect=el.getBoundingClientRect();
   const args={op:"browserLayout",visible:visible&&!menu&&!!state.url,x:Math.round(rect.x),y:Math.round(rect.y),w:Math.round(rect.width),h:Math.round(rect.height),viewport:window.innerWidth};
   const key=JSON.stringify(args);if(lastLayout.current!==key){lastLayout.current=key;command(args);}
  };
  updateLayout();const interval=setInterval(updateLayout,120);const ro=new ResizeObserver(updateLayout);if(viewport.current)ro.observe(viewport.current);
  window.addEventListener("resize",updateLayout);
  return()=>{clearInterval(interval);ro.disconnect();window.removeEventListener("resize",updateLayout);};
 },[visible,menu,!!state.url,fullscreen]);
 useEffect(()=>()=>{command({op:"browserLayout",visible:false});},[]);
 const action=(a:string)=>{command({op:"browserAction",action:a});if(a==="home"){setAddress("");setState(s=>({...s,url:"",title:""}));}else if(a==="capture")setMenu(false);setTimeout(refresh,80)};
 const navigate=(text:string)=>{const r=command({op:"browserNavigate",address:text});if(!r.ok){notify(r.error||"Unable to open address");return}editingRef.current=false;setEditing(false);(document.activeElement as HTMLElement)?.blur();setMenu(false);setTimeout(refresh,80)};
 function control(icon:IconName,label:string,fn:()=>void,disabled=false){return <button className="browser-control" aria-label={label} title={label} disabled={disabled} onClick={fn}><Icon name={icon} size={20}/></button>}
 return <section className="content-panel browser-page">
  <div className="browser-chrome">
    <div className="browser-name"><Icon name="globe" size={20}/><h2>Browser</h2><button className={"shield-pill "+(state.blocking&&!state.siteAllowed?"protected":"")} onClick={()=>{setCustom(state.custom);setMenu(s=>!s)}}><Icon name="shield" size={16}/>{state.blocking&&!state.siteAllowed?"Protected":"Protection off"}<Icon name="chevron-down" size={13}/></button></div>
    <form className="addressbar" onSubmit={e=>{e.preventDefault();navigate(address)}}>
     <Icon name={state.url.startsWith("https:")&&!editing?"lock":"search"} size={17}/>
     <input aria-label="Address or search" placeholder="Search or enter an address" value={address} onFocus={()=>{editingRef.current=true;setEditing(true)}} onBlur={()=>{editingRef.current=false;setEditing(false);if(!address.trim())setAddress(state.url)}} onChange={e=>setAddress(e.target.value)} type="text" inputMode="url" enterKeyHint="search" autoCapitalize="none" autoCorrect="off" spellCheck={false}/>
     <button className="go-btn" type="submit" aria-label="Go" disabled={!address.trim()}><Icon name="arrow-right" size={18}/></button>
    <button className="browser-control screen-toggle" type="button" aria-label={fullscreen?"Exit full screen":"Enter full screen"} title={fullscreen?"Exit full screen":"Enter full screen"} aria-pressed={fullscreen} onClick={onFullscreen}><Icon name={fullscreen?"restore":"maximize"} size={19}/></button>
    </form>
    <div className="browser-controls">{control("arrow-left","Back",()=>action("back"),!state.back)}{control("arrow-right","Forward",()=>action("forward"),!state.forward)}{control(state.loading?"close":"download-again",state.loading?"Stop loading":"Reload",()=>action(state.loading?"stop":"reload"),!state.url)}{control("globe","Browser home",()=>action("home"),!state.url)}<span className="blocked-count">{state.blocked} blocked</span>{control("add-url","Capture current URL",()=>action("capture"),!state.url)}</div>
    {state.loading&&<div className="browser-loading"><span/></div>}
  </div>
  {menu&&<div className="browser-menu">
   <div className="panel-title"><h2>Browser protection</h2><button className="link-action" onClick={()=>setMenu(false)}>Done</button></div>
   <div className="detail-group"><div className="protection-overview"><div><strong>{state.blocked}</strong><span>Requests blocked on this page</span></div><Icon name="shield" size={28}/></div><p>{state.domainCount} host rules plus known advertising-script filtering. Third-party cookies and new pop-ups are blocked.</p>
    <button className="big-button" disabled={!state.url||!state.blocking} onClick={()=>{action("toggleSite");setMenu(false)}}>{state.siteAllowed?"Re-enable blocking on this site":"Allow ads on this site"}</button>
    <label className="field">Custom blocked domains<textarea rows={4} value={custom} placeholder="ads.example.com" onChange={e=>setCustom(e.target.value)} maxLength={65536}/></label>
    <button className="big-button" onClick={()=>{command({op:"browserCustom",domains:custom});notify("Custom filter rules saved");setMenu(false)}}>Save filters</button>
    <p className="muted">First-party, in-stream and dynamic ads may still appear. Allow a site if blocking breaks it.</p>
   </div>
   <div className="detail-group"><button className="big-button" onClick={()=>{if(confirm("Clear the browser cache and cookies? You may be signed out of websites.")){command({op:"browserClear"});setMenu(false);setAddress("");notify("Browser cache and cookies cleared")}}}>Clear cache &amp; cookies</button></div>
  </div>}
  <div className="browser-viewport" ref={viewport}>
    {!state.url&&!menu&&<div className="browser-start"><BrandTile size={80}/><h2>SpectraDown Browser</h2><p>Browse and send direct download links to SpectraDown.</p><div className="browser-shortcuts"><button className="big-button" onClick={()=>navigate("https://www.google.com")}><Icon name="search" size={20}/> Google</button><button className="big-button" onClick={()=>navigate("https://github.com")}><Icon name="globe" size={20}/> GitHub</button></div><div className="browser-privacy"><Icon name="shield" size={20}/><span>{state.blocking?"Ad & tracker protection enabled":"Ad blocker disabled"}</span></div></div>}
    {!!state.url&&<div className="browser-placeholder" aria-hidden="true"/>}
  </div>
 </section>
}

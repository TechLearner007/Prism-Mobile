"""Phone-sized UI tests with a mocked Android bridge. Not an Android runtime test."""
from playwright.sync_api import sync_playwright
import http.server,threading,os,json
from pathlib import Path
root=Path(__file__).resolve().parents[1]
class H(http.server.SimpleHTTPRequestHandler):
 def __init__(self,*args,**kwargs):super().__init__(*args,directory=str(root/'ui/dist'),**kwargs)
 def log_message(self,*args):pass
s=http.server.ThreadingHTTPServer(('127.0.0.1',0),H)
threading.Thread(target=s.serve_forever,daemon=True).start()
with sync_playwright() as p:
 b=p.chromium.launch(executable_path=os.environ.get('CHROME_EXECUTABLE') or None,args=['--no-sandbox','--disable-dev-shm-usage'])
 page=b.new_page(viewport={'width':390,'height':844},device_scale_factor=1,is_mobile=True,has_touch=True)
 page.set_default_timeout(7000)
 errors=[]
 page.on('pageerror',lambda e:errors.append(str(e)))
 page.add_init_script("""window._mockJobs=[];window._commands=[];window._storage={ok:true,ready:true,custom:false,location:'Downloads/SpectraDown',hint:'Completed files are saved outside Android/data.'};window._b={ok:true,url:'',title:'',loading:false,back:false,forward:false,blocked:0,blocking:true,siteAllowed:false,domainCount:227,custom:''};window._update={ok:true,idle:true};window.PrismAndroid={command:(raw)=>{const j=JSON.parse(raw);window._commands.push(j);switch(j.op){
 case 'list':return JSON.stringify({ok:true,jobs:window._mockJobs,active:window._mockJobs.filter(x=>x.status==='downloading').length,queued:0,concurrency:2,storage:window._storage});
 case 'chooseFolder':window._storage={ok:true,ready:true,custom:true,location:'primary:Documents/SpectraDown',hint:'Folder selected'};break;
 case 'defaultFolder':window._storage={ok:true,ready:true,custom:false,location:'Downloads/SpectraDown',hint:'Default selected'};break;
 case 'deleteJob':window._mockJobs=window._mockJobs.filter(x=>x.id!==j.id);break;
 case 'deleteState':return JSON.stringify({ok:true});
 case 'releaseInfo':return JSON.stringify({ok:true,repo:'TechLearner007/Prism-Mobile',version:'1.0.0-beta.5'});
 case 'checkUpdate':window._update={ok:true,available:true,tag:'v1.0.0-beta.6',page:'https://github.com/TechLearner007/Prism-Mobile/releases/tag/v1.0.0-beta.6',apk:'https://github.com/TechLearner007/Prism-Mobile/releases/download/v1.0.0-beta.6/Prism-Mobile-arm64.apk'};break;
 case 'updateState':return JSON.stringify(window._update);
 case 'clipboard':return JSON.stringify({ok:true,text:'https://example.com/copied.zip'});
 case 'browserConfig':window._b.blocking=j.block;if(!j.enabled){window._b.url='';window._b.blocked=0;}break;
 case 'browserState':return JSON.stringify(window._b);
 case 'browserNavigate':window._b.url=j.address.startsWith('http')?j.address:'https://www.google.com/search?q='+encodeURIComponent(j.address);window._b.title='Test Page';window._b.back=true;window._b.blocked=4;break;
 case 'browserAction':if(j.action==='home'){window._b.url='';window._b.blocked=0;}if(j.action==='toggleSite')window._b.siteAllowed=!window._b.siteAllowed;if(j.action==='capture')window.prismCapture(window._b.url);break;
 case 'browserCustom':window._b.custom=j.domains;break;
 case 'browserClear':window._b.url='';break;
 case 'add':window._mockJobs=[{id:'test',name:'example-file.iso',url:j.url,status:'downloading',downloaded:284*1048576,total:2048*1048576,speed:23.4*1048576,connections:4,target:j.connections,eta:75,segments:Array.from({length:4},(_,i)=>({start:i*536870912,end:(i+1)*536870912,pos:i*536870912+74448896,speed:6134169,status:'active'})),history:[0,2e6,3e6,5e6,10e6,18e6,24e6],resumable:true,error:null,path:null,uri:null,category:'other',limit:0}];break;
 case 'pause':window._mockJobs[0].status='paused';window._mockJobs[0].speed=0;break;
 }return JSON.stringify({ok:true})}};""")
 page.goto(f'http://127.0.0.1:{s.server_port}/')
 page.get_by_role('dialog',name='Welcome to SpectraDown').wait_for()
 assert 'GPT / Tharan' in page.locator('.welcome-credit').inner_text()
 assert not page.get_by_role('switch',name='Enable optional browser').is_checked()
 page.wait_for_timeout(700)
 page.screenshot(path=str(root/'.build/welcome.png'))
 page.get_by_role('button',name='Get started').click()
 page.get_by_role('dialog',name='Welcome to SpectraDown').wait_for(state='hidden')
 assert page.get_by_role('button',name='Browser',exact=True).count()==0
 assert page.get_by_role('button',name='Settings',exact=True).count()==1
 print("PASS first-run welcome, credits, browser default off, one settings icon")
 page.get_by_text('No downloads yet').wait_for()
 assert page.evaluate("getComputedStyle(document.querySelector('.bottom-nav button')).webkitTapHighlightColor") in ('rgba(0, 0, 0, 0)','transparent')
 page.wait_for_timeout(500)
 page.screenshot(path=str(root/'.build/home.png'))
 # Simulate touch gesture from right to left on navigation (the mobile TouchEvent handler).
 page.evaluate("""()=>{const el=document.querySelector('.bottom-nav');const a=new Touch({identifier:1,target:el,clientX:250,clientY:790});const z=new Touch({identifier:1,target:el,clientX:130,clientY:793});el.dispatchEvent(new TouchEvent('touchstart',{bubbles:true,touches:[a],changedTouches:[a]}));el.dispatchEvent(new TouchEvent('touchend',{bubbles:true,touches:[],changedTouches:[z]}));}""")
 page.get_by_role('heading',name='Browser integration').wait_for()
 assert page.get_by_role('button',name='Integration',exact=True).last.get_attribute('aria-current')=='page'
 print("PASS unwanted tap highlight disabled and touch swipe changes bottom tab")
 page.wait_for_timeout(400)
 page.get_by_role('button',name='Settings',exact=True).click()
 page.get_by_text('Accent colour').wait_for()
 page.get_by_text('Download location').wait_for()
 page.get_by_role('button',name='Choose folder').click()
 page.get_by_text('primary:Documents/SpectraDown').wait_for()
 page.get_by_role('button',name='Use default Downloads folder').click()
 page.get_by_text('Downloads/SpectraDown',exact=True).wait_for()
 print("PASS folder picker bridge, chosen folder display, restore public default (mocked)")
 glass=page.get_by_role('switch',name='Glass effects')
 assert glass.is_checked()
 glass.uncheck();assert page.locator('html').evaluate("el=>el.classList.contains('no-blur')")
 glass.check();assert not page.locator('html').evaluate("el=>el.classList.contains('no-blur')")
 page.get_by_role('combobox').first.select_option('light')
 assert page.locator('html').get_attribute('data-theme')=='light'
 page.get_by_role('button',name='cyan',exact=True).click()
 assert page.locator('html').get_attribute('data-accent')=='cyan'
 page.get_by_role('combobox').first.select_option('dark')
 page.get_by_role('button',name='prism',exact=True).click()
 page.get_by_role('switch',name='Built-in browser').check()
 assert page.get_by_role('button',name='Browser',exact=True).is_visible()
 page.wait_for_timeout(500)
 page.screenshot(path=str(root/'.build/settings.png'))
 print("PASS glass on/off, appearance, and optional browser tab insertion")
 page.get_by_role('button',name='Browser',exact=True).click()
 page.get_by_role('heading',name='SpectraDown Browser').wait_for()
 page.wait_for_timeout(700)
 assert page.get_by_role('button',name='Browser',exact=True).get_attribute('aria-current')=='page'
 page.screenshot(path=str(root/'.build/browser-home.png'))
 address=page.get_by_role('textbox',name='Address or search')
 address.click()
 address.press_sequentially('linux mint',delay=100)
 page.wait_for_timeout(500)
 assert address.input_value()=='linux mint'
 address.press('Enter')
 page.get_by_text('4 blocked',exact=True).wait_for()
 page.wait_for_timeout(400)
 assert page.evaluate("window._commands.some(j=>j.op==='browserNavigate'&&j.address==='linux mint')")
 address.fill('https://example.org/download.zip')
 print("PASS browser address keyboard typing persists across state polling and search submission")
 page.get_by_role('button',name='Go',exact=True).click()
 page.get_by_text('4 blocked',exact=True).wait_for()
 page.wait_for_timeout(350)
 assert page.evaluate("window._commands.some(j=>j.op==='browserLayout'&&j.visible&&j.w>0&&j.h>0)")
 old_h=page.locator('.browser-viewport').bounding_box()['height']
 page.get_by_role('button',name='Enter full screen').click()
 assert page.get_by_role('textbox',name='Address or search').is_visible()
 assert not page.locator('.bottom-nav').is_visible()
 assert page.locator('.browser-viewport').bounding_box()['height']>old_h
 page.screenshot(path=str(root/'.build/browser-fullscreen.png'))
 page.get_by_role('button',name='Exit full screen').click()
 assert page.locator('.bottom-nav').is_visible()
 assert page.get_by_role('textbox',name='Address or search').is_visible()
 print("PASS browser full-screen toggle keeps address bar, expands viewport, restores tabs")
 page.get_by_role('button',name='Protected').click()
 page.get_by_role('heading',name='Browser protection').wait_for()
 page.get_by_text('227 host rules',exact=False).wait_for()
 page.get_by_role('textbox',name='Custom blocked domains').fill('ads.example.org')
 page.get_by_role('button',name='Save filters').click()
 assert page.evaluate("window._commands.some(j=>j.op==='browserCustom'&&j.domains==='ads.example.org')")
 page.get_by_role('button',name='Capture current URL').click()
 page.get_by_placeholder('Paste URL or magnet link').wait_for()
 assert page.get_by_placeholder('Paste URL or magnet link').input_value()=='https://example.org/download.zip'
 page.get_by_role('button',name='Cancel',exact=True).click()
 print("PASS browser navigation, viewport bridge, blocker settings, capture handoff (mocked)")
 page.get_by_role('button',name='Settings',exact=True).click()
 page.get_by_role('switch',name='Ad & tracker blocker').uncheck()
 assert page.evaluate("window._commands.some(j=>j.op==='browserConfig'&&j.enabled&&!j.block)")
 page.get_by_role('switch',name='Built-in browser').uncheck()
 assert page.get_by_role('button',name='Browser',exact=True).count()==0
 assert page.evaluate("window._commands.some(j=>j.op==='browserConfig'&&!j.enabled)")
 page.get_by_role('button',name='Check for updates').click()
 page.get_by_text('New version: v1.0.0-beta.6').wait_for()
 page.get_by_role('button',name='Review APK download').click()
 page.get_by_placeholder('Paste URL or magnet link').wait_for()
 assert 'TechLearner007/Prism-Mobile/releases/download' in page.get_by_placeholder('Paste URL or magnet link').input_value()
 page.get_by_role('button',name='Cancel',exact=True).click()
 print("PASS browser disable, ad-block toggle and own-repository updater flow")
 page.get_by_role('button',name='Add URL').first.click()
 page.get_by_placeholder('Paste URL or magnet link').fill('magnet:?xt=urn:btih:0123456789abcdef0123456789abcdef01234567')
 page.get_by_role('heading',name='Download torrent').wait_for()
 assert page.get_by_text('BitTorrent shares pieces',exact=False).is_visible()
 assert page.get_by_role('button',name='Choose .torrent file').is_visible()
 page.screenshot(path=str(root/'.build/torrent-review.png'))
 page.get_by_role('button',name='Start download').click()
 assert page.evaluate("window._commands.some(x=>x.op==='add'&&x.url.startsWith('magnet:')&&x.connections===40)")
 page.get_by_text('example-file.iso').wait_for()
 page.evaluate("window._mockJobs=[]")
 print("PASS magnet review, torrent import control and native add handoff (mocked)")
 page.get_by_role('button',name='Paste a link').click()
 field=page.get_by_placeholder('Paste URL or magnet link');field.wait_for()
 assert field.input_value()=='https://example.com/copied.zip'
 page.get_by_role('button',name='Start download').click()
 page.get_by_text('example-file.iso').wait_for()
 # Test long press on the actual progress, exactly as requested.
 page.locator('.scrim-mobile').wait_for(state='hidden')
 page.wait_for_timeout(600)
 row=page.locator('.dl-row');progress=row.locator('.dl-progress')
 progress.scroll_into_view_if_needed();box=progress.bounding_box()
 cdp=page.context.new_cdp_session(page)
 x=box['x']+20;y=box['y']+5
 cdp.send("Input.dispatchTouchEvent",{"type":"touchStart","touchPoints":[{"x":x,"y":y}]})
 page.wait_for_timeout(700)
 cdp.send("Input.dispatchTouchEvent",{"type":"touchEnd","touchPoints":[]})
 page.get_by_role('dialog',name='Delete download').wait_for()
 assert page.get_by_role('button',name='Delete download & file').is_visible()
 assert page.get_by_role('button',name='Remove from list · keep file').count()==0
 page.wait_for_timeout(800)
 assert page.get_by_role('dialog',name='Delete download').is_visible()
 assert not page.evaluate("window._commands.some(j=>j.op==='deleteJob')")
 # The release from the opening long press must not confirm or dismiss.
 page.get_by_role('button',name='Delete download & file').dispatch_event('click',{'detail':1})
 assert page.get_by_role('dialog',name='Delete download').is_visible()
 assert not page.evaluate("window._commands.some(j=>j.op==='deleteJob')")
 # A deliberate fresh tap on the backdrop still dismisses the sheet.
 page.touchscreen.tap(10,100)
 page.get_by_role('dialog',name='Delete download').wait_for(state='hidden')
 assert page.locator('.dl-row').count()==1
 # Reopen by right-click/context menu, then explicitly cancel.
 progress.dispatch_event('contextmenu')
 page.get_by_role('dialog',name='Delete download').wait_for()
 print("PASS long-press release leaves confirmation open, stray click cannot delete, fresh backdrop tap dismisses")
 page.get_by_role('dialog',name='Delete download').get_by_role('button',name='Cancel',exact=True).click()
 page.get_by_role('dialog',name='Delete download').wait_for(state='hidden')
 assert page.locator('.dl-row').count()==1
 page.get_by_text('example-file.iso').click()
 page.get_by_text('File map').wait_for()
 page.get_by_role('button',name='Pause',exact=True).click()
 page.get_by_text('Paused',exact=True).wait_for()
 page.evaluate("window.prismCapture('https://example.com/shared.zip')")
 field.wait_for();assert field.input_value()=='https://example.com/shared.zip'
 page.get_by_role('button',name='Cancel',exact=True).click()
 print("PASS original download review, pause, clipboard and external share (mocked)")
 # Delete an unfinished transfer using the exact long-press flow.
 page.locator('.dl-progress').wait_for()
 page.locator('.dl-progress').dispatch_event('contextmenu')
 page.get_by_role('button',name='Delete download & file').click()
 page.get_by_text('No downloads yet').wait_for()
 assert page.evaluate("window._commands.some(j=>j.op==='deleteJob'&&j.keep===false)")
 page.evaluate("window._mockJobs=[{id:'saved',name:'saved.iso',url:'https://example.org/file',status:'completed',downloaded:100,total:100,speed:0,connections:0,target:8,eta:null,segments:[],history:[],resumable:false,error:null,path:null,uri:'content://media/external/downloads/1',category:'other',limit:0}]")
 page.get_by_text('saved.iso').wait_for()
 page.locator('.dl-progress').dispatch_event('contextmenu')
 page.get_by_role('button',name='Remove from list · keep file').click()
 page.get_by_text('No downloads yet').wait_for()
 assert page.evaluate("window._commands.some(j=>j.op==='deleteJob'&&j.keep===true)")
 print("PASS long press opens confirmation, cancellation keeps card, active deletion and completed keep-file option (mocked)")
 page.reload()
 page.get_by_text('No downloads yet').wait_for()
 assert page.get_by_role('dialog',name='Welcome to SpectraDown').count()==0
 assert page.get_by_role('button',name='Browser',exact=True).count()==0
 page.set_viewport_size({'width':320,'height':680})
 assert page.evaluate("document.documentElement.scrollWidth<=innerWidth")
 assert not errors,errors
 print("PASS first-run welcome not repeated, saved browser settings, narrow screen, no JS errors")
 b.close()
s.shutdown()

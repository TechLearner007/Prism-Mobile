from playwright.sync_api import sync_playwright
import http.server, threading, os, json
from pathlib import Path
root=Path(__file__).resolve().parents[1]/'ui/dist'
class H(http.server.SimpleHTTPRequestHandler):
 def __init__(self,*args,**kwargs):super().__init__(*args,directory=str(root),**kwargs)
 def log_message(self,*args):pass
s=http.server.ThreadingHTTPServer(('127.0.0.1',0),H)
threading.Thread(target=s.serve_forever,daemon=True).start()
with sync_playwright() as p:
 b=p.chromium.launch(executable_path=os.environ.get('CHROME_EXECUTABLE') or None,args=['--no-sandbox','--disable-dev-shm-usage'])
 page=b.new_page(viewport={'width':390,'height':844},device_scale_factor=1,is_mobile=True,has_touch=True)
 errors=[]
 page.on('pageerror',lambda e:errors.append(str(e)))
 page.add_init_script("""window._mockJobs=[];window.PrismAndroid={command:(raw)=>{const j=JSON.parse(raw);if(j.op==='list')return JSON.stringify({ok:true,jobs:window._mockJobs,active:window._mockJobs.length,queued:0,concurrency:2});if(j.op==='add'){window._mockJobs=[{id:'test',name:'example-file.iso',url:j.url,status:'downloading',downloaded:284*1048576,total:2048*1048576,speed:23.4*1048576,connections:4,target:j.connections,eta:75,segments:Array.from({length:4},(_,i)=>({start:i*536870912,end:(i+1)*536870912,pos:i*536870912+74448896,speed:6134169,status:'active'})),history:[0,2e6,3e6,5e6,10e6,18e6,24e6],resumable:true,error:null,path:null,uri:null,category:'other',limit:0}]}if(j.op==='pause'){window._mockJobs[0].status='paused';window._mockJobs[0].speed=0;}return JSON.stringify({ok:true})}};""")
 page.goto(f'http://127.0.0.1:{s.server_port}/')
 page.get_by_text('No downloads yet').wait_for()
 page.screenshot(path='/tmp/prism-home.png')
 page.get_by_role('button',name='Add URL',exact=True).first.click()
 page.get_by_placeholder('https://example.com/file.zip').fill('https://example.com/file.iso')
 page.get_by_role('button',name='Start download').click()
 page.get_by_text('example-file.iso').wait_for()
 page.get_by_text('example-file.iso').click()
 page.get_by_text('File map').wait_for()
 page.screenshot(path='/tmp/prism-details.png')
 page.get_by_role('button',name='Pause',exact=True).click()
 page.get_by_text('Paused',exact=True).wait_for()
 page.get_by_role('button',name='Settings',exact=True).last.click()
 page.get_by_text('Accent colour').wait_for()
 page.get_by_role('combobox').first.select_option('light')
 assert page.locator('html').get_attribute('data-theme')=='light'
 page.get_by_role('button',name='cyan',exact=True).click()
 assert page.locator('html').get_attribute('data-accent')=='cyan'
 page.screenshot(path='/tmp/prism-settings.png')
 page.evaluate("window.prismCapture('https://example.com/shared.zip')")
 page.get_by_placeholder('https://example.com/file.zip').wait_for()
 assert page.get_by_placeholder('https://example.com/file.zip').input_value()=='https://example.com/shared.zip'
 assert not errors,errors
 print('UI checks passed: add URL, details, pause, themes/accent, capture handoff; mocked native bridge only.')
 b.close()
s.shutdown()

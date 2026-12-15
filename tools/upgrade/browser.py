"""Exercise the original HOJ UI through a loopback proxy and compare optional reference renders."""
import json
import re
import os
import pathlib
import threading
from http.server import SimpleHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import parse_qs, urlsplit
import requests
from playwright.sync_api import sync_playwright

work = pathlib.Path(os.environ['WORK'])
out = work/'evidence'
out.mkdir(exist_ok=True)
site = work/'site'
api='http://127.0.0.1:29688'

class Handler(SimpleHTTPRequestHandler):
    def __init__(self,request,client_address,server):
        super().__init__(request,client_address,server,directory=str(server.site))

    def log_message(self,*args): pass

    def proxy(self):
        headers={k:v for k,v in self.headers.items() if k.lower() in ['authorization','url-type','content-type']}
        body=self.rfile.read(int(self.headers.get('Content-Length',0)))
        res=requests.request(self.command,api+self.path,headers=headers,data=body,timeout=15,allow_redirects=False)
        self.send_response(res.status_code)
        for name in ('Content-Type','Authorization','Refresh-Token'):
            if name in res.headers: self.send_header(name,res.headers[name])
        self.end_headers()
        self.wfile.write(res.content)

    def do_GET(self):
        if self.path.startswith('/api/'): return self.proxy()
        if not urlsplit(self.path).path.startswith(('/assets/', '/favicon.ico')): self.path='/index.html'
        return super().do_GET()

    def do_POST(self):
        if self.path.startswith('/api/'): return self.proxy()
        self.send_error(404)

servers=[]
def serve(folder):
    server=ThreadingHTTPServer(('127.0.0.1',0),Handler)
    server.site=folder
    servers.append(server)
    threading.Thread(target=server.serve_forever,daemon=True).start()
    return 'http://127.0.0.1:'+str(server.server_port)

base=serve(site)
reference=serve(os.environ['UI_BASELINE_SITE']) if os.environ.get('UI_BASELINE_SITE') else None
summary={}
logo_file=os.environ.get('UI_LOGO_FILE')
if logo_file:
    source=pathlib.Path('hoj-vue/src/common/logo.js').read_text()
    logo_url=re.search(r"SITE_LOGO_URL = '([^']+)'",source).group(1)
    summary['logo']='cached original site logo'
with sync_playwright() as engine:
    browser=engine.chromium.launch(executable_path=os.environ.get('CHROMIUM_PATH'))
    errors=[]
    def new_page(host,width=1280):
        page=browser.new_page(viewport={'width':width,'height':844},locale='zh-CN')
        page.on('pageerror',lambda err: errors.append(str(err)[:140]))
        page.route('**/*',lambda route:route.continue_() if route.request.url.startswith(host+'/') else route.abort())
        if logo_file:
            page.route(logo_url,lambda route:route.fulfill(path=logo_file))
        page.set_default_timeout(12000)
        return page

    def login(page):
        page.evaluate('''async () => {
          const r = await fetch('/api/login',{method:'POST',headers:{'Content-Type':'application/json'},
            body:JSON.stringify({username:'student',password:'LocalFixture21'})})
          if (!r.headers.get('Authorization')) throw new Error('login failed')
          localStorage.setItem('token',r.headers.get('Authorization'))
          localStorage.setItem('userInfo',JSON.stringify((await r.json()).data))
        }''')

    def capture(page,name):
        page.wait_for_load_state('networkidle')
        page.evaluate('document.fonts.ready')
        page.evaluate('new Promise(resolve => requestAnimationFrame(() => requestAnimationFrame(() => resolve(true))))')
        assert not page.locator('a[href^="/submissions"], .modern-status').count()
        return page.screenshot(path=str(out/(name+'.png')),full_page=True,animations='disabled')

    rows='#main .vxe-body--row'
    if reference:
        # Alternate old and new builds against identical live data. Use fresh contexts.
        samples={'before':[], 'after':[]}
        for i in range(6):
            order=[('before',reference), ('after',base)]
            for label,host in order[::1 if i%2==0 else -1]:
                page=new_page(host)
                page.goto(host+'/status',wait_until='domcontentloaded')
                page.locator(rows).first.wait_for()
                ready=page.evaluate('performance.now()')
                page.wait_for_load_state('networkidle')
                samples[label].append(page.evaluate("""ready => {
                    const files = performance.getEntriesByType('resource').filter(r => r.name.startsWith(location.origin+'/assets/'))
                    return {rows_ms:ready, assets:files.length, asset_bytes:files.reduce((n,f)=>n+f.encodedBodySize,0)}
                }""",ready))
                page.close()
        (out/'frontend-performance.json').write_text(json.dumps(samples,indent=2))
    cases='.default-list-card .test-detail-item'
    code='.submission-detail code'
    page=new_page(base)
    # Compare relative timestamps against one instant, even at a minute boundary.
    now = page.evaluate('Date.now()')
    page.clock.set_fixed_time(now / 1000)
    try:
        page.goto(base+'/status')
        page.locator(rows).first.wait_for()
        page.locator('#main .el-card__header .el-switch').wait_for()
        if logo_file:
            page.locator('#header .logo img').wait_for()
        current_list=capture(page,'status')
        if reference:
            comparison=new_page(reference)
            comparison.clock.set_fixed_time(now / 1000)
            comparison.goto(reference+'/status')
            comparison.locator(rows).first.wait_for()
            summary['status_identical_png']=current_list==capture(comparison,'baseline-status')
            comparison.close()
        first=page.locator(rows).first
        assert 'P1000' in first.inner_text()
        first.get_by_text('C',exact=True).first.click()
        page.wait_for_url('**/submission-detail/*')
        page.locator(cases).first.wait_for()
        assert not page.locator(code).count()
        summary['guest']='original table and detail, private source hidden'
        login(page)
        page.goto(base+'/submissions/?page=1&pid=P1000&status=0&mine=1')
        page.locator(rows).first.wait_for()
        assert urlsplit(page.url).path=='/status'
        assert parse_qs(urlsplit(page.url).query)=={'problemID':['P1000'],'status':['0'],'onlyMine':['true'],'currentPage':['1']}
        page.locator('#main .el-switch.is-checked').wait_for()
        page.locator(rows).first.get_by_text('C',exact=True).first.click()
        page.wait_for_url('**/submission-detail/*')
        page.locator(code).wait_for()
        assert 'printf' in page.locator(code).inner_text()
        detail=urlsplit(page.url).path
        submit=detail.split('/')[-1]
        assert submit.isdigit()
        summary['authenticated']='original filters, table, detail and source'
        session=page.evaluate("Object.fromEntries(['token','userInfo'].map(k=>[k,localStorage.getItem(k)]))")
        summary['preview_redirects']=['/status',detail]
        for tag,width in [('desktop',1280),('mobile',390)]:
            captures=[]
            for host in [base]+([reference] if reference else []):
                view=new_page(host,width)
                view.add_init_script("for (const [k,v] of Object.entries("+json.dumps(session)+")) localStorage.setItem(k,v)")
                view.goto(host+('/submissions/?id='+submit if host==base else detail))
                view.locator(code).wait_for()
                assert urlsplit(view.url).path==detail
                view.locator(cases).nth(1).wait_for()
                assert view.locator(cases).count()==2
                captures.append(capture(view,tag if host==base else 'baseline-'+tag))
                view.close()
            summary[tag]={'width':width,'cases':2}
            if reference:
                summary[tag]['identical_png']=captures[0]==captures[1]
        page.evaluate('localStorage.clear()')
        for path,selector in [('/home','.home-top .welcome-card'),('/problem','.problem-list-title'),
                              ('/contest','.filter-row'),('/admin/login','form.login-container')]:
            page.goto(base+path)
            page.locator(selector).first.wait_for()
            capture(page,path[1:].replace('/','-'))
            summary[path]='original page loaded'
        assert not errors,errors
        if reference:
            assert summary['status_identical_png'] and all(summary[k]['identical_png'] for k in ('desktop','mobile')), summary
    except Exception:
        page.screenshot(path=str(out/'failure.png'))
        print('Failed at',urlsplit(page.url).path,errors,flush=True)
        raise
    finally:
        for server in servers: server.shutdown()
        browser.close()
(out/'browser.json').write_text(json.dumps(summary,indent=2)+'\n')
print(summary)

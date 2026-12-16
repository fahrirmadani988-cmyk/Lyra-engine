"""Run after npm run build with Chromium and Python playwright installed."""
from playwright.sync_api import sync_playwright
import json,sys,os,shutil,tempfile,functools
from http.server import ThreadingHTTPServer,SimpleHTTPRequestHandler
from threading import Thread
from pathlib import Path
with tempfile.TemporaryDirectory() as tmp,sync_playwright() as pw:
 shutil.copyfile('dist/index.html',tmp+'/index.html')
 server=ThreadingHTTPServer(('127.0.0.1',0),functools.partial(SimpleHTTPRequestHandler,directory=tmp))
 Thread(target=server.serve_forever,daemon=True).start()
 root='http://127.0.0.1:'+str(server.server_port)
 b=pw.chromium.launch(executable_path=shutil.which("chromium"),args=['--enable-unsafe-swiftshader','--use-angle=swiftshader'])
 p=b.new_page(viewport={'width':1260,'height':750},has_touch=True,ignore_https_errors=True)
 p.set_default_timeout(11000)
 errors=[]
 p.on("pageerror",lambda e:errors.append(str(e)))
 p.goto(os.environ.get('SITE',root))
 rows=lambda:p.locator('.line').count()
 assert p.title()=="Lyra Engine"
 assert p.inner_text("#brand")=="Lyra Engine"
 assert rows()==31
 c=p.click
 c('#play');p.wait_for_timeout(300);p.keyboard.down('d');p.wait_for_timeout(550);p.keyboard.up('d');c('#pause');c('#step')
 assert p.locator('#hud').is_visible()
 c('#play');assert not p.locator('#hud').is_visible()
 assert p.locator('#objName').input_value()=='Rumi'
 p.get_by_text("Kubus",exact=True).last.click()
 assert rows()==32
 c('#timelineTab');c('#key')
 p.locator('#time').focus();p.keyboard.press('End')
 t=p.locator('.fields input').first;t.fill('5');t.press('Tab')
 assert p.locator('#marks b').count()==2
 c('#dup');assert rows()==33
 c('#undo');assert rows()==32
 c('#redo');assert rows()==33
 c('#del')
 with p.expect_download() as d:c('#save')
 data=json.loads(Path(d.value.path()).read_text())
 assert len(data["objects"][-1]["keys"])==2
 assert data["objects"][-1]["keys"][-1]["pos"][0]==5
 c("#file");c('#option0');assert rows()==0
 with p.expect_file_chooser() as chooser:c("#file");c("#option3")
 chooser.value.set_files(d.value.path())
 p.wait_for_function('()=>document.querySelectorAll(".line").length===32')
 print("Play, pause, stop, add, animation, inspector, undo/redo, save and import OK")
 p.set_viewport_size(dict(width=800,height=360))
 p.tap("#treeToggle");assert p.locator("#left").is_visible()
 p.tap('#detailToggle');assert p.locator("#right").is_visible()
 p.tap("#detailToggle");p.tap("#play");p.tap('#jump');p.wait_for_timeout(300);p.tap('#play')
 if os.getenv('SITE'):
  p.tap('#mcp');p.tap('#newCode')
  p.wait_for_function("()=>document.querySelector('#code').value.length===48",timeout=20000)
  p.wait_for_timeout(400);p.tap('#test')
  p.get_by_text("Terhubung · 5 alat tersedia").wait_for(timeout=16000)
  assert "tools/list" in p.inner_text("#activity")
  p.tap('#share');p.get_by_text('Salinan scene dibagikan ke sesi ini.').wait_for(timeout=16000)
  p.tap('#revoke');p.get_by_text('Koneksi ditutup').wait_for(timeout=16000)
  p.tap('#close');print('Live MCP pair, tools, logs, share and revoke OK')
 with p.expect_download() as d:
  c("#build");c('#option0')
 d.value.save_as(tmp+'/game.html')
 p.goto(root+'/game.html')
 assert p.locator("#hud").is_visible()
 assert not p.locator("header").is_visible()
 p.tap('#jump');p.wait_for_timeout(380);p.tap("#restart")
 assert not errors,errors
 print("Mobile and standalone game OK")
 b.close();server.shutdown()

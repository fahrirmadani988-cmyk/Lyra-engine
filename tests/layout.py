from playwright.sync_api import sync_playwright
with sync_playwright() as pw:
    b=pw.chromium.launch(executable_path='/usr/bin/chromium',args=['--no-sandbox'])
    for w,h in ((390,804),(320,568),(412,890),(800,367)):
        p=b.new_page(viewport={"width":w,"height":h})
        errors=[]
        p.on("pageerror",lambda e:errors.append(str(e)))
        p.add_init_script('window.calls=[];window.Device={send:(...a)=>calls.push(a)}')
        p.goto('http://127.0.0.1:8981')
        assert not errors,errors
        p.screenshot(path=f'build/phone-{w}.png')
        print(w,p.evaluate('document.querySelector("main").scrollHeight-document.querySelector("main").clientHeight'))
        p.get_by_label('Pengaturan').click()
        p.screenshot(path=f'build/settings-{w}.png')
        p.locator('[data-switch="wake"]').click()
        assert p.evaluate('calls.pop()[0]')=='wake'
        p.locator('#settings [data-back]').click()
        p.locator('#home [data-page="security"]').click()
        p.locator('#auto').click()
        p.locator('#pick').click()
        assert p.evaluate('calls.pop()')==['scan','auto']
        p.evaluate('backPage()')
        p.locator('#input').fill('Halo')
        p.locator('#send').click()
        assert p.evaluate('calls.pop()')==['ask','Halo']
        p.evaluate("""receive("user","Halo");receive("busy");receive("reply","<img onerror=alert(1)>","AI")""")
        assert p.locator('#lines img').count()==0
        p.locator('#reset').click()
        p.locator('#confirm [data-action="new"]').click()
        assert p.evaluate('calls.pop()[0]')=='new'
        p.evaluate('receive("clear")')
        assert p.locator('#home').is_visible()
        assert not errors,errors
        p.evaluate("""receive('state','false','false','true','false','false','false','true','false','false','false','false')""")
        assert p.locator('#setup').is_visible()
        p.screenshot(path=f'build/setup-{w}.png')
        for action in ('role','preview','activate','wake'):
            p.locator('#setup [data-action="'+action+'"]').click()
            assert p.evaluate('calls.pop()[0]')==action
        p.evaluate("""receive('roleHelp')""")
        assert p.locator('#roleHelp').is_visible()
        p.evaluate("""receive('state','true','true','true','false','true','false','true','false','true','false','false')""")
        assert not p.locator('#roleHelp').is_visible()
        p.locator('#setup .primary').click()
        assert p.evaluate('calls.pop()[0]')=='introSeen'
        assert 'Aktif' in p.locator('#listenStatus').inner_text()
        p.screenshot(path=f'build/active-{w}.png')
        p.evaluate("receive('assist')")
        p.locator('#startTalk').click()
        assert p.evaluate('calls.pop()[0]')=='mic'
        assert not errors,errors
        p.close()

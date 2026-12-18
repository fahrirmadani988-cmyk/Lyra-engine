from playwright.sync_api import sync_playwright

with sync_playwright() as pw:
    browser=pw.chromium.launch(executable_path='/usr/bin/chromium',args=['--no-sandbox'])
    for w,h in [(390,804),(320,568),(800,367)]:
        p=browser.new_page(viewport=dict(width=w,height=h))
        p.set_default_timeout(5000)
        p.add_init_script("window.calls=[];window.Device={send:(key)=>calls.push(key)}")
        p.goto('http://127.0.0.1:8981')
        p.evaluate("""receive('version','1.4.1');receive('state','false','false','true','false','false','true','true','false','false','false','false')""")
        p.locator('#oldFound').click()
        assert p.locator('#legacySection').is_visible()
        p.screenshot(path=f'build/migration-{w}.png')
        for action in ('adminSettings','legacyDetails','appDetails'):
            p.locator('[data-action="'+action+'"]').click()
            assert p.evaluate('calls.pop()')==action
        p.evaluate("""receive('state','false','false','true','true','true','false','true','false','false','true','false')""")
        assert p.locator('#legacySection').is_hidden()
        p.locator('#stopServices').click()
        assert p.evaluate('calls.pop()')=='stopServices'
        p.evaluate('closePages()')
        p.get_by_label('Pengaturan').click()
        p.locator('#settings [data-page="manage"]').click()
        assert p.locator('#thisVersion').inner_text()=='Jabar Asisten 1.4.1'
        assert p.locator('[data-switch=admin]').count()==0
        p.evaluate("closePages();receive('voiceOptions','true','false')")
        p.locator('#listening').click()
        p.evaluate("receive('level','84')")
        assert p.locator('#meter .hot').count()>0
        assert p.locator('#voicePanel').evaluate('e=>e.scrollWidth<=e.clientWidth')
        p.screenshot(path=f'build/voice-{w}.png')
        for key,action in [('spoken','quiet'),('bgChat','bgChat'),('sensitive','sensitive')]:
            p.locator('[data-switch='+key+']').click()
            assert p.evaluate('calls.pop()')==action
        p.close()
        print(w,'Install management actions verified')

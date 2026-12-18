from playwright.sync_api import sync_playwright
with sync_playwright() as pw:
    browser=pw.chromium.launch(executable_path='/usr/bin/chromium',args=['--no-sandbox'])
    for width,height in [(390,804),(320,568),(800,367)]:
        errors=[]
        p=browser.new_page(viewport=dict(width=width,height=height))
        p.set_default_timeout(4000)
        p.on("pageerror",lambda e:errors.append(str(e)))
        p.add_init_script("""window.Device={send:(action,value)=>{
          if(action==='theme'){
            sessionStorage.choice=value;
            receive("theme",value,value==='system'?'dawn':value)
          }
        }};window.addEventListener("load",()=>{
            if(sessionStorage.choice)Device.send('theme',sessionStorage.choice)
        })""")
        p.goto('http://127.0.0.1:8981')
        assert not errors,errors
        p.evaluate("receive('state','false','false','true','false','false','false','true','false','false','true','false','true','system')")
        assert 'internet' in p.locator('#setupWake').inner_text()
        for theme in ['glass','dawn','forest','oled','system']:
            p.get_by_label('Pengaturan').click()
            p.locator('[data-page=themes]').click()
            if theme=='system':
                p.locator('#systemTheme').click()
                assert p.locator('#systemTheme').get_attribute('aria-checked')=='true'
            else:
                p.locator('[data-theme='+theme+']').click()
                assert p.locator('[data-theme='+theme+']').get_attribute('aria-checked')=='true'
            assert p.evaluate("document.querySelector('#themes').scrollWidth <= innerWidth")
            if width==390 or theme=='glass':p.screenshot(path=f'build/picker-{width}-{theme}.png')
            p.locator('#themes [data-back]').click()
            p.locator('#settings [data-back]').click()
            p.reload()
            assert p.evaluate("document.documentElement.dataset.look")==('dawn' if theme=='system' else theme)
            assert p.evaluate("document.querySelector('main').scrollHeight<=document.querySelector('main').clientHeight + 1")
            p.screenshot(path=f'build/{theme}-{width}.png')
            if theme=='system':
                p.evaluate("receive('theme','system','glass')")
                assert p.evaluate("document.documentElement.dataset.look")=='glass'
        assert not errors,errors
        print(width,'theme choices, navigation and restoration from mocked preference OK')
        p.close()

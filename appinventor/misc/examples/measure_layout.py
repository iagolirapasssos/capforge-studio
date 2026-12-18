# Measures the real height of each top-level block of every example in the editor (local site on
# port 8765, Playwright + Chromium) and writes layout.json, which dsl.py uses to stack blocks
# without overlaps. Run it after changing examples, then run gen.py again.
import os
import sys
import asyncio, sys, re, json
from playwright.async_api import async_playwright
IDS = sys.argv[1:]
async def main():
    async with async_playwright() as p:
        ctx = await p.chromium.launch_persistent_context("/tmp/aiprof_lay", executable_path="/tmp/chromium",
            args=["--no-sandbox"], viewport={"width":1400,"height":900})
        page = ctx.pages[0]; logs=[]
        page.on("pageerror", lambda e: logs.append(str(e)[:200]))
        page.on("console", lambda m: logs.append('C:'+m.text[:200]) if m.type=='error' else None)
        await page.goto("http://localhost:8765/"); await page.wait_for_timeout(15000)
        await page.locator("[aria-label='Project menu']").first.click(); await page.wait_for_timeout(700)
        items = await page.evaluate("Array.from(document.querySelectorAll('.gwt-MenuItem,[role=menuitem]')).filter(e=>e.offsetParent).map(e=>e.textContent.trim())")
        print("project menu:", items, flush=True)
        await page.get_by_text("Examples", exact=True).first.click(); await page.wait_for_timeout(1500)
        n = await page.evaluate("document.querySelectorAll('.cf-ex-open').length")
        print("cards:", n, flush=True)
        await page.screenshot(path="ex_gallery.png")
        ids = IDS or await page.evaluate("Array.from(document.querySelectorAll('.cf-ex-open')).map(b=>b.dataset.example)")
        await page.keyboard.press("Escape")
        res = {}
        for eid in ids:
            logs.clear()
            await page.evaluate("CapForgeExamples.open()"); await page.wait_for_timeout(600)
            await page.locator(f".cf-ex-open[data-example='{eid}']").click()
            await page.wait_for_timeout(7000)
            # New name prompt if collision
            if await page.locator(".ode-DialogBox:visible").count():
                print(eid, "dialog:", (await page.locator(".ode-DialogBox:visible").first.inner_text())[:120])
            await page.screenshot(path="ex_after.png")
            print("projects:", await page.evaluate("Array.from(document.querySelectorAll('.ode-ProjectRowName, .ode-ProjectNameLabel')).map(e=>e.textContent).slice(0,8)"), logs[:4], flush=True)
            await page.get_by_text("Blocks", exact=True).first.click(); await page.wait_for_timeout(3500)
            info = await page.evaluate("""() => {
              var ws = Blockly.common.getMainWorkspace();
              var out = {}; ws.getTopBlocks(false).forEach(b => { out[b.id] = Math.ceil(b.getHeightWidth().height); });
              return out; }""")
            order = await page.evaluate("async (id) => { const d = await (await fetch('static/examples/examples.json')).json(); const x = d.examples.find(e => e.id==id).bky; return Array.from(Blockly.utils.xml.textToDom(x).children).filter(c=>c.tagName=='block').map(c=>c.getAttribute('id')); }", eid)
            info = [info.get(i, 0) for i in order]
            res[eid] = info
            print(eid, len(info), logs[:2], flush=True)
            await page.get_by_text("Designer", exact=True).first.click(); await page.wait_for_timeout(1500)
            if eid == ids[0]: await page.screenshot(path="ex_designer.png")
        lay = {}
        lay = res
        json.dump(lay, open('os.path.join(os.path.dirname(os.path.abspath(__file__)), "layout.json")','w'), sort_keys=True, separators=(',', ':'))
        await ctx.close()
asyncio.run(main())

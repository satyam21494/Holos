/* Run against the local demo-seed server. Credentials come from the environment. */
const { chromium } = require('playwright');
const fs = require('node:fs');
const path = require('node:path');
const base = process.env.HOLOS_AUDIT_URL || 'http://127.0.0.1:8084';
if (!['localhost', '127.0.0.1'].includes(new URL(base).hostname)) throw new Error('Local audit only');
const output = process.env.HOLOS_AUDIT_OUTPUT || '/tmp/holos-ui-audit';
const widths = (process.env.HOLOS_AUDIT_WIDTHS || '1440,1024,390').split(',').map(Number);
const routes = ['signin', 'dashboard', 'console', 'graph-editor', 'voice-demo', 'knowledge', 'operations', 'integrations', 'settings', 'sms-registration', 'inbox', 'billing', 'models', 'live-calls', 'api-docs'];
const tabs = {
  signin: ['data-signin-mode', ['workspace', 'platform']],
  operations: ['data-surface', ['analytics', 'alerting', 'simulation', 'qa', 'contacts', 'chat', 'folders']],
  integrations: ['data-view', ['connectors', 'tools', 'credentials', 'activity', 'analysis']],
  'sms-registration': ['data-dlt-view', ['registration', 'senders', 'templates', 'readiness', 'history']],
};

async function measure(page) {
  return page.evaluate(() => {
    const texts = [], walker = document.createTreeWalker(document.body, NodeFilter.SHOW_TEXT);
    let node;
    while ((node = walker.nextNode())) {
      const el = node.parentElement;
      if (!node.textContent.trim() || el.closest('script,style,option,svg,.react-flow,[hidden],[aria-hidden="true"],.sr-only,.visually-hidden')) continue;
      if (getComputedStyle(el).visibility !== 'visible') continue;
      const closed = el.closest('details:not([open])');
      if (closed && !closed.querySelector('summary')?.contains(el)) continue;
      const range = document.createRange(); range.selectNodeContents(node);
      for (const raw of range.getClientRects()) {
        const r = {left:raw.left,right:raw.right,top:raw.top,bottom:raw.bottom};
        for (let parent = el; parent && parent !== document.body; parent = parent.parentElement) {
          const css = getComputedStyle(parent), box = parent.getBoundingClientRect();
          if (/hidden|auto|scroll|clip/.test(css.overflowX)) { r.left=Math.max(r.left,box.left); r.right=Math.min(r.right,box.right); }
          if (/hidden|auto|scroll|clip/.test(css.overflowY)) { r.top=Math.max(r.top,box.top); r.bottom=Math.min(r.bottom,box.bottom); }
        }
        if (r.right-r.left>1 && r.bottom-r.top>1) texts.push({el,r,text:node.textContent.trim().slice(0,100)});
      }
    }
    texts.sort((a,b)=>a.r.top-b.r.top);
    const collisions=[];
    for(let i=0;i<texts.length;i++) for(let j=i+1;j<texts.length;j++) {
      const a=texts[i], b=texts[j];
      if(b.r.top >= a.r.bottom-4) break;
      if(a.el===b.el) continue;
      const overlay='.status-toast,.voice-tour-overlay,.onboarding-overlay,dialog';
      if(a.el.closest(overlay)!==b.el.closest(overlay)) continue;
      if(Math.min(a.r.right,b.r.right)-Math.max(a.r.left,b.r.left)>3 && Math.min(a.r.bottom,b.r.bottom)-Math.max(a.r.top,b.r.top)>4) {
        collisions.push([a.text,b.text]);
      }
    }
    return {overflow:Math.max(0,document.documentElement.scrollWidth-innerWidth),collisions:collisions.slice(0,30),textCount:texts.length,rows:document.querySelectorAll('tbody tr').length,cls:window.auditCLS || 0};
  });
}

(async () => {
  fs.mkdirSync(output,{recursive:true});
  const browser=await chromium.launch({headless:true,channel:'chrome'}), results=[];
  try {
    const auth=await browser.newContext();
    if(process.env.HOLOS_AUDIT_USER) {
      const p=await auth.newPage(); await p.goto(base+'/signin.html');
      await p.locator('#mode-platform').click(); await p.locator('#account').fill(process.env.HOLOS_AUDIT_USER);
      await p.locator('#secret').fill(process.env.HOLOS_AUDIT_PASSWORD || '');
      await p.locator('#signin-submit').click(); await p.waitForTimeout(500);
      const session=await (await auth.request.get(base+'/api/session')).json();
      if(!session.authenticated) throw new Error('Audit sign-in failed');
    }
    const storage=await auth.storageState(); await auth.close();
    for(const width of widths) for(const theme of ['dark','light']) {
      const context=await browser.newContext({viewport:{width,height:960},reducedMotion:'reduce',storageState:storage});
      await context.addInitScript(({theme,tenant})=>{
        localStorage.setItem('holos-theme',theme); localStorage.setItem('holos-tenant',tenant);
        localStorage.setItem('holos-voice-tour-seen','1'); window.auditCLS=0;
        localStorage.setItem('holos-graph-editor-onboarded','1');
        new PerformanceObserver(l=>l.getEntries().forEach(e=>{if(!e.hadRecentInput)window.auditCLS+=e.value})).observe({type:'layout-shift',buffered:true});
      },{theme,tenant:process.env.HOLOS_AUDIT_TENANT || 'sahyadri-group'});
      const page=await context.newPage();
      for(const route of routes) {
        await page.goto(base+'/'+route+'.html'); await page.waitForTimeout(1200);
        if(route==='graph-editor') {
          await page.getByPlaceholder('acme-bank',{exact:true}).fill(process.env.HOLOS_AUDIT_TENANT || 'sahyadri-group');
          await page.getByRole('button',{name:'List',exact:true}).click();
          await page.waitForTimeout(500);
          const agent=page.locator('.agent-sidebar select').first();
          if(await agent.locator('option').count()>1){await agent.selectOption({index:1});await page.waitForTimeout(600);}
        }
        const [attribute,views]=tabs[route] || ['', ['default']];
        for(const view of views) {
          if(attribute) {await page.locator('button['+attribute+'="'+view+'"]').click(); await page.waitForTimeout(400);}
          const result={route,view,width,theme,...await measure(page)}; results.push(result);
          fs.writeFileSync(path.join(output,'results.json'),JSON.stringify(results,null,2));
          if(result.collisions.length || result.overflow || (width===1440 && theme==='light')) await page.screenshot({path:path.join(output,[route,view,width,theme].join('-')+'.png'),fullPage:false});
        }
      }
      await context.close();
    }
    console.log(JSON.stringify({checks:results.length,findings:results.filter(r=>r.overflow || r.collisions.length)},null,2));
  } finally {await browser.close();}
})().catch(error=>{console.error(error.message);process.exitCode=1});

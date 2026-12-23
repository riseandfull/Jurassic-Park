/** 用本机独立的无头浏览器检查离线交付文件，无需登录且不访问外网。 */
const {chromium}=require('./manual-tests/node_modules/playwright-core')
const path=require('node:path'), fs=require('node:fs')
const assert=require('node:assert/strict')
const {pathToFileURL}=require('node:url')
async function run(){
 const browser=await chromium.launch({executablePath:'C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe',headless:true,args:['--disable-background-networking','--disable-gpu']})
 try{
  for(const width of [1280,388]){
   const ctx=await browser.newContext({offline:true,viewport:{width,height:860}})
   const p=await ctx.newPage()
   const errors=[]
   p.on('pageerror',e=>errors.push(e.message))
   const html=path.resolve(__dirname,process.argv[2]||'交付候选','Jurassic-1.16.5-升级手册.html')
   await p.goto(pathToFileURL(html).href,{waitUntil:'load'})
   const hasRoom=()=>p.evaluate(()=>document.documentElement.scrollWidth<=innerWidth)
   assert(await hasRoom())
   const shot=key=>p.screenshot({path:path.resolve(__dirname,'manual-tests',key+'-'+width+'.png')})
   await shot('cover')
   const visible=sel=>p.locator(sel).evaluateAll(elems=>elems.filter(el=>el.getClientRects().length>0&&getComputedStyle(el).visibility==='visible').length)


   assert.equal(await visible('#mods details'),62)
   assert.equal(await visible('#shaders tbody tr'),84)
   await p.locator('nav a[href="#mods"]').click()
   await p.locator('#mq').fill('jurassicraft 物种')
   assert.equal(await visible('#mods details'),1)
   await p.locator('details:not([hidden]) summary').click()
   assert.equal(await visible('#mods details[open] .body'),1)
   assert(await hasRoom())
   await shot('species')
   await p.locator('#kind').selectOption('官方拆分')
   assert.equal(await visible('#mods details'),0)
   await p.locator('#clear').click()
   assert.equal(await visible('#mods details'),62)
   await p.locator('#kind').selectOption('官方拆分')
   assert.equal(await visible('#mods details'),1)
   await p.locator('#sq').fill('chocapic')
   const n=await visible('#shaders tbody tr')
   assert(n>0&&n<84)
   await p.locator('#sclear').click()
   assert.equal(await visible('#shaders tbody tr'),84)
   assert(await hasRoom())
   assert.deepEqual(errors,[])
   console.log(width,'像素',n,'个 Chocapic 来源，检索、展开、分类、重置、无溢出均正常')
   await ctx.close()
  }
 }finally{await browser.close()}
}
run().catch(e=>{console.error(e);process.exitCode=1})


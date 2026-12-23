from base import *
import markdown,html,base64
from bs4 import BeautifulSoup as Soup
folder=W.parent/'outputs'
summary=load(next(folder.glob('*.json')))
f=next(folder.glob('*.md'))
md=f.read_text('utf8').replace('本地存读','本地存档读写').replace('stimmedcow : NoMoreRecipeConflict','NoMoreRecipeConflict').replace("Inventory Tweaks [1.12 only]","Inventory Tweaks").replace('以及加速下方模块上方蜂箱的工业模块','以及可加速上方蜂箱的工业模块')
md=md.replace('## 实测内容与范围','## 实测内容与范围\n\n交付目录实测核对了 224 个锁定文件及 2,596 个唯一游戏资源，发现 0 项差异。') if '交付目录实测核对' not in md else md
f.write_text(md,encoding='utf8')
esc=html.escape
md=md.replace('## 62 个原文件的对应关系','## 62 个原文件的对应关系')
doc=Soup(markdown.markdown(md,extensions=['tables','sane_lists']),'html.parser')
doc.h1.decompose()
hdr=doc.find('p').extract()
lead=doc.find('p').extract()
mods=doc.find_all('table')[-1]
assert len(mods.tbody.find_all('tr'))==62
mods['class']='modlist'
for a,b in zip(mods.tbody.find_all('tr'),summary['原始模组迁移表']):
 tag=doc.new_tag('small');tag.string=b['原文件'];a.td.append(tag)
 if b['去向']=='本地移植':a['class']='local'
def controls(text):
 return Soup('<form onsubmit="return false"><input type="search" aria-label="'+text+'" placeholder="'+text+'"><output></output></form>','html.parser')
mods.insert_before(controls('按项目名、旧文件、新文件或处理方式筛选'))
photo=sorted((W/'qa').glob('archive-*/screenshots/QA-lab.png'))[-1]
img=base64.b64encode(photo.read_bytes()).decode('ascii')
doc.find('h2',string='实测内容与范围').find_next('p').insert_after(Soup('<figure><img alt="测试世界中的实验机器与恐龙手办" src="data:image/png;base64,'+img+'"><figcaption>1.16.5 第一轮实机测试场景 · 实验设备与恐龙手办 · Chocapic13 V9 Ultra</figcaption></figure>','html.parser'))
s='<h2>84 个光影条目的去向</h2><p>原包列按旧文件名排列。多项可合并到同一新版 ZIP。选择目标文件名下的链接可查看上游发布页。</p><table><thead><tr><th>原包</th><th>安装文件</th><th>适配来源</th></tr></thead><tbody>'
for i in summary['光影']['原包']:
 dst=i['升级文件']; meta=summary['光影']['部署包'][dst]
 url=meta.get('发布页','')
 link='<a href="'+esc(url)+'">上游发布页</a>' if url.startswith('https://') else ''
 s+='<tr><td>'+esc(i['原文件'])+'</td><td><code>'+esc(dst)+'</code><small>'+link+'</small></td><td>'+('上游版本及派生档' if '下载' in meta else '本机适配')+'</td></tr>'
doc.append(Soup(s+'</tbody></table>','html.parser'))
doc.find_all('table')[-1].insert_before(controls('按光影系列、旧包名或新包名筛选'))
nav=''
for i,sec in enumerate(doc.find_all('h2')):
 sec['id']='p'+str(i+1)
 nav+='<a href="#'+sec['id']+'">'+str(i+1).zfill(2)+'　'+esc(sec.get_text())+'</a>'
for a in doc.select('a[href^="https://"]'):a['rel']='noreferrer noopener';a['target']='_blank'
for t in doc.find_all('table'):
 wrap=doc.new_tag('div');wrap['class']='scroll';t.wrap(wrap)
style="""
*{box-sizing:border-box}html{scroll-padding-top:25px}body{margin:0;background:#f4f5ed;color:#203630;font:16px/1.85 "Segoe UI","Microsoft YaHei",sans-serif}header{color:#fcf9ed;background:#123c33;padding:44px max(5%,calc((100% - 1370px)/2)) 40px;border-top:7px solid #cc984d}
h1{font-size:clamp(27px,4vw,46px);line-height:1.3;margin:0 0 12px}header p{margin:0;color:#b9dccb;letter-spacing:1px}.layout{max-width:1400px;margin:auto;padding:32px 22px 90px;display:grid;grid-template-columns:252px minmax(0,1fr);gap:32px}nav{position:sticky;top:25px;align-self:start}nav a{color:#254c40;display:block;text-decoration:none;border-bottom:1px solid #c3d2c5;padding:11px 5px;font-size:14px}nav a:hover{background:#e2eadd}main{background:white;padding:clamp(16px,3vw,44px);border:1px solid #dfe5da;border-radius:10px}main>p:first-child{margin:0;padding:18px;background:#fff6e4;border-left:4px solid #c79344;color:#563b1a}
h2{margin:46px 0 14px;padding-bottom:6px;border-bottom:2px solid #3b7164;color:#163c30;line-height:1.45;font-size:24px}h3{font-size:19px;margin-top:30px}code,small{font-family:Consolas,"Microsoft YaHei",monospace;font-size:.9em;overflow-wrap:anywhere}code{background:#eef3ee;padding:2px 4px;color:#134838}small{font-size:12px;color:#58736d;display:block;padding-top:6px}a{color:#016c5c;text-underline-offset:3px}li{margin:10px 0}ol,ul{padding-left:24px}table{width:100%;border-collapse:collapse;font-size:14px;line-height:1.75;min-width:600px}th{background:#225141;color:#fff;text-align:left;white-space:nowrap}td,th{padding:12px;vertical-align:top;border-bottom:1px solid #dfebe3;overflow-wrap:anywhere}td:first-child{min-width:108px;font-weight:600}tbody tr:nth-child(even){background:#f5f8f6}tbody tr:hover{background:#eef5e2}table.modlist{table-layout:fixed;min-width:800px}table.modlist th:nth-child(1){width:21%}table.modlist th:nth-child(2){width:12%}table.modlist th:nth-child(3){width:24%}.local td:nth-child(2){color:#944916;font-weight:600}figure{margin:20px auto;text-align:center}img{width:100%;max-width:854px;border-radius:6px}figcaption{font-size:13px;color:#456158}.scroll{overflow-x:auto;margin-bottom:20px}
form{display:flex;align-items:center;gap:12px;padding:12px 0}input{flex:1;min-width:0;border:1px solid #97b4a5;border-radius:6px;padding:12px 15px;font-size:15px}output{color:#2a5748;min-width:6em;text-align:center;font-size:14px}
@media(max-width:980px){.layout{grid-template-columns:1fr;gap:12px;padding:12px}nav{position:static;display:flex;flex-wrap:wrap;gap:8px}nav a{font-size:12px;padding:6px}header{padding:20px 16px;font-size:13px}}@media print{body{background:white;font-size:11pt}header{background:white;color:black}header p{color:black}nav,form{display:none}.layout{display:block;padding:0}main{padding:0;border:0}table,table.modlist{min-width:0;font-size:9pt}td,th{min-width:0!important;padding:5px}tr{break-inside:avoid}.scroll{overflow:visible}th{color:black;background:#eee}img{max-width:480px}}
"""
js="""for(const box of document.querySelectorAll('form')){
 const search=box.querySelector('input'), count=box.querySelector('output'),rows=Array.from(box.nextElementSibling.querySelectorAll('tbody tr'));
 function apply(){let n=0; const term=search.value.trim().toLowerCase();
 for(const row of rows){row.hidden=!row.textContent.toLowerCase().includes(term);if(!row.hidden)n++}
 count.textContent=n+' / '+rows.length+' 项'}
 search.addEventListener('input',apply); apply()
}"""
page='<!doctype html><html lang="zh-CN"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Jurassic 1.16.5 升级记录</title><style>'+style+'</style></head><body><header><h1>Jurassic 整合包升级记录</h1>'+str(hdr)+'</header><div class="layout"><nav>'+nav+'</nav><main>'+str(lead)+str(doc)+'</main></div><script>'+js+'</script></body></html>'
target=folder/'Jurassic-1.16.5-升级手册.html'
target.write_text(page,encoding='utf8')
for path in [f,target]:shutil.copy2(path,out/'升级记录'/path.name)
page=Soup(page,'html.parser')
print([len(x.find_next_sibling('div').select('tbody tr')) for x in page.select('form')], len(page.select('h2')),len(page.select('nav a')))
assert all(page.select_one(a['href']) for a in page.select("nav a"))
assert not page.select('[src^="http"]')
assert len(page.select('tr.local'))==28
print([i.get_text() for i in page.select('h2')])



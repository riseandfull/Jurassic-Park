import pathlib, requests, concurrent.futures as pool, json, urllib.parse
P=pathlib.Path("net"); P.mkdir(exist_ok=True)
targets = {"choco":"https://www.curseforge.com/minecraft/shaders/chocapic13-shaders/files/all","cfwc":"https://api.cfwidget.com/minecraft/shaders/chocapic13-shaders","cws":"https://api.cfwidget.com/minecraft/shaders/sildurs-vibrant-shaders","sildur":"https://api.modrinth.com/v2/project/sildurs-vibrant-shaders/version","bsl":"https://api.modrinth.com/v2/project/bsl-shaders/version","rr36":"https://rre36.com/rre36s-shaders","tril":"https://www.curseforge.com/minecraft/shaders/trilitons-shaders/files/all","seus":"https://www.sonicether.com/seus/","kuda":"https://dedelner.net/kuda-shaders/","sildurweb":"https://sildurs-shaders.github.io/downloads/","bslo":"https://capttatsu.com/bslshaders/","cfwtr":"https://api.cfwidget.com/minecraft/shaders/trilitons-shaders","cfwBSL":"https://api.cfwidget.com/minecraft/shaders/bsl-shaders","cont":"https://continuum.graphics/continuum-download/"}
def get(pair):
 k,url=pair
 try:
  r=requests.get(url,headers={'User-Agent':'Jurassic-Local-Upgrade/1.0'},timeout=18);print(k,r.status_code,len(r.content), r.url,flush=True)
  if r.status_code==200: (P/k).write_bytes(r.content)
 except Exception as e: print(k,str(e)[:130])
if __name__=='__main__':
 with pool.ThreadPoolExecutor(max_workers=10) as e: list(e.map(get,targets.items()))

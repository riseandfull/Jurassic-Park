import requests,pathlib,re,concurrent.futures,json
slugs=['245437','stimmedcow-nomorerecipeconflict','more-shearables','guide-book','apple-shields-mod','actually-additions','applecore','baubles','binocular','247395','customdrones','cyberware','durability-show','experience-rings']
def get(s):
 d=json.loads(pathlib.Path('cf',s+'.json').read_text('utf8'))
 try:
  r=requests.get(d['urls']['project'],timeout=15)
  print(s,r.status_code,sorted(set(re.findall(r'https://github\.com/[\w-]+/[\w.-]+',r.text)))[:8])
 except Exception as e:print(s,repr(e))
with concurrent.futures.ThreadPoolExecutor(7) as e:list(e.map(get,slugs))

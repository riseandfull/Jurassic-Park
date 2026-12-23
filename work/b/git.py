from cf import *
def lookup(url):
 try:
  r=requests.get(url,timeout=10)
  s=r.text
  if url.endswith('/branches'):s=' '.join(x['name'] for x in r.json())
  if 'release' in url:s=' '.join(x['tag_name'] for x in r.json())
  print(url,r.status_code,s[:1200])
 except Exception as e:print(url,e)
with cf.ThreadPoolExecutor(6) as pool:list(pool.map(lookup,['https://api.github.com/repos/ForestryMC/ForestryMC/branches','https://api.github.com/repos/ForestryMC/ForestryMC/releases','https://raw.githubusercontent.com/ForestryMC/ForestryMC/1.16.5/README.md','https://raw.githubusercontent.com/ForestryMC/ForestryMC/1.16/README.md','https://maven.blamejared.com/net/sengir/forestry/','https://maven.blamejared.com/net/forestry/','https://modmaven.dev/net/sengir/forestry/']))

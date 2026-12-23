from prep import *
import re,time
sys.stdout.reconfigure(encoding="utf-8")
slugs="forestry frankenstein-items gendustry gods-weapons graves gravestone-mod harvest-scythe immersive-craft inventory-tweaks journeymap jei malisiscore mantle minecreed minemenu placeable-items prefab corail-recycler seed-drop similsax-transtructors sonar-core tinkers-construct the-spice-of-life torch-arrows totemic tough-as-nails twintails veinminer viescraft whats-that-slot".split()
def widget(slug):
 base=Path('widget');base.mkdir(exist_ok=True)
 path=base/(slug+'.json')
 if not path.exists():
  req=requests.get('https://api.cfwidget.com/minecraft/mc-mods/'+slug,timeout=30)
  if req.status_code!=200:raise Warning(req.status_code)
  path.write_bytes(req.content)
 return json.loads(path.read_bytes())
def show(slug):
 try:
  d=widget(slug)
  match=[x for x in d['files'] if '1.16.5' in x['versions'] and ('Forge' in x['versions'] or 'Fabric' not in x['versions'])]
  print(slug,d['id'],d['title'],",".join(m['username'] for m in d['members'][:2]),d['files'][0]['name'],len(match),[x['name'] for x in match[:2]],flush=True)
 except Exception as ex:print(slug,ex,flush=True)
if __name__=='__main__':
 with cf.ThreadPoolExecutor(8) as pool:list(pool.map(show,sys.argv[1:] or slugs))

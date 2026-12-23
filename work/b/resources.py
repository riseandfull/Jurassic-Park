from cf import *
for fn in ['mods/forestry-1.16.5-6.0.14.jar',getorig()[0]]:
 z=zipfile.ZipFile(fn)
 print(fn)
 for n in ['assets/forestry/models/block/sapling_ge.json','assets/forestry/blockstates/sapling_ge.json','assets/forestry/models/item/fruit_cherry.json']:
  if n in z.namelist():print(n,z.read(n)[:330])
 print([n for n in z.namelist() if re.search('cocon|[/_]fruit|sapling[s/_]|[Cc]oco',n) and n.endswith('.png')][:85])
z=zipfile.ZipFile('mods/corail_recycler-1.16.5-5.2.1.jar')
for locale in ['zh_cn','en_us']:print(z.read('assets/corail_recycler/lang/'+locale+'.json').decode())
z=zipfile.ZipFile('../a/mods/dynamiclights-1.16.5.1.jar');print([n for n in z.namelist() if n.startswith('assets')][:32])
z=zipfile.ZipFile('mods/placeableitems-4.5.1.jar')
for n in z.namelist():
 if 'models/block/hoe/wooden' in n:print(n,json.loads(z.read(n))['textures'])

"""读取原 LexiconData 和本组封存配对，核对图腾百科登记、分类、配方、图示与旧材质。"""
from pathlib import Path
import hashlib,zipfile,json,re,sys
folder=Path(__file__).resolve().parent
old=Path(r'D:/Minecraft/Hello Minecraft Launcher/Jurassic/.minecraft/mods')
base=folder.parents[2]/'oldsrc/totemic_commons/pokefenn'
manifest=json.loads((folder/'release'/('candidate.json' if '--candidate' in sys.argv else 'manifest.json')).read_bytes())
src=folder/'release'/manifest['directory']
def sha(b):return hashlib.sha256(b).hexdigest()
for n,h in manifest['sha256'].items():assert sha((src/n).read_bytes())==h
archive=src/'source.zip'
assert sha(archive.read_bytes())==(src/'source.zip.sha256').read_text('ascii').split()[0]
with zipfile.ZipFile(archive) as code:
 assert code.testzip() is None
 assert sha(code.read('r7/swarm/world/WorldPortChecks.java'))==manifest['sha256']['WorldPortChecks.java']
 pages=code.read('local/src/TotemicBook.java').decode('utf-8-sig')
 screen=code.read('local/src/TotemicScreen.java').decode('utf-8-sig')
 settings=code.read('local/src/TotemicSettings.java').decode('utf-8-sig')
oldbook=(base/'totempedia/LexiconData.java').read_text('utf8')
mapping=['cedarTree','buffaloBasic','creatingTotems','totemEffects','instruments','windChime','drum','flute','rattle','jingleDress','performingCeremonies','rainDance','droughtDance','warDance','buffaloDance','zaphkielWaltz','fluteInfusion','baykokSummon','totemicStaff','barkStripper','baykokBow','tipi']
index=[12,3,1,2,4,6,16,17,18,19,20,10,15,7,8,11,9,13,5,21,22,14]
entries=re.findall(r'(\w+) = new BLexiconEntry.+?category(\w+)',oldbook)
assert [k for k,_ in entries]==mapping
counts={s.split('.')[0].strip():s.count('new Page') for s in oldbook.splitlines()if 'setLexiconPages' in s}
assert sum(counts.values())==52
cards=[]
for block in re.split(r'new Entry\(',pages)[2:]:
 block=block.split('")',1)[0]+'"'
 cards.append((int(block.split(',')[0]),re.findall('"([^"]+)"',block)))
assert len(cards)==22
for (key,cat),pos in zip(entries,index):
 group,desc=cards[pos-1]
 assert group==['Basics','Totems','Instruments','Ceremony','Tools','Misc'].index(cat),key
 assert len(desc)-2==counts[key]+int(key=='tipi'),key
texts=[s for _,card in cards for s in card[2:]]
ids=[s[1:] for s in texts if s.startswith('+')]
assert len(ids)==11 and 'tipi' in ids and 'tipi_wool' in ids
assert sorted(int(s[1:]) for s in texts if s.startswith('@'))==list(range(7))
assert max(len(s)for s in texts)<80
for key in ['ceremonyHudPositionX','ceremonyHudPositionY']:
 assert key in settings and key in (base/'configuration/ConfigurationHandler.java').read_text('utf8')
assert 'strings=new ModelRenderer[4]' in screen and 'tubes=new ModelRenderer[4]' in screen
with zipfile.ZipFile(next(old.glob('Totemic*.jar'))) as jar,zipfile.ZipFile(next(src.glob('Totemic*.jar'))) as new:
 assert new.testzip() is None
 for here,there in [('gui/crafting_overlay','gui/craftingOverlay'),('gui/totempedia','gui/totempedia'),('gui/ceremony_hud','gui/ceremonyHUD'),('block/wind_chime','models/windChime')]:
  assert new.read('assets/totemic/textures/'+here+'.png')==jar.read('assets/totemic/textures/'+there+'.png')
 for key in ids:
  actual=json.loads(new.read('data/totemic/recipes/'+key+'.json'))
  assert actual['type']=='minecraft:crafting_shaped' and len(actual['pattern'])==3 and all(len(s)==3 for s in actual['pattern'])
  assert actual['result']['item']=='totemic:'+('tipi' if key=='tipi_wool' else key)
  assert actual['result'].get('count',1)==(3 if key=='iron_bells' else 1)
 for group,desc in cards:assert 'assets/totemic/models/item/'+desc[1]+'.json' in new.namelist(),desc[1]
print(manifest['directory'],'图腾百科六类 22 篇、53 页、11 合成、7 仪式、4 张原材质、两项设置和配对哈希通过。')

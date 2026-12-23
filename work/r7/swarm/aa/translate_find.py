import json,re,collections,pathlib
p=pathlib.Path('work/aa/ActuallyAdditions-1.16/src/main/resources/assets/actuallyadditions/lang')
new=json.loads((p/'en_us.json').read_text('utf8'))
old=dict(x.split('=',1) for x in (p/'zh_CN.lang').read_text('utf8').splitlines() if '=' in x)
def norm(k):
    k=k.replace('tile.','block.').replace('actuallyadditions.','').replace('.name','').replace('item_','').replace('block_','')
    return re.sub('[^a-zA-Z0-9]','',k).lower()
lookup={norm(k):v for k,v in old.items()}
for start in ['block','item','container','info','tooltip','misc']:
    missing=[k.split('.',2)[-1] for k,v in new.items() if k.startswith(start+'.') and k not in old and norm(k) not in lookup]
    print(start,len(missing),' '.join(k for k in missing if not any(s in k for s in ('atomic_reconstructor.info','lamp_','drill_','_crystal','_aiot','_armor','_stairs','_wall','_slab','_stair','ring_of_','crushed_'))))
for k,v in old.items():
    if any(x in k for x in ('_feeder.name','_oil_generator.name','_reconstructor.name','_chest_medium.name','_canola.name','_crusher.name','_grinder.name','_quartz.name','_coffee_beans.name','_phantomface.name','_drill.name','_battery.name','_booklet.name')):print(k,v)

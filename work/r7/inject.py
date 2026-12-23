from pathlib import Path
p=Path("work/jc/build.py")
s=p.read_text(encoding='utf-8-sig')
a="for n,c,tip in zip('fossil_grinder"
assert a in s
s=s.replace(a,Path("work/r7/labmodels.py").read_text(encoding='utf-8-sig')+'\n'+a,1)
for k,v in {" block(n,c,machine=True);zh":" if n=='fossil_grinder':original_model(n,c)\n else:block(n,c,machine=True)\n zh","name('block',n,'化石清洗站')\nput(A+'blockstates/'+n+'.json',{'variants':{'':{'model':N+'block/'+n}}})\nput(A+'models/block/'+n+'.json',{'parent':'minecraft:block/cube_bottom_top','textures':{'top':'minecraft:block/cauldron_inner','side':'minecraft:block/cauldron_side','bottom':'minecraft:block/iron_block'}})\nput(A+'models/item/'+n+'.json',{'parent':N+'block/'+n});loot(n,[n])":"original_model(n,'化石清洗站')"}.items():
 assert k in s,k
 s=s.replace(k,v)
p.write_text(s,encoding='utf8')

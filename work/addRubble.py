from pathlib import Path
f=Path("work/local/src/ImmersiveCraft.java")
s=f.read_text("utf-8-sig").replace("import java.util.*;",'''import java.util.*;
import net.minecraft.entity.projectile.SnowballEntity;
import net.minecraft.state.*;
import net.minecraft.world.gen.*;
import net.minecraft.world.gen.feature.*;
import net.minecraft.world.biome.Biome;''')
s=s.replace("    public ImmersiveCraft(){",Path("work/rubble.txt").read_text('utf-8-sig')+"\n    public ImmersiveCraft(){").replace('()->new Station(id)','()->id==8?new Pile():new Station(id)').replace('I.register(ids[i],()->new BlockItem','if(id==7)rock=obj;else if(id==8)sticks=obj;\n            I.register(ids[i],()->id==7?new Stone(obj.get()):new BlockItem').replace('T.register(bus);','''T.register(bus);FEATURES.register(bus);
        bus.addListener(this::setup);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(this::biome);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(this::impact);''').replace('3).func_226896_b_());this.kind', '3).func_235838_a_(s->kind==8&&s.func_177229_b(Pile.LIT)?13:0).func_226896_b_());this.kind')
f.write_text(s,encoding="utf8")
f=Path("work/local/build.py")
s=f.read_text("utf-8-sig").replace("  block(n,label,{'parent':'minecraft:block/block','textures':materials,'elements':e})","""  if n!='sticks':
   block(n,label,{'parent':'minecraft:block/block','textures':materials,'elements':e})
   continue
  name('block',n,label)
  models={};loots=[]
  for count in range(1,7):
   loots.append({'rolls':1,'conditions':[{'condition':'minecraft:block_state_property','block':N+n,'properties':{'sticks':str(count)}}],'entries':[{'type':'minecraft:item','name':'minecraft:stick','functions':[{'function':'minecraft:set_count','count':count}]}]})
   for lit in ('true','false'):
    m=n+str(count)+lit
    elements=[part([2,t*.7,4+t],[14,1+t*.7,5+t],'bark') if t%2==0 else part([5+t,t*.7,2],[6+t,1+t*.7,14],'bark') for t in range(count)]
    if lit=='true':elements.append(part([5,1,5],[11,6,11],'embers'))
    put(A+'models/block/'+m+'.json',{'parent':'minecraft:block/block','textures':dict(materials,embers='minecraft:block/magma'),'elements':elements})
    models[f'sticks={count},burning={lit}']={'model':N+'block/'+m}
  put(A+'blockstates/sticks.json',{'variants':models})
  put(A+'models/item/sticks.json',{'parent':N+'block/sticks4false'})
  put(D+'loot_tables/blocks/sticks.json',{'type':'minecraft:block','pools':loots})""")
f.write_text(s,encoding="utf8")

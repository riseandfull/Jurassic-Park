from pathlib import Path
import re
w=Path(__file__).parent
def patch(f,*pairs):
 p=w/f;t=(w/'baseline05'/f).read_text('utf-8-sig')
 for a,b in pairs:
  assert a in t,a
  t=t.replace(a,b)
 p.write_text(t,encoding='utf8')
t=next((w/'oldsrc/totemic_commons').rglob('ModelBuffalo.java')).read_text('utf8')
lines=[]
for k,u,v in re.findall(r'this\.(\w+) = new ModelRenderer\(\(ModelBase\)this, (\d+), (\d+)\);',t):
 row=[re.search(re.escape('this.'+k+'.func_'+fn+'(')+r'(.*?)\);',t)[1] for fn in ('78789_a','78793_a')]
 rot=re.search(r'this.setRotation\(this\.'+k+r', (.*?)\);',t)[1]
 lines.append('box("'+k+'",'+u+','+v+','+','.join(row)+','+rot+');')
assert len(lines)==21
addon=(w/'totem6.java.txt').read_text('utf-8-sig').replace('MODEL_DATA','\n            '.join(lines)).replace('func_200203_390_s','func_200203_b')
patch('local/src/Totemic.java',('import java.util.*;','''import java.util.*;
import net.minecraft.entity.ai.attributes.Attributes;
import net.minecraft.client.renderer.model.ModelRenderer;'''),('    public Totemic(){',addon+'''
    public Totemic(){
        net.minecraftforge.eventbus.api.IEventBus bus=FMLJavaModLoadingContext.get().getModEventBus();
        TYPES.register(bus);bus.addListener(Totemic::attributes);
        if(net.minecraftforge.fml.loading.FMLEnvironment.dist==net.minecraftforge.api.distmarker.Dist.CLIENT)bus.addListener(Views::setup);
        I.register("tipi",()->new BedItem(TIPI.get(),props().func_200917_a(1)));
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(Totemic::arrow);
'''),('    static int piece(World', '''    static void arrow(net.minecraftforge.event.entity.EntityJoinWorldEvent e){
        if(e.getWorld().field_72995_K||!(e.getEntity() instanceof net.minecraft.entity.projectile.AbstractArrowEntity))return;
        Entity a=e.getEntity();CompoundNBT n=a.getPersistentData();
        if(n.func_74767_n("TotemicArrow")){n.func_82580_o("TotemicArrow");a.func_213317_d(a.func_213322_ci().func_186678_a(4.0/3.0));}
    }
    static int piece(World'''),('笛鼓 · 生长"','笛鼓 · 生长","鼓风铃 · 野牛舞（8 格内至多两头牛）   风铃笛 · Baykok（非和平难度）"'),('combo==12?180:0','combo==12?180:combo==3?150:combo==31?255:0'),('combo==0?440:combo==10?900:600','combo==0||combo==3?440:combo==10?900:combo==31?800:600'),('        case 21:', '''        case 3:tip(p,"野牛舞 · 转化 "+buffaloDance(w,pos)+" 头牛");return;
        case 31:summon(w,pos,p);return;
        case 21:'''),('if(b instanceof CropsBlock)','if(b instanceof IGrowable)'))
patch('local/build.py',(' snd={}', ''' for id,cn,tex in [('buffalo_hide','野牛皮','buffaloHide'),('buffalo_teeth','野牛牙','buffaloTeeth'),('buffalo_meat','生野牛肉','buffaloMeat'),('buffalo_cooked_meat','熟野牛肉','buffaloCookedMeat'),('baykok_bow','Baykok 的弓','baykokBow')]:item(id,cn,tex)
 for key,label in [('buffalo','野牛'),('baykok','Baykok')]:
  name('entity',key,label)
  put(A+'textures/entity/'+key+'.png',z.read(A+'textures/models/'+key+'.png'))
  put(D+'loot_tables/entities/'+key+'.json',{'type':'minecraft:entity','pools':[]})
 for typ,ticks in [('smelting',200),('smoking',100),('campfire_cooking',600)]:put(D+'recipes/buffalo_'+typ+'.json',{'type':'minecraft:'+typ,'ingredient':{'item':N+'buffalo_meat'},'result':N+'buffalo_cooked_meat','experience':.35,'cookingtime':ticks})
 n='tipi';name('block',n,'圆锥帐篷')
 put(A+'textures/block/tipi.png',z.read(A+'textures/blocks/tipi.png'))
 parts={}
 for half in ['head','foot']:
  model='tipi_'+half
  boxes=[cube([0,0,0],[16,3,16],'#ground')]
  for level in range(6):
   y=3+level*4
   pad=1+level
   boxes.extend([cube([pad-1,y,0],[pad,y+4,16],'#skin'),cube([16-pad,y,0],[17-pad,y+4,16],'#skin')])
   if half=='head':boxes.append(cube([pad,y,level],[16-pad,y+4,level+1],'#skin'))
   elif level>2:boxes.append(cube([pad,y,15-level],[16-pad,y+4,16-level],'#skin'))
   else:boxes.extend([cube([pad,y,15-level],[5,y+4,16-level],'#skin'),cube([11,y,15-level],[16-pad,y+4,16-level],'#skin')])
  boxes.append(cube([5,27,0],[11,30,16],'#ground'))
  put(A+'models/block/'+model+'.json',{'parent':'minecraft:block/block','textures':{'ground':'minecraft:block/spruce_planks','skin':N+'block/tipi','particle':N+'block/tipi'},'elements':boxes})
  for i,d in enumerate(['north','east','south','west']):parts['facing='+d+',part='+half]={'model':N+'block/'+model,'y':i*90}
 put(A+'blockstates/tipi.json',{'variants':parts})
 put(A+'models/item/tipi.json',{'parent':N+'block/tipi_foot'})
 put(D+'loot_tables/blocks/tipi.json',{'type':'minecraft:block','pools':[{'rolls':1,'conditions':[{'condition':'minecraft:block_state_property','block':N+'tipi','properties':{'part':'head'}}],'entries':[{'type':'minecraft:item','name':N+'tipi'}]}]})
 rec('tipi',' s /shs/hhh',{'s':'minecraft:stick','h':N+'buffalo_hide'})
 put(D+'recipes/buffalo_leather.json',{'type':'minecraft:crafting_shapeless','ingredients':[{'item':N+'buffalo_hide'}],'result':{'item':'minecraft:leather','count':2}})
 snd={}'''))


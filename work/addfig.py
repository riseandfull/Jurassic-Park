from pathlib import Path
w=Path(__file__).parent
def patch(file,old,neu):
 p=w/file; txt=p.read_text('utf-8-sig'); assert old in txt
 p.write_text(txt.replace(old,neu),encoding='utf8')
patch('jc/src/Jurassic.java','Genetics.init();','Figures.init();Genetics.init();')
patch('jc/src/Client.java','        net.minecraftforge.fml.client.registry.ClientRegistry.bindTileEntityRenderer(Lab.DEVICE','        net.minecraftforge.fml.client.registry.ClientRegistry.bindTileEntityRenderer(Figures.TILE.get(),Figures.Render::new);\n        net.minecraftforge.fml.client.registry.ClientRegistry.bindTileEntityRenderer(Lab.DEVICE')
patch('jc/build.py',"for k,v in [('en_us',en)",'''n='action_figure_block'
name('block',n,'恐龙手办')
put(A+'models/block/'+n+'.json',{'textures':{'particle':'minecraft:block/terracotta'}})
put(A+'blockstates/'+n+'.json',{'variants':{'':{'model':N+'block/'+n}}})
pools=[]
for index,(sp,label) in enumerate(species.items()):
 key='action_figure_'+sp
 item(key,label+'手办','action_figure/'+sp)
 recipe(key,'CFC/CCC',{'C':'clay_ball','F':'@'+sp+'_skull'})
 pools.append({'rolls':1,'conditions':[{'condition':'minecraft:block_state_property','block':N+n,'properties':{'species':str(index)}}],'entries':[{'type':'minecraft:item','name':N+key}]})
put(D+'loot_tables/blocks/'+n+'.json',{'type':'minecraft:block','pools':pools})
for k,v in [('en_us',en)''')
patch('qa/Smoke.java','     BlockPos feeder=p.', '''     Block fig=ForgeRegistries.BLOCKS.getValue(new ResourceLocation("jurassicraft:action_figure_block"));
     int number=0;
     for(BlockState s:fig.func_176194_O().func_177619_a()){
        if(number%8==0){
            BlockPos pt=p.func_233580_cy_().func_177982_a(number/8-3,2,3);
            w.func_175656_a(pt,s);
            if(w.func_175625_s(pt)==null)throw new AssertionError("手办方块实体");
        }
        number++;
     }
     System.out.println("JC_QA FIGURES states="+number);
     BlockPos feeder=p.''')


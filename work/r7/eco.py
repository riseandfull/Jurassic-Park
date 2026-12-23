from pathlib import Path
root=Path('work/jc/src')
def mod(n,*pairs):
 p=root/(n+'.java');s=p.read_text(encoding='utf-8-sig')
 for a,b in pairs:
  assert a in s, a
  s=s.replace(a,b)
 p.write_text(s,encoding='utf8')
mod('Botany',('.func_200942_a()', '.func_200944_c()'))
mod('Lab',('for(String id:FLORA)block(id,()->new Paleo(id));','for(String id:FLORA)Botany.plant(id);'),('if(id.equals("clear_glass"))', 'if(id.equals("moss"))return new Botany.Moss();\n            if(id.equals("peat"))return new Botany.Peat();\n            if(id.equals("clear_glass"))'),('static final class Paleo extends Block implements IGrowable','static final class Paleo extends BushBlock implements IGrowable'),('在 Y 64 以下寻找化石矿','在 Y 38 至 59 附近寻找化石矿'))
p=root/'Lab.java';s=p.read_text(encoding='utf8');s=s[:s.index('            if(!w.func_82736_K()')]+'''            if(!id.endsWith("_sapling")){Botany.spread(this,w,pos,r);return;}
            if(r.nextInt(8)==0&&w.func_201696_r(pos.func_177984_a())>=9)func_225535_a_(w,r,pos,s);
        }
        @Override protected boolean func_200014_a_(BlockState s,IBlockReader w,BlockPos p){return super.func_200014_a_(s,w,p)||s.func_177230_c()==blocks.get("peat").get();}
'''+s[s.index('        @Override public boolean func_176473_a'):];p.write_text(s,encoding='utf8')
p=root/'Decor.java';s=p.read_text(encoding='utf8');s=s[:s.index('        block("gracilaria_seaweed"')]+'''        block("gracilaria_seaweed",Botany.Alga::new);
        Botany.plant("liriodendrites");
'''+s[s.index('        for(String id:SITES)'):];p.write_text(s,encoding='utf8')
mod('Jurassic',(',"fossilized_trackway","plant_fossil_block"',',"plant_fossil_block"'),('Life.init();Behaviour.init();','Life.init();Behaviour.init();Prehistory.init(bus);'),('for(Kind k:Kind.values())ore("deposit_"+k.id,64,k==Kind.TYRANNOSAURUS||k==Kind.BRACHIOSAURUS?3:5,5);','Prehistory.setup();'),('ore("plant_fossil_block",64,6,4);ore("ginkgo_log_petrified",58,2,4);ore("calamites_log_petrified",58,2,4);ore("nest_fossil",55,1,3);ore("fossilized_trackway",64,1,4);','ore("plant_fossil_block",64,3,3);'),('for(ConfiguredFeature<?,?> f:ores)', 'if(Prehistory.sites!=null)e.getGeneration().getFeatures(GenerationStage.Decoration.VEGETAL_DECORATION).add(()->Prehistory.sites);\n        for(ConfiguredFeature<?,?> f:ores)'))
mod('Genetics',('!n.equals("nest_fossil")','!n.startsWith("nest_fossil")'),('n.equals("nest_fossil")?"encased_nest_fossil":','n.startsWith("nest_fossil")?"encased_"+n:'))
mod('Specimens',('add("onion",()->new Item(props().func_221540_a(new Food.Builder().func_221456_a(2).func_221454_a(.3f).func_221453_d())));','add("onion",()->new Botany.Seed("wild_onion",true));\n        add("ajuginucula_smithii_seeds",()->new Botany.Seed("ajuginucula_smithii",false));'),('if(n.equals("encased_nest_fossil")||n.equals("nest_fossil"))return item(EGGS[r.nextInt(3)]);','for(int i=0;i<3;i++)if(n.equals("encased_"+Prehistory.NEST[i])||n.equals(Prehistory.NEST[i]))return item(EGGS[i]);'),('key.endsWith("nest_fossil")','key.contains("nest_fossil")'))
mod('Behaviour',('||b instanceof Lab.Paleo;', '||b instanceof Lab.Paleo||b instanceof Botany.Tall||b instanceof Botany.Crop;'),('else if(edible(grass)&&net.minecraftforge.event.ForgeEventFactory.getMobGriefingEvent(d.field_70170_p,d)&&d.field_70170_p.func_225521_a_(grass,false,d))d.appetite.eat(1300);','''else if(edible(grass)&&net.minecraftforge.event.ForgeEventFactory.getMobGriefingEvent(d.field_70170_p,d)){
                    String n=d.field_70170_p.func_180495_p(grass).func_177230_c().getRegistryName().func_110623_a();
                    if(d.field_70170_p.func_225521_a_(grass,false,d)){d.appetite.eat(1300);Botany.effect(d,n);}
                }'''))
mod('Feeding',('                        eat(amount);','                        eat(amount);Botany.effect(d,Specimens.id(food.func_92059_d().func_77973_b()));'),('||PLANTS.contains(n)','||n.equals("liriodendrites")||n.equals("gracilaria")||PLANTS.contains(n)'))


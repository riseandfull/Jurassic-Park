from pathlib import Path
s=Path(__file__).resolve().parents[1]/'jc/src'
def patch(f,*changes):
 p=s/(f+'.java')
 txt=p.read_text(encoding='utf-8-sig')
 for a,b in changes:
  assert a in txt, (f,a)
  txt=txt.replace(a,b)
 p.write_text(txt,encoding='utf-8')
def region(f,start,end,new):
 p=s/(f+'.java')
 text=p.read_text(encoding='utf-8-sig')
 i=text.index(start);j=text.index(end,i+1)
 p.write_text(text[:i]+new+text[j:],encoding='utf-8')
patch('Behaviour',('    static final ForgeConfigSpec.BooleanValue MATE=', '''    static final ForgeConfigSpec.BooleanValue YIELD=CONFIG.comment("普通化石研磨存在失败率，新鲜骨骼始终成功").define("classicFossilYield",true);
    static final ForgeConfigSpec.BooleanValue MATE='''))
patch('Jurassic',('"empty_test_tube","empty_syringe","plant_fossil"','"empty_test_tube","plant_fossil"'),('Genetics.init();','Genetics.init();Specimens.init();'),('for(int i=0;i<4;i++)ore("fossil_block_"+i,64,8,5);','for(Kind k:Kind.values())ore("deposit_"+k.id,64,k==Kind.TYRANNOSAURUS||k==Kind.BRACHIOSAURUS?3:5,5);'))
patch('Life',('if(remaining<0)d.func_70106_y();','''if(remaining<0){
            if(d.func_70089_S()&&d.field_70170_p.func_82736_K().func_223586_b(GameRules.field_223602_e))Specimens.skeleton(d);
            d.func_70106_y();
        }'''))
patch('Genetics',('if(!n.startsWith("fossil_block_")&&!n.equals("nest_fossil"))','if(!n.startsWith("fossil_block_")&&!n.startsWith("deposit_")&&!n.equals("nest_fossil"))'),('n.equals("nest_fossil")?"encased_nest_fossil":"encased_fossil"','n.equals("nest_fossil")?"encased_nest_fossil":n.replace("deposit_","encased_").replace("fossil_block_","encased_fossil_")'),('if(step==3&&quality(input)<100)','if(step==3&&quality(input)<100&&!input.func_190926_b())'))
region('Genetics','    static boolean cost(','    static void tip(','''    static boolean cost(PlayerEntity p,int step,ItemStack raw){
        if(p.field_71075_bZ.field_75098_d||step==7)return true;
        Item[] need=Specimens.cost(step,raw.func_77973_b());
        for(Item it:need)if(find(p,it).func_190926_b()){
            tip(p,"背包中缺少 "+new ItemStack(it).func_200301_q().getString());return false;
        }
        for(Item it:need)find(p,it).func_190918_g(1);
        return true;
    }
''')
region('Lab','        ItemStack result(int step){','        @Override public CompoundNBT func_189515_b','''        ItemStack result(int step){
            return Specimens.finish(sample,other,step,field_145850_b.field_73012_v,heat[0]);
        }
''')
region('Lab','    static Item process(','    static class Machine','''    static Item process(Item input,int step,Random random){
        return Specimens.process(input,step,random);
    }
''')
patch('Lab',('Genetics.cost(p,step)','Genetics.cost(p,step,input)'),('if(d.auto){','if(d.auto||d.busy()){'),('if(p.func_225608_bj_()&&input.func_190926_b())','if(input.func_190926_b()&&(p.func_225608_bj_()||d.sample.func_190926_b()||d.auto))'),('头骨 → 化石研磨机 → 软组织。植物化石可研磨出远古植物。','骨骼、化石蛋、植物化石和硅化木可研磨出软组织，新鲜骨骼一定成功。'),('软组织或琥珀 → DNA 提取机 → DNA 测序仪（消耗背包中的空白存储光盘）。','软组织用测序仪，琥珀或鲜肉用提取机，各消耗一张空白光盘。'),('合成 DNA → 胚胎机 → 胚胎钙化机 → 孵化器。','''合成 DNA 与培养皿、空注射器放入胚胎机。用鸡蛋钙化，再用泥煤苔孵化。危地温度高于 50 时为雄性。",
              "空注射器右键花草采集植物细胞，合成含细胞的琼脂培养皿。用植物 DNA 和空注射器在胚胎机得到愈伤组织，右键耕地种植。'''.replace('危地','孵化')))
region('Park','    static void transfer(','    // 分批','')
patch('../../qa/Smoke',('sp+"_skull"','sp+"_skull_fresh"'),('if(m==2||m==3){','if(m>=2){'),('m==2?new String[]{"storage_disc"}:new String[]{"empty_test_tube","dna_base_material"}','m==2?new String[]{"storage_disc"}:m==3?new String[]{"empty_test_tube","dna_base_material"}:m==4?new String[]{"petri_dish","empty_syringe"}:m==5?new String[]{"egg"}:new String[]{"peat_moss"}'),('new ResourceLocation("jurassicraft",costs[ci])','new ResourceLocation(m==5?"minecraft":"jurassicraft",costs[ci])'))


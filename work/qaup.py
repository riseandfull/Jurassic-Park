from pathlib import Path
f=Path(__file__).parent/'qa/Smoke.java'
s=f.read_text('utf-8-sig').replace('     for(String sp:new String[]', '''     BlockPos washPos=p.func_233580_cy_().func_177982_a(5,1,3);
     Block wash=ForgeRegistries.BLOCKS.getValue(new ResourceLocation("jurassicraft","cleaning_station"));
     BlockState washState=wash.func_176223_P();
     w.func_175656_a(washPos,Blocks.field_150350_a.func_176223_P());w.func_175656_a(washPos,washState);
     BlockRayTraceResult washHit=new BlockRayTraceResult(new net.minecraft.util.math.vector.Vector3d(0,0,0),Direction.UP,washPos,false);
     p.func_184611_a(Hand.MAIN_HAND,new ItemStack(Items.field_151131_as));
     wash.func_225533_a_(washState,w,washPos,p,Hand.MAIN_HAND,washHit);
     p.func_184611_a(Hand.MAIN_HAND,new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation("jurassicraft:encased_fossil"))));
     wash.func_225533_a_(washState,w,washPos,p,Hand.MAIN_HAND,washHit);
     net.minecraft.tileentity.TileEntity washer=w.func_175625_s(washPos);
     net.minecraft.nbt.CompoundNBT info=washer.func_189517_E_();
     if(info.func_74762_e("Water")!=7||info.func_74763_f("Finish")<=w.func_82737_E())throw new AssertionError("清洗流程");
     info.func_74772_a("Finish",w.func_82737_E());washer.func_230337_a_(washState,info);
     wash.func_225533_a_(washState,w,washPos,p,Hand.MAIN_HAND,washHit);
     if(p.func_184614_ca().func_190916_E()!=2||!p.func_184614_ca().func_77973_b().getRegistryName().toString().endsWith("_skull"))throw new AssertionError("清洗结果");
     System.out.println("JC_QA CLEAN OK");
     for(String sp:new String[]''')
s=s.replace('          BlockPos pos=p.', '''          if(m==2||m==3){
              String[] costs=m==2?new String[]{"storage_disc"}:new String[]{"empty_test_tube","dna_base_material"};
              for(int ci=0;ci<costs.length;ci++)p.field_71071_by.func_70299_a(24+ci,new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation("jurassicraft",costs[ci]))));
          }
          BlockPos pos=p.''')
s=s.replace('       }\n     }\n     System.out.println("JC_QA LAB', '''          if(m==2){
              ItemStack genome=p.func_184614_ca();
              int q=genome.func_77978_p().func_74762_e("DNAQuality");
              if(q<5||q>100||q%5!=0)throw new AssertionError("品质范围错误");
              ItemStack other=genome.func_77946_l();
              other.func_77978_p().func_74768_a("DNAQuality",100);
              BlockPos pos2=p.func_233580_cy_().func_177982_a(4,1,3);
              Block comb=ForgeRegistries.BLOCKS.getValue(new ResourceLocation("jurassicraft","dna_combinator_hybridizer"));
              BlockState state=comb.func_176223_P();w.func_175656_a(pos2,state);
              BlockRayTraceResult click=new BlockRayTraceResult(new net.minecraft.util.math.vector.Vector3d(0,0,0),Direction.UP,pos2,false);
              comb.func_225533_a_(state,w,pos2,p,Hand.MAIN_HAND,click);
              p.func_184611_a(Hand.MAIN_HAND,other);
              comb.func_225533_a_(state,w,pos2,p,Hand.MAIN_HAND,click);
              net.minecraft.tileentity.TileEntity device=w.func_175625_s(pos2);
              net.minecraft.nbt.CompoundNBT saved=device.func_189517_E_();
              if(saved.func_74763_f("Finish")<=w.func_82737_E()||!saved.func_74764_b("Second"))throw new AssertionError("光盘写入");
              saved.func_74772_a("Finish",w.func_82737_E());device.func_230337_a_(state,saved);
              comb.func_225533_a_(state,w,pos2,p,Hand.MAIN_HAND,click);
              if(p.func_184614_ca().func_77978_p().func_74762_e("DNAQuality")!=100)throw new AssertionError("光盘读取");
              System.out.println("JC_QA DNA "+sp+" "+q+" -> 100");
          }
       }
     }
     System.out.println("JC_QA LAB''')
f.write_text(s,encoding='utf8')


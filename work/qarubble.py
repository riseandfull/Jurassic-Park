from pathlib import Path
f=Path('work/qa/Smoke.java')
s=f.read_text("utf-8-sig").replace('_1165_round2','_1165_06')
a='     p.func_184611_a(Hand.MAIN_HAND,new ItemStack(Items.field_151131_as));'
s=s.replace(a,'''     Block sticks=ForgeRegistries.BLOCKS.getValue(new ResourceLocation("immcraft:sticks"));
     Block rock=ForgeRegistries.BLOCKS.getValue(new ResourceLocation("immcraft:rock"));
     int gravel=0,branches=0;
     for(int xx=-64;xx<=64;xx++)for(int zz=-64;zz<=64;zz++){
        int x=p.func_233580_cy_().func_177958_n()+xx,z=p.func_233580_cy_().func_177952_p()+zz;
        int y=w.func_201676_a(net.minecraft.world.gen.Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,x,z);
        for(int j=y-1;j<=y;j++){
            Block b=w.func_180495_p(new BlockPos(x,j,z)).func_177230_c();
            if(b==rock)gravel++;if(b==sticks)branches++;
        }
     }
     System.out.println("JC_QA terrain rocks="+gravel+" piles="+branches);
     BlockPos pilePos=washPos.func_177984_a();
     w.func_175656_a(pilePos,sticks.func_176223_P());
     p.func_184611_a(Hand.MAIN_HAND,new ItemStack(Items.field_151033_d));
     sticks.func_225533_a_(sticks.func_176223_P(),w,pilePos,p,Hand.MAIN_HAND,washHit);
     if(!w.func_180495_p(pilePos).toString().contains("burning=true"))throw new AssertionError("未点燃");
     for(int n=0;n<4;n++)sticks.func_225534_a_(w.func_180495_p(pilePos),w,pilePos,w.field_73012_v);
     if(!w.func_175623_d(pilePos))throw new AssertionError("未烧完");
     p.func_184611_a(Hand.MAIN_HAND,new ItemStack(rock,2));
     p.func_184614_ca().func_77973_b().func_77659_a(w,p,Hand.MAIN_HAND);
     if(p.func_184614_ca().func_190916_E()!=1)throw new AssertionError("未投出");
     System.out.println("JC_QA RUBBLE OK");
'''+a,1)
f.write_text(s,encoding='utf8')
f=Path('work/register2.py')
f.write_text(f.read_text('utf-8-sig').replace('_1165/level','_1165_06/level'),encoding='utf8')

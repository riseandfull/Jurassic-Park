from pathlib import Path
w=Path(__file__).parent
s=(w/'baseline05/qa/Smoke.java').read_text('utf-8-sig')
s=s.replace('for(int m=0;m<7;m++){','''String genes="";
       for(int m=0;m<7;m++){''').replace('          if(m==2){','''          String sequence=p.func_184614_ca().func_77978_p().func_74779_i("Genetics");
          if(m==0)genes=sequence;
          if(!genes.matches("[ACGT]{10}")||!genes.equals(sequence))throw new AssertionError("遗传数据断裂 "+m);
          if(m==2){''')
s=s.replace('     for(String board:', '''     System.out.println("JC_QA GENETICS OK");
     int x=0;while((w.func_82737_E()+p.func_233580_cy_().func_177958_n()+x)%10!=0)x++;
     BlockPos desk=p.func_233580_cy_().func_177982_a(x,3,-4);
     BlockState deskState=ForgeRegistries.BLOCKS.getValue(new ResourceLocation("jurassicraft:dna_synthesizer")).func_176223_P();
     w.func_175656_a(desk,deskState);
     net.minecraft.tileentity.TileEntity bench=w.func_175625_s(desk);
     net.minecraft.inventory.ISidedInventory machine=(net.minecraft.inventory.ISidedInventory)bench;
     String[] inputs={"brachiosaurus_genome","empty_test_tube","dna_base_material"};
     int[] slots={0,9,10};
     for(int n=0;n<3;n++)machine.func_70299_a(slots[n],new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation("jurassicraft",inputs[n]))));
     ((net.minecraft.tileentity.ITickableTileEntity)bench).func_73660_a();
     net.minecraft.nbt.CompoundNBT progress=bench.func_189517_E_();
     if(!progress.func_74767_n("Automatic")||!machine.func_191420_l())throw new AssertionError("自动合成耗材未扣");
     progress.func_74772_a("Finish",w.func_82737_E());bench.func_230337_a_(deskState,progress);
     ((net.minecraft.tileentity.ITickableTileEntity)bench).func_73660_a();
     if(!machine.func_70301_a(18).func_77973_b().getRegistryName().toString().endsWith("_genome")||!machine.func_70301_a(19).func_77973_b().getRegistryName().toString().endsWith("_sample"))throw new AssertionError("产物或返还光盘异常");
     machine.func_174888_l();
     System.out.println("JC_QA QUEUE OK");
     for(String board:''').replace('new String[]{"vc:viesdenburg"','new String[]{"jurassicraft:jeep_wrangler","vc:viesdenburg"').replace('if(t.getRegistryName().func_110624_b().equals("jurassicraft"))','if(t.getRegistryName().func_110624_b().equals("jurassicraft")&&t!=ForgeRegistries.ENTITIES.getValue(new ResourceLocation("jurassicraft:jeep_wrangler")))')
s=s.replace('Entity d=type.func_200721_a(w);d.func_70012_b', '''Entity d=type.func_200721_a(w);
        if(id.equals("jurassicraft:jeep_wrangler")){
            d.func_70012_b(p.func_226277_ct_()-6,p.func_226278_cu_()+5,p.func_226281_cx_()+6,0,0);
            for(int seat=0;seat<5;seat++){
                Entity passenger=EntityType.field_200795_i.func_200721_a(w);
                boolean result=passenger.func_184220_m(d);
                if(result!=(seat<4))throw new AssertionError("座位 "+seat);
            }
            d.func_184226_ay();
            if(!w.func_217376_c(d))throw new AssertionError("吉普生成");
            System.out.println("JC_QA JEEP 4 seats OK");continue;
        }
        d.func_70012_b''').replace('EntityType.field_200795_i.func_200721_a(w)','ForgeRegistries.ENTITIES.getValue(new ResourceLocation("minecraft:pig")).func_200721_a(w)')
s=s.replace('if(d.func_200600_R().getRegistryName().func_110624_b().equals("jurassicraft"))existing++;','if(d.func_200600_R().getRegistryName().func_110624_b().equals("jurassicraft") && d instanceof AgeableEntity)existing++;')
s=s.replace('          stats.func_74768_a("Energy",2000);','          stats.func_74768_a("Water",38000);stats.func_74768_a("Energy",2000);')
(w/'qa/Smoke.java').write_text(s,encoding='utf8')


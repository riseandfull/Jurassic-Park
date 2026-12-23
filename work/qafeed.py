from pathlib import Path
f=Path(__file__).parent/'qa/Smoke.java'
s=f.read_text('utf8').replace(' Entity hungry;', ' Entity hungry;\n net.minecraft.inventory.IInventory ration;')
s=s.replace('if(snap.func_74762_e("DigestingFood")>0){ate=true;System.out.println("JC_QA FEED OK "+snap.func_74762_e("DigestingFood"));}', '''int remaining=ration.func_70301_a(9).func_190916_E();
       if(snap.func_74762_e("DigestingFood")>500&&remaining<8){ate=true;System.out.println("JC_QA FEED OK wheat=8->"+remaining+" digestion="+snap.func_74762_e("DigestingFood"));}''')
s=s.replace('     int i=0;\n     for(EntityType', '''     ration=(net.minecraft.inventory.IInventory)w.func_175625_s(feeder);
     for(net.minecraft.entity.item.ItemEntity food:w.func_217357_a(net.minecraft.entity.item.ItemEntity.class,p.func_174813_aQ().func_186662_g(24)))food.func_70106_y();
     int i=0;
     for(EntityType''')
s=s.replace('     System.out.println("JC_QA LAB', '''     for(String board:new String[]{"paddock_sign_brachiosaurus","attraction_sign_gallimimus_valley_plants","ginkgo_stairs","paleo_bale_cycad"}){
       Block b=ForgeRegistries.BLOCKS.getValue(new ResourceLocation("jurassicraft:"+board));
       if(b==null)throw new AssertionError("未注册 "+board);
       w.func_175656_a(p.func_233580_cy_().func_177982_a(-8+(board.hashCode()&3),2,7),b.func_176223_P());
     }
     System.out.println("JC_QA LAB''')
f.write_text(s,encoding='utf8')


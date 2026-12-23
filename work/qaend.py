from pathlib import Path
for f in [Path('work/register2.py'),Path('work/qa/Smoke.java')]:
 s=f.read_text('utf-8-sig').replace('1165_06','1165_06a')
 if f.suffix=='.java':
  s=s.replace('cargo.func_70299_a(0,','cargo.func_70299_a(7,').replace('result.func_70301_a(0)','result.func_70301_a(7)')
  s=s.replace('        if(id.equals("vc:viesdenburg"))try{','''        if(id.equals("drones:drone"))try{
            net.minecraft.nbt.CompoundNBT meta=d.func_189511_e(new net.minecraft.nbt.CompoundNBT());
            meta.func_74768_a("level",1);
            meta.func_74768_a("color",0x11acc78);
            meta.func_74768_a("mode",3);
            meta.func_74768_a("cursor",1);
            meta.func_74772_a("target",washPos.func_218275_a());
            meta.func_197644_a("route",new long[]{pilePos.func_218275_a(),washPos.func_218275_a()});
            meta.func_218657_a("item0",new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation("drones:path"))).func_77955_b(new net.minecraft.nbt.CompoundNBT()));
            d.func_70020_e(meta);
            meta=d.func_189511_e(new net.minecraft.nbt.CompoundNBT());
            if(meta.func_74762_e("color")!=0x11acc78||meta.func_197645_o("route").length!=2||meta.func_74762_e("mode")!=3||meta.func_74762_e("cursor")!=1)throw new AssertionError("无人机读档");
            System.out.println("JC_QA DRONE OK");
            Class<?> clinic=Class.forName("jurassic.local.Cyberware");
            java.lang.reflect.Method op=clinic.getDeclaredMethod("uninstall",net.minecraft.entity.player.PlayerEntity.class,net.minecraft.nbt.CompoundNBT.class,int.class,String.class);op.setAccessible(true);
            net.minecraft.nbt.CompoundNBT parts=new net.minecraft.nbt.CompoundNBT();parts.func_74768_a("count",3);
            int slot=0;for(String key:new String[]{"cybereyes","zoom","battery"}){parts.func_74757_a("part_"+key,true);parts.func_74778_a("slot"+slot++,key);}
            op.invoke(null,p,parts,0,"cybereyes");if(parts.func_74762_e("count")!=3)throw new AssertionError("依赖检查");
            op.invoke(null,p,parts,1,"zoom");op.invoke(null,p,parts,0,"cybereyes");
            if(parts.func_74762_e("count")!=1||!"battery".equals(parts.func_74779_i("slot0")))throw new AssertionError("卸载顺序");
            System.out.println("JC_QA SURGERY OK");
        }catch(Exception ex){throw new RuntimeException(ex);}
        if(id.equals("vc:viesdenburg"))try{''')
 f.write_text(s,encoding='utf8')

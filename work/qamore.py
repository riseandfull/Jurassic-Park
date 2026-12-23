from pathlib import Path
def patch(f,a,b):
 p=Path("work/"+f)
 s=p.read_text('utf-8-sig')
 assert a in s,a
 p.write_text(s.replace(a,b),encoding="utf8")
patch('local/build.py',"{key:N+'block/'+n,'particle'","{key:N+'block/'+n,'pole':N+'block/'+n,'particle'")
patch('a/ports/build.py','采用原包位置及颜色，未移植旧版配置页面和渐变动画。','Shift+H 选择四角和颜色，配置写盘并支持渐入滑动。')
patch('a/ports/build.py','会话内六个目标标记。旧版存盘坐标列表与传送功能未移植。','六个持久目标标记。O 打开列表，权限允许时可传送。')
patch('qa/Smoke.java','QA_Jurassic_1165','QA_Jurassic_1165_round2')
patch('qa/Smoke.java','        if(id.equals("jurassicraft:jeep_wrangler")){','''        if(id.equals("vc:viesdenburg"))try{
            java.lang.reflect.Field field=d.getClass().getDeclaredField("hold");field.setAccessible(true);
            net.minecraft.inventory.Inventory cargo=(net.minecraft.inventory.Inventory)field.get(d);
            cargo.func_70299_a(0,new ItemStack(Items.field_151045_i,12));
            Entity reload=type.func_200721_a(w);reload.func_70020_e(d.func_189511_e(new net.minecraft.nbt.CompoundNBT()));
            net.minecraft.inventory.Inventory result=(net.minecraft.inventory.Inventory)field.get(reload);
            if(result.func_70302_i_()!=9||result.func_70301_a(0).func_190916_E()!=12)throw new AssertionError("飞艇货舱读档");
            System.out.println("JC_QA AIRSHIP cargo OK");
            net.minecraft.server.MinecraftServer server=p.func_184102_h();
            for(String cmd:new String[]{"radius 13","per_tick 7","blocklimit 80","reloadconfig","help"}){
                if(server.func_195571_aL().func_197054_a().execute("veinminer "+cmd,server.func_195573_aM())!=1)throw new AssertionError(cmd);
            }
            System.out.println("JC_QA VEIN OK");
        }catch(Exception ex){throw new RuntimeException(ex);}
        if(id.equals("jurassicraft:jeep_wrangler")){''')

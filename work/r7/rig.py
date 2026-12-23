from pathlib import Path
w=Path(__file__).resolve().parents[1]
qa=w/'qa'
p=qa/'Smoke.java'
s=(w/'baseline06/qa/Smoke.java').read_text('utf-8-sig')
s=s.replace(' int step,delay;', ''' final String worldName="QA_Jurassic_1165_07_"+System.getProperty("jurassic.scenario","default").replaceAll("[^a-zA-Z0-9_-]","");
 int step,delay;''').replace('"QA_Jurassic_1165_06h"','worldName')
s=s.replace('   if(hungry!=null&&!ate&&e.phase==TickEvent.Phase.END){','   if(!e.player.field_70170_p.field_72995_K&&hungry!=null&&!ate&&e.phase==TickEvent.Phase.END){')
s=s.replace('     p.field_71075_bZ.field_75098_d=false;', '''     // 仅在隔离的验收世界搭建高处测试台，避免遮挡镜头和随机树木干扰。
     int px=p.func_233580_cy_().func_177958_n(),pz=p.func_233580_cy_().func_177952_p();
     for(int xx=-14;xx<=14;xx++)for(int zz=-10;zz<=22;zz++)w.func_175656_a(new BlockPos(px+xx,159,pz+zz),Blocks.field_196658_i.func_176223_P());
     p.func_70634_a(px+.5,160,pz+.5);
     p.field_71075_bZ.field_75098_d=false;
     Checks.run(w,p);''')
s=s.replace('       d.func_70012_b(e.player.', '''       if(!(d instanceof AgeableEntity))continue;
       d.func_70012_b(e.player.''')
s=s.replace('if(i%2==0 && d instanceof AgeableEntity)((AgeableEntity)d).func_70873_a(-24000);','''if(i%2==0 && d instanceof AgeableEntity)((AgeableEntity)d).func_70873_a(-240000);
       if(!t.getRegistryName().func_110623_a().equals("gallimimus"))((MobEntity)d).func_94061_f(true);''')
s=s.replace('     System.out.println("JC_QA spawned="+i);','''     p.field_71075_bZ.field_75098_d=true;
     System.out.println("JC_QA spawned="+i);''')
s=s.replace('if(b!=null)w.func_175656_a(pos,b.func_176223_P());','if(b!=null)w.func_175656_a(pos,b.func_176223_P());')
p.write_text(s,encoding="utf8")
p=w/'rig7/options.txt'
s=(w/'baseline06/options.txt').read_text('utf8')
import re
for k,v in {'renderDistance':'4','pauseOnLostFocus':'false','soundCategory_master':'0.0','maxFps':'60'}.items():
 s=re.sub('(?m)^'+k+':.*$',k+':'+v,s) if k+':' in s else s.rstrip()+'\n'+k+':'+v+'\n'
p.write_text(s,encoding='utf8')
p=w/'rig7/optionsshaders.txt'
p.write_text(re.sub('(?m)^shaderPack=.*$','shaderPack=OFF',(w/'baseline06/optionsshaders.txt').read_text("utf8")),encoding="utf8")


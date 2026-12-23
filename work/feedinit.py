from pathlib import Path
import shutil
w=Path(__file__).parent
base=w/'feed';jc=w/'jc'
shutil.copy2(base/'Feeding.java',jc/'src/Feeding.java')
exec((base/'patch.py').read_text('utf-8-sig').split("jc=base/'jc'\n",1)[1])
f=jc/'src/Lab.java'
s=f.read_text('utf8').replace('Math.round(d.k.hp))','Math.round(d.k.hp)+d.appetite.status())').replace('"在开阔地右键放生，草食喂小麦，肉食喂生牛肉。"', '''"在开阔地右键放生。喂食机上排放肉，下排放小麦等植物，出料口留空。",
              "恐龙会饥饿，能量过低会受伤。手册右键查看能量，喂食机请布置在附近。"''')
f.write_text(s,encoding='utf8')
f=w/'qa/Smoke.java'
s=f.read_text('utf8').replace(' boolean spawned;', ''' boolean spawned;
 Entity hungry;
 boolean ate;
''').replace('   if(!spawned && step==1', '''   if(hungry!=null&&!ate&&e.phase==TickEvent.Phase.END){
       net.minecraft.nbt.CompoundNBT snap=hungry.func_189511_e(new net.minecraft.nbt.CompoundNBT());
       if(snap.func_74762_e("DigestingFood")>0){ate=true;System.out.println("JC_QA FEED OK "+snap.func_74762_e("DigestingFood"));}
   }
   if(!spawned && step==1''').replace('     int i=0;','''     BlockPos feeder=p.func_233580_cy_().func_177982_a(-5,1,3);
     for(int xx=-2;xx<=1;xx++)for(int zz=-1;zz<=1;zz++){
       BlockPos t=feeder.func_177982_a(xx,0,zz);
       w.func_175656_a(t.func_177977_b(),Blocks.field_150348_b.func_176223_P());
       for(int h=0;h<4;h++)w.func_175656_a(t.func_177981_b(h),Blocks.field_150350_a.func_176223_P());
     }
     Block fb=ForgeRegistries.BLOCKS.getValue(new ResourceLocation("jurassicraft:feeder"));
     w.func_175656_a(feeder,fb.func_176223_P().func_206870_a(DirectionalBlock.field_176387_N,Direction.UP));
     ((net.minecraft.inventory.IInventory)w.func_175625_s(feeder)).func_70299_a(9,new ItemStack(Items.field_151015_O,8));
     int i=0;''').replace('       System.out.println("JC_QA entity', '''       if(t.getRegistryName().toString().equals("jurassicraft:gallimimus")){
          net.minecraft.nbt.CompoundNBT stats=d.func_189511_e(new net.minecraft.nbt.CompoundNBT());
          stats.func_74768_a("Energy",2000);d.func_70020_e(stats);
          d.func_70012_b(feeder.func_177958_n()-.6,feeder.func_177956_o(),feeder.func_177952_p()+.5,0,0);
          hungry=d;
       }
       System.out.println("JC_QA entity''')
f.write_text(s,encoding='utf8')


from pathlib import Path
w=Path(__file__).parent
f=w/'qa/Smoke.java'
s=f.read_text('utf-8-sig')
if 'TOTEMIC OK' in s:raise RuntimeError('已有')
s=s.replace('     System.out.println("JC_QA spawned="+i);','''     System.out.println("JC_QA spawned="+i);
     try{
        BlockPos altar=p.func_233580_cy_().func_177982_a(-1,3,-4);
        for(int dx=-2;dx<=2;dx++)for(int dz=-2;dz<=2;dz++){
           BlockPos target=altar.func_177982_a(dx,0,dz);
           w.func_175656_a(target.func_177977_b(),Blocks.field_150348_b.func_176223_P());
           for(int j=0;j<4;j++)w.func_175656_a(target.func_177981_b(j),Blocks.field_150350_a.func_176223_P());
        }
        w.func_175656_a(altar,ForgeRegistries.BLOCKS.getValue(new ResourceLocation("totemic:totem_base")).func_176223_P());
        for(int j=1;j<4;j++){
            Entity cow=EntityType.field_200796_j.func_200721_a(w);cow.func_70012_b(altar.func_177958_n()+1.5,altar.func_177956_o(),altar.func_177952_p()+j,0,0);w.func_217376_c(cow);
        }
        Class<?> cls=Class.forName("local.heritage.Totemic");
        java.lang.reflect.Method play=cls.getDeclaredMethod("play",ServerWorld.class,net.minecraft.entity.player.PlayerEntity.class,BlockPos.class,int.class,int.class);
        play.setAccessible(true);
        int baseBuff=0,baseBoss=0;
        for(Entity ent:w.func_241136_z_()){String id=ent.func_200600_R().getRegistryName().toString();if(id.equals("totemic:buffalo"))baseBuff++;if(id.equals("totemic:baykok"))baseBoss++;}
        for(int code:new int[]{3,31}){
            p.func_226284_e_(true);
            play.invoke(null,w,p,altar,code/10,20);play.invoke(null,w,p,altar,code%10,20);
            p.func_226284_e_(false);
            p.getPersistentData().func_74772_a("TotemLast",w.func_82737_E()-6);
            play.invoke(null,w,p,altar,1,300);
        }
        int buffalo=0,baykok=0;
        for(Entity ent:w.func_241136_z_()){
            String id=ent.func_200600_R().getRegistryName().toString();
            if(id.equals("totemic:buffalo"))buffalo++;
            if(id.equals("totemic:baykok"))baykok++;
        }
        System.out.println("JC_QA TOTEMIC before="+baseBuff+","+baseBoss+" now="+buffalo+","+baykok);
        if(buffalo-baseBuff==2&&baykok-baseBoss==1)System.out.println("JC_QA TOTEMIC OK");
     }catch(Exception ex){throw new RuntimeException(ex);}''')
f.write_text(s,encoding='utf8')


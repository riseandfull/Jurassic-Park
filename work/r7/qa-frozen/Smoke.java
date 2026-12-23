package local.test;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.MainMenuScreen;
import net.minecraft.world.*;
import net.minecraft.world.gen.settings.DimensionGeneratorSettings;
import net.minecraft.util.registry.DynamicRegistries;
import net.minecraft.util.datafix.codec.DatapackCodec;
import net.minecraft.util.ResourceLocation;
import net.minecraft.entity.*;
import forestry.api.apiculture.*;
import forestry.api.apiculture.genetics.*;
import net.minecraft.util.*;
import net.minecraft.item.*;
import net.minecraft.block.*;
import net.minecraft.util.math.*;
import net.minecraft.world.server.ServerWorld;

@Mod("jctest")
public class Smoke {
 final String[] scenes=System.getProperty("jurassic.scenario","default").split("[+]");
 int scene;
 volatile String worldName;
 private void selectScene(){
   String id=scenes[scene];
   if(!id.matches("[a-z0-9_-]+"))throw new IllegalArgumentException("不正确的专场名 "+id);
   worldName="QA_Jurassic_1165_07_"+id;
   System.setProperty("jurassic.scenario",id);
   System.out.println("JC_QA SCENE "+id);
   delay=0;labDelay=0;spawned=false;bodyWait=0;hungry=null;ration=null;ate=false;
   step=0;
 }
 volatile int step,delay;
 int labDelay;
 boolean spawned;
 int bodyWait;
 Entity hungry;
 net.minecraft.inventory.IInventory ration;
 boolean ate;

 public Smoke(){
   if(Boolean.getBoolean("jurassic.test")){
     selectScene();
     MinecraftForge.EVENT_BUS.addListener(this::client);
     MinecraftForge.EVENT_BUS.addListener(this::entity);
     MinecraftForge.EVENT_BUS.addListener(this::player);
   }
 }
 private void entity(net.minecraftforge.event.entity.EntityJoinWorldEvent event){
   if(event.getWorld().field_72995_K){
     Entity d=event.getEntity();
     String n=d.func_200600_R().getRegistryName().toString();
     if(n.startsWith("minecraft:player"))return;
     Object renderer=Minecraft.func_71410_x().func_175598_ae().func_78713_a(d);
     if(renderer==null||n.matches("(jurassicraft|drones|vc|cyberware):.*"))System.out.println("JC_QA renderer "+n+" "+(renderer==null?"MISSING":renderer.getClass().getName()));
   }
 }
 private void player(TickEvent.PlayerTickEvent e) {
   if(worldName.contains("shaderui")){
     if(step==1&&e.phase==TickEvent.Phase.END&&e.player instanceof net.minecraft.entity.player.ServerPlayerEntity&&e.player.field_70170_p.toString().contains(worldName))
       ShaderChecks.server((net.minecraft.entity.player.ServerPlayerEntity)e.player);
     return;
   }
   if(!e.player.field_70170_p.field_72995_K&&hungry!=null&&!ate&&e.phase==TickEvent.Phase.END){
       net.minecraft.nbt.CompoundNBT snap=hungry.func_189511_e(new net.minecraft.nbt.CompoundNBT());
       int remaining=ration.func_70301_a(9).func_190916_E();
       if(snap.func_74762_e("DigestingFood")>500&&remaining<8){ate=true;System.out.println("JC_QA FEED OK wheat=8->"+remaining+" digestion="+snap.func_74762_e("DigestingFood"));}
   }
   if(spawned&&step==1&&e.phase==TickEvent.Phase.END&&e.player.field_70170_p instanceof ServerWorld&&++bodyWait==4){
       CyberChecks.run((ServerWorld)e.player.field_70170_p,e.player);
   }
   if(worldName.contains("clinicui")&&spawned&&step==1&&e.phase==TickEvent.Phase.END&&e.player.field_70170_p instanceof ServerWorld){
       int dt=delay>=260?260:delay>=209?209:delay>=110?110:delay>=55?55:0;
       if(dt>labDelay){labDelay=dt;Checks.test("CLINIC_MENU_"+dt,()->CyberChecks.ui((ServerWorld)e.player.field_70170_p,e.player,dt));}
   }
   if(worldName.contains("geneui")&&spawned&&step==1&&e.phase==TickEvent.Phase.END&&e.player.field_70170_p instanceof ServerWorld){
       int dt=delay>=289?289:delay>=229?229:delay>=171?171:delay>=113?113:delay>=55?55:0;
       if(dt>labDelay){labDelay=dt;Checks.test("GEND_MENU_"+dt,()->GendustryChecks.ui((ServerWorld)e.player.field_70170_p,e.player,dt));}
   }
   if(worldName.contains("bookui")&&spawned&&step==1&&e.phase==TickEvent.Phase.END&&e.player.field_70170_p instanceof ServerWorld){
       int dt=delay>=252?252:delay>=206?206:delay>=45?45:0;
       if(dt>labDelay){labDelay=dt;Checks.test("BOOK_MENU_"+dt,()->BookChecks.ui((ServerWorld)e.player.field_70170_p,e.player,dt));}
   }
   if(worldName.contains("switchui")&&spawned&&step==1&&e.phase==TickEvent.Phase.END&&e.player.field_70170_p instanceof ServerWorld){
       int dt=delay>=178?178:delay>=131?131:delay>=95?95:delay>=40?40:0;
       if(dt>labDelay){labDelay=dt;Checks.test("CONFLICT_MENU_"+dt,()->ConflictChecks.ui((ServerWorld)e.player.field_70170_p,e.player,dt));}
   }
   if(worldName.contains("graveui")&&spawned&&step==1&&e.phase==TickEvent.Phase.END&&e.player.field_70170_p instanceof ServerWorld){
       int dt=delay>=191?191:delay>=173?173:delay>=143?143:delay>=91?91:delay>=42?42:0;
       if(dt>labDelay){labDelay=dt;Checks.test("GRAVE_MENU_"+dt,()->GraveChecks.ui((ServerWorld)e.player.field_70170_p,e.player,dt));}
   }
   if(worldName.contains("sortui")&&spawned&&step==1&&e.phase==TickEvent.Phase.END&&e.player.field_70170_p instanceof ServerWorld){
       int dt=delay>=209?209:delay>=155?155:delay>=106?106:delay>=40?40:0;
       if(dt>labDelay){labDelay=dt;Checks.test("SORT_MENU_"+dt,()->SortChecks.ui((ServerWorld)e.player.field_70170_p,e.player,dt));}
   }
   if(worldName.contains("shearui")&&spawned&&step==1&&e.phase==TickEvent.Phase.END&&e.player.field_70170_p instanceof ServerWorld){
       int dt=delay>=205?205:delay>=145?145:delay>=92?92:delay>=42?42:0;
       if(dt>labDelay){labDelay=dt;Checks.test("SHEAR_MENU_"+dt,()->ShearChecks.ui((ServerWorld)e.player.field_70170_p,e.player,dt));}
   }
   if((worldName.contains("itemui")||worldName.contains("fieldui"))&&spawned&&step==1&&e.phase==TickEvent.Phase.END&&e.player.field_70170_p instanceof ServerWorld){
       int dt=delay>=254?254:delay>=204?204:delay>=143?143:delay>=90?90:delay>=45?45:0;
       if(dt>labDelay){labDelay=dt;Checks.test("ITEM_MENU_"+dt,()->ItemPortChecks.ui((ServerWorld)e.player.field_70170_p,e.player,dt));}
   }
   if(worldName.contains("shieldui")&&spawned&&step==1&&e.phase==TickEvent.Phase.END&&e.player.field_70170_p instanceof ServerWorld){
       int dt=delay>=220?220:delay>=180?180:delay>=135?135:delay>=90?90:delay>=44?44:0;
       if(dt>labDelay){labDelay=dt;Checks.test("SHIELD_MENU_"+dt,()->ShieldChecks.ui((ServerWorld)e.player.field_70170_p,e.player,dt));}
   }
   if(worldName.contains("worldui")&&spawned&&step==1&&e.phase==TickEvent.Phase.END&&e.player.field_70170_p instanceof ServerWorld){
       int dt=delay>=205?205:delay>=155?155:delay>=120?120:delay>=45?45:0;
       if(dt>labDelay){labDelay=dt;Checks.test("WORLD_MENU_"+dt,()->WorldPortChecks.ui((ServerWorld)e.player.field_70170_p,e.player,dt));}
   }
   if(worldName.contains("foodui")&&spawned&&step==1&&e.phase==TickEvent.Phase.END&&e.player.field_70170_p instanceof ServerWorld){
       int dt=delay>=264?264:delay>=212?212:delay>=160?160:delay>=105?105:delay>=45?45:0;
       if(dt>labDelay){labDelay=dt;Checks.test("FOOD_MENU_"+dt,()->FoodPortChecks.ui((ServerWorld)e.player.field_70170_p,e.player,dt));}
   }
   if(worldName.contains("binoui")&&spawned&&step==1&&e.phase==TickEvent.Phase.END&&e.player.field_70170_p instanceof ServerWorld){
       int dt=delay>=294?294:delay>=250?250:delay>=149?149:delay>=47?47:0;
       if(dt>labDelay){labDelay=dt;Checks.test("BINO_MENU_"+dt,()->BinoChecks.ui((ServerWorld)e.player.field_70170_p,e.player,dt));}
   }
   if(worldName.contains("durui")&&spawned&&step==1&&e.phase==TickEvent.Phase.END&&e.player.field_70170_p instanceof ServerWorld){
       int dt=delay>=285?285:delay>=196?196:delay>=154?154:delay>=44?44:0;
       if(dt>labDelay){labDelay=dt;Checks.test("DUR_MENU_"+dt,()->DurabilityChecks.ui((ServerWorld)e.player.field_70170_p,e.player,dt));}
   }
   if(worldName.contains("mfsui")&&spawned&&step==1&&e.phase==TickEvent.Phase.END&&e.player.field_70170_p instanceof ServerWorld){
       int dt=delay>=254?254:delay>=204?204:delay>=143?143:delay>=90?90:delay>=45?45:0;
       if(dt>labDelay){labDelay=dt;Checks.test("MFS_MENU_"+dt,()->FlightChecks.ui((ServerWorld)e.player.field_70170_p,e.player,dt));}
   }
   if(worldName.contains("aaui")&&spawned&&step==1&&e.phase==TickEvent.Phase.END&&e.player.field_70170_p instanceof ServerWorld){
       int dt=delay>=726?726:delay>=685?685:delay>=625?625:delay>=610?610:delay>=555?555:delay>=495?495:delay>=425?425:delay>=370?370:delay>=315?315:delay>=264?264:delay>=212?212:delay>=160?160:delay>=105?105:delay>=45?45:0;
       if(dt>labDelay){labDelay=dt;Checks.test("AA_MENU_"+dt,()->ActuallyChecks.ui((ServerWorld)e.player.field_70170_p,e.player,dt));}
   }
   if(worldName.contains("survivalui")&&spawned&&step==1&&e.phase==TickEvent.Phase.END&&e.player.field_70170_p instanceof ServerWorld){
       int dt=delay>=140?140:delay>=98?98:delay>=69?69:delay>=45?45:0;
       if(dt>labDelay){labDelay=dt;Checks.test("SURVIVAL_MENU_"+dt,()->SurvivalChecks.ui((ServerWorld)e.player.field_70170_p,e.player,dt));}
   }
   if(worldName.contains("menuui")&&spawned&&step==1&&e.phase==TickEvent.Phase.END&&e.player.field_70170_p instanceof ServerWorld){
       int dt=delay>=254?254:delay>=204?204:delay>=143?143:delay>=90?90:delay>=45?45:0;
       if(dt>labDelay){labDelay=dt;Checks.test("MENU_MENU_"+dt,()->MenuChecks.ui((ServerWorld)e.player.field_70170_p,e.player,dt));}
   }
   if(worldName.contains("forestui")&&spawned&&step==1&&e.phase==TickEvent.Phase.END&&e.player.field_70170_p instanceof ServerWorld){
       int dt=delay>=45?45:0;
       if(dt>labDelay){labDelay=dt;Checks.test("FOREST_MENU_"+dt,()->ForestryChecks.ui((ServerWorld)e.player.field_70170_p,e.player,dt));}
   }
   if(worldName.contains("placeui")&&spawned&&step==1&&e.phase==TickEvent.Phase.END&&e.player.field_70170_p instanceof ServerWorld){
       int dt=delay>=254?254:delay>=204?204:delay>=143?143:delay>=90?90:delay>=45?45:0;
       if(dt>labDelay){labDelay=dt;Checks.test("PLACE_MENU_"+dt,()->PlaceChecks.ui((ServerWorld)e.player.field_70170_p,e.player,dt));}
   }
   if(worldName.contains("lightui")&&spawned&&step==1&&e.phase==TickEvent.Phase.END&&e.player.field_70170_p instanceof ServerWorld){
       int dt=delay>=254?254:delay>=204?204:delay>=143?143:delay>=90?90:delay>=45?45:0;
       if(dt>labDelay){labDelay=dt;Checks.test("LIGHT_MENU_"+dt,()->LightChecks.ui((ServerWorld)e.player.field_70170_p,e.player,dt));}
   }
   if(worldName.contains("utilityui")&&spawned&&step==1&&e.phase==TickEvent.Phase.END&&e.player.field_70170_p instanceof ServerWorld){
       int dt=delay>=254?254:delay>=204?204:delay>=143?143:delay>=90?90:delay>=45?45:0;
       if(dt>labDelay){labDelay=dt;Checks.test("UTILITY_MENU_"+dt,()->UtilityChecks.ui((ServerWorld)e.player.field_70170_p,e.player,dt));}
       if(delay>=269&&labDelay<269&&e.player instanceof net.minecraft.entity.player.ServerPlayerEntity){
           labDelay=269;Checks.test("BAUBLES_DEATH",()->BaublesChecks.die((net.minecraft.entity.player.ServerPlayerEntity)e.player));
       }
   }
   if(worldName.contains("tinkerui")&&spawned&&step==1&&e.phase==TickEvent.Phase.END&&e.player.field_70170_p instanceof ServerWorld){
       int dt=delay>=365?365:delay>=320?320:delay>=275?275:delay>=230?230:delay>=210?210:delay>=155?155:delay>=100?100:delay>=45?45:0;
       if(dt>labDelay){labDelay=dt;Checks.test("TINKER_MENU_"+dt,()->TinkerChecks.ui((ServerWorld)e.player.field_70170_p,e.player,dt));}
   }
   if(worldName.contains("aaextra")&&spawned&&step==1&&e.phase==TickEvent.Phase.END&&e.player.field_70170_p instanceof ServerWorld){
       int dt=delay>=465?465:delay>=405?405:delay>=345?345:delay>=285?285:delay>=225?225:delay>=165?165:delay>=105?105:delay>=45?45:0;
       if(dt>labDelay){labDelay=dt;Checks.test("AA_EXTRA_MENU_"+dt,()->ActuallyChecks.ui((ServerWorld)e.player.field_70170_p,e.player,1000+dt));}
   }
   if(worldName.contains("parkui")&&spawned&&step==1&&e.phase==TickEvent.Phase.END&&e.player.field_70170_p instanceof ServerWorld){
       int dt=delay>=45?45:0;
       if(dt>labDelay){labDelay=dt;Checks.test("PARK_MENU_"+dt,()->ParkChecks.ui((ServerWorld)e.player.field_70170_p,e.player,dt));}
   }
   if(worldName.contains("forestportui")&&spawned&&step==1&&e.phase==TickEvent.Phase.END&&e.player.field_70170_p instanceof ServerWorld){
       int dt=delay>=254?254:delay>=204?204:delay>=143?143:delay>=90?90:delay>=45?45:0;
       if(dt>labDelay){labDelay=dt;Checks.test("FORESTPORT_MENU_"+dt,()->ForestPortChecks.ui((ServerWorld)e.player.field_70170_p,e.player,dt));}
   }
   if(worldName.contains("aamachines")&&spawned&&step==1&&e.phase==TickEvent.Phase.END&&e.player.field_70170_p instanceof ServerWorld){
       int dt=delay>=795?795:delay>=745?745:delay>=695?695:delay>=645?645:delay>=595?595:delay>=545?545:delay>=495?495:delay>=445?445:delay>=395?395:delay>=345?345:delay>=295?295:delay>=245?245:delay>=195?195:delay>=145?145:delay>=95?95:delay>=45?45:0;
       if(dt>labDelay){labDelay=dt;Checks.test("AA_MACHINES_MENU_"+dt,()->ActuallyChecks.ui((ServerWorld)e.player.field_70170_p,e.player,2000+dt));}
   }
   if(worldName.contains("droneui")&&spawned&&step==1&&e.phase==TickEvent.Phase.END&&e.player.field_70170_p instanceof ServerWorld){
       int dt=delay>=313?313:delay>=230?230:delay>=187?187:delay>=127?127:delay>=55?55:0;
       if(dt>labDelay){labDelay=dt;Checks.test("DRONE_MENU_"+dt,()->DroneChecks.ui((ServerWorld)e.player.field_70170_p,e.player,dt));}
   }
   if(worldName.contains("drillui")&&spawned&&step==1&&e.phase==TickEvent.Phase.END&&e.player.field_70170_p instanceof ServerWorld&&++labDelay==60)Checks.test("DRILL_MENU",()->DrillChecks.open((ServerWorld)e.player.field_70170_p,e.player));
   if(worldName.contains("guideui")&&spawned&&step==1&&e.phase==TickEvent.Phase.END&&e.player.field_70170_p instanceof ServerWorld&&++labDelay==60)Checks.test("GUIDE_OPEN",()->{
       ItemStack book=Checks.stack("jurassicraft:field_guide");
       Checks.ok(book.func_77973_b().func_111207_a(book,e.player,(LivingEntity)hungry,Hand.MAIN_HAND)==ActionResultType.SUCCESS,"打开野外手册");
   });
   if(LabChecks.ui()&&spawned&&step==1&&e.phase==TickEvent.Phase.END&&e.player.field_70170_p instanceof ServerWorld){
       if(++labDelay==60)Checks.test("LAB_OPEN",()->LabChecks.open(e.player,(ServerWorld)e.player.field_70170_p));
       if(labDelay==289)Checks.test("LAB_SYNTH_OPEN",()->LabChecks.openSynth((ServerWorld)e.player.field_70170_p,e.player));
   }
   if(!spawned && step==1 && e.player.field_70170_p instanceof ServerWorld){
     spawned=true; ServerWorld w=(ServerWorld)e.player.field_70170_p;
     net.minecraft.entity.player.PlayerEntity p=e.player;
     if(!w.toString().contains(worldName)){System.out.println("JC_QA check world name "+w);return;}
     int existing=0;
     for(Entity d:w.func_241136_z_())if(d.func_200600_R().getRegistryName().func_110624_b().equals("jurassicraft") && d instanceof AgeableEntity)existing++;
     System.out.println("JC_QA existing="+existing);
     // 仅在隔离的验收世界搭建高处测试台，避免遮挡镜头和随机树木干扰。
     int px=p.func_233580_cy_().func_177958_n(),pz=p.func_233580_cy_().func_177952_p();
     for(int xx=-14;xx<=14;xx++)for(int zz=-10;zz<=22;zz++)w.func_175656_a(new BlockPos(px+xx,159,pz+zz),Blocks.field_196658_i.func_176223_P());
     p.func_70634_a(px+.5,160,pz+.5);
     p.field_71075_bZ.field_75098_d=false;
     Checks.run(w,p);LabChecks.run(w,p);if(worldName.contains("storageui"))OfficialChecks.run(w,p);DrillChecks.run(w,p);DroneChecks.run(w,p);ForestPortChecks.run(w,p);TinkerChecks.run(w,p);UtilityChecks.run(w,p);LightChecks.run(w,p);PlaceChecks.run(w,p);SurvivalChecks.run(w,p);ActuallyChecks.run(w,p);FlightChecks.run(w,p);BinoChecks.run(w,p);FoodPortChecks.run(w,p);WorldPortChecks.run(w,p);ShieldChecks.run(w,p);RingChecks.run(w,p);ItemPortChecks.run(w,p);SortChecks.run(w,p);ConflictChecks.run(w,p);ArrowChecks.run(w,p);GendustryChecks.run(w,p);ParkChecks.run(w,p);
     BlockPos washPos=p.func_233580_cy_().func_177982_a(5,1,3);
     try{
        BlockPos api=washPos.func_177982_a(2,1,2);
        Block bh=ForgeRegistries.BLOCKS.getValue(new ResourceLocation("gendustry:industrial_apiary"));
        if(existing>0&&w.func_175625_s(api)!=null)System.out.println("JC_QA previous hive "+w.func_175625_s(api).func_189515_b(new net.minecraft.nbt.CompoundNBT()).func_74775_l("apiary").func_74775_l("slot0").func_74779_i("id"));
        w.func_175656_a(api,Blocks.field_150350_a.func_176223_P());w.func_175656_a(api,bh.func_176223_P());
        net.minecraft.tileentity.TileEntity tile=w.func_175625_s(api);
        net.minecraft.nbt.CompoundNBT state=tile.func_189515_b(new net.minecraft.nbt.CompoundNBT());
        state.func_74768_a("FE",64000);
        // 此项专测断电运行。新蜂箱按旧版默认始终运行，另由 GEND_REDSTONE 检查四档切换。
        state.func_74774_a("rsmode",(byte)2);
        tile.func_230337_a_(bh.func_176223_P(),state);
        java.lang.reflect.Method apiary=tile.getClass().getDeclaredMethod("apiary");apiary.setAccessible(true);
        Object inv=apiary.invoke(tile);
        java.lang.reflect.Field owner=inv.getClass().getDeclaredField("owner");owner.setAccessible(true);owner.set(inv,p.func_146103_bH());
        net.minecraft.inventory.IInventory chest=(net.minecraft.inventory.IInventory)inv;
        IBeeRoot root=BeeManager.beeRootDefinition.maybe().get();
        ItemStack princess=root.createStack(root.getDefaultMember(),EnumBeeType.PRINCESS);
        ItemStack drone=root.createStack(root.getDefaultMember(),EnumBeeType.DRONE);
        if(!chest.func_94041_b(0,princess)||!chest.func_94041_b(1,drone)||chest.func_94041_b(0,drone))throw new AssertionError("蜂种检查");
        chest.func_70299_a(0,princess);chest.func_70299_a(1,drone);
        int slot=2;
        for(String k:new String[]{"prod","light","sky","plains","sealing","auto","sieve"}){
            chest.func_70299_a(slot++,new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation("gendustry:upgrade_"+k)),k.equals("prod")?3:1));
        }
        IBeeModifier mod=(IBeeModifier)inv;
        if(!mod.isSealed()||!mod.isSelfLighted()||Math.abs(mod.getProductionModifier(null,1)-1.728)>.001)throw new AssertionError("升级卡");
        w.func_175656_a(api.func_177984_a(),Blocks.field_150451_bX.func_176223_P());
        net.minecraft.tileentity.ITickableTileEntity ticks=(net.minecraft.tileentity.ITickableTileEntity)tile;
        ticks.func_73660_a();
        if(tile.func_189515_b(new net.minecraft.nbt.CompoundNBT()).func_74762_e("FE")!=64000)throw new AssertionError("红石暂停");
        w.func_175656_a(api.func_177984_a(),Blocks.field_150350_a.func_176223_P());
        for(int j=0;j<320;j++)ticks.func_73660_a();
        state=tile.func_189515_b(new net.minecraft.nbt.CompoundNBT());
        System.out.println("JC_QA hive "+root.getType(chest.func_70301_a(0))+" FE="+state.func_74762_e("FE"));
        tile.func_230337_a_(bh.func_176223_P(),state);
        ticks.func_73660_a();
        chest=(net.minecraft.inventory.IInventory)apiary.invoke(tile);
        if(root.getType(chest.func_70301_a(0)).orElse(null)==EnumBeeType.QUEEN&&chest.func_70301_a(2).func_190916_E()==3&&state.func_74762_e("FE")<64000)System.out.println("JC_QA HIVE OK");
        else throw new AssertionError("皇后、已装升级卡或蜂箱能量未能存读");
     }catch(Throwable error){error.printStackTrace();System.out.println("JC_QA HIVE FAILURE "+error);}
     Block wash=ForgeRegistries.BLOCKS.getValue(new ResourceLocation("jurassicraft","cleaning_station"));
     BlockState washState=wash.func_176223_P();
     w.func_175656_a(washPos,Blocks.field_150350_a.func_176223_P());w.func_175656_a(washPos,washState);
     BlockRayTraceResult washHit=new BlockRayTraceResult(new net.minecraft.util.math.vector.Vector3d(0,0,0),Direction.UP,washPos,false);
     Block sticks=ForgeRegistries.BLOCKS.getValue(new ResourceLocation("immcraft:sticks"));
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
     for(String sp:new String[]{"brachiosaurus","dilophosaurus","gallimimus","parasaurolophus","triceratops","tyrannosaurus","velociraptor"}){
       String[] machines={"fossil_grinder","dna_extractor","dna_sequencer","dna_synthesizer","embryonic_machine","embryo_calcification_machine","incubator"};
       String[] products={"_tissue","_dna","_genome","_sample","_embryo","_egg","_hatched_egg"};
       p.func_184611_a(Hand.MAIN_HAND,new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation("jurassicraft",sp+"_skull_fresh"))));
       String genes="";
       for(int m=0;m<7;m++){
          if(m>=2){
              String[] costs=m==2?new String[]{"storage_disc"}:m==3?new String[]{"empty_test_tube","dna_base_material"}:m==4?new String[]{"petri_dish","empty_syringe"}:m==5?new String[]{"egg"}:new String[]{"peat_moss"};
              for(int ci=0;ci<costs.length;ci++)p.field_71071_by.func_70299_a(24+ci,new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation(m==5?"minecraft":"jurassicraft",costs[ci]))));
          }
          BlockPos pos=p.func_233580_cy_().func_177982_a(m-3,1,3);
          Block b=ForgeRegistries.BLOCKS.getValue(new ResourceLocation("jurassicraft",machines[m]));BlockState st=b.func_176223_P();
          w.func_175656_a(pos,st);
          BlockRayTraceResult hit=new BlockRayTraceResult(new net.minecraft.util.math.vector.Vector3d(pos.func_177958_n()+.5,pos.func_177956_o()+1,pos.func_177952_p()+.5),Direction.UP,pos,false);
          b.func_225533_a_(st,w,pos,p,Hand.MAIN_HAND,hit);
          net.minecraft.tileentity.TileEntity te=w.func_175625_s(pos);
          net.minecraft.nbt.CompoundNBT data=te.func_189517_E_();
          if(!p.func_184614_ca().func_190926_b()||data.func_74763_f("Finish")<=w.func_82737_E())throw new AssertionError("加工未启动 "+machines[m]);
          data.func_74772_a("Finish",w.func_82737_E());te.func_230337_a_(st,data);
          b.func_225533_a_(st,w,pos,p,Hand.MAIN_HAND,hit);
          if(!p.func_184614_ca().func_77973_b().getRegistryName().toString().equals("jurassicraft:"+sp+products[m]))throw new AssertionError("加工产物异常 "+machines[m]);
          String sequence=p.func_184614_ca().func_77978_p().func_74779_i("Genetics");
          if(m==0)genes=sequence;
          if(!genes.matches("[ACGT]{10}")||!genes.equals(sequence))throw new AssertionError("遗传数据断裂 "+m);
          if(m==2){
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
     System.out.println("JC_QA GENETICS OK");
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
     for(String board:new String[]{"paddock_sign_brachiosaurus","attraction_sign_gallimimus_valley_plants","ginkgo_stairs","paleo_bale_cycad"}){
       Block b=ForgeRegistries.BLOCKS.getValue(new ResourceLocation("jurassicraft:"+board));
       if(b==null)throw new AssertionError("未注册 "+board);
       w.func_175656_a(p.func_233580_cy_().func_177982_a(-8+(board.hashCode()&3),2,7),b.func_176223_P());
     }
     System.out.println("JC_QA LAB 7x7 accelerated NBT OK");
     p.field_71075_bZ.field_75098_d=true;
     for(String id:new String[]{"jurassicraft:jeep_wrangler","vc:viesdenburg","drones:drone","cyberware:cyberzombie"}){
        EntityType<?> type=ForgeRegistries.ENTITIES.getValue(new ResourceLocation(id));
        if(type==null){System.out.println("JC_QA missing "+id);continue;}
        Entity d=type.func_200721_a(w);
        if(id.equals("drones:drone"))try{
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
        if(id.equals("vc:viesdenburg"))try{
            java.lang.reflect.Field field=d.getClass().getDeclaredField("hold");field.setAccessible(true);
            net.minecraft.inventory.Inventory cargo=(net.minecraft.inventory.Inventory)field.get(d);
            cargo.func_70299_a(7,new ItemStack(Items.field_151045_i,12));
            Entity reload=type.func_200721_a(w);reload.func_70020_e(d.func_189511_e(new net.minecraft.nbt.CompoundNBT()));
            net.minecraft.inventory.Inventory result=(net.minecraft.inventory.Inventory)field.get(reload);
            if(result.func_70302_i_()!=9||result.func_70301_a(7).func_190916_E()!=12)throw new AssertionError("飞艇货舱读档");
            System.out.println("JC_QA AIRSHIP cargo OK");
            net.minecraft.server.MinecraftServer server=p.func_184102_h();
            for(String cmd:new String[]{"radius 13","per_tick 7","blocklimit 80","reloadconfig","help"}){
                if(server.func_195571_aL().func_197054_a().execute("veinminer "+cmd,server.func_195573_aM())!=1)throw new AssertionError(cmd);
            }
            System.out.println("JC_QA VEIN OK");
        }catch(Exception ex){throw new RuntimeException(ex);}
        if(id.equals("jurassicraft:jeep_wrangler")){
            d.func_70012_b(p.func_226277_ct_()-6,p.func_226278_cu_()+5,p.func_226281_cx_()+6,0,0);
            for(int seat=0;seat<5;seat++){
                Entity passenger=ForgeRegistries.ENTITIES.getValue(new ResourceLocation("minecraft:pig")).func_200721_a(w);
                boolean result=passenger.func_184220_m(d);
                if(result!=(seat<4))throw new AssertionError("座位 "+seat);
            }
            d.func_184226_ay();
            if(!w.func_217376_c(d))throw new AssertionError("吉普生成");
            System.out.println("JC_QA JEEP 4 seats OK");continue;
        }
        d.func_70012_b(p.func_226277_ct_()+4,p.func_226278_cu_()+2,p.func_226281_cx_()+5,0,0);
        System.out.println("JC_QA extra "+id+" "+w.func_217376_c(d));
     }
     int count=0;
     for(String id:new String[]{"immcraft:workbench","immcraft:furnace","totemic:totem_base","totemic:totem_horse","simplycaterpillar:drillheads","cyberware:surgery","cyberware:charger","actuallyadditions:bio_reactor","sonarcore:stable_stone_red","godweapons:dark_steel_ore","jurassicraft:small_cycad"}){
        Block b=ForgeRegistries.BLOCKS.getValue(new ResourceLocation(id));
        BlockPos pos=p.func_233580_cy_().func_177982_a(count++-5,0,4);
        if(b!=null)w.func_175656_a(pos,b.func_176223_P());else System.out.println("JC_QA missing block "+id);
     }


     Block fig=ForgeRegistries.BLOCKS.getValue(new ResourceLocation("jurassicraft:action_figure_block"));
     int number=0;
     for(BlockState s:fig.func_176194_O().func_177619_a()){
        if(number%8==0){
            BlockPos pt=p.func_233580_cy_().func_177982_a(number/8-3,2,3);
            w.func_175656_a(pt,s);
            if(w.func_175625_s(pt)==null)throw new AssertionError("手办方块实体");
        }
        number++;
     }
     System.out.println("JC_QA FIGURES states="+number);
     BlockPos feeder=p.func_233580_cy_().func_177982_a(-5,1,3);
     for(int xx=-2;xx<=1;xx++)for(int zz=-1;zz<=1;zz++){
       BlockPos t=feeder.func_177982_a(xx,0,zz);
       w.func_175656_a(t.func_177977_b(),Blocks.field_150348_b.func_176223_P());
       for(int h=0;h<4;h++)w.func_175656_a(t.func_177981_b(h),Blocks.field_150350_a.func_176223_P());
     }
     Block fb=ForgeRegistries.BLOCKS.getValue(new ResourceLocation("jurassicraft:feeder"));
     w.func_175656_a(feeder,fb.func_176223_P().func_206870_a(DirectionalBlock.field_176387_N,Direction.UP));
     ((net.minecraft.inventory.IInventory)w.func_175625_s(feeder)).func_70299_a(9,new ItemStack(Items.field_151015_O,8));
     ration=(net.minecraft.inventory.IInventory)w.func_175625_s(feeder);
     for(net.minecraft.entity.item.ItemEntity food:w.func_217357_a(net.minecraft.entity.item.ItemEntity.class,p.func_174813_aQ().func_186662_g(24)))food.func_70106_y();
     int i=0;
     for(EntityType<?> t:ForgeRegistries.ENTITIES.getValues()) if(t.getRegistryName().func_110624_b().equals("jurassicraft")&&t!=ForgeRegistries.ENTITIES.getValue(new ResourceLocation("jurassicraft:jeep_wrangler"))){
       Entity d=t.func_200721_a(w);
       if(!(d instanceof AgeableEntity))continue;
       d.func_70012_b(e.player.func_226277_ct_()+3*(i%4-1),e.player.func_226278_cu_()+3,e.player.func_226281_cx_()+6+i/4*5,120,0);
       if(i%2==0 && d instanceof AgeableEntity)((AgeableEntity)d).func_70873_a(-240000);
       if(!t.getRegistryName().func_110623_a().equals("gallimimus"))((MobEntity)d).func_94061_f(true);
       if(t.getRegistryName().toString().equals("jurassicraft:gallimimus")){
          net.minecraft.nbt.CompoundNBT stats=d.func_189511_e(new net.minecraft.nbt.CompoundNBT());
          stats.func_74768_a("Water",38000);stats.func_74768_a("Energy",2000);d.func_70020_e(stats);
          d.func_70012_b(feeder.func_177958_n()-.6,feeder.func_177956_o(),feeder.func_177952_p()+.5,0,0);
          hungry=d;
       }
       System.out.println("JC_QA entity "+t.getRegistryName()+" "+w.func_217376_c(d));i++;
     }
     p.field_71075_bZ.field_75098_d=true;
     System.out.println("JC_QA spawned="+i);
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
            for(int note=0;note<5;note++)for(int k=0;k<20;k++)play.invoke(null,w,p,altar,note,7);
            if(code==31)for(int k=0;k<81;k++)((net.minecraft.tileentity.ITickableTileEntity)w.func_175625_s(altar)).func_73660_a();
        }
        int buffalo=0,baykok=0;
        for(Entity ent:w.func_241136_z_()){
            String id=ent.func_200600_R().getRegistryName().toString();
            if(id.equals("totemic:buffalo"))buffalo++;
            if(id.equals("totemic:baykok"))baykok++;
        }
        System.out.println("JC_QA TOTEMIC before="+baseBuff+","+baseBoss+" now="+buffalo+","+baykok);
        if(buffalo-baseBuff==2&&baykok-baseBoss==1)System.out.println("JC_QA TOTEMIC OK");
     }catch(Exception ex){throw new RuntimeException(ex);}
   }
 }
 private void client(TickEvent.ClientTickEvent e){
   if(e.phase!=TickEvent.Phase.END)return;
   Minecraft m=Minecraft.func_71410_x();
   if(step==1&&worldName.contains("shaderui")){
     if(m.field_71439_g!=null&&ShaderChecks.client(m)){
       System.out.println("JC_QA WORLD OK");step=2;delay=0;
       m.field_71441_e.func_72882_A();m.func_213254_o();m.func_147108_a(new MainMenuScreen());
     }
     return;
   }
   if(step==1&&m.field_71439_g!=null){
     m.field_71474_y.field_82881_y=false;
     if(delay==80){
        m.field_71439_g.field_70177_z=0;m.field_71439_g.field_70125_A=2;
        m.field_71474_y.field_74319_N=true;
     }
     if(worldName.contains("storageui")&&delay==108)Checks.test("SKIN_LOCAL",()->SkinChecks.inspect(m));
     if(worldName.contains("clinicui")&&(delay==90||delay==145||delay==235))Checks.test("CLINIC_UI_"+delay,()->CyberChecks.inspect(m,delay));
     if(worldName.contains("geneui")&&(delay==300||delay==336))Checks.test("GEND_JEI_"+delay,()->GendustryChecks.browse(m,delay));
     if(worldName.contains("geneui")&&(delay==95||delay==153||delay==211||delay==269))Checks.test("GEND_UI_"+delay,()->GendustryChecks.inspect(m,delay));
     if(worldName.contains("bookui")&&(delay==256||delay==266||delay==271))Checks.test("ARROW_UI_"+delay,()->ArrowChecks.gui(m,delay));
     if(worldName.contains("bookui")&&(delay==72||delay==90||delay==96||delay==110||delay==120||delay==133||delay==144||delay==156||delay==166||delay==178||delay==185||delay==224))Checks.test("BOOK_UI_"+delay,()->BookChecks.inspect(m,delay));
     if(worldName.contains("switchui")&&(delay==53||delay==76||delay==84||delay==115||delay==122||delay==157||delay==170))Checks.test("CONFLICT_UI_"+delay,()->ConflictChecks.inspect(m,delay));
     if(worldName.contains("graveui")&&(delay==59||delay==80||delay==108||delay==125||delay==154||delay==184))Checks.test("GRAVE_UI_"+delay,()->GraveChecks.inspect(m,delay));
     if(worldName.contains("sortui")&&(delay==59||delay==74||delay==85||delay==95||delay==128||delay==137||delay==175||delay==191))Checks.test("SORT_UI_"+delay,()->SortChecks.inspect(m,delay));
     if(worldName.contains("shearui")&&(delay==68||delay==80||delay==118||delay==177||delay==195))Checks.test("SHEAR_UI_"+delay,()->ShearChecks.inspect(m,delay));
     if((worldName.contains("itemui")||worldName.contains("fieldui"))&&(delay==64||delay==82||delay==115||delay==133||delay==170||delay==192||delay==224||delay==243))Checks.test("ITEM_UI_"+delay,()->ItemPortChecks.inspect(m,delay));
     if(worldName.contains("shieldui")&&(delay==68||delay==80||delay==118||delay==160||delay==204||delay==229))Checks.test("SHIELD_UI_"+delay,()->ShieldChecks.inspect(m,delay));
     if(worldName.contains("worldui")&&(delay==65||delay==80||delay==92||delay==98||delay==104||delay==110||delay==141||delay==188||delay==218))Checks.test("WORLD_UI_"+delay,()->WorldPortChecks.inspect(m,delay));
     if(worldName.contains("foodui")&&(delay==65||delay==80||delay==96||delay==130||delay==185||delay==238))Checks.test("FOOD_UI_"+delay,()->FoodPortChecks.inspect(m,delay));
     if(worldName.contains("binoui")&&(delay==73||delay==81||delay==96||delay==110||delay==135||delay==165||delay==190||delay==212||delay==235||delay==274))Checks.test("BINO_UI_"+delay,()->BinoChecks.inspect(m,delay));
     if(worldName.contains("durui")&&(delay==68||delay==82||delay==96||delay==110||delay==140||delay==174||delay==217||delay==235||delay==245||delay==270||delay==285))Checks.test("DUR_UI_"+delay,()->DurabilityChecks.inspect(m,delay));
     if(worldName.contains("mfsui")&&(delay==64||delay==82||delay==115||delay==133||delay==170||delay==192||delay==224||delay==243))Checks.test("MFS_UI_"+delay,()->FlightChecks.inspect(m,delay));
     if(worldName.contains("aajei")&&delay>=60&&delay<=380&&delay%20==0)Checks.test("AA_JEI_UI_"+delay,()->ActuallyChecks.inspect(m,3000+delay));
     if(worldName.contains("aaui")&&(delay==55||delay==65||delay==80||delay==96||delay==130||delay==185||delay==238||delay==290||delay==340||delay==395||delay==450||delay==477||delay==521||delay==545||delay==576||delay==598||delay==650||delay==675||delay==710))Checks.test("AA_UI_"+delay,()->ActuallyChecks.inspect(m,delay));
     if(worldName.contains("survivalui")&&(delay==64||delay==77||delay==80||delay==123||delay==168))Checks.test("SURVIVAL_UI_"+delay,()->SurvivalChecks.inspect(m,delay));
     if(worldName.contains("menuui")&&(delay==64||delay==82||delay==115||delay==133||delay==170||delay==192||delay==202||delay==224||delay==243))Checks.test("MENU_UI_"+delay,()->MenuChecks.inspect(m,delay));
     if(worldName.contains("forestui")&&(delay==72||delay==88||delay==105||delay==120||delay==135||delay==152||delay==168||delay==184||delay==207))Checks.test("FOREST_UI_"+delay,()->ForestryChecks.inspect(m,delay));
     if(worldName.contains("placeui")&&(delay==64||delay==82||delay==115||delay==133||delay==170||delay==192||delay==224||delay==243))Checks.test("PLACE_UI_"+delay,()->PlaceChecks.inspect(m,delay));
     if(worldName.contains("lightui")&&(delay==64||delay==82||delay==115||delay==133||delay==170||delay==192||delay==224||delay==243))Checks.test("LIGHT_UI_"+delay,()->LightChecks.inspect(m,delay));
     if(worldName.contains("utilityui")&&(delay==300||delay==354))Checks.test("BAUBLES_UI_"+delay,()->BaublesChecks.screen(m,delay));
     if(worldName.contains("utilityui")&&(delay==64||delay==82||delay==115||delay==133||delay==170||delay==192||delay==224||delay==243))Checks.test("UTILITY_UI_"+delay,()->UtilityChecks.inspect(m,delay));
     if(worldName.contains("tinkerui")&&(delay==80||delay==120||delay==135||delay==175||delay==190||delay==260||delay==305||delay==350))Checks.test("TINKER_UI_"+delay,()->TinkerChecks.inspect(m,delay));
     if(worldName.contains("aaextra")&&(delay==70||delay==90||delay==130||delay==150||delay==190||delay==210||delay==250||delay==270||delay==310||delay==330||delay==370||delay==390||delay==430||delay==450))Checks.test("AA_EXTRA_UI_"+delay,()->ActuallyChecks.inspect(m,1000+delay));
     if(worldName.contains("parkui")&&delay==80)Checks.test("CLIENT_ZH_CN",()->LanguageChecks.run(m));
     if(worldName.contains("parkui")&&(delay==64||delay==80||delay==92||delay==102||delay==114||delay==124||delay==136||delay==146||delay==158||delay==168||delay==180||delay==190||delay==202||delay==212||delay==224||delay==244))Checks.test("PARK_UI_"+delay,()->ParkChecks.inspect(m,delay));
     if(worldName.contains("forestportui")&&(delay==64||delay==82||delay==115||delay==133||delay==170||delay==192||delay==224||delay==243))Checks.test("FORESTPORT_UI_"+delay,()->ForestPortChecks.inspect(m,delay));
     if(worldName.contains("aamachines")&&(delay==64||delay==83||delay==114||delay==133||delay==164||delay==183||delay==214||delay==233||delay==264||delay==283||delay==314||delay==333||delay==364||delay==383||delay==414||delay==433||delay==464||delay==483||delay==514||delay==533||delay==564||delay==583||delay==614||delay==633||delay==664||delay==683||delay==714||delay==733||delay==764||delay==783))Checks.test("AA_MACHINES_UI_"+delay,()->ActuallyChecks.inspect(m,2000+delay));
     if(worldName.contains("droneui")&&(delay==93||delay==112||delay==150||delay==172||delay==212||delay==258||delay==280||delay==301))Checks.test("DRONE_UI_"+delay,()->DroneChecks.inspect(m,delay));
     if(worldName.contains("drillui")&&(delay==110||delay==130||delay==150))Checks.test("DRILL_UI_"+delay,()->DrillChecks.inspect(m,delay));
     if(worldName.contains("guideui")&&(delay==110||delay==132||delay==155))Checks.test("GUIDEVIEW_"+delay,()->{
        Checks.ok(m.field_71462_r!=null&&m.field_71462_r.getClass().getName().equals("local.jurassic.GuideView"),"手册界面 "+m.field_71462_r);
        net.minecraft.util.ScreenShotHelper.func_148259_a(m.field_71412_D,"QA-guide-"+delay+".png",m.func_228018_at_().func_198109_k(),m.func_228018_at_().func_198091_l(),m.func_147110_a(),msg->System.out.println("JC_QA guide "+msg.getString()));
        m.field_71462_r.func_231046_a_(262,0,0);
     });
     if(delay==145){
       net.minecraft.util.ScreenShotHelper.func_148259_a(m.field_71412_D,"QA-lab.png",m.func_228018_at_().func_198109_k(),m.func_228018_at_().func_198091_l(),m.func_147110_a(),msg->System.out.println("JC_QA shot "+msg.getString()));
     }
     if(delay==150)m.field_71474_y.field_74319_N=false;
     if(LabChecks.ui()){
        if(delay==117)Checks.test("LAB_JEI_INDEX",LabJeiChecks::index);
        if(delay>=111)m.func_193033_an().func_191788_b();
        if(delay==160)Checks.test("LAB_UI",()->LabChecks.inspect(m));
        if(delay==317||delay==341)Checks.test("LAB_SYNTH_UI_"+delay,()->LabChecks.checkSynth(m,delay));
        if(delay==352&&m.field_71462_r!=null)m.func_147108_a(null);
        if(delay==167||delay==193||delay==205||delay==226||delay==240||delay==263)Checks.test("LAB_JEI_SCREEN_"+delay,()->LabJeiChecks.frame(m,delay));
     }
   }
   if(step==0 && m.field_71462_r instanceof MainMenuScreen && ++delay>65){
     for(EntityType<?> type:ForgeRegistries.ENTITIES.getValues()){
       String n=type.getRegistryName().toString();
       if(!n.startsWith("minecraft:")&&!m.func_175598_ae().field_78729_o.containsKey(type))System.out.println("JC_QA renderer MISSING "+n);
     }
     System.out.println("JC_QA MENU");step=1;delay=0;
     String name=worldName;
     if(new java.io.File("saves/"+name+"/level.dat").isFile()){
       m.func_238191_a_(name);return;
     }
     DynamicRegistries.Impl regs=DynamicRegistries.func_239770_b_();
     WorldSettings settings=new WorldSettings(name,GameType.CREATIVE,false,Difficulty.NORMAL,true,new GameRules(),DatapackCodec.field_234880_a_);
     m.func_238192_a_(name,settings,regs,DimensionGeneratorSettings.func_242752_a(regs));
   }else if(step==1 && m.field_71439_g!=null && m.field_71441_e!=null && ++delay>(LabChecks.ui()?369:worldName.contains("aajei")?405:worldName.contains("aamachines")?815:worldName.contains("forestportui")?267:worldName.contains("parkui")?265:worldName.contains("aaextra")?485:worldName.contains("tinkerui")?377:worldName.contains("utilityui")?389:worldName.contains("lightui")?267:worldName.contains("placeui")?267:worldName.contains("forestui")?230:worldName.contains("menuui")?267:worldName.contains("survivalui")?196:worldName.contains("aaui")?750:worldName.contains("mfsui")?267:worldName.contains("durui")?302:worldName.contains("binoui")?310:worldName.contains("foodui")?280:worldName.contains("worldui")?240:worldName.contains("shieldui")?236:(worldName.contains("itemui")||worldName.contains("fieldui"))?267:worldName.contains("shearui")?227:worldName.contains("sortui")?232:worldName.contains("graveui")?218:worldName.contains("switchui")?205:worldName.contains("bookui")?278:worldName.contains("geneui")?358:worldName.contains("clinicui")?285:worldName.contains("droneui")?337:180)){
     System.out.println("JC_QA WORLD OK");step=2; delay=0;
     m.field_71441_e.func_72882_A();m.func_213254_o(); m.func_147108_a(new MainMenuScreen());
   }else if(step==2 && ++delay>45){
     if(!(m.field_71462_r instanceof MainMenuScreen)&&delay<250)return;
     if(!(m.field_71462_r instanceof MainMenuScreen))throw new IllegalStateException("未回到主菜单");
     System.out.println("JC_QA RETURN OK");
     if(++scene==scenes.length){step=3;m.func_71400_g();}else selectScene();
   }
 }
}


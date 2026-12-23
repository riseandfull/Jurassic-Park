package local.test;
import java.util.*;
import net.minecraft.inventory.*;
import net.minecraftforge.items.*;
import net.minecraft.block.*;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.*;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.entity.player.*;
import net.minecraft.item.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.tileentity.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.registries.ForgeRegistries;
import static local.test.Checks.*;

public final class WorldPortChecks {
    static final String T="totemic:",I="immcraft:",S="sonarcore:";
    static Class<?> type(String key)throws Exception{return Class.forName("local.heritage."+key);}
    static ItemUseContext ctx(PlayerEntity p,BlockPos q){
        return new ItemUseContext(p,Hand.MAIN_HAND,new BlockRayTraceResult(new Vector3d(q.func_177958_n()+.5,q.func_177956_o()+1,q.func_177952_p()+.5),Direction.UP,q,false));
    }
    static BlockPos point(PlayerEntity p,int dx,int dz){return new BlockPos(p.func_233580_cy_().func_177958_n()+dx,214,p.func_233580_cy_().func_177952_p()+dz);}
    static void put(ServerWorld w,BlockPos p,String key){w.func_175656_a(p,block(key).func_176223_P());}
    static void clear(ServerWorld w,BlockPos p){if(!w.func_175623_d(p)||!w.func_204610_c(p).func_206888_e())w.func_175656_a(p,Blocks.field_150350_a.func_176223_P());}
    static void empty(ServerWorld w,BlockPos p,int r,int h){
        for(int x=-r;x<=r;x++)for(int z=-r;z<=r;z++)for(int y=0;y<h;y++)clear(w,p.func_177982_a(x,y,z));
    }
    static void run(ServerWorld w,PlayerEntity p){
        ItemStack held=p.func_184614_ca();boolean sneak=p.func_225608_bj_(),creative=p.field_71075_bZ.field_75098_d;
        try{
            p.func_226284_e_(false);p.field_71075_bZ.field_75098_d=false;
            test("WORLDPORT_TOTEMIC_TREE",()->tree(w,p));
            test("WORLDPORT_TOTEMIC_RITES",()->rites(w,p));
            test("WORLDPORT_TOTEMIC_TIPI",()->camp(w,p));
            test("WORLDPORT_IMM_BENCH",()->bench(w,p));
            test("WORLDPORT_IMM_STORAGE",()->storage(w,p));
            test("WORLDPORT_IMM_FIRE",()->fire(w,p));
            test("WORLDPORT_SONAR_CONNECTIONS",()->connections(w,p));
            test("WORLDPORT_CAMP_MEAL",()->meal(w,p));
        } finally {p.func_226284_e_(sneak);p.field_71075_bZ.field_75098_d=creative;p.func_184611_a(Hand.MAIN_HAND,held);}
    }
    static void tree(ServerWorld w,PlayerEntity p)throws Exception{
        for(String id:new String[]{"cedar_planks","totem_torch","totemic_staff","bark_stripper","jingle_dress","iron_bells","iron_nugget","rattle","tipi_wool"}){
            ok(w.func_199532_z().func_215367_a(new ResourceLocation(T+id)).isPresent(),"找不到配方 "+id);
        }
        BlockPos a=point(p,5,3);empty(w,a,4,12);
        put(w,a.func_177977_b(),"minecraft:dirt");put(w,a,"minecraft:oak_sapling");
        call(type("TotemicMusic"),"grow",w,a,false);
        ok(w.func_180495_p(a).func_177230_c()==block(T+"cedar_sapling"),"圆舞曲转化树苗");
        ok((boolean)call(type("TotemicWood$Cedar"),"grow",w,a,new Random(7)),"红柏生长");
        int trunk=0;while(trunk<11&&w.func_180495_p(a.func_177981_b(trunk)).func_177230_c()==block(T+"cedar_log"))trunk++;
        ok(trunk>=7&&trunk<=9&&w.func_180495_p(a.func_177981_b(trunk)).func_177230_c()==block(T+"cedar_leaves"),"主干和树冠");
        ItemStack tool=stack(T+"bark_stripper");p.func_184611_a(Hand.MAIN_HAND,tool);
        for(int n=0;n<5;n++){
            ok(w.func_180495_p(a).func_177230_c()==block(T+"cedar_log"),"过早剥皮");
            tool.func_77973_b().func_195939_a(ctx(p,a));
        }
        ok(w.func_180495_p(a).func_177230_c()==block(T+"stripped_cedar_log")&&tool.func_77952_i()==1,"五次剥皮与耐久");
        ItemStack knife=stack(T+"whittling_knife");p.func_184611_a(Hand.MAIN_HAND,knife);
        knife.func_77973_b().func_195939_a(ctx(p,a));
        ok(w.func_180495_p(a).func_177230_c()==block(T+"totem_base")&&w.func_180495_p(a).toString().contains("wood=6"),"木材与基座");
        ok((int)call(w.func_175625_s(a),"woodBonus")>=5,"红柏加成");
        empty(w,a,4,12);clear(w,a.func_177977_b());
    }
    static void note(ServerWorld w,PlayerEntity p,BlockPos a,int note,int value)throws Exception{
        call(type("Totemic"),"play",w,p,a,note,value);
    }
    static void rites(ServerWorld w,PlayerEntity p)throws Exception{
        BlockPos a=point(p,-3,0);empty(w,a,3,5);put(w,a,T+"totem_base");TileEntity tile=w.func_175625_s(a);
        ok(tile instanceof ITickableTileEntity,"基座数据");
        p.func_226284_e_(true);note(w,p,a,1,5);note(w,p,a,1,5);p.func_226284_e_(false);
        for(int i=0;i<25;i++)note(w,p,a,1,5);
        ok((int)read(tile,"stage")==2&&(int)call(tile,"sum")==70,"长笛点数上限");
        CompoundNBT tag=tile.func_189515_b(new CompoundNBT());call(tile,"reset");tile.func_230337_a_(w.func_180495_p(a),tag);
        ok((int)read(tile,"stage")==2&&(int)call(tile,"sum")==70,"仪式状态存读");
        ItemEntity flute=new ItemEntity(w,a.func_177958_n()+1.5,a.func_177956_o(),a.func_177952_p(),stack(T+"flute"));w.func_217376_c(flute);
        for(int i=0;i<16;i++)note(w,p,a,0,7);
        ok((int)read(tile,"stage")==0&&flute.func_92059_d().func_77973_b()==item(T+"flute_infused"),"多乐器完成落地长笛灌注");flute.func_70106_y();
        BlockPos drum=a.func_177982_a(1,0,0);put(w,drum,T+"totem_drum");Object drumTile=w.func_175625_s(drum);
        ok((boolean)call(drumTile,"hit",p)&&!(boolean)call(drumTile,"hit",p),"鼓冷却");
        for(int n=0;n<21;n++)((ITickableTileEntity)drumTile).func_73660_a();
        ok((boolean)call(drumTile,"hit",p),"鼓恢复");
        BlockPos chime=a.func_177982_a(0,2,1);put(w,chime.func_177984_a(),"minecraft:oak_leaves");put(w,chime,T+"totem_chime");
        ok(w.func_180495_p(chime).func_177230_c()==block(T+"totem_chime"),"风铃悬挂");
        clear(w,chime.func_177984_a());ok(w.func_175623_d(chime),"风铃脱落");
        p.func_226284_e_(true);note(w,p,a,0,7);note(w,p,a,0,7);p.func_226284_e_(false);
        p.func_184611_a(Hand.MAIN_HAND,stack(T+"totemic_staff"));
        block(T+"totem_base").func_196270_a(w.func_180495_p(a),w,a,p);
        ok((int)read(tile,"stage")==0,"权杖取消");
        p.func_226284_e_(true);note(w,p,a,0,7);note(w,p,a,0,7);p.func_226284_e_(false);
        boolean previous=p.field_71075_bZ.field_75098_d;
        try{
            p.field_71075_bZ.field_75098_d=true;
            net.minecraftforge.event.entity.player.PlayerInteractEvent.LeftClickBlock event=net.minecraftforge.common.ForgeHooks.onLeftClickBlock(p,a,Direction.UP);
            ok(event.isCanceled()&&(int)read(tile,"stage")==0&&w.func_175625_s(a)==tile,"创造模式权杖取消并保留基座");
        }finally{p.field_71075_bZ.field_75098_d=previous;}
        for(String animal:new String[]{"baykok","buffalo"}){
            SpawnEggItem egg=(SpawnEggItem)item(T+animal+"_spawn_egg");
            ok(egg.func_208076_b(null).getRegistryName().toString().equals(T+animal),"刷怪蛋 "+animal);
        }
        LivingEntity boss=(LivingEntity)make(T+"baykok",w);boss.func_70012_b(a.func_177958_n()+2,a.func_177956_o()+1,a.func_177952_p(),0,0);
        ((IRangedAttackMob)boss).func_82196_d(p,.5f);
        List<Entity> arrows=w.func_175647_a(Entity.class,new AxisAlignedBB(a).func_186662_g(6),e->e.func_200600_R().getRegistryName().toString().equals(T+"invis_arrow"));
        ok(arrows.size()==1&&boss.func_184614_ca().func_77973_b()==item(T+"baykok_bow"),"隐形箭和灵弓");arrows.get(0).func_70106_y();
        empty(w,a,3,5);
    }
    // 同一存档的专场设施、含水方块和生物都会影响放置。只在玩家所在的已加载区块中寻找完整空区。
    static BlockPos freeCamp(ServerWorld w,PlayerEntity player){
        BlockPos pos=player.func_233580_cy_();
        int west=(pos.func_177958_n()>>4)<<4,north=(pos.func_177952_p()>>4)<<4;
        for(int height:new int[]{249,241,233,225,205,197})for(int ox:new int[]{8,3,12})for(int oz:new int[]{8,3,12}){
            BlockPos center=new BlockPos(west+ox,height,north+oz);
            if(!w.isAreaLoaded(center,3))continue;
            boolean empty=true;
            for(int x=-3;x<=3&&empty;x++)for(int z=-3;z<=3&&empty;z++)for(int y=-1;y<6;y++){
                BlockPos at=center.func_177982_a(x,y,z);
                if(!w.func_175723_af().func_177746_a(at)||!w.func_175623_d(at)||!w.func_204610_c(at).func_206888_e()){empty=false;break;}
            }
            if(empty&&w.func_217357_a(Entity.class,new AxisAlignedBB(center).func_186662_g(3).func_72321_a(0,3,0)).isEmpty())return center;
        }
        throw new AssertionError("试验区内没有已加载的干燥无碰撞空地 "+pos);
    }
    static void camp(ServerWorld w,PlayerEntity p)throws Exception{
        BlockPos a=freeCamp(w,p),ground=a.func_177977_b(),obstacle=a.func_177982_a(2,5,2);
        ItemStack held=p.func_184614_ca();
        try{
            put(w,ground,"minecraft:grass_block");
            ItemStack kit=stack(T+"tipi");p.func_184611_a(Hand.MAIN_HAND,kit);
            ok(block(T+"tipi").func_196258_a(new BlockItemUseContext(ctx(p,ground)))!=null,"试验区初始条件 "+a);
            put(w,obstacle,"minecraft:stone");
            ok(block(T+"tipi").func_196258_a(new BlockItemUseContext(ctx(p,ground)))==null,"帐篷净空限制");clear(w,obstacle);
            ok(block(T+"tipi").func_196258_a(new BlockItemUseContext(ctx(p,ground)))!=null,"移除障碍后净空 "+a);
            ActionResultType result=kit.func_77973_b().func_195939_a(ctx(p,ground));
            ok(kit.func_190926_b()&&w.func_180495_p(a).func_177230_c()==block(T+"tipi"),"搭帐篷 "+a+" 结果 "+result+" 方块 "+w.func_180495_p(a)+" 余量 "+kit.func_190916_E());
            int n=0;
            for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)for(int y=0;y<6;y++)
                if(w.func_180495_p(a.func_177982_a(x,y,z)).func_177230_c()==block(T+"dummy_tipi"))n++;
            ok(n==9,"帐篷支架 "+n);
            clear(w,a.func_177981_b(5));
            ok(w.func_175623_d(a)&&w.func_175623_d(a.func_177981_b(3)),"支架拆除联动");
            List<ItemEntity> drops=w.func_175647_a(ItemEntity.class,new AxisAlignedBB(a).func_186662_g(3),e->e.func_92059_d().func_77973_b()==item(T+"tipi"));
            ok(drops.size()==1&&drops.get(0).func_92059_d().func_190916_E()==1,"单份帐篷掉落 "+drops.size());
            drops.get(0).func_70106_y();
        }finally{
            clear(w,a);clear(w,obstacle);clear(w,ground);p.func_184611_a(Hand.MAIN_HAND,held);
        }
    }
    static void face(ServerWorld w,BlockPos a,String block){
        w.func_175656_a(a,block(I+block).func_176223_P().func_206870_a(HorizontalBlock.field_185512_D,Direction.NORTH));
    }
    static void click(ServerWorld w,PlayerEntity p,BlockPos a,Direction f,double x,double y,double z){
        BlockState st=w.func_180495_p(a);
        st.func_177230_c().func_225533_a_(st,w,a,p,Hand.MAIN_HAND,new BlockRayTraceResult(new Vector3d(a.func_177958_n()+x,a.func_177956_o()+y,a.func_177952_p()+z),f,a,false));
    }
    static void bench(ServerWorld w,PlayerEntity p)throws Exception{
        BlockPos a=point(p,2,1),r=a.func_177972_a(Direction.WEST);
        empty(w,a,2,3);put(w,a,"minecraft:oak_log");put(w,r,"minecraft:birch_log");
        ItemStack[] old=new ItemStack[9];
        for(int i=0;i<9;i++){old[i]=p.field_71071_by.func_70301_a(i);p.field_71071_by.func_70299_a(i,ItemStack.field_190927_a);}
        try{
            p.func_184611_a(Hand.MAIN_HAND,stack("minecraft:stone_axe"));
            ok((boolean)call(type("ImmersiveCraftWorld"),"join",p,a),"两根原木转台");
            ok(w.func_180495_p(a).func_177230_c()==block(I+"workbench")&&w.func_180495_p(r).func_177230_c()==block(I+"workbench_sec"),"双格工作台");
            IInventory left=(IInventory)w.func_175625_s(a),right=(IInventory)w.func_175625_s(r);
            ok(left.func_70302_i_()==4&&right.func_70302_i_()==1,"工作台材料格和工具格");
            Class<?> recipes=type("ImmersiveCraftRecipe");int n=0;
            for(String tool:new String[]{"minecraft:air",I+"saw",I+"chisel"}){
                right.func_70299_a(0,stack(tool));Object[] group=(Object[])call(recipes,"recipes",right);
                for(int i=0;i<group.length;i++){
                    Object recipe=call(recipes,"current",right);
                    ok(recipe==group[i],"配方选择 "+i);
                    ItemStack[] in=(ItemStack[])read(recipe,"input");
                    ItemStack out=(ItemStack)read(recipe,"result");
                    for(int j=0;j<9;j++)p.field_71071_by.func_70299_a(j,ItemStack.field_190927_a);
                    left.func_174888_l();
                    left.func_70299_a(0,in[0].func_77946_l());
                    if(in.length>1){
                        call(recipe,"ingredients",right,p,true);
                        ok(left.func_70301_a(0).func_190916_E()==in[0].func_190916_E(),"缺料保护");
                        p.field_71071_by.func_70299_a(3,in[1].func_77946_l());
                    }
                    click(w,p,r,Direction.UP,.72,1,.45);
                    int count=0;for(int j=0;j<9;j++)if(p.field_71071_by.func_70301_a(j).func_77973_b()==out.func_77973_b())count+=p.field_71071_by.func_70301_a(j).func_190916_E();
                    ok(count==out.func_190916_E()&&left.func_191420_l(),"工作台产物 "+out+" 实际 "+count);
                    call(recipes,"change",right,1);n++;
                }
            }
            ok(n==10,"十个配方");
            clear(w,r);ok(w.func_175623_d(a),"拆右台连带主台");
            put(w,a,I+"workbench");
            ok(((IInventory)w.func_175625_s(a)).func_70302_i_()==9,"旧工作台存档兼容");
        }finally{for(int i=0;i<9;i++)p.field_71071_by.func_70299_a(i,old[i]);empty(w,a,2,3);}
    }
    static void storage(ServerWorld w,PlayerEntity p)throws Exception{
        BlockPos a=point(p,-5,2);empty(w,a,2,4);
        for(String key:new String[]{"chest","cupboard","shelf"}){
            face(w,a,key);TileEntity te=w.func_175625_s(a);IInventory inv=(IInventory)te;boolean chest=key.equals("chest");
            int size=chest?12:16;
            ok(inv.func_70302_i_()==size,"容量 "+key);
            p.func_184611_a(Hand.MAIN_HAND,new ItemStack(Items.field_151045_i,4));
            if(!key.equals("shelf")){
                click(w,p,a,Direction.NORTH,.5,.5,0);ok((boolean)read(te,"open"),"开启 "+key);
            }
            Direction d=chest?Direction.UP:Direction.NORTH;
            click(w,p,a,d,.1,.9,.1);ok(inv.func_70301_a(size-1).func_190916_E()==4&&p.func_184614_ca().func_190926_b(),"末格入库 "+key);
            p.func_226284_e_(true);click(w,p,a,d,.1,.9,.1);p.func_226284_e_(false);
            ok(inv.func_70301_a(size-1).func_190916_E()==3&&p.func_184614_ca().func_190916_E()==1,"潜行取单件 "+key);
            CompoundNBT n=te.func_189515_b(new CompoundNBT());inv.func_174888_l();te.func_230337_a_(w.func_180495_p(a),n);
            ok(inv.func_70301_a(size-1).func_190916_E()==3,"末格存读 "+key);
            inv.func_174888_l();clear(w,a);
        }
        put(w,a,"minecraft:stone");
        for(Direction d:new Direction[]{Direction.UP,Direction.NORTH}){
            p.func_184611_a(Hand.MAIN_HAND,new ItemStack(Items.field_151045_i,12));
            ok((boolean)call(type("ImmersiveCraftWorld"),"display",p,a,d,true),"顶面或侧面放置");
            BlockPos b=a.func_177972_a(d);IInventory inv=(IInventory)w.func_175625_s(b);
            ok(inv.func_70302_i_()==4&&inv.func_70301_a(0).func_190916_E()==12,"展台格数");
            inv.func_174888_l();((ITickableTileEntity)inv).func_73660_a();ok(w.func_175623_d(b),"取空撤台");
        }
        clear(w,a);
    }
    static void fire(ServerWorld w,PlayerEntity p)throws Exception{
        BlockPos a=point(p,-2,4);empty(w,a,2,3);face(w,a,"furnace");
        TileEntity furnace=w.func_175625_s(a);IInventory inv=(IInventory)furnace;
        IItemHandler up=furnace.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY,Direction.UP).orElseThrow(AssertionError::new);
        IItemHandler front=furnace.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY,Direction.NORTH).orElseThrow(AssertionError::new);
        IItemHandler down=furnace.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY,Direction.DOWN).orElseThrow(AssertionError::new);
        ok(up.insertItem(0,stack("minecraft:iron_ore"),false).func_190916_E()==1,"顶部拒收非燃料");
        ok(up.insertItem(0,stack("minecraft:coal"),false).func_190926_b()&&front.insertItem(0,stack("minecraft:iron_ore"),false).func_190926_b(),"漏斗分面投料");
        ((ITickableTileEntity)furnace).func_73660_a();ok((int)read(furnace,"burn")==0,"手动点火要求");
        p.func_184611_a(Hand.MAIN_HAND,stack("minecraft:flint_and_steel"));click(w,p,a,Direction.NORTH,.5,.3,0);
        ok((int)read(furnace,"burn")==1600&&p.func_184614_ca().func_77952_i()==1,"打火石点燃");
        inv.func_70299_a(2,stack("minecraft:coal"));
        for(int i=0;i<205;i++)((ITickableTileEntity)furnace).func_73660_a();
        ok(inv.func_70301_a(0).func_190916_E()==1&&inv.func_70301_a(2).func_77973_b()==item("minecraft:coal"),"产物冲突保护");
        inv.func_70299_a(2,ItemStack.field_190927_a);
        for(int i=0;i<200;i++)((ITickableTileEntity)furnace).func_73660_a();
        ok(down.extractItem(0,1,false).func_77973_b()==Items.field_151042_j&&inv.func_191420_l(),"熔炼和底面取出");
        clear(w,a);face(w,a,"sticks");
        p.func_184611_a(Hand.MAIN_HAND,new ItemStack(Items.field_151055_y,64));p.func_226284_e_(true);
        click(w,p,a,Direction.UP,.5,.1,.5);p.func_226284_e_(false);
        ok(w.func_180495_p(a).toString().contains("sticks=64")&&p.func_184614_ca().func_190916_E()==4,"枝堆上限为 64");
        List<ItemStack> drops=Block.func_220070_a(w.func_180495_p(a),w,a,w.func_175625_s(a));
        ok(drops.size()==1&&drops.get(0).func_190916_E()==64,"归还剩余木棍");
        clear(w,a);
    }
    static void meal(ServerWorld w,PlayerEntity p)throws Exception{
        BlockPos a=point(p,-4,-3);empty(w,a,1,2);
        CompoundNBT saved=new CompoundNBT();p.func_71024_bL().func_75117_b(saved);
        Class<?> diet=Class.forName("jurassic.diet.Diet");
        CompoundNBT previous=((CompoundNBT)call(diet,"history",p)).func_74737_b();
        CompoundNBT hist=new CompoundNBT();hist.func_74768_a("format",2);
        p.getPersistentData().func_218657_a("jurassic_diet",hist);
        ItemStack[] old=new ItemStack[9];
        for(int i=0;i<9;i++){old[i]=p.field_71071_by.func_70301_a(i);p.field_71071_by.func_70299_a(i,ItemStack.field_190927_a);}
        try{
            String raw=T+"buffalo_meat",cooked=T+"buffalo_cooked_meat";
            ok(item(raw).getTags().contains(new ResourceLocation("forge:rawmeats"))&&item(cooked).getTags().contains(new ResourceLocation("forge:cookedmeats")),"野牛肉分组");
            put(w,a,I+"workbench");IInventory bench=(IInventory)w.func_175625_s(a);
            bench.func_70299_a(0,stack(raw));bench.func_70299_a(1,stack("pamhc2foodcore:grinderitem"));
            ok((boolean)call(bench,"craft",p)&&bench.func_70301_a(0).func_190926_b()&&!bench.func_70301_a(1).func_190926_b(),"磨碎野牛肉与保留研磨器");
            boolean found=false;
            for(int i=0;i<9;i++)if(p.field_71071_by.func_70301_a(i).func_77973_b()==item("pamhc2foodcore:groundbeefitem"))found=true;
            ok(found,"Pam 碎牛肉");
            bench.func_174888_l();clear(w,a);face(w,a,"furnace");
            IInventory oven=(IInventory)w.func_175625_s(a);
            oven.func_70299_a(0,stack(raw));oven.func_70299_a(1,stack(T+"cedar_planks"));
            ok((boolean)call(oven,"ignite"),"红柏木板作燃料");
            for(int i=0;i<200;i++)((ITickableTileEntity)oven).func_73660_a();
            ItemStack meal=oven.func_70304_b(2);
            ok(meal.func_77973_b()==item(cooked),"野牛肉烤制");
            p.func_71024_bL().func_75114_a(5);p.func_71024_bL().func_75119_b(0);
            meal.func_77950_b(w,p);
            ok(p.func_71024_bL().func_75116_a()==14&&(int)call(diet,"count",p,stack(cooked))==1,"饮食历史和原始营养值");
        }finally{
            p.func_71024_bL().func_75112_a(saved);p.getPersistentData().func_218657_a("jurassic_diet",previous);
            for(int i=0;i<9;i++)p.field_71071_by.func_70299_a(i,old[i]);
            clear(w,a);call(diet,"sync",p);
        }
    }
    static List<String> connectedNames(){
        List<String> names=new ArrayList<>();
        for(String style:new String[]{"","rimmed_","black_rimmed_"})
            for(String color:"normal black blue brown cyan green lightblue lightgrey lime magenta orange pink plain purple red yellow".split(" "))
                names.add(S+"stable_stone_"+style+color);
        names.add(S+"stable_glass");names.add(S+"clear_stable_glass");
        return names;
    }
    static void connections(ServerWorld w,PlayerEntity p)throws Exception{
        BlockPos a=point(p,2,6);empty(w,a.func_177977_b(),1,3);
        int index=0;
        for(String id:connectedNames()){
            Block b=block(id);BlockState init=b.func_176223_P();
            int target=index<48?100*(1+index/16)+index%16:index-47;
            ok(Arrays.equals((int[])call(b,"getConnections"),new int[]{target}),"连接组 "+id);
            ok(b.func_176194_O().func_177619_a().size()==64,"六面状态数 "+id);
            ok(net.minecraft.tags.BlockTags.func_199896_a().func_199910_a(new ResourceLocation(S+(index<48?"stable_stone":"stable_glass"))).func_230235_a_(b),"标签 "+id);
            if(index>=48)ok(init.func_185906_d()==9&&b.func_200122_a(init,init,Direction.UP),"玻璃光照和面剔除");
            BlockState state=init;
            for(Direction d:Direction.values()){
                state=b.func_196271_a(state,d,init,w,a,a.func_177972_a(d));
                ok(state.toString().contains(d.func_176742_j()+"=true"),"未连接 "+id+d);
            }
            BlockState other=block(S+(index==0?"stable_stone_rimmed_normal":"stable_stone_normal")).func_176223_P();
            for(Direction d:Direction.values())state=b.func_196271_a(state,d,other,w,a,a.func_177972_a(d));
            ok(state==init,"异色断开 "+id);index++;
        }
        String id=S+"stable_stone_black_rimmed_red";
        put(w,a,id);
        for(Direction d:Direction.values()){
            BlockPos q=a.func_177972_a(d);put(w,q,id);
            ok(w.func_180495_p(a).toString().contains(d.func_176742_j()+"=true"),"邻居更新 "+d);
            ok(w.func_180495_p(q).toString().contains(d.func_176734_d().func_176742_j()+"=true"),"双向连接 "+d);
            clear(w,q);
            ok(w.func_180495_p(a)==block(id).func_176223_P(),"拆除后恢复 "+d);
        }
        clear(w,a);
        for(String key:new String[]{"stable_glass","clear_stable_glass","glass_reverse","reinforced_stone_brick","stable_stone_normal","cycle_stable_stone_red"})
            ok(w.func_199532_z().func_215367_a(new ResourceLocation(S+key)).isPresent(),"配方 "+key);
    }
    static void textures(Minecraft mc){
        Random r=new Random(7);Set<ResourceLocation> images=new HashSet<>();
        for(String id:connectedNames()){
            Set<ResourceLocation> local=new HashSet<>();
            for(BlockState state:block(id).func_176194_O().func_177619_a()){
                net.minecraft.client.renderer.model.IBakedModel model=mc.func_175602_ab().func_184389_a(state);
                for(Direction d:Direction.values()){
                    List<net.minecraft.client.renderer.model.BakedQuad> face=model.func_200117_a(state,d,r);
                    ok(!face.isEmpty(),"客户端缺面 "+id+d);
                    ResourceLocation texture=face.get(0).func_187508_a().func_195668_m();
                    ok(texture.toString().startsWith(S+"block/connected/"),"客户端缺图 "+id+d);
                    local.add(texture);
                }
            }
            ok(local.size()==16,"贴图数量 "+id+" "+local.size());
            images.addAll(local);
        }
        ok(images.size()==800,"总贴图数量 "+images.size());
    }
    static BlockPos scene;
    static boolean oldGui;
    static void ui(ServerWorld w,PlayerEntity p,int t)throws Exception{
        if(t==45){
            BlockPos a=p.func_233580_cy_().func_177982_a(3,0,0);put(w,a,T+"totem_base");
            p.func_226284_e_(true);note(w,p,a,1,5);note(w,p,a,0,7);p.func_226284_e_(false);
            for(int n=0;n<8;n++)note(w,p,a,0,7);
        }
        if(t==120){
            scene=point(p,0,0).func_177981_b(10);
            for(int x=-6;x<=6;x++)for(int z=-5;z<=6;z++)put(w,scene.func_177982_a(x,-1,z),"minecraft:spruce_planks");
            ((ServerPlayerEntity)p).field_71135_a.func_147364_a(scene.func_177958_n()+.5,scene.func_177956_o()+.01,scene.func_177952_p()-2.5,0,14);
            BlockPos left=scene.func_177982_a(1,0,1),right=scene.func_177982_a(0,0,1);
            put(w,left,"minecraft:oak_log");put(w,right,"minecraft:oak_log");
            ok((boolean)call(type("ImmersiveCraftWorld"),"join",p,left),"联机双格工作台");
            IInventory work=(IInventory)w.func_175625_s(left);work.func_70299_a(0,stack(I+"rock"));work.func_70299_a(3,stack("minecraft:stick"));
            ((IInventory)w.func_175625_s(right)).func_70299_a(0,stack(I+"saw"));
            BlockPos a=scene.func_177982_a(-1,0,1);face(w,a,"furnace");IInventory oven=(IInventory)w.func_175625_s(a);
            oven.func_70299_a(0,stack("minecraft:iron_ore"));oven.func_70299_a(1,stack("minecraft:coal"));call(oven,"ignite");
            for(int i=0;i<3;i++){
                BlockPos q=scene.func_177982_a(i==0?-2:2,i==2?1:0,1);
                face(w,q,new String[]{"chest","cupboard","shelf"}[i]);
                IInventory c=(IInventory)w.func_175625_s(q);
                if(i<2)call(c,"toggle");
                for(int j=0;j<c.func_70302_i_();j+=3)c.func_70299_a(j,stack(new String[]{"minecraft:apple","minecraft:carrot","minecraft:emerald","minecraft:iron_ingot","minecraft:diamond"}[j%5]));
            }
        }
        if(t==155){
            scene=point(p,0,0).func_177981_b(20);
            for(int x=-7;x<=7;x++)for(int z=-5;z<=9;z++)put(w,scene.func_177982_a(x,-1,z),"minecraft:spruce_planks");
            BlockPos base=scene.func_177982_a(0,0,2);put(w,base.func_177977_b(),"minecraft:dirt");
            p.func_184611_a(Hand.MAIN_HAND,stack(T+"tipi"));
            p.func_184614_ca().func_77973_b().func_195939_a(ctx(p,base.func_177977_b()));
            ok(w.func_180495_p(base).func_177230_c()==block(T+"tipi"),"联机帐篷");
            ((ServerPlayerEntity)p).field_71135_a.func_147364_a(scene.func_177958_n()+.5,scene.func_177956_o()+.01,scene.func_177952_p()-4.5,0,-10);
            p.func_184611_a(Hand.MAIN_HAND,ItemStack.field_190927_a);
            for(int i=0;i<2;i++){
                MobEntity mob=(MobEntity)make(T+(i==0?"buffalo":"baykok"),w);
                mob.func_94061_f(true);
                mob.func_70012_b(base.func_177958_n()+(i==0?3.3:-2.6),base.func_177956_o(),base.func_177952_p()-1,180,0);
                mob.func_70034_d(180);mob.func_181013_g(180);ok(w.func_217376_c(mob),"加入营地场景");
            }
            BlockPos post=base.func_177982_a(5,0,0);put(w,post,T+"totem_base");
            for(int i=1;i<=4;i++)put(w,post.func_177981_b(i),T+new String[]{"","totem_blaze","totem_horse","totem_cow","totem_ocelot"}[i]);
            put(w,base.func_177982_a(2,0,-1),T+"totem_drum");put(w,base.func_177982_a(-2,0,-1),T+"totem_torch");
        }
        if(t==205){
            scene=point(p,0,0).func_177981_b(30);
            for(int x=-8;x<=8;x++)for(int z=-7;z<=1;z++)put(w,scene.func_177982_a(x,-1,z),"minecraft:spruce_planks");
            String[] wall={"clear_stable_glass","stable_stone_black_rimmed_red","stable_stone_rimmed_blue","stable_stone_normal","stable_glass"};
            for(int x=-7;x<=7;x++)for(int y=0;y<3;y++)put(w,scene.func_177982_a(x,y,1),S+wall[(x+7)/3]);
            p.func_184611_a(Hand.MAIN_HAND,ItemStack.field_190927_a);
            ((ServerPlayerEntity)p).field_71135_a.func_147364_a(scene.func_177958_n()+.5,scene.func_177956_o()+.01,scene.func_177952_p()-6.5,0,1);
        }
    }
    static void inspect(Minecraft mc,int t)throws Exception{
        if(t==218)test("WORLDPORT_SONAR_TEXTURES",()->textures(mc));
        if(t==80){call(type("TotemicScreen"),"open");return;}
        if(t==92||t==110){
            Object view=mc.field_71462_r;ok(type("TotemicScreen").isInstance(view),"手册界面");
            if(t==92){shot(mc,t);call(view,"turn",11);return;}
            ok((int)read(view,"page")==11,"生长仪式手册翻页");shot(mc,t);mc.func_147108_a(null);
            oldGui=mc.field_71474_y.field_74319_N;mc.field_71474_y.field_74319_N=true;return;
        }
        if(t==65||t==141||t==188||t==218)shot(mc,t);
        if(t==218)mc.field_71474_y.field_74319_N=oldGui;
    }
    static void shot(Minecraft mc,int t){
        ScreenShotHelper.func_148259_a(mc.field_71412_D,"QA-world-"+t+".png",mc.func_228018_at_().func_198109_k(),mc.func_228018_at_().func_198091_l(),mc.func_147110_a(),msg->System.out.println("JC_QA WORLDPORT_SHOT "+msg.getString()));
    }
}

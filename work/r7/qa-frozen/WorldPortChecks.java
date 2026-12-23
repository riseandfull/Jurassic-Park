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
            test("WORLDPORT_TOTEMIC_HERD",()->herd(w,p));
            test("WORLDPORT_IMM_BENCH",()->bench(w,p));
            test("WORLDPORT_IMM_STORAGE",()->storage(w,p));
            test("WORLDPORT_IMM_FIRE",()->fire(w,p));
            test("WORLDPORT_IMM_RULES",()->rules(w,p));
            test("WORLDPORT_IMM_RUBBLE",()->rubble(w,p));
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
    static net.minecraft.entity.ai.goal.Goal huntGoal(MobEntity mob)throws Exception{
        net.minecraft.entity.ai.goal.Goal found=null;
        for(Object element:(Set<?>)read(mob.field_70715_bh,"field_220892_d")){
            net.minecraft.entity.ai.goal.PrioritizedGoal rule=(net.minecraft.entity.ai.goal.PrioritizedGoal)element;
            if(!type("Totemic$HuntBuffalo").isInstance(rule.func_220772_j()))continue;
            ok(found==null&&rule.func_220770_h()==3,"骷髅只能追加一次三级野牛目标");
            found=rule.func_220772_j();
        }
        return found;
    }
    static void herd(ServerWorld w,PlayerEntity p)throws Exception{
        BlockPos center=freeCamp(w,p);
        AxisAlignedBB range=new AxisAlignedBB(center).func_186662_g(8);
        ok(w.func_175647_a(net.minecraft.entity.passive.CowEntity.class,range,Entity::func_70089_S).isEmpty(),"野牛舞试验范围内已有牛 "+center);
        net.minecraft.entity.passive.MooshroomEntity source=EntityType.field_200780_T.func_200721_a(w);
        source.func_174828_a(center,0,0);
        source.func_70606_j(source.func_110138_aP()*.5f);
        source.func_200203_b(new net.minecraft.util.text.StringTextComponent("山谷"));
        try{
            ok(w.func_217376_c(source),"哞菇入场");
            ok((int)call(type("Totemic"),"buffaloDance",w,center)==1&&!source.func_70089_S(),"野牛舞应转化哞菇");
            List<LivingEntity> herd=w.func_175647_a(LivingEntity.class,range,e->e.func_70089_S()&&typeIsBuffalo(e));
            ok(herd.size()==1,"野牛数量 "+herd.size());
            MobEntity buffalo=(MobEntity)herd.get(0);
            ok(buffalo.func_145818_k_()&&"山谷".equals(buffalo.func_200201_e().getString()),"保留原名");
            ok(Math.abs(buffalo.func_110143_aJ()-7.5f)<.001&&buffalo.func_110138_aP()==15,"转化保留生命比例");
            ok((int)call(type("Totemic"),"buffaloDance",w,center)==0,"不能重复转换野牛");
            for(String id:new String[]{"minecraft:skeleton","minecraft:stray","minecraft:wither_skeleton",T+"baykok"}){
                MobEntity hunter=(MobEntity)ForgeRegistries.ENTITIES.getValue(new ResourceLocation(id)).func_200721_a(w);
                hunter.func_174828_a(center.func_177982_a(2,0,0),0,0);
                try{
                    ok(w.func_217376_c(hunter),"骷髅入场 "+id);
                    call(type("Totemic"),"onJoin",new net.minecraftforge.event.entity.EntityJoinWorldEvent(hunter,w));
                    net.minecraft.entity.ai.goal.Goal goal=huntGoal(hunter);
                    if(id.startsWith(T)){ok(goal==null,"首领不追野牛");continue;}
                    ok(goal!=null,"骷髅缺野牛目标 "+id);
                    hunter.func_70681_au().setSeed(301);
                    boolean chosen=false;
                    for(int attempt=0;attempt<100&&!chosen;attempt++)chosen=goal.func_75250_a();
                    ok(chosen,"未找到附近可见野牛 "+id);
                    goal.func_75249_e();
                    ok(hunter.func_70638_az()==buffalo,"骷髅寻找的必须是野牛 "+id);
                    goal.func_75251_c();
                }finally{hunter.func_70106_y();}
            }
            CompoundNBT data=new CompoundNBT();
            buffalo.func_213281_b(data);
            data.func_74768_a("buffaloAge",11995);
            buffalo.func_70037_a(data);
            buffalo.func_70606_j(buffalo.func_110138_aP()*.5f);
            for(int i=0;i<5;i++)buffalo.func_70071_h_();
            ok((int)call(buffalo,"getBuffaloAge")==12000&&(float)call(buffalo,"getRelativeAge")==1,"年龄和客户端同步值");
            ok(Math.abs(buffalo.func_110143_aJ()-17.5f)<.01&&buffalo.func_110138_aP()==35,"成年生命上限与比例");
            CompoundNBT saved=new CompoundNBT();
            buffalo.func_213281_b(saved);
            MobEntity copy=(MobEntity)buffalo.func_200600_R().func_200721_a(w);
            copy.func_70037_a(saved);
            ok(saved.func_74762_e("buffaloAge")==12000&&(int)call(copy,"getBuffaloAge")==12000&&copy.func_110138_aP()==35,"旧年龄键存读");
        }finally{
            source.func_70106_y();
            for(Entity e:w.func_175647_a(Entity.class,range,WorldPortChecks::typeIsBuffalo))e.func_70106_y();
        }
    }
    static boolean typeIsBuffalo(Entity e){return (T+"buffalo").equals(e.func_200600_R().getRegistryName().toString());}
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
        clear(w,a);put(w,a.func_177977_b(),"minecraft:stone");face(w,a,"sticks");
        p.func_184611_a(Hand.MAIN_HAND,new ItemStack(Items.field_151055_y,64));p.func_226284_e_(true);
        click(w,p,a,Direction.UP,.5,.1,.5);p.func_226284_e_(false);
        ok(w.func_180495_p(a).toString().contains("sticks=64")&&p.func_184614_ca().func_190916_E()==4,"枝堆上限为 64");
        List<ItemStack> drops=Block.func_220070_a(w.func_180495_p(a),w,a,w.func_175625_s(a));
        ok(drops.size()==1&&drops.get(0).func_190916_E()==64,"归还剩余木棍");
        clear(w,a);clear(w,a.func_177977_b());
    }
    static void rubble(ServerWorld w,PlayerEntity p)throws Exception{
        BlockPos a=freeCamp(w,p),support=a.func_177977_b();
        AxisAlignedBB range=new AxisAlignedBB(a).func_186662_g(1.2);
        ok(w.func_175623_d(a)&&w.func_175623_d(support)&&w.func_217357_a(ItemEntity.class,range).isEmpty(),"石子枯枝试验范围");
        try{
            for(String name:new String[]{"rock","sticks"}){
                boolean pile=name.equals("sticks");
                ok(!block(I+name).func_176223_P().func_196955_c(w,a),"无支撑时不可放置 "+name);
                put(w,support,"minecraft:stone");face(w,a,name);
                BlockState state=w.func_180495_p(a);
                ok(state.func_196955_c(w,a)&&!state.func_196954_c(w,a).func_197766_b()&&state.func_196952_d(w,a).func_197766_b(),"可选择但不挡路 "+name);
                if(pile){
                    ok(!state.isBurning(w,a),"未点燃");
                    p.func_184611_a(Hand.MAIN_HAND,stack("minecraft:flint_and_steel"));
                    click(w,p,a,Direction.UP,.5,.3,.5);state=w.func_180495_p(a);
                    ok(state.isBurning(w,a)&&state.func_185906_d()==14,"枯枝燃烧与亮度");
                    // 手动执行一次消耗，不使实火蔓延到测试场景。
                    state.func_227033_a_(w,a,new Random(9));
                    ok(w.func_180495_p(a).toString().contains("sticks=3"),"单次耗枝");
                    BlockState fire=(BlockState)call(type("ImmersiveCraftWorld"),"fireState",w,a.func_177984_a(),new Random(8));
                    int age=fire.func_177229_b(FireBlock.field_176543_a);
                    ok(age==10||age==11,"蔓延普通火的初始年龄");
                }
                clear(w,support);
                ok(w.func_175623_d(a),"失去支撑后自行掉落 "+name);
                List<ItemEntity> drops=w.func_175647_a(ItemEntity.class,range,Entity::func_70089_S);
                ok(drops.size()==1&&drops.get(0).func_92059_d().func_77973_b()==item(pile?"minecraft:stick":I+"rock")&&
                   drops.get(0).func_92059_d().func_190916_E()==(pile?3:1),"仅归还一份剩余物 "+name);
                drops.get(0).func_70106_y();
            }
        }finally{
            clear(w,a);clear(w,support);
            for(Entity entity:w.func_175647_a(ItemEntity.class,range,Entity::func_70089_S))entity.func_70106_y();
        }
    }
    static void rules(ServerWorld w,PlayerEntity p)throws Exception{
        Class<?> cfg=type("ImmersiveCraftSettings");
        for(String k:new String[]{"PLACE","WORLDGEN","ROCK_RECIPE"})ok((boolean)call(read(cfg,k),"get"),"旧配置开关 "+k);
        ok(Math.abs((double)call(read(cfg,"STICK_CHANCE"),"get")-.1)<1e-6,"树叶额外掉落 10%");
        ok((double)call(cfg,"rangeSquared")==256,"物品渲染距离");
        ok((double)call(read(cfg,"DAMAGE"),"get")==2,"默认投石伤害");
        net.minecraft.item.crafting.IRecipe<?> r=w.func_199532_z().func_215367_a(new ResourceLocation(I+"rock")).orElseThrow(AssertionError::new);
        ok(r instanceof net.minecraft.item.crafting.ShapelessRecipe&&r.func_192400_c().size()==1&&r.func_192400_c().get(0).test(stack("minecraft:cobblestone")),"无序配方圆石原料");
        ok(r.func_77571_b().func_77973_b()==item(I+"rock")&&r.func_77571_b().func_190916_E()==9,"圆石拆九颗");

        // 仅在一次投掷调用内模拟保护模组拦截，并在 finally 中移除监听。
        net.minecraftforge.eventbus.api.IEventBus bus=net.minecraftforge.common.MinecraftForge.EVENT_BUS;
        java.util.function.Consumer<net.minecraftforge.event.entity.EntityJoinWorldEvent> stop=e->{
            if(e.getWorld()==w&&e.getEntity() instanceof net.minecraft.entity.projectile.SnowballEntity&&
                ((net.minecraft.entity.projectile.SnowballEntity)e.getEntity()).func_234616_v_()==p&&e.getEntity().getPersistentData().func_74767_n("ImmRock"))e.setCanceled(true);
        };
        ItemStack ammo=new ItemStack(item(I+"rock"),2);
        p.func_184611_a(Hand.MAIN_HAND,ammo);
        bus.addListener(net.minecraftforge.eventbus.api.EventPriority.HIGH,false,net.minecraftforge.event.entity.EntityJoinWorldEvent.class,stop);
        try{
            ok(ammo.func_77973_b().func_77659_a(w,p,Hand.MAIN_HAND).func_188397_a()==ActionResultType.FAIL&&ammo.func_190916_E()==2,"被拦截的投掷不能扣除石子");
        }finally{bus.unregister(stop);}
        ammo.func_77973_b().func_77659_a(w,p,Hand.MAIN_HAND);
        List<net.minecraft.entity.projectile.SnowballEntity> shots=w.func_175647_a(net.minecraft.entity.projectile.SnowballEntity.class,p.func_174813_aQ().func_186662_g(3),
            e->e.func_70089_S()&&e.func_234616_v_()==p&&e.getPersistentData().func_74767_n("ImmRock"));
        try{
            ok(ammo.func_190916_E()==1&&shots.size()==1,"正常投掷只扣一颗");
            LivingEntity target=(LivingEntity)make("minecraft:cow",w);
            float before=target.func_110143_aJ();
            net.minecraftforge.event.entity.ProjectileImpactEvent.Throwable impact=new net.minecraftforge.event.entity.ProjectileImpactEvent.Throwable(shots.get(0),new EntityRayTraceResult(target));
            bus.post(impact);
            ok(impact.isCanceled()&&!shots.get(0).func_70089_S()&&Math.abs(before-target.func_110143_aJ()-2)<.001,"命中造成 2 点伤害并清理石子");
        }finally{for(Entity e:shots)if(e.func_70089_S())e.func_70106_y();}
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
    static volatile int adultId,calfId;
    static volatile BlockPos windPos;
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
            // 公共测试在 150 刻恢复界面。营地与玻璃还要拍照，切回客户端线程暂时隐藏界面。
            Minecraft client=Minecraft.func_71410_x();
            client.execute(()->client.field_71474_y.field_74319_N=true);
            scene=point(p,0,0).func_177981_b(20);
            for(int x=-7;x<=7;x++)for(int z=-5;z<=9;z++)put(w,scene.func_177982_a(x,-1,z),"minecraft:spruce_planks");
            BlockPos base=scene.func_177982_a(0,0,2);put(w,base.func_177977_b(),"minecraft:dirt");
            p.func_184611_a(Hand.MAIN_HAND,stack(T+"tipi"));
            p.func_184614_ca().func_77973_b().func_195939_a(ctx(p,base.func_177977_b()));
            ok(w.func_180495_p(base).func_177230_c()==block(T+"tipi"),"联机帐篷");
            ((ServerPlayerEntity)p).field_71135_a.func_147364_a(scene.func_177958_n()+.5,scene.func_177956_o()+.01,scene.func_177952_p()-4.5,0,-10);
            p.func_184611_a(Hand.MAIN_HAND,ItemStack.field_190927_a);
            for(int i=0;i<3;i++){
                MobEntity mob=(MobEntity)make(T+(i==1?"baykok":"buffalo"),w);
                mob.func_94061_f(true);
                if(i==0){
                    call(mob,"setBuffaloAge",12000);
                    adultId=mob.func_145782_y();
                }else if(i==2){
                    ((AgeableEntity)mob).func_70873_a(-18000);
                    calfId=mob.func_145782_y();
                }
                mob.func_70012_b(base.func_177958_n()+(i==1?-2.6:i==0?3.9:2.4),base.func_177956_o(),base.func_177952_p()-(i==2?2.7:.65),180,0);
                mob.func_70034_d(180);mob.func_181013_g(180);ok(w.func_217376_c(mob),"加入营地场景");
            }
            BlockPos post=base.func_177982_a(5,0,0);put(w,post,T+"totem_base");
            for(int i=1;i<=4;i++)put(w,post.func_177981_b(i),T+new String[]{"","totem_blaze","totem_horse","totem_cow","totem_ocelot"}[i]);
            put(w,base.func_177982_a(2,0,-1),T+"totem_drum");put(w,base.func_177982_a(-2,0,-1),T+"totem_torch");
            windPos=base.func_177982_a(-2,3,-2);
            put(w,windPos.func_177984_a(),"minecraft:oak_leaves");put(w,windPos,T+"totem_chime");
            TileEntity chime=w.func_175625_s(windPos);
            write(chime,"ringing",240);call(chime,"sync");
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
    static void herdView(Minecraft mc)throws Exception{
        LivingEntity adult=(LivingEntity)mc.field_71441_e.func_73045_a(adultId);
        LivingEntity calf=(LivingEntity)mc.field_71441_e.func_73045_a(calfId);
        ok(adult!=null&&calf!=null&&typeIsBuffalo(adult)&&typeIsBuffalo(calf),"大、小野牛均已在客户端出现");
        ok(!adult.func_70631_g_()&&calf.func_70631_g_(),"客户端的两种生长阶段");
        ok((int)call(adult,"getBuffaloAge")==12000&&(int)call(calf,"getBuffaloAge")==0,"成年后生长进度同步");
        Object renderer=mc.func_175598_ae().func_78713_a(adult);
        for(LivingEntity entity:new LivingEntity[]{adult,calf}){
            com.mojang.blaze3d.matrix.MatrixStack matrices=new com.mojang.blaze3d.matrix.MatrixStack();
            call(renderer,"func_225620_a_",entity,matrices,0f);
            net.minecraft.util.math.vector.Vector4f vec=new net.minecraft.util.math.vector.Vector4f(1,1,1,1);
            vec.func_229372_a_(matrices.func_227866_c_().func_227870_a_());
            float expected=entity==adult?1.5f:1;
            ok(vec.func_195910_a()==expected&&vec.func_195913_b()==expected&&vec.func_195914_c()==expected,"野牛成长模型缩放 "+vec);
        }
        Object model=read(renderer,"field_77045_g");
        call(model,"func_225597_a_",adult,0f,.5f,0f,30f,15f);
        Map<?,?> parts=(Map<?,?>)read(model,"parts");
        ok(parts.size()==21,"野牛原模型部件数 "+parts.size());
        for(Object key:parts.keySet()){
            String name=key.toString();
            net.minecraft.client.renderer.model.ModelRenderer part=(net.minecraft.client.renderer.model.ModelRenderer)parts.get(key);
            if(name.equals("head")||name.startsWith("horn"))
                ok(Math.abs(part.field_78795_f-7*Math.PI/12)<.001&&Math.abs(part.field_78796_g-Math.PI/6)<.001,"头角随视线 "+name);
            else if(name.startsWith("leg")||name.startsWith("hoof")){
                int n=Integer.parseInt(name.substring(name.length()-1));
                float angle=(n==1||n==4?.7f:-.7f)+(name.startsWith("leg")&&n<=2?.139626f:0);
                ok(Math.abs(part.field_78795_f-angle)<.001,"蹄腿交叉摆动 "+name);
            }
        }
    }
    static void inspect(Minecraft mc,int t)throws Exception{
        if(t==188){
            test("WORLDPORT_TOTEMIC_HERD_VIEW",()->herdView(mc));
            test("WORLDPORT_TOTEMIC_WIND_VIEW",()->windView(mc));
        }
        if(t==218)test("WORLDPORT_SONAR_TEXTURES",()->textures(mc));
        if(t==65)test("WORLDPORT_TOTEMIC_HUD",()->hud(mc));
        if(t==80){call(type("TotemicScreen"),"open");return;}
        if(t==92||t==98||t==104||t==110){
            Object view=mc.field_71462_r;ok(type("TotemicScreen").isInstance(view),"手册界面");
            if(t==92){
                shot(mc,t);test("WORLDPORT_TOTEMIC_BOOK",()->handbook(mc,view));
                call(view,"select",19,3);return;
            }
            if(t==98){
                ok((int)read(view,"page")==19&&(int)read(view,"leaf")==3,"叮当舞装铁铃合成图");
                shot(mc,t);call(view,"select",11,1);return;
            }
            if(t==104){
                ok((int)read(view,"page")==11&&(int)read(view,"leaf")==1,"生长圆舞曲起始音");
                shot(mc,t);call(view,"select",0,0);call(view,"turn",11);return;
            }
            ok((int)read(view,"page")==11&&(int)read(view,"leaf")==0,"生长仪式手册翻页");shot(mc,t);mc.func_147108_a(null);
            oldGui=mc.field_71474_y.field_74319_N;mc.field_71474_y.field_74319_N=true;return;
        }
        try{
            if(t==141||t==188||t==218)ok(mc.field_71474_y.field_74319_N,"场景截图时隐藏聊天与进度提示 "+t);
            if(t==65||t==141||t==188||t==218)shot(mc,t);
        }finally{if(t==218)mc.field_71474_y.field_74319_N=oldGui;}
    }
    static void hud(Minecraft mc)throws Exception{
        Object active=call(type("TotemicScreen"),"visible",mc.field_71439_g);
        ok(active!=null&&(int)read(active,"stage")==2&&(int)read(active,"rite")==5,"当前显示生长仪式");
        Class<?> settings=type("TotemicSettings");
        int x0=(int)call(read(settings,"X"),"get"),y0=(int)call(read(settings,"Y"),"get");
        java.lang.reflect.Constructor<?> create=settings.getDeclaredConstructor(net.minecraft.client.gui.screen.Screen.class);
        create.setAccessible(true);
        net.minecraft.client.gui.screen.Screen preview=(net.minecraft.client.gui.screen.Screen)create.newInstance(new Object[]{null});
        preview.func_231158_b_(mc,400,240);
        call(preview,"move",0,-70);
        ok((int)call(preview,"left")==141&&(int)call(preview,"top")==35,"旧仪式栏偏移");
        preview.func_231046_a_(262,0,0);
        ok((int)call(preview,"left")>141,"方向键平移");
        int left=(int)call(preview,"left");
        ok(preview.func_231044_a_(left+2,37,0),"开始拖动进度条");
        ok(preview.func_231045_a_(200,77,0,200-left-2,40),"拖动进度条");
        preview.func_231048_c_(200,77,0);
        ok((int)call(preview,"left")==198&&(int)call(preview,"top")==75,"拖动预览位置");
        call(preview,"move",999,-999);
        ok((int)call(preview,"left")==283&&(int)call(preview,"top")==0,"小窗口限制");
        ok((int)call(read(settings,"X"),"get")==x0&&(int)call(read(settings,"Y"),"get")==y0,"预览未改配置");
    }
    static void windView(Minecraft mc)throws Exception{
        TileEntity chime=mc.field_71441_e.func_175625_s(windPos);
        ok(chime!=null&&(int)read(chime,"ringing")>0,"风铃剩余时间已同步");
        Object renderer=net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher.field_147556_a.func_147547_b(chime);
        ok(type("TotemicScreen$Wind").isInstance(renderer),"风铃真实渲染器");
        net.minecraft.client.renderer.model.ModelRenderer[] tubes=(net.minecraft.client.renderer.model.ModelRenderer[])read(renderer,"tubes");
        net.minecraft.client.renderer.model.ModelRenderer[] ropes=(net.minecraft.client.renderer.model.ModelRenderer[])read(renderer,"strings");
        call(renderer,"pose",154,0,.5f,1234L);
        Set<Float> angles=new HashSet<>();
        for(int i=0;i<4;i++){
            angles.add(tubes[i].field_78795_f);
            ok(tubes[i].field_78795_f==ropes[i].field_78795_f&&tubes[i].field_78808_h==ropes[i].field_78808_h,"吊绳随铃管摆动 "+i);
        }
        ok(angles.size()==4&&read(renderer,"hook")!=null&&read(renderer,"base")!=null,"四管松紧各异，挂钩与底座独立");
        call(renderer,"pose",0,0,.5f,1234L);
        for(net.minecraft.client.renderer.model.ModelRenderer tube:tubes)ok(tube.field_78795_f==0&&tube.field_78808_h==0,"停风后复位");
    }
    @SuppressWarnings("unchecked")
    static void handbook(Minecraft mc,Object view)throws Exception{
        Object[] pages=(Object[])read(view,"PAGES");
        int[][] groups=(int[][])read(view,"contents");
        Set<Integer> seen=new HashSet<>(),rites=new HashSet<>();Set<String> recipes=new HashSet<>();
        int count=0;
        ok(pages.length==23&&groups.length==6,"六类二十二篇加目录");
        int x=(int)read(view,"x"),y=(int)read(view,"y");
        net.minecraft.client.gui.screen.Screen screen=(net.minecraft.client.gui.screen.Screen)view;
        for(int i=0;i<groups.length;i++){
            screen.func_231044_a_(x-35,y+18+21*i,0);
            ok((int)read(view,"page")==-1-i,"点击分类 "+i);
            for(int j=0;j<groups[i].length;j++){
                int id=groups[i][j];Object entry=pages[id];
                ok(seen.add(id)&&(int)read(entry,"section")==i,"条目归类 "+id);
                screen.func_231044_a_(x+27,y+34+14*j,0);
                ok((int)read(view,"page")==id,"目录定位 "+id);
                ok(!((ItemStack)call(view,"item",read(entry,"icon"))).func_190926_b(),"条目图标 "+id);
                String[] leaves=(String[])read(entry,"leaves");
                for(int l=0;l<leaves.length;l++){
                    if(l>0)screen.func_231043_a_(x+70,y+70,-1);
                    ok((int)read(view,"page")==id&&(int)read(view,"leaf")==l,"滚轮翻页 "+id+" "+l);
                    count++;String text=leaves[l];
                    if(text.startsWith("+")){
                        String key=text.substring(1);
                        net.minecraft.item.crafting.IRecipe<?> rec=(net.minecraft.item.crafting.IRecipe<?>)call(view,"recipe",key);
                        ok(rec!=null&&recipes.add(key)&&rec.func_192400_c().size()==9&&!rec.func_77571_b().func_190926_b(),"真实 3×3 配方 "+key);
                        for(net.minecraft.item.crafting.Ingredient ingredient:rec.func_192400_c())if(ingredient!=net.minecraft.item.crafting.Ingredient.field_193370_a)
                            ok(ingredient.func_193365_a().length>0,"合成图缺料 "+key);
                    }else if(text.startsWith("@")){
                        int rite=Integer.parseInt(text.substring(1));
                        ItemStack[] notes=(ItemStack[])call(view,"notes",rite);
                        ok(rites.add(rite)&&notes.length==2&&!notes[0].func_190926_b()&&!notes[1].func_190926_b()&&(int)call(view,"duration",rite)>0,"仪式图 "+rite);
                    }else{
                        List<String> rows=(List<String>)call(view,"lines",text);
                        ok(!rows.isEmpty()&&rows.size()<=8,"正文行数 "+id+" "+l+" "+rows.size());
                        for(String row:rows)ok(mc.field_71466_p.func_78256_a(row)<=110,"行宽超限 "+row);
                    }
                }
                screen.func_231044_a_(x+28,y+37,1);
                ok((int)read(view,"page")==-1-i,"右键返回分类");
            }
        }
        ok(seen.size()==22&&rites.size()==7&&recipes.size()==11&&count==53,"条目、仪式、合成与总页数");
        Map<Integer,Integer> marks=(Map<Integer,Integer>)read(view,"bookmarks");
        Map<Integer,Integer> saved=new LinkedHashMap<>(marks);
        try{
            marks.clear();
            for(int i=0;i<11;i++){
                call(view,"select",i+1,i==0?2:0);
                call(view,"bookmark",i,false);
            }
            ok(marks.size()==10,"十条书签上限");
            call(view,"bookmark",0,false);
            ok((int)read(view,"page")==1&&(int)read(view,"leaf")==2,"书签还原到图示");
            call(view,"bookmark",0,true);
            ok(marks.size()==9&&!marks.containsKey(1),"删除单条书签");
        }finally{
            marks.clear();marks.putAll(saved);
            ((Deque<?>)read(view,"history")).clear();
        }
        System.out.println("JC_QA WORLDPORT_BOOK_INDEX "+seen.size()+" 篇 "+count+" 页 "+recipes.size()+" 配方 "+rites.size()+" 仪式");
    }
    static void shot(Minecraft mc,int t){
        ScreenShotHelper.func_148259_a(mc.field_71412_D,"QA-world-"+t+".png",mc.func_228018_at_().func_198109_k(),mc.func_228018_at_().func_198091_l(),mc.func_147110_a(),msg->System.out.println("JC_QA WORLDPORT_SHOT "+msg.getString()));
    }
}

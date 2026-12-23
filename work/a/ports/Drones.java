package jurassic.local;

import java.util.*;
import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.block.*;
import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.*;
import net.minecraft.entity.item.*;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.*;
import net.minecraft.entity.projectile.*;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.container.*;
import net.minecraft.item.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.IPacket;
import net.minecraft.network.datasync.*;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.math.vector.*;
import net.minecraft.util.text.*;
import net.minecraft.world.*;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.*;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.network.NetworkHooks;
import net.minecraftforge.items.*;
import net.minecraftforge.registries.*;

@Mod("drones")
public final class Drones {
    static final DeferredRegister<Block> BLOCKS=DeferredRegister.create(ForgeRegistries.BLOCKS,"drones");
    static final DeferredRegister<Item> ITEMS=DeferredRegister.create(ForgeRegistries.ITEMS,"drones");
    static final DeferredRegister<EntityType<?>> TYPES=DeferredRegister.create(ForgeRegistries.ENTITIES,"drones");
    static final RegistryObject<EntityType<Copter>> TYPE=TYPES.register("drone",()->EntityType.Builder.<Copter>func_220322_a(Copter::new,EntityClassification.MISC)
        .func_220321_a(.93F,.5F).func_233606_a_(10).func_233608_b_(2).setShouldReceiveVelocityUpdates(true).func_206830_a("drones:drone"));
    static final RegistryObject<Block> TABLE=BLOCKS.register("crafter",Crafter::new);
    static final RegistryObject<Item> RADIO=ITEMS.register("drone_flyer",Remote::new);
    static final RegistryObject<Item> TOOL=ITEMS.register("drone_screw",()->new Accessory("screw"));
    static final RegistryObject<Item> PAINT=ITEMS.register("drone_painter",()->new Accessory("painter"));
    static final List<RegistryObject<Aircraft>> AIRCRAFT=new ArrayList<>();
    static final int[] CAPACITY={0,400,1200,5200,13200}, HP={0,10,20,40,60}, SLOTS={0,3,4,6,8};
    static final String[] MODS={"inventory collect control path scan ore shooting heat deflect","animals xp deposit follow scan2 both_scan solar power return deflame","player both_collect movement camera deexplosion","transport defense"};
    static Item.Properties props(){return new Item.Properties().func_200916_a(ItemGroup.field_78040_i);}
    public Drones(){
        for(int i=1;i<=4;i++){
            final int tier=i;
            AIRCRAFT.add(ITEMS.register("drone"+i,()->new Aircraft(tier)));
            for(String base:new String[]{"plate","chip","case","core","engine","blank"})ITEMS.register(base+i,()->new Item(props()));
            for(String base:new String[]{"armor","weapon","save","mine"}){
                String name=base+i;ITEMS.register(name,()->new Module(name,tier));
            }
            for(String name:MODS[i-1].split(" "))ITEMS.register(name,()->new Module(name,tier));
        }
        ITEMS.register("crafter",()->new BlockItem(TABLE.get(),props()));
        IEventBus bus=FMLJavaModLoadingContext.get().getModEventBus();BLOCKS.register(bus);ITEMS.register(bus);TYPES.register(bus);DronesMenu.init(bus);
    }
    static final class Crafter extends Block {
        Crafter(){super(AbstractBlock.Properties.func_200945_a(Material.field_151573_f).func_200943_b(3F));}
        @Override public ActionResultType func_225533_a_(BlockState state,World w,BlockPos pos,PlayerEntity p,Hand hand,BlockRayTraceResult hit){
            if(!w.field_72995_K&&!p.func_175149_v()&&w.func_175660_a(p,pos))DronesMenu.table(p,pos);
            return ActionResultType.SUCCESS;
        }
    }
    static class Accessory extends Item {
        final String tip;
        Accessory(String tip){super(props().func_200917_a(1));this.tip=tip;}
        @Override public void func_77624_a(ItemStack s,World w,List<ITextComponent> t,ITooltipFlag f){t.add(new TranslationTextComponent("drones.tip."+tip));}
    }
    static final class Module extends Item {
        final String key;final int grade;
        Module(String key,int grade){super(props().func_200917_a(1));this.key=key;this.grade=grade;}
        @Override public void func_77624_a(ItemStack s,World w,List<ITextComponent> t,ITooltipFlag f){t.add(new TranslationTextComponent("drones.tip.module",grade));
            String info=null;
            switch(key){
                case "deflect":info="偏转射向机主的弹体，半径为芯片等级 × 2。";break;
                case "deflame":info="就近扑灭火焰，每秒最多核心等级 × 4 处。";break;
                case "deexplosion":info="拦截范围内的爆炸，每次基础耗电 20。";break;
                case "defense":info="整合弹体偏转、范围灭火和爆炸拦截。";break;
                case "deposit":info="飞到容器上方自动卸货。末影箱存入机主的私人空间。";break;
                case "collect":case "xp":case "both_collect":info="吸引范围为芯片等级 × 2。物品需要可用货舱。";break;
                default:if(key.startsWith("mine"))info="副手持红石粉选矿区，潜行选对角。单点采掘同样遵守等级。";
            }
            if(info!=null)t.add(new StringTextComponent(info));}
    }
    static final class Aircraft extends Accessory {
        final int level;
        Aircraft(int level){super("drone");this.level=level;}
        @Override public void func_77624_a(ItemStack s,World w,List<ITextComponent> t,ITooltipFlag f){
            super.func_77624_a(s,w,t,f);
            CompoundNBT tag=s.func_77942_o()?s.func_77978_p().func_74775_l("machine"):new CompoundNBT();
            String line="芯片 "+level+"  核心 "+(tag.func_74764_b("core")?tag.func_74762_e("core"):level)+"  外壳 "+(tag.func_74764_b("casing")?tag.func_74762_e("casing"):level)+"  引擎 "+(tag.func_74764_b("engine")?tag.func_74762_e("engine"):level);
            t.add(new StringTextComponent(line));
        }
        @Override public ActionResultType func_195939_a(ItemUseContext c){
            PlayerEntity p=c.func_195999_j();World w=c.func_195991_k();
            if(p==null)return ActionResultType.PASS;
            BlockPos at=c.func_195995_a().func_177972_a(c.func_196000_l());
            if(!w.func_175623_d(at)||!w.func_175660_a(p,at)||!w.func_175723_af().func_177746_a(at)||p.func_175149_v())return ActionResultType.FAIL;
            if(!w.field_72995_K){
                Copter drone=new Copter(TYPE.get(),w);
                drone.frame.parts(level,level,level,level);drone.base=at;
                ItemStack item=c.func_195996_i();
                if(item.func_77942_o() && item.func_77978_p().func_74764_b("machine"))drone.func_70037_a(item.func_77978_p().func_74775_l("machine"));
                else if(item.func_77942_o()&&item.func_77978_p().func_74764_b("Drone Info"))drone.func_70037_a(item.func_77978_p());
                if(item.func_82837_s())drone.frame.title(item.func_200301_q().getString());
                drone.base=at;drone.owner=p.func_110124_au();drone.mode=0;drone.cursor=-1;drone.frame.area=false;drone.frame.sync();
                drone.func_70107_b(at.func_177958_n()+.5,at.func_177956_o()+.25,at.func_177952_p()+.5);
                if(((ServerWorld)w).func_217376_c(drone) && !p.func_184812_l_())item.func_190918_g(1);
            }
            return ActionResultType.SUCCESS;
        }
    }
    static final class Remote extends Accessory {
        Remote(){super("remote");}
        Copter locate(PlayerEntity p,ItemStack stack){
            if(stack.func_77942_o() && stack.func_77978_p().func_186855_b("drone")){
                Entity target=((ServerWorld)p.field_70170_p).func_217461_a(stack.func_77978_p().func_186857_a("drone"));
                if(target instanceof Copter && p.func_110124_au().equals(((Copter)target).owner))return (Copter)target;
            }
            p.func_146105_b(new TranslationTextComponent("drones.unbound"),true);return null;
        }
        @Override public ActionResult<ItemStack> func_77659_a(World w,PlayerEntity p,Hand hand){
            ItemStack s=p.func_184586_b(hand);
            if(!w.field_72995_K){
                Copter d=locate(p,s);
                if(d!=null) {
                    if(p.func_184592_cb().func_77973_b()==Items.field_151121_aF){
                        d.route(p,null);return new ActionResult<>(ActionResultType.SUCCESS,s);
                    }
                    if(p.func_184592_cb().func_77973_b()==Items.field_151111_aL){DronesMenu.show(p,d,3);return new ActionResult<>(ActionResultType.SUCCESS,s);}
                    d.frame.area=false;d.cursor=-1;
                    if(p.func_225608_bj_())d.mode=4;
                    else {
                        do{d.mode=(d.mode+1)%5;}while(!d.available());
                    }
                    d.report(p);
                }
            }
            return new ActionResult<>(ActionResultType.SUCCESS,s);
        }
        @Override public ActionResultType func_195939_a(ItemUseContext c){
            if(!c.func_195991_k().field_72995_K && c.func_195999_j()!=null){
                PlayerEntity p=c.func_195999_j();
                Copter d=locate(p,c.func_195996_i());
                if(d!=null) {
                    if(p.func_184592_cb().func_77973_b()==Items.field_151121_aF){
                        d.route(p,c.func_195995_a());return ActionResultType.SUCCESS;
                    }
                    if(p.func_184592_cb().func_77973_b()==Items.field_151137_ax&&d.rank("mine")>0){
                        d.systems.mark(p,c.func_195995_a(),p.func_225608_bj_());return ActionResultType.SUCCESS;
                    }
                    d.frame.area=false;d.cursor=-1;
                    if(p.func_225608_bj_()){
                        d.base=c.func_195995_a().func_177984_a();d.mode=4;
                    }else{
                        d.target=c.func_195995_a();d.mode=3;
                        if(!d.available())d.mode=0;
                    }
                    d.report(p);
                }
            }
            return ActionResultType.SUCCESS;
        }
    }
    public static final class Copter extends Entity {
        static final DataParameter<Integer> PALETTE=EntityDataManager.func_187226_a(Copter.class,DataSerializers.field_187192_b);
        static final DataParameter<Boolean> CAM=EntityDataManager.func_187226_a(Copter.class,DataSerializers.field_187198_h);
        static final DataParameter<CompoundNBT> STYLE=EntityDataManager.func_187226_a(Copter.class,DataSerializers.field_192734_n);
        final DronesFrame frame=new DronesFrame(this);
        final DronesSystems systems=new DronesSystems(this);
        int level=1,battery=400,mode,viewers;float hp=10;
        UUID owner;BlockPos base=new BlockPos(0,0,0),target;
        final Set<String> installed=new HashSet<>();
        final Inventory slots=new Inventory(54){
            @Override public boolean func_70300_a(PlayerEntity p){return func_70089_S() && p.func_110124_au().equals(owner) && p.func_70068_e(Copter.this)<64;}
            @Override public void func_174889_b(PlayerEntity p){viewers++;}
            @Override public void func_174886_c(PlayerEntity p){viewers=Math.max(0,viewers-1);modules();}
        };
        Copter(EntityType<? extends Copter> type,World w){super(type,w);func_189654_d(true);}
        @Override protected void func_70088_a(){field_70180_af.func_187214_a(PALETTE,0);field_70180_af.func_187214_a(CAM,false);field_70180_af.func_187214_a(STYLE,new CompoundNBT());}
        @Override public IPacket<?> func_213297_N(){return NetworkHooks.getEntitySpawningPacket(this);}
        @Override public boolean func_70067_L(){return func_70089_S();}
        @Override public double func_70042_X(){return .48;}
        final ArrayList<BlockPos> path=new ArrayList<>();
        int cursor=-1;
        void route(PlayerEntity p,BlockPos point){
            if(!has("path")){
                p.func_146105_b(new StringTextComponent("请先装上路径或移动模块"),true);return;
            }
            frame.area=false;mode=0;cursor=-1;
            if(point==null){
                if(p.func_225608_bj_())path.clear();
                else if(!path.isEmpty()){cursor=0;target=path.get(0);mode=3;}
            }else if(p.func_225608_bj_()){
                if(!path.isEmpty())path.remove(path.size()-1);
            }else if(path.size()<32)path.add(point);
            p.func_146105_b(new StringTextComponent((cursor<0?"已记录 ":"开始巡航 ")+path.size()+" / 32 个航点"),true);
        }
        void next(){
            if(++cursor>=path.size()){if(frame.loop&&!path.isEmpty()){cursor=0;target=path.get(0);}else{cursor=-1;mode=0;target=null;}}
            else target=path.get(cursor);
        }
        int paint(){return field_70180_af.func_187225_a(PALETTE);}
        void color(int value){field_70180_af.func_187227_b(PALETTE,(value&0x1000000)!=0?value&0x1ffffff:Math.floorMod(value,6));frame.mono(paint());}
        @Override protected void func_213281_b(CompoundNBT tag){
            frame.save(tag);if(owner!=null)tag.func_186854_a("owner",owner);
            tag.func_74768_a("level",level);tag.func_74768_a("charge",battery);tag.func_74768_a("mode",mode);
            tag.func_74776_a("hp",hp);tag.func_74768_a("color",paint());tag.func_74772_a("base",base.func_218275_a());
            tag.func_197644_a("route",path.stream().mapToLong(BlockPos::func_218275_a).toArray());
            tag.func_74768_a("cursor",cursor);
            if(target!=null)tag.func_74772_a("target",target.func_218275_a());
            for(int i=0;i<54;i++)if(!slots.func_70301_a(i).func_190926_b())tag.func_218657_a("item"+i,slots.func_70301_a(i).func_77955_b(new CompoundNBT()));
        }
        @Override protected void func_70037_a(CompoundNBT tag){
            if(tag.func_186855_b("owner"))owner=tag.func_186857_a("owner");
            slots.func_174888_l();path.clear();target=null;
            if(tag.func_74764_b("Drone Info")){frame.legacy(tag);return;}
            color(tag.func_74762_e("color"));frame.read(tag);
            battery=Math.max(0,Math.min(frame.capacity(),tag.func_74762_e("charge")));mode=Math.floorMod(tag.func_74762_e("mode"),5);
            hp=Math.max(1,Math.min(frame.health(),tag.func_74760_g("hp")));
            base=BlockPos.func_218283_e(tag.func_74763_f("base"));
            path.clear();
            for(long point:tag.func_197645_o("route"))if(path.size()<32)path.add(BlockPos.func_218283_e(point));
            cursor=tag.func_74762_e("cursor");
            if(cursor<0||cursor>=path.size()||mode!=3)cursor=-1;
            if(tag.func_74764_b("target"))target=BlockPos.func_218283_e(tag.func_74763_f("target"));
            for(int i=0;i<54;i++)if(tag.func_74764_b("item"+i))slots.func_70299_a(i,ItemStack.func_199557_a(tag.func_74775_l("item"+i)));
            modules();
        }
        void modules(){
            installed.clear();
            for(int i=0;i<SLOTS[level];i++){
                Item it=slots.func_70301_a(i).func_77973_b();
                if(it instanceof Module&&((Module)it).grade<=level){
                    if((frame.off&(1<<i))==0)installed.add(((Module)it).key);
                }else frame.off&=~(1<<i);
            }
            if(has("movement"))Collections.addAll(installed,"control","path","follow");
            if(has("transport"))Collections.addAll(installed,"inventory","player","animals");
            if(has("both_collect"))Collections.addAll(installed,"collect","xp");
            if(has("both_scan"))Collections.addAll(installed,"scan2","ore");
            if(has("power"))Collections.addAll(installed,"solar","heat");
            if(has("defense"))Collections.addAll(installed,"deflame","deexplosion","deflect");
            field_70180_af.func_187227_b(CAM,has("camera"));
            if(!available()||cursor>=0&&!has("path")){mode=0;cursor=-1;}
            if(rank("mine")==0)frame.area=false;
            frame.sync();
        }
        boolean has(String name){return installed.contains(name);}
        int rank(String name){for(int i=4;i>=1;i--)if(has(name+i))return i;return 0;}
        boolean available(){return mode==0 || mode==4 || mode==1 && has("follow") || mode==2 && has("control") || mode==3 && target!=null && (has("path") || rank("mine")>0);}
        void report(PlayerEntity p){
            p.func_146105_b(new TranslationTextComponent("drones.status",new TranslationTextComponent("drones.mode."+mode),battery,frame.capacity(),(int)Math.ceil(hp),frame.health()),true);
        }
        void pack(){
            if(!func_70089_S()||viewers!=0)return;
            CompoundNBT data=new CompoundNBT();func_213281_b(data);
            ItemStack item=new ItemStack(AIRCRAFT.get(level-1).get());item.func_196082_o().func_218657_a("machine",data);
            func_184226_ay();func_199701_a_(item);func_70106_y();
        }
        @Override public boolean func_70097_a(DamageSource source,float amount){
            if(field_70170_p.field_72995_K || func_180431_b(source) || !func_70089_S())return false;
            if(has("deflect") && source.func_76352_a() || has("deexplosion") && source.func_94541_c() || has("deflame") && source.func_76347_k())return false;
            hp-=amount*(1f-.1f*rank("armor"));
            if(hp<=0){hp=1;battery=0;if(viewers==0)pack();}return true;
        }
        @Override public ActionResultType func_184230_a(PlayerEntity p,Hand hand){
            if(field_70170_p.field_72995_K)return ActionResultType.SUCCESS;
            if(!p.func_110124_au().equals(owner) || !func_70089_S() || p.func_175149_v())return ActionResultType.FAIL;
            ItemStack s=p.func_184586_b(hand);Item it=s.func_77973_b();
            if(it==RADIO.get()){
                s.func_196082_o().func_186854_a("drone",func_110124_au());report(p);
                if(p.func_225608_bj_())DronesMenu.show(p,this,3);
            }else if(it==TOOL.get()&&viewers==0){if(p.func_225608_bj_())DronesMenu.show(p,this,1);else pack();}
            else if(it==PAINT.get()){
                Item dye=p.func_184592_cb().func_77973_b();
                String label=s.func_200301_q().getString().trim();
                if(label.matches("#[a-fA-F0-9]{6}"))color(0x1000000|Integer.parseInt(label.substring(1),16));
                else if(dye instanceof DyeItem)color(0x1000000|((DyeItem)dye).func_195962_g().func_196060_f());
                else if(p.func_225608_bj_())color(paint()>=6?0:paint()+1);else DronesMenu.show(p,this,2);
            }
            else if(frame.apply(s,p)){frame.sync();report(p);
            }else if(it==Items.field_151057_cb&&s.func_82837_s()){
                frame.title(s.func_200301_q().getString());if(!p.func_184812_l_())s.func_190918_g(1);
            }else if(p.func_225608_bj_() && has("player") && !func_184207_aI()){
                p.func_184220_m(this);
            }else if(p.func_225608_bj_() && has("animals")){
                if(func_184207_aI())func_184226_ay();
                else for(net.minecraft.entity.passive.AnimalEntity a:field_70170_p.func_217357_a(net.minecraft.entity.passive.AnimalEntity.class,func_174813_aQ().func_186662_g(2)))if(!a.func_184218_aH() && a.func_184220_m(this))break;
            }else DronesMenu.show(p,this,1);
            return ActionResultType.SUCCESS;
        }
        @Override public void func_70071_h_(){
            super.func_70071_h_();
            if(field_70170_p.field_72995_K || owner==null)return;
            ServerWorld w=(ServerWorld)field_70170_p;PlayerEntity p=w.func_217371_b(owner);
            if(p==null || viewers>0){func_213317_d(Vector3d.field_186680_a);return;}
            int tick=field_70173_aa;
            if(tick%20==0){
                modules();
                if(has("deflame"))func_70066_B();
                systems.charge(w);frame.sync();
            }
            if(frame.area&&tick%10==0)systems.seek(w,p);
            Vector3d v=Vector3d.field_186680_a;
            if(battery<=0||frame.power==0)v=new Vector3d(0,-.12,0);
            else {
                Vector3d goal=null;
                if(mode==1)goal=p.func_213303_ch().func_72441_c(1,2,1);
                else if(mode==2 && p.func_184614_ca().func_77973_b()==RADIO.get() && p.func_184614_ca().func_77942_o() && p.func_184614_ca().func_77978_p().func_186855_b("drone") && func_110124_au().equals(p.func_184614_ca().func_77978_p().func_186857_a("drone")))
                    goal=func_213303_ch().func_178787_e(systems.steer(p));
                else if(mode==3 && target!=null)goal=new Vector3d(target.func_177958_n()+.5,target.func_177956_o()+1.2,target.func_177952_p()+.5);
                else if(mode==4)goal=new Vector3d(base.func_177958_n()+.5,base.func_177956_o()+.3,base.func_177952_p()+.5);
                if(goal!=null) {
                    Vector3d delta=goal.func_178788_d(func_213303_ch());
                    if(delta.func_72433_c()>.22){
                        v=delta.func_72432_b().func_186678_a(Math.min(delta.func_72433_c(),frame.speed()));
                        if(field_70123_F && mode!=2)v=v.func_72441_c(0,.22,0);
                        field_70177_z=(float)(Math.toDegrees(Math.atan2(v.field_72449_c,v.field_72450_a))-90);
                    }else if(mode==3){
                        if(cursor>=0)next();
                        else if(rank("mine")>0&&tick%Math.max(5,25-rank("mine")*5)==0)mine(w,p);
                        else if(rank("mine")==0)mode=0;
                    }else if(mode==4)mode=0;
                }
                frame.spend(frame.cost(v.func_72433_c()<.005)/20);
                if(has("deflect")||has("deflame"))DronesField.protect(this,w,p,tick%20==0);
                if(has("xp")||has("inventory")&&(has("collect")||has("deposit")&&tick%10==0))gather(w,p);
                if(tick%20==0)operate(w,p);
                if(frame.autoFight&&has("shooting")&&tick%Math.max(10,40/level)==0)systems.fire(w,p);
                if(frame.area&&tick%10==0)systems.extract(w,p);
            }
            if(!w.func_175667_e(new BlockPos(func_213303_ch().func_178787_e(v)))||!w.func_175723_af().func_177746_a(new BlockPos(func_213303_ch().func_178787_e(v))))v=Vector3d.field_186680_a;
            func_213317_d(v);func_213315_a(MoverType.SELF,v);
        }
        void mine(ServerWorld w,PlayerEntity p){
            mode=0;
            if(target==null||!w.func_175667_e(target))return;
            BlockState state=w.func_180495_p(target);
            if(rank("mine")==0||!systems.mineable(w,target)||!DronesField.active(this,p))return;
            if(state.hasTileEntity() || state.func_185887_b(w,target)<0 || !w.func_175660_a(p,target) || !w.func_175723_af().func_177746_a(target) ||
               MinecraftForge.EVENT_BUS.post(new BlockEvent.BreakEvent(w,target,state,p)))return;
            int hardness=(int)Math.ceil(state.func_185887_b(w,target))*20+1;
            int need=Math.max(1,hardness/10);
            if(DronesField.canSpend(this,need)&&w.func_180495_p(target)==state&&w.func_225521_a_(target,true,p))frame.spend(need*frame.efficiency());
        }
        void gather(ServerWorld w,PlayerEntity p){
            DronesField.collect(this,w,p);
        }
        void operate(ServerWorld w,PlayerEntity p){
            systems.scan(w,p);
        }
    }
    @Mod.EventBusSubscriber(modid="drones",value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
    public static final class Client {
        @SubscribeEvent public static void init(FMLClientSetupEvent e){RenderingRegistry.registerEntityRenderingHandler(TYPE.get(),View::new);e.enqueueWork(()->{net.minecraftforge.fml.client.registry.ClientRegistry.registerKeyBinding(Camera.toggle);DronesScreen.setup();});}
    }
    @Mod.EventBusSubscriber(modid="drones",value=Dist.CLIENT)
    public static final class Camera {
        static final net.minecraft.client.settings.KeyBinding toggle=new net.minecraft.client.settings.KeyBinding("key.drones.camera",330,"key.categories.drones");
        @SubscribeEvent public static void tick(net.minecraftforge.event.TickEvent.ClientTickEvent e){
            if(e.phase!=net.minecraftforge.event.TickEvent.Phase.END)return;
            Minecraft mc=Minecraft.func_71410_x();PlayerEntity p=mc.field_71439_g;
            boolean change=toggle.func_151468_f();
            if(p==null)return;
            ItemStack stack=p.func_184614_ca();
            UUID id=stack.func_77973_b()==RADIO.get() && stack.func_77942_o() && stack.func_77978_p().func_186855_b("drone")?stack.func_77978_p().func_186857_a("drone"):null;
            if(id!=null)for(Copter c:p.field_70170_p.func_217357_a(Copter.class,p.func_174813_aQ().func_186662_g(128))){
                if(c.func_110124_au().equals(id)){DronesPilot.tick(p,c);break;}
            }
            if(mc.func_175606_aa() instanceof Copter){
                Copter d=(Copter)mc.func_175606_aa();
                if(change || !p.func_70089_S() || !d.func_70089_S() || !d.func_110124_au().equals(id) || !d.func_184212_Q().func_187225_a(Copter.CAM) || p.func_70068_e(d)>10000)mc.func_175607_a(p);
            }else if(change && id!=null && mc.func_175606_aa()==p){
                for(Copter d:p.field_70170_p.func_217357_a(Copter.class,p.func_174813_aQ().func_186662_g(96))){
                    if(d.func_110124_au().equals(id) && d.func_184212_Q().func_187225_a(Copter.CAM)){mc.func_175607_a(d);break;}
                }
            }
        }
    }

    public static final class View extends EntityRenderer<Copter> {
        static final Block[] PAINTS={Blocks.field_196828_iC,Blocks.field_196856_iQ,Blocks.field_196830_iD,Blocks.field_196838_iH,Blocks.field_196846_iL,Blocks.field_196850_iN};
        final net.minecraft.client.renderer.model.ModelRenderer shell=new net.minecraft.client.renderer.model.ModelRenderer(64,64,0,0).func_228300_a_(-8,-8,-8,16,16,16);
        final ResourceLocation white=new ResourceLocation("minecraft:textures/block/white_concrete.png");
        void tint(MatrixStack m,IRenderTypeBuffer b,int light,int rgb,float x,float y,float z,float sx,float sy,float sz){
            if(rgb<6){cube(m,b,light,PAINTS[rgb],x,y,z,sx,sy,sz);return;}
            m.func_227860_a_();m.func_227861_a_(x,y,z);m.func_227862_a_(sx,sy,sz);
            shell.func_228309_a_(m,b.getBuffer(RenderType.func_228634_a_(white)),light,655360,((rgb>>16)&255)/255f,((rgb>>8)&255)/255f,(rgb&255)/255f,1);
            m.func_227865_b_();
        }
        View(EntityRendererManager mgr){super(mgr);}
        @Override public ResourceLocation func_110775_a(Copter e){return new ResourceLocation("minecraft","textures/block/iron_block.png");}
        static void cube(MatrixStack m,IRenderTypeBuffer b,int light,Block block,float x,float y,float z,float sx,float sy,float sz){
            m.func_227860_a_();m.func_227861_a_(x-sx/2,y-sy/2,z-sz/2);m.func_227862_a_(sx,sy,sz);
            Minecraft.func_71410_x().func_175602_ab().func_228791_a_(block.func_176223_P(),m,b,light,655360);m.func_227865_b_();
        }
        void piece(MatrixStack m,IRenderTypeBuffer b,int lit,int color,float x,float y,float z,float w,float h,float l){
            tint(m,b,lit,0x1000000|(color&0xffffff),x,y,z,w,h,l);
        }
        void shell(MatrixStack m,IRenderTypeBuffer b,int lit,int color,float y,float radius,float height){
            float q=radius*.414214f;
            piece(m,b,lit,color,0,y,0,2*radius,height,2*q);
            for(int i:new int[]{-1,1})for(int k=0;k<4;k++){
                float extra=(radius-q)/4;
                piece(m,b,lit,color,0,y,i*(q+extra*(k+.5f)),2*(radius-extra*(k+.5f)),height,extra);
            }
        }
        void rotor(MatrixStack m,IRenderTypeBuffer b,int light,int[] c,float speed,float length){
            m.func_227860_a_();m.func_227863_a_(Vector3f.field_229181_d_.func_229187_a_(speed));
            for(int k=0;k<4;k++){
                m.func_227863_a_(Vector3f.field_229181_d_.func_229187_a_(90));
                piece(m,b,light,c[0],length*.51F,0,0,length,.015F,length*.16f);
                piece(m,b,light,c[3],length,.002F,0,length*.055f,.016f,length*.16f);
            }
            piece(m,b,light,c[1],0,.012f,0,.055f,.05f,.055f);m.func_227865_b_();
        }
        @Override public void func_225623_a_(Copter e,float yaw,float t,MatrixStack m,IRenderTypeBuffer b,int light){
            if(Minecraft.func_71410_x().func_175606_aa()==e)return;
            CompoundNBT state=e.func_184212_Q().func_187225_a(Copter.STYLE);
            int[] c=state.func_74759_k("colors");if(c.length!=8)c=DronesFrame.COLORS[0];
            boolean single=state.func_74762_e("model")==1;
            float throttle=state.func_74762_e("power")/100f,age=e.field_70173_aa+t;
            float spin=age*throttle*60;
            m.func_227860_a_();m.func_227861_a_(0,.20+Math.sin(age*.16)*.014*throttle,0);
            m.func_227863_a_(Vector3f.field_229181_d_.func_229187_a_(-yaw));
            Vector3d v=e.func_213322_ci();
            float bank=MathHelper.func_76131_a(MathHelper.func_76142_g(e.field_70177_z-e.field_70126_B)*.65f,-20,20);
            m.func_227863_a_(Vector3f.field_229183_f_.func_229187_a_(bank));
            m.func_227863_a_(Vector3f.field_229179_b_.func_229187_a_((float)Math.min(18,Math.sqrt(v.field_72450_a*v.field_72450_a+v.field_72449_c*v.field_72449_c)*18)));
            if(single){
                piece(m,b,light,c[5],0,.03f,0,.30f,.17f,.30f);
                piece(m,b,light,c[4],0,.123f,0,.305f,.025f,.305f);
                piece(m,b,light,c[6],0,-.10f,0,.30f,.03f,.30f);
                piece(m,b,light,c[3],0,-.072f,0,.31f,.045f,.31f);
                piece(m,b,light,c[1],0,.18f,0,.06f,.1f,.06f);
                m.func_227860_a_();m.func_227861_a_(0,.236,0);rotor(m,b,light,c,spin,.69f);m.func_227865_b_();
            }else{
                shell(m,b,light,c[6],-.075f,.25f,.05f);
                shell(m,b,light,c[5],0,.40f,.10f);
                shell(m,b,light,c[4],.065f,.25f,.03f);
                shell(m,b,15728880,c[3],.09f,.1f,.02f);
            }
            for(int k=0;k<4;k++){
                m.func_227860_a_();m.func_227863_a_(Vector3f.field_229181_d_.func_229187_a_(90*k+(single?0:45)));
                if(single){
                    piece(m,b,light,c[2],.31f,-.02f,0,.48f,.06f,.06f);
                    piece(m,b,light,c[7],.535f,-.125f,0,.03f,.15f,.03f);
                }else{
                    piece(m,b,light,c[2],.385f,0,0,.29f,.03f,.07f);
                    piece(m,b,light,c[1],.5f,.067f,0,.08f,.106f,.08f);
                    m.func_227860_a_();m.func_227861_a_(.5,.124,0);rotor(m,b,light,c,(k%2==0?1:-1)*spin,.27f);m.func_227865_b_();
                    m.func_227860_a_();m.func_227861_a_(.145,-.055,0);
                    m.func_227863_a_(Vector3f.field_229183_f_.func_229187_a_(-36));
                    piece(m,b,light,c[7],0,0,0,.35f,.03f,.03f);m.func_227865_b_();
                }
                m.func_227865_b_();
            }
            if(e.func_184212_Q().func_187225_a(Copter.CAM)){
                m.func_227860_a_();m.func_227861_a_(0,-.129,single?.15:.285);
                m.func_227863_a_(Vector3f.field_229179_b_.func_229187_a_(state.func_74762_e("pitch")));
                piece(m,b,light,c[7],0,0,0,.15f,.095f,.08f);piece(m,b,15728880,0x6decff,0,0,.052f,.06f,.06f,.04f);
                m.func_227865_b_();
            }
            if(state.func_74762_e("mine")>0&&state.func_74762_e("mode")==3){
                m.func_227860_a_();m.func_227861_a_(0,-.21,0);
                m.func_227863_a_(Vector3f.field_229181_d_.func_229187_a_(spin));
                for(int k=0;k<5;k++){piece(m,b,light,c[2],0,0,0,.34f,.027f,.052f);m.func_227863_a_(Vector3f.field_229181_d_.func_229187_a_(36));}
                m.func_227865_b_();
            }
            m.func_227865_b_();super.func_225623_a_(e,yaw,t,m,b,light);
        }
    }
}

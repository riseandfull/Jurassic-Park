package jurassic.local;

import java.util.*;
import net.minecraft.block.*;
import net.minecraft.block.material.Material;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.*;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.*;
import net.minecraft.inventory.container.*;
import net.minecraft.item.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.state.*;
import net.minecraft.state.properties.BlockStateProperties;
import net.minecraft.tileentity.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.text.*;
import net.minecraft.world.*;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.common.*;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.*;

@Mod("simplycaterpillar")
public final class Drill {
    static final String ID="simplycaterpillar";
    static final String HEAD="drillheads";
    static final DirectionProperty FACING=BlockStateProperties.field_208157_J;
    static final DeferredRegister<Block> BLOCKS=DeferredRegister.create(ForgeRegistries.BLOCKS,ID);
    static final DeferredRegister<Item> ITEMS=DeferredRegister.create(ForgeRegistries.ITEMS,ID);
    static final DeferredRegister<TileEntityType<?>> TILES=DeferredRegister.create(ForgeRegistries.TILE_ENTITIES,ID);
    static final RegistryObject<Segment> HEAD_BLOCK=add(HEAD);
    static final RegistryObject<TileEntityType<Engine>> ENGINE=TILES.register(HEAD,()->TileEntityType.Builder.func_223042_a(Engine::new,HEAD_BLOCK.get()).func_206865_a(null));
    static RegistryObject<Segment> add(String id) {
        RegistryObject<Segment> b=BLOCKS.register(id,()->new Segment(id));
        ITEMS.register(id,()->new BlockItem(b.get(),new Item.Properties().func_200916_a(ItemGroup.field_78040_i)){
            @Override public void func_77624_a(ItemStack s,World w,List<ITextComponent> lines,ITooltipFlag f){
                lines.add(new TranslationTextComponent("drill.tip."+id));
                if (!HEAD.equals(id)) lines.add(new TranslationTextComponent("drill.chain"));
            }
        });
        return b;
    }
    static final RegistryObject<DrillBlades> BLADE=BLOCKS.register("drillblades",DrillBlades::new);
    public Drill() {
        for(String id:new String[]{"drillbase","reinforcements","decoration","collector","storage","incinerator"})add(id);
        IEventBus bus=FMLJavaModLoadingContext.get().getModEventBus();
        BLOCKS.register(bus);ITEMS.register(bus);TILES.register(bus);DrillPlan.init();DrillMenu.init(bus);
    }
    static final class Segment extends Block {
        final String id;
        Segment(String name) {
            super(AbstractBlock.Properties.func_200945_a(Material.field_151573_f).func_200948_a(3.5F,6F).func_226896_b_());
            id=name;func_180632_j(field_176227_L.func_177621_b().func_206870_a(FACING,Direction.NORTH));
        }
        @Override protected void func_206840_a(StateContainer.Builder<Block,BlockState> builder){builder.func_206894_a(FACING);}
        @Override public BlockState func_196258_a(BlockItemUseContext ctx){return func_176223_P().func_206870_a(FACING,ctx.func_195992_f());}
        @Override public boolean hasTileEntity(BlockState state){return HEAD.equals(id);}
        @Override public TileEntity createTileEntity(BlockState state,IBlockReader reader){return HEAD.equals(id)?new Engine():null;}
        @Override public void func_196243_a(BlockState state,World w,BlockPos pos,BlockState replacement,boolean moving){
            if(!w.field_72995_K && HEAD.equals(id) && replacement.func_177230_c()!=this){
                TileEntity current=w.func_175625_s(pos);
                if(current instanceof Engine && !((Engine)current).moved){
                    DrillBlades.move(w,pos,state.func_177229_b(FACING),true,null);
                    InventoryHelper.func_180175_a(w,pos,((Engine)current).box);
                }
            }
            super.func_196243_a(state,w,pos,replacement,moving);
        }
        @Override public ActionResultType func_225533_a_(BlockState state,World w,BlockPos pos,PlayerEntity player,Hand hand,BlockRayTraceResult hit){
            if(player.func_184586_b(hand).func_77973_b() instanceof BlockItem && ((BlockItem)player.func_184586_b(hand).func_77973_b()).func_179223_d() instanceof Segment)
                return ActionResultType.PASS;
            if(!w.field_72995_K && !player.func_175149_v()){
                Direction forward=state.func_177229_b(FACING);
                BlockPos serverPos=pos;
                if(!HEAD.equals(id))for(int j=0;j<16;j++){
                    serverPos=serverPos.func_177972_a(forward);
                    if(!w.func_175667_e(serverPos)||!(w.func_180495_p(serverPos).func_177230_c() instanceof Segment))return ActionResultType.PASS;
                    if(w.func_180495_p(serverPos).func_177230_c()==HEAD_BLOCK.get())break;
                }
                TileEntity tile=w.func_175625_s(serverPos);
                if(tile instanceof Engine&&((Engine)tile).box.func_70300_a(player)&&w.func_175660_a(player,serverPos))((Engine)tile).interact(player);
            }
            return ActionResultType.SUCCESS;
        }
        @Override public void func_225534_a_(BlockState state,ServerWorld w,BlockPos pos,Random rng){
            if(!HEAD.equals(id))return;
            TileEntity tile=w.func_175625_s(pos);
            if(tile instanceof Engine && ((Engine)tile).active)((Engine)tile).advance(w,state);
        }
    }
    public static final class Engine extends TileEntity {
        boolean active,moved;
        int fuel,steps,viewers;
        int pages=1;
        DrillPlan plan=new DrillPlan();
        static final int SIZE=1+24*17;
        UUID operator;
        final Inventory box=new Inventory(SIZE) {
            @Override public boolean func_70300_a(PlayerEntity player){
                return !moved && !Engine.this.func_145837_r() && field_145850_b!=null && field_145850_b.func_175625_s(field_174879_c)==Engine.this &&
                    player.func_70092_e(field_174879_c.func_177958_n()+0.5,field_174879_c.func_177956_o()+0.5,field_174879_c.func_177952_p()+0.5)<=64;
            }
            @Override public void func_174889_b(PlayerEntity p){viewers++;}
            @Override public void func_174886_c(PlayerEntity p){viewers=Math.max(0,viewers-1);}
        };
        public Engine(){super(ENGINE.get());box.func_110134_a(inv->func_70296_d());}
        // 存储槽位也代表配置，逐槽保存以防重新加载时压缩空隙。
        @Override public CompoundNBT func_189515_b(CompoundNBT tag){
            super.func_189515_b(tag);
            tag.func_74757_a("active",active);tag.func_74768_a("fuel",fuel);tag.func_74768_a("steps",steps);
            if(operator!=null)tag.func_186854_a("operator",operator);
            tag.func_218657_a("Plan",plan.save());tag.func_74768_a("Banks",pages);
            for(int i=0;i<SIZE;i++){
                ItemStack stack=box.func_70301_a(i);
                if(!stack.func_190926_b())tag.func_218657_a("s"+i,stack.func_77955_b(new CompoundNBT()));
            }
            return tag;
        }
        @Override public void func_230337_a_(BlockState state,CompoundNBT tag){
            super.func_230337_a_(state,tag);
            active=tag.func_74767_n("active");fuel=tag.func_74762_e("fuel");steps=tag.func_74762_e("steps");
            operator=tag.func_186855_b("operator")?tag.func_186857_a("operator"):null;
            pages=Math.max(1,Math.min(17,tag.func_74762_e("Banks")));
            plan=new DrillPlan();box.func_174888_l();
            if(tag.func_74764_b("Drill110")){DrillLegacy.load(this,tag.func_74775_l("Drill110"));return;}
            if(tag.func_74764_b("Plan")){
                plan.read(tag.func_74775_l("Plan"));
                for(int i=0;i<SIZE;i++)if(tag.func_74764_b("s"+i))box.func_70299_a(i,ItemStack.func_199557_a(tag.func_74775_l("s"+i)));
            }else{
                // 兼容上一版本的 54 格库存。旧成品分配到多页的成品区，拆掉储物仓后仍可取回溢出物品。
                plan.legacy=true;
                for(int i=0;i<54;i++)if(tag.func_74764_b("s"+i)){
                    int j=i<9?i:13+(i-9)/12*24+(i-9)%12;
                    box.func_70299_a(j,ItemStack.func_199557_a(tag.func_74775_l("s"+i)));
                }
            }
        }
        void interact(PlayerEntity p){
            if(p.func_225608_bj_()){
                if(viewers>0){message(p,"busy");return;}
                active=!active;operator=p.func_110124_au();
                if(active)queue();
                message(p,active?"started":"stopped");
            } else {
                active=false;
                scan();DrillMenu.show(p,this);
            }
            func_70296_d();
        }
        int segments,cost,types;
        void scan(){
            if(field_145850_b==null||func_195044_w().func_177230_c()!=HEAD_BLOCK.get())return;
            Direction direction=func_195044_w().func_177229_b(FACING);
            pages=1;segments=0;types=0;cost=50;
            for(int i=1;i<=16;i++){
                BlockPos q=field_174879_c.func_177967_a(direction,-i);
                if(!field_145850_b.func_175667_e(q))break;
                Block b=field_145850_b.func_180495_p(q).func_177230_c();
                if(!(b instanceof Segment)||b==HEAD_BLOCK.get())break;
                String id=((Segment)b).id;
                if(id.equals("storage"))pages++;
                types|=id.equals("reinforcements")?1:id.equals("decoration")?2:id.equals("incinerator")?4:id.equals("collector")?8:0;
                segments++;cost+=DrillPlan.drag(id);
            }
        }
        int visible(){
            for(int i=SIZE-1;i>24*pages;i--)if(!box.func_70301_a(i).func_190926_b())return 1+(i-1)/24;
            return pages;
        }
        void message(PlayerEntity p,String id){p.func_146105_b(new TranslationTextComponent("drill."+id),true);}
        void queue(){field_145850_b.func_205220_G_().func_205360_a(field_174879_c,HEAD_BLOCK.get(),50);}
        void stop(PlayerEntity owner,String why){active=false;func_70296_d();if(owner!=null)message(owner,why);}
        void advance(ServerWorld w,BlockState front){
            PlayerEntity owner=operator==null?null:w.func_217371_b(operator);
            if(!(owner instanceof ServerPlayerEntity)||owner.func_175149_v()||viewers>0){stop(owner,"stopped");return;}
            BlockPos pos=field_174879_c;
            Direction dir=front.func_177229_b(FACING),side=dir.func_176746_e();
            BlockPos next=pos.func_177972_a(dir);
            if(next.func_177956_o()<2 || next.func_177956_o()>253 || !w.isAreaLoaded(next,2)){stop(owner,"limit");return;}
            List<BlockState> train=new ArrayList<>();Set<String> modules=new HashSet<>();
            for(int i=1;i<=16;i++){
                BlockPos at=pos.func_177967_a(dir,-i);
                if(!w.func_175667_e(at)){stop(owner,"limit");return;}
                BlockState b=w.func_180495_p(at);
                if(!(b.func_177230_c() instanceof Segment) || b.func_177230_c()==HEAD_BLOCK.get())break;
                if(!w.func_175660_a(owner,at)){stop(owner,"blocked");return;}
                modules.add(((Segment)b.func_177230_c()).id);train.add(b);
            }
            scan();
            if(!w.func_175660_a(owner,pos)||!w.func_175723_af().func_177746_a(pos)){stop(owner,"blocked");return;}
            if(train.size()==16){
                BlockPos tail=pos.func_177967_a(dir,-17);
                if(!w.func_175667_e(tail)||w.func_180495_p(tail).func_177230_c() instanceof Segment){stop(owner,"limit");return;}
            }
            if(fuel<cost){
                ItemStack source=box.func_70301_a(0);
                int burn=ForgeHooks.getBurnTime(source);
                if(burn<=0){stop(owner,"fuel");return;}
                ItemStack rest=source.hasContainerItem()?source.getContainerItem():ItemStack.field_190927_a;
                source.func_190918_g(1);fuel+=burn;
                if(!rest.func_190926_b()) {
                    if(source.func_190926_b())box.func_70299_a(0,rest);
                    else InventoryHelper.func_180173_a(w,pos.func_177958_n(),pos.func_177956_o(),pos.func_177952_p(),rest);
                }
                func_70296_d();
                if(fuel<cost){queue();return;}
            }
            List<BlockPos> cut=new ArrayList<>();
            for(int row=1;row>=-1;row--)for(int col=-1;col<=1;col++){
                BlockPos target=next.func_177967_a(side,col).func_177981_b(row);
                BlockState b=w.func_180495_p(target);
                if(!w.func_175723_af().func_177746_a(target) || !w.func_175660_a(owner,target) || b.hasTileEntity() ||
                   b.func_177230_c() instanceof Segment || !canMine(b,w,target)){stop(owner,"blocked");return;}
                if(b.isAir(w,target))continue;
                if(b.func_177230_c()==BLADE.get()&&b.func_177229_b(FACING)!=dir){stop(owner,"blocked");return;}
                if(MinecraftForge.EVENT_BUS.post(new BlockEvent.BreakEvent(w,target,b,owner))){stop(owner,"blocked");return;}
                cut.add(target);
            }
            // 先检查完整截面，再清出前方。保护方块实体和不可破坏的方块。
            for(BlockPos target:cut){
                BlockState b=w.func_180495_p(target);
                if(b.hasTileEntity() || !canMine(b,w,target)){stop(owner,"blocked");return;}
                if(b.func_177230_c()==Blocks.field_150355_j || b.func_177230_c()==Blocks.field_150353_l||b.func_177230_c()==BLADE.get()||b.func_177230_c()==Blocks.field_150357_h)w.func_175656_a(target,Blocks.field_150350_a.func_176223_P());
                else if(!b.isAir(w,target) && !w.func_225521_a_(target,true,owner)){stop(owner,"blocked");return;}
            }
            if(!w.func_175623_d(next) || !w.func_175656_a(next,front)){stop(owner,"blocked");return;}
            TileEntity te=w.func_175625_s(next);
            if(!(te instanceof Engine)){w.func_217377_a(next,false);stop(owner,"blocked");return;}
            Engine after=(Engine)te;
            after.operator=operator;after.steps=steps+1;after.fuel=fuel-cost;after.active=true;
            after.plan=plan;after.pages=pages;
            for(int i=0;i<SIZE;i++)if(!box.func_70301_a(i).func_190926_b())after.box.func_70299_a(i,box.func_70301_a(i).func_77946_l());
            moved=true;active=false;
            BlockPos trail=pos;
            for(BlockState segment:train){
                w.func_175656_a(trail,segment.func_206870_a(FACING,dir));
                trail=trail.func_177967_a(dir,-1);
            }
            w.func_217377_a(trail,false);
            DrillBlades.move(w,next,dir,false,owner);
            if(modules.contains("collector"))after.gather(w,next,modules.contains("incinerator"));
            if(modules.contains("incinerator"))after.filter();
            if(!plan.legacy){
                for(int i=0;i<train.size();i++){
                    String part=((Segment)train.get(i).func_177230_c()).id;
                    plan.build(after,w,owner,next.func_177967_a(dir,-i-1),dir,part,pages);
                }
            }else{
            if(modules.contains("reinforcements")){
                for(int i=-1;i<=1;i++){
                    after.place(w,owner,next.func_177967_a(side,i).func_177981_b(2),1);
                    after.place(w,owner,next.func_177967_a(side,-2).func_177981_b(i),2);
                    after.place(w,owner,next.func_177967_a(side,2).func_177981_b(i),3);
                    after.place(w,owner,next.func_177967_a(side,i).func_177979_c(2),4);
                }
            }
            if(modules.contains("decoration") && after.steps%10==0)after.place(w,owner,trail.func_177977_b(),5);
            }
            if(DrillPlan.SOUND.get())w.func_184133_a(null,next,SoundEvents.field_187715_dR,SoundCategory.BLOCKS,.5f,.6f+w.field_73012_v.nextFloat()*.25f);
            if(DrillPlan.SPARK.get())w.func_195598_a(net.minecraft.particles.ParticleTypes.field_197631_x,next.func_177958_n()+.5,next.func_177956_o()+.9,next.func_177952_p()+.5,8,.4,.4,.4,.03);
            after.func_70296_d();after.queue();
        }
        void place(ServerWorld w,PlayerEntity player,BlockPos at,int index) {
            ItemStack supply=box.func_70301_a(index);
            if(supply.func_190926_b() || !(supply.func_77973_b() instanceof BlockItem))return;
            Block b=((BlockItem)supply.func_77973_b()).func_179223_d();
            BlockState state=b.func_176223_P(),old=w.func_180495_p(at);
            if(b instanceof Segment || state.hasTileEntity() || old.hasTileEntity() || !w.func_175660_a(player,at) || !w.func_175723_af().func_177746_a(at))return;
            if(!old.isAir(w,at) && old.func_177230_c()!=Blocks.field_150355_j && old.func_177230_c()!=Blocks.field_150353_l)return;
            if(state.func_196955_c(w,at) && w.func_175656_a(at,state))supply.func_190918_g(1);
        }
        boolean canMine(BlockState b,ServerWorld w,BlockPos target){
            return b.func_185887_b(w,target)>=0||b.func_177230_c()==Blocks.field_150357_h&&DrillPlan.BEDROCK.get();
        }
        boolean discard(ItemStack s){
            if(!plan.legacy)return plan.burn(s);
            for(int i=6;i<9;i++){
                ItemStack sample=box.func_70301_a(i);
                if(!sample.func_190926_b()&&sample.func_77969_a(s)&&ItemStack.func_77970_a(sample,s))return true;
            }
            return false;
        }
        void filter(){
            for(int bank=0;bank<pages;bank++)for(int i=13;i<=24;i++){
                int slot=bank*24+i;
                if(discard(box.func_70301_a(slot)))box.func_70304_b(slot);
            }
        }
        void gather(ServerWorld w,BlockPos center,boolean filter){
            for(ItemEntity e:w.func_217357_a(ItemEntity.class,new AxisAlignedBB(center).func_186662_g(4))){
                if(!e.func_70089_S() || e.func_200215_l()!=null)continue;
                ItemStack stack=e.func_92059_d().func_77946_l();
                if(filter&&discard(stack)){e.func_70106_y();continue;}
                for(int bank=0;bank<pages&&!stack.func_190926_b();bank++)for(int i=bank*24+13;i<=bank*24+24&&!stack.func_190926_b();i++){
                    ItemStack slot=box.func_70301_a(i);
                    if(slot.func_190926_b()){box.func_70299_a(i,stack.func_77979_a(stack.func_77976_d()));continue;}
                    if(slot.func_77969_a(stack) && ItemStack.func_77970_a(slot,stack)){
                        int n=Math.min(stack.func_190916_E(),slot.func_77976_d()-slot.func_190916_E());
                        if(n>0){slot.func_190917_f(n);stack.func_190918_g(n);}
                    }
                }
                if(stack.func_190926_b())e.func_70106_y();
                else if(stack.func_190916_E()!=e.func_92059_d().func_190916_E())e.func_92058_a(stack);
            }
        }
    }
}

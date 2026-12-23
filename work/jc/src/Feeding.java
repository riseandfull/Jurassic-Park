package local.jurassic;
import java.util.*;
import net.minecraft.block.*;
import net.minecraft.block.material.Material;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.*;
import net.minecraft.inventory.container.*;
import net.minecraft.item.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.tileentity.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.math.vector.*;
import net.minecraft.util.text.*;
import net.minecraft.world.*;
import net.minecraftforge.fml.RegistryObject;
import static local.jurassic.Jurassic.*;

/** 依据 2.0.2 喂食机、代谢容器和取食目标适配。机器与食物结算仅在服务端执行。 */
final class Feeding {
    static final RegistryObject<TileEntityType<Bin>> BIN=Lab.TILES.register("feeder",()->TileEntityType.Builder.<Bin>func_223042_a(Bin::new,blocks.get("feeder").get()).func_206865_a(null));
    static final RegistryObject<SoundEvent> HATCH=sound("feeder");
    static void init(net.minecraftforge.eventbus.api.IEventBus bus){
        block("feeder",Feeder::new);
        if(net.minecraftforge.fml.loading.FMLEnvironment.dist==net.minecraftforge.api.distmarker.Dist.CLIENT)Visual.init(bus);
    }
    static final class Feeder extends DirectionalBlock {
        Feeder(){super(AbstractBlock.Properties.func_200945_a(Material.field_151573_f).func_226896_b_().func_200948_a(3,6));}
        @Override protected void func_206840_a(net.minecraft.state.StateContainer.Builder<Block,BlockState> builder){builder.func_206894_a(field_176387_N);}
        @Override public BlockState func_196258_a(BlockItemUseContext c){return func_176223_P().func_206870_a(field_176387_N,c.func_196000_l());}
        @Override public boolean hasTileEntity(BlockState s){return true;}
        @Override public TileEntity createTileEntity(BlockState s,IBlockReader w){return new Bin();}
        @Override public BlockRenderType func_149645_b(BlockState s){return BlockRenderType.ENTITYBLOCK_ANIMATED;}
        @Override public void func_180633_a(World w,BlockPos pos,BlockState state,net.minecraft.entity.LivingEntity who,ItemStack stack){
            if(w.field_72995_K||!stack.func_82837_s())return;
            TileEntity tile=w.func_175625_s(pos);
            if(tile instanceof Bin){((Bin)tile).customName=stack.func_200301_q().getString();tile.func_70296_d();}
        }
        @Override public ActionResultType func_225533_a_(BlockState s,World w,BlockPos pos,PlayerEntity p,Hand h,BlockRayTraceResult hit){
            if(w.field_72995_K)return ActionResultType.SUCCESS;
            TileEntity te=w.func_175625_s(pos);
            if(!(te instanceof Bin))return ActionResultType.FAIL;
            p.func_213829_a(new SimpleNamedContainerProvider((id,inv,owner)->new ChestContainer(ContainerType.field_221508_b,id,inv,(Bin)te,2),((Bin)te).title()));
            return ActionResultType.CONSUME;
        }
        @Override public void func_196243_a(BlockState s,World w,BlockPos pos,BlockState replacement,boolean moving){
            if(!w.field_72995_K&&s.func_177230_c()!=replacement.func_177230_c()){
                TileEntity te=w.func_175625_s(pos);
                if(te instanceof Bin)InventoryHelper.func_180175_a(w,pos,(Bin)te);
            }
            super.func_196243_a(s,w,pos,replacement,moving);
        }
    }
    public static final class Bin extends TileEntity implements ISidedInventory, ITickableTileEntity {
        static final int[] VERTICAL={0,1,2,3,4,5,6,7,8},SIDE={9,10,11,12,13,14,15,16,17};
        final NonNullList<ItemStack> stored=NonNullList.func_191197_a(18,ItemStack.field_190927_a);
        Dino visitor;
        long opened=-1000;
        Bin(){super(BIN.get());}
        public int[] func_180463_a(Direction dir){return dir.func_176740_k()==Direction.Axis.Y?VERTICAL:SIDE;}
        public boolean func_180462_a(int i,ItemStack s,Direction dir){return value(s,i<9)>0;}
        public boolean func_180461_b(int i,ItemStack s,Direction dir){return true;}
        public int func_70302_i_(){return 18;}
        public boolean func_191420_l(){for(ItemStack s:stored)if(!s.func_190926_b())return false;return true;}
        public ItemStack func_70301_a(int i){return stored.get(i);}
        public ItemStack func_70298_a(int i,int n){ItemStack s=ItemStackHelper.func_188382_a(stored,i,n);func_70296_d();return s;}
        public ItemStack func_70304_b(int i){ItemStack s=ItemStackHelper.func_188383_a(stored,i);func_70296_d();return s;}
        public void func_70299_a(int i,ItemStack s){stored.set(i,s);func_70296_d();}
        public void func_174888_l(){stored.clear();func_70296_d();}
        public boolean func_70300_a(PlayerEntity p){return field_145850_b.func_175625_s(field_174879_c)==this&&p.func_70092_e(x(),y(),z())<=64;}
        double x(){return field_174879_c.func_177958_n()+.5;}
        double y(){return field_174879_c.func_177956_o()+.5;}
        double z(){return field_174879_c.func_177952_p()+.5;}
        Direction face(){return func_195044_w().func_177229_b(DirectionalBlock.field_176387_N);}
        String customName="";
        ITextComponent title(){return customName.isEmpty()?new TranslationTextComponent("container.jurassicraft.feeder"):new StringTextComponent(customName);}
        @Override public CompoundNBT func_189515_b(CompoundNBT n){
            super.func_189515_b(n);
            if(!customName.isEmpty())n.func_74778_a("CustomName",customName);
            return ItemStackHelper.func_191282_a(n,stored);
        }
        @Override public void func_230337_a_(BlockState state,CompoundNBT n){super.func_230337_a_(state,n);customName=n.func_74779_i("CustomName");stored.clear();ItemStackHelper.func_191283_b(n,stored);}
        @Override public CompoundNBT func_189517_E_(){CompoundNBT n=super.func_189515_b(new CompoundNBT());n.func_74772_a("Opened",opened);return n;}
        @Override public void handleUpdateTag(BlockState s,CompoundNBT n){opened=n.func_74763_f("Opened");}
        @Override public net.minecraft.network.play.server.SUpdateTileEntityPacket func_189518_D_(){return new net.minecraft.network.play.server.SUpdateTileEntityPacket(field_174879_c,0,func_189517_E_());}
        @Override public void onDataPacket(net.minecraft.network.NetworkManager nm,net.minecraft.network.play.server.SUpdateTileEntityPacket pkt){opened=pkt.func_148857_g().func_74763_f("Opened");}
        int slot(Dino d){for(int i=0;i<18;i++)if(value(stored.get(i),d.k.carnivore)>0)return i;return -1;}
        boolean ready(){return !func_145837_r()&&field_145850_b.func_82737_E()-opened>=60&&field_145850_b.func_175623_d(field_174879_c.func_177972_a(face()));}
        void begin(Dino d){
            visitor=d;opened=field_145850_b.func_82737_E();
            field_145850_b.func_184138_a(field_174879_c,func_195044_w(),func_195044_w(),3);
            field_145850_b.func_184133_a(null,field_174879_c,HATCH.get(),SoundCategory.BLOCKS,1,1);
        }
        public void func_73660_a(){
            if(field_145850_b.field_72995_K||opened<0)return;
            long age=field_145850_b.func_82737_E()-opened;
            if(age==40)field_145850_b.func_184133_a(null,field_174879_c,HATCH.get(),SoundCategory.BLOCKS,1,.9f);
            if(age>=60){visitor=null;opened=-1000;}
            if(age!=30||visitor==null)return;
            Dino d=visitor;visitor=null;
            if(!d.func_70089_S()||d.field_70170_p!=field_145850_b||!d.appetite.hungry()||d.func_70092_e(x(),y(),z())>d.appetite.reachSq())return;
            int i=slot(d);if(i<0||!field_145850_b.func_175623_d(field_174879_c.func_177972_a(face())))return;
            Vector3i v=face().func_176730_m();
            int dx=v.func_177958_n(),dy=v.func_177956_o(),dz=v.func_177952_p();
            ItemStack one=stored.get(i).func_77946_l();one.func_190920_e(1);
            ItemEntity drop=new ItemEntity(field_145850_b,x()+dx*.8,y()+dy*.8,z()+dz*.8,one);
            drop.func_174869_p();
            Random r=field_145850_b.field_73012_v;
            drop.func_213317_d(new Vector3d(dy==1?(r.nextDouble()-.5)*.3:dx*.15,dy==1?.3:dy==0?.15:0,dy==1?(r.nextDouble()-.5)*.3:dz*.15));
            if(field_145850_b.func_217376_c(drop)){func_70298_a(i,1);d.appetite.food=drop;}
        }
    }
    static final Set<String> PLANTS=new HashSet<>(Arrays.asList(Lab.FLORA));
    static int value(ItemStack stack,boolean meat){
        if(stack.func_190926_b())return 0;
        Item item=stack.func_77973_b();
        ResourceLocation id=item.getRegistryName();if(id==null)return 0;
        String n=id.func_110623_a();
        if(!meat){
            if(n.equals("hay_block")||n.startsWith("paleo_bale_"))return 5000;
            if(n.equals("pumpkin")||n.equals("melon"))return 3000;
            if(n.endsWith("_leaves")||n.equals("sugar_cane")||n.equals("cactus"))return 2000;
            if(n.equals("wheat")||n.endsWith("_sapling")||n.equals("grass")||n.equals("liriodendrites")||n.equals("gracilaria")||PLANTS.contains(n))return 1000;
            if(n.endsWith("_seeds"))return 100;
            if(n.endsWith("_mushroom"))return 250;
            if(n.equals("poppy")||n.equals("dandelion")||n.equals("vine"))return 500;
        }
        if(n.equals("cod")||n.equals("salmon")||n.equals("cooked_salmon")||n.equals("cooked_cod")||n.equals("pufferfish")||n.equals("tropical_fish"))return 0;
        Food f=item.func_219967_s();
        return f!=null&&f.func_221467_c()==meat?f.func_221466_a()*650:0;
    }
    static final class Appetite extends Goal {
        final Dino d;final int maximum;
        int water,energy,digesting,ticks,cooldown;
        Bin bin;ItemEntity food;
        Appetite(Dino d){
            this.d=d;maximum=(int)(d.k.hp/15*24000);energy=maximum;water=maximum;
            func_220684_a(EnumSet.of(Flag.MOVE,Flag.LOOK));
        }
        void read(CompoundNBT n){
            water=n.func_74764_b("Water")?Math.max(0,Math.min(maximum,n.func_74762_e("Water"))):maximum;
            energy=n.func_74764_b("Energy")?Math.min(maximum,Math.max(0,n.func_74762_e("Energy"))):maximum;
            digesting=Math.min(3000,Math.max(0,n.func_74762_e("DigestingFood")));
        }
        void write(CompoundNBT n){n.func_74768_a("Water",water);n.func_74768_a("Energy",energy);n.func_74768_a("DigestingFood",digesting);}
        String status(){return " · 能量 "+energy+"/"+maximum+" · 水分 "+water+"/"+maximum;}
        void tick(){
            if(d.field_70170_p.field_72995_K||!d.func_70089_S())return;
            if(!Park.active(d.field_70170_p))return;
            if(d.func_70026_G())water=maximum;else if(water>0)water--;
            if(water<50&&d.field_70173_aa%10==0)d.func_70097_a(DamageSource.field_76366_f,5);
            if(cooldown>0)cooldown--;
            if(energy>0)--energy;
            if(energy<200&&digesting<=50&&d.field_70173_aa%10==0)d.func_70097_a(DamageSource.field_76366_f,5);
            if(digesting>0){energy=Math.min(maximum,energy+10);--digesting;}
        }
        boolean hungry(){return Park.active(d.field_70170_p)&&(energy+digesting*10<maximum*.8||energy<50)&&digesting<2500;}
        double reachSq(){double r=Math.max(2,d.func_213311_cf()*.7+1.6);return r*r;}
        void eat(int amount){
            d.life.action(Life.EAT);
            energy=Math.min(maximum,energy+amount/10);
            digesting=Math.min(3000,digesting+amount);
            d.func_70691_i(10);
            d.func_184185_a(SoundEvents.field_187537_bA,1,.85f);

        }
        @Override public boolean func_75250_a(){
            if(!hungry()||cooldown>0||d.field_70170_p.field_72995_K)return false;
            cooldown=16;bin=null;food=null;ticks=0;
            double best=Double.MAX_VALUE;
            for(ItemEntity e:d.field_70170_p.func_217357_a(ItemEntity.class,d.func_174813_aQ().func_186662_g(16))){
                double dist=d.func_70068_e(e);
                if(dist<best&&e.func_70089_S()&&value(e.func_92059_d(),d.k.carnivore)>0){food=e;best=dist;}
            }
            if(food!=null)return true;
            for(TileEntity te:d.field_70170_p.field_175730_i)if(te instanceof Bin){
                Bin b=(Bin)te;
                if(Math.abs(d.func_226277_ct_()-b.x())>16||Math.abs(d.func_226281_cx_()-b.z())>16||Math.abs(d.func_226278_cu_()-b.y())>8)continue;
                double dist=d.func_70092_e(b.x(),b.y(),b.z());
                if(dist<best&&b.ready()&&b.slot(d)>=0){bin=b;best=dist;}
            }
            return bin!=null;
        }
        @Override public boolean func_75253_b(){
            return hungry()&&ticks<220&&(food!=null?food.func_70089_S()&&value(food.func_92059_d(),d.k.carnivore)>0:
                bin!=null&&!bin.func_145837_r()&&(bin.visitor==d||bin.ready()));
        }
        @Override public void func_75251_c(){bin=null;food=null;d.func_70661_as().func_75499_g();cooldown=16;}
        @Override public void func_75246_d(){
            if(!func_75253_b())return;
            double x=food!=null?food.func_226277_ct_():bin.x(),y=food!=null?food.func_226278_cu_():bin.y(),z=food!=null?food.func_226281_cx_():bin.z();
            d.func_70671_ap().func_220679_a(x,y,z);
            if(d.func_70092_e(x,y,z)>reachSq()){
                if(ticks%12==0)d.func_70661_as().func_75492_a(x,y,z,1);
            }else{
                d.func_70661_as().func_75499_g();
                if(food!=null){
                    ItemStack s=food.func_92059_d().func_77946_l();
                    int amount=value(s,d.k.carnivore);
                    if(amount>0){
                        s.func_190918_g(1);
                        if(s.func_190926_b())food.func_70106_y();else food.func_92058_a(s);
                        eat(amount);Botany.effect(d,Specimens.id(food.func_92059_d().func_77973_b()));
                    }
                    food=null;bin=null;
                }else if(bin.ready()&&bin.slot(d)>=0)bin.begin(d);
            }
            ticks++;
        }
    }
    static final class Visual extends net.minecraft.client.renderer.tileentity.TileEntityRenderer<Bin>{
        final Client.Body model=new Client.Body("feeder");
        static void init(net.minecraftforge.eventbus.api.IEventBus bus){bus.addListener(Visual::setup);}
        static void setup(net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent e){
            net.minecraftforge.fml.client.registry.ClientRegistry.bindTileEntityRenderer(BIN.get(),Visual::new);
        }
        Visual(net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher disp){super(disp);model.func_225597_a_(null,0,0,0,0,0);}
        @Override public void func_225616_a_(Bin b,float partial,com.mojang.blaze3d.matrix.MatrixStack m,net.minecraft.client.renderer.IRenderTypeBuffer buf,int light,int overlay){
            if(!(b.func_195044_w().func_177230_c() instanceof Feeder))return;
            float t=b.func_145831_w().func_82737_E()-b.opened+partial;
            float a=(float)Math.toRadians(99.13)*Math.max(0,Math.min(20,Math.min(t,60-t)))/20;
            for(Client.Part p:model.parts){
                if(p.name.equals("lid 1"))p.bone.field_78795_f=a;
                if(p.name.equals("lid 2"))p.bone.field_78795_f=-a;
            }
            m.func_227860_a_();m.func_227861_a_(.5,.5,.5);
            Direction facing=b.face();
            if(facing==Direction.DOWN)m.func_227863_a_(Vector3f.field_229183_f_.func_229187_a_(180));
            if(facing.func_176740_k()!=Direction.Axis.Y){
                m.func_227863_a_(Vector3f.field_229181_d_.func_229187_a_(-90*facing.func_176736_b()));
                m.func_227863_a_(Vector3f.field_229179_b_.func_229187_a_(90));
            }
            m.func_227861_a_(0,1,0);m.func_227862_a_(1,-1,1);
            model.func_225598_a_(m,buf.getBuffer(net.minecraft.client.renderer.RenderType.func_228644_e_(new ResourceLocation(ID,"textures/lab/feeder.png"))),light,overlay,1,1,1,1);
            m.func_227865_b_();
        }
    }
}

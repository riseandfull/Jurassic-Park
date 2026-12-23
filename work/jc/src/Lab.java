package local.jurassic;
import java.util.*;
import net.minecraft.block.*;
import net.minecraft.block.material.Material;
import net.minecraft.entity.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SUpdateTileEntityPacket;
import net.minecraft.tileentity.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.math.shapes.*;
import net.minecraft.util.text.*;
import net.minecraft.world.*;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.*;
import static local.jurassic.Jurassic.*;

final class Lab {
    static final DeferredRegister<TileEntityType<?>> TILES=DeferredRegister.create(ForgeRegistries.TILE_ENTITIES,ID);
    static final RegistryObject<TileEntityType<Device>> DEVICE=TILES.register("lab_device",()->TileEntityType.Builder.<Device>func_223042_a(Device::new,Arrays.stream(MACHINES).map(n->blocks.get(n).get()).toArray(Block[]::new)).func_206865_a(null));
    static final int[] TICKS={200,2000,2000,1000,200,200,8000,1000,200};
    static final String[] FLORA={"ajuginucula_smithii","small_royal_fern","calamites_sapling","small_chain_fern","small_cycad","ginkgo_sapling","bennettitalean_cycadeoidea","cry_pansy","scaly_tree_fern","cycad_zamites","dicksonia","wild_onion","dicroidium_zuberi","dictyophyllum","west_indian_lilac","serenna_veriformans","ladinia_simplex","orontium_mackii","raphaelia","umaltolepis","encephalartos"};
    static final String[] EXTRA={"calamites_log","ginkgo_log","calamites_log_petrified","ginkgo_log_petrified","ginkgo_leaves","calamites_leaves","reinforced_stone","reinforced_bricks","moss","peat","nest_fossil","clear_glass","encased_fossil","encased_nest_fossil"};
    static void init(net.minecraftforge.eventbus.api.IEventBus bus){
        TILES.register(bus);LabMenu.init(bus);
        for(String id:FLORA)Botany.plant(id);
        for(String id:EXTRA)block(id,()->{
            if(id.equals("nest_fossil"))return Excavation.deposit(false);
            if(id.startsWith("encased_"))return Excavation.deposit(true);
            if(id.equals("moss"))return new Botany.Moss();
            if(id.equals("peat"))return new Botany.Peat();
            if(id.equals("clear_glass"))return new GlassBlock(AbstractBlock.Properties.func_200945_a(Material.field_151592_s).func_226896_b_().func_200948_a(.4f,4));
            boolean leaf=id.endsWith("leaves");
            AbstractBlock.Properties p=AbstractBlock.Properties.func_200945_a(leaf?Material.field_151584_j:id.endsWith("_log")?Material.field_151575_d:Material.field_151576_e);
            if(leaf)p.func_226896_b_();
            return new Block(p.func_200948_a(leaf?.3f:2f,id.startsWith("reinforced")?45:5));
        });
        add("field_guide",Guide::new);
    }
    static class Guide extends Item{
        Guide(){super(props());}
        @Override public ActionResult<ItemStack> func_77659_a(World w,PlayerEntity p,Hand hand){
            Life.showGuide(p,null);
            return ActionResult.func_226248_a_(p.func_184586_b(hand));
        }
        @Override public ActionResultType func_111207_a(ItemStack stack,PlayerEntity p,LivingEntity e,Hand h){
            if(!(e instanceof Dino))return ActionResultType.PASS;
            Life.showGuide(p,(Dino)e);
            return ActionResultType.SUCCESS;
        }
    }
    static final class Paleo extends BushBlock implements IGrowable {
        final String id;
        Paleo(String id){super(AbstractBlock.Properties.func_200945_a(Material.field_151585_k).func_200944_c().func_200942_a().func_200946_b());this.id=id;}
        @Override public VoxelShape func_220053_a(BlockState s,IBlockReader w,BlockPos pos,ISelectionContext c){return Block.func_208617_a(2,0,2,14,14,14);}
        @Override public void func_225542_b_(BlockState s,ServerWorld w,BlockPos pos,Random r){
            if(!id.endsWith("_sapling")){Botany.spread(this,w,pos,r);return;}
            if(r.nextInt(8)==0&&w.func_201696_r(pos.func_177984_a())>=9)func_225535_a_(w,r,pos,s);
        }
        @Override protected boolean func_200014_a_(BlockState s,IBlockReader w,BlockPos p){return super.func_200014_a_(s,w,p)||s.func_177230_c()==blocks.get("peat").get();}
        @Override public boolean func_176473_a(IBlockReader w,BlockPos pos,BlockState s,boolean client){return id.endsWith("_sapling");}
        @Override public boolean func_180670_a(World w,Random r,BlockPos pos,BlockState s){return true;}
        @Override public void func_225535_a_(ServerWorld w,Random r,BlockPos pos,BlockState s){
            if(!id.endsWith("_sapling")||pos.func_177956_o()>247||!w.isAreaLoaded(pos,3))return;
            String prefix=id.split("_")[0];int height=4+r.nextInt(3);
            Map<BlockPos,BlockState> changes=new LinkedHashMap<>();
            for(int y=height-2;y<=height;y++)for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++)
                if(x*x+z*z<=(y==height?2:5))changes.put(pos.func_177982_a(x,y,z),blocks.get(prefix+"_leaves").get().func_176223_P());
            for(int y=0;y<height;y++)changes.put(pos.func_177981_b(y),blocks.get(prefix+"_log").get().func_176223_P());
            for(BlockPos p:changes.keySet())if(!p.equals(pos)&&!w.func_175623_d(p))return;
            changes.forEach((p,st)->w.func_180501_a(p,st,3));
        }
    }
    public static final class Device extends Bench {
        ItemStack sample=ItemStack.field_190927_a;
        long finish;
        int facing,water;
        ItemStack other=ItemStack.field_190927_a;
        Device(){super();}
        void reset(){clearWork(0);sample=ItemStack.field_190927_a;other=ItemStack.field_190927_a;finish=0;auto=false;}
        ItemStack result(int step){
            return Specimens.finish(sample,other,step,field_145850_b.field_73012_v,heat[0]);
        }
        @Override public CompoundNBT func_189515_b(CompoundNBT n){
            super.func_189515_b(n);n.func_74768_a("Water",water);
            if(!other.func_190926_b())n.func_218657_a("Second",other.func_77955_b(new CompoundNBT()));n.func_74772_a("Finish",finish);n.func_74768_a("Facing",facing);
            if(!sample.func_190926_b())n.func_218657_a("Sample",sample.func_77955_b(new CompoundNBT()));
            return n;
        }
        @Override public void func_230337_a_(BlockState s,CompoundNBT n){
            super.func_230337_a_(s,n);water=n.func_74762_e("Water");
            other=ItemStack.func_199557_a(n.func_74775_l("Second"));finish=n.func_74763_f("Finish");facing=n.func_74762_e("Facing");
            sample=ItemStack.func_199557_a(n.func_74775_l("Sample"));
        }
        void sync(){func_70296_d();field_145850_b.func_184138_a(field_174879_c,func_195044_w(),func_195044_w(),3);}
        @Override public CompoundNBT func_189517_E_(){return func_189515_b(new CompoundNBT());}
        @Override public SUpdateTileEntityPacket func_189518_D_(){return new SUpdateTileEntityPacket(field_174879_c,0,func_189517_E_());}
        @Override public void onDataPacket(NetworkManager nm,SUpdateTileEntityPacket pkt){func_230337_a_(func_195044_w(),pkt.func_148857_g());}
    }
    static Item process(Item input,int step,Random random){
        return Specimens.process(input,step,random);
    }
    static class Machine extends HorizontalBlock {
        @Override protected void func_206840_a(net.minecraft.state.StateContainer.Builder<Block,BlockState> b){b.func_206894_a(field_185512_D);}
        @Override public BlockState func_196258_a(BlockItemUseContext c){return func_176223_P().func_206870_a(field_185512_D,c.func_195992_f().func_176734_d());}
        final int step;
        Machine(int i){super(AbstractBlock.Properties.func_200945_a(Material.field_151573_f).func_226896_b_().func_200948_a(3,6));step=i;}
        @Override public boolean hasTileEntity(BlockState s){return true;}
        @Override public TileEntity createTileEntity(BlockState s,IBlockReader w){return new Device();}
        @Override public BlockRenderType func_149645_b(BlockState s){return step==0||step==8?BlockRenderType.MODEL:BlockRenderType.ENTITYBLOCK_ANIMATED;}
        @Override public void func_180633_a(World w,BlockPos pos,BlockState s,LivingEntity e,ItemStack stack){
            TileEntity t=w.func_175625_s(pos);
            if(t instanceof Device&&!w.field_72995_K){
                Device d=(Device)t;
                if(e!=null)d.facing=e.func_174811_aO().func_176736_b();
                if(stack.func_82837_s())d.customName=stack.func_200301_q().getString();
                d.sync();
            }
        }
        @Override public void func_196243_a(BlockState s,World w,BlockPos pos,BlockState replacement,boolean moving){
            if(!w.field_72995_K&&s.func_177230_c()!=replacement.func_177230_c()){
                TileEntity t=w.func_175625_s(pos);
                if(t instanceof Device)net.minecraft.inventory.InventoryHelper.func_180175_a(w,pos,(Device)t);
                if(t instanceof Device&&!((Device)t).sample.func_190926_b())Block.func_180635_a(w,pos,((Device)t).sample);
                if(t instanceof Device)for(ItemStack stack:((Device)t).costs)if(!stack.func_190926_b())Block.func_180635_a(w,pos,stack);
                if(t instanceof Device)for(ItemStack stack:((Device)t).parallel)if(!stack.func_190926_b())Block.func_180635_a(w,pos,stack);
                if(t instanceof Device&&!((Device)t).other.func_190926_b())Block.func_180635_a(w,pos,((Device)t).other);
            }
            super.func_196243_a(s,w,pos,replacement,moving);
        }
        @Override public ActionResultType func_225533_a_(BlockState s,World w,BlockPos pos,PlayerEntity p,Hand hand,BlockRayTraceResult hit){
            if(w.field_72995_K)return ActionResultType.SUCCESS;
            TileEntity t=w.func_175625_s(pos);if(!(t instanceof Device))return ActionResultType.FAIL;
            Device d=(Device)t;ItemStack input=p.func_184586_b(hand);
            if(input.func_190926_b()&&(p.func_225608_bj_()||d.sample.func_190926_b()||d.auto)){d.open(p);return ActionResultType.CONSUME;}
            if(d.auto||d.busy()){Genetics.tip(p,"自动处理 · 剩余 "+Math.max(0,(d.finish-w.func_82737_E()+19)/20)+" 秒，潜行空手打开容器");return ActionResultType.CONSUME;}
            if(Genetics.prepare(d,p,input,step,w,hand))return ActionResultType.CONSUME;
            if(d.sample.func_190926_b()){
                if(process(input.func_77973_b(),step,w.field_73012_v)==null){
                    p.func_146105_b(new TranslationTextComponent("tip.jurassicraft."+MACHINES[step]),true);
                    return ActionResultType.CONSUME;
                }
                if(!Genetics.cost(d,p,step,input))return ActionResultType.CONSUME;
                d.sample=input.func_77946_l();d.sample.func_190920_e(1);
                if(!p.field_71075_bZ.field_75098_d)input.func_190918_g(1);
                if(step==7){
                    d.finish=0;d.sync();Genetics.tip(p,"请放入同种的第二张光盘，空手可取回");return ActionResultType.CONSUME;
                }
                if(step==8)d.water--;
                d.finish=w.func_82737_E()+TICKS[step];d.sync();
            }
            long left=d.finish-w.func_82737_E();
            if(left>0){
                p.func_146105_b(new StringTextComponent("处理中 · 剩余 "+(left+19)/20+" 秒"),true);
            }else{
                ItemStack output=d.result(step);
                ItemStack original=d.sample;
                d.reset();d.sync();
                if(input.func_190926_b())p.func_184611_a(hand,output);
                else if(!p.field_71071_by.func_70441_a(output))p.func_71019_a(output,false);
                if(step==3&&!p.field_71075_bZ.field_75098_d)Genetics.give(p,original);
            }
            return ActionResultType.CONSUME;
        }
    }
}

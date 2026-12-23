package jurassic.field;

import net.minecraft.block.*;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityClassification;
import net.minecraft.entity.EntityType;
import net.minecraft.network.IPacket;
import net.minecraft.state.IntegerProperty;
import net.minecraft.state.Property;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.fml.network.NetworkHooks;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.*;
import net.minecraft.entity.projectile.*;
import net.minecraft.item.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.text.*;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.*;
import java.util.List;

/** 参照 JorVa 的收割镰刀、ToroCraft 的火把箭和 Portablejim 的连锁采矿重写，供本整合包使用。 */
@Mod(FieldTools.ID)
public final class FieldTools {
    public static final String ID="jurassic_field";
    static final String FLAG=ID+":torch_arrow";
    private static final DeferredRegister<Item> ITEMS=DeferredRegister.create(ForgeRegistries.ITEMS,ID);
    private static final DeferredRegister<EntityType<?>> ENTITIES=DeferredRegister.create(ForgeRegistries.ENTITIES,ID);
    static final RegistryObject<EntityType<Flare>> TYPE=ENTITIES.register("torch_arrow",()->EntityType.Builder
        .<Flare>func_220322_a(Flare::new,EntityClassification.MISC).func_220321_a(.5f,.5f)
        .setTrackingRange(8).setUpdateInterval(2).func_206830_a(ID+":torch_arrow"));
    static final RegistryObject<Item> TORCH=ITEMS.register("torch_arrow",TorchArrow::new);

    public FieldTools() {
        ITEMS.register("harvest_scythe",Scythe::new);
        ENTITIES.register(FMLJavaModLoadingContext.get().getModEventBus());
        ITEMS.register(FMLJavaModLoadingContext.get().getModEventBus());
        MinecraftForge.EVENT_BUS.register(this);
        Veins.init();
        net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,()->VeinScreen::activate);
    }

    static final class Scythe extends Item {
        Scythe(){ super(new Properties().func_200918_c(1000).func_200916_a(ItemGroup.field_78040_i)); }
        @Override public void func_77624_a(ItemStack stack,World world,List<ITextComponent> tip,ITooltipFlag detail){
            tip.add(new TranslationTextComponent("jurassic_field.scythe.tip"));
            tip.add(new TranslationTextComponent("jurassic_field.scythe.other"));
        }
        // 重置作物年龄，不改朝向等额外属性。跳过没有生长阶段的装饰植物和树苗。
        static BlockState replant(BlockState state,World w,BlockPos pos){
            Block b=state.func_177230_c();
            if(b instanceof CropsBlock){
                CropsBlock crop=(CropsBlock)b;
                if(!crop.func_185525_y(state))return null;
            }else if(!(b instanceof NetherWartBlock)){
                if(!(b instanceof IGrowable)||((IGrowable)b).func_176473_a(w,pos,state,w.field_72995_K))return null;
                if(!(b instanceof BushBlock||b instanceof CocoaBlock||b instanceof StemBlock))return null;
            }
            for(Property<?> prop:state.func_235904_r_()){
                if(!(prop instanceof IntegerProperty)||!prop.func_177701_a().equals("age"))continue;
                IntegerProperty age=(IntegerProperty)prop;
                int max=java.util.Collections.max(age.func_177700_c());
                if(state.func_177229_b(age)!=max||!age.func_177700_c().contains(0))return null;
                return state.func_206870_a(age,0);
            }
            return b instanceof CropsBlock?((CropsBlock)b).func_185528_e(0):null;
        }
        @Override public ActionResultType func_195939_a(ItemUseContext ctx) {
            World w=ctx.func_195991_k();
            PlayerEntity p=ctx.func_195999_j();
            if(p==null || p.func_175149_v()) return ActionResultType.PASS;
            ItemStack tool=ctx.func_195996_i();
            boolean any=false;
            for(int x=-1;x<=1;x++) for(int z=-1;z<=1;z++){
                BlockPos pos=ctx.func_195995_a().func_177982_a(x,0,z);
                if(!w.func_175667_e(pos)) continue;
                BlockState state=w.func_180495_p(pos);
                BlockState next=replant(state,w,pos);
                if(next==null||w.func_175625_s(pos)!=null)continue;
                if(w.field_72995_K)return ActionResultType.SUCCESS;
                if(!(p instanceof ServerPlayerEntity)||!w.func_175660_a(p,pos)||!p.func_175151_a(pos,Direction.UP,tool)) continue;
                ServerPlayerEntity server=(ServerPlayerEntity)p;
                if(ForgeHooks.onBlockBreakEvent(w,server.field_71134_c.func_73081_b(),server,pos)<0)continue;
                if(w.func_180495_p(pos)!=state || !w.func_225521_a_(pos,true,p))continue;
                if(w.func_180495_p(pos).isAir(w,pos)&&next.func_196955_c(w,pos))w.func_175656_a(pos,next);
                tool.func_222118_a(1,p,player->player.func_213334_d(ctx.func_221531_n()));
                any=true;
                if(tool.func_190926_b())return ActionResultType.SUCCESS;
            }
            return any? ActionResultType.SUCCESS : ActionResultType.PASS;
        }
    }
    public static final class Flare extends AbstractArrowEntity {
        public Flare(EntityType<? extends Flare> type,World w){super(type,w);func_70239_b(0);}
        Flare(World w,LivingEntity shooter){super(TYPE.get(),shooter,w);func_70239_b(0);}
        @Override public double func_70242_d(){return 0;}
        @Override public IPacket<?> func_213297_N(){return NetworkHooks.getEntitySpawningPacket(this);}
        @Override protected ItemStack func_184550_j(){return new ItemStack(TORCH.get());}
    }

    static final class TorchArrow extends ArrowItem {
        TorchArrow(){super(new Properties().func_200916_a(ItemGroup.field_78037_j));}
        @Override public AbstractArrowEntity func_200887_a(World w,ItemStack stack,LivingEntity owner){
            return new Flare(w,owner);
        }
        @Override public boolean isInfinite(ItemStack arrow,ItemStack bow,PlayerEntity user){return false;}
        @Override public void func_77624_a(ItemStack stack,World world,List<ITextComponent> tip,ITooltipFlag detail){
            tip.add(new TranslationTextComponent("jurassic_field.torch.tip"));
        }
    }

    @SubscribeEvent(priority=EventPriority.LOWEST)
    public void onImpact(ProjectileImpactEvent.Arrow e) {
        AbstractArrowEntity a=e.getArrow();
        World w=a.field_70170_p;
        if(w.field_72995_K||a.field_70128_L||(!(a instanceof Flare)&&!a.getPersistentData().func_74767_n(FLAG)))return;
        e.setCanceled(true);
        RayTraceResult hit=e.getRayTraceResult();
        boolean placed=false;
        if(hit instanceof BlockRayTraceResult && a.func_234616_v_() instanceof ServerPlayerEntity){
            BlockRayTraceResult block=(BlockRayTraceResult)hit;
            ServerPlayerEntity owner=(ServerPlayerEntity)a.func_234616_v_();
            Direction face=block.func_216354_b();
            BlockPos at=block.func_216350_a();
            boolean grass=w.func_180495_p(at).func_185904_a()==Material.field_151582_l;
            BlockPos pos=grass?at:at.func_177972_a(face);
            if(grass)face=Direction.UP;
            if(w.func_175667_e(pos)&&w.func_175625_s(pos)==null&&(grass||w.func_180495_p(pos).isAir(w,pos))&&
               !owner.func_175149_v()&&w.func_175660_a(owner,pos)&&owner.func_175151_a(pos,face,new ItemStack(Items.field_221657_bQ))){
                BlockState torch=face==Direction.UP||face==Direction.DOWN?Blocks.field_150478_aa.func_176223_P():
                    Blocks.field_196591_bQ.func_176223_P().func_206870_a(WallTorchBlock.field_196532_a,face);
                if(torch.func_196955_c(w,pos)&&(!grass||ForgeHooks.onBlockBreakEvent(w,owner.field_71134_c.func_73081_b(),owner,pos)>=0)){
                    BlockSnapshot before=BlockSnapshot.create(w.func_234923_W_(),w,pos);
                    BlockState old=w.func_180495_p(pos);
                    if(w.func_175656_a(pos,torch)){
                        if(ForgeEventFactory.onBlockPlace(owner,before,face))before.restore(true,true);
                        else{
                            placed=true;
                            if(grass)Block.func_220054_a(old,w,pos,null,owner,ItemStack.field_190927_a);
                        }
                    }
                }
            }
        }
        if(!placed)a.func_199703_a(Items.field_221657_bQ);
        a.func_70106_y();
    }
}

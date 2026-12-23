package jurassic.local;

import java.util.*;
import net.minecraft.block.*;
import net.minecraft.entity.*;
import net.minecraft.entity.item.*;
import net.minecraft.entity.player.*;
import net.minecraft.entity.projectile.*;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.event.world.ExplosionEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.items.*;
import net.minecraftforge.items.wrapper.InvWrapper;
import static jurassic.local.Drones.*;

/** 芯片决定作用半径，核心决定偏转力和每秒灭火数。只由服务端扣电和转移物品。 */
@Mod.EventBusSubscriber(modid="drones")
public final class DronesField {
    private DronesField(){}
    static boolean active(Copter d,PlayerEntity p){
        return d.func_70089_S()&&p!=null&&p.func_70089_S()&&!p.func_175149_v()&&p.func_110124_au().equals(d.owner)
            &&p.field_70170_p==d.field_70170_p&&d.battery>0&&d.frame.power>0;
    }
    static boolean canSpend(Copter d,int amount){
        return d.battery>=amount*d.frame.efficiency()+d.frame.debt-1e-8;
    }
    // 旧版拦截爆心。1.16.5 只可取消 Start，不能在 Detonate 再扣一次。
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void shield(ExplosionEvent.Start e){
        if(e.isCanceled()||!(e.getWorld() instanceof ServerWorld))return;
        ServerWorld w=(ServerWorld)e.getWorld();
        Vector3d at=e.getExplosion().getPosition();
        BlockPos pos=new BlockPos(at);
        List<Copter> near=w.func_217357_a(Copter.class,new AxisAlignedBB(pos).func_186662_g(8));
        near.sort(Comparator.comparingDouble(d->d.func_70092_e(at.field_72450_a,at.field_72448_b,at.field_72449_c)));
        for(Copter d:near){
            if(!d.has("deexplosion")||d.owner==null||!active(d,w.func_217371_b(d.owner))||!canSpend(d,20)
              ||!d.func_174813_aQ().func_186662_g(2*d.level).func_72318_a(at))continue;
            e.setCanceled(true);
            d.frame.spend(20*d.frame.efficiency());
            w.func_184133_a(null,pos,SoundEvents.field_187646_bt,SoundCategory.PLAYERS,2.5f,1f);
            return;
        }
    }
    static void protect(Copter d,ServerWorld w,PlayerEntity p,boolean second){
        if(!active(d,p))return;
        int range=d.level*2;
        if(d.has("deflect")&&canSpend(d,5)){
            Vector3d mid=p.func_174813_aQ().func_189972_c();
            for(ProjectileEntity shot:w.func_217357_a(ProjectileEntity.class,d.func_174813_aQ().func_186662_g(range))){
                if(!canSpend(d,5))break;
                if(!shot.func_70089_S()||shot.func_234616_v_()==p||shot.func_234616_v_()==d||shot.func_213322_ci().func_72433_c()<1e-5)continue;
                Vector3d delta=shot.func_174813_aQ().func_189972_c().func_178788_d(mid);
                // 已离开受保护区域方向的弹体不再加速，也不重复耗电。
                if(delta.func_72430_b(shot.func_213322_ci())>=0)continue;
                double dist=Math.max(.5,Math.sqrt(shot.func_70068_e(d)));
                Vector3d push=delta.func_72432_b().func_186678_a(.5*d.frame.core/Math.pow(dist,1.4));
                shot.func_70024_g(push.field_72450_a,push.field_72448_b,push.field_72449_c);
                shot.field_70133_I=true;
                d.frame.spend(5*d.frame.efficiency());
            }
        }
        if(!second||!d.has("deflame"))return;
        d.func_70066_B();
        BlockPos center=d.func_233580_cy_();
        int left=d.frame.core*4;
        // 从内到外逐层处理，复用旧版范围。禁止加载区块或绕过保护。
        for(int r=0;r<range;r++)for(int x=-r;x<=r;x++)for(int y=-r;y<=r;y++)for(int z=-r;z<=r;z++){
            if(!canSpend(d,5)||left==0)return;
            if(Math.max(Math.max(Math.abs(x),Math.abs(y)),Math.abs(z))!=r)continue;
            BlockPos q=center.func_177982_a(x,y,z);
            if(!w.func_175667_e(q))continue;
            BlockState state=w.func_180495_p(q);
            if(state.func_177230_c()!=Blocks.field_150480_ab&&state.func_177230_c()!=Blocks.field_235335_bO_)continue;
            if(!w.func_175723_af().func_177746_a(q)||!w.func_175660_a(p,q)||
               MinecraftForge.EVENT_BUS.post(new BlockEvent.BreakEvent(w,q,state,p))||w.func_180495_p(q)!=state)continue;
            if(w.func_217377_a(q,false)){
                w.func_217379_c(1009,q,0);left--;d.frame.spend(5*d.frame.efficiency());
            }
        }
    }
    static void pull(Copter d,Entity e){
        Vector3d v=d.func_213303_ch().func_178788_d(e.func_213303_ch()).func_72432_b().func_186678_a(.03*d.level);
        e.func_70024_g(v.field_72450_a,v.field_72448_b,v.field_72449_c);
    }
    static boolean space(Copter d,ItemStack s){
        for(int i=9;i<d.frame.end();i++){
            ItemStack cur=d.slots.func_70301_a(i);
            if(cur.func_190926_b()||ItemHandlerHelper.canItemStacksStack(cur,s)&&cur.func_190916_E()<cur.func_77976_d())return true;
        }
        return false;
    }
    static void collect(Copter d,ServerWorld w,PlayerEntity p){
        if(!active(d,p))return;
        double x=d.func_226277_ct_(),y=d.func_226278_cu_()-.5*d.level,z=d.func_226281_cx_();
        AxisAlignedBB area=new AxisAlignedBB(x,y,z,x,y+.25,z).func_186662_g(2*d.level);
        if(d.has("xp"))for(ExperienceOrbEntity orb:w.func_217357_a(ExperienceOrbEntity.class,area)){
            int n=orb.func_70526_d();
            if(!orb.func_70089_S()||n<=0||n>Integer.MAX_VALUE-d.frame.storedXp)continue;
            if(orb.field_70532_c!=0||orb.func_70068_e(d)>1){pull(d,orb);continue;}
            d.frame.storedXp+=n;orb.func_70106_y();
        }
        if(!d.has("inventory"))return;
        if(d.has("collect"))for(ItemEntity e:w.func_217357_a(ItemEntity.class,area)){
            if(!e.func_70089_S()||e.func_200215_l()!=null&&!p.func_110124_au().equals(e.func_200215_l()))continue;
            ItemStack original=e.func_92059_d();
            if(original.func_190926_b()||!space(d,original))continue;
            if(e.func_174874_s()||e.func_70068_e(d)>1){pull(d,e);continue;}
            ItemStack s=original.func_77946_l();
            for(int pass=0;pass<=1;pass++)for(int i=9;i<d.frame.end()&&!s.func_190926_b();i++){
                ItemStack cur=d.slots.func_70301_a(i);
                if(pass==0&&ItemHandlerHelper.canItemStacksStack(cur,s)){
                    int n=Math.min(s.func_190916_E(),cur.func_77976_d()-cur.func_190916_E());
                    if(n>0){cur.func_190917_f(n);s.func_190918_g(n);}
                }else if(pass==1&&cur.func_190926_b())d.slots.func_70299_a(i,s.func_77979_a(s.func_77976_d()));
            }
            if(s.func_190926_b())e.func_70106_y();
            else if(s.func_190916_E()!=original.func_190916_E())e.func_92058_a(s);
        }
        if(d.has("deposit")){
            BlockPos under=d.func_233580_cy_().func_177977_b();
            if(!unload(d,w,p,under)&&!under.equals(d.base.func_177977_b())&&d.func_70092_e(d.base.func_177958_n()+.5,d.base.func_177956_o()+.5,d.base.func_177952_p()+.5)<4)
                unload(d,w,p,d.base.func_177977_b());
        }
    }
    static boolean unload(Copter d,ServerWorld w,PlayerEntity p,BlockPos q){
        if(!w.func_175667_e(q)||!w.func_175723_af().func_177746_a(q)||!w.func_175660_a(p,q))return false;
        TileEntity te=w.func_175625_s(q);
        if(te==null)return false;
        // 原版末影箱对应当前机主的私人物品栏，其他箱子遵从顶部的 Forge 物品接口。
        IItemHandler out=te instanceof EnderChestTileEntity?new InvWrapper(p.func_71005_bN()):
            te.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY,Direction.UP).orElse(null);
        if(out==null)return false;
        for(int i=9;i<d.frame.end();i++){
            ItemStack s=d.slots.func_70301_a(i);
            if(!s.func_190926_b())d.slots.func_70299_a(i,ItemHandlerHelper.insertItemStacked(out,s.func_77946_l(),false));
        }
        return true;
    }
}


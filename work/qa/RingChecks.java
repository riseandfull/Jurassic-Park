package local.test;
import java.util.UUID;
import com.mojang.authlib.GameProfile;
import lazy.baubles.api.*;
import lazy.baubles.api.bauble.*;
import lazy.baubles.api.cap.*;
import net.minecraft.entity.item.ExperienceOrbEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.potion.*;
import net.minecraft.util.*;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import static local.test.Checks.*;
final class RingChecks {
    static long actual(ItemStack s,PlayerEntity p)throws Exception{return (Long)call(s.func_77973_b(),"actual",p);}
    static int stored(ItemStack s){return s.func_77942_o()?s.func_77978_p().func_74762_e("experience"):0;}
    static void run(ServerWorld w,PlayerEntity p){
        test("RING_RECIPES",()->{
            for(String id:new String[]{"xpr2","xpr5","xpr12","bottles"}){
                java.util.Optional<? extends net.minecraft.item.crafting.IRecipe<?>> rule=w.func_199532_z().func_215367_a(new ResourceLocation("xprings:"+id));
                ok(rule.isPresent()!=id.equals("xpr2"),"合成开关 "+id);
                if(id.equals("bottles"))ok(rule.get().func_77571_b().func_190916_E()==2,"分解数量");
            }
        });
        test("RING_XP",()->xp(w,p));
        test("RING_BAUBLES",()->miner(p));
    }
    static void xp(ServerWorld w,PlayerEntity host)throws Exception{
        double x=(host.func_233580_cy_().func_177958_n()&~15)+2.5,z=(host.func_233580_cy_().func_177952_p()&~15)+7.5;
        FakePlayer player=new FakePlayer(w,new GameProfile(UUID.randomUUID(),"QA-Ring-A"));
        FakePlayer other=new FakePlayer(w,new GameProfile(UUID.randomUUID(),"QA-Ring-B"));
        player.func_70012_b(x,235,z,0,0);other.func_70012_b(x+1,235,z,0,0);
        Hand hand=Hand.MAIN_HAND;
        ItemStack s=stack("xprings:xpr5");player.func_184611_a(hand,s);
        player.func_195068_e(1300);
        player.func_226284_e_(true);
        PlayerInteractEvent.RightClickItem event=new PlayerInteractEvent.RightClickItem(player,hand);
        MinecraftForge.EVENT_BUS.post(event);
        ok(event.isCanceled()&&stored(s)==1300&&actual(s,player)==0,"经验完整存入");
        MinecraftForge.EVENT_BUS.post(new PlayerInteractEvent.EntityInteract(player,hand,other));
        ok(stored(s)==0&&actual(s,other)==1300,"向其他玩家赠与");
        player.func_70681_au().setSeed(0);
        MinecraftForge.EVENT_BUS.post(new PlayerInteractEvent.EntityInteract(player,hand,other));
        ok(stored(s)==1300&&actual(s,other)==0,"五分之一概率取回");
        MinecraftForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickItem(player,hand));
        ok(stored(s)==0&&actual(s,player)==1300,"取回个人经验");
        player.func_226284_e_(false);
        ExperienceOrbEntity near=new ExperienceOrbEntity(w,x+3.2,235,z,19);
        ExperienceOrbEntity far=new ExperienceOrbEntity(w,x+6.5,235,z,25);
        try{
            ok(w.func_217376_c(near)&&w.func_217376_c(far),"生成经验球");
            MinecraftForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickItem(player,hand));
            ok(stored(s)==19&&!near.func_70089_S()&&far.func_70089_S(),"不同半径");
            ((IBauble)s.func_77973_b()).onEquipped(player,s);
            ItemStack big=stack("xprings:xpr12");((IBauble)big.func_77973_b()).onWornTick(player,big);
            ok(!far.func_70089_S()&&actual(s,player)==1344&&stored(s)==0,"佩戴拾取一次");
        }finally{near.func_70106_y();far.func_70106_y();}
    }
    static void miner(PlayerEntity p)throws Exception{
        IBaublesItemHandler handler=BaublesAPI.getBaublesHandler(p).orElseThrow(IllegalStateException::new);
        int slot=BaublesAPI.getEmptySlotForBaubleType(p,BaubleType.RING);
        ok(slot>=0,"戒指槽");
        ItemStack held=p.func_184614_ca(),s=stack("xprings:miners_ring");
        int ticks=p.field_70173_aa;
        boolean creative=p.field_71075_bZ.field_75098_d;
        EffectInstance haste=p.func_70660_b(Effects.field_76422_e);
        try{
            p.func_195063_d(Effects.field_76422_e);
            p.field_71075_bZ.field_75098_d=false;
            p.func_184611_a(Hand.MAIN_HAND,s);
            MinecraftForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickItem(p,Hand.MAIN_HAND));
            ok(handler.getStackInSlot(slot).func_77973_b()==item("xprings:miners_ring")&&p.func_184614_ca().func_190926_b(),"右键实装不复制");
            p.field_70173_aa=38;handler.tick();
            ok(!p.func_70644_a(Effects.field_76422_e),"未到周期");
            p.field_70173_aa=39;handler.tick();
            EffectInstance e=p.func_70660_b(Effects.field_76422_e);
            ok(e!=null&&e.func_76458_c()==0&&e.func_76459_b()==40,"饰品栏触发急迫一");
        }finally{
            p.field_70173_aa=ticks;
            handler.setStackInSlot(slot,ItemStack.field_190927_a);
            p.field_71075_bZ.field_75098_d=creative;
            p.func_184611_a(Hand.MAIN_HAND,held);
            p.func_195063_d(Effects.field_76422_e);
            if(haste!=null)p.func_195064_c(haste);
        }
    }
}

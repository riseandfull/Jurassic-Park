package jurassic.mfs;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import mcinterface1165.WrapperPlayer;
import minecrafttransportsimulator.baseclasses.EntityInteractResult;
import minecrafttransportsimulator.baseclasses.Point3D;
import minecrafttransportsimulator.entities.instances.AEntityVehicleE_Powered.FuelTankResult;
import minecrafttransportsimulator.entities.instances.APart;
import minecrafttransportsimulator.entities.instances.EntityVehicleF_Physics;
import minecrafttransportsimulator.jsondefs.JSONText;
import minecrafttransportsimulator.mcinterface.InterfaceManager;
import minecrafttransportsimulator.packets.instances.PacketEntityTextChange;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.Hand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.*;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.network.NetworkDirection;
import net.minecraftforge.fml.network.NetworkEvent;
import net.minecraftforge.fml.network.NetworkRegistry;
import net.minecraftforge.fml.network.simple.SimpleChannel;

/** 旧机型的手持加注和机身文字。目标必须经过两端的 MTS 碰撞盒检测。 */
public final class Service {
    private static final SimpleChannel CHANNEL=NetworkRegistry.newSimpleChannel(
        new ResourceLocation(ClassicFlight.ID,"service"),()->"1","1"::equals,"1"::equals);
    static void register(){
        CHANNEL.registerMessage(0,Request.class,Request::write,Request::read,Service::handle,Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }
    static final class Request {
        final UUID id;
        final Hand hand;
        Request(UUID id,Hand hand){this.id=id;this.hand=hand;}
        void write(PacketBuffer b){
            b.writeLong(id.getMostSignificantBits());
            b.writeLong(id.getLeastSignificantBits());
            b.writeBoolean(hand==Hand.OFF_HAND);
        }
        static Request read(PacketBuffer b){
            return new Request(new UUID(b.readLong(),b.readLong()),b.readBoolean()?Hand.OFF_HAND:Hand.MAIN_HAND);
        }
    }
    private static void handle(Request request,Supplier<NetworkEvent.Context> ctx){
        NetworkEvent.Context context=ctx.get();
        context.enqueueWork(()->{
            ServerPlayerEntity p=context.getSender();
            if(p!=null&&!apply(p,request.id,request.hand))
                p.func_146105_b(new StringTextComponent("请靠近并瞄准已解锁的飞机，检查命名牌、机主权限或油箱余量。"),true);
        });
        context.setPacketHandled(true);
    }
    static boolean supported(ItemStack stack){
        return !stack.func_190926_b()&&(stack.func_77973_b()==Items.field_151129_at||
            stack.func_77973_b()==Items.field_151057_cb&&stack.func_82837_s());
    }
    static EntityVehicleF_Physics target(PlayerEntity p){
        WrapperPlayer pilot=WrapperPlayer.getWrapperFor(p);
        Point3D eye=pilot.getEyePosition(),end=pilot.getLineOfSight(3.5).add(eye);
        EntityInteractResult hit=pilot.getWorld().getMultipartEntityIntersect(eye,end);
        if(hit==null)return null;
        EntityVehicleF_Physics plane=hit.entity instanceof EntityVehicleF_Physics?(EntityVehicleF_Physics)hit.entity:
            hit.entity instanceof APart?((APart)hit.entity).vehicleOn:null;
        if(plane==null||!plane.isValid||!"mtsofficialpack".equals(plane.definition.packID)||
           !("mc172".equals(plane.definition.systemName)||"pzlp11".equals(plane.definition.systemName)))return null;
        Point3D pt=hit.position;
        Vector3d start=new Vector3d(eye.x,eye.y,eye.z),finish=new Vector3d(pt.x,pt.y,pt.z);
        if(p.field_70170_p.func_217299_a(new RayTraceContext(start,finish,RayTraceContext.BlockMode.COLLIDER,
            RayTraceContext.FluidMode.NONE,p)).func_216346_c()!=RayTraceResult.Type.MISS)return null;
        if(p instanceof ServerPlayerEntity&&!p.field_70170_p.func_175660_a(p,new BlockPos(finish)))return null;
        return plane;
    }
    static boolean apply(ServerPlayerEntity p,UUID expected,Hand hand){
        if(!p.func_70089_S()||p.func_175149_v()||!supported(p.func_184586_b(hand)))return false;
        EntityVehicleF_Physics plane=target(p);
        return plane!=null&&expected.equals(plane.uniqueUUID)&&operate(p,plane,hand);
    }
    static boolean operate(ServerPlayerEntity p,EntityVehicleF_Physics plane,Hand hand){
        // 已绑定的钥匙只向真正的主人返回 UUID。未绑定时不调用 bindKey，避免把公共飞机占为己有。
        if(plane.lockedVar.isActive||(plane.keyUUID!=null&&!plane.keyUUID.equals(plane.bindKey(WrapperPlayer.getWrapperFor(p)))))return false;
        ItemStack held=p.func_184586_b(hand);
        if(!supported(held))return false;
        if(held.func_77973_b()==Items.field_151057_cb){
            String name=held.func_200301_q().getString().trim();
            if(name.isEmpty())return false;
            if(name.codePointCount(0,name.length())>12)name=name.substring(0,name.offsetByCodePoints(0,12));
            for(JSONText field:plane.text.keySet())if("Callsign".equals(field.fieldName)){
                if(name.equals(plane.text.get(field)))return true;
                plane.updateText("Callsign",name);
                InterfaceManager.packetInterface.sendToAllClients(new PacketEntityTextChange(plane,"Callsign",name));
                return true;
            }
            return false;
        }
        if(plane.checkFuelTankCompatibility("lava")!=FuelTankResult.VALID||
           plane.fuelTank.fill("lava","minecraft",1000d,false)!=1000d)return false;
        if(plane.fuelTank.fill("lava","minecraft",1000d,true)!=1000d)return false;
        if(!p.func_184812_l_()){
            held.func_190918_g(1);
            ItemStack bucket=new ItemStack(Items.field_151133_ar);
            if(held.func_190926_b())p.func_184611_a(hand,bucket);
            else if(!p.field_71071_by.func_70441_a(bucket))p.func_71019_a(bucket,false);
        }
        p.func_146105_b(new StringTextComponent("已向飞机加注 1,000 mB 熔岩。"),true);
        return true;
    }

    @Mod.EventBusSubscriber(modid=ClassicFlight.ID,value=Dist.CLIENT)
    public static final class Client {
        @SubscribeEvent(priority=EventPriority.HIGH)
        public static void click(InputEvent.ClickInputEvent event){
            if(!event.isUseItem())return;
            PlayerEntity p=Minecraft.func_71410_x().field_71439_g;
            if(p==null||p.func_175149_v())return;
            Hand hand=event.getHand();
            if(hand==Hand.MAIN_HAND&&p.func_184614_ca().func_190926_b())hand=Hand.OFF_HAND;
            if(!supported(p.func_184586_b(hand)))return;
            EntityVehicleF_Physics plane=target(p);
            if(plane==null)return;
            event.setCanceled(true);
            event.setSwingHand(false);
            CHANNEL.sendToServer(new Request(plane.uniqueUUID,hand));
        }
    }
}

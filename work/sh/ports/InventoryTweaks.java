package jurassic.ports;

import java.util.*;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.inventory.ContainerScreen;
import net.minecraft.client.gui.screen.inventory.InventoryScreen;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.container.*;
import net.minecraft.item.*;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.Hand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvents;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.network.*;
import net.minecraftforge.fml.network.simple.SimpleChannel;
import net.minecraftforge.items.ItemHandlerHelper;
import com.mojang.blaze3d.matrix.MatrixStack;

// 从服务器的当前容器读取物品，客户端只指定动作、槽位、排序方式和规则组。
@Mod("inventorytweaks")
@Mod.EventBusSubscriber(modid="inventorytweaks")
public final class InventoryTweaks {
    static final SimpleChannel CHANNEL=NetworkRegistry.newSimpleChannel(new ResourceLocation("inventorytweaks","order"),()->"2","2"::equals,"2"::equals);
    static final Map<PlayerEntity,Integer> selections=new WeakHashMap<>();
    static final Map<PlayerEntity,Long> lastOrder=new WeakHashMap<>();
    public InventoryTweaks(){
        CHANNEL.registerMessage(0,Order.class,Order::write,Order::new,Order::receive,Optional.of(NetworkDirection.PLAY_TO_SERVER));
        net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus().addListener(this::init);
        net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->InventoryTweaksView::activate);
    }
    void init(net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent event){event.enqueueWork(()->{InventoryTweaksRules.load();});}
    static boolean sort(IInventory box,int start,int count,int mode){
        if(count<1||start<0||start+count>box.func_70302_i_())return false;
        InventoryTweaksSort.Region r=new InventoryTweaksSort.Region(false);
        for(int i=0;i<count;i++)r.slots.add(new Slot(box,start+i,0,0));
        return InventoryTweaksSort.sort(r,mode,InventoryTweaksRules.load(),0);
    }
    static void sync(PlayerEntity p,InventoryTweaksRules cfg){
        p.field_71071_by.func_70296_d();
        p.field_71070_bA.func_75142_b();
        if(cfg.flag("enableSounds",true))p.field_70170_p.func_184133_a(null,p.func_233580_cy_(),SoundEvents.field_187638_cR,net.minecraft.util.SoundCategory.PLAYERS,.2F,1.3F);
    }
    static final class Order{
        final int window,mode,selected,flags,group;
        final boolean chest;
        Order(Container c,boolean top,int style,int slot,int keys,int profile){
            window=c.field_75152_c;chest=top;mode=style;selected=slot;flags=keys;group=profile;
        }
        Order(PacketBuffer buf){window=buf.readInt();chest=buf.readBoolean();mode=buf.readByte();selected=buf.readInt();flags=buf.readInt();group=buf.readInt();}
        void write(PacketBuffer buf){buf.writeInt(window);buf.writeBoolean(chest);buf.writeByte(mode);buf.writeInt(selected);buf.writeInt(flags);buf.writeInt(group);}
        void receive(Supplier<NetworkEvent.Context> ctx){
            NetworkEvent.Context c=ctx.get();ServerPlayerEntity p=c.getSender();
            if(p!=null)c.enqueueWork(()->run(p));c.setPacketHandled(true);
        }
        boolean run(ServerPlayerEntity p){
            Container c=p.field_71070_bA;
            if(!p.func_70089_S()||p.func_175149_v()||window!=c.field_75152_c||!c.func_75145_c(p)||!p.field_71071_by.func_70445_o().func_190926_b())return false;
            if(c!=p.field_71069_bz&&!InventoryTweaksSort.candidate(c))return false;
            long now=p.field_70170_p.func_82737_E();
            if(lastOrder.getOrDefault(p,Long.MIN_VALUE)==now)return false;
            lastOrder.put(p,now);
            InventoryTweaksRules cfg=InventoryTweaksRules.load();
            if(group<0||group>=cfg.profiles.size())return false;
            selections.put(p,group);
            if(mode==3){
                if(!cfg.flag("enableShortcuts",true)||!InventoryTweaksSort.move(c,p,selected,flags))return false;
            }else{
                if(mode<0||mode>2)return false;
                if(chest){
                    if(!InventoryTweaksSort.sort(InventoryTweaksSort.chest(c,p),mode,cfg,group))return false;
                }else{
                    if(cfg.flag("enableAutoEquipArmor",false))InventoryTweaksSort.equip(p,cfg.profile(group));
                    if(!InventoryTweaksSort.sort(InventoryTweaksSort.player(p.field_71071_by),mode,cfg,group))return false;
                }
            }
            sync(p,cfg);if(!cfg.flag("enableServerItemSwap",true))p.func_71120_a(c);return true;
        }
    }
    static final Map<PlayerEntity,Pending> QUEUE=new WeakHashMap<>();
    static final Set<PlayerEntity> PICKUP=Collections.newSetFromMap(new WeakHashMap<PlayerEntity,Boolean>());
    static final class Pending{
        final int slot;final ItemStack original;final boolean broken;
        Pending(PlayerEntity p,Hand h,ItemStack s,boolean worn){slot=h==Hand.OFF_HAND?40:p.field_71071_by.field_70461_c;original=s.func_77946_l();broken=worn;}
    }
    static void remember(PlayerEntity p,Hand hand,ItemStack item,boolean broken){
        if(!(p instanceof ServerPlayerEntity)||hand==null||item.func_190926_b()||p.func_184812_l_())return;
        QUEUE.put(p,new Pending(p,hand,item,broken));
    }
    @SubscribeEvent public static void useBlock(PlayerInteractEvent.RightClickBlock e){remember(e.getPlayer(),e.getHand(),e.getItemStack(),false);}
    @SubscribeEvent public static void useItem(PlayerInteractEvent.RightClickItem e){remember(e.getPlayer(),e.getHand(),e.getItemStack(),false);}
    @SubscribeEvent public static void broken(PlayerDestroyItemEvent e){remember(e.getPlayer(),e.getHand(),e.getOriginal(),true);}
    @SubscribeEvent public static void pickup(PlayerEvent.ItemPickupEvent e){if(e.getPlayer() instanceof ServerPlayerEntity)PICKUP.add(e.getPlayer());}
    @SubscribeEvent public static void joined(PlayerEvent.PlayerLoggedInEvent e){
        if(e.getPlayer() instanceof ServerPlayerEntity&&InventoryTweaksRules.load().flag("enableConfigLoadedMesssage",false))
            e.getPlayer().func_146105_b(new net.minecraft.util.text.StringTextComponent("背包分类树和整理规则已加载"),false);
    }
    static boolean refill(PlayerEntity p,Pending q,InventoryTweaksRules cfg,boolean before){
        PlayerInventory inv=p.field_71071_by;
        if(q==null||q.slot!=40&&q.slot!=inv.field_70461_c||!cfg.flag("enableAutoRefill",true))return false;
        InventoryTweaksRules.Profile profile=cfg.profile(selections.getOrDefault(p,0));
        int index=q.slot==40?-1:q.slot+27;
        if(index>=0&&profile.locked[index]>=99||!profile.permits(cfg,q.original))return false;
        ItemStack current=inv.func_70301_a(q.slot);
        if(before){
            if(current.func_190926_b()||!current.func_77984_f()||current.func_77958_k()-current.func_77952_i()>cfg.threshold())return false;
        }else if(!current.func_190926_b()){
            if(current.func_77973_b()!=Items.field_151133_ar&&current.func_77973_b()!=Items.field_151054_z&&current.func_77973_b()!=Items.field_151069_bo)return false;
            if(!q.original.func_77973_b().hasContainerItem(q.original)&&!q.original.func_77973_b().func_219971_r()&&!(q.original.func_77973_b() instanceof PotionItem))return false;
        }
        int best=-1,score=Integer.MIN_VALUE;
        for(int n=0;n<27;n++){
            if(profile.locked[n]>=99)continue;
            ItemStack s=inv.func_70301_a(n+9);
            if(s.func_190926_b())continue;
            boolean exact=s.func_77973_b()==q.original.func_77973_b();
            if(exact&&!s.func_77984_f()&&!ItemStack.func_77970_a(s,q.original))continue;
            if(!exact){
                boolean compatible=false;
                for(InventoryTweaksRules.Rule r:profile.rules)if(r.targets.length==1&&r.targets[0]==index&&cfg.matches(s,r.keyword)&&cfg.matches(q.original,r.keyword)){compatible=true;break;}
                if(!compatible)continue;
            }
            if(s.func_77984_f()&&cfg.flag("autoRefillBeforeBreak",false)&&s.func_77958_k()-s.func_77952_i()<=cfg.threshold())continue;
            int rank=(exact?1000000:0)+(s.func_77984_f()?Math.min(999999,s.func_77952_i()):-s.func_190916_E());
            if(rank>score){score=rank;best=n+9;}
        }
        if(best<0)return false;
        inv.func_70299_a(q.slot,inv.func_70301_a(best));inv.func_70299_a(best,current);
        sync(p,cfg);return true;
    }
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent e){
        PlayerEntity p=e.player;
        if(e.phase!=TickEvent.Phase.END||!(p instanceof ServerPlayerEntity))return;
        Pending q=QUEUE.remove(p);boolean pickup=PICKUP.remove(p);
        if(!p.func_70089_S()||p.func_175149_v()||p.func_184812_l_()||p.field_71070_bA!=p.field_71069_bz)return;
        if(p.func_184587_cr())remember(p,p.func_184600_cs(),p.func_184586_b(p.func_184600_cs()),false);
        InventoryTweaksRules cfg=InventoryTweaksRules.current;if(cfg==null)return;
        if(q!=null)refill(p,q,cfg,false);
        if(cfg.flag("autoRefillBeforeBreak",false)&&!p.func_184587_cr()&&p.field_70173_aa%4==0&&p.func_184614_ca().func_77984_f())
            refill(p,new Pending(p,Hand.MAIN_HAND,p.func_184614_ca(),false),cfg,true);
        if(pickup&&cfg.flag("enableSortingOnPickup",false)&&p.field_71071_by.func_70445_o().func_190926_b()){
            int selected=selections.getOrDefault(p,0);
            if(cfg.flag("enableAutoEquipArmor",false))InventoryTweaksSort.equip(p,cfg.profile(selected));
            if(InventoryTweaksSort.sort(InventoryTweaksSort.player(p.field_71071_by),0,cfg,selected))sync(p,cfg);
        }
    }
}


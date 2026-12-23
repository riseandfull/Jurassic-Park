package jurassic.diet;

import java.util.*;
import net.minecraft.command.*;
import net.minecraft.command.arguments.EntityArgument;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.container.ContainerType;
import net.minecraft.item.*;
import net.minecraft.nbt.*;
import net.minecraft.util.*;
import net.minecraft.util.text.*;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.extensions.IForgeContainerType;
import net.minecraftforge.event.*;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.network.*;
import net.minecraftforge.fml.network.simple.SimpleChannel;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.*;
import squeek.applecore.api.AppleCoreAPI;
import squeek.applecore.api.food.*;

/** 服务端的营养结算与客户端的手持预览共享 AppleCore 查询事件。 */
@Mod(Diet.ID)
public final class Diet {
    public static final String ID="jurassic_diet";
    private static final DeferredRegister<Item> ITEMS=DeferredRegister.create(ForgeRegistries.ITEMS,ID);
    private static final DeferredRegister<ContainerType<?>> MENUS=DeferredRegister.create(ForgeRegistries.CONTAINERS,ID);
    static final RegistryObject<Item> JOURNAL=ITEMS.register("food_journal",Journal::new);
    static final RegistryObject<Item> BAG=ITEMS.register("lunch_bag",()->new Lunch(3));
    static final RegistryObject<Item> BOX=ITEMS.register("lunch_box",()->new Lunch(6));
    static final RegistryObject<ContainerType<LunchMenu>> MENU=MENUS.register("lunch",()->IForgeContainerType.create(LunchMenu::client));
    static final SimpleChannel WIRE=NetworkRegistry.newSimpleChannel(new ResourceLocation(ID,"diet"),()->"2","2"::equals,"2"::equals);
    static DietRules server,client;
    static boolean leftClick;
    static CompoundNBT clientHistory=new CompoundNBT();
    static int clientId=-1;
    public Diet(){
        server=client=DietRules.load();leftClick=server.leftClick;
        ITEMS.register(FMLJavaModLoadingContext.get().getModEventBus());
        MENUS.register(FMLJavaModLoadingContext.get().getModEventBus());
        WIRE.registerMessage(0,CompoundNBT.class,(msg,b)->b.func_150786_a(msg),b->b.func_150793_b(),(msg,ctx)->{
            NetworkEvent.Context c=ctx.get();
            c.enqueueWork(()->{
                if(msg==null)return;
                if(msg.func_74764_b("rules"))client=new DietRules(msg.func_74775_l("rules"));
                clientHistory=msg.func_74775_l("history");
                clientId=msg.func_74762_e("player");
                if(msg.func_74767_n("show"))DietClient.open();
            });
            c.setPacketHandled(true);
        },Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        WIRE.registerMessage(1,Toggle.class,(msg,b)->{},b->new Toggle(),(msg,ctx)->{
            NetworkEvent.Context c=ctx.get();
            c.enqueueWork(()->{
                ServerPlayerEntity p=c.getSender();
                if(p==null||!p.func_70089_S()||p.func_175149_v()||p.func_184587_cr()||p.field_71070_bA!=p.field_71069_bz)return;
                ItemStack stack=p.func_184614_ca();
                if(stack.func_77973_b() instanceof Lunch)Lunch.toggle(stack,!Lunch.isOpen(stack));
            });
            c.setPacketHandled(true);
        },Optional.of(NetworkDirection.PLAY_TO_SERVER));
        MinecraftForge.EVENT_BUS.register(this);
    }
    static final class Toggle {}
    static DietRules rules(PlayerEntity p){return p.field_70170_p.field_72995_K?client:server;}
    static CompoundNBT history(PlayerEntity p){
        if(p.field_70170_p.field_72995_K)return clientHistory;
        CompoundNBT root=p.getPersistentData();
        if(!root.func_150297_b(ID,10))root.func_218657_a(ID,new CompoundNBT());
        CompoundNBT h=root.func_74775_l(ID);
        MealHistory.migrate(p,h);
        return h;
    }
    static void sync(PlayerEntity p){sync(p,false,false);}
    static void sync(PlayerEntity p,boolean rules,boolean show){
        if(!(p instanceof ServerPlayerEntity)||((ServerPlayerEntity)p).field_71135_a==null)return;
        CompoundNBT msg=new CompoundNBT();
        msg.func_218657_a("history",history(p).func_74737_b());
        msg.func_74768_a("player",p.func_145782_y());msg.func_74757_a("show",show);
        if(rules)msg.func_218657_a("rules",server.packet.func_74737_b());
        WIRE.send(PacketDistributor.PLAYER.with(()->(ServerPlayerEntity)p),msg);
    }
    static void journal(PlayerEntity p,CompoundNBT h){
        if(h.func_74767_n("journal"))return;
        h.func_74757_a("journal",true);
        p.field_71071_by.func_191975_a(p.field_70170_p,new ItemStack(JOURNAL.get()));
    }
    @SubscribeEvent public void login(PlayerEvent.PlayerLoggedInEvent e){
        PlayerEntity p=e.getPlayer();CompoundNBT h=history(p);
        ListNBT rows=MealHistory.rows(h);
        for(int i=rows.size()-1;i>=0;i--)if(!valid(ItemStack.func_199557_a(rows.func_150305_b(i))))rows.remove(i);
        MealHistory.trim(h,server,p.field_70170_p.func_82737_E());
        if(server.journalStart||server.journalGrace&&server.grace==0)journal(p,h);
        sync(p,true,false);
    }
    @SubscribeEvent public void changed(PlayerEvent.PlayerChangedDimensionEvent e){sync(e.getPlayer(),true,false);}
    @SubscribeEvent public void respawn(PlayerEvent.PlayerRespawnEvent e){sync(e.getPlayer(),true,false);}
    @SubscribeEvent public void clone(PlayerEvent.Clone e){
        if(e.getPlayer().field_70170_p.field_72995_K)return;
        CompoundNBT h=history(e.getOriginal()).func_74737_b();
        // 最近几餐可清除，累计进食数、在线时长和已发日记标志始终保留。
        if(e.isWasDeath()&&!server.persist)h.func_82580_o("Meals");
        e.getPlayer().getPersistentData().func_218657_a(ID,h);
    }
    @SubscribeEvent public void tick(TickEvent.PlayerTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;
        PlayerEntity p=e.player;
        if(p.field_70170_p.field_72995_K?p.func_145782_y()!=clientId:!(p instanceof ServerPlayerEntity))return;
        CompoundNBT h=history(p);DietRules r=rules(p);
        h.func_74772_a("ticks",h.func_74763_f("ticks")+1);
        if(r.byTime&&MealHistory.trim(h,r,p.field_70170_p.func_82737_E())&&!p.field_70170_p.field_72995_K)sync(p);
    }
    static boolean valid(ItemStack s){
        return !s.func_190926_b()&&!(s.func_77973_b() instanceof Lunch)&&AppleCoreAPI.accessor.isFood(s);
    }
    static boolean edible(ItemStack s){
        return valid(s)&&s.func_77973_b()!=Items.field_222070_lD&&(s.func_77975_n()==UseAction.EAT||s.func_77975_n()==UseAction.DRINK);
    }
    static int count(PlayerEntity p,ItemStack s){return MealHistory.count(history(p),s);}
    static double factor(PlayerEntity p,ItemStack s){return MealHistory.factor(p,s,FoodValues.get(s),history(p),rules(p));}
    static int value(PlayerEntity p,ItemStack s){FoodValues v=FoodValues.get(s,p);return v==null?0:v.hunger;}

    @SubscribeEvent(priority=EventPriority.LOWEST) public void nutrition(FoodEvent.GetPlayerFoodValues e){
        if(e.player==null||e.foodValues==null)return;
        if(e.food.func_77973_b() instanceof Lunch){
            ItemStack next=((Lunch)e.food.func_77973_b()).best(e.player,e.food);
            e.foodValues=next.func_190926_b()?null:FoodValues.get(next,e.player);
            return;
        }
        DietRules r=rules(e.player);
        e.foodValues=r.modify(e.foodValues,MealHistory.factor(e.player,e.food,e.unmodifiedFoodValues,history(e.player),r));
    }
    @SubscribeEvent public void eaten(FoodEvent.FoodEaten e){
        PlayerEntity p=e.player;
        if(!(p instanceof ServerPlayerEntity)||!valid(e.food))return;
        CompoundNBT h=history(p);
        int total=h.func_74762_e("total")+1;h.func_74768_a("total",total);
        long now=p.field_70170_p.func_82737_E();
        if(total==server.grace&&server.journalGrace)journal(p,h);
        if(total==server.grace&&server.clearAtGrace)h.func_82580_o("Meals");
        else{
            CompoundNBT row=MealHistory.entry(e.food,e.foodValues,now,h.func_74763_f("ticks"));
            row.func_74768_a("added",e.hungerAdded);row.func_74776_a("satAdded",e.saturationAdded);
            MealHistory.rows(h).add(0,row);
            MealHistory.trim(h,server,now);
        }
        sync(p);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public void start(LivingEntityUseItemEvent.Start e){
        if(!(e.getEntityLiving() instanceof PlayerEntity))return;
        PlayerEntity p=(PlayerEntity)e.getEntityLiving();ItemStack meal=e.getItem();
        if(meal.func_77973_b() instanceof Lunch)meal=((Lunch)meal.func_77973_b()).best(p,meal);
        if(!edible(meal))return;
        double factor=factor(p,meal);
        e.setDuration(rules(p).duration(e.getDuration(),factor));
        if(factor<=0&&!p.field_70170_p.field_72995_K)p.func_146105_b(new TranslationTextComponent("jurassic_diet.change"),true);
    }
    @SubscribeEvent public void jump(LivingEvent.LivingJumpEvent e){
        if(!(e.getEntityLiving() instanceof ServerPlayerEntity))return;
        PlayerEntity p=(PlayerEntity)e.getEntityLiving();
        if(p.func_225608_bj_()||p.func_184812_l_()||server.spill<=0)return;
        for(int i=0;i<p.field_71071_by.func_70302_i_();i++){
            ItemStack s=p.field_71071_by.func_70301_a(i);
            if(s.func_77973_b() instanceof Lunch&&Lunch.isOpen(s)&&p.func_70681_au().nextDouble()<server.spill*(p.func_70051_ag()?2:1))
                ((Lunch)s.func_77973_b()).spill(p,s);
        }
    }
    @SubscribeEvent public void commands(RegisterCommandsEvent event){
        event.getDispatcher().register(Commands.func_197057_a("spiceoflife").requires(s->s.func_197034_c(4))
            .then(Commands.func_197057_a("reset").executes(c->reset(c.getSource(),c.getSource().func_197035_h()))
                .then(Commands.func_197056_a("player",EntityArgument.func_197096_c()).executes(c->reset(c.getSource(),EntityArgument.func_197089_d(c,"player")))))
            .then(Commands.func_197057_a("reload").executes(c->{
                server=DietRules.load();
                for(ServerPlayerEntity p:c.getSource().func_197028_i().func_184103_al().func_181057_v()){
                    MealHistory.trim(history(p),server,p.field_70170_p.func_82737_E());sync(p,true,false);
                }
                c.getSource().func_197030_a(new TranslationTextComponent("jurassic_diet.reloaded",server.groups.size()),true);
                return 1;
            })));
    }
    private static int reset(CommandSource source,ServerPlayerEntity p){
        CompoundNBT empty=new CompoundNBT();empty.func_74768_a("format",2);
        p.getPersistentData().func_218657_a(ID,empty);sync(p);
        source.func_197030_a(new TranslationTextComponent("jurassic_diet.reset",p.func_145748_c_()),true);
        return 1;
    }
    private static final class Journal extends Item {
        Journal(){super(new Properties().func_200917_a(1).func_200916_a(ItemGroup.field_78026_f));}
        @Override public ActionResult<ItemStack> func_77659_a(World w,PlayerEntity p,Hand hand){
            if(!w.field_72995_K)sync(p,false,true);
            return ActionResult.func_226248_a_(p.func_184586_b(hand));
        }
    }
}

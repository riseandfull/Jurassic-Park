package local.test;

import java.util.*;
import net.minecraft.block.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.inventory.ContainerScreen;
import net.minecraft.command.*;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.*;
import net.minecraft.inventory.container.*;
import net.minecraft.item.*;
import net.minecraft.nbt.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.GameType;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.items.wrapper.InvWrapper;
import squeek.applecore.api.AppleCoreAPI;
import squeek.applecore.api.food.*;
import squeek.applecore.api.hunger.*;
import squeek.applecore.api.plants.FertilizationEvent;
import static local.test.Checks.*;

/** 隔离测试使用。每项都还原玩家原有饮食历史和体力数据。 */
public final class FoodPortChecks {
    static final String DIET="jurassic_diet";
    static Class<?> type(String name)throws ClassNotFoundException{return Class.forName("jurassic.diet."+name);}
    static Object fresh(String name,Object... args)throws Exception{
        for(java.lang.reflect.Constructor<?> ctor:type(name).getDeclaredConstructors())if(ctor.getParameterCount()==args.length){
            ctor.setAccessible(true);return ctor.newInstance(args);
        }
        throw new AssertionError(name);
    }
    static ItemStack food(String name){return stack("minecraft:"+name);}
    static ItemStack bag(boolean box){return stack(DIET+(box?":lunch_box":":lunch_bag"));}
    static ItemStack load(ItemStack bag,int i)throws Exception{return (ItemStack)call(bag.func_77973_b(),"load",bag,i);}
    static void save(ItemStack bag,int i,ItemStack food)throws Exception{call(bag.func_77973_b(),"save",bag,i,food);}
    static void sync(PlayerEntity p)throws Exception{call(type("Diet"),"sync",p);}
    static CompoundNBT hist(PlayerEntity p)throws Exception{return (CompoundNBT)call(type("Diet"),"history",p);}
    static ListNBT rows(PlayerEntity p)throws Exception{return hist(p).func_150295_c("Meals",10);}
    static void reset(PlayerEntity p){CompoundNBT h=new CompoundNBT();h.func_74768_a("format",2);p.getPersistentData().func_218657_a(DIET,h);}
    static void stats(PlayerEntity p,int food,float saturation,float ex){
        AppleCoreAPI.mutator.setHunger(p,food);AppleCoreAPI.mutator.setSaturation(p,saturation);AppleCoreAPI.mutator.setExhaustion(p,ex);
    }
    static void runCase(String name,PlayerEntity p,Checks.Case action){
        test("FOODPORT_"+name,()->{
            CompoundNBT saved=hist(p).func_74737_b(),tag=new CompoundNBT();
            p.func_71024_bL().func_75117_b(tag);
            float hp=p.func_110143_aJ();
            boolean inv=p.field_71075_bZ.field_75102_a;
            try{reset(p);action.check();}
            finally{
                p.field_71075_bZ.field_75102_a=inv;p.func_70606_j(hp);p.func_71024_bL().func_75112_a(tag);
                p.getPersistentData().func_218657_a(DIET,saved);sync(p);
            }
        });
    }
    public static final class Watch {
        int meals,exhausted,fast,slow,starve,fertilized,peaceHealth,peaceFood;boolean denyAddition,denyExhaust,denyFertilize;
        @SubscribeEvent public void eaten(FoodEvent.FoodEaten e){if(!e.player.field_70170_p.field_72995_K)meals++;}
        @SubscribeEvent public void gain(FoodEvent.FoodStatsAddition e){if(denyAddition)e.setCanceled(true);}
        @SubscribeEvent public void strain(ExhaustionEvent.Exhausted e){exhausted++;if(denyExhaust)e.setCanceled(true);}
        @SubscribeEvent public void quick(HealthRegenEvent.SaturatedRegen e){fast++;e.deltaHealth=.5f;e.deltaExhaustion=2;}
        @SubscribeEvent public void regen(HealthRegenEvent.Regen e){slow++;e.deltaExhaustion=3;}
        @SubscribeEvent public void damage(StarvationEvent.Starve e){starve++;e.setCanceled(true);}
        @SubscribeEvent public void heal(HealthRegenEvent.PeacefulRegen e){peaceHealth++;e.deltaHealth=.5f;}
        @SubscribeEvent public void restore(HungerRegenEvent.PeacefulRegen e){peaceFood++;e.deltaHunger=2;}
        @SubscribeEvent public void fertilizer(FertilizationEvent.Fertilize e){if(denyFertilize)e.setResult(Event.Result.DENY);}
        @SubscribeEvent public void grown(FertilizationEvent.Fertilized e){fertilized++;}
    }
    static void run(ServerWorld w,PlayerEntity p){
        Watch watch=new Watch();
        MinecraftForge.EVENT_BUS.register(watch);
        try{
            runCase("EVENTS",p,()->{
                FoodStats s=p.func_71024_bL();ok(s instanceof FoodState,"原版玩家统计入口 "+s.getClass());
                stats(p,14,2,4);s.func_75118_a(p);
                ok(s.func_75115_e()==1&&AppleCoreAPI.accessor.getExhaustion(p)==0&&watch.exhausted==1,"4 点耗尽先扣饱和");
                stats(p,14,0,4);watch.denyExhaust=true;s.func_75118_a(p);watch.denyExhaust=false;
                ok(s.func_75116_a()==14&&AppleCoreAPI.accessor.getExhaustion(p)==0,"取消耗尽");
                watch.denyAddition=true;s.func_75122_a(2,.5f);watch.denyAddition=false;
                ok(s.func_75116_a()==14,"取消补充");
                float low=p.func_110138_aP()-4;
                p.func_70606_j(low);stats(p,20,5,0);AppleCoreAPI.mutator.setHealthRegenTickCounter(p,9);s.func_75118_a(p);
                ok(watch.fast==1&&p.func_110143_aJ()==low+.5f&&AppleCoreAPI.accessor.getExhaustion(p)==2,"饱食回血与可调消耗");
                stats(p,18,0,0);AppleCoreAPI.mutator.setHealthRegenTickCounter(p,79);s.func_75118_a(p);
                ok(watch.slow==1&&AppleCoreAPI.accessor.getExhaustion(p)==3,"普通回复");
                stats(p,0,0,0);AppleCoreAPI.mutator.setHealthRegenTickCounter(p,5);AppleCoreAPI.mutator.setStarveDamageTickCounter(p,79);
                CompoundNBT n=new CompoundNBT();s.func_75117_b(n);s.func_75112_a(n);s.func_75118_a(p);
                ok(n.func_74762_e("foodTickTimer")==5&&watch.starve==1,"独立饥饿伤害计时");
                call(Class.forName("squeek.applecore.FoodHooks"),"peacefulHealth",p,1f);
                call(Class.forName("squeek.applecore.FoodHooks"),"peacefulHunger",s,1);
                ok(watch.peaceHealth==1&&watch.peaceFood==1&&s.func_75116_a()==2,"和平模式事件");
            });
            watch.denyAddition=watch.denyExhaust=false;
            runCase("MEALS",p,()->{
                int before=watch.meals;
                for(int i=0;i<6;i++){
                    stats(p,5,0,0);food("apple").func_77950_b(w,p);
                    ok(p.func_71024_bL().func_75116_a()==9,"前六餐保护 "+i);
                }
                ok(hist(p).func_74762_e("total")==6&&watch.meals==before+6,"每餐派发一次");
                ItemStack apple=food("apple");
                ok(FoodValues.get(apple).hunger==4&&FoodValues.get(apple,p).hunger==0,"全局与玩家营养分开");
                LivingEntityUseItemEvent.Start event=new LivingEntityUseItemEvent.Start(p,apple,32);MinecraftForge.EVENT_BUS.post(event);
                ok(event.getDuration()==512,"进食速度 32 / 0.0625 实际 "+event.getDuration());
                ItemStack held=p.func_184614_ca();
                try{
                    p.func_184611_a(Hand.MAIN_HAND,apple);p.func_184598_c(Hand.MAIN_HAND);
                    ok(p.func_184605_cv()==512&&p.func_184612_cw()==0,"使用时长与手持渲染计时一致");
                    p.func_184602_cy();
                }finally{p.func_184602_cy();p.func_184611_a(Hand.MAIN_HAND,held);}
                stats(p,5,0,0);apple.func_77950_b(w,p);
                ok(p.func_71024_bL().func_75116_a()==5&&p.func_71024_bL().func_75115_e()==0,"递减食物不额外增加饱和");
                for(int i=0;i<12;i++){stats(p,6,0,0);food("carrot").func_77950_b(w,p);}
                ok(FoodValues.get(food("apple"),p).hunger==4&&rows(p).size()==12&&hist(p).func_74762_e("total")==19,"滚动窗口移出旧餐");
                ok(FoodValues.get(food("carrot"),p).hunger==0&&FoodValues.get(stack("apple_shields:white_apple"),p).hunger==4,"白苹果兼容");
            });
            runCase("COMMANDS",p,()->{
                Commands cmd=w.func_73046_m().func_195571_aL();
                CommandSource user=p.func_195051_bN().func_197033_a(4).func_197031_a();
                stats(p,20,20,0);
                ok(user.func_197035_h()==p&&user.func_197034_c(4),"玩家命令源");
                int result=cmd.func_197054_a().execute("hunger 7",user);
                FoodStats s=p.func_71024_bL();
                ok(result==1&&s.func_75116_a()==7&&s.func_75115_e()==7,"饥饿命令 "+result+" / "+s.func_75116_a()+" / "+s.func_75115_e());
                ok(cmd.func_197054_a().execute("hunger @s 11",user)==1&&s.func_75116_a()==11,"带目标饥饿命令");
                ok(cmd.func_197059_a(user,"hunger 8")==1&&s.func_75116_a()==8,"完整命令处理");
                ok(cmd.func_197059_a(user,"hunger 21")==0&&s.func_75116_a()==8,"超限命令不生效");
                ok(cmd.func_197059_a(user.func_197033_a(0),"hunger 6")==0&&s.func_75116_a()==8,"无权限命令被拒绝");
                food("bread").func_77950_b(w,p);
                ok(cmd.func_197054_a().execute("spiceoflife reset @s",user)==1&&hist(p).func_74762_e("total")==0&&rows(p).isEmpty(),"清空饮食");
            });
            runCase("GROUPS",p,()->{
                CompoundNBT cfg=new CompoundNBT(),groups=new CompoundNBT();
                cfg.func_74778_a("new.player.food.eaten.threshold","0");
                groups.func_74778_a("fruit","{\"food\":{\"items\":[\"minecraft:apple\",\"minecraft:carrot\",\"minecraft:bread\"]},\"exclude\":{\"items\":[\"minecraft:bread\"]},\"formula\":\"MAX(0,1-count/2)\"}");
                groups.func_74778_a("safe","{\"food\":{\"items\":[\"minecraft:potato\"]},\"blacklist\":true}");
                groups.func_74778_a("disabled","{\"enabled\":false,\"food\":{}}");
                cfg.func_218657_a("groups",groups);Object rules=fresh("DietRules",cfg);
                stats(p,8,0,0);food("apple").func_77950_b(w,p);
                ItemStack carrot=food("carrot");
                double f=(double)call(type("MealHistory"),"factor",p,carrot,FoodValues.get(carrot),hist(p),rules);
                ok(f==.5&&((List<?>)read(rules,"groups")).size()==2,"按食物组共享次数和公式");
                ok(((List<?>)call(rules,"groups",item("minecraft:bread"))).isEmpty(),"排除优先");
                ok((boolean)call(rules,"immune",call(rules,"groups",item("minecraft:potato"))),"黑名单");
                CompoundNBT old=new CompoundNBT();old.func_74768_a("total",7);old.func_74778_a("food0","minecraft:apple");
                call(type("MealHistory"),"migrate",p,old);
                ok(old.func_150295_c("Meals",10).size()==1&&old.func_74762_e("total")==7,"本地旧存档升级");
                cfg.func_74778_a("use.time.for.food.history.length","true");cfg.func_74778_a("food.history.length","1");
                old.func_74772_a("ticks",24000);call(type("MealHistory"),"trim",old,fresh("DietRules",cfg),0L);
                ok(old.func_150295_c("Meals",10).isEmpty(),"在线时间移出历史");
                cfg.func_74778_a("use.hunger.restored.for.food.history.length","true");cfg.func_74778_a("food.history.length","5");
                for(int i=0;i<3;i++)food("apple").func_77950_b(w,p);
                call(type("MealHistory"),"trim",hist(p),fresh("DietRules",cfg),0L);
                ok(rows(p).size()==2,"按饥饿值移出历史并保留跨界餐");
            });
            runCase("BLOCKS",p,()->{
                BlockPos pos=p.func_233580_cy_().func_177982_a(-3,5,-3),floor=pos.func_177977_b();
                BlockState original=w.func_180495_p(pos),below=w.func_180495_p(floor);
                try{
                    w.func_175656_a(floor,Blocks.field_150348_b.func_176223_P());
                    w.func_175656_a(pos,Blocks.field_150414_aQ.func_176223_P());
                    stats(p,5,0,0);p.field_71075_bZ.field_75102_a=false;
                    BlockRayTraceResult hit=new BlockRayTraceResult(Vector3d.func_237489_a_(pos),Direction.UP,pos,false);
                    Blocks.field_150414_aQ.func_225533_a_(w.func_180495_p(pos),w,pos,p,Hand.MAIN_HAND,hit);
                    ok(p.func_71024_bL().func_75116_a()==7&&rows(p).size()==1&&rows(p).func_150305_b(0).func_74779_i("id").equals("minecraft:cake"),"蛋糕计入一餐");
                    w.func_175656_a(floor,Blocks.field_150458_ak.func_176223_P());w.func_175656_a(pos,Blocks.field_150464_aj.func_176223_P());
                    BlockState seed=w.func_180495_p(pos);watch.denyFertilize=true;
                    BoneMealItem.applyBonemeal(food("bone_meal"),w,pos,p);
                    ok(seed.equals(w.func_180495_p(pos)),"阻止施肥");
                    watch.denyFertilize=false;int count=watch.fertilized;
                    BoneMealItem.applyBonemeal(food("bone_meal"),w,pos,p);
                    ok(!seed.equals(w.func_180495_p(pos))&&watch.fertilized==count+1,"施肥后通知");
                }finally{
                    watch.denyFertilize=false;w.func_175656_a(pos,original);w.func_175656_a(floor,below);
                }
            });
            runCase("LUNCH",p,()->{
                ItemStack bag=bag(false);
                Inventory store=new Inventory(9);store.func_70299_a(0,new ItemStack(Items.field_151034_e,12));
                store.func_70299_a(1,new ItemStack(Items.field_151025_P,4));store.func_70299_a(2,new ItemStack(Items.field_151172_bF,8));
                store.func_70299_a(3,food("stone"));
                for(int j=0;j<2;j++){
                    ok((int)call(bag.func_77973_b(),"repack",p,bag,new InvWrapper(store))==3,"补餐装满");
                    int count=0;Set<Item> types=new HashSet<>();
                    for(int i=0;i<3;i++){ItemStack s=load(bag,i);ok(s.func_190916_E()==2,"每格至多两份");count+=s.func_190916_E();types.add(s.func_77973_b());}
                    for(int i=0;i<store.func_70302_i_();i++)count+=store.func_70301_a(i).func_190916_E();
                    ok(types.size()==3&&!types.contains(item("minecraft:stone"))&&count==25,"补餐种类与物品守恒");
                }
                stats(p,15,0,0);bag.func_196082_o().func_74757_a("Open",true);
                ok(FoodValues.get(bag,p).hunger==5,"午餐盒按缺口选餐");
                ItemStack old=bag(true);CompoundNBT row=food("apple").func_77955_b(new CompoundNBT());row.func_74774_a("Slot",(byte)4);
                ListNBT list=new ListNBT();list.add(row);CompoundNBT inv=new CompoundNBT();inv.func_218657_a("Items",list);old.func_196082_o().func_218657_a("Inventory",inv);
                ok(load(old,4).func_77973_b()==Items.field_151034_e,"原午餐容器数据");
                save(old,4,ItemStack.field_190927_a);ok(load(old,4).func_190926_b(),"删除旧餐不重复出现");
                PlayerInventory inventory=p.field_71071_by;int slot=inventory.field_70461_c;
                ItemStack hand=p.func_184614_ca(),previous=inventory.func_70301_a(9);
                try{
                    ItemStack empty=bag(false);p.func_184611_a(Hand.MAIN_HAND,empty);inventory.func_70299_a(9,new ItemStack(Items.field_151034_e,7));
                    Container menu=(Container)fresh("LunchMenu",9,inventory,empty,Hand.MAIN_HAND,3,2);
                    menu.func_82846_b(p,3);
                    ok(inventory.func_70301_a(9).func_190916_E()==1&&load(empty,2).func_190916_E()==2,"Shift 分装");
                    ok(!menu.func_75139_a(0).func_75214_a(food("cake"))&&!menu.func_75139_a(0).func_75214_a(bag(true)),"蛋糕和容器不可套放");
                    menu.func_184996_a(30+slot,0,ClickType.PICKUP,p);
                    ok(p.func_184614_ca()==empty,"锁定持有格");
                }finally{inventory.func_70299_a(9,previous);p.func_184611_a(Hand.MAIN_HAND,hand);}
            });
        }finally{MinecraftForge.EVENT_BUS.unregister(watch);}
    }
    static CompoundNBT savedDiet,foodStats;
    static PlayerInventory savedInventory;
    static int activeSlot;
    static void ui(ServerWorld w,PlayerEntity p,int t)throws Exception{
        if(t==45){
            savedDiet=hist(p).func_74737_b();foodStats=new CompoundNBT();p.func_71024_bL().func_75117_b(foodStats);
            savedInventory=new PlayerInventory(p);savedInventory.func_70455_b(p.field_71071_by);activeSlot=p.field_71071_by.field_70461_c;
            ((ServerPlayerEntity)p).func_71033_a(GameType.SURVIVAL);p.field_71075_bZ.field_75102_a=true;
            p.field_71071_by.field_70461_c=0;reset(p);
            for(String id:new String[]{"apple","cookie","carrot","bread","pumpkin_pie","baked_potato","apple","sweet_berries","cooked_beef","bread","cooked_salmon","melon_slice"}){
                stats(p,7,0,0);ItemStack s=food(id);p.func_71024_bL().func_221410_a(s.func_77973_b(),s);
            }
            ItemStack journal=stack(DIET+":food_journal");p.func_184611_a(Hand.MAIN_HAND,journal);
            journal.func_77957_a(w,p,Hand.MAIN_HAND);
        }
        if(t==105||t==160){
            if(t==160)p.func_71053_j();
            ItemStack sample=bag(t==160);
            String[] meals={"bread","carrot","apple","baked_potato","cooked_beef","cookie"};
            for(int i=0;i<(t==160?6:3);i++){ItemStack meal=food(meals[i]);meal.func_190920_e(2);save(sample,i,meal);}
            p.func_184611_a(Hand.MAIN_HAND,sample);sample.func_77957_a(w,p,Hand.MAIN_HAND);
            ok(type("LunchMenu").isInstance(p.field_71070_bA),"服务端容器");
        }
        if(t==212){
            p.func_71053_j();reset(p);
            ItemStack s=bag(false);save(s,0,food("mushroom_stew"));s.func_196082_o().func_74757_a("Open",true);
            p.func_184611_a(Hand.MAIN_HAND,s);stats(p,8,0,0);int bowls=amount(p,Items.field_151054_z);
            s.func_77950_b(w,p);
            ok(load(s,0).func_190926_b()&&rows(p).size()==1&&amount(p,Items.field_151054_z)==bowls+1,"午餐进食只消耗一份并返还碗");
            stats(p,12,3,2.4f);p.func_184611_a(Hand.MAIN_HAND,food("cooked_beef"));
        }
        if(t==264){
            p.field_71071_by.func_70455_b(savedInventory);p.field_71071_by.field_70461_c=activeSlot;p.field_71071_by.func_70296_d();
            p.getPersistentData().func_218657_a(DIET,savedDiet);p.func_71024_bL().func_75112_a(foodStats);sync(p);
            p.field_71075_bZ.field_75102_a=false;((ServerPlayerEntity)p).func_71033_a(GameType.CREATIVE);
        }
    }
    static int amount(PlayerEntity p,Item it){
        int n=0;
        for(int i=0;i<p.field_71071_by.func_70302_i_();i++){ItemStack s=p.field_71071_by.func_70301_a(i);if(s.func_77973_b()==it)n+=s.func_190916_E();}
        return n;
    }
    static void inspect(Minecraft mc,int t)throws Exception{
        Screen screen=mc.field_71462_r;
        if(t<=96){
            ok(type("JournalView").isInstance(screen),"客户端日记 "+screen);
            ok((int)call(screen,"pages")==3,"分页计数");
            if(t==80)ok((int)read(screen,"page")==1,"第二页");
            if(t==96)ok(!(boolean)read(screen,"newest"),"按最早排序");
        }
        if(t==130||t==185){
            ok(type("DietClient$LunchView").isInstance(screen),"客户端容器 "+screen);
            Container menu=mc.field_71439_g.field_71070_bA;
            ok(menu.field_75151_b.size()==(t==130?39:42)&&menu.func_75139_a(0).func_75211_c().func_190916_E()==2,"客户端餐格同步");
            ItemStack s=bag(t==185);
            IItemPropertyGetter model=ItemModelsProperties.func_239417_a_(s.func_77973_b(),new ResourceLocation(DIET,"open"));
            ok(model!=null&&model.call(s,mc.field_71441_e,mc.field_71439_g)==0,"合上模型");
            s.func_196082_o().func_74757_a("Open",true);
            ok(model.call(s,mc.field_71441_e,mc.field_71439_g)==1,"打开空模型");
            save(s,0,food("apple"));ok(model.call(s,mc.field_71441_e,mc.field_71439_g)==2,"打开有食物模型");
        }
        if(t==238){
            ok(screen==null,"返回生存界面");
            ok(Math.abs(AppleCoreAPI.accessor.getExhaustion(mc.field_71439_g)-2.4f)<.35f&&mc.field_71439_g.func_71024_bL().func_75115_e()==3,"耗尽与饱和同步");
        }
        ScreenShotHelper.func_148259_a(mc.field_71412_D,"QA-food-"+t+".png",mc.func_228018_at_().func_198109_k(),mc.func_228018_at_().func_198091_l(),mc.func_147110_a(),msg->System.out.println("JC_QA FOODPORT "+msg.getString()));
        if(t==65)call(screen,"turn",1);
        if(t==80)call(screen,"reverse");
        if(t==96)mc.func_147108_a(null);
    }
}

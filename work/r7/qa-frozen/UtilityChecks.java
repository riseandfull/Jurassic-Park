package local.test;

import java.lang.reflect.*;
import java.util.*;
import net.minecraft.block.BlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.inventory.FurnaceScreen;
import net.minecraft.inventory.container.FurnaceContainer;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.EquipmentSlotType;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.container.Slot;
import net.minecraft.item.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import static local.test.Checks.*;

/** 测试在独立高空平台执行，不触碰玩家存档。 */
public class UtilityChecks {
    static final String BASE="jurassic.utilities.",MAIN=BASE+"ClassicUtilities",HOUSE="prefab:item_start_house";
    static volatile BlockPos base;
    static ItemStack held;
    static double x,y,z;
    static CompoundNBT progress;
    static boolean hud;
    static boolean pointer;
    static boolean additions(){return System.getProperty("jurassic.scenario","").contains("utilityui3");}
    static double priorX,priorY;
    static Object runtime()throws Exception{return call(Class.forName("mezz.jei.Internal"),"getRuntime");}
    static void run(ServerWorld w,PlayerEntity p){
        if(!net.minecraftforge.fml.ModList.get().isLoaded("jurassicutilities")&&!System.getProperty("jurassic.scenario","").contains("utilityui"))return;
        test("UTILITY_PREFAB",()->{
            for(String name:("item_start_house item_warehouse item_starter_farm item_advanced_farm item_compressed_chest "+
                "item_pile_of_bricks item_pallet_of_bricks block_compressed_stone block_double_compressed_stone block_triple_compressed_stone "+
                "block_compressed_dirt block_double_compressed_dirt block_compressed_glowstone block_double_compressed_glowstone").split(" ")){
                Item i=item("prefab:"+name);
                ok(i!=null&&("prefab:"+name).equals(String.valueOf(i.getRegistryName())),"注册 "+name);
            }
            for(String recipe:new String[]{"starting_house","warehouse","starter_farm","advanced_farm","compressed_chest","compressed_stone","compressed_stone_to_stone",
                    "double_compressed_glowstone_from_compressed_glowstone","double_compressed_dirt_to_compressed_dirt","pallet_of_bricks_to_pile_of_bricks"})
                ok(w.func_199532_z().func_215367_a(new ResourceLocation("prefab",recipe)).isPresent(),"正式配方 "+recipe);
            Class<?> main=Class.forName("com.wuest.prefab.Prefab");
            for(String id:new String[]{"basic_house","warehouse","chickencoop","producefarm","treefarm"})
                ok(main.getResource("/assets/prefab/structures/"+id+".gz")!=null,"正式图纸 "+id);
        });
    }
    static BlockRayTraceResult hit(){
        return new BlockRayTraceResult(Vector3d.func_237492_c_(base),Direction.UP,base,false);
    }
    static void select(PlayerEntity p){
        PlayerInteractEvent.RightClickBlock event=new PlayerInteractEvent.RightClickBlock(p,Hand.MAIN_HAND,base,hit());
        ok(!MinecraftForge.EVENT_BUS.post(event),"图纸选址被取消");
    }
    static Object design()throws Exception{
        Constructor<?> c=Class.forName(MAIN+"$Design").getDeclaredConstructor();c.setAccessible(true);
        Object d=c.newInstance();write(d,"flags",159);
        return d;
    }
    static void guards(ServerWorld w,PlayerEntity p)throws Exception{
        Object d=design();
        ok(!(boolean)call(Class.forName(MAIN),"build",p,d),"未选址不建造");
        select(p);write(d,"width",17);
        ok(!(boolean)call(Class.forName(MAIN),"build",p,d),"超出尺寸不建造");
        select(p);write(d,"width",9);
        ItemStack original=p.func_184614_ca();
        try{
            p.func_184201_a(EquipmentSlotType.MAINHAND,stack(HOUSE));
            ok(!(boolean)call(Class.forName(MAIN),"build",p,d),"调换图纸必须重新选址");
        }finally{p.func_184201_a(EquipmentSlotType.MAINHAND,original);}
        select(p);
        BlockPos box=base.func_177982_a(1,1,0);
        try{
            w.func_175656_a(box,block("minecraft:chest").func_176223_P());
            ((IInventory)w.func_175625_s(box)).func_70299_a(2,stack("minecraft:diamond"));
            ok(!(boolean)call(Class.forName(MAIN),"build",p,d),"不可覆盖已有容器");
            ok(((IInventory)w.func_175625_s(box)).func_70301_a(2).func_77973_b()==item("minecraft:diamond"),"受保护的容器保留");
        }finally{
            if(w.func_175625_s(box) instanceof IInventory)((IInventory)w.func_175625_s(box)).func_70299_a(2,ItemStack.field_190927_a);
            w.func_217377_a(box,false);
        }
        ok(p.func_184614_ca().func_77973_b()==item(HOUSE)&&w.func_180495_p(base).func_177230_c()==block("minecraft:smooth_stone"),"失败不耗图纸，不残留结构");
    }
    public static final class RegionGuard {
        final PlayerEntity player;
        boolean saw;
        RegionGuard(PlayerEntity p){player=p;}
        @net.minecraftforge.eventbus.api.SubscribeEvent
        public void deny(net.minecraftforge.event.world.BlockEvent.EntityMultiPlaceEvent e){
            if(e.getEntity()!=player||e.getReplacedBlockSnapshots().size()<30)return;
            saw=true;e.setCanceled(true);
        }
    }
    static Object plan(PlayerEntity p,Object d)throws Exception{
        Object marker=((Map<?,?>)read(Class.forName(MAIN),"targets")).get(p);
        Constructor<?> c=Class.forName(BASE+"HousePlan").getDeclaredConstructors()[0];
        c.setAccessible(true);
        Object house=c.newInstance(p,marker,d);
        call(house,"outline");
        return house;
    }
    static void layouts(ServerWorld w,PlayerEntity p)throws Exception{
        select(p);
        Object d=design();
        write(d,"flags",255);
        for(int n=0;n<6;n++){
            int side=n==5?16:5+n;
            write(d,"width",side);write(d,"depth",side);write(d,"front",n%4);
            write(d,"wood",n);write(d,"roof",n%3);write(d,"stone",(n+1)%3);
            Object house=plan(p,d);
            Map<?,?> map=(Map<?,?>)read(house,"plan");
            int ladders=0,roof=0;
            for(Map.Entry<?,?> e:map.entrySet()){
                BlockPos q=(BlockPos)e.getKey();
                BlockState s=(BlockState)e.getValue();
                if(s.func_177230_c()==block("minecraft:ladder")){
                    ladders++;
                    ok(s.func_177229_b(net.minecraft.block.LadderBlock.field_176382_a)==Direction.func_176731_b(n%4),"梯子朝向");
                }
                if(q.func_177956_o()==231)roof++;
            }
            ok(ladders==215&&read(house,"oreChest")!=null,"梯井到 Y=11 与矿室箱");
            ok(roof==(side+2)*(side+2),"平顶面积 "+side);
        }
        write(d,"flags",159);write(d,"width",5);write(d,"depth",5);
        Object house=plan(p,d);
        Map<?,?> map=(Map<?,?>)read(house,"plan");
        BlockPos chest=(BlockPos)read(house,"chest");
        BlockState original=(BlockState)map.get(chest);
        try{
            w.func_180501_a(chest,original,18);
            ok(w.func_180495_p(chest)==original,"测试同朝向同类型的原箱");
            IInventory box=(IInventory)w.func_175625_s(chest);
            box.func_70299_a(0,stack("minecraft:diamond"));
            ok(!(boolean)call(Class.forName(MAIN),"build",p,d),"同状态容器拒绝重建");
            ok(box.func_70301_a(0).func_77973_b()==item("minecraft:diamond"),"首格钻石不被物资覆盖");
        }finally{
            if(w.func_175625_s(chest) instanceof IInventory)((IInventory)w.func_175625_s(chest)).func_174888_l();
            w.func_217377_a(chest,false);
        }
        select(p);
        RegionGuard guard=new RegionGuard(p);
        MinecraftForge.EVENT_BUS.register(guard);
        try{
            ok(!(boolean)call(Class.forName(MAIN),"build",p,d),"建造保护事件取消");
            ok(guard.saw&&p.func_184614_ca().func_77973_b()==item(HOUSE),"保护区拒绝不消耗图纸");
            for(Object at:map.keySet())if(!base.equals(at))ok(w.func_175623_d((BlockPos)at),"批量取消后回滚 "+at);
            ok(w.func_180495_p(base).func_177230_c()==block("minecraft:smooth_stone"),"原选址未变化");
        }finally{MinecraftForge.EVENT_BUS.unregister(guard);}
    }
    static void inspectRoom(ServerWorld w,PlayerEntity p){
        Map<String,Integer> counts=new TreeMap<>();int items=0,coal=0;
        Map<String,Integer> contents=new TreeMap<>();
        for(int dx=-7;dx<=7;dx++)for(int dz=-11;dz<=7;dz++)for(int dy=-1;dy<=12;dy++){
            BlockPos at=base.func_177982_a(dx,dy,dz);
            BlockState s=w.func_180495_p(at);
            String name=s.func_177230_c().getRegistryName().func_110623_a();
            if(name.equals("air"))continue;
            counts.merge(name,1,Integer::sum);
            if(name.equals("chest")||name.equals("furnace")){
                IInventory inv=(IInventory)w.func_175625_s(at);
                for(int n=0;n<inv.func_70302_i_();n++){
                    if(!inv.func_70301_a(n).func_190926_b()){
                        if(name.equals("furnace"))coal+=inv.func_70301_a(n).func_190916_E();
                        else{
                            items++;ItemStack stack=inv.func_70301_a(n);
                            contents.merge(stack.func_77973_b().getRegistryName().func_110623_a(),stack.func_190916_E(),Integer::sum);
                        }
                    }
                }
            }
        }
        System.out.println("JC_QA UTILITY_HOUSE "+counts+" 物资="+items+" 燃料="+coal);
        ok(counts.getOrDefault("bricks",0)==132,"10×9 净宽深与红砖地板");
        ok(counts.getOrDefault("sandstone_stairs",0)>0&&counts.getOrDefault("spruce_planks",0)>0,"阶梯斜顶和云杉墙");
        for(String name:new String[]{"spruce_door","spruce_pressure_plate","red_bed","chest","crafting_table","furnace","wall_torch","water","farmland","oak_sign"})
            ok(counts.containsKey(name),"建筑配套 "+name);
        ok(!counts.containsKey("ladder"),"关闭矿井");
        ok(items>=16&&coal==20,"新手物资沿用官方规则");
        if(additions()){
            System.out.println("JC_QA UTILITY_STOCK "+contents);
            for(String id:new String[]{"stone_axe","stone_hoe","stone_pickaxe","stone_shovel","stone_sword","leather_helmet","leather_chestplate",
                "leather_leggings","leather_boots","bread","carrot","potato","wheat_seeds","cobblestone","dirt","oak_sapling","torch"})
                ok(contents.containsKey(id),"经典图纸箱内物资 "+id);
            ok(contents.get("bread")==20&&contents.get("torch")==20&&contents.get("oak_sapling")==3&&contents.get("dirt")==64&&contents.get("cobblestone")==64,"消耗品数量");
        }
        ok(p.func_184614_ca().func_190926_b()&&p.getPersistentData().func_74775_l("IsPlayerNew").func_74767_n("builtStarterHouse"),"消耗图纸并写官方进度");
    }
    static void ui(ServerWorld w,PlayerEntity p,int time)throws Exception{
        if(time==45){
            x=p.func_226277_ct_();y=p.func_226278_cu_();z=p.func_226281_cx_();
            base=new BlockPos(x+19,226,z+16);
            held=p.func_184614_ca();
            progress=p.getPersistentData().func_74775_l("IsPlayerNew").func_74737_b();
            w.func_175656_a(base,block("minecraft:smooth_stone").func_176223_P());
            p.func_70634_a(base.func_177958_n()+.5,227,base.func_177952_p()+.5);
            p.func_184201_a(EquipmentSlotType.MAINHAND,stack(HOUSE));
            test("UTILITY_GUARD",()->guards(w,p));
            if(additions())test("UTILITY_LAYOUT",()->layouts(w,p));
            select(p);
            // 客户端界面可暂停集成服，选择和消耗分别就地验证。
            ok(((Map<?,?>)read(Class.forName(MAIN),"targets")).containsKey(p),"正式图纸已选址");
        }
        if(time==204){
            inspectRoom(w,p);
            ok(!((Map<?,?>)read(Class.forName(MAIN),"targets")).containsKey(p),"已使用的选址不可复用");
        }
        if(time==254){
            p.func_70634_a(x,y,z);
            p.func_184201_a(EquipmentSlotType.MAINHAND,held);
            p.getPersistentData().func_218657_a("IsPlayerNew",progress);
            for(int dx=-7;dx<=7;dx++)for(int dz=-11;dz<=7;dz++)for(int dy=12;dy>=-1;dy--){
                BlockPos at=base.func_177982_a(dx,dy,dz);
                if(w.func_175625_s(at) instanceof IInventory)((IInventory)w.func_175625_s(at)).func_174888_l();
                if(!w.func_175623_d(at))w.func_217377_a(at,false);
            }
        }
    }
    static Button button(Screen screen,String label){
        for(Object widget:screen.func_231039_at__())if(widget instanceof Button&&((Button)widget).func_230458_i_().getString().startsWith(label))return (Button)widget;
        throw new AssertionError("缺少按钮 "+label);
    }
    static void shot(Minecraft m,int time){
        net.minecraft.util.ScreenShotHelper.func_148259_a(m.field_71412_D,"QA-utility-"+time+".png",
            m.func_228018_at_().func_198109_k(),m.func_228018_at_().func_198091_l(),m.func_147110_a(),msg->System.out.println("JC_QA UTILITY shot "+msg.getString()));
    }
    static boolean includes(List<?> items,Item item){
        for(Object o:items)if(o instanceof ItemStack&&((ItemStack)o).func_77973_b()==item)return true;
        return false;
    }
    static Object focus(String mode,String name)throws Exception{
        return call(call(runtime(),"getRecipeManager"),"createFocus",read(Class.forName("mezz.jei.api.recipe.IFocus$Mode"),mode),stack(name));
    }
    static void jei(Minecraft m)throws Exception{
        Object manager=call(runtime(),"getRecipeManager");
        for(String mode:new String[]{"OUTPUT","INPUT"}){
            Object focus=focus(mode,"minecraft:crafting_table");
            List<?> categories=(List<?>)call(manager,"getRecipeCategories",focus,false);
            int total=0;
            for(Object category:categories)total+=((List<?>)call(manager,"getRecipes",category,focus,false)).size();
            ok(total>0,"配方和用途 "+mode);
            System.out.println("JC_QA UTILITY_JEI_"+mode+" "+total);
        }
        Object filter=call(Class.forName("mezz.jei.Internal"),"getIngredientFilter");
        String tab=item("minecraft:diamond_sword").func_77640_w().func_242392_c().getString().toLowerCase(Locale.ROOT);
        List<?> entries=(List<?>)call(filter,"getFilteredIngredients","%"+tab);
        ok(includes(entries,item("minecraft:diamond_sword"))&&!includes(entries,item("minecraft:cobblestone")),"创意标签 %"+tab+" 结果 "+entries.size());
        List<?> prefab=(List<?>)call(filter,"getFilteredIngredients","@prefab");
        ok(includes(prefab,item(HOUSE))&&!includes(prefab,item("minecraft:diamond_sword")),"模组搜索");
        System.out.println("JC_QA UTILITY_SEARCH %"+tab+"="+entries.size()+" @prefab="+prefab.size());
        String[] names={"toggleOverlay","focusSearch","showRecipe","showUses","recipeBack"};
        int[] codes={79,70,59,85,259};
        for(int i=0;i<names.length;i++){
            boolean found=false;
            for(KeyBinding key:m.field_71474_y.field_74324_K)if(key.func_151464_g().equals("key.jei."+names[i]))
                found=key.getKey().func_197937_c()==codes[i]&&key.getKeyModifier().name().equals(i<2?"CONTROL":"NONE");
            ok(found,"原版 JEI 按键 "+names[i]);
        }
    }
    static Field field(Class<?> c,String name)throws Exception{
        for(;c!=null;c=c.getSuperclass())try{
            Field f=c.getDeclaredField(name);f.setAccessible(true);return f;
        }catch(NoSuchFieldException ignored){}
        throw new NoSuchFieldException(name);
    }
    static void slots(Minecraft m)throws Exception{
        FurnaceContainer container=new FurnaceContainer(87,m.field_71439_g.field_71071_by);
        FurnaceScreen gui=new FurnaceScreen(container,m.field_71439_g.field_71071_by,new net.minecraft.util.text.TranslationTextComponent("container.furnace"));
        m.func_147108_a(gui);
        Slot fuel=container.func_75139_a(1);
        Class<?> shortcut=Class.forName(BASE+"SlotShortcut");
        KeyBinding key=(KeyBinding)read(shortcut,"KEY");
        ok(key.getKey().func_197937_c()==80&&key.getKeyConflictContext().isActive(),"容器 P");
        Field controller=(Field)call(shortcut,"find",gui.getClass(),Class.forName("dev.gegy.whats_that_slot.ui.state.SlotQueryController"));
        Object control=controller.get(gui);
        for(int i=0;i<21;i++)call(control,"tick",fuel,true);
        ok((boolean)call(control,"isActive"),"原官方长按查询");
        call(control,"reset");
        field(gui.getClass(),"field_147006_u").set(gui,fuel);
        MinecraftForge.EVENT_BUS.post(new GuiScreenEvent.KeyboardKeyPressedEvent.Post(gui,80,0,0));
        ok((boolean)call(control,"isActive"),"点按 P 激活官方面板");
        Object window=read(read(control,"state"),"window"),grid=read(window,"slots");
        List<?> choices=(List<?>)read(grid,"items");
        boolean coal=false;
        // 官方 SlotGrid 绘制时逐项取值，懒加载列表的迭代器在首次填充时会改写同一底层列表。
        for(int i=0;i<choices.size();i++){
            Object obj=choices.get(i);
            ItemStack stack=(ItemStack)call(obj,"itemStack");
            if(stack.func_77973_b()==item("minecraft:coal"))coal=true;
            ok(fuel.func_75214_a(stack),"槽位筛选 "+stack);
        }
        ok(coal,"煤可放燃料槽");
        if(choices.size()>25){
            call(window,"mouseScrolled",-1.0);
            ok((int)read(grid,"scrollIndexOffset")>0,"滚动查看");
            call(window,"mouseScrolled",1.0);
        }
        System.out.println("JC_QA UTILITY_SLOT_COUNT "+choices.size());
        // 只改本次测试客户端的界面指针缓存，让真实面板保持展开，不移动桌面鼠标。
        priorX=m.field_71417_B.func_198024_e();priorY=m.field_71417_B.func_198026_f();pointer=true;
        write(m.field_71417_B,"field_198040_e",(gui.getGuiLeft()+fuel.field_75223_e+6.0)*m.func_228018_at_().func_198105_m()/gui.field_230708_k_);
        write(m.field_71417_B,"field_198041_f",(gui.getGuiTop()+fuel.field_75221_f+6.0)*m.func_228018_at_().func_198083_n()/gui.field_230709_l_);
    }
    static void inspect(Minecraft m,int time)throws Exception{
        if(time==64){
            hud=m.field_71474_y.field_74319_N;
            m.field_71474_y.field_74319_N=true;
            test("UTILITY_JEI",()->jei(m));
        }
        if(time==82){
            ok(m.field_71439_g.func_184614_ca().func_77973_b()==item(HOUSE),"客户端已收到图纸");
            item(HOUSE).func_195939_a(new ItemUseContext(m.field_71439_g,Hand.MAIN_HAND,hit()));
            ok(m.field_71462_r!=null&&m.field_71462_r.getClass().getSimpleName().equals("GuiStartHouseChooser"),"打开原作者界面");
            ok(button(m.field_71462_r,"经典自定义房屋")!=null,"进入经典设计");
        }
        if(time==115){
            shot(m,time);
            button(m.field_71462_r,"经典自定义房屋").func_230930_b_();
            Screen options=m.field_71462_r;
            for(String name:new String[]{"宽度","木墙","地板","屋顶","屋顶","平顶","矿井"})button(options,name).func_230930_b_();
            Object d=read(options,"d");
            ok((int)read(d,"width")==10&&(int)read(d,"roof")==2&&(int)read(d,"flags")==63,"选项切换");
        }
        if(time==133){
            shot(m,time);
            button(m.field_71462_r,"建造并消耗图纸").func_230930_b_();
        }
        if(time==170){
            shot(m,time);
            ok(m.field_71441_e.func_180495_p(base).func_177230_c()==block("minecraft:bricks"),"客户端同步红砖房");
        }
        if(time==192)test("UTILITY_SLOT",()->slots(m));
        if(time==224){
            shot(m,time);
            if(pointer){
                write(m.field_71417_B,"field_198040_e",priorX);write(m.field_71417_B,"field_198041_f",priorY);
                pointer=false;
            }
            call(call(runtime(),"getRecipesGui"),"show",focus("OUTPUT","minecraft:crafting_table"));
        }
        if(time==243){
            shot(m,time);
            try{ok(m.field_71462_r!=null&&m.field_71462_r.getClass().getName().contains("RecipesGui"),"打开 JEI 配方图");}
            finally{m.func_147108_a(null);m.field_71474_y.field_74319_N=hud;}
        }
    }
}

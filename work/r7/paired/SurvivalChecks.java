package local.test;

import static local.test.Checks.*;
import java.util.*;
import net.minecraft.block.*;
import net.minecraft.client.Minecraft;
import net.minecraft.command.CommandSource;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.entity.*;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.*;
import net.minecraft.inventory.container.Container;
import net.minecraft.item.*;
import net.minecraft.item.crafting.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.potion.*;
import net.minecraft.tileentity.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.Difficulty;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.items.*;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.fluids.capability.*;

public final class SurvivalChecks {
    static final String J="jurassic_survival:",T="toughasnails:",W="waterstrainer:",C="cookingforblockheads:";
    static Class<?> type(String name)throws Exception{return Class.forName("local.survival."+name);}
    static void put(ServerWorld w,BlockPos p,String id){Block b=block(id);ok(b!=null&&b!=Blocks.field_150350_a,"未注册 "+id);w.func_175656_a(p,b.func_176223_P());}
    // removeBlock 会保留该位置的流体，水会从高处渗进其他联测场地。
    static void clear(ServerWorld w,BlockPos p){if(!w.func_175623_d(p))w.func_175656_a(p,Blocks.field_150350_a.func_176223_P());}
    static void tick(Object block,int n){for(int i=0;i<n;i++)((ITickableTileEntity)block).func_73660_a();}
    // 同一测试存档会留有其他专场的高空布景。先找整块未占用、上方无遮盖的试验区域。
    static BlockPos openArea(ServerWorld w,BlockPos origin){
        for(int y:new int[]{244,250,253})for(int dz:new int[]{0,7,-7,14,-14}){
            BlockPos c=new BlockPos(origin.func_177958_n(),y,origin.func_177952_p()+dz);
            boolean open=true;
            for(int z=-3;z<=3&&open;z++)for(int x=-3;x<=3;x++){
                if(w.func_201676_a(net.minecraft.world.gen.Heightmap.Type.WORLD_SURFACE,c.func_177958_n()+x,c.func_177952_p()+z)>y){open=false;break;}
            }
            if(open)return c;
        }
        throw new AssertionError("没有可用的露天测试区域");
    }
    static void run(ServerWorld w,PlayerEntity p){
        boolean creative=p.field_71075_bZ.field_75098_d;
        float hp=p.func_110143_aJ();ItemStack held=p.func_184614_ca();
        BlockPos pos=openArea(w,p.func_233580_cy_());
        try{
            p.field_71075_bZ.field_75098_d=false;
            test("SURVIVAL_PAM",()->pam(w));
            test("SURVIVAL_GARDENS",()->wildGardens(w,p));
            test("SURVIVAL_HARVEST",()->harvestRecipes(w));
            test("SURVIVAL_PANTRY",()->pantry(w));
            test("SURVIVAL_PRESS",()->press(w,pos));
            test("SURVIVAL_APIARY",()->apiary(w,pos));
            test("SURVIVAL_TRAPS",()->trap(w,pos));
            test("SURVIVAL_MARKET",()->market(w,pos));
            test("SURVIVAL_KITCHEN",()->kitchen(w,p,pos));
            test("SURVIVAL_KITCHEN_PAM",()->kitchenPam(w,p,pos));
            test("SURVIVAL_STRAINER",()->water(w,pos));
            test("SURVIVAL_HEALTH",()->hearts(w,p));
            test("SURVIVAL_WEATHER",()->weather(w,p,pos));
            test("SURVIVAL_TAN_COMMANDS",()->commands(w,(ServerPlayerEntity)p));
            test("SURVIVAL_WINTER",()->winter(w,pos));
            test("SURVIVAL_PROGRESS",()->progress(w,p));
            test("SURVIVAL_OLD_THIRST",()->oldThirst(w,p));
            test("SURVIVAL_WILD_WINTER",()->wildWinter(w,p));
            test("SURVIVAL_DRINKS",()->drinks(w,p,pos));
            test("SURVIVAL_FREEZE",()->frost(w,p,pos));
        }finally{
            p.field_71075_bZ.field_75098_d=creative;p.func_70606_j(hp);p.func_184611_a(Hand.MAIN_HAND,held);
            for(int dy=0;dy<=2;dy++)for(int x=-3;x<=3;x++)clear(w,pos.func_177982_a(x,dy,0));
            for(int dz=-2;dz<=2;dz++)clear(w,pos.func_177982_a(0,0,dz));
        }
    }
    static ItemStack recipe(ServerWorld w,String id,ItemStack...input){
        IRecipe<?> r=w.func_199532_z().func_215367_a(new ResourceLocation(id)).orElseThrow(()->new AssertionError("缺配方 "+id));
        if(input.length==0)return r.func_77571_b();
        CraftingInventory grid=new CraftingInventory(new Container(null,-1){public boolean func_75145_c(PlayerEntity p){return false;}},3,3);
        for(int i=0;i<input.length;i++)grid.func_70299_a(i,input[i]);
        ICraftingRecipe c=(ICraftingRecipe)r;
        ok(c.func_77569_a(grid,w),"配方不匹配 "+id+" 输入 "+java.util.Arrays.toString(input));
        return c.func_77572_b(grid);
    }
    static void pantry(ServerWorld w){
        String h=J+"harvest/",f=J+"pantry/",core="pamhc2foodcore:",ex="pamhc2foodextended:",m="minecraft:";
        ItemStack firm=stack(ex+"firmtofuitem"),soft=stack(ex+"silkentofuitem"),soy=stack(ex+"soymilkitem"),honey=stack(J+"honeyitem");
        ok(recipe(w,h+"hamburgeritem",stack(core+"skilletitem"),firm,stack(core+"toastitem")).func_77973_b()==item(J+"hamburgeritem"),"老豆腐替代生牛肉");
        ok(recipe(w,h+"mayoitem",firm,stack(core+"juiceritem"),stack(J+"mortarandpestleitem")).func_77973_b()==item(J+"mayoitem"),"老豆腐替代鸡蛋");
        ok(recipe(w,h+"fishlettucewrapitem",firm,stack(core+"cuttingboarditem"),stack("pamhc2crops:lettuceitem")).func_77973_b()==item(ex+"fishlettucewrapitem"),"老豆腐替代熟鱼");
        // 骨汤、肉汤、蔬菜汤是三条独立的旧方。豆腐只属于第二条的生肉替代组。
        for(int n=0;n<4;n++){
            String suffix=n==0?"":n==3?"_3":"_2";
            ItemStack base=n==0?stack(m+"bone"):n==1?firm:n==2?stack(m+"beef"):stack("pamhc2crops:cornitem");
            ItemStack soup=recipe(w,h+"stockitem"+suffix,base,stack(core+"potitem"));
            ok(soup.func_77973_b()==item(core+"stockitem")&&soup.func_190916_E()==3,"旧式高汤原料 "+base);
        }
        ok(recipe(w,h+"chocolateicecreamitem",soft,stack(core+"mixingbowlitem"),stack(core+"cocoapowderitem")).func_77973_b()==item(core+"chocolateicecreamitem"),"嫩豆腐替代冰淇淋");
        ok(recipe(w,h+"butteritem",soft,stack(core+"saucepanitem"),stack(core+"saltitem")).func_77973_b()==item(core+"butteritem"),"嫩豆腐替代奶油");
        ok(recipe(w,h+"heavycreamitem",soy,stack(core+"mixingbowlitem"),stack(J+"mortarandpestleitem")).func_77973_b()==item(J+"heavycreamitem"),"豆奶替代牛奶");
        ok(recipe(w,h+"pumpkinbreaditem",honey,stack(core+"bakewareitem"),stack(m+"pumpkin"),stack(core+"doughitem")).func_77973_b()==item(core+"pumpkinbreaditem"),"蜂蜜替代糖");
        ItemStack flour=stack(core+"flouritem");
        ok(recipe(w,f+"cake",soy,soy,soy,honey,firm,honey,flour,stack(m+"wheat"),flour).func_77973_b()==item(m+"cake"),"混合原料蛋糕");
        String extra=f+"substitutions/";
        ok(recipe(w,extra+"1_applepieitem",honey,stack(core+"bakewareitem"),stack(m+"apple"),stack(core+"doughitem")).func_77973_b()==item(core+"applepieitem"),"官方苹果派的蜂蜜旧方");
        ok(recipe(w,extra+"32_gardensoupitem",stack(core+"potitem"),stack("pamhc2crops:cornitem"),stack("pamhc2crops:soybeanitem"),stack(core+"stockitem")).func_77973_b()==item(ex+"gardensoupitem"),"玉米及大豆同作旧式蔬菜");
        ok(recipe(w,extra+"83_baconandeggsitem",firm,firm,stack(core+"skilletitem")).func_77973_b()==item(core+"baconandeggsitem"),"两份老豆腐替代猪肉和蛋");
        ok(recipe(w,extra+"84_baconandeggsitem",stack(m+"egg"),firm,stack(core+"skilletitem")).func_77973_b()==item(core+"baconandeggsitem"),"用蛋和豆腐替代猪肉");
        ok(recipe(w,h+"citrussaladitem",stack(core+"cuttingboarditem"),stack("pamhc2trees:orangeitem"),stack("pamhc2crops:lettuceitem")).func_77973_b()==item(ex+"citrussaladitem"),"橙子作旧式柑橘");
        int routes=0;
        for(IRecipe<?> r:w.func_199532_z().func_199510_b())if(r.func_199560_c().toString().startsWith(extra)){
            routes++;
            for(Ingredient ingredient:r.func_192400_c())ok(ingredient.func_193365_a().length>0,"旧替代缺原料 "+r.func_199560_c());
        }
        ok(routes==84,"旧替代入口数量 "+routes);
        ok(!firm.func_77973_b().getTags().contains(new ResourceLocation("forge:egg")),"全局鸡蛋标签不受影响");
        IRecipe<?> bait=w.func_199532_z().func_215367_a(new ResourceLocation(h+"fishtrapbaititem")).get();
        for(Ingredient i:bait.func_192400_c())ok(!i.test(firm),"生鱼诱饵不能用老豆腐");
        for(String metal:new String[]{"iron","copper"}){
            ItemStack ingot=stack((metal.equals("iron")?m:"tconstruct:")+metal+"_ingot");
            ItemStack stick=stack(m+"stick"),empty=ItemStack.field_190927_a;
            ok(recipe(w,f+"skillet_"+metal,ingot,empty,empty,empty,ingot,empty,empty,empty,stick).func_77973_b()==item(core+"skilletitem"),"平底锅 "+metal);
            ok(recipe(w,f+"pot_"+metal,stick,ingot,ingot,empty,ingot,ingot).func_77973_b()==item(core+"potitem"),"锅 "+metal);
            ok(recipe(w,f+"saucepan_"+metal,ingot,empty,empty,stick).func_77973_b()==item(core+"saucepanitem"),"炖锅 "+metal);
            ok(recipe(w,f+"cuttingboard_"+metal,ingot,empty,empty,empty,stick,empty,empty,empty,stack(m+"oak_planks")).func_77973_b()==item(core+"cuttingboarditem"),"砧板 "+metal);
            if(metal.equals("copper")){
                ItemStack piston=stack(m+"piston");
                ok(recipe(w,f+"presser_copper",ingot,piston,ingot,ingot,empty,ingot,ingot,piston,ingot).func_77973_b()==item(J+"presser"),"铜压榨机");
            }
        }
        ItemStack brick=stack(m+"nether_brick");
        ok(recipe(w,f+"bakeware",brick,brick,brick,brick,ItemStack.field_190927_a,brick,brick,brick,brick).func_77973_b()==item(core+"bakewareitem"),"下界砖制烤盘");
        ok(recipe(w,f+"juicer",stack(m+"stone"),ItemStack.field_190927_a,ItemStack.field_190927_a,stack(m+"stone_pressure_plate")).func_77973_b()==item(core+"juiceritem"),"石压板榨汁器");
    }
    static void harvestRecipes(ServerWorld w)throws Exception{
        String h=J+"harvest/",core="pamhc2foodcore:";
        int count=0;
        List<String> empty=new ArrayList<>();
        for(IRecipe<?> r:w.func_199532_z().func_199510_b()){
            if(!r.func_199560_c().toString().startsWith(h))continue;
            count++;
            for(Ingredient ingredient:r.func_192400_c())if(ingredient.func_193365_a().length==0)empty.add(r.func_199560_c().toString());
        }
        ok(count==491,"补充食谱数量 "+count);
        ok(empty.isEmpty(),"原料标签为空 "+empty.subList(0,Math.min(7,empty.size())));
        ok(recipe(w,h+"applejuiceitem",stack(core+"juiceritem"),stack("minecraft:apple")).func_77973_b()==item(core+"applejuiceitem"),"旧版单苹果榨汁");
        ItemStack burger=recipe(w,h+"hamburgeritem",stack(core+"skilletitem"),stack("minecraft:beef"),stack(core+"toastitem"));
        ok(burger.func_77973_b()==item(J+"hamburgeritem")&&burger.func_77973_b().func_219967_s().func_221466_a()>0,"旧汉堡");
        ok(recipe(w,h+"grainbaititem",stack("minecraft:string"),stack("pamhc2crops:riceitem"),stack("pamhc2crops:riceitem"),stack("pamhc2crops:riceitem")).func_190916_E()==4,"谷物饵产量");
        ok(recipe(w,h+"fishtrapbaititem",stack("minecraft:string"),stack(J+"tunarawitem"),stack("minecraft:cod"),stack("minecraft:salmon")).func_190916_E()==4,"新旧生鱼通用");
        ItemStack cream=recipe(w,h+"heavycreamitem",stack(core+"mixingbowlitem"),stack("minecraft:milk_bucket"),stack(J+"mortarandpestleitem"));
        ok(cream.func_77973_b()==item(J+"heavycreamitem"),"冲突配方用研钵区分");
        ok(recipe(w,h+"serve_teaitem",stack("pamhc2crops:hotteaitem"),stack(J+"mortarandpestleitem")).func_77973_b()==item(J+"teaitem"),"热茶转旧版茶");
        ItemStack tool=stack(J+"mortarandpestleitem");ok(tool.hasContainerItem()&&tool.getContainerItem().func_77973_b()==tool.func_77973_b(),"研钵配方返还");
        for(String n:new String[]{"apiary","presser","groundtrap","watertrap","market"})ok(recipe(w,J+n).func_77973_b()==item(J+n),"设备配方 "+n);
        for(String n:new String[]{"bambooshoot","curryleaf","seaweed"}){
            ok(block(J+n) instanceof CropsBlock,"作物 "+n);
            ok(recipe(w,J+n+"seeditem",stack(J+n+"item")).func_77973_b()==item(J+n+"seeditem"),"取种 "+n);
        }
        for(String n:new String[]{"cherrycheesecake","redvelvetcake"})ok(block(J+n) instanceof CakeBlock,"可放置的蛋糕 "+n);
    }
    static IItemHandler handler(TileEntity t){return t.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY).orElseThrow(AssertionError::new);}
    static void press(ServerWorld w,BlockPos pos)throws Exception{
        put(w,pos,J+"presser");TileEntity tile=w.func_175625_s(pos);
        IItemHandler io=handler(tile);
        ok(io.getSlots()==3&&!io.isItemValid(0,stack("minecraft:stone")),"压榨机输入限制");
        Map<?,?> map=(Map<?,?>)read(type("Farmstead"),"PRESS");
        ok(map.size()==41,"压榨配方 "+map.size());
        for(Map.Entry<?,?> e:map.entrySet()){
            String raw=(String)e.getKey();String[] products=(String[])e.getValue();
            ok(io.insertItem(0,stack(raw),false).func_190926_b(),"压榨进料 "+raw);
            tick(tile,124);
            ok(!io.getStackInSlot(0).func_190926_b()&&io.getStackInSlot(1).func_190926_b(),"未提前压榨 "+raw);
            if(raw.equals("minecraft:apple")){
                CompoundNBT saved=tile.func_189515_b(new CompoundNBT());
                write(tile,"progress",0);
                tile.func_230337_a_(w.func_180495_p(pos),saved);
                ok((int)read(tile,"progress")==124,"压榨进度存读");
            }
            tick(tile,1);
            ok(io.getStackInSlot(0).func_190926_b(),"压榨原料消耗 "+raw);
            for(int i=0;i<products.length;i++){
                ItemStack output=io.extractItem(i+1,1,false);
                ok(!output.func_190926_b()&&output.func_77973_b()==item(products[i]),"压榨产物 "+raw+" "+products[i]);
            }
        }
        io.insertItem(0,stack("minecraft:oak_log"),false);tick(tile,125);
        ok(io.extractItem(1,1,false).func_77973_b()==item("minecraft:paper"),"压木制纸");
        clear(w,pos);
    }
    static void apiary(ServerWorld w,BlockPos pos)throws Exception{
        put(w,pos,J+"apiary");TileEntity tile=w.func_175625_s(pos);
        IItemHandler io=handler(tile);
        ItemStack queen=stack(J+"queenbeeitem");
        ok(queen.func_77958_k()==18&&io.insertItem(0,queen,false).func_190926_b(),"蜂后耐久、入箱");
        int time=(int)call(tile,"duration","apiary");
        BlockPos flower=pos.func_177982_a(1,0,0);
        put(w,flower,"minecraft:poppy");
        int faster=(int)call(tile,"duration","apiary");
        ok(faster<time,"花朵加速养蜂");clear(w,flower);
        tick(tile,time*18);
        ItemStack spent=io.extractItem(0,1,false);
        ok(spent.func_77952_i()==18,"蜂后耗尽 "+spent.func_77952_i());
        int amount=0;boolean grub=false;
        for(int i=1;i<io.getSlots();i++){
            ItemStack output=io.extractItem(i,64,false);amount+=output.func_190916_E();
            if(output.func_77973_b()==item(J+"grubitem"))grub=true;
        }
        ok(amount==18&&grub,"十八轮出料、保底幼虫 "+amount);
        ItemStack jelly=recipe(w,J+"royaljellyitem",spent);
        ok(jelly.func_77973_b()==item(J+"royaljellyitem"),"枯竭蜂后转蜂王浆");
        ItemStack next=recipe(w,J+"harvest/queenbeeitem",jelly,stack(J+"grubitem"));
        ok(next.func_77973_b()==item(J+"queenbeeitem")&&next.func_77952_i()==0,"幼虫培育新蜂后");
        clear(w,pos);
    }
    static void trap(ServerWorld w,BlockPos pos)throws Exception{
        int[][] coords={{0,-2},{0,-1},{0,1},{0,2},{1,0}};
        for(boolean wet:new boolean[]{false,true}){
            String kind=wet?"watertrap":"groundtrap",terrain=wet?"minecraft:water":"minecraft:dirt";
            put(w,pos,J+kind);TileEntity tile=w.func_175625_s(pos);IItemHandler io=handler(tile);
            try{
                ok(!io.isItemValid(0,stack(J+(wet?"grainbaititem":"fishtrapbaititem"))),"拒绝错误饵料");
                io.insertItem(0,stack(J+(wet?"fishtrapbaititem":"grainbaititem")),false);
                for(int i=0;i<4;i++)put(w,pos.func_177982_a(coords[i][0],0,coords[i][1]),terrain);
                tick(tile,22);
                ok((int)read(tile,"goal")==0&&(int)read(tile,"progress")==0,"不足五格停工 "+kind);
                put(w,pos.func_177982_a(1,0,0),terrain);
                int duration=(int)call(tile,"duration",kind);
                ok(duration>0,"五格启动 "+kind);tick(tile,duration+20);
                ok(io.getStackInSlot(0).func_190926_b()&&!io.extractItem(1,1,false).func_190926_b(),"实际捕获 "+kind);
            }finally{
                for(int[] coord:coords)clear(w,pos.func_177982_a(coord[0],0,coord[1]));
                clear(w,pos);
            }
        }
    }
    static void market(ServerWorld w,BlockPos pos)throws Exception{
        put(w,pos,J+"market");
        java.lang.reflect.Constructor<?> constructor=type("FarmMarket").getDeclaredConstructor(net.minecraft.world.World.class,BlockPos.class);
        constructor.setAccessible(true);
        MerchantOffers offers=((net.minecraft.entity.merchant.IMerchant)constructor.newInstance(w,pos)).func_213706_dY();
        ok(offers.size()>120&&offers.size()<256,"市场货物 "+offers.size());
        Map<String,Integer> costs=new HashMap<>();
        for(MerchantOffer offer:offers){
            ItemStack cost=offer.func_222205_b(),product=offer.func_222200_d(),wallet=cost.func_77946_l();
            ok(cost.func_77973_b()==Items.field_151166_bC&&offer.func_222215_b(wallet,ItemStack.field_190927_a)&&wallet.func_190926_b(),"绿宝石结算");
            costs.put(product.func_77973_b().getRegistryName().toString(),cost.func_190916_E());
        }
        ok(costs.get(J+"seaweedseeditem")==1&&costs.get("pamhc2trees:almond_sapling")==3&&costs.get("minecraft:bone_meal")==3&&costs.get("minecraft:cow_spawn_egg")==9&&costs.get("minecraft:horse_spawn_egg")==12,"市场售价");
        clear(w,pos);
    }
    static void wildGardens(ServerWorld w,PlayerEntity player) throws Exception{
        BlockPos base=openArea(w,player.func_233580_cy_());
        BlockPos pos=base.func_177984_a();
        net.minecraftforge.common.util.FakePlayer actor=new net.minecraftforge.common.util.FakePlayer(w,
            new com.mojang.authlib.GameProfile(UUID.fromString("6a0f0aea-c6ec-4c33-acb5-d061a0679651"),"GardenTest"));
        actor.func_70012_b(pos.func_177958_n()+.5,pos.func_177956_o(),pos.func_177952_p()+.5,0,0);
        Set<Item> found=new HashSet<>();
        ItemStack silk=stack("minecraft:iron_hoe");
        silk.func_77966_a(net.minecraft.enchantment.Enchantments.field_185306_r,1);
        for(String key:"arid frost shaded soggy tropical windy".split(" ")){
            Block garden=block("pamhc2crops:"+key+"garden");
            BlockState state=garden.func_176223_P();
            actor.func_226284_e_(true);
            List<ItemStack> whole=Block.func_220077_a(state,w,pos,null,actor,ItemStack.field_190927_a);
            actor.func_226284_e_(false);
            ok(whole.size()==1&&whole.get(0).func_77973_b()==garden.func_199767_j(),"潜行移栽 "+key+" "+whole);
            List<ItemStack> careful=Block.func_220077_a(state,w,pos,null,actor,silk);
            ok(careful.size()==1&&careful.get(0).func_77973_b()==garden.func_199767_j(),"精准采集 "+key);
            int trials=key.equals("soggy")||key.equals("tropical")?160:3;
            for(int n=0;n<trials;n++){
                List<ItemStack> drops=Block.func_220077_a(state,w,pos,null,actor,ItemStack.field_190927_a);
                Set<Item> unique=new HashSet<>();
                for(ItemStack s:drops)unique.add(s.func_77973_b());
                ok(unique.size()==drops.size(),"不应重复掉落 "+key+" "+drops);
                if(key.equals("arid"))ok(unique.contains(item("pamhc2crops:cactusfruititem")),"干旱园仙人掌果");
                else ok(unique.size()==3,"旧版三种掉落 "+key+" "+drops);
                found.addAll(unique);
            }
        }
        for(String crop:new String[]{"bambooshootitem","curryleafitem","seaweeditem"})
            ok(found.contains(item(J+crop)),"野生菜园遗漏 "+crop);
        List<ItemStack> unrelated=Block.func_220077_a(block("minecraft:dirt").func_176223_P(),w,pos,null,actor,ItemStack.field_190927_a);
        ok(unrelated.size()==1&&unrelated.get(0).func_77973_b()==item("minecraft:dirt"),"菜园逻辑不能改变泥土");
        java.lang.reflect.Method spread=type("WildGardens").getMethod("spread",ServerWorld.class,BlockPos.class,Random.class);
        BlockPos gap=pos.func_177982_a(1,0,0);
        try {
            for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++){
                BlockPos soil=base.func_177982_a(dx,0,dz);
                put(w,soil,"minecraft:grass_block");
                if(!soil.func_177984_a().equals(gap))put(w,soil.func_177984_a(),"pamhc2crops:tropicalgarden");
            }
            // 前四次尝试原点，最后一次指向东面的唯一空位。
            Random path=new Random(42){int attempt;@Override public int nextInt(int limit){return limit==3?(++attempt==9?2:1):0;}};
            ok(!(boolean)spread.invoke(null,w,pos,path)&&w.func_175623_d(gap),"八株时应停止蔓延 "+pos);
            clear(w,pos.func_177982_a(-1,0,0));
            ok((boolean)spread.invoke(null,w,pos,path)&&w.func_180495_p(gap).func_177230_c()==block("pamhc2crops:tropicalgarden"),"七株时蔓延 "+pos);
        } finally {
            for(int dy=1;dy>=0;dy--)for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++)clear(w,base.func_177982_a(dx,dy,dz));
        }
    }
    static void pam(ServerWorld w){
        String food="pamhc2foodcore:",crop="pamhc2crops:",tree="pamhc2trees:",more="pamhc2foodextended:";
        ok(recipe(w,crop+"tomatoseeditem",stack(crop+"tomatoitem")).func_77973_b()==item(crop+"tomatoseeditem"),"番茄取种");
        ok(recipe(w,tree+"almond_sapling").func_77973_b()==item(tree+"almond_sapling"),"杏仁树苗");
        ItemStack juice=recipe(w,food+"applejuiceitem",stack(food+"juiceritem"),stack("minecraft:apple"),stack("minecraft:apple"));
        ok(juice.func_77973_b()==item(food+"applejuiceitem")&&juice.func_77973_b().func_219967_s()!=null,"苹果汁");
        ItemStack meal=recipe(w,more+"broccolimacitem",stack(food+"potitem"),stack(food+"pastaitem"),stack(food+"cheeseitem"),stack(crop+"broccoliitem"));
        ok(meal.func_77973_b()==item(more+"broccolimacitem")&&meal.func_77973_b().func_219967_s().func_221466_a()>0,"西兰花通心粉");
        for(String name:new String[]{"aridgarden","frostgarden","shadedgarden","soggygarden","tropicalgarden","windygarden"})
            ok(block(crop+name)!=null&&block(crop+name)!=Blocks.field_150350_a,"花园 "+name);
    }
    // 一个测试刻内反复换机器，手动先发方块，避免烤箱的库存更新先于其所在区块抵达。
    static void sync(ServerWorld w,PlayerEntity p,BlockPos a){
        if(p instanceof ServerPlayerEntity)((ServerPlayerEntity)p).field_71135_a.func_147359_a(new net.minecraft.network.play.server.SChangeBlockPacket(w,a));
    }
    static void kitchen(ServerWorld w,PlayerEntity p,BlockPos a)throws Exception{
        for(String n:new String[]{"oven","fridge","sink","cooking_table","recipe_book_smelting"})recipe(w,C+n);
        put(w,a,C+"sink");sync(w,p,a);
        TileEntity sink=w.func_175625_s(a);
        IFluidHandler handler=sink.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY).orElseThrow(AssertionError::new);
        for(int i=0;i<18;i++)ok(handler.drain(1000,IFluidHandler.FluidAction.EXECUTE).getAmount()==1000,"水槽持续供水");
        clear(w,a);put(w,a,C+"cow_jar");sync(w,p,a);TileEntity cow=w.func_175625_s(a);tick(cow,20);
        ok((float)call(cow,"getMilkAmount")==10,"奶牛罐产量");
        clear(w,a);put(w,a,C+"fridge");sync(w,p,a);TileEntity fridge=w.func_175625_s(a);
        IItemHandler slots=(IItemHandler)call(fridge,"getItemHandler");
        ok(slots.getSlots()==27&&slots.insertItem(0,stack("pamhc2foodcore:applejuiceitem"),false).func_190926_b(),"冰箱接收苹果汁");
        ok(slots.extractItem(0,1,false).func_77973_b()==item("pamhc2foodcore:applejuiceitem"),"冰箱出料");
        clear(w,a);put(w,a,C+"oven");sync(w,p,a);TileEntity oven=w.func_175625_s(a);
        IItemHandler input=(IItemHandler)call(oven,"getInputHandler"),fuel=(IItemHandler)call(oven,"getItemHandlerFuel"),output=(IItemHandler)read(oven,"itemHandlerOutput");
        ok(input.insertItem(0,stack("totemic:buffalo_meat"),false).func_190926_b(),"烤箱接入野牛肉");
        ok(fuel.insertItem(0,stack("minecraft:coal"),false).func_190926_b(),"烤箱燃料");
        tick(oven,225);
        ok(output.extractItem(0,1,false).func_77973_b()==item("totemic:buffalo_cooked_meat"),"免油烤制与自动取出");clear(w,a);sync(w,p,a);
    }
    static void kitchenPam(ServerWorld w,PlayerEntity p,BlockPos a)throws Exception{
        Class<?> registry=Class.forName("net.blay09.mods.cookingforblockheads.registry.CookingRegistry");
        ok((boolean)call(registry,"isToolItem",stack(J+"mortarandpestleitem")),"厨房接受旧研钵");
        for(String key:new String[]{J+"heavycreamitem",J+"oliveoilitem",J+"mayoitem","pamhc2foodextended:groundcinnamonitem"})
            ok((boolean)call(registry,"isNonFoodRecipe",stack(key)),"厨房配料 "+key);
        ItemStack oil=stack(J+"oliveoilitem");
        ok((int)call(registry,"getOvenFuelTime",oil)==1600&&oil.getBurnTime()==1600,"旧橄榄油燃料值");
        try{
            put(w,a,C+"oven");sync(w,p,a);
            TileEntity oven=w.func_175625_s(a);
            IItemHandler input=(IItemHandler)call(oven,"getInputHandler"),fuel=(IItemHandler)call(oven,"getItemHandlerFuel"),output=(IItemHandler)read(oven,"itemHandlerOutput");
            ok(input.insertItem(0,stack(J+"turkeyrawitem"),false).func_190926_b(),"旧火鸡肉进烤箱");
            ok(fuel.insertItem(0,oil,false).func_190926_b(),"橄榄油进燃料槽");tick(oven,225);
            ok(output.extractItem(0,1,false).func_77973_b()==item(J+"turkeycookeditem"),"橄榄油烤火鸡");
            clear(w,a);put(w,a,C+"toaster");sync(w,p,a);
            TileEntity toaster=w.func_175625_s(a);
            IItemHandler bread=(IItemHandler)call(toaster,"getItemHandler");
            ok(bread.insertItem(0,stack("minecraft:bread"),false).func_190926_b(),"面包进烤面包机");
            call(toaster,"setActive",true);tick(toaster,1200);
            List<net.minecraft.entity.item.ItemEntity> all=w.func_175647_a(net.minecraft.entity.item.ItemEntity.class,new AxisAlignedBB(a).func_186662_g(1),
                entity->entity.func_92059_d().func_77973_b()==item("pamhc2foodcore:toastitem"));
            ok(all.size()==1&&bread.getStackInSlot(0).func_190926_b(),"烤面包机弹出吐司");
            all.get(0).func_70106_y();
        }finally{clear(w,a);sync(w,p,a);}
    }
    static void water(ServerWorld w,BlockPos a)throws Exception{
        clear(w,a);clear(w,a.func_177984_a());put(w,a,W+"strainer_base");
        TileEntity strainer=w.func_175625_s(a);ItemStackHandler slots=(ItemStackHandler)read(strainer,"inv");
        String[] names={"strainer_survivalist","strainer_survivalist_solid","strainer_survivalist_reinforced"};
        for(int i=0;i<names.length;i++){
            ItemStack s=stack(W+names[i]);int dur=s.func_77958_k();
            ok(dur==new int[]{180,1080,8640}[i],"滤网耐久 "+names[i]+" "+dur);
        }
        ok((int)read(strainer,"maxIdleTime")==400,"初始 20 秒");
        slots.setStackInSlot(0,stack(W+names[0]));
        tick(strainer,401);ok(slots.getStackInSlot(0).func_77952_i()==0,"离水不消耗");
        put(w,a.func_177984_a(),"minecraft:water");
        int duration=(int)read(strainer,"maxIdleTime");
        tick(strainer,duration);
        ok(slots.getStackInSlot(0).func_77952_i()==1,"入水后消耗一次耐久");
        boolean caught=false;
        for(int i=1;i<=27;i++)if(!slots.extractItem(i,64,false).func_190926_b())caught=true;
        ok(caught,"滤水器实际出料");
        for(boolean tight:new boolean[]{true,false})for(int i=0;i<3;i++){
            String id=J+"strainer_survivalist_"+(tight?"tight":"wide")+new String[]{"","_solid","_reinforced"}[i];
            ItemStack net=stack(id);ok(net.func_77958_k()==new int[]{180,1080,8640}[i],"旧滤网耐久 "+id);
            ok(slots.isItemValid(0,net),"官方基座接受旧网 "+id);
            slots.setStackInSlot(0,net);write(strainer,"curIdleTime",(int)read(strainer,"maxIdleTime")-1);
            tick(strainer,1);ok(net.func_77952_i()==1,"旧滤网实际收获 "+id);
            Object table=read(net.func_77973_b(),"LOOT_TABLE");
            List<?> all=(List<?>)call(table,"getLootTableAsList",true);
            ok(all.size()==(tight?4:8),"旧掉落表 "+id+" "+all.size());
            for(int k=1;k<=27;k++)slots.extractItem(k,64,false);
        }
        slots.setStackInSlot(0,ItemStack.field_190927_a);
        clear(w,a.func_177984_a());clear(w,a);
    }
    static void hearts(ServerWorld w,PlayerEntity p)throws Exception{
        Class<?> s=type("Survival");UUID life=(UUID)read(s,"LIFE");double previous=(double)call(s,"value",p,life);
        try{
            call(s,"modifier",p,life,0d);call(s,"adjust",p,Difficulty.PEACEFUL);
            float normal=p.func_110138_aP();
            for(Difficulty diff:Difficulty.values()){
                call(s,"adjust",p,diff);
                ok(p.func_110138_aP()==normal-new int[]{0,6,10,14}[diff.ordinal()],"起始血量 "+diff);
            }
            call(s,"adjust",p,w.func_175659_aa());float old=p.func_110138_aP();
            if(old<normal){
                ItemStack crystal=stack(J+"lifeblood_crystal");p.func_184611_a(Hand.MAIN_HAND,crystal);
                crystal.func_77973_b().func_77659_a(w,p,Hand.MAIN_HAND);
                ok(crystal.func_190926_b()&&p.func_110138_aP()==old+2,"水晶补心");
                call(s,"adjust",p,Difficulty.PEACEFUL);ok(p.func_110138_aP()==normal,"和平模式上限");
                call(s,"adjust",p,w.func_175659_aa());ok(p.func_110138_aP()==old+2,"切换难度保留已补心");
            }
        }finally{call(s,"modifier",p,life,previous);call(s,"adjust",p,w.func_175659_aa());}
    }
    static void progress(ServerWorld w,PlayerEntity p)throws Exception{
        Class<?> c=type("TrailProgress");
        for(String name:new String[]{"thirst_quencher","thirst_ender","campfire_song","life_or_death","into_ice","hot_or_cold","that_time_of_year","year_one"}){
            net.minecraft.advancements.Advancement goal=w.func_73046_m().func_191949_aK().func_192778_a(new ResourceLocation(J+"trail/"+name));
            ok(goal!=null,"生存进度注册 "+name);
            if(name.equals("campfire_song"))ok(((ServerPlayerEntity)p).func_192039_O().func_192747_a(goal).func_192105_a(),"点燃营火实际授予");
        }
        for(String[] pair:new String[][]{{T+"empty_canteen","thirst_quencher"},{J+"juice_apple","thirst_ender"},{J+"thermometer","hot_or_cold"},{J+"season_clock","that_time_of_year"}}){
            ok(pair[1].equals(call(c,"creation",stack(pair[0]))),"成就制作对应 "+pair[0]);
        }
        ok(!(boolean)call(c,"fullYear",1439999,1440000)&&(boolean)call(c,"fullYear",1440000,1440000),"全年存活门槛");
    }
    static void winter(ServerWorld w,BlockPos a)throws Exception{
        Class<?> crops=type("WinterCrops");
        BlockPos plant=a.func_177984_a(),roof=plant.func_177984_a(),coil=plant.func_177982_a(1,0,0),power=plant.func_177982_a(2,0,0);
        try{
            recipe(w,"sereneseasons:calendar");recipe(w,"sereneseasons:season_sensor");
            ItemStack q=stack("minecraft:quartz"),g=stack("minecraft:glass"),slab=stack("minecraft:cobblestone_slab"),empty=ItemStack.field_190927_a;
            ItemStack clock=recipe(w,J+"season_clock",empty,q,empty,q,stack("minecraft:redstone"),q,empty,q,empty);
            ok(clock.func_77973_b()==item(J+"season_clock"),"旧季节钟");
            ok(recipe(w,J+"season_sensor_legacy",g,g,g,q,clock,q,slab,slab,slab).func_77973_b()==item("sereneseasons:season_sensor"),"旧钟合成官方季节传感器");
            ItemStack iron=stack("minecraft:iron_ingot"),cobble=stack("minecraft:cobblestone");
            ok(recipe(w,J+"rain_collector_legacy",iron,stack("minecraft:iron_bars"),iron,cobble,empty,cobble,cobble,cobble,cobble).func_77973_b()==item(T+"rain_collector"),"旧配方集雨器");
            for(String key:new String[]{"minecraft:wheat","minecraft:carrots","minecraft:potatoes","minecraft:beetroots"})
                ok((boolean)call(crops,"ordinary",block(key)),"旧作物范围 "+key);
            for(String key:new String[]{"minecraft:nether_wart","minecraft:pumpkin_stem","minecraft:oak_sapling",J+"seaweed",J+"curryleaf"})
                ok(!(boolean)call(crops,"ordinary",block(key)),"排除其它作物 "+key);
            put(w,a,"minecraft:farmland");put(w,plant,"minecraft:wheat");
            BlockState state=w.func_180495_p(plant);
            ok((boolean)call(crops,"exposed",w,plant,state),"未保护的小麦幼苗");
            put(w,roof,"minecraft:glass");
            ok(!(boolean)call(crops,"exposed",w,plant,state),"玻璃温室豁免");
            clear(w,roof);put(w,coil,J+"heating_coil");put(w,power,"minecraft:redstone_block");
            ok(!(boolean)call(crops,"exposed",w,plant,state),"通电加热线圈防寒");
            clear(w,power);
            ok((boolean)call(crops,"exposed",w,plant,state),"线圈断电解除保护");
            clear(w,coil);
            w.func_175656_a(plant,((CropsBlock)block("minecraft:wheat")).func_185528_e(7));
            ok(!(boolean)call(crops,"exposed",w,plant,w.func_180495_p(plant)),"成熟作物不受影响");
            put(w,plant,J+"seaweed");
            ok(!(boolean)call(crops,"exposed",w,plant,w.func_180495_p(plant)),"丰收工艺独立生长");
            put(w,plant,J+"dead_crops");ok(w.func_180495_p(plant).func_177230_c()==block(J+"dead_crops"),"枯萎作物");
            clear(w,plant);put(w,a,"minecraft:stone");
            put(w,plant,J+"torch_new");
            ok(w.func_180495_p(plant).func_185906_d()==14,"限时火把亮度");
            Random age=new Random(1){@Override public int nextInt(int n){return 0;}};
            for(int i=0;i<16;i++)block(J+"torch_new").func_225542_b_(w.func_180495_p(plant),w,plant,age);
            ok(w.func_180495_p(plant).func_185906_d()==0,"限时火把自然熄灭");
            put(w,plant,J+"glowstone_torch");ok(w.func_180495_p(plant).func_185906_d()==15,"萤石火把亮度");
            put(w,plant,"minecraft:torch");ok(w.func_180495_p(plant).func_185906_d()==14,"原版火把不变");
        }finally{clear(w,roof);clear(w,power);clear(w,coil);clear(w,plant);clear(w,a);}
    }
    static void weather(ServerWorld w,PlayerEntity p,BlockPos a)throws Exception{
        Object state=call(Class.forName("sereneseasons.api.season.SeasonHelper"),"getSeasonState",w);
        ok((int)call(state,"getSubSeasonDuration")==120000&&(int)call(state,"getCycleDuration")==1440000,"每节五天、全年六十天");
        Class<?> c=type("Climate");CompoundNBT n=new CompoundNBT();n.func_74768_a("body",12);n.func_74768_a("target",12);
        // 临时挡雨，避免复用存档恰好下雨时点火检查被打断。
        put(w,a.func_177981_b(2),"minecraft:glass");
        int[] before=(int[])call(c,"sample",p,a,n);
        put(w,a,J+"campfire");p.func_184611_a(Hand.MAIN_HAND,stack("minecraft:flint_and_steel"));
        BlockState fire=w.func_180495_p(a);
        fire.func_177230_c().func_225533_a_(fire,w,a,p,Hand.MAIN_HAND,new BlockRayTraceResult(Vector3d.func_237489_a_(a),Direction.UP,a,false));
        int[] after=(int[])call(c,"sample",p,a,n);
        ok(w.func_180495_p(a).func_185906_d()==15&&after[0]>=before[0]&&after[1]<before[1],"营火点燃和热源");
        clear(w,a.func_177981_b(2));clear(w,a);put(w,a,J+"cooling_coil");put(w,a.func_177982_a(1,0,0),"minecraft:redstone_block");
        ok(w.func_180495_p(a).toString().contains("powered=true"),"红石通电");
        BlockPos room=a.func_177982_a(-1,0,0);
        ok(!(boolean)call(type("Shelter$Coil"),"reachable",w,a,room),"露天不通");
        put(w,room.func_177981_b(2),"minecraft:stone");
        ok((boolean)call(type("Shelter$Coil"),"reachable",w,a,room),"线圈房间连通");
        put(w,room,"minecraft:stone");
        ok(!(boolean)call(type("Shelter$Coil"),"reachable",w,a,room),"实墙阻挡");
        clear(w,room);clear(w,room.func_177981_b(2));
        ok(!(boolean)call(type("Shelter$Coil"),"reachable",w,a,room),"拆屋顶后断开");
        clear(w,a.func_177982_a(1,0,0));
        ok(w.func_180495_p(a).toString().contains("powered=false"),"断电停止");clear(w,a);
        for(String[] pair:new String[][]{{"hypothermia","cold_resistance"},{"hyperthermia","heat_resistance"}}){
            Effect bad=ForgeRegistries.POTIONS.getValue(new ResourceLocation(J+pair[0])),good=ForgeRegistries.POTIONS.getValue(new ResourceLocation(J+pair[1]));
            call(c,"danger",p,pair[0].equals("hypothermia")?0:25);
            ok(p.func_70644_a(bad)&&p.func_70660_b(bad).func_76458_c()==2,"极端气温异常状态");
            good.func_76394_a(p,0);ok(!p.func_70644_a(bad),"抗性消除异常");
            ItemStack awkward=PotionUtils.func_185188_a(stack("minecraft:potion"),Potions.field_185233_e);
            ItemStack reagent=stack(pair[1].equals("heat_resistance")?"minecraft:fire_charge":J+"ice_charge");
            ItemStack regular=net.minecraftforge.common.brewing.BrewingRecipeRegistry.getOutput(awkward,reagent);
            Potion brew=PotionUtils.func_185191_c(regular);
            ok(brew==ForgeRegistries.POTION_TYPES.getValue(new ResourceLocation(J+pair[1]))&&brew.func_185170_a().get(0).func_76459_b()==1200,"抗性酿造 "+pair[1]);
            ItemStack extended=net.minecraftforge.common.brewing.BrewingRecipeRegistry.getOutput(regular,stack("minecraft:redstone"));
            Potion longBrew=PotionUtils.func_185191_c(extended);
            ok(longBrew==ForgeRegistries.POTION_TYPES.getValue(new ResourceLocation(J+"long_"+pair[1]))&&longBrew.func_185170_a().get(0).func_76459_b()==2400,"红石延长抗性 "+pair[1]);
            ItemStack splash=net.minecraftforge.common.brewing.BrewingRecipeRegistry.getOutput(extended,stack("minecraft:gunpowder"));
            ok(splash.func_77973_b()==Items.field_185155_bH&&PotionUtils.func_185191_c(splash)==longBrew,"抗性喷溅药剂");
            ItemStack cloud=net.minecraftforge.common.brewing.BrewingRecipeRegistry.getOutput(splash,stack("minecraft:dragon_breath"));
            ok(cloud.func_77973_b()==Items.field_185156_bI&&PotionUtils.func_185191_c(cloud)==longBrew,"抗性滞留药剂");
        }
    }
    static void wildWinter(ServerWorld w,PlayerEntity player)throws Exception{
        Class<?> code=type("WinterAnimals");
        Entity cow=make("minecraft:cow",w),zombie=make("minecraft:zombie",w);
        for(SpawnReason mode:SpawnReason.values()){
            boolean ordinary=mode==SpawnReason.NATURAL||mode==SpawnReason.CHUNK_GENERATION;
            ok((boolean)call(code,"affects",cow,mode,true)==ordinary,"冬季动物范围 "+mode);
            ok(!(boolean)call(code,"affects",cow,mode,false),"非冬季自然生成 "+mode);
            ok(!(boolean)call(code,"affects",zombie,mode,true),"误伤怪物 "+mode);
        }
        Class<?> survival=type("Survival");
        ItemStack pick=stack("minecraft:iron_pickaxe"),silk=pick.func_77946_l();
        silk.func_77966_a(net.minecraft.enchantment.Enchantments.field_185306_r,1);
        ok((boolean)call(survival,"chips",Blocks.field_150432_aD,pick,true),"普通冰块掉冰粒路径");
        ok(!(boolean)call(survival,"chips",Blocks.field_150432_aD,silk,true),"精准采集不应额外掉冰粒");
        ok(!(boolean)call(survival,"chips",Blocks.field_150403_cj,pick,true),"浮冰不应掉冰粒");
        ok(!(boolean)call(survival,"chips",Blocks.field_150432_aD,pick,false),"创造不应掉冰粒");
    }
    static ItemStack finishDrink(PlayerEntity p,ItemStack input,ItemStack result){
        net.minecraftforge.event.entity.living.LivingEntityUseItemEvent.Finish event=
            new net.minecraftforge.event.entity.living.LivingEntityUseItemEvent.Finish(p,input,0,result);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(event);
        return event.getResultStack();
    }
    static void oldThirst(ServerWorld w,PlayerEntity p)throws Exception{
        Class<?> config=Class.forName("toughasnails.config.ThirstConfig");
        Object thirst=call(Class.forName("toughasnails.api.thirst.ThirstHelper"),"getThirst",p);
        int old=(int)call(thirst,"getThirst");float sat=(float)call(thirst,"getHydration");
        Effect penalty=ForgeRegistries.POTIONS.getValue(new ResourceLocation(T+"thirst"));
        EffectInstance before=penalty==null?null:p.func_70660_b(penalty);
        if(before!=null)before=new EffectInstance(before);
        try{
            ok(call(config,"getDrinkEntry",new ResourceLocation("minecraft:potion"))==null,"药水需按内容单独计算");
            String[] entries={T+"dirty_water_bottle 3 0.6 0.8",T+"dirty_water_canteen 3 0.6 0.8",
                T+"water_canteen 5 2.5 0.4",T+"purified_water_bottle 7 7.0 0",T+"purified_water_canteen 7 7.0 0",
                "minecraft:milk_bucket 6 8.4 0","minecraft:potion 7 7.0 0","minecraft:potion 4 2.4 0"};
            for(int i=0;i<entries.length;i++){
                String[] f=entries[i].split(" ");
                int amount=Integer.parseInt(f[1]);
                float hydration=Float.parseFloat(f[2]),poison=Float.parseFloat(f[3]);
                ItemStack input=stack(f[0]);
                if(i<6){
                    Object def=call(config,"getDrinkEntry",new ResourceLocation(f[0]));
                    ok(def!=null&&(int)call(def,"getThirst")==amount,"官方补水表 "+entries[i]);
                    ok(Math.abs((float)call(def,"getHydration")-hydration)<.001f,"官方储水表 "+entries[i]);
                    ok(Math.abs((float)call(def,"getPoisonChance")-poison)<.001f,"官方污染概率 "+entries[i]);
                }else input=PotionUtils.func_185188_a(input,i==6?Potions.field_185230_b:Potions.field_185243_o);
                call(thirst,"setThirst",5);call(thirst,"setHydration",0f);
                ItemStack result=finishDrink(p,input,input.func_77946_l());
                ok((int)call(thirst,"getThirst")==5+amount,"水分只应加一次 "+entries[i]+" 实际 "+call(thirst,"getThirst"));
                ok(Math.abs((float)call(thirst,"getHydration")-hydration)<.001f,"储水倍率 "+entries[i]);
            }
            ItemStack full=stack(T+"purified_water_canteen");
            for(int n=1;n<=3;n++){
                call(thirst,"setThirst",2);call(thirst,"setHydration",0f);
                ItemStack first=full.func_77946_l();
                full=finishDrink(p,first,full.func_77950_b(w,p));
                if(n<3)ok(full.func_77973_b()==item(T+"purified_water_canteen")&&full.func_77952_i()==n,"饮用次数 "+n);
                else ok(full.func_77973_b()==item(T+"empty_canteen"),"三次后返空水壶");
            }
        }finally{
            call(thirst,"setThirst",old);call(thirst,"setHydration",sat);
            if(penalty!=null)p.func_195063_d(penalty);
            if(before!=null)p.func_195064_c(before);
        }
    }
    static void drinks(ServerWorld w,PlayerEntity p,BlockPos a)throws Exception{
        clear(w,a);put(w,a,T+"water_purifier");IInventory tank=(IInventory)w.func_175625_s(a);
        tank.func_70299_a(0,stack(T+"dirty_water_bottle"));tank.func_70299_a(1,stack("minecraft:charcoal"));tick(tank,401);
        ItemStack water=tank.func_70304_b(2);ok(water.func_77973_b()==item("minecraft:potion")&&PotionUtils.func_185191_c(water)==Potions.field_185230_b,"净水器首段");
        tank.func_70299_a(0,water);tick(tank,205);ok(tank.func_70304_b(2).func_77973_b()==item(T+"purified_water_bottle"),"净水器第二段");
        clear(w,a);
        ItemStack can=stack(T+"dirty_water_canteen");can.func_196085_b(2);
        ItemStack result=recipe(w,J+"clean_canteen",can,stack(J+"charcoal_filter"));
        ok(result.func_77973_b()==item(T+"water_canteen")&&result.func_77952_i()==2,"过滤保留水壶余量");
        ItemStack juice=recipe(w,J+"juice_apple",PotionUtils.func_185188_a(stack("minecraft:potion"),Potions.field_185230_b),stack("minecraft:sugar"),stack("minecraft:apple"));
        Object thirst=call(Class.forName("toughasnails.api.thirst.ThirstHelper"),"getThirst",p);
        int old=(int)call(thirst,"getThirst");float sat=(float)call(thirst,"getHydration");
        try{
            call(thirst,"setThirst",3);call(thirst,"setHydration",0f);
            ok(juice.func_77950_b(w,p).func_77973_b()==Items.field_151069_bo,"果汁返空瓶");
            ok((int)call(thirst,"getThirst")==11&&(float)call(thirst,"getHydration")==11f,"旧果汁接入口渴系统");
        }finally{call(thirst,"setThirst",old);call(thirst,"setHydration",sat);}
    }
    static void frost(ServerWorld w,PlayerEntity p,BlockPos a)throws Exception{
        LivingEntity mob=(LivingEntity)make(J+"freeze",w);mob.func_70012_b(a.func_177958_n(),a.func_177956_o(),a.func_177952_p(),0,0);
        call(mob,"fire",p);
        List<Entity> shots=w.func_175647_a(Entity.class,new AxisAlignedBB(a).func_186662_g(4),v->v.func_200600_R().getRegistryName().toString().equals(J+"iceball"));
        ok(shots.size()==1,"凛冰怪射弹");shots.get(0).func_70106_y();
    }
    static BlockPos scene;
    static CommandDispatcher<CommandSource> dispatcher(ServerWorld w){
        return w.func_73046_m().func_195571_aL().func_197054_a();
    }
    // 只构造两种权限的命令上下文，不改存档玩家和服务器的权限。
    static CommandSource source(PlayerEntity p,int level){return p.func_195051_bN().func_197033_a(level).func_197031_a();}
    static void denied(CommandDispatcher<CommandSource> d,CommandSource s,String command)throws Exception{
        try{d.execute(command,s);throw new AssertionError("应拒绝 "+command);}catch(CommandSyntaxException expected){}
    }
    static void commands(ServerWorld w,ServerPlayerEntity p)throws Exception{
        CommandDispatcher<CommandSource> d=dispatcher(w);
        CommandSource op=source(p,2),guest=source(p,1);
        Class<?> climate=type("Climate"),commands=type("TrailCommands");
        Class<?> seasons=Class.forName("sereneseasons.handler.season.SeasonHandler");
        Object saved=call(seasons,"getSeasonSavedData",w);
        int originalSeason=(int)read(saved,"seasonCycleTicks");
        String key="jurassic_survival";CompoundNBT root=p.getPersistentData();
        boolean existed=root.func_74764_b(key),watching=(boolean)call(commands,"watching",p);
        CompoundNBT prev=root.func_74775_l(key).func_74737_b();
        Effect low=ForgeRegistries.POTIONS.getValue(new ResourceLocation(J+"hypothermia"));
        Effect high=ForgeRegistries.POTIONS.getValue(new ResourceLocation(J+"hyperthermia"));
        EffectInstance oldLow=p.func_70660_b(low),oldHigh=p.func_70660_b(high);
        try{
            for(String name:new String[]{"tan","toughasnails"}){
                ok(d.getRoot().getChild(name)!=null&&d.getRoot().getChild(name).canUse(op)&&!d.getRoot().getChild(name).canUse(guest),"权限和注册 "+name);
                denied(d,guest,name+" tempinfo");denied(d,guest,name+" setseason mid_summer");
                denied(d,guest,name+" settemp 12");
            }
            denied(d,op,"tan settemp -1");denied(d,op,"tan settemp 26");denied(d,op,"tan setseason missing");
            CompoundNBT data=(CompoundNBT)call(climate,"data",p);
            data.func_74768_a("timer",113);
            p.func_195064_c(new EffectInstance(low,300));p.func_195064_c(new EffectInstance(high,300));
            ok(d.execute("tan settemp 0",op)==1&&data.func_74762_e("body")==0&&data.func_74762_e("timer")==0&&!p.func_70644_a(low)&&!p.func_70644_a(high),"重置体温计时和异常状态");
            ok(d.execute("toughasnails settemp 25",op)==1&&data.func_74762_e("body")==25,"体温上限");
            ok(d.execute("tan tempinfo",op)==1&&(boolean)call(commands,"watching",p)!=watching,"切换温度表");
            ok(d.execute("toughasnails tempinfo",op)==1&&(boolean)call(commands,"watching",p)==watching,"关闭温度表");
            ok(d.execute("tan setseason MID_WINTER",op)==1,"切换到仲冬");
            Object state=call(Class.forName("sereneseasons.api.season.SeasonHelper"),"getSeasonState",w);
            ok(call(state,"getSubSeason").toString().equalsIgnoreCase("mid_winter")&&(int)read(saved,"seasonCycleTicks")==10*(int)call(state,"getSubSeasonDuration"),"官方季节与旧指令同步");
            Class<?> trace=type("ClimateTrace");
            java.lang.reflect.Constructor<?> create=trace.getDeclaredConstructor(boolean.class);
            create.setAccessible(true);Object table=create.newInstance(true);
            int[] plain=(int[])call(climate,"sample",p,p.func_233580_cy_(),data);
            int[] detail=(int[])call(climate,"sample",p,p.func_233580_cy_(),data,table);
            ok(Arrays.equals(plain,detail)&&plain[0]==(int)call(table,"target")&&plain[1]==(int)call(table,"interval"),"记录详情不改变计算结果");
            int[] contributions=(int[])read(table,"targetParts");
            ok(contributions.length==13&&contributions[0]==12&&contributions[11]==-6,"基础温度与仲冬偏移");
            net.minecraft.network.PacketBuffer buf=new net.minecraft.network.PacketBuffer(io.netty.buffer.Unpooled.buffer());
            try{
                call(table,"encode",buf);Object other=call(trace,"decode",buf);
                ok(!buf.isReadable()&&Arrays.equals(contributions,(int[])read(other,"targetParts"))&&Arrays.equals((int[])read(table,"intervalParts"),(int[])read(other,"intervalParts")),"体温明细包");
            }finally{buf.release();}
        }finally{
            write(saved,"seasonCycleTicks",originalSeason);call(saved,"func_76185_a");call(seasons,"sendSeasonUpdate",w);
            if((boolean)call(commands,"watching",p)!=watching)d.execute("tan tempinfo",op);
            p.func_195063_d(low);p.func_195063_d(high);
            if(oldLow!=null)p.func_195064_c(oldLow);if(oldHigh!=null)p.func_195064_c(oldHigh);
            root.func_218657_a(key,prev);call(commands,"refresh",p,false);
            if(!existed)root.func_82580_o(key);
        }
    }
    static CompoundNBT originalReading;
    static void ui(ServerWorld w,PlayerEntity p,int t)throws Exception{
        if(t==45){
            originalReading=((CompoundNBT)call(type("Climate"),"data",p)).func_74737_b();
            dispatcher(w).execute("tan settemp 3",source(p,2));
        }else if(t==69){
            dispatcher(w).execute("toughasnails settemp 22",source(p,2));
            return;
        }else if(t==98&&originalReading!=null){
            CompoundNBT n=(CompoundNBT)call(type("Climate"),"data",p);
            for(String key:new String[]{"body","target","timer","change"})n.func_74768_a(key,originalReading.func_74762_e(key));
            call(type("TrailCommands"),"refresh",p,false);originalReading=null;
        }
        if(t==45||t==98){
            Class<?> commands=type("TrailCommands");
            boolean show=t==45;
            if((boolean)call(commands,"watching",p)!=show)dispatcher(w).execute("tan tempinfo",source(p,2));
            ok((boolean)call(commands,"watching",p)==show,"服务端体温明细开关");
        }
        if(t==98||t==140){
            if(t==140)p.func_71053_j();
            BlockPos bench=scene.func_177982_a(t==98?0:1,0,-2);
            if(t==98){
                TileEntity te=w.func_175625_s(bench);
                IItemHandler input=handler(te);
                input.insertItem(0,new ItemStack(item("minecraft:apple"),2),false);tick(te,175);
            }
            BlockState s=w.func_180495_p(bench);
            s.func_177230_c().func_225533_a_(s,w,bench,p,Hand.MAIN_HAND,new BlockRayTraceResult(Vector3d.func_237489_a_(bench),Direction.NORTH,bench,false));
            if(t==98)ok(p.field_71070_bA.getClass().getName().equals("local.survival.FarmMenu"),"服务端压榨机菜单");
            else ok(p.field_71070_bA instanceof net.minecraft.inventory.container.MerchantContainer,"服务端市场菜单");
            return;
        }
        if(t!=45)return;
        scene=new BlockPos(p.func_233580_cy_().func_177958_n(),222,p.func_233580_cy_().func_177952_p());
        for(int x=-7;x<=7;x++)for(int z=-6;z<=4;z++)put(w,scene.func_177982_a(x,-1,z),"minecraft:oak_planks");
        String[] keys={C+"fridge",C+"sink",C+"cooking_table",C+"oven",J+"heating_coil",J+"cooling_coil",T+"water_purifier",T+"rain_collector"};
        for(int i=0;i<keys.length;i++)put(w,scene.func_177982_a(i-4,0,1),keys[i]);
        put(w,scene.func_177982_a(0,-1,1),"minecraft:redstone_block");put(w,scene.func_177982_a(1,-1,1),"minecraft:redstone_block");
        BlockPos a=scene.func_177982_a(-1,0,-1);put(w,a,J+"campfire");p.func_184611_a(Hand.MAIN_HAND,stack("minecraft:flint_and_steel"));
        BlockState fire=w.func_180495_p(a);
        fire.func_177230_c().func_225533_a_(fire,w,a,p,Hand.MAIN_HAND,new BlockRayTraceResult(Vector3d.func_237489_a_(a),Direction.UP,a,false));
        MobEntity mob=(MobEntity)make(J+"freeze",w);mob.func_94061_f(true);mob.func_189654_d(true);
        mob.func_70012_b(a.func_177958_n()+3.5,a.func_177956_o()+.2,a.func_177952_p(),180,0);mob.func_70034_d(180);w.func_217376_c(mob);
        put(w,scene.func_177982_a(0,0,-2),J+"presser");
        put(w,scene.func_177982_a(1,0,-2),J+"market");
        put(w,scene.func_177982_a(-2,0,-2),J+"apiary");
        ((ServerPlayerEntity)p).func_71033_a(net.minecraft.world.GameType.SURVIVAL);
        p.field_71075_bZ.field_75102_a=true;
        p.func_184611_a(Hand.MAIN_HAND,stack(J+"thermometer"));
        ((ServerPlayerEntity)p).field_71135_a.func_147364_a(scene.func_177958_n()+.5,scene.func_177956_o()+.01,scene.func_177952_p()-4.5,0,9);
    }
    static void inspect(Minecraft mc,int t){
        if(t==64||t==77)test("SURVIVAL_TAN_OVERLAY_"+t,()->{
            ok(!mc.field_71474_y.field_74319_N,"温度和生命栏可见");
            int body=(int)read(type("Survival"),"clientTemperature");
            Object table=read(type("ClimateTrace"),"client");
            ok(body==(t==64?3:22)&&table!=null&&(int)read(table,"body")==body,"温度命令同步至客户端 "+body);
            ok((int)call(type("TrailGauge"),"icon",body)==(t==64?0:2)&&(float)call(type("TrailGauge"),"strength",body)==.5f,"寒冷与炎热图标强度");
            ok((int)read(read(type("TrailOverlay"),"GAUGE"),"previous")==body,"体温图标已实际绘制");
            for(String key:new String[]{"overlay","fire_vignette","ice_vignette"}){
                net.minecraft.resources.IResource asset=mc.func_195551_G().func_199002_a(new ResourceLocation(J+"textures/gui/"+key+".png"));
                try{ok(asset.func_199027_b().read()==137,"界面贴图 "+key);}finally{asset.close();}
            }
        });
        if(t==80||t==123)test("SURVIVAL_TAN_DETAILS_"+t,()->{
            Object table=read(type("ClimateTrace"),"client");
            if(t==123){ok(table==null,"调试面板已关闭");return;}
            ok(table!=null&&(boolean)read(table,"visible"),"服务端体温明细已送达");
            int[] targets=(int[])read(table,"targetParts"),rates=(int[])read(table,"intervalParts");
            ok(targets.length==13&&rates.length==13&&targets[0]==12&&rates[0]==1200,"体温明细行数和基础值");
            ok(Arrays.stream(targets).sum()==(int)read(table,"rawTarget")&&Arrays.stream(rates).sum()==(int)read(table,"rawInterval"),"详情合计");
        });
        if(t==168)System.out.println("JC_QA SURVIVAL_VIEW "+mc.field_71462_r+" "+mc.field_71439_g.field_71070_bA+" "+mc.field_71439_g.func_233580_cy_());
        if(t==123){
            ok(mc.field_71462_r instanceof net.minecraft.client.gui.screen.inventory.ChestScreen,"压榨机客户端界面");
            Container c=mc.field_71439_g.field_71070_bA;
            ok(c.func_75139_a(9).func_75211_c().func_77973_b()==item("pamhc2foodcore:applejuiceitem")&&c.func_75139_a(10).func_75211_c().func_77973_b()==item(J+"fruitbaititem"),"压榨机双产物同步");
        }
        if(t==168){
            ok(mc.field_71462_r instanceof net.minecraft.client.gui.screen.inventory.MerchantScreen,"市场客户端界面");
            ok(((net.minecraft.inventory.container.MerchantContainer)mc.field_71439_g.field_71070_bA).func_217051_h().size()>120,"市场货单同步");
        }
        if(t==64||t==77||t==80||t==123||t==168)ScreenShotHelper.func_148259_a(mc.field_71412_D,"QA-survival-"+t+".png",mc.func_228018_at_().func_198109_k(),mc.func_228018_at_().func_198091_l(),mc.func_147110_a(),msg->System.out.println("JC_QA SURVIVAL_SHOT "+msg.getString()));
    }
}

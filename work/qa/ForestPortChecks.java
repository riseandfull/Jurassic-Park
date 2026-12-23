package local.test;

import java.util.*;
import java.lang.reflect.Proxy;
import net.minecraft.block.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.model.*;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ai.brain.memory.MemoryModuleType;
import net.minecraft.entity.ai.brain.task.AssignProfessionTask;
import net.minecraft.entity.merchant.villager.VillagerEntity;
import net.minecraft.entity.merchant.villager.VillagerProfession;
import net.minecraft.entity.merchant.villager.VillagerTrades;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.fluid.Fluids;
import net.minecraft.inventory.container.Container;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.*;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.potion.*;
import net.minecraft.state.properties.DoubleBlockHalf;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.village.PointOfInterestType;
import net.minecraftforge.energy.*;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.*;
import net.minecraftforge.items.*;
import static local.test.Checks.*;

/** 官方林业的真实配方、手持容器及浸泡器测试。 */
public final class ForestPortChecks {
    static final String MOD="jurassicforest",ID=MOD+":",FOREST="forestry:";
    static final String TOOL=ID+"infuser",SHORT=ID+"mead_short",CURE=ID+"mead_curative";
    static final String NORMAL=FOREST+"pollen_cluster_normal",CRYSTAL=FOREST+"pollen_cluster_crystalline";
    static final String HOUSE=ID+"greenhouse_";
    static final String[] CRATES={"fruit_cherry","fruit_walnut","fruit_chestnut","fruit_lemon","fruit_plum","fruit_papaya","fruit_dates","podzol"};
    static final String[] PARTS={"plain","glass","gearbox","valve","heater","fan","dryer","sprinkler","control",
        "hatch_input","hatch_output","butterfly_hatch","door"};
    static boolean room(){return System.getProperty("jurassic.scenario","").contains("forestportui2");}
    static ItemStack held;
    static IRecipe<?> recipe(ServerWorld w,String id){
        Optional<? extends IRecipe<?>> r=w.func_199532_z().func_215367_a(new ResourceLocation(id));
        ok(r.isPresent(),"缺少配方 "+id);
        return r.get();
    }
    @SuppressWarnings("unchecked")
    static void checkBag(String id,int capacity,String... accepted)throws Exception{
        Item bag=item(FOREST+id);
        ok((int)call(bag,"getBackpackSize")==capacity,"背包容量 "+id);
        java.util.function.Predicate<ItemStack> filter=(java.util.function.Predicate<ItemStack>)call(call(bag,"getDefinition"),"getFilter");
        for(String name:accepted)ok(filter.test(stack(name)),"背包收纳 "+id+" ← "+name);
        ok(!filter.test(stack("minecraft:diamond_sword")),"不收无关物品 "+id);
    }
    static void checkBackpacks(PlayerEntity p)throws Exception{
        for(String suffix:new String[]{"_bag","_bag_woven"}){
            int slots=suffix.equals("_bag")?15:45;
            checkBag("miner"+suffix,slots,"minecraft:diamond","forestry:bronze_pickaxe");
            checkBag("digger"+suffix,slots,"minecraft:dirt","minecraft:coarse_dirt","minecraft:podzol",
                "forestry:broken_bronze_shovel","forestry:kit_shovel","forestry:bronze_shovel");
            checkBag("forester"+suffix,slots,"minecraft:dandelion","minecraft:lilac","minecraft:dark_oak_leaves","forestry:sapling_ge");
            checkBag("builder"+suffix,slots,"minecraft:cyan_carpet","minecraft:orange_terracotta","minecraft:quartz_pillar",
                "minecraft:iron_block","minecraft:dark_oak_fence_gate","minecraft:nether_brick_slab");
            checkBag("hunter"+suffix,slots,"minecraft:ink_sac","minecraft:cooked_salmon","minecraft:black_wool","minecraft:creeper_head");
            checkBag("adventurer"+suffix,slots);
        }
        ItemStack bag=stack(FOREST+"digger_bag"),dirt=stack("minecraft:dirt"),apple=stack("minecraft:apple");
        dirt.func_190920_e(13);
        Class<?> api=bag.func_77973_b().getClass();
        call(api,"tryStowing",p,bag,dirt);
        call(api,"tryStowing",p,bag,apple);
        Class<?> type=Class.forName("forestry.storage.inventory.ItemInventoryBackpack");
        IInventory saved=(IInventory)type.getConstructor(PlayerEntity.class,int.class,ItemStack.class).newInstance(p,15,bag.func_77946_l());
        ok(dirt.func_190926_b()&&apple.func_190916_E()==1&&saved.func_70301_a(0).func_190916_E()==13&&
            saved.func_70301_a(0).func_77973_b()==item("minecraft:dirt"),"叠放与读取背包数据");
        bag.func_196085_b(1);
        ItemStack next=stack("minecraft:dirt");
        call(api,"tryStowing",p,bag,next);
        ok(next.func_190916_E()==1,"锁住背包不吸取");
    }
    static String contents(String key){
        return (key.equals("podzol")?"minecraft:":FOREST)+key;
    }
    static void checkCrates(ServerWorld w,PlayerEntity p)throws Exception{
        Object carpenter=Class.forName("forestry.api.recipes.RecipeManagers").getField("carpenterManager").get(null);
        ItemStack old=p.func_184614_ca();
        boolean creative=p.field_71075_bZ.field_75098_d;
        AxisAlignedBB area=p.func_174813_aQ().func_186662_g(3);
        List<ItemEntity> prior=w.func_217357_a(ItemEntity.class,area);
        try{
            p.field_71075_bZ.field_75098_d=false;
            for(String key:CRATES){
                Item content=item(contents(key));
                ItemStack empty=stack(FOREST+"crate");
                IRecipe<?> pack=recipe(w,ID+"carpenter/crates/pack/"+key),unpack=recipe(w,ID+"carpenter/crates/unpack/"+key);
                ItemStack filled=((ItemStack)call(pack,"getResult")).func_77946_l();
                ok(filled.func_77973_b()==item(ID+"crated_"+key)&&filled.func_190916_E()==1,"成箱 "+key);
                ok(((ItemStack)call(filled.func_77973_b(),"getContained")).func_77973_b()==content,"内件 "+key);
                net.minecraft.inventory.Inventory grid=new net.minecraft.inventory.Inventory(9);
                for(int i=0;i<9;i++)grid.func_70299_a(i,new ItemStack(content));
                FluidStack water=new FluidStack(Fluids.field_204546_a,100);
                ok((int)call(pack,"getPackagingTime")==5&&(int)call(unpack,"getPackagingTime")==5,"装拆时间 "+key);
                ok((boolean)call(carpenter,"matches",pack,water,empty,grid,w),"木工机装箱 "+key);
                ok(!(boolean)call(carpenter,"matches",pack,new FluidStack(Fluids.field_204546_a,99),empty,grid,w),"用水不足 "+key);
                ok(!(boolean)call(carpenter,"matches",pack,water,ItemStack.field_190927_a,grid,w),"没有空箱 "+key);
                grid.func_174888_l();grid.func_70299_a(0,filled.func_77946_l());
                ItemStack out=(ItemStack)call(unpack,"getResult");
                ok((boolean)call(carpenter,"matches",unpack,FluidStack.EMPTY,ItemStack.field_190927_a,grid,w)&&
                   out.func_77973_b()==content&&out.func_190916_E()==9,"木工机拆箱 "+key);
                p.func_184611_a(Hand.MAIN_HAND,filled);
                filled.func_77957_a(w,p,Hand.MAIN_HAND);
                int returned=0;
                for(ItemEntity e:w.func_217357_a(ItemEntity.class,area)){
                    if(prior.contains(e)||e.func_92059_d().func_77973_b()!=content)continue;
                    returned+=e.func_92059_d().func_190916_E();e.func_70106_y();
                }
                ok(filled.func_190926_b()&&returned==9,"消耗一箱掉落九件 "+key+" 实得 "+returned);
            }
        }finally{
            p.func_184611_a(Hand.MAIN_HAND,old);p.field_71075_bZ.field_75098_d=creative;
        }
    }
    static final String[] LOGS=("oak spruce birch jungle acacia dark_oak larch teak acacia_desert lime chestnut wenge "+
        "baobab sequoia kapok ebony mahogany balsa willow walnut greenheart cherry mahoe poplar palm papaya "+
        "pine plum maple citrus giganteum ipe padauk cocobolo zebrawood").split(" ");
    static final String PILE=ID+"pile_";
    static final String FUEL=ID+"kiln_charcoal_";
    static void kilnRules(ServerWorld w)throws Exception{
        net.minecraft.inventory.CraftingInventory grid=new net.minecraft.inventory.CraftingInventory(
            new Container(null,0){public boolean func_75145_c(PlayerEntity p){return true;}},3,3);
        for(int i=0;i<LOGS.length;i++){
            String wood=LOGS[i],log=(i<6?"minecraft:":FOREST)+wood+"_log";
            net.minecraft.item.crafting.ICraftingRecipe craft=(net.minecraft.item.crafting.ICraftingRecipe)recipe(w,ID+"kiln/pile_"+wood);
            grid.func_174888_l();
            for(int n:new int[]{0,1,3,4})grid.func_70299_a(n,stack(log));
            ok(!craft.func_77569_a(grid,w),"保留方形原木配方 "+wood);
            grid.func_70299_a(3,ItemStack.field_190927_a);grid.func_70299_a(8,stack(log));
            ok(craft.func_77569_a(grid,w)&&craft.func_77572_b(grid).func_77973_b()==item(PILE+wood),"旧式散放原木 "+wood);
        }
        recipe(w,FOREST+"wood_pile");
        recipe(w,ID+"kiln/pile_loam");
        for(int heat=1;heat<=24;heat++){
            ItemStack coal=stack(FUEL+heat);
            ok(coal.func_77973_b().getBurnTime(coal,net.minecraft.item.crafting.IRecipeType.field_222150_b)==heat*100,
                "原木炭燃值 "+heat);
            ok(!recipe(w,FOREST+"charcoal_from_block").func_192400_c().get(0).test(coal),"单件木炭不能拆出九件");
        }
    }
    static BlockPos kiln(int x,int y,int z){return at(x+10,y,z-6);}
    static void light(ServerWorld w,PlayerEntity p,String item){
        ItemStack old=p.func_184614_ca();
        BlockPos pos=kiln(0,0,0);
        try{
            p.func_184611_a(Hand.MAIN_HAND,stack(item));
            BlockState state=w.func_180495_p(pos);
            state.func_177230_c().func_225533_a_(state,w,pos,p,Hand.MAIN_HAND,
                new BlockRayTraceResult(Vector3d.func_237492_c_(pos),Direction.NORTH,pos,false));
        }finally{p.func_184611_a(Hand.MAIN_HAND,old);}
    }
    static void kilnStart(ServerWorld w,PlayerEntity p){
        String[] wood={"sequoia","birch","oak","walnut"};
        for(int y=0;y<2;y++)for(int x=y;x<4-y;x++)for(int z=y;z<4-y;z++){
            boolean inner=y==0&&x>0&&x<3&&z>0&&z<3;
            String part=inner?wood[(x-1)*2+z-1]:"loam";
            place(w,kiln(x,y,z),block(PILE+part).func_176223_P());
        }
        BlockPos root=kiln(0,0,0);
        light(w,p,"minecraft:torch");
        ok(w.func_180495_p(root).func_177230_c()==block(PILE+"controller"),"点燃 4×2×4 层叠炭窑");
        ok(data(w,root).func_74762_e("WoodBurnTime")==19500,"四种木料按可燃度取平均");
        ok(w.func_180495_p(kiln(1,1,1)).toString().contains("edge=5"),"角落改为阶梯形");
    }
    static void kilnResume(ServerWorld w,PlayerEntity p){
        BlockPos root=kiln(0,0,0),corner=kiln(2,1,2);
        CompoundNBT tag=data(w,root);
        ok(tag.func_74762_e("BurnTime")>0&&tag.func_74770_j("KilnLayout").length==23,"炭窑计时存档");
        place(w,corner,Blocks.field_150350_a.func_176223_P());
        light(w,p,"minecraft:flint");
        ok(w.func_175625_s(root)==null&&w.func_180495_p(root).func_177230_c()==block(PILE+"loam"),"缺口使炭窑失效");
        place(w,corner,block(PILE+"loam").func_176223_P());
        light(w,p,"minecraft:flint_and_steel");
        ok(data(w,root).func_74762_e("BurnTime")==0,"重建后不沿用上一窑进度");
        // 只缩短联测等待。按正式版分层状态、计时实体读档和后续 tick 完成结算。
        CompoundNBT near=data(w,root);
        near.func_74768_a("BurnTime",19497);
        w.func_175625_s(root).func_230337_a_(w.func_180495_p(root),near);
        ok(data(w,root).func_74762_e("BurnTime")==19497,"计时实体读档");
    }
    static void kilnFinish(ServerWorld w){
        Map<Item,Integer> drops=new HashMap<>();
        for(int y=0;y<2;y++)for(int x=y;x<4-y;x++)for(int z=y;z<4-y;z++){
            BlockPos pos=kiln(x,y,z);
            BlockState state=w.func_180495_p(pos);
            ok(state.func_177230_c()==block(PILE+"ash")&&w.func_175625_s(pos)==null,"整窑烧成 "+pos);
            for(ItemStack d:Block.func_220070_a(state,w,pos,null))drops.merge(d.func_77973_b(),d.func_190916_E(),Integer::sum);
        }
        ok(drops.getOrDefault(item(FOREST+"ash"),0)==44&&drops.getOrDefault(item("minecraft:dirt"),0)==32,"灰烬和泥土 "+drops);
        for(int heat=18;heat<=21;heat++)ok(drops.getOrDefault(item(FUEL+heat),0)==new int[]{3,4,5,4}[heat-18],
            "各等级出炭数 "+heat+" "+drops);
    }
    static void kilnModels(Minecraft m){
        IBakedModel missing=m.func_209506_al().func_174951_a();
        List<String> names=new ArrayList<>(Arrays.asList(LOGS));
        Collections.addAll(names,"loam","controller","ash");
        for(String key:names)for(BlockState state:block(PILE+key).func_176194_O().func_177619_a()){
            IBakedModel model=m.func_175602_ab().func_184389_a(state);
            List<BakedQuad> quads=model.func_200117_a(state,null,new Random(0));
            ok(model!=missing&&!quads.isEmpty(),"炭窑几何 "+state);
            for(BakedQuad q:quads)ok(!q.func_187508_a().func_195668_m().func_110623_a().contains("missingno"),"炭窑材质 "+state);
        }
        ok(m.field_71441_e.func_180495_p(kiln(0,0,0)).toString().contains("lit=true"),"客户端窑火状态");
    }
    static final String GD="gendustry:";
    static boolean hasGD(){return net.minecraftforge.fml.ModList.get().isLoaded("gendustry");}
    static void colorGoods(ServerWorld w){
        IRecipe<?> house=recipe(w,FOREST+"bee_house"),chest=recipe(w,FOREST+"bee_chest"),stamp=recipe(w,FOREST+"stamp_1n");
        String[] colors={"black","red","green","brown","blue","purple","cyan","silver","gray","pink","lime","yellow","lightblue","magenta","orange","white"};
        for(String color:colors){
            ItemStack comb=stack(GD+"honey_comb_"+color),drop=stack(GD+"honey_drop_"+color);
            ok(!comb.func_190926_b()&&!drop.func_190926_b(),"缺少彩色蜂产物 "+color);
            ok(house.func_192400_c().get(4).test(comb)&&chest.func_192400_c().get(3).test(comb),"蜂房和蜜蜂箱蜂巢槽 "+color);
            ok(stamp.func_192400_c().get(6).test(drop),"邮票蜜滴槽 "+color);
        }
        ok(house.func_192400_c().get(4).test(stack(FOREST+"bee_comb_honey"))&&
            stamp.func_192400_c().get(6).test(stack(FOREST+"honey_drop_honey")),"保留原有林业标签成员");
    }
    static int pressCharge;
    static void pressStart(ServerWorld w)throws Exception{
        IRecipe<?> press=recipe(w,ID+"squeezer/reclaim_gene_sample");
        Object species=Class.forName("forestry.apiculture.genetics.BeeDefinition").getField("FOREST").get(null);
        Object drone=Class.forName("forestry.api.apiculture.genetics.EnumBeeType").getField("DRONE").get(null);
        ItemStack stock=(ItemStack)call(species,"getMemberStack",drone);
        ItemStack card=(ItemStack)call(Class.forName("jurassic.ports.GendustryGenes"),"sample",stock,new Random(83));
        ok(card.func_77973_b()==item(GD+"gene_sample")&&card.func_77942_o(),"采样生成真实卡片");
        ItemStack remnant=(ItemStack)call(press,"getRemnants");
        ok((int)call(press,"getProcessingTime")==1&&(float)call(press,"getRemnantsChance")==0.9f&&
            remnant.func_77973_b()==item(GD+"blank_sample")&&remnant.func_190916_E()==1,"一周期，90% 返一枚空卡");
        BlockPos pos=at(-6,1,6);
        place(w,pos,block(FOREST+"squeezer").func_176223_P());
        TileEntity machine=w.func_175625_s(pos);
        IEnergyStorage power=machine.getCapability(CapabilityEnergy.ENERGY,Direction.UP).orElse(null);
        IInventory inv=(IInventory)machine;
        for(int i=0;i<8;i++){
            power.receiveEnergy(2000,false);
            ok(inv.func_94041_b(i,card),"林业压榨机识别基因样本槽 "+i);
            inv.func_70299_a(i,card.func_77946_l());
        }
        pressCharge=power.getEnergyStored();
    }
    static void pressEnd(ServerWorld w){
        TileEntity machine=w.func_175625_s(at(-6,1,6));
        IInventory inv=(IInventory)machine;
        IFluidHandler tanks=machine.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY,Direction.NORTH).orElse(null);
        IEnergyStorage power=machine.getCapability(CapabilityEnergy.ENERGY,Direction.UP).orElse(null);
        for(int i=0;i<9;i++)ok(inv.func_70301_a(i).func_190926_b(),"基因样本已消耗 "+i);
        ItemStack blank=inv.func_70301_a(9);
        FluidStack dna=tanks.getFluidInTank(0);
        int used=pressCharge-power.getEnergyStored();
        System.out.println("JC_QA FORESTPORT_PRESS_RESULT 基因样本=8 空卡="+blank.func_190916_E()+" 液态DNA="+dna.getAmount()+" 用电="+used);
        ok(used>0&&dna.isFluidEqual(serving(GD+"liquiddna",1))&&dna.getAmount()==400,"每枚样本压出 50 mB 液态 DNA");
        ok(blank.func_190926_b()||blank.func_77973_b()==item(GD+"blank_sample")&&blank.func_190916_E()<=8,"只返还未写入的空白卡片");
    }
    static final String[] LIQUIDS={"minecraft:water",FOREST+"juice",FOREST+"honey"};
    static final String[] FERMENT_INPUTS={"red_mushroom","wheat","cactus"};
    static final int[] charged=new int[3];
    static FluidStack serving(String name,int amount){
        return new FluidStack(ForgeRegistries.FLUIDS.getValue(new ResourceLocation(name)),amount);
    }
    static void fermentationRecipes(ServerWorld w)throws Exception{
        Object machine=read(Class.forName("forestry.api.recipes.RecipeManagers"),"fermenterManager");
        int standard=0,added=0;
        for(String name:new String[]{"oak_sapling","cactus","wheat","potato","sugar_cane","brown_mushroom","red_mushroom"}){
            int amount=name.equals("oak_sapling")?250:name.equals("potato")?100:50;
            for(int i=0;i<3;i++){
                Object found=call(machine,"findMatchingRecipe",w.func_199532_z(),stack("minecraft:"+name),serving(LIQUIDS[i],1000));
                ok(found!=null,"正式发酵机无匹配 "+name+" "+LIQUIDS[i]);
                ResourceLocation id=((IRecipe<?>)found).func_199560_c();
                if(id.func_110624_b().equals(MOD))added++;else if(id.func_110624_b().equals("forestry"))standard++;
                ok((int)call(found,"getFermentationValue")==amount&&(float)call(found,"getModifier")== (i==0?1f:1.5f)
                    &&call(found,"getOutput")==serving(FOREST+"biomass",1).getFluid(),"生物质发酵参数 "+id);
            }
        }
        ok(standard==9&&added==12,"正式与补齐发酵配方 "+standard+" / "+added);
    }
    static BlockPos fermenterPos(int i){return at(-6,1,2+i);}
    static void fermentStart(ServerWorld w){
        for(int i=0;i<LIQUIDS.length;i++){
            BlockPos pos=fermenterPos(i);
            place(w,pos,block(FOREST+"fermenter").func_176223_P());
            TileEntity machine=w.func_175625_s(pos);
            IFluidHandler tanks=machine.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY,Direction.NORTH).orElse(null);
            IEnergyStorage power=machine.getCapability(CapabilityEnergy.ENERGY,Direction.UP).orElse(null);
            ok(tanks!=null&&power!=null&&tanks.fill(serving(LIQUIDS[i],1000),IFluidHandler.FluidAction.EXECUTE)==1000,"灌入发酵原液 "+LIQUIDS[i]);
            for(int n=0;n<8;n++)power.receiveEnergy(2000,false);
            charged[i]=power.getEnergyStored();
            IInventory inv=(IInventory)machine;
            ItemStack crop=stack("minecraft:"+FERMENT_INPUTS[i]),fuel=stack(FOREST+"fertilizer_compound");
            ok(charged[i]>0&&inv.func_94041_b(0,crop)&&inv.func_94041_b(1,fuel),"供能及种料槽 "+FERMENT_INPUTS[i]);
            inv.func_70299_a(0,crop);inv.func_70299_a(1,fuel);
        }
    }
    static void fermentEnd(ServerWorld w){
        for(int i=0;i<LIQUIDS.length;i++){
            TileEntity machine=w.func_175625_s(fermenterPos(i));
            IInventory inv=(IInventory)machine;
            IFluidHandler tanks=machine.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY,Direction.NORTH).orElse(null);
            IEnergyStorage power=machine.getCapability(CapabilityEnergy.ENERGY,Direction.UP).orElse(null);
            FluidStack remaining=tanks.getFluidInTank(0),product=tanks.getFluidInTank(1);
            int used=charged[i]-power.getEnergyStored();
            System.out.println("JC_QA FORESTPORT_FERMENT_RESULT "+FERMENT_INPUTS[i]+" 原液="+LIQUIDS[i]+" 剩余="+remaining.getAmount()+" 生物质="+product.getAmount()+" 用电="+used);
            ok(used>0&&inv.func_70301_a(0).func_190926_b()&&inv.func_70301_a(1).func_190926_b(),"正常运行消耗电力与肥料 "+i);
            ok(remaining.isFluidEqual(serving(LIQUIDS[i],1))&&remaining.getAmount()==950,"原液消耗 "+i);
            ok(product.isFluidEqual(serving(FOREST+"biomass",1))&&product.getAmount()==(i==0?50:75),"实际生物质产量 "+i);
        }
    }
    static Collection<?> findFruit(ServerWorld w,BlockPos base,Object logic)throws Exception{
        Object controller=Class.forName("forestry.farming.multiblock.FarmController")
            .getConstructor(net.minecraft.world.World.class).newInstance(w);
        Object direction=Class.forName("forestry.api.farming.FarmDirection").getEnumConstants()[0];
        call(controller,"setFarmLogic",direction,logic);
        return (Collection<?>)call(logic,"harvest",w,controller,direction,1,base.func_177977_b());
    }
    static void orchard(ServerWorld w,PlayerEntity p)throws Exception{
        Object def=Class.forName("forestry.farming.FarmDefinition").getField("ORCHARD").get(null);
        Object props=call(def,"getProperties"),logic=call(props,"getLogic",true);
        BlockPos base=at(-16,2,7),leaf=base.func_177981_b(5);
        Object path=null;
        for(Object f:(Collection<?>)call(logic,"getFarmables"))if(f.getClass().getSimpleName().equals("OrchardPath"))path=f;
        ok(path!=null,"正式果园没有树干路径");
        BlockState log=block("minecraft:oak_log").func_176223_P();
        ok((boolean)call(path,"isSaplingAt",w,base,log)&&call(path,"getCropAt",w,base,log)==null,"只沿木干搜索，不砍树");
        for(String key:new String[]{"wheat","potatoes","carrots","beetroots"}){
            CropsBlock crop=(CropsBlock)block("minecraft:"+key);
            BlockState young=crop.func_176223_P(),ripe=crop.func_185528_e(crop.func_185526_g());
            ok((boolean)call(path,"isSaplingAt",w,base,young)&&!(boolean)call(path,"isSaplingAt",w,base,ripe)
                &&call(path,"getCropAt",w,base,ripe)==null,"不得采走普通农田 "+key);
        }
        BlockPos field=base.func_177982_a(1,0,0);
        place(w,field.func_177977_b(),block("minecraft:farmland").func_176223_P());
        CropsBlock wheat=(CropsBlock)block("minecraft:wheat");
        BlockState full=wheat.func_185528_e(wheat.func_185526_g());
        place(w,field,full);
        for(int i=0;i<5;i++)place(w,base.func_177981_b(i),log);
        Object cherry=Class.forName("forestry.arboriculture.genetics.TreeDefinition").getField("Cherry").get(null);
        ok(w.func_175623_d(leaf),"果园树冠位置应为空");
        placed.add(leaf);
        ok((boolean)call(cherry,"setLeaves",call(cherry,"getGenome"),w,p.func_146103_bH(),leaf,new Random(17)),"放入林业樱桃叶");
        TileEntity tile=w.func_175625_s(leaf);
        ok(tile!=null,"樱桃叶方块实体");
        // 通过正式版叶片存档指定有果的枝叶，保留实际树种；后续由林业决定成熟与采收。
        CompoundNBT saved=tile.func_189515_b(new CompoundNBT());
        saved.func_74757_a("FL",true);saved.func_74768_a("RT",0);
        tile.func_230337_a_(w.func_180495_p(leaf),saved);
        ok((boolean)call(tile,"hasFruit")&&number(tile,"getRipeness")==0&&findFruit(w,base,logic).isEmpty(),"不采未熟果");
        call(tile,"addRipeness",1F);
        ok(number(tile,"getRipeness")>=.9F,"樱桃叶未成熟");
        w.func_217377_a(base.func_177981_b(2),false);
        ok(findFruit(w,base,logic).isEmpty(),"不越过断干搜寻悬空树冠");
        place(w,base.func_177981_b(2),log);
        Collection<?> list=findFruit(w,base,logic);
        ok(list.size()==1&&leaf.equals(call(list.iterator().next(),"getPosition")),"沿五格树干寻找樱桃 "+list);
        Collection<?> harvest=(Collection<?>)call(list.iterator().next(),"harvest");
        ok(harvest!=null&&harvest.size()==1&&((ItemStack)harvest.iterator().next()).func_77973_b()==item("forestry:fruit_cherry"),"收获正式版樱桃 "+harvest);
        ok(number(tile,"getRipeness")==0&&findFruit(w,base,logic).isEmpty(),"收完后重置成熟度，不重复收获");
        for(int i=0;i<5;i++)ok(w.func_180495_p(base.func_177981_b(i))==log,"保留树干 "+i);
        ok(w.func_175625_s(leaf)==tile&&w.func_180495_p(field)==full,"采收保留树冠与农田");
    }
    static final String[] MUSHROOMS={"brown_mushroom","red_mushroom"};
    static BlockPos mushroomBase(){return at(-16,2,0);}
    static void shade(ServerWorld w){
        // 等待真实光照结算。遮光棚在温室和窑外侧上空，结束时同其他测试块一并拆除。
        for(int x=-8;x<=8;x++)for(int z=-8;z<=8;z++)
            place(w,mushroomBase().func_177982_a(x,15,z),Blocks.field_150348_b.func_176223_P());
        // 强光对照距中心至少十一格，防止海晶灯将暗处照亮到八级。
        place(w,mushroomBase().func_177982_a(1,1,-10),block("minecraft:sea_lantern").func_176223_P());
    }
    static void mushrooms(ServerWorld w)throws Exception{
        Object def=Class.forName("forestry.farming.FarmDefinition").getField("SHROOM").get(null);
        Object props=call(def,"getProperties");
        BlockPos pos=mushroomBase();
        int light=w.func_201696_r(pos.func_177984_a());
        ok(light<=7,"遮光棚未生效 "+light);
        BlockPos bright=pos.func_177982_a(0,0,-10);
        ok(w.func_201696_r(bright.func_177984_a())>7,"海晶灯未生效");
        Object direction=Class.forName("forestry.api.farming.FarmDirection").getEnumConstants()[0];
        for(int i=0;i<2;i++){
            String name=MUSHROOMS[i];
            ItemStack input=stack("minecraft:"+name);
            BlockState soil=block(i==0?"minecraft:mycelium":"minecraft:podzol").func_176223_P();
            Object logic=call(props,"getLogic",i==1);
            ok((boolean)call(props,"isAcceptedSoil",soil)&&(boolean)call(props,"isAcceptedSeedling",input),"农场未识别基质或种苗 "+name);
            Object controller=Class.forName("forestry.farming.multiblock.FarmController")
                .getConstructor(net.minecraft.world.World.class).newInstance(w);
            call(controller,"setFarmLogic",direction,logic);
            Object inventory=call(controller,"getFarmInventory");
            ok((boolean)call(inventory,"acceptsAsSeedling",input),"控制器拒收蘑菇 "+name);
            IInventory nursery=(IInventory)read(inventory,"germlingsInventory");
            nursery.func_70299_a(0,new ItemStack(input.func_77973_b(),2));
            Object farmable=null;
            for(Object f:(Collection<?>)call(logic,"getFarmables"))if((boolean)call(f,"isGermling",input))farmable=f;
            ok(farmable!=null,"正式蘑菇农场缺少 "+name);
            MushroomBlock seed=(MushroomBlock)block(ID+"farm_"+name);
            Block cap=block("minecraft:"+name+"_block"),stem=block("minecraft:mushroom_stem");
            BlockPos low=pos.func_177982_a(-4,0,-4),high=pos.func_177982_a(4,13,4);
            for(BlockPos q:BlockPos.func_218278_a(low,high))ok(w.func_175623_d(q),"蘑菇测试区非空 "+q);
            place(w,pos.func_177977_b(),soil);
            try{
                place(w,pos,stem.func_176223_P());
                ok(call(farmable,"getCropAt",w,pos,w.func_180495_p(pos))==null,"不应收走独立菇柄");
                place(w,pos.func_177984_a(),block("minecraft:"+MUSHROOMS[1-i]+"_block").func_176223_P());
                ok(call(farmable,"getCropAt",w,pos,w.func_180495_p(pos))==null,"不应收走异色菇柄");
                w.func_217377_a(pos.func_177984_a(),false);
                ok(!(boolean)call(logic,"cultivate",w,controller,pos.func_177977_b(),direction,1)&&
                    nursery.func_70301_a(0).func_190916_E()==2,"已有方块时不消耗种苗");
                w.func_217377_a(pos,false);
                ok((boolean)call(logic,"cultivate",w,controller,pos.func_177977_b(),direction,1)&&
                    nursery.func_70301_a(0).func_190916_E()==1,"农场种植并消耗一株 "+name);
                BlockState young=w.func_180495_p(pos);
                ok(young==seed.func_176223_P()&&young.func_204519_t()&&
                    (boolean)call(farmable,"isSaplingAt",w,pos,young),"幼苗和随机刻 "+young);
                List<ItemStack> drops=Block.func_220070_a(young,w,pos,null);
                ok(drops.size()==1&&drops.get(0).func_77973_b()==input.func_77973_b()&&drops.get(0).func_190916_E()==1,"幼苗掉落 "+drops);
                Random bone=new Random(17){int trial;@Override public float nextFloat(){return trial++==0?0.44f:0.46f;}};
                ok(seed.func_180670_a(w,bone,pos,young)&&!seed.func_180670_a(w,bone,pos,young),"骨粉成功率阈值 "+name);
                Random tick=new Random(41){@Override public int nextInt(int bound){return bound==2?0:super.nextInt(bound);}};
                seed.func_225542_b_(young,w,pos,tick);
                BlockState mature=w.func_180495_p(pos);
                ok(mature.toString().contains("mature=true"),"首次生长 "+mature);
                place(w,bright.func_177977_b(),soil);
                place(w,bright,mature);
                seed.func_225542_b_(mature,w,bright,tick);
                ok(w.func_180495_p(bright)==mature,"亮处不应自然长大 "+name);
                w.func_217377_a(bright,false);
                place(w,pos.func_177981_b(2),Blocks.field_150348_b.func_176223_P());
                seed.func_225535_a_(w,new Random(43),pos,mature);
                ok(w.func_180495_p(pos)==young,"空间不足应退回幼苗 "+name);
                w.func_217377_a(pos.func_177981_b(2),false);
                if(i==0){
                    seed.func_225542_b_(young,w,pos,tick);
                    seed.func_225542_b_(w.func_180495_p(pos),w,pos,tick);
                }else seed.func_225535_a_(w,new Random(73),pos,young);
                int stems=0,caps=0,total=0;
                for(BlockPos q:BlockPos.func_218278_a(low,high)){
                    Block b=w.func_180495_p(q).func_177230_c();
                    if(b==stem)stems++;
                    if(b==cap)caps++;
                }
                ok(stems>0&&caps>0,"巨型蘑菇未生成 "+name+" "+w.func_180495_p(pos));
                Collection<?> crops=(Collection<?>)call(logic,"harvest",w,controller,direction,1,pos.func_177977_b());
                ok(crops.size()==stems+caps,"巨蘑连通采收 "+crops.size()+"/"+(stems+caps));
                int stemsCut=0,capsCut=0;
                for(Object crop:crops){
                    BlockPos harvestedPos=(BlockPos)call(crop,"getPosition");
                    Block from=w.func_180495_p(harvestedPos).func_177230_c();
                    ok(read(crop,"cap")==cap,"菇柄和菇盖的掉落品种不符 "+name);
                    if(from==stem)stemsCut++;
                    if(from==cap)capsCut++;
                    Collection<?> harvested=(Collection<?>)call(crop,"harvest");
                    ok(harvested!=null,"菇柄或菇盖因邻接更新未收获 "+crop);
                    for(Object d:harvested){
                        ItemStack result=(ItemStack)d;
                        ok(!result.func_190926_b()&&result.func_190916_E()<=2&&result.func_77973_b()==input.func_77973_b(),"掉落品种或数量不符 "+result);
                        total+=result.func_190916_E();
                    }
                }
                ok(stemsCut==stems&&capsCut==caps,"应收完全部菇柄和菇盖 "+name);
                for(BlockPos q:BlockPos.func_218278_a(low,high))ok(w.func_175623_d(q),"收获后有残留 "+q);
                System.out.println("JC_QA FORESTPORT_FARM_RESULT "+name+" 光照="+light+" 菇柄="+stems+" 菇盖="+caps+" 收获="+total);
            }finally{
                for(BlockPos q:BlockPos.func_218278_a(low,high)){
                    Block b=w.func_180495_p(q).func_177230_c();
                    if(b==seed||b==stem||b==cap)w.func_217377_a(q,false);
                }
            }
        }
    }
    static void mushroomModels(Minecraft m){
        IBakedModel missing=m.func_209506_al().func_174951_a();
        for(String key:MUSHROOMS)for(BlockState state:block(ID+"farm_"+key).func_176194_O().func_177619_a()){
            ok(item(ID+"farm_"+key).func_77640_w()==null,"农用蘑菇苗不应在创造栏中出现 "+key);
            IBakedModel model=m.func_175602_ab().func_184389_a(state);
            List<BakedQuad> quads=model.func_200117_a(state,null,new Random(0));
            ok(model!=missing&&!quads.isEmpty(),"蘑菇苗模型 "+state);
            for(BakedQuad q:quads)ok(q.func_187508_a().func_195668_m().func_110623_a().contains(key),"蘑菇苗材质 "+state);
        }
    }
    static Object genomeSpecies(ItemStack s)throws Exception{
        Optional<?> bee=(Optional<?>)call(Class.forName("genetics.api.GeneticHelper"),"getIndividual",s);
        if(!bee.isPresent())return null;
        Object genome=Class.forName("genetics.api.individual.IIndividual").getMethod("getGenome").invoke(bee.get());
        return Class.forName("genetics.api.individual.IGenome").getMethod("getPrimary").invoke(genome);
    }
    static String verifyPrice(MerchantOffer offer)throws Exception{
        ItemStack first=offer.func_222218_a(),second=offer.func_222202_c(),made=offer.func_222206_f();
        boolean emerald=second.func_77973_b()==item("minecraft:emerald");
        String name=emerald?"MONASTIC":"ENDED";
        ok(first.func_77973_b()==item(FOREST+(emerald?"bee_princess_ge":"bee_drone_ge"))&&first.func_190916_E()==1,
           "正式交易首件 "+name);
        int price=second.func_190916_E();
        ok(emerald?price>=10&&price<=64:
           second.func_77973_b()==item("minecraft:ender_eye")&&price>=12&&price<=16,"第二件及定价 "+name);
        ok(offer.func_222214_i()==8&&offer.func_222210_n()==15&&offer.func_222213_g()==0,"次数与经验 "+name);
        ok(made.func_77973_b()==item(FOREST+"bee_drone_ge")&&made.func_190916_E()==1,"交易只得一只雄蜂 "+name);
        Object def=Class.forName("forestry.apiculture.genetics.BeeDefinition").getField(name).get(null);
        ok(made.func_179543_a("Individual")!=null&&genomeSpecies(made)==call(def,"getSpecies"),"读回正式蜂种 "+name);
        return name;
    }
    static VillagerProfession profession(String name,String work,int... pools){
        ResourceLocation id=new ResourceLocation(FOREST+name);
        VillagerProfession job=ForgeRegistries.PROFESSIONS.getValue(id);
        ok(ForgeRegistries.PROFESSIONS.containsKey(id)&&job!=null&&id.equals(job.getRegistryName()),
            "职业未登记 "+id+" 实际="+(job==null?null:job.getRegistryName()));
        PointOfInterestType site=job.func_221149_b();
        ok(id.equals(site.getRegistryName())&&ForgeRegistries.POI_TYPES.getValue(id)==site,"职业工作点 "+id);
        for(BlockState s:block(FOREST+work).func_176194_O().func_177619_a()){
            ok(PointOfInterestType.func_221047_b(s).orElse(null)==site,"工作点方块状态 "+s);
        }
        ok(VillagerTrades.field_221239_a.containsKey(job),"交易职业注册 "+id);
        int[] count=new int[pools.length];
        for(int i=0;i<count.length;i++){
            VillagerTrades.ITrade[] offers=VillagerTrades.field_221239_a.get(job).get(i+1);
            count[i]=offers==null?0:offers.length;
        }
        System.out.println("JC_QA FORESTPORT_JOB_RESULT "+id+" 工作点="+work+" 交易池="+Arrays.toString(count));
        ok(Arrays.equals(pools,count),"四级交易池 "+id+" 实际="+Arrays.toString(count));
        return job;
    }
    static void workSite(ServerWorld w,BlockPos pos,String career){
        VillagerProfession expected=ForgeRegistries.PROFESSIONS.getValue(new ResourceLocation(FOREST+career));
        ok(expected!=null&&expected!=VillagerProfession.field_221151_a&&
            w.func_217443_B().func_219148_c(pos).orElse(null)==expected.func_221149_b(),"世界工作点登记 "+career);
        VillagerEntity villager=net.minecraft.entity.EntityType.field_200756_av.func_200721_a(w);
        ok(villager!=null,"生成无业村民");
        try{
            ok(villager.func_213700_eh().func_221130_b()==VillagerProfession.field_221151_a,"初始村民无业");
            villager.func_70107_b(pos.func_177958_n()+0.5,pos.func_177956_o(),pos.func_177952_p()+1.5);
            // 只给出可到达的候选地点，职业由原版任务读取世界中的实际工作点后分配。
            GlobalPos site=GlobalPos.func_239648_a_(w.func_234923_W_(),pos);
            villager.func_213375_cj().func_218205_a(MemoryModuleType.field_234101_d_,site);
            ok(new AssignProfessionTask().func_220378_b(w,villager,w.func_82737_E()),"接受工作地点 "+career);
            ok(villager.func_213700_eh().func_221130_b()==expected&&
                site.equals(villager.func_213375_cj().func_218207_c(MemoryModuleType.field_220942_c).orElse(null)),
                "正式任务认领工作点 "+career+" 实际="+villager.func_213700_eh().func_221130_b());
            ok(villager.func_213706_dY().size()==2,"新手交易 "+career);
        }finally{
            villager.func_213375_cj().func_218189_b(MemoryModuleType.field_220942_c);
            villager.func_70106_y();
        }
    }
    static void arborist(ServerWorld w)throws Exception{
        VillagerProfession job=profession("arborist","escritoire",2,3,2,2);
        VillagerEntity villager=net.minecraft.entity.EntityType.field_200756_av.func_200721_a(w);
        ok(villager!=null,"生成树艺师");
        try{
            villager.func_213753_a(villager.func_213700_eh().func_221126_a(job).func_221135_a(4));
            MerchantOffers actual=villager.func_213706_dY();
            ok(actual.size()==2,"实际树艺师报价 "+actual.size());
            Set<Item> goods=new HashSet<>();
            for(MerchantOffer offer:new MerchantOffers(actual.func_222199_a())){
                ItemStack buy=offer.func_222218_a(),made=offer.func_222206_f();
                int price=buy.func_190916_E();
                ok(buy.func_77973_b()==item("minecraft:emerald")&&price>=5&&price<=20&&offer.func_222202_c().func_190926_b(),
                    "树艺师原价 "+buy);
                ok(offer.func_222214_i()==8&&offer.func_222210_n()==15&&made.func_190916_E()==1,
                    "树艺师次数、经验和产量 "+made);
                ok(genomeSpecies(made)!=null,"树艺师产物未保留树种 "+made);
                goods.add(made.func_77973_b());
            }
            ok(goods.contains(item(FOREST+"sapling"))&&goods.contains(item(FOREST+"pollen_fertile")),"树苗和花粉各一份 "+goods);
        }finally{villager.func_70106_y();}
    }
    static void beekeeper(ServerWorld w)throws Exception{
        VillagerProfession keeper=profession("beekeeper","bee_house",3,2,3,2);
        VillagerEntity villager=net.minecraft.entity.EntityType.field_200756_av.func_200721_a(w);
        ok(villager!=null,"生成交易用村民");
        try{
            villager.func_213753_a(villager.func_213700_eh().func_221126_a(keeper).func_221135_a(4));
            VillagerTrades.ITrade[] trades=VillagerTrades.field_221239_a.get(keeper).get(4);
            ok(trades!=null&&trades.length==2,"保留四级交易池两条报价");
            int rawBlank=0;
            for(VillagerTrades.ITrade t:trades){
                ok(t.getClass().getName().equals("jurassic.forest.ApiaryTrade"),"原生养蜂工厂补全");
                VillagerTrades.ITrade old=(VillagerTrades.ITrade)read(t,"original");
                MerchantOffer baseline=old.func_221182_a(villager,new Random(228));
                ItemStack unchanged=baseline.func_222206_f();
                if(unchanged.func_179543_a("Individual")==null&&genomeSpecies(unchanged)==null)rawBlank++;
                // 同一随机种子下，除售出物品的数据外，整个报价必须逐项相同。
                for(int seed:new int[]{0,228,13009}){
                    MerchantOffer before=old.func_221182_a(villager,new Random(seed));
                    MerchantOffer after=t.func_221182_a(villager,new Random(seed));
                    CompoundNBT a=before.func_222208_r(),b=after.func_222208_r();
                    a.func_82580_o("sell");b.func_82580_o("sell");
                    ok(a.equals(b),"价格、输入、经验与交易次数不变 "+seed);
                    verifyPrice(after);
                }
            }
            ok(rawBlank==2,"复现原交易缺失物种 "+rawBlank);
            MerchantOffers actual=villager.func_213706_dY();
            ok(actual.size()==2,"实际村民交易生成");
            MerchantOffers restored=new MerchantOffers(actual.func_222199_a());
            net.minecraft.network.PacketBuffer buf=new net.minecraft.network.PacketBuffer(io.netty.buffer.Unpooled.buffer());
            try{
                actual.func_222196_a(buf);
                MerchantOffers synced=MerchantOffers.func_222198_b(buf);
                Set<String> species=new TreeSet<>();
                for(int i=0;i<actual.size();i++){
                    MerchantOffer offer=actual.get(i);
                    String name=verifyPrice(offer);
                    ok(name.equals(verifyPrice(restored.get(i)))&&name.equals(verifyPrice(synced.get(i))),"报价存档与网络同步 "+name);
                    ItemStack first=offer.func_222218_a().func_77946_l(),second=offer.func_222202_c().func_77946_l();
                    ok(offer.func_222215_b(first,second)&&first.func_190926_b()&&second.func_190926_b(),"成交扣除两组原价物品 "+name);
                    ok(genomeSpecies(offer.func_222206_f())!=null,"成交物保留基因 "+name);
                    species.add(name);
                }
                ok(species.size()==2,"修道和末地雄蜂各一只");
                System.out.println("JC_QA FORESTPORT_TRADE_RESULT 原工厂空基因="+rawBlank+" 成交蜂种="+species+" 存档与同步有效");
            }finally{buf.release();}
        }finally{villager.func_70106_y();}
    }
    static Object readButterfly(ItemStack stack)throws Exception{
        Optional<?> found=(Optional<?>)call(Class.forName("genetics.api.GeneticHelper"),"getIndividual",stack);
        ok(found.isPresent(),"正式林业未识别成蝶或血清 "+stack);
        return found.get();
    }
    static CompoundNBT genomeData(Object genome)throws Exception{
        return (CompoundNBT)call(genome,"writeToNBT",new CompoundNBT());
    }
    static void butterflyMating(ServerWorld w)throws Exception{
        Class<?> defs=Class.forName("forestry.lepidopterology.genetics.ButterflyDefinition");
        Class<?> types=Class.forName("forestry.api.lepidopterology.genetics.EnumFlutterType");
        Object first=read(defs,"CabbageWhite"),second=read(defs,"Brimstone");
        ItemStack adult=(ItemStack)call(first,"getMemberStack",read(types,"BUTTERFLY"));
        ItemStack serum=(ItemStack)call(second,"getMemberStack",read(types,"SERUM"));
        ItemStack oldAdult=adult.func_77946_l(),oldSerum=serum.func_77946_l();
        CompoundNBT parent=genomeData(call(readButterfly(adult),"getGenome"));
        CompoundNBT donor=genomeData(call(readButterfly(serum),"getGenome"));
        ok(!parent.equals(donor),"双亲必须为不同物种");
        net.minecraft.item.crafting.ICraftingRecipe craft=(net.minecraft.item.crafting.ICraftingRecipe)recipe(w,ID+"butterfly_mating");
        ok(craft.func_194133_a(2,1)&&!craft.func_194133_a(1,1),"最少两格");
        for(int size:new int[]{2,3}){
            net.minecraft.inventory.CraftingInventory grid=new net.minecraft.inventory.CraftingInventory(
                new Container(null,0){public boolean func_75145_c(PlayerEntity p){return true;}},size,size);
            int a=size==2?0:8,b=size==2?3:2;
            grid.func_70299_a(a,adult);
            ok(!craft.func_77569_a(grid,w),"缺少血清");
            grid.func_70299_a(b,serum);
            ok(w.func_199532_z().func_215371_a(net.minecraft.item.crafting.IRecipeType.field_222149_a,grid,w).orElse(null)==craft,"通过正式配方管理器 "+size);
            ItemStack output=craft.func_77572_b(grid);
            ok(output.func_77973_b()==adult.func_77973_b()&&output.func_190916_E()==1,"输出一只成蝶");
            ItemStack reloaded=ItemStack.func_199557_a(output.func_77955_b(new CompoundNBT()));
            Object mated=readButterfly(reloaded);
            Optional<?> mate=(Optional<?>)call(mated,"getMate");
            ok(parent.equals(genomeData(call(mated,"getGenome")))&&mate.isPresent()&&donor.equals(genomeData(mate.get())),"保留母本和供体的完整基因");
            ok(ItemStack.func_77989_b(oldAdult,adult)&&ItemStack.func_77989_b(oldSerum,serum),"合成预览不得改写原料");
            grid.func_70299_a(a,reloaded);
            ok(!craft.func_77569_a(grid,w)&&craft.func_77572_b(grid).func_190926_b(),"已经交配不能覆盖伴侣");
            grid.func_70299_a(a,adult);
            grid.func_70299_a(1,stack("minecraft:diamond"));
            ok(!craft.func_77569_a(grid,w),"不误消耗杂物");
            grid.func_70299_a(1,serum);
            ok(!craft.func_77569_a(grid,w),"拒绝两份血清");
            grid.func_70299_a(1,ItemStack.field_190927_a);
            grid.func_70299_a(b,(ItemStack)call(second,"getMemberStack",read(types,"CATERPILLAR")));
            ok(!craft.func_77569_a(grid,w),"毛虫不能代替血清");
        }
    }
    static void run(ServerWorld w,PlayerEntity p){
        if(!net.minecraftforge.fml.ModList.get().isLoaded(MOD))return;
        if(room())test("FORESTPORT_BEEKEEPER",()->beekeeper(w));
        if(room())test("FORESTPORT_BUTTERFLY_MATING",()->butterflyMating(w));
        if(room())test("FORESTPORT_FERMENT_RECIPES",()->fermentationRecipes(w));
        if(room()&&hasGD())test("FORESTPORT_COLOR_GOODS",()->colorGoods(w));
        if(room())test("FORESTPORT_ARBORIST",()->arborist(w));
        if(room())test("FORESTPORT_KILN_RULES",()->kilnRules(w));
        if(room())test("FORESTPORT_CRATES",()->checkCrates(w,p));
        if(room())test("FORESTPORT_BAGS",()->checkBackpacks(p));
        if(room())test("FORESTPORT_NATURALISTS",()->{
            checkBag("apiarist_bag",125,FOREST+"bee_drone_ge",FOREST+"bee_queen_ge",FOREST+"bee_princess_ge");
            checkBag("lepidopterist_bag",125,FOREST+"butterfly_ge",FOREST+"caterpillar_ge");
        });
        if(room())test("FORESTPORT_POST",()->{
            for(String value:new String[]{"1n","2n","5n","10n"}){
                IRecipe<?> r=recipe(w,ID+"carpenter/stamp_"+value);
                ItemStack stamps=(ItemStack)call(r,"getResult");
                FluidStack oil=(FluidStack)call(r,"getFluidResource");
                ok(stamps.func_77973_b()==item(FOREST+"stamp_"+value)&&stamps.func_190916_E()==9,"木工机票面 "+value);
                ok((int)call(r,"getPackagingTime")==10&&oil.getAmount()==300&&
                    String.valueOf(oil.getFluid().getRegistryName()).equals(FOREST+"seed_oil"),"种子油 300 mB");
            }
            for(String value:new String[]{"20n","50n","100n"})
                ok(!w.func_199532_z().func_215367_a(new ResourceLocation(ID+"carpenter/stamp_"+value)).isPresent(),"保留不可生产的收藏票 "+value);
            IRecipe<?> paper=recipe(w,ID+"paper_from_emptied_letters");
            ok(paper.func_77571_b().func_77973_b()==item("minecraft:paper")&&paper.func_192400_c().size()==3,"回收三张空信封");
            for(String size:new String[]{"empty","small","big"}){
                ok(paper.func_192400_c().get(0).test(stack(FOREST+"letter_"+size+"_emptied")),"无附件的已取信件");
                ok(!paper.func_192400_c().get(0).test(stack(FOREST+"letter_"+size+"_fresh")),"新信封不回收");
            }
        });
        if(room())test("FORESTPORT_VESSELS",()->{
            int i=0;
            for(String key:new String[]{"can","capsule","refractory"}){
                IRecipe<?> r=recipe(w,ID+key);
                ItemStack made=r.func_77571_b().func_77946_l();
                ok(made.func_77973_b()==item(FOREST+key)&&made.func_190916_E()==(i++==0?12:4),"原包 EASY 产量 "+key+" "+made);
                ok(r.func_192400_c().stream().filter(in->in.func_193365_a().length>0).count()==3,"锡罐和胶囊原料 "+key);
                made.func_190920_e(1);
                net.minecraftforge.fluids.capability.IFluidHandlerItem container=FluidUtil.getFluidHandler(made).orElse(null);
                ok(container!=null&&container.fill(new FluidStack(Fluids.field_204546_a,1000),IFluidHandler.FluidAction.EXECUTE)==1000,"容器实际接水 "+key);
                ok(container.drain(1000,IFluidHandler.FluidAction.EXECUTE).getAmount()==1000,"容器出水 "+key);
            }
            for(String path:new String[]{"bottler","ambrosia","honey_pot","bog_earth_can","bog_earth_wax_capsule","bog_earth_refractory"})
                recipe(w,FOREST+path);
        });
        if(room())test("FORESTPORT_GREEN_RECIPES",()->{
            for(String part:PARTS){
                String id=HOUSE+part;
                ok(block(id)!=null&&!stack(id).func_190926_b(),"温室部件 "+id);
                if(part.equals("butterfly_hatch"))continue;
                IRecipe<?> r=recipe(w,id);
                ok(r.func_77571_b().func_77973_b()==item(id),"产物 "+id);
                for(net.minecraft.item.crafting.Ingredient in:r.func_192400_c())if(in!=net.minecraft.item.crafting.Ingredient.field_193370_a)
                    ok(in.func_193365_a().length>0,"温室配方原料 "+id);
            }
            recipe(w,ID+"carpenter/camouflaged_paneling");
            ok(!stack(ID+"camouflaged_paneling").func_190926_b(),"伪装镶板");
        });
        test("FORESTPORT_RECIPES",()->{
            for(String name:new String[]{"sapling","honeydrop","butterfly"}){
                IRecipe<?> r=recipe(w,ID+"foresters_manual_"+name);
                ok(r.func_77571_b().func_77973_b()==item(FOREST+"foresters_manual"),"手册产物 "+name);
                ok(r.func_192400_c().size()==2&&r.func_192400_c().get(1).func_193365_a().length>0,"手册原料 "+name);
            }
            for(String path:new String[]{"carpenter/habitat_screen","carpenter/portable_analyzer","fermenter/honeydew"})
                recipe(w,FOREST+path);
            for(String name:new String[]{TOOL,SHORT,CURE,NORMAL,CRYSTAL,FOREST+"bucket_short_mead",FOREST+"portable_alyzer",FOREST+"habitat_screen"})
                ok(!stack(name).func_190926_b(),"物品 "+name);
            for(String name:new String[]{TOOL,SHORT}){
                IRecipe<?> r=recipe(w,name);
                ok(r.func_77571_b().func_77973_b()==item(name),"物品配方 "+name);
                for(net.minecraft.item.crafting.Ingredient in:r.func_192400_c())ok(in.func_193365_a().length>0,"有效材料 "+name);
            }
        });
    }
    static Container open(ServerWorld w,PlayerEntity p){
        ItemStack tool=p.func_184614_ca();
        ok(tool.func_77973_b()==item(TOOL),"浸泡器在手");
        tool.func_77957_a(w,p,Hand.MAIN_HAND);
        Container menu=p.field_71070_bA;
        ok(menu.getClass().getName().equals("jurassic.forest.Infusion")&&menu.field_75151_b.size()==42,"真实六格容器");
        ok(!menu.func_75139_a(1).func_75214_a(stack(SHORT))&&!menu.func_75139_a(0).func_75214_a(stack(CRYSTAL)),"输出只取，酒瓶槽拒收花粉");
        ok(!menu.func_75139_a(33+p.field_71071_by.field_70461_c).func_82869_a(p),"手持工具不可移出");
        return menu;
    }
    static void dose(PlayerEntity p,ServerWorld w,ItemStack s){
        CompoundNBT food=new CompoundNBT();
        p.func_71024_bL().func_75117_b(food);
        EffectInstance poison=p.func_70660_b(Effects.field_76436_u);
        try{
            p.func_195064_c(new EffectInstance(Effects.field_76436_u,100));
            ok(p.func_70644_a(Effects.field_76436_u),"解毒前");
            s.func_77950_b(w,p);
            ok(!p.func_70644_a(Effects.field_76436_u),"普通花粉完全解除中毒");
        }finally{
            p.func_195063_d(Effects.field_76436_u);
            if(poison!=null)p.func_195064_c(poison);
            p.func_71024_bL().func_75112_a(food);
        }
    }
    static void ui(ServerWorld w,PlayerEntity p,int t)throws Exception{
        if(room()){greenUi(w,p,t);return;}
        if(t==45){
            held=p.func_184614_ca();p.func_184611_a(Hand.MAIN_HAND,stack(TOOL));
            Container c=open(w,p);
            c.func_75139_a(2).func_75215_d(new ItemStack(item(NORMAL),3));c.func_75142_b();
        }
        if(t==90){
            Container c=p.field_71070_bA;
            c.func_75139_a(0).func_75215_d(stack(SHORT));c.func_75142_b();
            ItemStack output=c.func_75139_a(1).func_75211_c();
            ok(output.func_77973_b()==item(CURE)&&output.func_77978_p().func_74762_e("Antidote")==21,"强效解毒酒");
            ok(c.func_75139_a(2).func_75211_c().func_190916_E()==2,"扣一份花粉");
            c.func_75139_a(0).func_75215_d(stack(SHORT));c.func_75142_b();
            ok(c.func_75139_a(0).func_75216_d()&&c.func_75139_a(2).func_75211_c().func_190916_E()==2,"成品已满停止消耗");
        }
        if(t==143){
            p.func_71053_j();
            ItemStack restored=ItemStack.func_199557_a(p.func_184614_ca().func_77955_b(new CompoundNBT()));
            p.func_184611_a(Hand.MAIN_HAND,restored);
            Container c=open(w,p);
            ok(c.func_75139_a(0).func_75216_d()&&c.func_75139_a(2).func_75211_c().func_190916_E()==2,"容器读回");
            dose(p,w,c.func_75139_a(1).func_75211_c().func_77946_l());
            c.func_75139_a(2).func_75215_d(ItemStack.field_190927_a);
            c.func_75139_a(5).func_75215_d(new ItemStack(item(CRYSTAL),2));
            c.func_75139_a(1).func_75215_d(ItemStack.field_190927_a);
            c.func_75142_b();
            ok(c.func_75139_a(1).func_75211_c().func_77978_p().func_74762_e("Antidote")==20,"结晶花粉弱效配方");
        }
        if(t==204){
            p.func_71053_j();p.func_184611_a(Hand.MAIN_HAND,held);
        }
    }
    static void inspect(Minecraft m,int t)throws Exception{
        if(room()){greenInspect(m,t);return;}
        if(t!=82&&t!=133&&t!=192)return;
        ok(m.field_71462_r!=null&&m.field_71462_r.getClass().getName().equals("jurassic.forest.ForestView"),"打开旧浸泡器界面");
        Container c=m.field_71439_g.field_71070_bA;
        if(t==82)ok(c.func_75139_a(2).func_75211_c().func_190916_E()==3,"初始花粉");
        if(t>82)ok(c.func_75139_a(1).func_75211_c().func_77973_b()==item(CURE),"成品同步");
        net.minecraft.util.ScreenShotHelper.func_148259_a(m.field_71412_D,"QA-forestport-"+t+".png",m.func_228018_at_().func_198109_k(),m.func_228018_at_().func_198091_l(),m.func_147110_a(),
            msg->System.out.println("JC_QA FORESTPORT shot "+msg.getString()));
    }

    static BlockPos origin;
    static double returnX,returnY,returnZ;
    static int pausedEnergy,pausedWater;
    static float baseTemp,baseHumidity;
    static IEnergyStorage gear;
    static IFluidHandler valve;
    static IItemHandler hatch,relay;
    static final List<BlockPos> placed=new ArrayList<>();
    static final List<Entity> minecarts=new ArrayList<>();
    static boolean originalHud;
    static BlockPos at(int x,int y,int z){return origin.func_177982_a(x,y,z);}
    static void place(ServerWorld w,BlockPos pos,BlockState state){
        if(!placed.contains(pos)){
            ok(w.func_175623_d(pos),"测试空间需为空 "+pos);
            placed.add(pos);
        }
        w.func_180501_a(pos,state,2);
        ok(w.func_180495_p(pos).func_177230_c()==state.func_177230_c(),"布置 "+pos+" "+state);
    }
    static void part(ServerWorld w,int x,int y,int z,String code){place(w,at(x,y,z),block(HOUSE+code).func_176223_P());}
    static void hit(ServerWorld w,PlayerEntity p,BlockPos pos){
        BlockState s=w.func_180495_p(pos);
        ItemStack old=p.func_184614_ca();
        try{
            p.func_184611_a(Hand.MAIN_HAND,ItemStack.field_190927_a);
            s.func_177230_c().func_225533_a_(s,w,pos,p,Hand.MAIN_HAND,
                new BlockRayTraceResult(Vector3d.func_237492_c_(pos),Direction.NORTH,pos,false));
        }finally{p.func_184611_a(Hand.MAIN_HAND,old);}
    }
    static CompoundNBT data(ServerWorld w,BlockPos pos){return w.func_175625_s(pos).func_189515_b(new CompoundNBT());}
    static Object climate()throws Exception{return read(Class.forName("forestry.api.climate.ClimateManager"),"climateRoot");}
    static float number(Object state,String method)throws Exception{return ((Number)call(state,method)).floatValue();}
    static void greenUi(ServerWorld w,PlayerEntity p,int t)throws Exception{
        if(t==45){
            placed.clear();
            returnX=p.func_226277_ct_();returnY=p.func_226278_cu_();returnZ=p.func_226281_cx_();
            origin=new BlockPos(returnX+20,226,returnZ+20);
            for(int z=-7;z<0;z++)for(int x=0;x<7;x++)place(w,at(x,0,z),block("minecraft:smooth_stone").func_176223_P());
            p.func_70634_a(origin.func_177958_n()+3.5,227,origin.func_177952_p()-5.5);
            for(int x=0;x<7;x++)for(int y=0;y<5;y++)for(int z=0;z<5;z++){
                if(x*z*y!=0&&x!=6&&z!=4&&y!=4)continue;
                String code=y==0||x%6==0||y==4&&z%4==0?"plain":"glass";
                if(z==0&&y==1)code=new String[]{"plain","gearbox","valve","door","heater","control","plain"}[x];
                if(z==0&&y==2)code=new String[]{"plain","hatch_input","glass","door","butterfly_hatch","glass","plain"}[x];
                if(x==0&&z==2&&y==2)code="hatch_output";
                if(code.equals("door")){
                    BlockState state=block(HOUSE+code).func_176223_P().func_206870_a(DoorBlock.field_176523_O,y==1?DoubleBlockHalf.LOWER:DoubleBlockHalf.UPPER);
                    place(w,at(x,y,z),state);
                }else part(w,x,y,z,code);
            }
            part(w,3,3,2,"sprinkler");
            place(w,at(1,2,1),block("minecraft:chest").func_176223_P());
            place(w,at(-1,2,2),block("minecraft:barrel").func_176223_P());
            place(w,at(4,1,3),block("minecraft:sea_lantern").func_176223_P());
            test("FORESTPORT_BUILD",()->build(w,p));
            place(w,at(2,2,2),block("forestry:apiary").func_176223_P());
            Object original=call(climate(),"getBiomeState",w,origin);
            baseTemp=number(original,"getTemperature");baseHumidity=number(original,"getHumidity");
            test("FORESTPORT_RELAY",()->transfer(w,p));
            test("FORESTPORT_ROOF",()->roof(w));
            test("FORESTPORT_CLIMATE_START",()->supply(w));
            test("FORESTPORT_CARTS",()->carts(w,p));
            test("FORESTPORT_KILN_START",()->kilnStart(w,p));
            test("FORESTPORT_SHROOM_SHADE",()->shade(w));
            test("FORESTPORT_FERMENT_START",()->fermentStart(w));
            if(hasGD())test("FORESTPORT_PRESS_START",()->pressStart(w));
            test("FORESTPORT_JOB_BLOCKS",()->{
                place(w,at(-5,1,-7),block(FOREST+"bee_house").func_176223_P());
                place(w,at(-5,1,-4),block(FOREST+"escritoire").func_176223_P());
            });
        }
        if(t==90){
            test("FORESTPORT_KILN_NBT",()->kilnResume(w,p));
            test("FORESTPORT_SHROOM",()->mushrooms(w));
            test("FORESTPORT_ORCHARD",()->orchard(w,p));
            test("FORESTPORT_JOB_SITES",()->{
                workSite(w,at(-5,1,-7),"beekeeper");
                workSite(w,at(-5,1,-4),"arborist");
            });
            test("FORESTPORT_CART_TICK",()->{
                ok(minecarts.size()==2,"两辆养蜂矿车");
                for(Entity cart:minecarts)ok(cart.func_70089_S()&&cart.field_70173_aa>0&&
                    call(cart,"getOwner")!=null,"矿车实体更新 "+cart);
            });
            test("FORESTPORT_CLIMATE",()->measure(w,p));
            test("FORESTPORT_BEE_HOUSE",()->climateHousing(w));
            test("FORESTPORT_ACCESS",()->access(w,p));
        }
        if(t==143)test("FORESTPORT_CAMOUFLAGE",()->paint(w,p));
        if(t==204){
            test("FORESTPORT_KILN_FINISH",()->kilnFinish(w));
            test("FORESTPORT_FERMENT_FINISH",()->fermentEnd(w));
            if(hasGD())test("FORESTPORT_PRESS_FINISH",()->pressEnd(w));
            test("FORESTPORT_COCOON",()->cocoon(w,p));
            hit(w,p,at(4,2,0));
            ok(p.field_71070_bA.getClass().getName().equals("jurassic.forest.GreenMenu")&&p.field_71070_bA.field_75151_b.size()==40,"真实蝴蝶收集口");
        }
        if(t==254){
            p.func_71053_j();
            p.func_70634_a(returnX,returnY,returnZ);
            try{
                ok(gear!=null&&valve!=null&&gear.getEnergyStored()<pausedEnergy&&valve.getFluidInTank(0).getAmount()<pausedWater,"解除红石后重新工作");
                int extracted=0;
                for(int i=0;i<4;i++)extracted+=hatch.extractItem(i,64,false).func_190916_E();
                ok(extracted>0,"管道取出破茧掉落");
            }finally{
                for(Entity cart:minecarts)cart.func_70106_y();
                minecarts.clear();
                for(int i=placed.size()-1;i>=0;i--)w.func_180501_a(placed.get(i),Blocks.field_150350_a.func_176223_P(),2);
                placed.clear();gear=null;valve=null;relay=null;hatch=null;
            }
        }
    }

    static void transfer(ServerWorld w,PlayerEntity p)throws Exception{
        BlockPos input=at(1,2,0),output=at(0,2,2);
        relay=w.func_175625_s(input).getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY,Direction.NORTH).orElse(null);
        IItemHandler reverse=w.func_175625_s(output).getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY,Direction.EAST).orElse(null);
        ok(relay!=null&&reverse!=null&&relay.getSlots()==27&&reverse.getSlots()==27,"双向舱口连接");
        ok(!w.func_175625_s(input).getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY,Direction.SOUTH).isPresent(),"不从反面重复连接");
        ok(relay.insertItem(0,stack("minecraft:apple"),false).func_190926_b(),"外侧存入内箱");
        ok(reverse.insertItem(0,stack("minecraft:carrot"),false).func_190926_b(),"内侧存入外桶");
        ok(((IInventory)w.func_175625_s(at(1,2,1))).func_70301_a(0).func_77973_b()==item("minecraft:apple"),"苹果进入真实箱子");
        ok(((IInventory)w.func_175625_s(at(-1,2,2))).func_70301_a(0).func_77973_b()==item("minecraft:carrot"),"胡萝卜进入真实木桶");
        try{
            w.func_180501_a(at(5,2,4),Blocks.field_150350_a.func_176223_P(),2);
            ok(relay.extractItem(0,1,false).func_190926_b(),"拆掉外墙后旧引用失效");
            part(w,5,2,4,"butterfly_hatch");
            ok(reverse.extractItem(0,1,false).func_190926_b(),"两个蝴蝶仓不能组装");
        }finally{part(w,5,2,4,"glass");}
        ok(relay.extractItem(0,1,false).func_77973_b()==item("minecraft:apple"),"补墙后旧引用重新链接");
        ok(reverse.extractItem(0,1,false).func_77973_b()==item("minecraft:carrot"),"外桶无丢失");
        hit(w,p,at(3,1,0));
        ok(w.func_180495_p(at(3,1,0)).func_177229_b(DoorBlock.field_176519_b)&&
           w.func_180495_p(at(3,2,0)).func_177229_b(DoorBlock.field_176519_b),"双格门开启");
        hit(w,p,at(3,1,0));
    }
    static void build(ServerWorld w,PlayerEntity p)throws Exception{
        BlockPos wall=at(0,1,0),control=at(5,1,0);
        BlockState s=w.func_180495_p(wall);
        s.func_177230_c().func_180633_a(w,wall,s,p,new ItemStack(s.func_177230_c()));
        ok(data(w,wall).func_186857_a("Builder").equals(p.func_110124_au()),"建造者写入");
        ItemStack old=p.func_184614_ca();
        try{
            p.func_184611_a(Hand.MAIN_HAND,stack(HOUSE+"plain"));
            ActionResultType result=s.func_177230_c().func_225533_a_(s,w,wall,p,Hand.MAIN_HAND,
                new BlockRayTraceResult(Vector3d.func_237492_c_(wall),Direction.NORTH,wall,false));
            ok(result==ActionResultType.PASS,"持墙块可沿现有墙面连续放置");
        }finally{p.func_184611_a(Hand.MAIN_HAND,old);}
        ok(w.func_180495_p(control).canConnectRedstone(w,control,Direction.NORTH),"红石粉接入控制器");
        ok(!s.canConnectRedstone(w,wall,Direction.NORTH),"普通墙不接红石");
        BlockState glass=block(HOUSE+"glass").func_176223_P();
        ok(glass.func_177230_c().func_200122_a(glass,glass,Direction.WEST),"玻璃内面剔除");
    }
    static void climateHousing(ServerWorld w)throws Exception{
        BlockPos bee=at(2,2,2);
        Object inner=call(climate(),"getState",w,bee);
        TileEntity hive=w.func_175625_s(bee);
        ok(hive!=null&&hive.getClass().getName().startsWith("forestry.apiculture."),"真实 Forestry 蜂箱");
        float temperature=number(hive,"getExactTemperature"),humidity=number(hive,"getExactHumidity");
        ok(temperature>baseTemp&&humidity>baseHumidity,"正式版蜂箱受室内调温和喷头作用");
        ok(Math.abs(temperature-number(inner,"getTemperature"))<.03f&&Math.abs(humidity-number(inner,"getHumidity"))<.06f,"蜂箱读取室内气候");
        System.out.println("JC_QA FORESTPORT_APICULTURE 温度="+temperature+" 湿度="+humidity);
    }
    static void access(ServerWorld w,PlayerEntity p)throws Exception{
        Container c=p.field_71070_bA;
        int[] data=(int[])read(c,"data");
        ok(data[16]==0&&data[17]==1&&data[18]==1,"建造者初始共享");
        net.minecraftforge.common.util.FakePlayer visitor=new net.minecraftforge.common.util.FakePlayer(w,
            new com.mojang.authlib.GameProfile(UUID.randomUUID(),"ForestGuest")){
                @Override public boolean func_211513_k(int level){return false;}
            };
        visitor.func_70107_b(p.func_226277_ct_(),p.func_226278_cu_(),p.func_226281_cx_());
        java.lang.reflect.Constructor<?> ctor=c.getClass().getDeclaredConstructor(int.class,
            net.minecraft.entity.player.PlayerInventory.class,BlockPos.class,boolean.class);
        ctor.setAccessible(true);
        Container other=(Container)ctor.newInstance(42,visitor.field_71071_by,at(4,1,0),false);
        ok(other.func_75145_c(visitor)&&!other.func_75140_a(visitor,3),"共享访客不可切换权限");
        try{
            ok(c.func_75140_a(p,3)&&data[16]==1&&other.func_75145_c(visitor),"只读允许查看");
            ok(!other.func_75140_a(visitor,2)&&!other.func_75140_a(visitor,3),"只读不可改造");
            ok(gear.receiveEnergy(100,false)==0&&valve.drain(100,IFluidHandler.FluidAction.EXECUTE).isEmpty()&&
               relay.getSlots()==0,"只读关闭所有外部管道");
            int count=c.func_75139_a(0).func_75211_c().func_190916_E();
            other.func_184996_a(0,0,net.minecraft.inventory.container.ClickType.PICKUP,visitor);
            ok(c.func_75139_a(0).func_75211_c().func_190916_E()==count&&visitor.field_71071_by.func_70445_o().func_190926_b(),"只读不可取物");
            ok(c.func_75140_a(p,3)&&data[16]==2&&c.func_75145_c(p)&&!other.func_75145_c(visitor),"私有时关闭访客容器");
            ok(data(w,origin).func_74762_e("Access")==2,"私有状态已保存");
            ok(!(boolean)call(Class.forName("jurassic.forest.Greenhouse"),"mayAlter",w,at(4,1,0),visitor),"外人不可拆改私有温室");
        }finally{
            for(int i=0;i<2&&data[16]!=0;i++)c.func_75140_a(p,3);
        }
        ok(data[16]==0&&gear.receiveEnergy(33,true)==33&&relay.getSlots()==27,"恢复共享及已有管道引用");
    }
    static void carts(ServerWorld w,PlayerEntity p)throws Exception{
        ItemStack held=p.func_184614_ca();
        int i=0;
        try{
            for(String kind:new String[]{"bee_house","apiary"}){
                String key="cart_"+kind;
                IRecipe<?> r=recipe(w,ID+key);
                ok(r.func_192400_c().size()==2&&r.func_192400_c().get(0).test(stack(FOREST+kind))&&
                   r.func_192400_c().get(1).test(stack("minecraft:minecart")),"旧矿车配方 "+key);
                ItemStack made=r.func_77571_b().func_77946_l();
                ok(made.func_77973_b()==item(FOREST+key),"官方养蜂矿车 "+key);
                BlockPos rail=at(i++==0?0:6,1,-6);
                place(w,rail,block("minecraft:rail").func_176223_P());
                p.func_184611_a(Hand.MAIN_HAND,made);
                ItemUseContext use=new ItemUseContext(p,Hand.MAIN_HAND,new BlockRayTraceResult(Vector3d.func_237492_c_(rail),Direction.UP,rail,false));
                made.func_77973_b().func_195939_a(use);
                Entity cart=null;
                for(Entity e:w.func_217357_a(Entity.class,new AxisAlignedBB(rail)))
                    if((FOREST+key).equals(String.valueOf(e.func_200600_R().getRegistryName())))cart=e;
                ok(cart!=null&&cart instanceof IInventory,"轨道放置 "+key);
                minecarts.add(cart);
                ok(p.func_146103_bH().equals(call(cart,"getOwner")),"矿车主人 "+key);
                IInventory inv=(IInventory)cart;
                int n=inv.func_70302_i_();
                ok(n>=9,"矿车储物 "+key+" "+n);
                Container menu=(Container)call(cart,"createMenu",90+i,p.field_71071_by,p);
                ok(menu.getClass().getName().equals("forestry.apiculture.gui.ContainerMinecartBeehouse")&&menu.field_75151_b.size()>=n+36,
                    "官方矿车蜂箱容器 "+key);
                menu.func_75134_a(p);
                inv.func_70299_a(5,stack(FOREST+"beeswax"));
                Entity copy=make(FOREST+key,w);
                copy.func_70020_e(cart.func_189511_e(new CompoundNBT()));
                ok(((IInventory)copy).func_70301_a(5).func_77973_b()==item(FOREST+"beeswax"),"矿车物品存读 "+key);
                inv.func_70299_a(5,ItemStack.field_190927_a);
            }
        }finally{p.func_184611_a(Hand.MAIN_HAND,held);}
    }
    static void supply(ServerWorld w)throws Exception{
        gear=w.func_175625_s(at(1,1,0)).getCapability(CapabilityEnergy.ENERGY).orElse(null);
        valve=w.func_175625_s(at(2,1,0)).getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY).orElse(null);
        hatch=w.func_175625_s(at(4,2,0)).getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY).orElse(null);
        ok(gear!=null&&valve!=null&&hatch!=null,"实际温室能力");
        ok(gear.getMaxEnergyStored()==100000&&gear.receiveEnergy(100000,true)==2000&&gear.getEnergyStored()==0,"FE 输入上限与模拟");
        ok(valve.getTankCapacity(0)==10000&&valve.fill(new FluidStack(Fluids.field_204547_b,1000),IFluidHandler.FluidAction.EXECUTE)==0,"拒绝岩浆");
        for(int n=0;n<22;n++)ok(gear.receiveEnergy(2000,false)==2000,"供能");
        ok(valve.fill(new FluidStack(Fluids.field_204546_a,2000),IFluidHandler.FluidAction.EXECUTE)==2000,"注水");
        ok(hatch.getSlots()==4&&!hatch.insertItem(0,stack("minecraft:diamond"),false).func_190926_b(),"收集口只出");
        CompoundNBT nbt=data(w,origin);
        ok(nbt.func_74762_e("Energy")==44000&&nbt.func_74762_e("Water")==2000,"储罐和 FE 共用同一存档");
        TileEntity master=w.func_175625_s(origin);
        master.func_230337_a_(w.func_180495_p(origin),nbt);
        ok(gear.getEnergyStored()==44000&&valve.getFluidInTank(0).getAmount()==2000,"温室存读");
    }
    static void roof(ServerWorld w)throws Exception{
        // 提高一段屋面，验证密封室内、同列室外和漏顶三种情况。检查后复原为平顶。
        Object root=climate();
        BlockPos inner=at(4,4,2);
        try{
            for(int x=3;x<=5;x++)for(int z=1;z<=3;z++)part(w,x,5,z,"glass");
            w.func_180501_a(inner,Blocks.field_150350_a.func_176223_P(),2);
            ok((boolean)call(call(root,"getState",w,inner),"isPresent"),"阶梯屋顶下为室内");
            ok(!(boolean)call(call(root,"getState",w,at(4,6,2)),"isPresent"),"同列上空不属温室");
            w.func_180501_a(at(4,5,2),Blocks.field_150350_a.func_176223_P(),2);
            ok(!(boolean)call(call(root,"getState",w,inner),"isPresent"),"屋顶破损后失去气候");
        }finally{
            part(w,4,4,2,"glass");
            for(int x=3;x<=5;x++)for(int z=1;z<=3;z++)w.func_180501_a(at(x,5,z),Blocks.field_150350_a.func_176223_P(),2);
        }
    }
    static void measure(ServerWorld w,PlayerEntity p)throws Exception{
        pausedEnergy=gear.getEnergyStored();pausedWater=valve.getFluidInTank(0).getAmount();
        Object root=climate();
        Object inner=call(root,"getState",w,at(2,2,2)),above=call(root,"getState",w,at(2,6,2));
        System.out.println("JC_QA FORESTPORT_MEASURE 供能余="+pausedEnergy+" 水余="+pausedWater+
            " 温度="+baseTemp+"→"+number(inner,"getTemperature")+" 湿度="+baseHumidity+"→"+number(inner,"getHumidity"));
        place(w,at(5,1,-1),block("minecraft:redstone_block").func_176223_P());
        hit(w,p,at(4,1,0));
        Container c=p.field_71070_bA;
        ok(c.getClass().getName().equals("jurassic.forest.GreenMenu")&&c.field_75151_b.size()==37,"温室主界面");
        ok(c.func_75139_a(0).func_75214_a(stack("minecraft:water_bucket"))&&!c.func_75139_a(0).func_75214_a(stack("minecraft:lava_bucket")),"水桶槽限制");
        c.func_75139_a(0).func_75215_d(stack("minecraft:water_bucket"));c.func_75142_b();
        ok(pausedEnergy<44000&&pausedEnergy>32767&&pausedWater<2000,"实际消耗");
        ok((boolean)call(inner,"isPresent")&&number(inner,"getTemperature")>baseTemp&&number(inner,"getHumidity")>baseHumidity,"室内温湿度上升");
        ok(!(boolean)call(above,"isPresent"),"同列屋顶上方不生效");
        int[] shown=(int[])read(c,"data");
        ok(shown[3]==Math.round(number(inner,"getTemperature")*100)&&shown[4]==Math.round(number(inner,"getHumidity")*100),"同室面板与气候数值一致");
        ok((int)call(c,"get",1)==pausedEnergy,"容器能量同步高位");
    }
    static void paint(ServerWorld w,PlayerEntity p)throws Exception{
        Container c=p.field_71070_bA;
        ItemStack old=p.field_71071_by.func_70445_o();
        try{
            ok(gear.getEnergyStored()==pausedEnergy&&valve.getFluidInTank(0).getAmount()==pausedWater+1000,"红石冻结气候，仍处理进水");
            ok(c.func_75139_a(0).func_75211_c().func_77973_b()==item("minecraft:bucket"),"进水留下空桶");
            c.func_75139_a(0).func_75215_d(ItemStack.field_190927_a);
            p.field_71071_by.func_70437_b(stack("minecraft:chest"));
            ok(!c.func_75140_a(p,0),"拒绝容器作为伪装");
            p.field_71071_by.func_70437_b(stack("minecraft:oak_planks"));
            ok(c.func_75140_a(p,0)&&!c.func_75140_a(p,1),"木板可伪装外墙，不可伪装玻璃");
            p.field_71071_by.func_70437_b(stack("minecraft:blue_stained_glass"));
            ok(c.func_75140_a(p,1),"染色玻璃伪装");
            p.field_71071_by.func_70437_b(stack("minecraft:gold_block"));
            ok(c.func_75140_a(p,2)&&p.field_71071_by.func_70445_o().func_190916_E()==1,"单部件伪装不消耗样本");
            ok(data(w,at(4,1,0)).func_74779_i("Visible").equals("minecraft:gold_block")&&
               data(w,at(1,1,0)).func_74779_i("Visible").equals("minecraft:oak_planks")&&
               data(w,at(2,2,0)).func_74779_i("Visible").equals("minecraft:blue_stained_glass"),"三种材质存储");
        }finally{
            p.field_71071_by.func_70437_b(old);p.func_71053_j();
            pausedWater=valve.getFluidInTank(0).getAmount();
            w.func_180501_a(at(5,1,-1),Blocks.field_150350_a.func_176223_P(),2);
        }
    }

    static int collected(){
        int total=0;
        for(int i=0;i<4;i++)total+=hatch.getStackInSlot(i).func_190916_E();
        return total;
    }
    static void cocoon(ServerWorld w,PlayerEntity p)throws Exception{
        BlockPos pos=at(2,3,3);
        place(w,pos,block("forestry:cocoon_solid").func_176223_P());
        TileEntity t=w.func_175625_s(pos);
        Object original=call(t,"getCaterpillar");
        // 只排除世界生成时天气和时间的不确定性。掉落、移除茧和生成蝴蝶仍走正式版。
        Class<?> api=Class.forName("forestry.api.lepidopterology.genetics.IButterfly");
        Object larva=Proxy.newProxyInstance(api.getClassLoader(),new Class<?>[]{api},
            (proxy,method,args)->method.getName().equals("canTakeFlight")?Boolean.TRUE:method.invoke(original,args));
        write(t,"caterpillar",larva);write(t,"maturationTime",50000);
        ItemEntity other=new ItemEntity(w,pos.func_177958_n()+.5,pos.func_177956_o()+.5,pos.func_177952_p()+.5,stack("minecraft:diamond"));
        w.func_217376_c(other);
        try{ok(other.func_70089_S()&&collected()==0,"茧格内玩家投掷的物品不被收走");}
        finally{other.func_70106_y();}
        call(t,"onBlockTick");
        ok(w.func_175623_d(pos)&&collected()>0,"真实破茧自动收集，物品数 "+collected());
        for(Entity e:w.func_217357_a(Entity.class,new AxisAlignedBB(pos).func_186662_g(2)))
            if(e.getClass().getName().equals("forestry.lepidopterology.entities.EntityButterfly"))e.func_70106_y();
    }
    static void greenInspect(Minecraft m,int t)throws Exception{
        if(t==64)originalHud=m.field_71474_y.field_74319_N;
        if(t==64||t==170)m.field_71474_y.field_74319_N=true;
        if(t==115||t==224||t==243)m.field_71474_y.field_74319_N=originalHud;
        if(t==82)test("FORESTPORT_KILN_MODELS",()->kilnModels(m));
        if(t==82)test("FORESTPORT_SHROOM_MODELS",()->mushroomModels(m));
        if(t==82)test("FORESTPORT_CRATE_MODELS",()->{
            IBakedModel missing=m.func_209506_al().func_174951_a();
            for(String key:CRATES){
                ItemStack box=stack(ID+"crated_"+key);
                IBakedModel model=m.func_175599_af().func_184393_a(box,m.field_71441_e,m.field_71439_g);
                boolean crate=false,cargo=false;
                for(BakedQuad q:model.func_200117_a(null,null,new Random(0))){
                    String tex=q.func_187508_a().func_195668_m().func_110623_a();
                    ok(!tex.contains("missingno"),"木箱材质 "+key);
                    if(tex.contains("crate"))crate=true;
                    else if(tex.contains(key)||tex.contains(key.replace("fruit_","")))cargo=true;
                }
                ok(model!=missing&&crate&&cargo,"木箱及内容模型 "+key);
            }
        });
        if(t==64)test("FORESTPORT_MODELS",()->{
            IBakedModel missing=m.func_209506_al().func_174951_a();
            IBakedModel arm=m.func_209506_al().getModel(new ResourceLocation(MOD,"block/greenhouse_sprinkler_iron"));
            ok(arm!=null&&arm!=missing&&!arm.func_200117_a(null,null,new Random(1)).isEmpty(),"喷头分离的旋转喷臂");
            int count=0;
            for(String k:PARTS)for(BlockState s:block(HOUSE+k).func_176194_O().func_177619_a()){
                IBakedModel model=m.func_175602_ab().func_184389_a(s);
                List<BakedQuad> quads=new ArrayList<>(model.func_200117_a(s,null,new Random(1)));
                for(Direction side:Direction.values())quads.addAll(model.func_200117_a(s,side,new Random(1)));
                ok(model!=missing&&!quads.isEmpty(),"温室贴模 "+s);
                for(BakedQuad q:quads)ok(!q.func_187508_a().func_195668_m().func_110623_a().contains("missingno"),"温室贴图 "+s);
                count++;
            }
            System.out.println("JC_QA FORESTPORT_STATE_MODELS "+count);
        });
        if(t!=82&&t!=133&&t!=192&&t!=243)return;
        if(t==82)test("FORESTPORT_CART_SYNC",()->{
            int count=0;
            for(Entity entity:m.field_71441_e.func_217357_a(Entity.class,new AxisAlignedBB(at(0,1,-6)).func_186662_g(8))){
                if(!entity.getClass().getName().startsWith("forestry.apiculture.entities.MinecartEntity"))continue;
                ok(m.func_175598_ae().func_78713_a(entity)!=null,"矿车渲染器");
                count++;
            }
            ok(count==2,"同步的矿车 "+count);
        });
        if(t==82||t==192){
            ok(m.field_71441_e.func_180495_p(at(4,1,0)).toString().contains("active=true"),"加热器运转外观");
            ok(m.field_71441_e.func_180495_p(at(3,3,2)).toString().contains("active=true"),"喷头运转外观");
            if(t==192){
                BlockPos pos=at(4,1,0);
                ok("minecraft:gold_block".equals(read(m.field_71441_e.func_175625_s(pos),"visible")),"金块材质同步");
                BlockState state=m.field_71441_e.func_180495_p(pos);
                IBakedModel model=m.func_175602_ab().func_184389_a(state);
                net.minecraftforge.client.model.data.IModelData skin=model.getModelData(m.field_71441_e,pos,state,
                    net.minecraftforge.client.model.data.EmptyModelData.INSTANCE);
                boolean machine=false,gold=false;
                for(BakedQuad q:model.getQuads(state,Direction.NORTH,new Random(1),skin)){
                    ResourceLocation id=q.func_187508_a().func_195668_m();
                    machine|=id.func_110624_b().equals(MOD);
                    gold|=id.func_110623_a().equals("block/gold_block");
                }
                ok(machine&&gold,"本地伪装替换基底并保留机器图案");
            }
        }else{
            ok(m.field_71462_r!=null&&m.field_71462_r.getClass().getName().equals("jurassic.forest.GreenView"),"温室 GUI");
            Container c=m.field_71439_g.field_71070_bA;
            if(t==133){
                int[] d=(int[])read(c,"data");
                ok(d[0]>0&&(int)call(c,"get",1)==pausedEnergy&&d[5]==7&&d[6]==5&&d[7]==5&&d[8]==1,"真实容器同步水、能量、尺寸及暂停");
            }else{
                ok(c.field_75151_b.size()==40,"蝴蝶口四格");
                ok(c.func_75139_a(0).func_75216_d()&&!c.func_75139_a(0).func_75214_a(stack("minecraft:diamond")),"真实蝴蝶产物输出槽");
            }
        }
        net.minecraft.util.ScreenShotHelper.func_148259_a(m.field_71412_D,"QA-greenhouse-"+t+".png",m.func_228018_at_().func_198109_k(),
            m.func_228018_at_().func_198091_l(),m.func_147110_a(),msg->System.out.println("JC_QA FORESTPORT shot "+msg.getString()));
    }
}

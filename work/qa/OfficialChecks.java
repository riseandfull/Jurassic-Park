package local.test;
import java.util.*;
import net.minecraft.block.*;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.*;
import net.minecraft.item.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.math.vector.*;
import net.minecraft.util.text.*;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.items.*;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.registries.ForgeRegistries;
import codechicken.enderstorage.api.Frequency;
import codechicken.enderstorage.manager.EnderStorageManager;
import codechicken.enderstorage.storage.*;
import codechicken.enderstorage.tile.*;
import org.cyclops.colossalchests.block.ColossalChest;
import org.cyclops.colossalchests.block.ChestMaterial;
import org.cyclops.colossalchests.tileentity.TileColossalChest;
import ovh.corail.recycler.tileentity.BlockEntityRecycler;
import com.rexbas.bouncingballs.api.item.BouncingBall;
import static local.test.Checks.*;

// 只在隔离世界测试官方模组与跨模组接口。
final class OfficialChecks {
    static final String EN="enderstorage:",CC="colossalchests:",BB="bouncingballs:",REC="corail_recycler:";
    static BlockPos origin;
    static void run(ServerWorld w,PlayerEntity p){
        origin=p.func_233580_cy_().func_177982_a(-8,30,5);
        test("STORAGE_ENDER",()->ender(w,p));
        test("STORAGE_COLOSSAL",()->colossal(w,p));
        test("STORAGE_RECYCLE",()->recycle(w,p));
        test("STORAGE_WAND",()->wand(w,p));
        test("STORAGE_BALL",()->balls(w,p));
        test("STORAGE_SEED_WEIGHTS",OfficialChecks::weights);
        test("STORAGE_SEED_LOOT",()->seeds(w,p));
    }
    static TileEntity place(ServerWorld w,BlockPos q,String id){
        Block target=block(id);ok(target!=null&&target!=Blocks.field_150350_a,"缺失 "+id);
        if(!w.func_175623_d(q))w.func_217377_a(q,false);
        ok(w.func_175656_a(q,target.func_176223_P()),"放置 "+id);
        return w.func_175625_s(q);
    }
    static void ender(ServerWorld w,PlayerEntity p)throws Exception{
        BlockPos a=origin,b=origin.func_177982_a(1,0,0),c=origin.func_177982_a(2,0,0);
        try{
            TileEnderChest first=(TileEnderChest)place(w,a,EN+"ender_chest");
            TileEnderChest second=(TileEnderChest)place(w,b,EN+"ender_chest");
            TileEnderTank tank=(TileEnderTank)place(w,c,EN+"ender_tank");
            Frequency publicFreq=Frequency.fromString("red","blue","green");
            Frequency mine=publicFreq.copy().setOwner(p.func_110124_au()).setOwnerName(p.func_145748_c_());
            Frequency other=Frequency.fromString("red","blue","black");
            ok(!publicFreq.hasOwner()&&mine.hasOwner()&&mine.getLeft()!=mine.getMiddle(),"颜色或所有者");
            ItemStack pouch=mine.writeToStack(stack(EN+"ender_pouch"));
            Frequency link=Frequency.readFromStack(pouch);
            ok(link.getOwner().equals(p.func_110124_au())&&link.getRight()==mine.getRight(),"末影袋频率写入和读取");
            first.setFreq(mine);second.setFreq(link);
            EnderItemStorage inv=first.getStorage();inv.clearStorage();
            int last=inv.func_70302_i_()-1;
            ok(last>=8,"末影箱容量 "+(last+1));
            inv.func_70299_a(last,new ItemStack(item("minecraft:diamond"),7));
            ok(second.getStorage().func_70301_a(last).func_190916_E()==7,"末槽同频同步");
            second.setFreq(publicFreq);ok(second.getStorage()!=inv,"私人频率");
            second.setFreq(other);ok(second.getStorage()!=inv,"异色隔离");
            CompoundNBT snapshot=inv.saveToTag();inv.clearStorage();ok(inv.func_70301_a(last).func_190926_b(),"清空");
            inv.loadFromTag(snapshot);
            ok(inv.func_70301_a(last).func_190916_E()==7,"末影箱内容存读");
            inv.clearStorage();
            tank.setFreq(mine);EnderLiquidStorage fluids=tank.getStorage();fluids.clearStorage();
            ok(fluids.fill(new FluidStack(net.minecraft.fluid.Fluids.field_204546_a,1000),IFluidHandler.FluidAction.EXECUTE)==1000,"储罐插入");
            EnderLiquidStorage same=EnderStorageManager.instance(false).getStorage(link,EnderLiquidStorage.TYPE);
            ok(same.drain(550,IFluidHandler.FluidAction.SIMULATE).getAmount()==550&&same.getFluidAmount()==1000,"储罐只读模拟");
            ok(same.drain(550,IFluidHandler.FluidAction.EXECUTE).getAmount()==550&&fluids.getFluidAmount()==450,"储罐同频接口");
            same.clearStorage();
        }finally{for(BlockPos q:new BlockPos[]{a,b,c})w.func_217377_a(q,false);}
    }
    static void colossal(ServerWorld w,PlayerEntity p)throws Exception{
        BlockPos base=origin.func_177982_a(4,0,1),port=base.func_177982_a(1,0,0);
        List<BlockPos> frame=new ArrayList<>();
        try{
            String[] types={"wood","copper","iron","silver","gold","diamond","obsidian"};
            for(String material:types)for(String part:new String[]{"colossal_chest_","chest_wall_","interface_"})
                ok(!stack(CC+part+material).func_190926_b(),"材料 "+part+material);
            for(int x=0;x<2;x++)for(int y=0;y<2;y++)for(int z=0;z<2;z++){
                BlockPos t=base.func_177982_a(x,y,z);frame.add(t);
                place(w,t,CC+(t.equals(base)?"colossal_chest_wood":t.equals(port)?"interface_wood":"chest_wall_wood"));
            }
            // 放置阶段要扫描整个结构。false 是拆除时排除当前方块的调用方式。
            Object detector=ColossalChest.triggerDetector(ChestMaterial.WOOD,w,base,true,p);
            Object diagnostic=call(detector,"getError");
            ok(diagnostic==null,"木箱成形 "+diagnostic);
            TileColossalChest core=(TileColossalChest)w.func_175625_s(base);
            IItemHandler a=core.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY,null).orElse(null);
            IItemHandler b=w.func_175625_s(port).getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY,Direction.UP).orElse(null);
            ok(a!=null&&b!=null&&a.getSlots()==216&&b.getSlots()==216,"双层木箱 "+core.getSize()+" 核心 "+(a==null?-1:a.getSlots())+" 接口 "+(b==null?-1:b.getSlots()));
            ok(a.insertItem(215,stack("minecraft:emerald"),false).func_190926_b(),"末槽插入");
            ok(b.extractItem(215,1,true).func_77973_b()==item("minecraft:emerald")&&!a.getStackInSlot(215).func_190926_b(),"接口读取");
            ok(b.extractItem(215,1,false).func_77973_b()==item("minecraft:emerald")&&a.getStackInSlot(215).func_190926_b(),"接口取出");
        }finally{Collections.reverse(frame);for(BlockPos t:frame)w.func_217377_a(t,false);}
    }
    static void recycle(ServerWorld w,PlayerEntity p)throws Exception{
        BlockPos q=origin.func_177982_a(-1,0,3);
        try{
            BlockEntityRecycler tile=(BlockEntityRecycler)place(w,q,REC+"recycler");
            ItemStackHandler in=tile.getInventoryWorking(),out=tile.getInventoryOutput();
            ok(!tile.recycle(),"空机不应工作");
            in.setStackInSlot(0,stack("minecraft:iron_chestplate"));
            in.setStackInSlot(1,stack(REC+"diamond_disk"));
            tile.updateRecipe();
            ok(tile.recycle(),"执行回收");
            int iron=0;for(int i=0;i<out.getSlots();i++)if(out.getStackInSlot(i).func_77973_b()==item("minecraft:iron_ingot"))iron+=out.getStackInSlot(i).func_190916_E();
            ok(iron>0&&iron<=8&&in.getStackInSlot(0).func_190926_b(),"投入与产出 "+iron);
            System.out.println("JC_QA RECYCLE_OUTPUT iron="+iron);
        }finally{w.func_217377_a(q,false);}
    }
    static void wand(ServerWorld w,PlayerEntity p)throws Exception{
        BlockPos q=origin.func_177982_a(0,0,-2);
        ItemStack main=p.func_184614_ca(),supply=p.field_71071_by.func_70301_a(27);
        for(String tier:new String[]{"basic","advanced"}){
            try{
                place(w,q,"minecraft:purpur_block");
                ItemStack wand=stack("similsaxtranstructors:transtructor_"+tier);
                boolean basic=tier.equals("basic");
                int range=((net.minecraftforge.common.ForgeConfigSpec.IntValue)read(Class.forName("com.vorquel.similsaxtranstructors.ConfigHandler"),basic?"BASICRANGE":"ADVANCEDRANGE")).get();
                ok(range==(basic?16:64),"建筑杖距离错误 "+tier+" "+range);
                ok(wand.func_77958_k()==(basic?200:1000),"耐久错误 "+tier+" "+wand.func_77958_k());
                p.func_184611_a(Hand.MAIN_HAND,wand);p.field_71071_by.func_70299_a(27,new ItemStack(item("minecraft:purpur_block"),2));
                BlockRayTraceResult hit=new BlockRayTraceResult(Vector3d.func_237489_a_(q).func_72441_c(0,.5,0),Direction.UP,q,false);
                ActionResultType result=wand.func_196084_a(new ItemUseContext(p,Hand.MAIN_HAND,hit));
                int count=0;for(Direction dir:Direction.values())if(w.func_180495_p(q.func_177972_a(dir)).func_177230_c()==block("minecraft:purpur_block"))count++;
                ok(count==1,"延伸 "+tier+" "+result+" "+count);
            }finally{
                p.func_184611_a(Hand.MAIN_HAND,main);p.field_71071_by.func_70299_a(27,supply);
                w.func_217377_a(q,false);for(Direction dir:Direction.values())w.func_217377_a(q.func_177972_a(dir),false);
            }
        }
    }
    static final String[] SEEDS={"wheat_seeds","wheat_seeds","pumpkin_seeds","melon_seeds","beetroot_seeds","carrot","potato","poisonous_potato"};
    static void weights()throws Exception{
        Class<?> classic=Class.forName("local.classic.Classic");
        for(int i=0;i<SEEDS.length;i++){
            final int n=i;
            Random fixed=new Random(1){public double nextDouble(){return (n+0.5)/8.0;}};
            ItemStack marker=stack("minecraft:stick");
            List<ItemStack> drops=new ArrayList<>(Arrays.asList(marker,new ItemStack(item("minecraft:wheat_seeds"),6)));
            call(classic,"replaceSeeds",drops,fixed);
            ok(drops.size()==2&&drops.get(0)==marker,"需要保留其他模组的掉落物");
            ok(drops.get(1).func_77973_b()==item("minecraft:"+SEEDS[i])&&drops.get(1).func_190916_E()==(i==0?6:1),"旧权重段 "+i+" "+drops);
        }
    }
    static void seeds(ServerWorld w,PlayerEntity p)throws Exception{
        BlockPos q=origin.func_177982_a(0,0,-2);
        ItemStack lucky=stack("minecraft:diamond_hoe");
        lucky.func_77966_a(net.minecraft.enchantment.Enchantments.field_185308_t,3);
        for(String type:new String[]{"grass","fern"}){
            BlockState grass=block("minecraft:"+type).func_176223_P();
            List<ItemStack> cut=Block.func_220077_a(grass,w,q,null,p,stack("minecraft:shears"));
            ok(cut.size()==1&&cut.get(0).func_77973_b()==item("minecraft:"+type),"剪刀 "+type+" "+cut);
            Map<Item,Integer> totals=new LinkedHashMap<>();
            int dropped=0,bonus=0;
            for(int i=0;i<4096;i++){
                List<ItemStack> drops=Block.func_220077_a(grass,w,q,null,p,i<2048?ItemStack.field_190927_a:lucky);
                ok(drops.size()<=1,"一次掉多种种子 "+drops);
                if(drops.isEmpty())continue;
                ItemStack s=drops.get(0);
                int count=s.func_190916_E();
                if(count>1){
                    ok(i>=2048&&s.func_77973_b()==item("minecraft:wheat_seeds")&&count<=7,"时运错误 "+s);
                    bonus++;
                }
                totals.merge(s.func_77973_b(),1,Integer::sum);dropped++;
            }
            System.out.println("JC_QA SEED_VIEW "+type+" 有掉落 "+dropped+"/4096 时运 "+bonus+" "+totals);
            ok(dropped>375&&dropped<650&&bonus>0&&totals.size()==7,"掉落概率或时运异常 "+totals);
            for(String name:SEEDS)ok(totals.containsKey(item("minecraft:"+name)),"未掉落 "+name);
        }
    }
    static void balls(ServerWorld w,PlayerEntity p)throws Exception{
        ItemStack saved=p.func_184614_ca();Vector3d motion=p.func_213322_ci();
        try{
            int n=0;
            for(Item i:ForgeRegistries.ITEMS)if(i.getRegistryName()!=null&&BB.startsWith(i.getRegistryName().func_110624_b()+":")&&i instanceof BouncingBall)n++;
            ok(n==33,"注册弹跳球 "+n);
            for(String id:new String[]{"white","diamond","slime","netherite"}){
                ItemStack s=stack(BB+id);BouncingBall ball=(BouncingBall)s.func_77973_b();
                p.func_184611_a(Hand.MAIN_HAND,s);
                // 官方弹力取决于材料，落地函数在现有速度上叠加冲量。
                float strength=(float)read(read(ball,"properties"),"upwardMotion");
                for(double prev:new double[]{0,-1}){
                    p.func_213293_j(0,prev,0);
                    float fall=ball.onFall(p,s,30F);
                    double next=p.func_213322_ci().field_72448_b;
                    ok(fall>=0&&fall<=1&&strength>0&&Math.abs(next-prev-strength)<1e-4,id+" 回弹="+next+" 初速="+prev+" 弹力="+strength+" 跌伤倍率="+fall);
                }
            }
        }finally{p.func_184611_a(Hand.MAIN_HAND,saved);p.func_213317_d(motion);}
    }
}

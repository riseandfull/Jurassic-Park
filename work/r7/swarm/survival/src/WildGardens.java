package local.survival;

import com.google.gson.JsonObject;
import java.util.*;
import net.minecraft.block.*;
import net.minecraft.enchantment.*;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.*;
import net.minecraft.item.*;
import net.minecraft.loot.*;
import net.minecraft.loot.conditions.ILootCondition;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.*;
import net.minecraft.world.*;
import net.minecraft.world.chunk.*;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.common.loot.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.*;

/** 在已安装的六种丰收工艺野菜园上恢复旧包 harvesting、整株移栽和自然蔓延。 */
public final class WildGardens {
    static final Map<String,String[]> POOLS=new LinkedHashMap<>();
    static final DeferredRegister<GlobalLootModifierSerializer<?>> LOOT=DeferredRegister.create(ForgeRegistries.LOOT_MODIFIER_SERIALIZERS,Survival.ID);
    static void setup(IEventBus bus,IEventBus game){
        // 范围按用户旧 harvestcraft.cfg。1.16.5 甜菜沿用原版，三种移植作物取本地物品。
        register("arid","cactusfruit");
        register("frost","raspberry oats rye celery peas minecraft:beetroot rutabaga broccoli cauliflower cabbage spinach cotton");
        register("shaded","whitemushroom blackberry zucchini radish rhubarb tealeaf garlic sweetpotato turnip spiceleaf bean leek scallion tomato cotton");
        register("soggy","brusselsprout spiceleaf blueberry asparagus cranberry rice seaweed waterchestnut okra cotton");
        register("tropical","grape pineapple kiwi sesameseeds curryleaf bambooshoot cantaloupe ginger coffeebean soybean eggplant cotton");
        register("windy","strawberry barley corn cucumber wintersquash mustardseeds onion parsnip peanut minecraft:potato minecraft:carrot lettuce artichoke bellpepper chilipepper minecraft:wheat cotton");
        LOOT.register("wild_gardens",Serializer::new);
        LOOT.register(bus);
        game.addListener(WildGardens::tick);
    }
    static void register(String biome,String list){
        String[] names=list.split(" ");
        for(int i=0;i<names.length;i++){
            String n=names[i];
            if(n.indexOf(':')>=0)continue;
            boolean old=n.equals("curryleaf")||n.equals("seaweed")||n.equals("bambooshoot");
            names[i]=(old?Survival.ID:"pamhc2crops")+":"+n+"item";
        }
        POOLS.put(biome+"garden",names);
    }
    static String[] pool(BlockState state){
        if(state==null)return null;
        ResourceLocation key=state.func_177230_c().getRegistryName();
        return key!=null&&"pamhc2crops".equals(key.func_110624_b())?POOLS.get(key.func_110623_a()):null;
    }
    static final class Serializer extends GlobalLootModifierSerializer<GardenModifier> {
        @Override public GardenModifier read(ResourceLocation id,JsonObject json,ILootCondition[] conditions){return new GardenModifier(conditions);}
        @Override public JsonObject write(GardenModifier modifier){return makeConditions(modifier.rules);}
    }
    static final class GardenModifier extends LootModifier {
        final ILootCondition[] rules;
        GardenModifier(ILootCondition[] conditions){super(conditions);rules=conditions;}
        @Override protected List<ItemStack> doApply(List<ItemStack> drops,LootContext ctx){
            BlockState state=ctx.func_216031_c(LootParameters.field_216287_g);
            String[] pool=pool(state);
            if(pool==null||drops.isEmpty())return drops;
            Entity who=ctx.func_216031_c(LootParameters.field_216281_a);
            ItemStack tool=ctx.func_216031_c(LootParameters.field_216289_i);
            if((who instanceof PlayerEntity&&who.func_225608_bj_())||(tool!=null&&EnchantmentHelper.func_77506_a(Enchantments.field_185306_r,tool)>0)){
                drops.clear();drops.add(new ItemStack(state.func_177230_c()));
                return drops;
            }
            // 保留官方新增作物和时运数量，从旧表无放回补抽。旧干旱园只配置仙人掌果一项。
            Set<Item> used=new HashSet<>();
            for(ItemStack stack:drops)used.add(stack.func_77973_b());
            if(used.size()>=3)return drops;
            List<String> available=new ArrayList<>(Arrays.asList(pool));
            Collections.shuffle(available,ctx.func_216032_b());
            for(String key:available){
                Item crop=Farmstead.item(key);
                if(crop!=null&&crop!=Items.field_190931_a&&used.add(crop))drops.add(new ItemStack(crop));
                if(used.size()>=3)break;
            }
            return drops;
        }
    }

    // 官方菜园没有随机刻回调。将相同的期望抽样量均摊到每秒的二十刻，只访问已有且非空的区块段。
    static void tick(TickEvent.WorldTickEvent event){
        if(event.phase!=TickEvent.Phase.END||!(event.world instanceof ServerWorld))return;
        ServerWorld w=(ServerWorld)event.world;
        int speed=w.func_82736_K().func_223592_c(GameRules.field_223610_m);
        if(speed<=0||w.func_217369_A().isEmpty())return;
        long time=w.func_82737_E();
        Random rand=new Random(time*39037L^w.func_72905_C());
        Set<Long> seen=new HashSet<>();
        int draws=Math.min(112,speed)*20;
        for(ServerPlayerEntity p:w.func_217369_A()){
            if(p.func_175149_v())continue;
            BlockPos origin=p.func_233580_cy_();
            int mx=origin.func_177958_n()>>4,mz=origin.func_177952_p()>>4;
            for(int x=mx-8;x<=mx+8;x++)for(int z=mz-8;z<=mz+8;z++){
                if(Math.floorMod(x*17+z*3+time,20)!=0||!seen.add(ChunkPos.func_77272_a(x,z)))continue;
                Chunk chunk=w.func_72863_F().func_225313_a(x,z);
                if(chunk==null)continue;
                ChunkSection[] sections=chunk.func_76587_i();
                for(int level=0;level<sections.length;level++){
                    ChunkSection s=sections[level];
                    if(s==null||s.func_76663_a())continue;
                    // 旧包 gardenSpreadRate=30 表示每次随机刻有 1/(100−30) 的概率蔓延。
                    for(int i=rand.nextInt(70);i<draws;i+=70){
                        int rx=rand.nextInt(16),ry=rand.nextInt(16),rz=rand.nextInt(16);
                        BlockState state=s.func_177485_a(rx,ry,rz);
                        if(pool(state)!=null)spread(w,new BlockPos((x<<4)+rx,(level<<4)+ry,(z<<4)+rz),rand);
                    }
                }
            }
        }
    }
    static BlockPos next(BlockPos pos,Random r){return pos.func_177982_a(r.nextInt(3)-1,r.nextInt(2)-r.nextInt(2),r.nextInt(3)-1);}
    public static boolean spread(ServerWorld w,BlockPos pos,Random random){
        if(!w.isAreaLoaded(pos,5))return false;
        BlockState state=w.func_180495_p(pos);
        if(pool(state)==null)return false;
        int left=8;
        for(int dx=-4;dx<=4;dx++)for(int dz=-4;dz<=4;dz++)for(int dy=-1;dy<=1;dy++){
            if(w.func_180495_p(pos.func_177982_a(dx,dy,dz)).func_177230_c()==state.func_177230_c()&&--left<=0)return false;
        }
        for(int i=0;i<5;i++){
            BlockPos test=next(pos,random);
            boolean valid=w.func_175723_af().func_177746_a(test)&&w.func_175623_d(test)&&state.func_196955_c(w,test);
            if(i==4)return valid&&w.func_180501_a(test,state,2);
            if(valid)pos=test;
        }
        return false;
    }
}

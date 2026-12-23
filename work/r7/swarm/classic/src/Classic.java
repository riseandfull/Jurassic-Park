package local.classic;

import java.util.List;
import java.util.ListIterator;
import java.util.Random;
import com.ewyboy.seeddrop.json.JSONHandler;
import com.ewyboy.seeddrop.json.objects.DropEntry;
import com.google.gson.JsonObject;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.loot.LootContext;
import net.minecraft.loot.conditions.ILootCondition;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.loot.GlobalLootModifierSerializer;
import net.minecraftforge.common.loot.LootModifier;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

// 只适配这份整合包中的两件工具和掉落表，保留两个官方模组原件。
@Mod(Classic.ID)
public final class Classic {
    static final String ID="jurassic_classic";
    static final DeferredRegister<GlobalLootModifierSerializer<?>> SERIALIZERS =
        DeferredRegister.create(ForgeRegistries.LOOT_MODIFIER_SERIALIZERS, ID);
    public Classic(){
        SERIALIZERS.register("weighted_grass", Serializer::new);
        SERIALIZERS.register(FMLJavaModLoadingContext.get().getModEventBus());
        FMLJavaModLoadingContext.get().getModEventBus().addListener(this::setup);
    }
    private void setup(FMLCommonSetupEvent event){
        event.enqueueWork(()->{
            restoreUses("basic",800,Limits.BASIC);
            restoreUses("advanced",9000,Limits.ADVANCED);
        });
    }
    private static void restoreUses(String tier,int expected,int uses){
        Item wand=ForgeRegistries.ITEMS.getValue(new ResourceLocation("similsaxtranstructors","transtructor_"+tier));
        if(wand==null||!wand.getClass().getName().equals("com.vorquel.similsaxtranstructors.ItemSimilsax"))
            throw new IllegalStateException("未找到对应建筑杖 "+tier);
        int before=wand.func_77612_l();
        if(before==uses)return;
        if(before!=expected)throw new IllegalStateException("建筑杖 "+tier+" 的原始耐久已改变，需重新对照版本");
        ObfuscationReflectionHelper.setPrivateValue(Item.class,wand,uses,"field_77699_b");
        if(new ItemStack(wand).func_77958_k()!=uses)throw new IllegalStateException("未能恢复建筑杖耐久 "+tier);
    }
    static final class Serializer extends GlobalLootModifierSerializer<WeightedGrass> {
        public WeightedGrass read(ResourceLocation id,JsonObject json,ILootCondition[] conditions){
            return new WeightedGrass(conditions);
        }
        public JsonObject write(WeightedGrass rule){return makeConditions(rule.rules());}
    }
    static final class WeightedGrass extends LootModifier {
        WeightedGrass(ILootCondition[] conditions){super(conditions);}
        ILootCondition[] rules(){return conditions;}
        protected List<ItemStack> doApply(List<ItemStack> drops,LootContext ctx){
            // 1.16.5 已执行 1/8 掉落、草蕨上下半、时运和剪刀分支。只替换生成的小麦种子。
            return replaceSeeds(drops,ctx.func_216032_b());
        }
    }
    private static double weight(DropEntry e){
        double n=e==null?0:e.getChance();
        return Double.isFinite(n)&&n>0?n:0;
    }
    static List<ItemStack> replaceSeeds(List<ItemStack> drops,Random random){
        if(drops.isEmpty()||JSONHandler.dropConfig==null)return drops;
        List<DropEntry> choices=JSONHandler.dropConfig.getDropConfig();
        if(choices==null||choices.isEmpty())return drops;
        for(ListIterator<ItemStack> it=drops.listIterator();it.hasNext();){
            ItemStack stack=it.next();
            if(stack.func_77973_b()!=Items.field_151014_N||stack.func_77942_o())continue;
            double sum=10;
            for(DropEntry e:choices)sum+=weight(e);
            if(!Double.isFinite(sum))continue;
            // 1.10.2 ForgeHooks$1 的小麦权重为 10，只有这一项沿用时运数量。
            double choose=random.nextDouble()*sum-10;
            if(choose<0)continue;
            for(DropEntry e:choices){
                choose-=weight(e);
                if(choose>=0)continue;
                if(e.getItem()==null)break;
                ResourceLocation id=ResourceLocation.func_208304_a(e.getItem());
                if(id==null)break;
                Item item=ForgeRegistries.ITEMS.getValue(id);
                if(item!=null&&item!=Items.field_190931_a)it.set(new ItemStack(item));
                break;
            }
        }
        return drops;
    }
}

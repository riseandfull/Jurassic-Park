package de.ellpeck.actuallyadditions.mod.jurassic;

import com.google.gson.JsonObject;
import de.ellpeck.actuallyadditions.mod.crafting.ActuallyRecipes;
import de.ellpeck.actuallyadditions.mod.items.DrillItem;
import net.minecraft.advancements.Advancement;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.CraftingInventory;
import net.minecraft.item.*;
import net.minecraft.item.crafting.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.ForgeRegistryEntry;

/** 从真实操作触发 r59 成就。手钻染色保留升级和电量。 */
public final class Progress {
    public static final RegistryObject<IRecipeSerializer<?>> RECOLOR=ActuallyRecipes.SERIALIZERS.register("drill_dye",Serializer::new);
    public static void init(){
        MinecraftForge.EVENT_BUS.addListener(Progress::pickup);
        MinecraftForge.EVENT_BUS.addListener(Progress::crafted);
    }
    public static void open(PlayerEntity player){
        award(player,"root");
        count(player,"open_booklet_milestone",1,50);
    }
    private static boolean independent(String id){
        // 原版五项特殊成就没有前置限制。1.16 为了展示在同一棵进度树里才给它们挂父节点。
        return "name_smiley_cloud".equals(id)||"craft_firework_box".equals(id)||"get_unprobed".equals(id)||id.endsWith("_milestone");
    }
    public static void award(PlayerEntity player,String id){
        if(!(player instanceof ServerPlayerEntity)||player instanceof net.minecraftforge.common.util.FakePlayer)return;
        ServerPlayerEntity server=(ServerPlayerEntity)player;
        Advancement a=server.getServer().getAdvancements().getAdvancement(new ResourceLocation("actuallyadditions",id));
        if(a==null||a.getCriteria().size()!=1||server.getAdvancements().getOrStartProgress(a).isDone())return;
        if(!independent(id)&&a.getParent()!=null&&!server.getAdvancements().getOrStartProgress(a.getParent()).isDone())return;
        server.getAdvancements().award(a,a.getCriteria().keySet().iterator().next());
    }
    static void crafted(PlayerEvent.ItemCraftedEvent event){
        ItemStack stack=event.getCrafting();
        if(stack.isEmpty()||stack.getItem().getRegistryName()==null)return;
        String id=LegacyMilestones.craft(stack.getItem().getRegistryName().toString());
        if(id!=null)award(event.getPlayer(),id);
    }
    public static void count(PlayerEntity p,String id,int amount,int limit){
        if(!(p instanceof ServerPlayerEntity)||amount<=0)return;
        CompoundNBT data=p.getPersistentData();
        String key=PlayerEntity.PERSISTED_NBT_TAG;
        if(!data.contains(key,10))data.put(key,new CompoundNBT());
        CompoundNBT saved=data.getCompound(key);
        String name="actuallyadditions:"+id;
        int total=(int)Math.min(limit,(long)Math.max(0,saved.getInt(name))+amount);
        saved.putInt(name,total);
        if(total>=limit)award(p,id);
    }
    static void pickup(PlayerEvent.ItemPickupEvent event){
        ItemStack stack=event.getStack();
        if(stack.isEmpty())return;
        if(stack.getItem()==de.ellpeck.actuallyadditions.mod.items.ActuallyItems.COFFEE_BEANS.get())award(event.getPlayer(),"pickup_coffee");
        if(stack.getItem().getTags().contains(new ResourceLocation("actuallyadditions","basic_crystal_materials"))){
            award(event.getPlayer(),"make_first_crystal");
            // r59 CommonEvents 对每次拾取调用一次 get(player)，与掉落物堆叠数量无关。
            count(event.getPlayer(),"get_crystals_milestone",1,200);
        }
    }
    public static final class Dye extends ShapelessRecipe{
        Dye(ShapelessRecipe base){super(base.getId(),base.getGroup(),base.getResultItem(),base.getIngredients());}
        @Override public ItemStack assemble(CraftingInventory inv){
            ItemStack out=super.assemble(inv);
            for(int i=0;i<inv.getContainerSize();i++){
                ItemStack stack=inv.getItem(i);
                if(stack.getItem() instanceof DrillItem&&out.getItem() instanceof DrillItem){
                    int charge=((DrillItem)stack.getItem()).getEnergyStored(stack);
                    if(stack.hasTag())out.setTag(stack.getTag().copy());
                    ((DrillItem)out.getItem()).setEnergy(out,charge);
                    break;
                }
            }
            return out;
        }
        @Override public IRecipeSerializer<?> getSerializer(){return RECOLOR.get();}
    }
    public static final class Serializer extends ForgeRegistryEntry<IRecipeSerializer<?>> implements IRecipeSerializer<Dye>{
        @Override public Dye fromJson(ResourceLocation id,JsonObject data){
            return new Dye(IRecipeSerializer.SHAPELESS_RECIPE.fromJson(id,data));
        }
        @Override public Dye fromNetwork(ResourceLocation id,PacketBuffer buffer){
            return new Dye(IRecipeSerializer.SHAPELESS_RECIPE.fromNetwork(id,buffer));
        }
        @Override public void toNetwork(PacketBuffer buffer,Dye recipe){
            IRecipeSerializer.SHAPELESS_RECIPE.toNetwork(buffer,recipe);
        }
    }
}

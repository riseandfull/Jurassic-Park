package de.ellpeck.actuallyadditions.mod.jurassic;

import de.ellpeck.actuallyadditions.mod.crafting.ActuallyRecipes;
import net.minecraft.inventory.CraftingInventory;
import net.minecraft.item.*;
import net.minecraft.item.crafting.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.ListNBT;
import net.minecraft.tileentity.*;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.fml.RegistryObject;
import java.util.*;

/** 保留旧版工作台图案合成，生成的标准旗帜图层亦可用于盾牌。 */
public final class Banners extends SpecialRecipe {
    private static final Map<String,BannerPattern> SHAPES=new HashMap<>();
    private static final RegistryObject<IRecipeSerializer<?>> TYPE=ActuallyRecipes.SERIALIZERS.register("banner",()->new SpecialRecipeSerializer<>(Banners::new));
    public static void init(){}
    public static synchronized void patterns(){
        if(!SHAPES.isEmpty())return;
        register("drill_white","drill","Drill");
        register("leaf_blower","leaf_blo","LeafBlo");
        register("phantom_connector","phan_con","PhanCon");
        register("booklet","book","Book");
    }
    private static void register(String item,String texture,String old){
        String hash="actuallyadditions"+old;
        BannerPattern pattern=BannerPattern.byHash(hash);
        if(pattern==null)pattern=BannerPattern.create("ACTUALLYADDITIONS_"+texture.toUpperCase(Locale.ROOT),"actuallyadditions_"+texture,hash,true);
        SHAPES.put(item,pattern);
    }
    public Banners(ResourceLocation id){super(id);}
    @Override public IRecipeSerializer<?> getSerializer(){return TYPE.get();}
    @Override public boolean canCraftInDimensions(int x,int y){return x*y>=2;}
    @Override public boolean matches(CraftingInventory grid,World level){return !scan(grid,false).isEmpty();}
    @Override public ItemStack assemble(CraftingInventory grid){return scan(grid,true);}
    private ItemStack scan(CraftingInventory grid,boolean craft){
        ItemStack banner=null;
        DyeColor color=null;
        BannerPattern shape=null;
        for(int i=0;i<grid.getContainerSize();i++){
            ItemStack stack=grid.getItem(i);
            if(stack.isEmpty())continue;
            Item item=stack.getItem();
            if(item instanceof BannerItem){
                if(banner!=null||BannerTileEntity.getPatternCount(stack)>=6)return ItemStack.EMPTY;
                banner=stack;
            }else if(item instanceof DyeItem){
                if(color!=null)return ItemStack.EMPTY;
                color=((DyeItem)item).getDyeColor();
            }else{
                ResourceLocation id=item.getRegistryName();
                if(shape!=null||id==null||!"actuallyadditions".equals(id.getNamespace()))return ItemStack.EMPTY;
                shape=SHAPES.get(id.getPath());
                if(shape==null)return ItemStack.EMPTY;
            }
        }
        if(shape==null||banner==null)return ItemStack.EMPTY;
        if(!craft)return banner;
        ItemStack result=banner.copy();result.setCount(1);
        CompoundNBT block=result.getOrCreateTagElement("BlockEntityTag");
        ListNBT layers=block.getList("Patterns",10);
        CompoundNBT layer=new CompoundNBT();
        layer.putString("Pattern",shape.getHashname());layer.putInt("Color",(color==null?DyeColor.BLACK:color).getId());
        layers.add(layer);block.put("Patterns",layers);
        return result;
    }
}

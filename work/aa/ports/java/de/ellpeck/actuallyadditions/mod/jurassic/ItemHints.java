package de.ellpeck.actuallyadditions.mod.jurassic;

import com.mojang.blaze3d.matrix.MatrixStack;
import de.ellpeck.actuallyadditions.mod.config.CommonConfig;
import net.minecraft.client.MainWindow;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.text.*;
import net.minecraftforge.api.distmarker.*;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import java.util.*;

/** 仅在玩家操作客户端菜单时读取按键，避免搜索树预载调用窗口。 */
@OnlyIn(Dist.CLIENT)
public final class ItemHints {
    private ItemHints(){}
    public static void tooltip(ItemTooltipEvent event){
        Minecraft mc=Minecraft.getInstance();
        if(mc==null||!mc.isSameThread()||mc.player==null||mc.level==null||mc.screen==null||event.getItemStack().isEmpty())return;
        if(!CommonConfig.Other.CTRL_EXTRA_INFO.get())return;
        if(Screen.hasControlDown()){
            describe(event.getItemStack(),event.getToolTip(),Screen.hasShiftDown(),CommonConfig.Other.CTRL_NBT_LIMIT.get());
        }else if(CommonConfig.Other.CTRL_INFO_FOR_EXTRA_INFO.get()){
            event.getToolTip().add(new TranslationTextComponent("tooltip.actuallyadditions.ctrlForMoreInfo.desc").withStyle(TextFormatting.DARK_GRAY,TextFormatting.ITALIC));
        }
    }
    private static void line(List<ITextComponent> lines,String text){
        lines.add(new StringTextComponent(text).withStyle(TextFormatting.GRAY));
    }
    public static void describe(ItemStack stack,List<ITextComponent> lines,boolean detail,int limit){
        Item item=stack.getItem();
        if(stack.isEmpty()||item.getRegistryName()==null)return;
        List<String> tags=new ArrayList<>();
        for(ResourceLocation tag:item.getTags())tags.add("#"+tag);
        Collections.sort(tags);
        line(lines,"注册名  "+item.getRegistryName());
        line(lines,"物品标签  "+(tags.isEmpty()?"无":String.join("  ",tags)));
        String base=item.getDescriptionId(),variant=item.getDescriptionId(stack);
        line(lines,"翻译键  "+base);
        if(!Objects.equals(base,variant))line(lines,"变体  "+variant);
        int durability=stack.getMaxDamage();
        if(durability>0)line(lines,"耐久  "+(durability-stack.getDamageValue())+" / "+durability);
        if(stack.hasTag()&&!stack.getTag().isEmpty()){
            if(!detail){line(lines,"按住 Shift 展开 NBT");return;}
            String nbt=stack.getTag().toString();
            if(limit>0&&nbt.length()>limit){
                if(Character.isHighSurrogate(nbt.charAt(limit-1)))limit--;
                nbt=nbt.substring(0,limit)+"…  另有 "+(nbt.length()-limit)+" 个字符";
            }
            line(lines,"NBT  "+nbt);
        }
    }
    static String chapterHint(Item block,boolean sneaking){
        if(!Frontier.hasBookEntry(block))return "";
        if(!sneaking)return "潜行查看手册条目";
        int index=Archive.chapter(block);
        String title=index<0?block.getDescription().getString():Archive.ENTRIES.get(index).title;
        return title+"  ·  右键查阅";
    }
    public static void lookup(MatrixStack matrices,Minecraft mc,PlayerEntity player,RayTraceResult hit,MainWindow window){
        if(!CommonConfig.Other.BOOKLET_QUICK_INFO.get()||mc.level==null||mc.options.hideGui||
           !(hit instanceof BlockRayTraceResult)||hit.getType()!=RayTraceResult.Type.BLOCK)return;
        Item block=mc.level.getBlockState(((BlockRayTraceResult)hit).getBlockPos()).getBlock().asItem();
        String label=chapterHint(block,player.isShiftKeyDown());
        if(label.isEmpty())return;
        int x=(window.getGuiScaledWidth()-mc.font.width(label))/2;
        int y=window.getGuiScaledHeight()/2-24;
        if(player.isShiftKeyDown()){
            x+=9;
            mc.getItemRenderer().renderAndDecorateItem(new ItemStack(block),x-18,y-4);
        }
        mc.font.drawShadow(matrices,label,x,y,0xFFE98A);
    }
}

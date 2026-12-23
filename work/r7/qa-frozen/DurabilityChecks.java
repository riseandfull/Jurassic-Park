package local.test;
import java.util.*;
import java.lang.reflect.*;
import net.minecraft.block.Blocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.item.ArmorStandEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.inventory.EquipmentSlotType;
import net.minecraft.item.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.world.GameType;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import static local.test.Checks.*;
final class DurabilityChecks {
    static Class<?> d()throws Exception{return Class.forName("jurassic.local.Durability$Display");}
    static ArmorStandEntity stand;
    static void writeField(String name,Object value)throws Exception{
        Field f=d().getDeclaredField(name);f.setAccessible(true);f.set(null,value);
    }
    static void ui(ServerWorld w,PlayerEntity p,int t)throws Exception{
        if(t==44){
            ((ServerPlayerEntity)p).func_71033_a(GameType.SURVIVAL);p.field_71075_bZ.field_75102_a=true;
            int bx=p.func_233580_cy_().func_177958_n(),bz=p.func_233580_cy_().func_177952_p();
            for(int x=-7;x<=7;x++)for(int z=-3;z<=7;z++)w.func_175656_a(new BlockPos(bx+x,218,bz+z),Blocks.field_196658_i.func_176223_P());
            p.func_70634_a(bx+.5,219,bz+.5);
            p.field_71071_by.func_174888_l();p.field_71071_by.field_70461_c=0;
            ItemStack bow=stack("minecraft:bow");bow.func_196085_b(330);
            p.func_184611_a(Hand.MAIN_HAND,bow);
            ItemStack off=stack("minecraft:spectral_arrow");off.func_190920_e(4);p.func_184611_a(Hand.OFF_HAND,off);
            ItemStack arrows=stack("minecraft:arrow");arrows.func_190920_e(27);p.field_71071_by.func_70299_a(16,arrows);
            p.func_184201_a(EquipmentSlotType.HEAD,stack("minecraft:diamond_helmet"));
            p.func_184201_a(EquipmentSlotType.CHEST,stack("minecraft:iron_chestplate"));
            p.func_184201_a(EquipmentSlotType.LEGS,stack("minecraft:golden_leggings"));
            p.func_184201_a(EquipmentSlotType.FEET,stack("minecraft:leather_boots"));
        }else if(t==154){
            p.func_184582_a(EquipmentSlotType.CHEST).func_196085_b(230);
            p.func_184611_a(Hand.OFF_HAND,stack("minecraft:iron_axe"));
        }else if(t==196){
            stand=(ArmorStandEntity)make("minecraft:armor_stand",w);
            stand.func_70012_b(p.func_226277_ct_(),219,p.func_226281_cx_()+2.5,180,0);
            stand.func_184201_a(EquipmentSlotType.HEAD,stack("minecraft:golden_helmet"));
            stand.func_184201_a(EquipmentSlotType.CHEST,stack("minecraft:diamond_chestplate"));
            ok(w.func_217376_c(stand),"生成盔甲架");
        }else if(t==285){if(stand!=null)stand.func_70106_y();p.field_71075_bZ.field_75102_a=false;}
    }
    static void inspect(Minecraft mc,int t)throws Exception{
        PlayerEntity p=mc.field_71439_g;
        mc.field_71474_y.field_74319_N=false;p.field_70177_z=0;p.field_70125_A=3;
        if(t==68){
            writeField("portrait",false);writeField("visible",true);writeField("corner",0);
            ok((int)call(d(),"count",p)==31,"箭矢统计");
            ok(((ItemStack)call(d(),"arrow",p)).func_77973_b()==Items.field_185166_h,"优先副手箭");
            ItemStack s=p.func_184614_ca();
            List<ITextComponent> text=new ArrayList<>();
            ItemTooltipEvent event=new ItemTooltipEvent(s,p,text,ITooltipFlag.TooltipFlags.NORMAL);
            call(d(),"tip",event);call(d(),"tip",event);
            ok(text.size()==1&&text.get(0).getString().contains("54"),"剩余耐久只显示一次 "+text);
            text.clear();call(d(),"tip",new ItemTooltipEvent(s,p,text,ITooltipFlag.TooltipFlags.ADVANCED));
            ok(text.isEmpty(),"高级提示不重复");
            return;
        }else if(t==82)return;
        else if(t==110){
            call(d(),"press",false,true);ok((boolean)read(d(),"portrait"),"切换人物");return;
        }else if(t==140)ok((int)read(d(),"overrideTicks")==0,"人物预览");
        else if(t==174){
            ok((int)read(d(),"overrideTicks")>0,"防具损耗后改显数值");
            ok((int)call(d(),"count",p)==27,"箭支更新");
        }else if(t==217)ok(call(d(),"target",mc) instanceof ArmorStandEntity,"观察盔甲架");
        else if(t==235){call(d(),"press",true,false);return;}
        else if(t==245)ok(mc.field_71462_r!=null&&mc.field_71462_r.getClass().getName().endsWith("$Panel"),"设置");
        else if(t==270){mc.func_147108_a(null);call(d(),"press",false,false);return;}
        else if(t==285){
            ok((int)read(d(),"fade")==0,"平滑关闭");
            writeField("visible",true);writeField("portrait",false);writeField("corner",0);call(d(),"store");return;
        }
        ScreenShotHelper.func_148259_a(mc.field_71412_D,"QA-dur-"+t+".png",mc.func_228018_at_().func_198109_k(),mc.func_228018_at_().func_198091_l(),mc.func_147110_a(),msg->System.out.println("JC_QA DUR "+msg.getString()));
    }
}

package jurassic.ribbons;

import net.minecraft.client.renderer.entity.model.BipedModel;
import net.minecraft.entity.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.EquipmentSlotType;
import net.minecraft.item.*;
import net.minecraft.potion.*;
import net.minecraft.world.World;
import net.minecraftforge.api.distmarker.*;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.*;

@Mod(Ribbons.ID)
public final class Ribbons {
    static final String ID="jurassic_ribbons";
    static final DeferredRegister<Item> ITEMS=DeferredRegister.create(ForgeRegistries.ITEMS,ID);
    static final ForgeConfigSpec.BooleanValue enabled;
    static final ForgeConfigSpec config;
    static {
        ForgeConfigSpec.Builder builder=new ForgeConfigSpec.Builder();
        enabled=builder.comment("红、蓝、黄色发圈是否提供原版增益。原整合包默认关闭。").define("TwinTailsEffects",false);
        config=builder.build();
    }
    public Ribbons(){
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON,config);
        net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->RibbonSettings::activate);
        for(String color:new String[]{"white","red","blue","yellow","cyan","pink","black","brown"}){
            ITEMS.register("hairband_"+color,()->new Band(color));
        }
        ITEMS.register(FMLJavaModLoadingContext.get().getModEventBus());
    }
    static final class Band extends ArmorItem {
        final String color;
        Band(String color){
            super(ArmorMaterial.CHAIN,EquipmentSlotType.HEAD,new Properties().func_200917_a(1).func_200916_a(ItemGroup.field_78037_j).setNoRepair());
            this.color=color;
        }
        @Override public int getMaxDamage(ItemStack s){return 0;}
        @Override public boolean isDamageable(ItemStack s){return false;}
        @Override public boolean func_77645_m(){return false;}
        @Override public void func_77624_a(ItemStack stack,World w,java.util.List<net.minecraft.util.text.ITextComponent> tip,net.minecraft.client.util.ITooltipFlag flag){
            if(color.equals("red")||color.equals("blue")||color.equals("yellow")){
                tip.add(new net.minecraft.util.text.TranslationTextComponent("jurassic_ribbons."+color));
                tip.add(new net.minecraft.util.text.TranslationTextComponent("jurassic_ribbons.hint"));
            }
        }
        @Override public void onArmorTick(ItemStack stack,World w,PlayerEntity player){
            if(w.field_72995_K||!enabled.get())return;
            if(color.equals("red")){refresh(player,Effects.field_76424_c);refresh(player,Effects.field_76430_j);}
            if(color.equals("blue")){refresh(player,Effects.field_76427_o);refresh(player,Effects.field_76420_g);}
            if(color.equals("yellow")){refresh(player,Effects.field_76429_m);refresh(player,Effects.field_76426_n);}
        }
        void refresh(PlayerEntity player,Effect effect){
            EffectInstance current=player.func_70660_b(effect);
            if(current==null||current.func_76459_b()<10)player.func_195064_c(new EffectInstance(effect,80,1));
        }
        @Override public String getArmorTexture(ItemStack s, Entity e, EquipmentSlotType slot, String type){
            return ID+":textures/models/twintails_"+color+".png";
        }
        @OnlyIn(Dist.CLIENT)
        @SuppressWarnings("unchecked")
        @Override public <A extends BipedModel<?>> A getArmorModel(LivingEntity e,ItemStack s,EquipmentSlotType slot,A fallback){
            return (A)RibbonModel.get(color);
        }
    }
}

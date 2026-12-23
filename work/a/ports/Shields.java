package jurassic.local;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.*;
import net.minecraft.util.text.*;
import net.minecraft.world.World;
import net.minecraftforge.common.capabilities.*;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.*;

import net.minecraftforge.fml.RegistryObject;
import static jurassic.local.ShieldsRules.*;

@Mod("apple_shields")
public final class Shields {
    static final DeferredRegister<Item> ITEMS=DeferredRegister.create(ForgeRegistries.ITEMS,ID);
    static final RegistryObject<Item> WHITE=ITEMS.register("white_apple",()->new WhiteApple(false));
    static final RegistryObject<Item> LIT=ITEMS.register("rf_white_apple",()->new WhiteApple(true));
    public Shields(){
        ITEMS.register("red_apple_shield",()->new AppleShield(0,336,Items.field_151034_e));
        ITEMS.register("golden_apple_shield",()->new AppleShield(1,504,Items.field_151153_ao));
        ITEMS.register("enchanted_golden_apple_shield",()->new AppleShield(2,672,Items.field_221696_bj));
        ITEMS.register("white_apple_shield",()->new AppleShield(3,504,Items.field_221858_em));
        ITEMS.register("rf_apple_shield",EnergyShield::new);
        ITEMS.register(FMLJavaModLoadingContext.get().getModEventBus());
        SOUNDS.register(FMLJavaModLoadingContext.get().getModEventBus());
        ShieldsRules.register();
    }
    static final class WhiteApple extends Item {
        final boolean charged;
        WhiteApple(boolean charged){
            super(new Properties().func_200916_a(ItemGroup.field_78039_h).func_221540_a(new Food.Builder().func_221456_a(4).func_221454_a(.3f).func_221453_d()));
            this.charged=charged;
        }
        @Override public boolean func_77636_d(ItemStack s){return charged||super.func_77636_d(s);}
        @Override public void func_77624_a(ItemStack s,World w,List<ITextComponent> lines,ITooltipFlag f){
            lines.add(new TranslationTextComponent(charged?"apple_shields.charged":"apple_shields.normal"));
        }
    }
    static class AppleShield extends ShieldItem {
        final int kind;
        final Item repair;
        AppleShield(int kind,int strength,Item repair){
            super(new Properties().func_200918_c(strength).func_200916_a(ItemGroup.field_78037_j).setISTER(()->ShieldsView::new));
            this.repair=repair;this.kind=kind;
        }
        int limit(){return DURABILITY[kind].get();}
        Item face(){
            switch(kind){
                case 0:return Items.field_151034_e;
                case 1:return Items.field_151153_ao;
                case 2:return Items.field_196100_at;
                case 3:return WHITE.get();
                default:return LIT.get();
            }
        }
        @Override public int getMaxDamage(ItemStack stack){return limit();}
        @Override public int getDamage(ItemStack s){
            CompoundNBT t=s.func_77978_p();
            if(kind!=4&&t!=null&&t.func_74764_b("damage"))return Math.min(limit(),Math.max(0,t.func_74762_e("damage")));
            return super.getDamage(s);
        }
        @Override public void setDamage(ItemStack s,int damage){
            if(kind!=4&&s.func_77942_o())s.func_77978_p().func_82580_o("damage");
            super.setDamage(s,Math.max(0,damage));
        }
        @Override public boolean isShield(ItemStack s,LivingEntity p){return true;}
        @Override public boolean func_77636_d(ItemStack s){return kind==2||kind==4||super.func_77636_d(s);}
        @Override public boolean func_82789_a(ItemStack s,ItemStack material){return material.func_77973_b()==repair;}
        @Override public <T extends LivingEntity> int damageItem(ItemStack s,int amount,T owner,Consumer<T> broken){
            if(owner instanceof PlayerEntity&&owner.func_184607_cu()==s)remember(owner);
            return amount;
        }
        int interval(){return kind==1?GOLD_TIME.get():kind==2?MAGIC_TIME.get():0;}
        int amount(){return kind==1?GOLD.get():kind==2?MAGIC.get():0;}
        void regenerate(ItemStack stack,long tick){
            int seconds=interval();
            if(seconds>0&&tick%(20L*seconds)==0&&stack.func_77951_h()&&amount()>0)stack.func_196085_b(Math.max(0,stack.func_77952_i()-amount()));
        }
        @Override public void func_77663_a(ItemStack stack,World w,Entity owner,int slot,boolean selected){
            if(!w.field_72995_K)regenerate(stack,w.func_82737_E());
        }
        @Override public void func_77624_a(ItemStack stack,World w,List<ITextComponent> lines,ITooltipFlag flags){
            lines.add(new TranslationTextComponent("apple_shields.durability",limit()));
            lines.add(new TranslationTextComponent("apple_shields.repair",new ItemStack(repair).func_200301_q()));
            if(interval()>0&&amount()>0)lines.add(new TranslationTextComponent("apple_shields.regen",interval(),amount()));
        }
    }
    static int cap(){return DURABILITY[4].get();}
    static int power(ItemStack s){
        CompoundNBT t=s.func_77978_p();
        return t==null?0:Math.min(cap(),Math.max(0,t.func_74762_e(t.func_74764_b("Energy")?"Energy":"damage")));
    }
    static void charge(ItemStack s,int amount){
        CompoundNBT t=s.func_196082_o();
        t.func_82580_o("damage");
        t.func_74768_a("Energy",Math.max(0,Math.min(cap(),amount)));
    }
    static final class EnergyShield extends AppleShield {
        EnergyShield(){super(4,500,Items.field_151034_e);}
        @Override public ICapabilityProvider initCapabilities(ItemStack s,CompoundNBT nbt){return new Battery(s);}
        @Override public boolean isShield(ItemStack s,LivingEntity holder){return power(s)>0;}
        @Override public ActionResult<ItemStack> func_77659_a(World w,PlayerEntity p,Hand hand){
            ItemStack s=p.func_184586_b(hand);
            return power(s)>0?super.func_77659_a(w,p,hand):new ActionResult<>(ActionResultType.FAIL,s);
        }
        @Override public <T extends LivingEntity> int damageItem(ItemStack s,int amount,T owner,Consumer<T> broken){
            if(amount<=0||power(s)==0)return 0;
            int left=(int)Math.max(0L,power(s)-(long)amount*COST.get());
            charge(s,left);
            // 格挡耗尽时按原版调用损毁回调，避免回调中提前清空当前手持物。
            if(left==0&&BREAK.get()){
                if(owner instanceof PlayerEntity&&owner.func_184607_cu()==s){
                    remember(owner);
                    net.minecraftforge.event.ForgeEventFactory.onPlayerDestroyItem((PlayerEntity)owner,s.func_77946_l(),owner.func_184600_cs());
                }
                broken.accept(owner);
                s.func_190918_g(1);
            }
            return 0;
        }
        @Override public void func_77663_a(ItemStack s,World w,Entity owner,int slot,boolean selected){
            if(owner instanceof LivingEntity&&power(s)==0&&((LivingEntity)owner).func_184607_cu()==s)((LivingEntity)owner).func_184602_cy();
        }
        @Override public boolean showDurabilityBar(ItemStack s){return power(s)<cap();}
        @Override public double getDurabilityForDisplay(ItemStack s){return 1-power(s)/(double)cap();}
        @Override public void func_150895_a(ItemGroup group,NonNullList<ItemStack> list){
            super.func_150895_a(group,list);
            if(func_194125_a(group)){ItemStack s=new ItemStack(this);charge(s,cap());list.add(s);}
        }
        @Override public void func_77624_a(ItemStack s,World w,List<ITextComponent> lines,ITooltipFlag f){
            lines.add(new StringTextComponent(power(s)+" / "+cap()+" FE"));
            lines.add(new TranslationTextComponent("apple_shields.cost",COST.get()));
            lines.add(new TranslationTextComponent("apple_shields.repair",new ItemStack(repair).func_200301_q()));
            if(BREAK.get())lines.add(new TranslationTextComponent("apple_shields.fragile"));
        }
    }
    static final class Battery implements ICapabilityProvider,IEnergyStorage {
        final ItemStack stack;
        final LazyOptional<IEnergyStorage> energy=LazyOptional.of(()->this);
        Battery(ItemStack stack){this.stack=stack;}
        @Override public <T> LazyOptional<T> getCapability(Capability<T> type,Direction face){return type==CapabilityEnergy.ENERGY?energy.cast():LazyOptional.empty();}
        public int getEnergyStored(){return power(stack);}
        public int getMaxEnergyStored(){return cap();}
        public int receiveEnergy(int requested,boolean simulated){
            int amount=Math.min(Math.max(0,requested),cap()-power(stack));
            if(!simulated&&amount>0)charge(stack,power(stack)+amount);
            return amount;
        }
        public int extractEnergy(int requested,boolean simulated){
            int amount=Math.min(Math.max(0,requested),power(stack));
            if(!simulated&&amount>0)charge(stack,power(stack)-amount);
            return amount;
        }
        public boolean canExtract(){return true;}
        public boolean canReceive(){return true;}
    }
}

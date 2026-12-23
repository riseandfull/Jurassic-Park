package jurassic.local;

import net.minecraft.block.Blocks;
import net.minecraft.entity.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.EquipmentSlotType;
import net.minecraft.item.*;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.util.*;
import net.minecraft.world.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.*;

@Mod("shear")
public final class Shaver {
    static final String START="jurassicShearStart";
    static final DeferredRegister<Item> ITEMS=DeferredRegister.create(ForgeRegistries.ITEMS,"shear");
    static final RegistryObject<Item> SKIN=ITEMS.register("pig_skin",()->new Item(new Item.Properties().func_200916_a(ItemGroup.field_78026_f)));
    static final RegistryObject<Item> HIDE=ITEMS.register("polar_bear_hide",()->new Item(new Item.Properties().func_200916_a(ItemGroup.field_78026_f)));
    public Shaver(){
        ShaverState.init();
        ITEMS.register("clipper",Clipper::new);
        for(boolean bear : new boolean[]{true,false}){
            Material material = new Material(bear);
            EquipmentSlotType[] slots={EquipmentSlotType.HEAD,EquipmentSlotType.CHEST,EquipmentSlotType.LEGS,EquipmentSlotType.FEET};
            String[] names={"helmet","chest","legs","boots"};
            for(int i=0;i<4;i++){
                EquipmentSlotType slot=slots[i];
                ITEMS.register((bear?"polar_bear_":"pig_")+names[i],()->new Armor(material,slot));
            }
        }
        ITEMS.register(FMLJavaModLoadingContext.get().getModEventBus());
        MinecraftForge.EVENT_BUS.register(this);
    }
    static Item drop(EntityType<?> t){
        if(t==EntityType.field_200795_i)return Items.field_151008_G;
        if(t==EntityType.field_200796_j)return Items.field_151116_aA;
        if(t==EntityType.field_200784_X)return SKIN.get();
        if(t==EntityType.field_233592_ba_)return Items.field_151078_bh;
        if(t==EntityType.field_200736_ab)return Items.field_179555_bs;
        if(t==EntityType.field_200786_Z)return HIDE.get();
        return null;
    }
    static final class Clipper extends ShearsItem{
        Clipper(){super(new Properties().func_200918_c(238).func_200916_a(ItemGroup.field_78040_i));}
        @Override public ActionResultType func_111207_a(ItemStack tool,PlayerEntity player,LivingEntity target,Hand hand) {
            EntityType<?> type=target.func_200600_R();
            World w=target.field_70170_p;
            int id=ShaverState.index(type);
            if(id>=0&&!ShaverState.ENABLED.get(id).get())return ActionResultType.PASS;
            if(type==EntityType.field_200797_k) {
                if(!w.field_72995_K) {
                    w.func_217385_a(target,target.func_226277_ct_(),target.func_226278_cu_(),target.func_226281_cx_(),3.0F,
                        net.minecraftforge.event.ForgeEventFactory.getMobGriefingEvent(w,target)?Explosion.Mode.DESTROY:Explosion.Mode.NONE);
                    target.func_70106_y();
                }
                return ActionResultType.SUCCESS;
            }
            Item item=drop(type);
            if(item==null || target.func_70631_g_())return super.func_111207_a(tool,player,target,hand);
            if (!w.field_72995_K && target.getPersistentData().func_74763_f(START)==0) {
                ShaverState.set(target,true);item=ShaverState.item(id,item);
                target.func_199701_a_(new ItemStack(item,1+target.func_70681_au().nextInt(3)));
                tool.func_222118_a(1,player,p->p.func_213334_d(hand));
                target.func_184185_a(SoundEvents.field_187763_eJ,1F,ShaverState.PITCH[id]);
                if(type==EntityType.field_233592_ba_ && target instanceof MobEntity) {
                    target.func_70604_c(player);((MobEntity)target).func_70624_b(player);
                }
            }
            return ActionResultType.SUCCESS;
        }
    }
    // 其余四种通过原版吃草目标恢复。
    @SubscribeEvent public void regrow(LivingEvent.LivingUpdateEvent event){
        LivingEntity target=event.getEntityLiving();
        World world=target.field_70170_p;
        EntityType<?> type=target.func_200600_R();
        if(type!=EntityType.field_233592_ba_&&type!=EntityType.field_200786_Z)return;
        if(world.field_72995_K||!ShaverState.active(target))return;
        net.minecraft.nbt.CompoundNBT tag=target.getPersistentData();
        int age=tag.func_74764_b(ShaverState.TICKS)?tag.func_74762_e(ShaverState.TICKS)+1:(int)Math.max(0,Math.min(2400,world.func_82737_E()-tag.func_74763_f(START)));
        tag.func_74768_a(ShaverState.TICKS,age);
        boolean ready;
        if(target.func_200600_R()==EntityType.field_233592_ba_)ready=age>=2400;
        else if(target.func_200600_R()==EntityType.field_200786_Z)ready=target.func_70090_H() && age%200==0 && target.func_70681_au().nextInt(3)==0;
        else return;
        if(ready)ShaverState.set(target,false);
    }
    static final class Material implements IArmorMaterial {
        final boolean bear;
        Material(boolean bear){this.bear=bear;}
        public int func_200896_a(EquipmentSlotType slot){return (bear?10:2)*new int[]{13,15,16,11}[slot.func_188454_b()];}
        public int func_200902_b(EquipmentSlotType slot){return new int[]{1,3,2,1}[slot.func_188454_b()];}
        public int func_200900_a(){return bear?13:3;}
        public SoundEvent func_200899_b(){return SoundEvents.field_187728_s;}
        public Ingredient func_200898_c(){return Ingredient.func_199804_a((bear?HIDE:SKIN).get());}
        public String func_200897_d(){return bear?"shear:bear":"shear:pig";}
        public float func_200901_e(){return bear?5F:0F;}
        public float func_230304_f_(){return 0F;}
    }
    static final class Armor extends ArmorItem {
        final Material kind;
        final EquipmentSlotType slot;
        Armor(Material material,EquipmentSlotType slot){
            super(material,slot,new Properties().func_200916_a(ItemGroup.field_78037_j));
            this.kind=material;this.slot=slot;
        }
        @Override public void onArmorTick(ItemStack stack,World w,PlayerEntity p){
            if (w.field_72995_K || slot!=EquipmentSlotType.HEAD || p.field_70173_aa%10!=0 || p.func_184812_l_())return;
            for(ItemStack s:p.func_184193_aE())if(!(s.func_77973_b() instanceof Armor) || ((Armor)s.func_77973_b()).kind!=kind)return;
            for(MobEntity mob:w.func_217357_a(MobEntity.class,p.func_174813_aQ().func_72314_b(5,3,5))){
                EntityType<?> t=mob.func_200600_R();
                if(kind.bear?t==EntityType.field_200786_Z:t==EntityType.field_200784_X || t==EntityType.field_233592_ba_) {
                    mob.func_70604_c(p);mob.func_70624_b(p);
                    if(t==EntityType.field_200784_X&&w instanceof net.minecraft.world.server.ServerWorld)((net.minecraft.world.server.ServerWorld)w).func_195598_a(
                        net.minecraft.particles.ParticleTypes.field_197600_K,mob.func_226277_ct_(),mob.func_226278_cu_()+.6,mob.func_226281_cx_(),4,.35,.25,.35,.02);
                }
            }
        }
    }
}

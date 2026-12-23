package local.survival;
import static local.survival.Survival.*;
import java.util.Locale;
import net.minecraft.block.*;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.*;
import net.minecraft.item.*;
import net.minecraft.item.crafting.*;
import net.minecraft.potion.*;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;
import net.minecraftforge.common.brewing.*;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.registries.*;
import toughasnails.api.thirst.*;

final class TrailItems {
    static RegistryObject<Item> plain(String id){return ITEMS.register(id,()->new Item(prop()));}
    static final RegistryObject<Item> ICE=plain("ice_cube"),ROD=plain("freeze_rod"),POWDER=plain("freeze_powder"),
        GEL=plain("jelled_slime"),FILTER=plain("charcoal_filter"),CHARGE=ITEMS.register("ice_charge",Charge::new),
        CLOCK=plain("season_clock"),TEMP=ITEMS.register("thermometer",Thermometer::new);
    static final RegistryObject<Effect> COLD=EFFECTS.register("cold_resistance",()->new Stress(false,0x9edbea)),
        HEAT=EFFECTS.register("heat_resistance",()->new Stress(false,0xe5a84d)),
        HYPO=EFFECTS.register("hypothermia",()->new Stress(true,0x3da5d5)),
        HYPER=EFFECTS.register("hyperthermia",()->new Stress(true,0xe95836));
    static final DeferredRegister<IRecipeSerializer<?>> SERIAL=DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS,ID);
    static final RegistryObject<IRecipeSerializer<?>> CLEAN=SERIAL.register("clean_canteen",()->new SpecialRecipeSerializer<>(Filter::new));
    static final class Stress extends Effect{
        final boolean harmful;
        Stress(boolean bad,int color){super(bad?EffectType.HARMFUL:EffectType.BENEFICIAL,color);harmful=bad;}
        @Override public boolean func_76397_a(int ticks,int level){return ticks%Math.max(1,50>>level)==0;}
        @Override public void func_76394_a(LivingEntity entity,int level){
            if(harmful)entity.func_70097_a(DamageSource.field_76377_j,.5f);
            else entity.func_195063_d(this==COLD.get()?HYPO.get():HYPER.get());
        }
    }
    static void setup(IEventBus bus){
        SERIAL.register(bus);
        potion(bus,"heat_resistance",HEAT,true);potion(bus,"cold_resistance",COLD,false);
        for(Cloth material:Cloth.values()){
            String[] pieces={"boots","leggings","chestplate","helmet"};
            for(EquipmentSlotType slot:new EquipmentSlotType[]{EquipmentSlotType.FEET,EquipmentSlotType.LEGS,EquipmentSlotType.CHEST,EquipmentSlotType.HEAD}){
                ITEMS.register(material.id+"_"+pieces[slot.func_188454_b()],()->new ArmorItem(material,slot,prop()));
            }
        }
        String[] juice="apple beetroot cactus carrot chorus_fruit glistering_melon golden_apple golden_carrot melon pumpkin".split(" ");
        int[] amounts={8,10,9,8,12,16,20,14,8,7};float[] hydration={.8f,.8f,.2f,.6f,.6f,1,1.2f,1,.5f,.7f};
        for(int j=0;j<juice.length;j++){
            final int i=j;ITEMS.register("juice_"+juice[i],()->new Drink(amounts[i],hydration[i],0,i>=5&&i<=7));
        }
        ITEMS.register("filtered_water_bottle",()->new Drink(5,.25f,.4f,false));
    }
    static void potion(IEventBus bus,String id,RegistryObject<Effect> effect,boolean hot){
        RegistryObject<Potion> shortP=POTIONS.register(id,()->new Potion(id,new EffectInstance(effect.get(),1200)));
        RegistryObject<Potion> longP=POTIONS.register("long_"+id,()->new Potion(id,new EffectInstance(effect.get(),2400)));
        bus.addListener((FMLCommonSetupEvent e)->e.enqueueWork(()->{
            brew(Potions.field_185233_e,hot?Items.field_151059_bz:CHARGE.get(),shortP.get());
            brew(shortP.get(),Items.field_151137_ax,longP.get());
        }));
    }
    static void brew(Potion input,Item item,Potion result){
        BrewingRecipeRegistry.addRecipe(new IBrewingRecipe(){
            public boolean isIngredient(ItemStack s){return s.func_77973_b()==item;}
            public boolean isInput(ItemStack s){return s.func_77973_b() instanceof PotionItem&&PotionUtils.func_185191_c(s)==input;}
            public ItemStack getOutput(ItemStack in,ItemStack ingredient){
                return isInput(in)&&isIngredient(ingredient)?PotionUtils.func_185188_a(new ItemStack(in.func_77973_b()),result):ItemStack.field_190927_a;
            }
        });
    }
    enum Cloth implements IArmorMaterial {
        WOOL("wool",3,new int[]{2,2,2,1},5),SLIME("jelled_slime",9,new int[]{2,5,3,2},11);
        final String id;final int durability,enchant;final int[] defense;
        Cloth(String id,int n,int[] points,int enchant){this.id=id;durability=n;defense=points;this.enchant=enchant;}
        public int func_200896_a(EquipmentSlotType slot){return durability*new int[]{13,15,16,11}[slot.func_188454_b()];}
        public int func_200902_b(EquipmentSlotType slot){return defense[slot.func_188454_b()];}
        public int func_200900_a(){return enchant;}
        public SoundEvent func_200899_b(){return SoundEvents.field_187719_p;}
        public Ingredient func_200898_c(){return this==WOOL?Ingredient.func_199805_a(ItemTags.field_199904_a):Ingredient.func_199804_a(GEL.get());}
        public String func_200897_d(){return ID+":"+id+"_armor";}
        public float func_200901_e(){return 0;}
        public float func_230304_f_(){return 0;}
    }
    static final class Thermometer extends Item {
        Thermometer(){super(prop().func_200917_a(1));}
        @Override public ActionResult<ItemStack> func_77659_a(World w,PlayerEntity p,Hand h){
            if(!w.field_72995_K){
                if(!TrailSettings.TEMPERATURE.get()){
                    tell(p,"当前世界已关闭体温系统");return ActionResult.func_226251_d_(p.func_184586_b(h));
                }
                int now=Climate.data(p).func_74762_e("body"),goal=Climate.sample(p,p.func_233580_cy_(),Climate.data(p))[0];
                tell(p,"体温 "+now+" · 环境目标 "+goal+" · 舒适区 11–14");
            }
            return ActionResult.func_226248_a_(p.func_184586_b(h));
        }
    }
    static final class Drink extends Item {
        final int thirst;final float hydration,poison;final boolean shimmer;
        Drink(int points,float h,float probability,boolean glint){super(prop().func_200917_a(1));thirst=points;hydration=h;poison=probability;shimmer=glint;}
        @Override public boolean func_77636_d(ItemStack s){return shimmer;}
        @Override public int func_77626_a(ItemStack s){return 32;}
        @Override public UseAction func_77661_b(ItemStack s){return UseAction.DRINK;}
        @Override public ActionResult<ItemStack> func_77659_a(World w,PlayerEntity p,Hand h){
            ItemStack s=p.func_184586_b(h);
            if(!ThirstHelper.canDrink(p,false))return ActionResult.func_226251_d_(s);
            p.func_184598_c(h);return ActionResult.func_226249_b_(s);
        }
        @Override public ItemStack func_77654_b(ItemStack s,World w,LivingEntity actor){
            if(!(actor instanceof PlayerEntity))return s;
            PlayerEntity p=(PlayerEntity)actor;
            if(!w.field_72995_K){
                IThirst t=ThirstHelper.getThirst(p);
                if(t!=null&&ThirstHelper.isThirstEnabled()){
                    t.addThirst(thirst);
                    t.setHydration(Math.min(t.getThirst(),t.getHydration()+thirst*hydration*2));
                    if(poison>0&&w.field_73012_v.nextFloat()<poison){
                        Effect bad=ForgeRegistries.POTIONS.getValue(new ResourceLocation("toughasnails","thirst"));
                        if(bad!=null)p.func_195064_c(new EffectInstance(bad,600));
                    }
                }
            }
            return p.field_71075_bZ.field_75098_d?s:new ItemStack(Items.field_151069_bo);
        }
    }
    static final class Filter extends SpecialRecipe {
        Filter(ResourceLocation id){super(id);}
        @Override public boolean func_194133_a(int w,int h){return w*h>=2;}
        @Override public boolean func_77569_a(CraftingInventory grid,World w){return !func_77572_b(grid).func_190926_b();}
        @Override public ItemStack func_77572_b(CraftingInventory grid){
            boolean filter=false;ItemStack dirty=null;
            for(int i=0;i<grid.func_70302_i_();i++){
                ItemStack s=grid.func_70301_a(i);
                if(s.func_190926_b())continue;
                if(!filter&&s.func_77973_b()==FILTER.get())filter=true;
                else if(dirty==null&&s.func_77973_b().getRegistryName().toString().equals("toughasnails:dirty_water_canteen"))dirty=s;
                else return ItemStack.field_190927_a;
            }
            if(!filter||dirty==null)return ItemStack.field_190927_a;
            ItemStack result=new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation("toughasnails","water_canteen")));
            if(dirty.func_77942_o())result.func_77982_d(dirty.func_77978_p().func_74737_b());
            return result;
        }
        @Override public IRecipeSerializer<?> func_199559_b(){return CLEAN.get();}
    }
    static final class Charge extends Item {
        Charge(){super(prop());}
        @Override public ActionResult<ItemStack> func_77659_a(World w,PlayerEntity p,Hand h){
            ItemStack stack=p.func_184586_b(h);
            BlockRayTraceResult hit=func_219968_a(w,p,RayTraceContext.FluidMode.SOURCE_ONLY);BlockPos pos=hit.func_216350_a();
            if(hit.func_216346_c()!=RayTraceResult.Type.BLOCK||w.func_180495_p(pos).func_177230_c()!=Blocks.field_150355_j||
                !w.func_204610_c(pos).func_206889_d()||!w.func_175623_d(pos.func_177984_a())||!w.func_175660_a(p,pos)||!p.func_175151_a(pos,hit.func_216354_b(),stack))return ActionResult.func_226250_c_(stack);
            if(!w.field_72995_K){
                BlockSnapshot snap=BlockSnapshot.create(w.func_234923_W_(),w,pos);
                if(!w.func_175656_a(pos,Blocks.field_150432_aD.func_176223_P()))return ActionResult.func_226251_d_(stack);
                if(ForgeEventFactory.onBlockPlace(p,snap,hit.func_216354_b())){snap.restore(true,false);return ActionResult.func_226251_d_(stack);}
                if(!p.field_71075_bZ.field_75098_d)stack.func_190918_g(1);
            }
            return ActionResult.func_226248_a_(stack);
        }
    }
}

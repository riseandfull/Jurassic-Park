package jurassic.gods;

import net.minecraft.block.*;
import net.minecraft.block.material.Material;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.util.text.*;
import java.util.List;
import net.minecraft.entity.*;
import net.minecraft.entity.effect.LightningBoltEntity;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.EquipmentSlotType;
import net.minecraft.item.*;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.potion.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.registry.*;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.GenerationStage;
import net.minecraft.world.gen.feature.*;
import net.minecraft.world.gen.placement.*;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.common.*;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.world.BiomeLoadingEvent;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.*;

/** 依照原包 NuclearHexagon 的 4.5 版移植，保留矿石及物品原注册名。 */
@Mod(Gods.ID)
public final class Gods {
    static final String ID="godweapons";
    static final DeferredRegister<Item> ITEMS=DeferredRegister.create(ForgeRegistries.ITEMS,ID);
    static final DeferredRegister<Block> BLOCKS=DeferredRegister.create(ForgeRegistries.BLOCKS,ID);
    static final RegistryObject<Block> ORE=BLOCKS.register("dark_steel_ore",()->new Block(AbstractBlock.Properties.func_200945_a(Material.field_151573_f)
        .func_200948_a(15,15).harvestTool(ToolType.PICKAXE).harvestLevel(1).func_235861_h_()));
    static final String[] SHOWCASE=("air_essence light_essence dark_essence fire_essence defense_essence power_essence speed_essence water_essence "+
        "ring air_ring light_ring dark_ring fire_ring defense_ring power_ring speed_ring water_ring "+
        "soul ice_soul gold_soul emerald_soul fire_soul crystal diamond_crystal emerald_crystal gold_crystal gold_soul_crystal "+
        "ice_crystal soul_crystal frost_crystal demon_crystal boreas_sword storm_hammer diamond_hammer oath_sword smite_sword hades_sword demon_sword apollo_bow "+
        "storm_head hammer_head oath_blade hades_blade hammer_handle ares_chestplate r_iron_chestplate r_iron_boots hermes_boots "+
        "r_iron_boot hermes_boot obsidian_stick pyro_stick dark_steel cursed_steel sacred_gold emerald_string gold_feather recipe_book dark_steel_ore").split(" ");
    static ItemStack example(String name){
        ItemStack s=new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation(ID,name)));
        // 原创造页的飞靴自带深海探索者 V，普通合成产物不带该附魔。
        switch(name){
            case "oath_sword":s.func_77966_a(Enchantments.field_185303_l,5);s.func_77966_a(Enchantments.field_180313_o,10);break;
            case "smite_sword":s.func_77966_a(Enchantments.field_185303_l,5);break;
            case "hades_sword":s.func_77966_a(Enchantments.field_77334_n,5);s.func_77966_a(Enchantments.field_180313_o,5);break;
            case "demon_sword":s.func_77966_a(Enchantments.field_77334_n,5);break;
            case "apollo_bow":
                s.func_77966_a(Enchantments.field_185311_w,10);s.func_77966_a(Enchantments.field_180313_o,1);
                s.func_77966_a(Enchantments.field_185310_v,5);s.func_77966_a(Enchantments.field_185309_u,5);break;
            case "hermes_boots":s.func_77966_a(Enchantments.field_185300_i,5);break;
        }
        return s;
    }
    static final ItemGroup TAB=new ItemGroup(ID){
        @Override public ItemStack func_78016_d(){return example("storm_hammer");}
        @Override public void func_78018_a(NonNullList<ItemStack> out){for(String key:SHOWCASE)out.add(example(key));}
    };
    static final RegistryObject<BowItem> BOW=ITEMS.register("apollo_bow",()->new BowItem(props().func_200918_c(384)));
    static ConfiguredFeature<?,?> veins;
    static Item.Properties props(){return new Item.Properties().func_200916_a(TAB);}
    public Gods(){
        ITEMS.register("dark_steel_ore",()->new BlockItem(ORE.get(),props()));
        for(String name:("air_essence light_essence dark_essence fire_essence defense_essence power_essence speed_essence water_essence "+
            "soul ice_soul gold_soul emerald_soul fire_soul crystal diamond_crystal emerald_crystal gold_crystal gold_soul_crystal "+
            "ice_crystal soul_crystal frost_crystal demon_crystal storm_head hammer_head oath_blade hades_blade hammer_handle "+
            "r_iron_boot hermes_boot obsidian_stick pyro_stick dark_steel cursed_steel sacred_gold emerald_string gold_feather").split(" "))
            ITEMS.register(name,()->new Item(props()));
        for(String name:"ring air_ring light_ring dark_ring fire_ring defense_ring power_ring speed_ring water_ring".split(" "))
            ITEMS.register(name,()->new Ring(name));
        add("boreas_sword",2,2500,11,10); add("storm_hammer",3,30000,66,20);
        add("diamond_hammer",3,15000,16,10);add("oath_sword",2,1600,3,10);
        add("smite_sword",2,800,1,10);add("hades_sword",2,3000,16,10);add("demon_sword",2,2000,6,10);
        ITEMS.register("ares_chestplate",()->new Armor("ares",EquipmentSlotType.CHEST));
        ITEMS.register("hermes_boots",()->new Armor("hermes",EquipmentSlotType.FEET));
        ITEMS.register("r_iron_chestplate",()->new Armor("iron",EquipmentSlotType.CHEST));
        ITEMS.register("r_iron_boots",()->new Armor("iron",EquipmentSlotType.FEET));
        ITEMS.register("recipe_book",Book::new);
        BLOCKS.register(FMLJavaModLoadingContext.get().getModEventBus());
        ITEMS.register(FMLJavaModLoadingContext.get().getModEventBus());
        FMLJavaModLoadingContext.get().getModEventBus().addListener(Gods::setup);
        MinecraftForge.EVENT_BUS.addListener(Gods::biome);
    }

    static void setup(FMLCommonSetupEvent e){
        e.enqueueWork(()->{
            // 高度 = 底部偏移 + random(最大值 - 顶部偏移)，即 10 + random(16)。
            ConfiguredFeature<?,?> feature=Feature.field_202290_aj.func_225566_b_(new OreFeatureConfig(
                OreFeatureConfig.FillerBlockType.field_241882_a,ORE.get().func_176223_P(),4))
                .func_227228_a_(Placement.field_242907_l.func_227446_a_(new TopSolidRangeConfig(10,0,16)))
                .func_242728_a().func_242731_b(15);
            veins=Registry.func_218322_a(WorldGenRegistries.field_243653_e,new ResourceLocation(ID,"dark_steel_ore"),feature);
        });
    }
    static void biome(BiomeLoadingEvent e){
        if(e.getCategory()!=Biome.Category.NETHER&&e.getCategory()!=Biome.Category.THEEND&&e.getCategory()!=Biome.Category.NONE)
            e.getGeneration().getFeatures(GenerationStage.Decoration.UNDERGROUND_ORES).add(()->veins);
    }

    static void add(String name,int level,int uses,int damage,int enchant){
        ITEMS.register(name,()->new Blade(name,new Tier(level,uses,damage,enchant)));
    }
    static final class Tier implements IItemTier{
        final int level,uses,damage,enchant;
        Tier(int l,int u,int d,int e){level=l;uses=u;damage=d;enchant=e;}
        public int func_200926_a(){return uses;}
        public int func_200925_d(){return level;}
        public int func_200927_e(){return enchant;}
        public float func_200928_b(){return 10;}
        public float func_200929_c(){return damage;}
        public Ingredient func_200924_f(){return Ingredient.field_193370_a;}
    }
    static void apply(LivingEntity p,Effect effect,int amplifier){
        EffectInstance current=p.func_70660_b(effect);
        // 过短夜视会引起明暗闪烁，单独延长客户端所需的夜视持续时间。
        boolean night=effect==Effects.field_76439_r;
        if(current==null||current.func_76459_b()<=(night?201:1))
            p.func_195064_c(new EffectInstance(effect,night?210:5,amplifier,true,true));
    }
    static final class Ring extends ArmorItem {
        final String name;
        Ring(String n){super(new Plate("ring"),EquipmentSlotType.OFFHAND,props());name=n;}
        @Override public void func_77624_a(ItemStack stack,World w,List<ITextComponent> tip,ITooltipFlag detail){
            if(!name.equals("ring"))tip.add(new TranslationTextComponent("godweapons.tip."+name));
        }
        @Override public void func_77663_a(ItemStack stack,World world,Entity entity,int slot,boolean selected){
            if(world.field_72995_K||!(entity instanceof LivingEntity))return;
            LivingEntity p=(LivingEntity)entity;
            if(p.func_184592_cb()!=stack)return;
            switch(name){
                case "air_ring":apply(p,Effects.field_76430_j,4);break;
                case "light_ring":apply(p,Effects.field_76439_r,9);break;
                case "dark_ring":apply(p,Effects.field_76441_p,9);break;
                case "fire_ring":apply(p,Effects.field_76426_n,9);break;
                case "defense_ring":apply(p,Effects.field_76429_m,4);break;
                case "power_ring":apply(p,Effects.field_76420_g,4);break;
                case "speed_ring":apply(p,Effects.field_76424_c,9);break;
                case "water_ring":apply(p,Effects.field_76427_o,9);break;
            }
        }
    }
    static final class Plate implements IArmorMaterial{
        final String name;
        Plate(String n){name=n;}
        public int func_200896_a(EquipmentSlotType t){return (name.equals("ring")?25:name.equals("iron")?30:60)*new int[]{13,15,16,11}[t.func_188454_b()];}
        public int func_200902_b(EquipmentSlotType t){
            if(name.equals("ring"))return 0;
            return new int[]{4,name.equals("iron")?9:name.equals("ares")?10:8,7,4}[t.func_188454_b()];
        }
        public int func_200900_a(){return 10;}
        public SoundEvent func_200899_b(){return SoundEvents.field_187725_r;}
        public Ingredient func_200898_c(){return Ingredient.field_193370_a;}
        public String func_200897_d(){return ID+":armor_"+name;}
        public float func_200901_e(){return 0;}
        public float func_230304_f_(){return 0;}
    }
    static final class Armor extends ArmorItem{
        final String kind;
        Armor(String n,EquipmentSlotType t){super(new Plate(n),t,props());kind=n;}
        @Override public void func_77624_a(ItemStack stack,World w,List<ITextComponent> tip,ITooltipFlag detail){
            if(!kind.equals("iron"))tip.add(new TranslationTextComponent("godweapons.tip."+kind));
        }
        @Override public void onArmorTick(ItemStack s,World w,PlayerEntity p){
            if(w.field_72995_K)return;
            if(kind.equals("hermes"))apply(p,Effects.field_76424_c,19);
            if(kind.equals("ares")){
                apply(p,Effects.field_76420_g,4);apply(p,Effects.field_76426_n,4);apply(p,Effects.field_76429_m,1);
            }
        }
    }
    static final class Blade extends SwordItem{
        final String name;
        Blade(String n,Tier t){super(t,3,-2.4f,props());name=n;}
        @Override public void func_77624_a(ItemStack stack,World w,List<ITextComponent> tip,ITooltipFlag detail){
            switch(name){
                case "storm_hammer":case "oath_sword":case "hades_sword":case "boreas_sword":
                    tip.add(new TranslationTextComponent("godweapons.tip."+name));
            }
        }
        @Override public void func_77663_a(ItemStack stack,World w,Entity owner,int slot,boolean selected){
            if(!(w instanceof ServerWorld)||!(owner instanceof PlayerEntity))return;
            PlayerEntity p=(PlayerEntity)owner;
            if(p.func_184614_ca()!=stack)return;
            switch(name){
                case "storm_hammer":
                    apply(p,Effects.field_76429_m,1);apply(p,Effects.field_76430_j,4);apply(p,Effects.field_76424_c,4);break;
                case "oath_sword":apply(p,Effects.field_76421_d,4);break;
                case "hades_sword":
                    apply(p,Effects.field_76426_n,4);apply(p,Effects.field_76424_c,4);apply(p,Effects.field_76430_j,4);break;
                case "boreas_sword":
                    apply(p,Effects.field_76439_r,2);apply(p,Effects.field_76424_c,2);
                    apply(p,Effects.field_76430_j,2);apply(p,Effects.field_76427_o,2);
                    freeze((ServerWorld)w,p,stack);break;
            }
        }
        private void freeze(ServerWorld w,PlayerEntity p,ItemStack stack){
            if(p.func_175149_v())return;
            for(int i=0;i<4;i++){
                BlockPos pos=new BlockPos(p.func_226277_ct_()+((i&1)==0?-.25:.25),p.func_226278_cu_()-1,p.func_226281_cx_()+((i&2)==0?-.25:.25));
                if(!w.func_175667_e(pos)||!w.func_175660_a(p,pos)||!p.func_175151_a(pos,Direction.UP,stack))continue;
                Block current=w.func_180495_p(pos).func_177230_c();
                if(current!=Blocks.field_150355_j&&current!=Blocks.field_150353_l)continue;
                Block target=current==Blocks.field_150355_j?Blocks.field_185778_de:Blocks.field_150343_Z;
                BlockSnapshot snapshot=BlockSnapshot.create(w.func_234923_W_(),w,pos);
                if(w.func_175656_a(pos,target.func_176223_P())){
                    if(ForgeEventFactory.onBlockPlace(p,snapshot,Direction.UP))snapshot.restore(true,true);
                    else if(target==Blocks.field_185778_de)w.func_205220_G_().func_205360_a(pos,target,60+p.func_70681_au().nextInt(61));
                }
            }
        }
        @Override public ActionResult<ItemStack> func_77659_a(World w,PlayerEntity p,Hand hand){
            if(!name.equals("storm_hammer"))return super.func_77659_a(w,p,hand);
            RayTraceResult hit=p.func_213324_a(100,1,false);
            ItemStack s=p.func_184586_b(hand);
            if(!(hit instanceof BlockRayTraceResult)||hit.func_216346_c()!=RayTraceResult.Type.BLOCK)return ActionResult.func_226250_c_(s);
            BlockPos pos=((BlockRayTraceResult)hit).func_216350_a();
            if(w instanceof ServerWorld&&w.func_175667_e(pos)&&w.func_175660_a(p,pos)&&p.func_175151_a(pos,Direction.UP,s)){
                LightningBoltEntity lightning=EntityType.field_200728_aG.func_200721_a(w);
                if(lightning!=null){
                    lightning.func_70107_b(pos.func_177958_n()+.5,pos.func_177956_o()+1,pos.func_177952_p()+.5);
                    ((ServerWorld)w).func_217376_c(lightning);
                }
            }
            return ActionResult.func_226248_a_(s);
        }
    }
    static final class Book extends Item {
        Book(){super(props());}
        @Override public ActionResult<ItemStack> func_77659_a(World w,PlayerEntity p,Hand hand){
            if(w.field_72995_K)GodsClient.open();
            return ActionResult.func_226248_a_(p.func_184586_b(hand));
        }
    }
}


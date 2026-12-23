package de.ellpeck.actuallyadditions.mod.jurassic;

import de.ellpeck.actuallyadditions.mod.items.ActuallyItems;
import de.ellpeck.actuallyadditions.mod.items.AllInOneTool;
import java.util.function.Supplier;
import net.minecraft.inventory.EquipmentSlotType;
import net.minecraft.item.*;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.SoundEvents;
import net.minecraft.util.text.TextFormatting;

/** 沿用 r59 的九套工具与防具属性。修复材料在注册完成后才查询。 */
public final class Gear implements IItemTier {
    private static final int[] ARMOR_DURABILITY={13,15,16,11};
    private final Supplier<Item> repair;
    private final int level,uses,enchant;
    private final float speed,damage;
    private final Rarity rarity;
    static Supplier<Item> emeraldTool,obsidianTool;

    public static void init(){
        // 顺序为采掘等级、耐久、采掘速度、伤害加成、附魔能力、护甲倍率、靴裤胸头防御值、护甲附魔能力。
        new Gear("emerald",()->Items.EMERALD,Rarity.EPIC,3,2000,9,5,15,50,5,8,9,4,15);
        new Gear("obsidian",()->Items.OBSIDIAN,Rarity.UNCOMMON,3,8000,4,2,15,120,1,3,4,3,10);
        new Gear("quartz",ActuallyItems.BLACK_QUARTZ,Rarity.RARE,2,280,6.5F,2,10,20,3,5,6,3,8);
        new Gear("restonia",ActuallyItems.RESTONIA_CRYSTAL,color("RED",TextFormatting.DARK_RED),2,300,7,2.25F,12,18,3,6,7,3,9);
        new Gear("palis",ActuallyItems.PALIS_CRYSTAL,color("BLUE",TextFormatting.DARK_BLUE),2,300,7,2.25F,12,18,3,6,7,3,10);
        new Gear("diamatine",ActuallyItems.DIAMATINE_CRYSTAL,color("LIGHT_BLUE",TextFormatting.BLUE),3,1600,9,4,14,35,4,7,8,4,12);
        new Gear("void",ActuallyItems.VOID_CRYSTAL,color("BLACK",TextFormatting.DARK_GRAY),2,280,6,2,8,12,1,3,4,1,13);
        new Gear("emeradic",ActuallyItems.EMERADIC_CRYSTAL,color("GREEN",TextFormatting.DARK_GREEN),4,2200,9.5F,5.5F,18,60,6,9,9,4,18);
        new Gear("enori",ActuallyItems.ENORI_CRYSTAL,color("WHITE",TextFormatting.GRAY),2,280,6.25F,2.5F,15,18,3,6,6,3,11);
    }
    private static Rarity color(String key,TextFormatting formatting){
        return Rarity.create("ACTUALLYADDITIONS_CRYSTAL_"+key,formatting);
    }
    public int getLevel(){return level;}
    public int getUses(){return uses;}
    public float getSpeed(){return speed;}
    public float getAttackDamageBonus(){return damage;}
    public int getEnchantmentValue(){return enchant;}
    public Ingredient getRepairIngredient(){return Ingredient.of(repair.get());}
    private Item.Properties props(){return ActuallyItems.defaultProps().rarity(rarity);}

    private Gear(String id,Supplier<Item> repair,Rarity rarity,int level,int uses,float speed,float damage,int enchant,
                 int factor,int feet,int legs,int chest,int head,int armorEnchant){
        this.repair=repair;this.rarity=rarity;
        this.level=level;this.uses=uses;this.speed=speed;this.damage=damage;this.enchant=enchant;
        IArmorMaterial armor=new IArmorMaterial(){
            private final int[] defense={feet,legs,chest,head};
            public int getDurabilityForSlot(EquipmentSlotType slot){return factor*ARMOR_DURABILITY[slot.getIndex()];}
            public int getDefenseForSlot(EquipmentSlotType slot){return defense[slot.getIndex()];}
            public int getEnchantmentValue(){return armorEnchant;}
            public SoundEvent getEquipSound(){return SoundEvents.ARMOR_EQUIP_GENERIC;}
            public Ingredient getRepairIngredient(){return Gear.this.getRepairIngredient();}
            public String getName(){return "actuallyadditions:"+id+"_armor_material";}
            public float getToughness(){return 0;}
            public float getKnockbackResistance(){return 0;}
        };
        ActuallyItems.ITEMS.register(id+"_helmet",()->new ArmorItem(armor,EquipmentSlotType.HEAD,props()));
        ActuallyItems.ITEMS.register(id+"_chestplate",()->new ArmorItem(armor,EquipmentSlotType.CHEST,props()));
        ActuallyItems.ITEMS.register(id+"_leggings",()->new ArmorItem(armor,EquipmentSlotType.LEGS,props()));
        ActuallyItems.ITEMS.register(id+"_boots",()->new ArmorItem(armor,EquipmentSlotType.FEET,props()));
        ActuallyItems.ITEMS.register(id+"_pickaxe",()->new PickaxeItem(this,1,-2.8F,props()));
        ActuallyItems.ITEMS.register(id+"_shovel",()->new ShovelItem(this,1.5F,-3F,props()));
        ActuallyItems.ITEMS.register(id+"_axe",()->new AxeItem(this,6,-3F,props()));
        ActuallyItems.ITEMS.register(id+"_sword",()->new SwordItem(this,3,-2.4F,props()));
        ActuallyItems.ITEMS.register(id+"_hoe",()->new HoeItem(this,-(int)damage,-1F,props()));
        Supplier<Item> tool=ActuallyItems.ITEMS.register(id+"_aiot",()->new AllInOneTool(this){
            @Override public Rarity getRarity(ItemStack stack){return id.equals("obsidian")?Rarity.EPIC:rarity;}
        });
        if(id.equals("emerald"))emeraldTool=tool;
        if(id.equals("obsidian"))obsidianTool=tool;
    }
}

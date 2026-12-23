package local.tinker;

import net.minecraft.item.*;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.ForgeRegistries;
import slimeknights.tconstruct.library.materials.MaterialRegistry;
import slimeknights.tconstruct.library.materials.definition.*;
import slimeknights.tconstruct.library.recipe.RecipeTypes;
import slimeknights.tconstruct.library.recipe.casting.material.MaterialCastingLookup;
import slimeknights.tconstruct.library.recipe.SingleItemInventory;
import slimeknights.tconstruct.library.recipe.material.MaterialRecipe;
import slimeknights.tconstruct.library.tools.part.IMaterialItem;
import slimeknights.tconstruct.library.tools.part.ToolPartItem;
import slimeknights.tconstruct.tables.TinkerTables;
import slimeknights.tconstruct.tools.TinkerToolParts;
import slimeknights.tconstruct.tools.stats.HeadMaterialStats;

/** 旧材料单位按 144 mB 一份、72 mB 一片计算，两个材料输入格按顺序扣除。 */
public final class OldPatterns extends Item {
    public static final String[] NAMES=("pickaxe_head shovel_head small_axe_head broad_axe_head small_blade broad_blade hammer_head excavator_head "+
        "pan_head sign_head tool_handle tough_handle tool_binding tough_binding wide_guard hand_guard cross_guard large_plate knife_blade repair_kit").split(" ");
    static final int[] COST={288,288,288,1152,288,1152,1152,1152,432,432,144,432,144,432,144,144,144,1152,144,216};
    private static final java.util.List<RegistryObject<OldPatterns>> ALL=new java.util.ArrayList<>();
    static final RegistryObject<ToolPartItem> SHARD=LegacyOres.ITEMS.register("shard",()->new ToolPartItem(properties(),HeadMaterialStats.ID));
    final int index;
    private static Item.Properties properties(){return new Item.Properties().func_200916_a(TinkerToolParts.TAB_TOOL_PARTS);}
    private OldPatterns(int slot){super(properties());index=slot;}
    static void init(){
        for(int i=0;i<NAMES.length;i++){
            final int slot=i;
            ALL.add(LegacyOres.ITEMS.register(NAMES[i]+"_stencil",()->new OldPatterns(slot)));
        }
    }
    public static ItemStack stencil(int index){return new ItemStack(ALL.get(index).get());}
    public static boolean pattern(ItemStack s){return s.func_77973_b()==TinkerTables.pattern.get()||s.func_77973_b() instanceof OldPatterns;}
    public static int index(ItemStack s){return s.func_77973_b() instanceof OldPatterns?((OldPatterns)s.func_77973_b()).index:-1;}
    static boolean cast(ItemStack s){
        for(ResourceLocation tag:s.func_77973_b().getTags())
            if(tag.toString().equals("tconstruct:casts")||tag.toString().equals("jurassic_tconstruct:casts/clay"))return true;
        return false;
    }
    public static float cost(int i){return COST[i]/144f;}
    private IMaterialItem part(){
        Item item=ForgeRegistries.ITEMS.getValue(LegacyTools.id(NAMES[index]));
        if(!(item instanceof IMaterialItem))item=ForgeRegistries.ITEMS.getValue(new ResourceLocation("tconstruct",NAMES[index]));
        return item instanceof IMaterialItem?(IMaterialItem)item:null;
    }
    private static final class Source {
        final IMaterial material;
        final int each;
        Source(IMaterial m,int amount){material=m;each=amount;}
        static Source of(World world,ItemStack stack){
            if(stack.func_190926_b()||stack.hasContainerItem())return null;
            if(stack.func_77973_b()==SHARD.get())return new Source(IMaterialItem.getMaterialFromStack(stack),72);
            if(stack.func_77973_b()==Items.field_196106_bc)
                return new Source(MaterialRegistry.getMaterial(new MaterialId("tconstruct:bone")),36);
            SingleItemInventory in=new SingleItemInventory();
            in.setStack(stack);
            MaterialRecipe recipe=world.func_199532_z().func_215371_a(RecipeTypes.MATERIAL,in,world).orElse(null);
            if(recipe==null||recipe.getNeeded()<1||recipe.getValue()<1||recipe.getValue()>64)return null;
            int value=144*recipe.getValue();
            if(value%recipe.getNeeded()!=0)return null;
            return new Source(recipe.getMaterial(),value/recipe.getNeeded());
        }
    }
    public static final class Output {
        public final ItemStack result,shards;
        public final int useFirst,useSecond;
        Output(ItemStack part,ItemStack scrap,int a,int b){result=part;shards=scrap;useFirst=a;useSecond=b;}
        public static final Output EMPTY=new Output(ItemStack.field_190927_a,ItemStack.field_190927_a,0,0);
    }
    public static Output make(World world,ItemStack pattern,ItemStack first,ItemStack second){
        if(!(pattern.func_77973_b() instanceof OldPatterns))return Output.EMPTY;
        OldPatterns stencil=(OldPatterns)pattern.func_77973_b();
        Source a=Source.of(world,first),b=Source.of(world,second);
        if(a==null&&!first.func_190926_b()||b==null&&!second.func_190926_b()||a==null&&b==null)return Output.EMPTY;
        IMaterial material=(a!=null?a:b).material;
        if(material==IMaterial.UNKNOWN||!material.isCraftable()||b!=null&&!b.material.getIdentifier().equals(material.getIdentifier()))return Output.EMPTY;
        IMaterialItem part=stencil.part();
        if(part==null||!part.canUseMaterial(material))return Output.EMPTY;
        int remaining=COST[stencil.index];
        // 旧修补套件只费一份半。用能回炉的材料时按新版浇铸成本扣料，避免循环增殖。
        if(stencil.index==19&&!MaterialCastingLookup.getCastingFluids(material.getIdentifier()).isEmpty())
            remaining=Math.max(remaining,144*MaterialCastingLookup.getItemCost(part));
        int useFirst=a==null?0:Math.min(first.func_190916_E(),(remaining+a.each-1)/a.each);
        if(a!=null)remaining-=a.each*useFirst;
        int useSecond=b==null||remaining<=0?0:Math.min(second.func_190916_E(),(remaining+b.each-1)/b.each);
        if(b!=null)remaining-=b.each*useSecond;
        if(remaining>0)return Output.EMPTY;
        ItemStack residue=ItemStack.field_190927_a;
        if(remaining<=-72){
            residue=SHARD.get().withMaterial(material);
            if(residue.func_190926_b()||-remaining/72>residue.func_77976_d())return Output.EMPTY;
            residue.func_190920_e(-remaining/72);
        }
        return new Output(part.withMaterial(material),residue,useFirst,useSecond);
    }
}

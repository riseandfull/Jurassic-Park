package local.tinker;

import net.minecraft.block.BlockState;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.crafting.*;
import net.minecraft.util.Direction;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import slimeknights.tconstruct.library.materials.MaterialRegistry;
import slimeknights.tconstruct.library.materials.definition.MaterialId;
import slimeknights.tconstruct.library.modifiers.Modifier;
import slimeknights.tconstruct.library.recipe.tinkerstation.*;
import slimeknights.tconstruct.library.tools.context.*;
import slimeknights.tconstruct.library.tools.helper.ToolHarvestLogic;
import slimeknights.tconstruct.library.tools.item.IModifiableHarvest;
import slimeknights.tconstruct.library.tools.nbt.*;
import slimeknights.tconstruct.library.tools.part.IMaterialItem;
import slimeknights.tconstruct.library.tools.stat.*;
import slimeknights.tconstruct.tools.TinkerToolParts;
import slimeknights.tconstruct.tools.stats.HeadMaterialStats;

/** 旧匠魂的横向、纵向扩展和燧石磨刀。所有额外方块仍由匠魂逐一执行业主权限、掉落与耐久检查。 */
public final class LegacyUpgrades {
    static final DeferredRegister<Modifier> MODS=DeferredRegister.create(Modifier.class,LegacyTools.ID);
    static final DeferredRegister<IRecipeSerializer<?>> RECIPES=DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS,LegacyTools.ID);
    static final RegistryObject<SpecialRecipeSerializer<FortifyRecipe>> FORTIFY_RECIPE=
        RECIPES.register("fortify",()->new SpecialRecipeSerializer<>(FortifyRecipe::new));
    public static final RegistryObject<Modifier> WIDTH=MODS.register("harvest_width",()->new Extender(true));
    public static final RegistryObject<Modifier> HEIGHT=MODS.register("harvest_height",()->new Extender(false));
    public static final RegistryObject<Modifier> FORTIFY=MODS.register("fortify",Sharpened::new);
    static final ResourceLocation LEVEL=LegacyTools.id("fortify_level");
    public static final RegistryObject<Modifier> REINFORCED=MODS.register("reinforced",()->new Modifier(0x502f83){
        @Override public int onDamageTool(IModifierToolStack tool,int level,int amount,net.minecraft.entity.LivingEntity holder){
            return java.util.concurrent.ThreadLocalRandom.current().nextFloat()<level*.15f?0:amount;
        }
    });
    static void init(IEventBus bus){LegacyLuck.init();MODS.register(bus);RECIPES.register(bus);}
    static final class Sharpened extends Modifier {
        Sharpened(){super(0xaa9b7c);}
        @Override public void addToolStats(ToolRebuildContext context,int level,ModifierStatsBuilder data){
            ToolStats.HARVEST_LEVEL.set(data,context.getPersistentData().getInt(LEVEL));
        }
    }
    public static final class FortifyRecipe implements ITinkerStationRecipe {
        private final ResourceLocation id;
        FortifyRecipe(ResourceLocation id){this.id=id;}
        private int target(ITinkerStationInventory inv){
            if(!slimeknights.tconstruct.common.TinkerTags.Items.HARVEST.func_230235_a_(inv.getTinkerableStack().func_77973_b()))return -1;
            boolean flint=false;
            MaterialId material=null;
            for(int i=0;i<inv.getInputCount();i++){
                ItemStack part=inv.getInput(i);
                if(part.func_190926_b())continue;
                Item item=part.func_77973_b();
                if(item==Items.field_151145_ak && !flint)flint=true;
                else if(item==TinkerToolParts.repairKit.get() && material==null)material=IMaterialItem.getMaterialIdFromStack(part);
                else return -1;
            }
            if(!flint || material==null)return -1;
            return MaterialRegistry.getInstance().<HeadMaterialStats>getMaterialStats(material,HeadMaterialStats.ID)
                .map(HeadMaterialStats::getHarvestLevel).orElse(-1);
        }
        @Override public boolean func_77569_a(ITinkerStationInventory inv,World world){return matches(inv,world);}
        @Override public ItemStack func_77572_b(ITinkerStationInventory inv){return getCraftingResult(inv);}
        @Override public boolean matches(ITinkerStationInventory inv,World world){
            int level=target(inv);
            return level>=0 && level>ToolStack.from(inv.getTinkerableStack()).getStats().getInt(ToolStats.HARVEST_LEVEL);
        }
        @Override public ItemStack getCraftingResult(ITinkerStationInventory inv){
            int level=target(inv);
            if(level<0)return ItemStack.field_190927_a;
            ToolStack tool=ToolStack.copyFrom(inv.getTinkerableStack());
            tool.getPersistentData().putInt(LEVEL,level);
            if(tool.getModifierLevel(FORTIFY.get())==0)tool.addModifier(FORTIFY.get(),1);
            else tool.rebuildStats();
            return tool.createStack();
        }
        @Override public ResourceLocation func_199560_c(){return id;}
        @Override public IRecipeSerializer<?> func_199559_b(){return FORTIFY_RECIPE.get();}
        @Override public ItemStack func_77571_b(){return ItemStack.field_190927_a;}
    }
    static final class Extender extends Modifier {
        private final boolean horizontal;
        Extender(boolean horizontal){super(0xcbf0a2);this.horizontal=horizontal;}
        @Override public void finishBreakingBlocks(IModifierToolStack tool,int level,ToolHarvestContext context){
            if(!(tool instanceof ToolStack) || tool.isBroken() || !context.isEffective() || context.getPlayer()==null)return;
            ServerPlayerEntity user=context.getPlayer();
            if(user.func_225608_bj_())return;
            boolean width=tool.getModifierLevel(WIDTH.get())>0,height=tool.getModifierLevel(HEIGHT.get())>0;
            if(width!=horizontal)return;
            ItemStack stack=user.func_184614_ca();
            if(!(stack.func_77973_b() instanceof IModifiableHarvest) || stack.func_77973_b()!=tool.getItem())return;
            String name=tool.getItem().getRegistryName().func_110623_a();
            boolean large=name.equals("excavator")||name.equals("sledge_hammer")||name.equals("broad_axe")||name.equals("lumberaxe");
            int cols=large?(width?5:3):(width?2:1);
            int rows=large?(height?5:3):(height?2:1);
            if(name.equals("mattock"))cols=rows=1+(width?1:0)+(height?1:0);
            Direction side=context.getSideHit();
            if(side==null)return;
            Direction front=side.func_176740_k().func_200128_b()?user.func_174811_aO():side;
            Direction right=front.func_176746_e(),up=side.func_176740_k().func_200128_b()?front:Direction.UP;
            BlockPos center=context.getPos();
            World world=context.getWorld();
            float base=context.getState().func_185887_b(world,center);
            ToolHarvestLogic harvest=((IModifiableHarvest)stack.func_77973_b()).getToolHarvestLogic();
            for(int x=-(cols-1)/2;x<=cols/2;x++)for(int y=-(rows-1)/2;y<=rows/2;y++){
                if(tool.isBroken())return;
                if(x==0&&y==0)continue;
                BlockPos at=center.func_177967_a(right,x).func_177967_a(up,y);
                if(!world.isAreaLoaded(at,0)||!world.func_175723_af().func_177746_a(at))continue;
                BlockState state=world.func_180495_p(at);
                if(state.isAir(world,at)||!harvest.isEffective(tool,stack,state))continue;
                float hardness=state.func_185887_b(world,at);
                if(hardness<0||hardness>3*base)continue;
                harvest.breakExtraBlock((ToolStack)tool,stack,context.forPosition(at,state));
            }
        }
    }
}

"""恢复原整合包四种作物的种子、食用、成熟收获和野外采集。"""
def install(r):
    r.item("coffee_seeds","咖啡种子")
    r.patch("items/ActuallyItems",
        ('''    public static final RegistryObject<Item> COFFEE_BEANS = ITEMS.register("coffee_beans", () -> new AABlockItem.AASeedItem(ActuallyBlocks.COFFEE.get(), ActuallyItems.defaultProps()));''',
         '''    public static final RegistryObject<Item> COFFEE_SEEDS=ITEMS.register("coffee_seeds",()->new AABlockItem.AASeedItem(ActuallyBlocks.COFFEE.get(),defaultProps()));
    public static final RegistryObject<Item> COFFEE_BEANS=ITEMS.register("coffee_beans",()->new Item(defaultProps().rarity(net.minecraft.item.Rarity.RARE)
        .food(new net.minecraft.item.Food.Builder().nutrition(1).saturationMod(1F).build())));'''),
        ("COFFEE_BEANS, RICE_SEEDS, CANOLA_SEEDS, FLAX_SEEDS","COFFEE_BEANS, COFFEE_SEEDS, RICE_SEEDS, CANOLA_SEEDS, FLAX_SEEDS"),
        ("new AABlockItem.AASeedItem(ActuallyBlocks.CANOLA.get(), ActuallyItems.defaultProps())",'''new AABlockItem.AASeedItem(ActuallyBlocks.CANOLA.get(),defaultProps().rarity(net.minecraft.item.Rarity.RARE)
            .food(new net.minecraft.item.Food.Builder().nutrition(1).saturationMod(.01F)
                .effect(()->new net.minecraft.potion.EffectInstance(net.minecraft.potion.Effects.CONFUSION,1000),.2F).build())){
                @Override public int getUseDuration(ItemStack stack){return 10;}
            }'''))
    r.patch("blocks/ActuallyBlocks",("new AACrops(defaultCropProps(), ActuallyItems.COFFEE_BEANS)","new AACrops(defaultCropProps(), ActuallyItems.COFFEE_SEEDS)"))
    r.patch("blocks/base/AACrops",
        ("import net.minecraft.block.CropsBlock;",'''import net.minecraft.block.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.*;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.item.ItemStack;
import net.minecraft.util.*;
import net.minecraft.util.math.*;'''),
        ("    @Override\n    protected IItemProvider getBaseSeedId()",'''    @Override public ActionResultType use(BlockState state,World world,BlockPos pos,PlayerEntity player,Hand hand,BlockRayTraceResult hit){
        if(!isMaxAge(state))return ActionResultType.PASS;
        if(!world.mayInteract(player,pos)||!player.mayUseItemAt(pos,hit.getDirection(),player.getItemInHand(hand)))return ActionResultType.FAIL;
        if(world instanceof ServerWorld){
            java.util.List<ItemStack> drops=Block.getDrops(state,(ServerWorld)world,pos,null,player,ItemStack.EMPTY);
            if(!world.setBlock(pos,getStateForAge(0),3))return ActionResultType.FAIL;
            boolean reserve=true;
            for(ItemStack item:drops){
                if(reserve&&item.getItem()==itemSupplier.get()){item.shrink(1);reserve=false;}
                if(!item.isEmpty())Block.popResource(world,pos,item);
            }
        }
        return ActionResultType.SUCCESS;
    }

    @Override
    protected IItemProvider getBaseSeedId()'''))
    for crop,yield_id,amount in [("rice","rice",(1,2)),("flax","minecraft:string",(2,5)),("canola","canola",(2,4)),("coffee","coffee_beans",(2,3))]:
        seed=crop+"_seeds"
        r.tag("forge/tags/items/seeds/"+crop,seed)
        r.tag("forge/tags/items/seeds",seed)
        ripe={"condition":"minecraft:block_state_property","block":"actuallyadditions:"+crop,"properties":{"age":"7"}}
        produce={"type":"minecraft:item","name":yield_id if ":" in yield_id else "actuallyadditions:"+yield_id,
            "functions":[{"function":"minecraft:set_count","count":{"type":"minecraft:uniform","min":amount[0],"max":amount[1]}}]}
        seeds={"type":"minecraft:item","name":"actuallyadditions:"+seed}
        bonus={"function":"minecraft:apply_bonus","enchantment":"minecraft:fortune","formula":"minecraft:binomial_with_bonus_count","parameters":{"extra":3,"probability":.5714286}}
        for wild in [False,True]:
            # 野生植物按同品种成熟作物结算，花种不依赖额外的合成配方。
            if wild:first=produce
            else:first={"type":"minecraft:alternatives","children":[{**produce,"conditions":[ripe]},seeds]}
            r.json(r.data+"loot_tables/blocks/"+("wild_" if wild else "")+crop,{"type":"minecraft:block",
                "pools":[{"rolls":1,"entries":[first]},{"rolls":1,"conditions":[] if wild else [ripe],"entries":[{**seeds,"functions":[bonus]}]}],
                "functions":[{"function":"minecraft:explosion_decay"}]})

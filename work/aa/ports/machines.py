"""限制在暂存目录中修正容器、燃料与手册挂接点。"""
def install(r):
    # 首次发送方块实体状态时，客户端可能尚未收到区块末尾合并发送的方块变化。
    r.patch("tile/TileEntityBase",("    protected boolean hasSavedDataOnChangeOrWorldStart;","    public boolean sentFirstBlockState;\n    protected boolean hasSavedDataOnChangeOrWorldStart;"))
    r.patch("util/VanillaPacketDispatcher",
        ("    //Don't call from the client.",'''    public static void open(net.minecraft.entity.player.ServerPlayerEntity p, net.minecraft.inventory.container.INamedContainerProvider menu, BlockPos pos) {
        TileEntity tile = p.level.getBlockEntity(pos);
        if (tile == null || tile != menu || tile.isRemoved()) return;
        p.connection.send(new net.minecraft.network.play.server.SChangeBlockPacket(p.level, pos));
        net.minecraft.network.play.server.SUpdateTileEntityPacket sync = tile.getUpdatePacket();
        if (sync != null) p.connection.send(sync);
        net.minecraftforge.fml.network.NetworkHooks.openGui(p, menu, pos);
    }'''),
        ('''        Chunk chunk = world.getChunk(tile.getBlockPos().getX() >> 4, tile.getBlockPos().getZ() >> 4);

        world.getChunkSource().chunkMap.getPlayers(chunk.getPos(), false).forEach(e -> {
            e.connection.send(tile.getUpdatePacket());
        });''','''        BlockPos pos = tile.getBlockPos();
        if (world == null || tile.isRemoved() || !world.hasChunkAt(pos) || world.getBlockEntity(pos) != tile) return;
        net.minecraft.network.play.server.SUpdateTileEntityPacket data = tile.getUpdatePacket();
        if (data == null) return;
        de.ellpeck.actuallyadditions.mod.tile.TileEntityBase base = tile instanceof de.ellpeck.actuallyadditions.mod.tile.TileEntityBase ? (de.ellpeck.actuallyadditions.mod.tile.TileEntityBase)tile : null;
        boolean first = base != null && !base.sentFirstBlockState;
        if (first) base.sentFirstBlockState = true;
        world.getChunkSource().chunkMap.getPlayers(new net.minecraft.util.math.ChunkPos(pos), false).forEach(e -> {
            if (first) e.connection.send(new net.minecraft.network.play.server.SChangeBlockPacket(world, pos));
            e.connection.send(data);
        });'''))
    for file in ["base/BlockContainerBase","BlockCanolaPress","BlockCoffeeMachine","BlockFermentingBarrel","BlockOilGenerator","BlockPhantom"]:
        r.patch("blocks/"+file,("NetworkHooks.openGui(","de.ellpeck.actuallyadditions.mod.util.VanillaPacketDispatcher.open("))
    r.patch("inventory/CrusherContainer",
        ('''        /*
        int inventoryStart = this.isDouble''','''        int inventoryStart = this.isDouble'''),
        ('''         */
        return ItemStack.EMPTY;''','''        return ItemStack.EMPTY;'''),
        ("CrusherRecipeRegistry.getRecipeFromInput(newStack) != null","TileEntityCrusher.getRecipeForInput(newStack).isPresent()"),
        ("StackUtil.getEmpty()", "ItemStack.EMPTY"),
        ("!StackUtil.isValid(newStack)", "newStack.isEmpty()"))
    r.patch("tile/TileEntityCrusher",
        ('new TranslationTextComponent("container.actuallyadditions.crusher")','new TranslationTextComponent(this.isDouble ? "container.actuallyadditions.crusher_double" : "container.actuallyadditions.crusher")'),
        ("!automation || (slot == SLOT_INPUT_1 || slot == SLOT_INPUT_2);",
         "!automation || ((slot == SLOT_INPUT_1 || (this.isDouble && slot == SLOT_INPUT_2)) && getRecipeForInput(stack).isPresent());"))
    r.patch("tile/TileEntityPoweredFurnace",("level.getServer().getRecipeManager()", "level.getRecipeManager()"))
    r.patch("tile/TileEntityCoalGenerator",
        ("private SolidFuelRecipe currentRecipe = null;",'''private SolidFuelRecipe currentRecipe = null;
    // 保存燃烧功率，恢复未烧完的通用熔炉燃料时无需再次消耗物品。
    private int fuelRate = 30;'''),
        ('compound.putInt("BurnTime", this.currentBurnTime);','compound.putInt("BurnTime", this.currentBurnTime);\n            compound.putInt("BurnRate", this.fuelRate);'),
        ('this.currentBurnTime = compound.getInt("BurnTime");','this.currentBurnTime = compound.getInt("BurnTime");\n            this.fuelRate = compound.contains("BurnRate") ? compound.getInt("BurnRate") : 30;\n            this.currentRecipe = null;'),
        ('this.currentBurnTime > 0 && currentRecipe != null','this.currentBurnTime > 0'),
        ('int produce = currentRecipe.getTotalEnergy() / currentRecipe.getBurnTime();','int produce = this.fuelRate;'),
        ('''                    ActuallyAdditionsAPI.SOLID_FUEL_RECIPES.stream().filter(r -> r.matches(stack)).findFirst().ifPresent(recipe -> {
                        this.currentRecipe = recipe;
                        this.maxBurnTime = recipe.getBurnTime();
                        this.currentBurnTime = this.maxBurnTime;
                        this.inv.setStackInSlot(0, StackUtil.shrinkForContainer(stack, 1));
                    });''','''                    this.currentRecipe = ActuallyAdditionsAPI.SOLID_FUEL_RECIPES.stream().filter(r -> r.matches(stack)).findFirst().orElse(null);
                    int duration = currentRecipe == null ? ForgeHooks.getBurnTime(stack) : currentRecipe.getBurnTime();
                    if (duration > 0) {
                        this.maxBurnTime = this.currentBurnTime = duration;
                        this.fuelRate = currentRecipe == null ? 30 : currentRecipe.getTotalEnergy() / duration;
                        this.inv.setStackInSlot(0, StackUtil.shrinkForContainer(stack, 1));
                    }'''),
        ('''                if (recipe.matches(stack))return true;
            }
            return false;''','''                if (recipe.matches(stack))return true;
            }
            return ForgeHooks.getBurnTime(stack) > 0;'''),
        ("this.lastBurnTime = this.currentBurnTime;", "this.lastBurnTime = this.maxBurnTime;"),
        ("return this.currentBurnTime * i / this.maxBurnTime;", "return this.maxBurnTime <= 0 ? 0 : this.currentBurnTime * i / this.maxBurnTime;"))
    r.patch("items/ItemBooklet",
        ("public ActionResultType useOn(ItemUseContext context) {",'''public ActionResultType useOn(ItemUseContext context) {
        if (context.getPlayer() != null && context.getPlayer().isShiftKeyDown()) {
            if (context.getLevel().isClientSide) {
                de.ellpeck.actuallyadditions.mod.jurassic.Handbook.open(context.getLevel().getBlockState(context.getClickedPos()).getBlock().asItem());
            }
            return ActionResultType.SUCCESS;
        }'''),
        ("return ActionResultType.FAIL;", "return ActionResultType.PASS;"),
        ("if (!world.isClientSide) {\n            ServerPlayerEntity serverPlayer",'''if (world.isClientSide) {
            de.ellpeck.actuallyadditions.mod.jurassic.Handbook.open(null);
        } else if (player instanceof ServerPlayerEntity) {
            ServerPlayerEntity serverPlayer'''),
        ('"tooltip." + ActuallyAdditions.MODID + "." + this.getDescription().getString() + ".desc"','"tooltip.actuallyadditions.item_booklet.desc"'),
        ('"tooltip." + ActuallyAdditions.MODID + "." + this.getDescription().getString() + ".sub."','"tooltip.actuallyadditions.item_booklet.sub."'))

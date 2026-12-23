"""修正幻灵连接、方向操作、放置和破坏位置。"""
def install(r):
    connector="de.ellpeck.actuallyadditions.mod.items.ItemPhantomConnector"
    r.patch("items/ItemPhantomConnector",
        ('CompoundNBT tag = stack.getOrCreateTag();\n        if (!tag.contains("WorldOfTileStored"))',
         '''CompoundNBT tag = stack.getTag();
        if(tag!=null&&tag.contains("WorldOfTileStored",3)){
            // 原版固定三个数字维度可无歧义映射。旧模组维度需重新连接，避免误指向别的世界。
            switch(tag.getInt("WorldOfTileStored")){
                case 0:return World.OVERWORLD;
                case -1:return World.NETHER;
                case 1:return World.END;
                default:return null;
            }
        }
        if (tag==null || !tag.contains("WorldOfTileStored",8))'''),
        ('return RegistryKey.create(Registry.DIMENSION_REGISTRY, new ResourceLocation(tag.getString("WorldOfTileStored")));',
         '''String dimension=tag.getString("WorldOfTileStored");
        ResourceLocation key=dimension.isEmpty()?null:ResourceLocation.tryParse(dimension);
        return key==null?null:RegistryKey.create(Registry.DIMENSION_REGISTRY,key);'''),
        ('CompoundNBT tag = stack.getOrCreateTag();\n        int x = tag.getInt("XCoordOfTileStored");',
         'CompoundNBT tag = stack.getTag();\n        if(tag==null)return null;\n        int x = tag.getInt("XCoordOfTileStored");'),
        ('if (!(x == 0 && y == 0 && z == 0)) {','if (tag.contains("XCoordOfTileStored",3)&&tag.contains("YCoordOfTileStored",3)&&tag.contains("ZCoordOfTileStored",3)) {'),
        ('return new CompoundNBT();','return stack.getTag();'),
        ('ItemStack stack = context.getPlayer().getItemInHand(context.getHand());','if(context.getPlayer()==null)return ActionResultType.PASS;\n        ItemStack stack = context.getItemInHand();'),
        ('((TileEntityBase) tile).sendUpdate();','tile.setChanged();\n                            ((TileEntityBase) tile).sendUpdate();'))
    for item in ("ItemLaserWrench","ItemPhantomConnector"):
        r.patch("items/"+item,("    @Override\n    public ActionResultType useOn",'''    @Override
    public net.minecraft.util.ActionResult<ItemStack> use(World world, net.minecraft.entity.player.PlayerEntity player, net.minecraft.util.Hand hand) {
        ItemStack held=player.getItemInHand(hand);
        if(player.isShiftKeyDown()&&ItemPhantomConnector.getStoredPosition(held)!=null){
            if(!world.isClientSide)ItemPhantomConnector.clearStorage(held,"XCoordOfTileStored","YCoordOfTileStored","ZCoordOfTileStored","WorldOfTileStored");
            return net.minecraft.util.ActionResult.success(held);
        }
        return net.minecraft.util.ActionResult.pass(held);
    }
    @Override
    public ActionResultType useOn'''))
    r.patch("blocks/BlockPhantom",
        ("        if (this.tryToggleRedstone(world, pos, player)) {\n            return ActionResultType.PASS;\n        }",
         f"""        if(player.getItemInHand(handIn).getItem() instanceof {connector})return ActionResultType.PASS;
        if (this.tryToggleRedstone(world,pos,player)) return ActionResultType.CONSUME;
        if(this.type==Type.PLACER||this.type==Type.BREAKER)return this.openGui(world,player,pos,TileEntityPhantomPlacer.class);"""))
    for tile in ("TileEntityPhantomface","TileEntityPhantomPlacer"):
        r.patch("tile/"+tile,
            ("public int range;", "public int range=RANGE;"),
            ('''            if (!(x == 0 && y == 0 && z == 0)) {
                this.boundPosition = new BlockPos(x, y, z);
                this.setChanged();
            }''','''            this.boundPosition=compound.contains("xOfTileStored",3)&&compound.contains("yOfTileStored",3)&&compound.contains("zOfTileStored",3)?new BlockPos(x,y,z):null;'''),
            ('if (this.level.getBlockEntity(this.boundPosition) instanceof IPhantomTile ||','if ((this.level.hasChunkAt(this.boundPosition)&&this.level.getBlockEntity(this.boundPosition) instanceof IPhantomTile) ||'),
            ('return this.hasBoundPosition() && this.boundPosition.distSqr','return !isRemoved()&&this.hasBoundPosition()&&this.level.hasChunkAt(this.boundPosition) && this.boundPosition.distSqr'),
            ('this.boundPosition = pos;','this.boundPosition = pos;\n        this.setChanged();'))
    r.patch("tile/TileEntityPhantomface",
        ("this.boundPosition != null && this.level.getBlockState(this.boundPosition).getBlock() != this.boundBlockBefore","this.boundPosition != null && this.level.hasChunkAt(this.boundPosition)&&this.level.getBlockState(this.boundPosition).getBlock() != this.boundBlockBefore"),
        ("this.boundBlockBefore = this.boundPosition == null","this.boundBlockBefore = this.boundPosition == null||!this.level.hasChunkAt(this.boundPosition)"),
        ("if (this.boundPosition != null) {\n            this.level.updateNeighborsAt","if (this.boundPosition != null&&this.level.hasChunkAt(this.boundPosition)) {\n            this.level.updateNeighborsAt"))
    r.patch("tile/TileEntityPhantomPlacer",
        ("this.side = compound.getInt(\"Side\");",'this.side = Math.floorMod(compound.getInt("Side"),6);'),
        ('if (blockToBreak != null && this.level.getBlockState(this.boundPosition).getDestroySpeed', 'if (!this.level.isEmptyBlock(this.boundPosition)&&this.level.getFluidState(this.boundPosition).isEmpty() && this.level.getBlockState(this.boundPosition).getDestroySpeed'),
        ('(ServerWorld) this.level, this.worldPosition, this.level.getBlockEntity(this.worldPosition)', '(ServerWorld) this.level, this.boundPosition, this.level.getBlockEntity(this.boundPosition)'),
        ('this.level.setBlockAndUpdate(this.boundPosition, Blocks.AIR.defaultBlockState());','if (!this.level.setBlockAndUpdate(this.boundPosition, Blocks.AIR.defaultBlockState()))return;'),
        ('if (this.side + 1 >= Direction.values().length) {','if(buttonID!=0||this.isBreaker||!this.canPlayerUse(player)||!(player.containerMenu instanceof ContainerPhantomPlacer)||((ContainerPhantomPlacer)player.containerMenu).placer!=this)return;\n        this.setChanged();\n        if (this.side + 1 >= Direction.values().length) {'),
        ('return StringTextComponent.EMPTY;','return new StringTextComponent(isBreaker?"幻灵破坏器":"幻灵放置器");'))
    r.patch("inventory/ContainerPhantomPlacer",('    @Override\n    public boolean stillValid(PlayerEntity player)', '''    @Override
    public boolean clickMenuButton(PlayerEntity player,int button){
        if(button!=0||placer.isBreaker||!stillValid(player)||player.containerMenu!=this)return false;
        placer.onButtonPressed(button,player);return true;
    }

    @Override
    public boolean stillValid(PlayerEntity player)'''))
    r.patch("inventory/gui/GuiPhantomPlacer",("    @Override\n    public void init() {\n        super.init();",'''    private net.minecraft.client.gui.widget.button.Button direction;
    private net.minecraft.util.text.StringTextComponent label(){
        return new net.minecraft.util.text.StringTextComponent("方向  "+new String[]{"上","下","北","东","南","西"}[Math.floorMod(placer.side,6)]);
    }

    @Override
    public void init() {
        super.init();
        if(!placer.isBreaker)direction=addButton(new net.minecraft.client.gui.widget.button.Button(leftPos+60,topPos+76,56,16,label(),
            b->minecraft.gameMode.handleInventoryButtonClick(menu.containerId,0)));'''),
        ("        super.tick();","        super.tick();\n        if(direction!=null)direction.setMessage(label());"))
    # 让放置器和幻灵放置器点击目标方块的正确面。用完立即归还共享模拟玩家原手持物。
    r.patch("util/WorldUtil",
        ("boolean replaceable = false; //= block.canBeReplaced(world, offsetPos); //TODO","if(!world.hasChunkAt(offsetPos))return stack;\n            boolean replaceable = state.getMaterial().isReplaceable();"),
        ('if (replaceable && stack.getItem() == Items.REDSTONE) {\n                world.setBlock(offsetPos, Blocks.REDSTONE_WIRE.defaultBlockState(), 2);','if (replaceable && stack.getItem() == Items.REDSTONE&&Blocks.REDSTONE_WIRE.defaultBlockState().canSurvive(world,offsetPos)&&world.setBlock(offsetPos,Blocks.REDSTONE_WIRE.defaultBlockState(),3)) {'),
        ('''                //ItemStack heldBefore = fake.getMainHandItem();
                setHandItemWithoutAnnoyingSound(fake, Hand.MAIN_HAND, stack.copy());
                BlockRayTraceResult ray = new BlockRayTraceResult(new Vector3d(0.5, 0.5, 0.5), side.getOpposite(), offsetPos, true);
                fake.gameMode.useItemOn(fake, world, fake.getMainHandItem(), Hand.MAIN_HAND, ray);
                ItemStack result = fake.getItemInHand(Hand.MAIN_HAND);
                //setHandItemWithoutAnnoyingSound(fake, Hand.MAIN_HAND, heldBefore);
                return result;''','''                ItemStack heldBefore = fake.getMainHandItem();
                try {
                    setHandItemWithoutAnnoyingSound(fake,Hand.MAIN_HAND,stack.copy());
                    BlockPos target=replaceable?offsetPos:pos;
                    if(!replaceable&&stack.getItem() instanceof net.minecraft.item.BlockItem)return stack;
                    BlockRayTraceResult ray=new BlockRayTraceResult(Vector3d.atCenterOf(target),side,target,false);
                    fake.getMainHandItem().useOn(new net.minecraft.item.ItemUseContext(fake,Hand.MAIN_HAND,ray));
                    return fake.getMainHandItem().copy();
                } finally {
                    setHandItemWithoutAnnoyingSound(fake,Hand.MAIN_HAND,heldBefore);
                }'''))

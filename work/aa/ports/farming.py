"""按原包恢复蚯蚓翻土和喂食器的动物数量、间隔与饲料条件。"""

def install(r):
    def part(name,start,stop):
        src=(r.src/"main/java/de/ellpeck/actuallyadditions/mod"/(name+".java")).read_text("utf8")
        begin=src.index(start)
        return src[begin:src.index(stop,begin)]
    r.patch("ActuallyAdditions",('EntityType.Builder.of(EntityWorm::new, EntityClassification.MISC).build(',
        'EntityType.Builder.of(EntityWorm::new, EntityClassification.MISC).sized(.18F,.18F).build('))
    r.patch("items/Worm",
        ("ItemStack stack = context.getPlayer().getItemInHand(context.getHand());",
            "if(context.getPlayer()==null||!context.getLevel().mayInteract(context.getPlayer(),pos)||!context.getPlayer().mayUseItemAt(pos,context.getClickedFace(),context.getItemInHand()))return ActionResultType.FAIL;\n        ItemStack stack=context.getItemInHand();"),
        ("if (level.isClientSide || !EntityWorm.canWormify(","if (!EntityWorm.canWormify("),
        ("EntityWorm worm = new EntityWorm(","if(level.isClientSide)return ActionResultType.SUCCESS;\n        EntityWorm worm = new EntityWorm("),
        ("worm.setCustomName(stack.getHoverName());","if(stack.hasCustomHoverName())worm.setCustomName(stack.getHoverName());"),
        ("level.addFreshEntity(worm);","if(!level.addFreshEntity(worm))return ActionResultType.FAIL;"),
        ("World level = event.getEntity().level;","World level=event.getContext().getLevel();"))
    r.patch("entity/RenderWorm",
        ('boolean isSnail = entity.getCustomName().getString().equalsIgnoreCase("snail mail");',
         'boolean isSnail=entity.hasCustomName()&&"snail mail".equalsIgnoreCase(entity.getCustomName().getString());'))
    # 原版每 50 刻补一次水，不能靠永久水源票代替。旧版从泥土或草方块也可以开始翻地。
    r.patch("entity/EntityWorm",
        ("    private AABBTicket waterTicket;",""),
        ("        this.setBoundingBox(new AxisAlignedBB(0, 0, 0, 0, 0, 0));","        this.setNoGravity(true);"),
        ("|| block == Blocks.DIRT || block instanceof GrassBlock;", "||block==Blocks.DIRT||block==Blocks.GRASS_PATH||block instanceof GrassBlock;"),
        ("return blockUp instanceof IPlantable || blockUp instanceof BushBlock || stateUp.getMaterial().isReplaceable();",
         "return stateUp.getFluidState().isEmpty()&&!stateUp.hasTileEntity()&&(blockUp instanceof IPlantable||blockUp instanceof BushBlock||stateUp.getMaterial().isReplaceable());"),
        (part("entity/EntityWorm","    @Override\n    public void remove()","    @Override\n    public boolean canUpdate()"),""),
        ("            if (this.timer % 50 == 0) {", """            if (this.timer % 50 == 0) {
                BlockPos middle=blockPosition();
                if(!canWormify(level,middle,level.getBlockState(middle))){remove();return;}"""),
        ("                        BlockState state = this.level.getBlockState(pos);","                        if(!level.hasChunkAt(pos))continue;\n                        BlockState state = this.level.getBlockState(pos);"),
        (part("entity/EntityWorm","/*                            if (!isFarmland","                            if (isFarmland && this.level.random"),'''                            if((!isFarmland||state.getValue(FarmlandBlock.MOISTURE)<7)&&(isMiddlePose||level.random.nextFloat()>=.45F)){
                                BlockState tilled=isFarmland?state:Blocks.FARMLAND.defaultBlockState();
                                if(level.setBlock(pos,tilled.setValue(FarmlandBlock.MOISTURE,7),2)&&!isFarmland&&!level.isEmptyBlock(pos.above()))
                                    level.removeBlock(pos.above(),false);
                            }
'''),
        ("this.removeAfterChangingDimensions();","this.remove();"))
    r.patch("tile/TileEntityFeeder",
        (part("tile/TileEntityFeeder","        this.currentTimer = MathHelper.clamp(","        if ((this.lastAnimalAmount"),'''        if(level.isClientSide)return;
        int range=5;
        List<AnimalEntity> animals=level.getEntitiesOfClass(AnimalEntity.class,new AxisAlignedBB(
            worldPosition.getX()-range,worldPosition.getY()-range,worldPosition.getZ()-range,
            worldPosition.getX()+range,worldPosition.getY()+range,worldPosition.getZ()+range),AnimalEntity::isAlive);
        currentAnimalAmount=animals.size();
        int before=currentTimer;
        if(currentAnimalAmount<2||currentAnimalAmount>=THRESHOLD)currentTimer=0;
        else if(currentTimer<TIME)currentTimer++;
        else{
            currentTimer=0;
            ItemStack feed=inv.getStackInSlot(0);
            if(!feed.isEmpty()){
                AnimalEntity chosen=animals.get(level.random.nextInt(currentAnimalAmount));
                if(canBeFed(feed,chosen)){
                    feedAnimal(chosen);
                    ItemStack bowl=feed.getContainerItem();
                    feed.shrink(1);
                    if(feed.isEmpty())inv.setStackInSlot(0,bowl);
                    else if(!bowl.isEmpty())net.minecraft.block.Block.popResource(level,worldPosition.above(),bowl);
                    setChanged();
                }
            }
        }
        if((before==0)!=(currentTimer==0))setChanged();
'''),
        ("if (animal instanceof HorseEntity && ((HorseEntity) animal).isTamed()) {",
         "if(animal instanceof HorseEntity){\n            if(!((HorseEntity)animal).isTamed())return false;"))

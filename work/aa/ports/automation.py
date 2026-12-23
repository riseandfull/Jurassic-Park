"""补足旧配置值和机械实际执行路径。物品、液体和能量仅在操作成功后结算。"""
def install(r):
    def part(name,start,stop):
        text=(r.src/"main/java/de/ellpeck/actuallyadditions/mod"/(name+".java")).read_text("utf8")
        i=text.index(start)
        return text[i:text.index(stop,i)]
    # 开发版将旧配置加载器整段注释掉，留下的蝙蝠、蜘蛛和树叶参数均应取旧包默认值。
    for kind in ("Bool","Int"):
        r.patch("config/values/Config"+kind+"Values",
            ("this.defaultValue = defaultValue;", "this.defaultValue=defaultValue;this.currentValue=defaultValue;"))
    r.patch("tile/TileEntityLeafGenerator",
        ("Block block = this.level.getBlockState(pos).getBlock();","if(!this.level.hasChunkAt(pos))continue;\n                                    Block block = this.level.getBlockState(pos).getBlock();"),
        ("if (block instanceof LeavesBlock) {","if (block instanceof LeavesBlock||block.getTags().contains(new net.minecraft.util.ResourceLocation(\"minecraft\",\"leaves\"))) {"),
        ("Collections.shuffle(breakPositions);\n                            BlockPos theCoord = breakPositions.get(0);",
            "BlockPos theCoord=breakPositions.get(this.level.random.nextInt(breakPositions.size()));"),
        ("this.level.setBlockAndUpdate(theCoord, Blocks.AIR.defaultBlockState());","if(!this.level.setBlockAndUpdate(theCoord,Blocks.AIR.defaultBlockState()))return;\n                            this.setChanged();"))
    r.patch("tile/TileEntityHeatCollector",
        ("if (block != null && this.level.getBlockState(coords).getMaterial() == Material.LAVA || this.level.getBlockState(coords).getBlock() instanceof MagmaBlock) {",
            "if (state.getMaterial()==Material.LAVA&&state.getFluidState().isSource()) {"),
        (part("tile/TileEntityHeatCollector","                    this.disappearTime++;","                }\n            }\n\n            if (this.oldEnergy"),'''                    if(this.level.random.nextInt(10000)==0){
                        int randomSide=blocksAround.get(this.level.random.nextInt(blocksAround.size()));
                        this.level.setBlockAndUpdate(this.worldPosition.relative(WorldUtil.getDirectionBySidesInOrder(randomSide)),Blocks.AIR.defaultBlockState());
                    }
'''))
    r.patch("tile/TileEntityLavaFactoryController",
        ("new CustomEnergyStorage(300000, 2000, 0)", "new CustomEnergyStorage(3000000, 2000, 0)"),
        ("this.level.setBlock(this.worldPosition.above(), Blocks.LAVA.defaultBlockState(), 2);","if(!this.level.setBlock(this.worldPosition.above(),Blocks.LAVA.defaultBlockState(),2))return;"),
        ("this.storage.extractEnergyInternal(ENERGY_USE, false);","this.storage.extractEnergyInternal(ENERGY_USE,false);this.setChanged();"))
    r.patch("tile/TileEntityShockSuppressor",("if (!this.level.isClientSide) {","if (this.level!=null&&!this.level.isClientSide) {"))
    r.patch("blocks/BlockShockSuppressor",
        ("if (!suppressor.isRedstonePowered) {","if(!suppressor.isRemoved()&&suppressor.getLevel()==world&&!world.hasNeighborSignal(suppressor.getBlockPos())){"),
        ("suppressor.storage.extractEnergyInternal(use, false);","suppressor.storage.extractEnergyInternal(use,false);suppressor.setChanged();"))
    r.patch("tile/TileEntityBreaker",
        ("BlockState stateToBreak = this.level.getBlockState(breakCoords);","if(!(this.level instanceof ServerWorld)||!this.level.hasChunkAt(breakCoords))return;\n        BlockState stateToBreak=this.level.getBlockState(breakCoords);"),
        ("blockToBreak != Blocks.AIR && !(blockToBreak instanceof IFluidBlock)", "!stateToBreak.isAir(this.level,breakCoords)&&stateToBreak.getFluidState().isEmpty()"),
        (part("tile/TileEntityBreaker","            FakePlayer fake = ","        } else if (this.isPlacer)"),'''            if(StackUtil.canAddAll(this.inv,drops,false)&&WorldUtil.fireFakeHarvestEventsForDropChance(this,drops,this.level,breakCoords)>0&&
                this.level.getBlockState(breakCoords)==stateToBreak&&this.level.destroyBlock(breakCoords,false)){
                StackUtil.addAll(this.inv,drops,false);
                this.setChanged();
            }
'''))
    r.patch("tile/TileEntityPhantomPlacer",
        ("if (StackUtil.canAddAll(this.inv, drops, false)) {",'''if (StackUtil.canAddAll(this.inv,drops,false)&&WorldUtil.fireFakeHarvestEventsForDropChance(this,drops,this.level,this.boundPosition)>0&&
                        this.level.getBlockState(this.boundPosition).getBlock()==blockToBreak) {'''))
    r.patch("tile/TileEntityDropper",
        ("""            WorldUtil.dropItemAtSide(WorldUtil.getDirectionByPistonRotation(state), this.level, this.worldPosition, drop);
            this.removeFromInventory(true);""","""            if(WorldUtil.dropItemAtSide(WorldUtil.getDirectionByPistonRotation(state),this.level,this.worldPosition,drop))
                this.removeFromInventory(true);"""))
    r.patch("tile/TileEntityFluidCollector",
        ("BlockState stateToBreak = this.level.getBlockState(coordsBlock);","if(!(level instanceof ServerWorld)||!level.hasChunkAt(coordsBlock))return;\n        BlockState stateToBreak=level.getBlockState(coordsBlock);"),
        ("                    this.tank.fillInternal(new FluidStack(((FlowingFluidBlock) blockToBreak).getFluid(), FluidAttributes.BUCKET_VOLUME), IFluidHandler.FluidAction.EXECUTE);\n                    this.level.setBlockAndUpdate(coordsBlock, Blocks.AIR.defaultBlockState());",
        """                    if(level.setBlockAndUpdate(coordsBlock,Blocks.AIR.defaultBlockState())){
                        tank.fillInternal(new FluidStack(((FlowingFluidBlock)blockToBreak).getFluid(),FluidAttributes.BUCKET_VOLUME),IFluidHandler.FluidAction.EXECUTE);
                        setChanged();
                    }"""),
        ("this.isPlacer && blockToBreak.defaultBlockState().getMaterial().isReplaceable()", "isPlacer&&stateToBreak.getMaterial().isReplaceable()&&stateToBreak.getFluidState().isEmpty()"),
        ("if (fluid != null) {","if(fluid!=null&&fluid!=Blocks.AIR&&fluid.defaultBlockState().getFluidState().isSource()){"),
        ("                        this.tank.drainInternal(FluidAttributes.BUCKET_VOLUME, IFluidHandler.FluidAction.EXECUTE);",""),
        ("                            this.level.setBlock(offsetPos, fluid.defaultBlockState(), 3);\n                        }",
        """                            if(!this.level.setBlock(offsetPos,fluid.defaultBlockState(),3))return;
                        }
                        tank.drainInternal(FluidAttributes.BUCKET_VOLUME,IFluidHandler.FluidAction.EXECUTE);
                        setChanged();"""),
        ("        public int fill(FluidStack resource, FluidAction action) {","""        protected void onContentsChanged(){
            TileEntityFluidCollector.this.setChanged();
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {"""))

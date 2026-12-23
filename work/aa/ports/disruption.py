"""原子再构机的唱片模式、旧版透镜耗能与交互。"""
def install(r):
    r.patch("../api/ActuallyAdditionsAPI",
        ("    public static final Lens lensDisenchanting = new LensDisenchanting();",'''    public static final Lens lensDisenchanting = new LensDisenchanting();
    public static final Lens lensDisruption = new de.ellpeck.actuallyadditions.mod.jurassic.Disruption();'''))
    r.patch("tile/TileEntityAtomicReconstructor",
        ("return ActuallyAdditionsAPI.lensDefaultConversion;","return counter>=500?ActuallyAdditionsAPI.lensDisruption:ActuallyAdditionsAPI.lensDefaultConversion;"))
    r.patch("blocks/BlockAtomicReconstructor",
        ("                    if (item instanceof ILensItem && reconstructor.inv.getStackInSlot(0).isEmpty()) {",'''                    if(item==net.minecraft.item.Items.MUSIC_DISC_11){
                        if(reconstructor.counter<500){
                            reconstructor.counter++;
                            reconstructor.setChanged();
                            if(reconstructor.counter==500)reconstructor.sendUpdate();
                        }
                        return ActionResultType.CONSUME;
                    }
                    if (item instanceof ILensItem && reconstructor.inv.getStackInSlot(0).isEmpty()) {'''),
        ("                        reconstructor.inv.setStackInSlot(0, toPut);",'''                        reconstructor.inv.setStackInSlot(0, toPut);
                        reconstructor.setChanged();
                        reconstructor.sendUpdate();'''),
        ("                        reconstructor.inv.setStackInSlot(0, ItemStack.EMPTY);",'''                        reconstructor.inv.setStackInSlot(0, ItemStack.EMPTY);
                        reconstructor.setChanged();
                        reconstructor.sendUpdate();'''))
    # 原版 Block.func_149738_a 返回 10，先记录通电状态，后由计划刻触发，避免邻居变化时重入。
    r.patch("blocks/base/BlockContainerBase",('''                        // TODO: [port] eval what this does? :D
                        //                        world.scheduleUpdate(pos, this, this.tickRate(world));
                        // Who knows -Flanks
                        base.activateOnPulse();''','''                        if(base.isRedstoneToggle())world.getBlockTicks().scheduleTick(pos,this,10);
                        else base.activateOnPulse();'''))
    # r59 普通致死射线逐格消耗，开发分支新加的击杀透镜仍按生物计费。
    r.patch("items/lens/LensDeath",
        ("        for (LivingEntity entity : entities) {",'''        if(!(this instanceof LensKiller)){
            if(tile.getEnergy()>=150){
                tile.extractEnergy(150);
                for(LivingEntity entity:entities)onAttacked(entity,tile);
            }
            return !hitState.isAir(tile.getWorldObject(),hitBlock);
        }
        for (LivingEntity entity : entities) {'''))
    # 原配置已开启爆破透镜，原版爆炸破坏方块并触发 Forge 的取消与保护事件。
    r.patch("items/lens/LensDetonation",
        ("10F, true, Explosion.Mode.NONE); // TODO: [port][test] make sure this is the right explosion mode","10F, true, Explosion.Mode.DESTROY);"))

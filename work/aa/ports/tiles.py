"""把仍使用旧 newBlockEntity 方法的机器接回 Forge 1.16 方块实体工厂。"""
def install(r):
    for suffix in ("BioReactor","Energizer","Feeder","FireworkBox","HeatCollector","ItemInterfaceHopping",
                   "LavaFactoryController","LeafGenerator","LongRangeBreaker","Phantom","PhantomBooster",
                   "PlayerInterface","RangedCollector","VerticalDigger","XPSolidifier"):
        path="blocks/Block"+suffix
        r.patch(path,('''    //@Override
    public TileEntity newBlockEntity(IBlockReader''','''    @Override
    public boolean hasTileEntity(net.minecraft.block.BlockState state) {return true;}

    @Override
    public TileEntity createTileEntity(net.minecraft.block.BlockState state,IBlockReader'''))
    r.patch("blocks/ActuallyBlocks",('''AABlockReg<BlockEnergizer, AABlockItem, TileEntityEnergizer> ENERVATOR = new AABlockReg<>("enervator", () -> new BlockEnergizer(false),
        (b) -> new AABlockItem(b, defaultBlockItemProperties), TileEntityEnergizer::new)''','''AABlockReg<BlockEnergizer, AABlockItem, TileEntityEnervator> ENERVATOR = new AABlockReg<>("enervator", () -> new BlockEnergizer(false),
        (b) -> new AABlockItem(b, defaultBlockItemProperties), TileEntityEnervator::new)'''))

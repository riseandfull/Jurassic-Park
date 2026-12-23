"""使物品接口、漏斗接口和液体中继按实际接收量工作。"""
def install(r):
    def part(name,start,stop):
        text=(r.src/"main/java/de/ellpeck/actuallyadditions/mod"/(name+".java")).read_text("utf8")
        i=text.index(start)
        return text[i:text.index(stop,i)]
    r.patch("tile/TileEntityItemInterface",
        ("private int lastNetworkChangeAmount = -1;",'''private int lastNetworkChangeAmount=-1;
    private Network lastNetwork;
    private boolean indexing;
    private long refreshAfter;
    private long checkedAt=Long.MIN_VALUE;'''),
        ("private void queryAndSaveData() {",'''private void queryAndSaveData(){
        if(indexing)return;
        indexing=true;
        try{refreshHandlers();}finally{indexing=false;}
    }
    private void refreshHandlers(){'''),
        ("private int getSlotCount() {",'''private int getSlotCount(){
        if(indexing)return 0;
        if(level!=null&&lastNetwork!=null&&checkedAt!=level.getGameTime()){
            checkedAt=level.getGameTime();
            for(GenericItemHandlerInfo info:genericInfos){
                if(!info.isLoaded()||!info.targetsLoaded()){lastNetwork=null;break;}
            }
        }'''),
        ("private IItemHandlerInfo getSwitchedIndexHandler(int i) {",'''private IItemHandlerInfo getSwitchedIndexHandler(int i) {
        if(indexing)return null;'''),
        ("if (this.connectedRelay != null) {","if (!isRemoved()&&this.connectedRelay!=null&&!connectedRelay.isRemoved()&&connectedRelay.getLevel()==level) {"),
        ("if (this.lastNetworkChangeAmount != network.changeAmount) {",'''if(lastNetwork!=network||lastNetworkChangeAmount!=network.changeAmount||level.getGameTime()>=refreshAfter){
                    lastNetwork=network;
                    refreshAfter=level.getGameTime()+20;'''),
        ("int queried = 0;\n                                    for (int i = 0; i < cap.getSlots(); i++) {",'''int queried = 0,slots=cap.getSlots();
                                    for (int i = 0; i < slots; i++) {'''),
        ("this.itemHandlerInfos.put(queried, new IItemHandlerInfo(cap, i, info.relayInQuestion));",
         "this.itemHandlerInfos.put(itemHandlerInfos.size(),new IItemHandlerInfo(cap,i,info.relayInQuestion,normalHandler,info.targets.get(handler)));"),
        ("this.lastNetworkChangeAmount = -1;", "this.lastNetworkChangeAmount=-1;lastNetwork=null;"),
        ("private void clearInfos() {","private void clearInfos(){\n        slotCount=0;"),
        ("return this.itemHandlerInfos.get(i);",'''IItemHandlerInfo info=i<0||i>=slotCount?null:itemHandlerInfos.get(i);
        if(info!=null&&!info.isLoaded()){lastNetwork=null;return null;}
        return info;'''),
        ("this.connectedRelay = tileFound;", "if(connectedRelay!=tileFound)lastNetwork=null;\n        this.connectedRelay=tileFound;"),
        ("if (!ItemStack.isSame(remain, stack) && !simulate) {","if(remain.getCount()!=stack.getCount()&&!simulate){"),
        ("public boolean isItemValid(int slot, @Nonnull ItemStack stack) {\n                return true;",
        """public boolean isItemValid(int slot,@Nonnull ItemStack stack){
                IItemHandlerInfo info=getSwitchedIndexHandler(slot);
                return info!=null&&info.isLoaded()&&isWhitelisted(info,stack,false)&&info.handler.isItemValid(info.switchedIndex,stack);"""),
        ("public IItemHandlerInfo(IItemHandler handler, int switchedIndex, TileEntityLaserRelayItem relayInQuestion) {\n            super(relayInQuestion);",'''private final LazyOptional<IItemHandler> view;
        private final TileEntity owner;
        @Override public boolean isLoaded(){
            return super.isLoaded()&&GenericItemHandlerInfo.live(owner)&&view.isPresent()&&switchedIndex>=0&&switchedIndex<handler.getSlots();
        }
        public IItemHandlerInfo(IItemHandler handler,int switchedIndex,TileEntityLaserRelayItem relayInQuestion,LazyOptional<IItemHandler> view,TileEntity owner){
            super(relayInQuestion);
            this.owner=owner;
            this.view=view;'''),
        ("public final List<SlotlessableItemHandlerWrapper> handlers = new ArrayList<>();",'''public final List<SlotlessableItemHandlerWrapper> handlers = new ArrayList<>();
        final Map<SlotlessableItemHandlerWrapper,TileEntity> targets=new IdentityHashMap<>();
        static boolean live(TileEntity owner){
            return owner!=null&&!owner.isRemoved()&&owner.hasLevel()&&owner.getLevel().hasChunkAt(owner.getBlockPos())
                &&owner.getLevel().getBlockEntity(owner.getBlockPos())==owner;
        }
        boolean targetsLoaded(){
            for(SlotlessableItemHandlerWrapper h:handlers)
                if(!live(targets.get(h))||!h.getNormalHandler().isPresent())return false;
            return true;
        }'''),
        ("return this.relayInQuestion.hasLevel() &&", "return !relayInQuestion.isRemoved()&&this.relayInQuestion.hasLevel() &&"),
        ("return 0;\n            } else if (thisPrio > otherPrio)", "return relayInQuestion.getBlockPos().compareTo(other.relayInQuestion.getBlockPos());\n            } else if (thisPrio > otherPrio)"))
    r.patch("tile/TileEntityLaserRelayItem",
        ("Object slotlessHandler = null;","if(!itemHandler.isPresent())continue;\n                    Object slotlessHandler = null;"),
        ("if (!handler.equals(oldHandler)) {","if(oldHandler==null||handler.getNormalHandler()!=oldHandler.getNormalHandler()){"),
        (part("tile/TileEntityLaserRelayItem","        //Keeps track of all the Laser Relays and Item Handlers","    @Override\n    public void writeSyncableNBT"),'''        // 同一容器贴多个中继器时先选优先级，再去重。不能让低优先级路径绕过高级过滤。
        Set<BlockPos> scanned=new HashSet<>();
        List<GenericItemHandlerInfo> relays=new ArrayList<>();
        for(IConnectionPair pair:network.connections)for(BlockPos pos:pair.getPositions()){
            if(pos==null||!scanned.add(pos)||!level.hasChunkAt(pos))continue;
            TileEntity tile=level.getBlockEntity(pos);
            if(tile instanceof TileEntityLaserRelayItem&&!tile.isRemoved())
                relays.add(new GenericItemHandlerInfo((TileEntityLaserRelayItem)tile));
        }
        Collections.sort(relays);
        Set<BlockPos> covered=new HashSet<>();
        Set<IItemHandler> inventories=Collections.newSetFromMap(new IdentityHashMap<>());
        for(GenericItemHandlerInfo info:relays){
            Map<BlockPos,Direction> around=new TreeMap<>();
            for(Direction side:Direction.values())around.put(info.relayInQuestion.getBlockPos().relative(side),side);
            for(Map.Entry<BlockPos,Direction> endpoint:around.entrySet()){
                BlockPos pos=endpoint.getKey();
                if(covered.contains(pos)||!level.hasChunkAt(pos))continue;
                TileEntity owner=level.getBlockEntity(pos);
                if(owner==null||owner.isRemoved()||owner instanceof TileEntityItemInterface||owner instanceof TileEntityLaserRelay)continue;
                LazyOptional<IItemHandler> view=owner.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY,endpoint.getValue().getOpposite());
                IItemHandler inv=view.orElse(null);
                if(inv==null||!inventories.add(inv))continue;
                covered.add(pos);
                SlotlessableItemHandlerWrapper wrapper=new SlotlessableItemHandlerWrapper(view,null);
                info.handlers.add(wrapper);
                info.targets.put(wrapper,owner);
            }
            if(!info.handlers.isEmpty())storeList.add(info);
        }
    }

'''))
    r.patch("tile/TileEntityItemInterfaceHopping",
        ("Direction facing = state.getValue(BlockStateProperties.FACING);","Direction facing=state.hasProperty(BlockStateProperties.FACING)?state.getValue(BlockStateProperties.FACING):Direction.DOWN;"),
        ("this.handlerToPullFrom = new SlotlessableItemHandlerWrapper(normal, slotless);","if(normal.isPresent())this.handlerToPullFrom=new SlotlessableItemHandlerWrapper(normal,slotless);"),
        ("this.handlerToPushTo = new SlotlessableItemHandlerWrapper(normal, slotless);","if(normal.isPresent())this.handlerToPushTo=new SlotlessableItemHandlerWrapper(normal,slotless);"),
        ("this.level.getLevelData().getGameTime() % 10 == 0", "!isRedstonePowered&&ticksElapsed%10==0"),
        ("this.level.getLevelData().getGameTime() % 20 == 0", "ticksElapsed%20==0"))
    r.patch("util/WorldUtil",
        (part("util/WorldUtil","        ItemStack theoreticalExtract = extractItem(","    public static ItemStack extractItem("),'''        if(extractWrapper==null||insertWrapper==null||maxExtract<=0)return false;
        net.minecraftforge.items.IItemHandler src=extractWrapper.getNormalHandler().orElse(null);
        net.minecraftforge.items.IItemHandler dst=insertWrapper.getNormalHandler().orElse(null);
        if(src==null||dst==null||src==dst)return false;
        for(int s=Math.max(0,extractSlotStart);s<Math.min(src.getSlots(),extractSlotEnd);s++){
            ItemStack sample=src.extractItem(s,maxExtract,true);
            if(sample.isEmpty()||(filter!=null&&!filter.check(sample)))continue;
            ItemStack rest=StackUtil.insertItem(insertWrapper,sample,true,insertSlotStart,insertSlotEnd);
            int amount=sample.getCount()-rest.getCount();
            if(amount<=0)continue;
            ItemStack removed=src.extractItem(s,amount,false);
            if(removed.isEmpty())continue;
            int count=removed.getCount();
            ItemStack left=StackUtil.insertItem(insertWrapper,removed,false,insertSlotStart,insertSlotEnd);
            if(!left.isEmpty()){
                ItemStack returned=src.insertItem(s,left,false);
                if(!returned.isEmpty())net.minecraftforge.items.ItemHandlerHelper.insertItemStacked(src,returned,false);
            }
            return left.getCount()<count;
        }
        return false;
    }

'''),
        (part("util/WorldUtil","        ItemStack extracted = ItemStack.EMPTY;","    public static void doEnergyInteraction("),'''        if(extractWrapper==null||maxExtract<=0)return ItemStack.EMPTY;
        net.minecraftforge.items.IItemHandler inv=extractWrapper.getNormalHandler().orElse(null);
        if(inv!=null)for(int i=Math.max(0,slotStart);i<Math.min(slotEnd,inv.getSlots());i++){
            if(filter!=null&&!filter.check(inv.getStackInSlot(i)))continue;
            ItemStack result=inv.extractItem(i,maxExtract,simulate);
            if(!result.isEmpty())return result;
        }
        return ItemStack.EMPTY;
    }

'''))
    r.patch("util/StackUtil",("remain = e.insertItem(i, remain, simulate);","remain=e.insertItem(i,remain,simulate);\n                if(remain.isEmpty())break;"))
    r.patch("tile/TileEntityLaserRelayFluids",
        ("new IFluidHandler[6]","new IFluidHandler[7]"),
        ("Direction facing = Direction.values()[i];","Direction facing = i==6?null:Direction.values()[i];"),
        ("this.fluidHandlers[facing == null\n            ? 0","this.fluidHandlers[facing == null\n            ? 6"),
        ("private Mode mode = Mode.BOTH;", "private Mode mode=Mode.BOTH;\n    private boolean transmitting;"),
        ("public int getTanks() {\n                    return 0;", "public int getTanks(){\n                    return 1;"),
        ("public int getTankCapacity(int tank) {\n                    return 0;", "public int getTankCapacity(int tank){\n                    return tank==0?Integer.MAX_VALUE:0;"),
        ("public boolean isFluidValid(int tank, @Nonnull FluidStack stack) {\n                    return false;","public boolean isFluidValid(int tank,@Nonnull FluidStack stack){\n                    return tank==0&&!stack.isEmpty()&&mode!=Mode.OUTPUT_ONLY;"),
        ("if (stack != null && this.mode != Mode.OUTPUT_ONLY) {","if(!isRemoved()&&!transmitting&&level!=null&&!level.isClientSide&&stack!=null&&!stack.isEmpty()&&this.mode!=Mode.OUTPUT_ONLY){"),
        ("transmitted = this.transferFluidToReceiverInNeed(from, network, stack, action);",
        "transmitting=true;\n                try{transmitted=transferFluidToReceiverInNeed(from,network,stack,action);}finally{transmitting=false;}"),
        (part("tile/TileEntityLaserRelayFluids","        int transmitted = 0;\n        //Keeps track","    @Override\n    @OnlyIn(Dist.CLIENT)"),'''        // 先试填充，再从容量较小的接收端开始均分剩余量。模拟操作不改变任一目标。
        java.util.Map<BlockPos,IFluidHandler> targets=new java.util.TreeMap<>();
        Set<BlockPos> relays=new HashSet<>();
        BlockPos source=from==null?null:worldPosition.relative(from);
        for(IConnectionPair pair:network.connections)for(BlockPos pos:pair.getPositions()){
            if(pos==null||!relays.add(pos)||!level.hasChunkAt(pos))continue;
            TileEntity found=level.getBlockEntity(pos);
            if(!(found instanceof TileEntityLaserRelayFluids)||found.isRemoved())continue;
            TileEntityLaserRelayFluids relay=(TileEntityLaserRelayFluids)found;
            if(relay.mode==Mode.INPUT_ONLY)continue;
            for(Map.Entry<Direction,TileEntity> entry:relay.handlersAround.entrySet()){
                TileEntity tile=entry.getValue();
                if(tile==null||tile.isRemoved()||tile.getLevel()!=level||!level.hasChunkAt(tile.getBlockPos())
                    ||tile.getBlockPos().equals(source)||level.getBlockEntity(tile.getBlockPos())!=tile)continue;
                IFluidHandler h=tile.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY,entry.getKey().getOpposite()).orElse(null);
                if(h!=null)targets.putIfAbsent(tile.getBlockPos(),h);
            }
        }
        java.util.Map<IFluidHandler,Integer> capacities=new java.util.LinkedHashMap<>();
        for(IFluidHandler h:targets.values()){
            int room=h.fill(stack.copy(),IFluidHandler.FluidAction.SIMULATE);
            if(room>0)capacities.putIfAbsent(h,room);
        }
        java.util.List<IFluidHandler> ordered=new java.util.ArrayList<>(capacities.keySet());
        ordered.sort(java.util.Comparator.comparingInt(capacities::get));
        int left=stack.getAmount(),count=ordered.size();
        for(IFluidHandler h:ordered){
            if(left==0)break;
            int share=Math.min(capacities.get(h),1+(left-1)/count--);
            FluidStack offer=stack.copy();offer.setAmount(share);
            left-=Math.max(0,Math.min(share,h.fill(offer,action)));
        }
        return stack.getAmount()-left;
    }

'''))

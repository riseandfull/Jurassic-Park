"""激光扳手、范围升级、网络边和能量传输。"""
def install(r):
    r.patch("network/PacketHandler",("DATA_HANDLERS.add(de.ellpeck.actuallyadditions.mod.jurassic.Ribbons.OPEN);",
        """DATA_HANDLERS.add(de.ellpeck.actuallyadditions.mod.jurassic.Ribbons.OPEN);
        DATA_HANDLERS.add(de.ellpeck.actuallyadditions.mod.jurassic.WrenchDisplay.DISPLAY);"""))
    r.patch("blocks/render/RenderLaserRelay",
        ("boolean hasGoggles = ItemEngineerGoggles.isWearing(player);","if(player==null)return;\n        boolean hasGoggles = ItemEngineerGoggles.isWearing(player);"),
        ("ConcurrentSet<IConnectionPair> connections = tile.getConnections();","if(!de.ellpeck.actuallyadditions.mod.jurassic.WrenchDisplay.visible(player))return;\n        ConcurrentSet<IConnectionPair> connections = tile.getConnections();"),
        ("TileEntity secondTile = tile.getLevel().getBlockEntity(second);","if(!tile.getLevel().hasChunkAt(second))continue;\n                    TileEntity secondTile = tile.getLevel().getBlockEntity(second);"))
    r.patch("blocks/BlockLaserRelay",
        ("return ActionResultType.PASS;\n                } else if (stack.getItem() instanceof ItemLaserRelayUpgrade)", "return ActionResultType.SUCCESS;\n                } else if (stack.getItem() instanceof ItemLaserRelayUpgrade)"),
        ("return ActionResultType.PASS;\n                    }\n\n                }", "return ActionResultType.SUCCESS;\n                    }\n\n                }"),
        ("return ActionResultType.PASS;\n                }\n            }\n\n            if (relay instanceof", "return ActionResultType.SUCCESS;\n                }\n            }\n\n            if (relay instanceof"),
        ("TileEntity tile = world.getBlockEntity(relayPos);","if(!world.hasChunkAt(relayPos))return;\n                TileEntity tile = world.getBlockEntity(relayPos);"),
        ("if (stack.getItem() instanceof ItemLaserWrench) {\n                    return ActionResultType.FAIL;", "if (stack.getItem() instanceof ItemLaserWrench) {\n                    return ActionResultType.PASS;"),
        ('''                            if (!player.isCreative()) {
                                player.setItemInHand(hand, StackUtil.shrink(stack, 1));
                            }

                            ItemStack set = stack.copy();
                            set.setCount(1);
                            relay.inv.setStackInSlot(0, set);''','''                            ItemStack set = stack.copy();
                            set.setCount(1);
                            if (!player.isCreative())stack.shrink(1);
                            relay.inv.setStackInSlot(0,set);
                            relay.setChanged();relay.sendUpdate();'''),
        ("relay.inv.setStackInSlot(0, ItemStack.EMPTY);","relay.inv.setStackInSlot(0, ItemStack.EMPTY);\n                        relay.setChanged();relay.sendUpdate();"),
        ("if (state != newState) {","if (!state.is(newState.getBlock())) {"))
    r.patch("items/ItemLaserWrench",
        ("super(ActuallyItems.defaultNonStacking());","super(ActuallyItems.defaultNonStacking().rarity(net.minecraft.item.Rarity.EPIC));"),
        ("return net.minecraft.util.ActionResult.pass(held);",'''if(player.isShiftKeyDown()){
            if(!world.isClientSide)de.ellpeck.actuallyadditions.mod.jurassic.WrenchDisplay.cycle(player);
            return net.minecraft.util.ActionResult.sidedSuccess(held,world.isClientSide);
        }
        return net.minecraft.util.ActionResult.pass(held);'''),
        ("BlockPos coords = ItemPhantomConnector.getStoredPosition(stack);","de.ellpeck.actuallyadditions.mod.jurassic.WrenchDisplay.hint(list);\n        BlockPos coords = ItemPhantomConnector.getStoredPosition(stack);"),
        ("ItemStack stack = player.getItemInHand(context.getHand());","if(player==null)return ActionResultType.PASS;\n        ItemStack stack = context.getItemInHand();"),
        ("TileEntity savedTile = world.getBlockEntity(savedPos);","TileEntity savedTile = ItemPhantomConnector.getStoredWorld(stack)==world.dimension()&&world.hasChunkAt(savedPos)?world.getBlockEntity(savedPos):null;"))
    r.patch("misc/apiimpl/ConnectionPair",
        ('''        if (obj instanceof ConnectionPair) {
            ConnectionPair pair = (ConnectionPair) obj;
            for (int i = 0; i < this.positions.length; i++) {
                if (this.positions[i] == pair.positions[i] || this.positions[i] != null && this.positions[i].equals(pair.positions[i])) {
                    return true;
                }
            }
        }
        return super.equals(obj);''','''        if(this==obj)return true;
        if(!(obj instanceof ConnectionPair)||positions[0]==null||positions[1]==null)return false;
        ConnectionPair other=(ConnectionPair)obj;
        return type==other.type&&other.contains(positions[0])&&other.contains(positions[1]);
    }

    @Override public int hashCode(){
        return java.util.Objects.hashCode(positions[0])^java.util.Objects.hashCode(positions[1]);'''))
    r.patch("tile/TileEntityLaserRelay",
        ('this.connections.add(pair);\n                    pair.readFromNBT(list.getCompound(i));','pair.readFromNBT(list.getCompound(i));\n                    this.connections.add(pair);'))
    r.patch("misc/apiimpl/LaserRelayConnectionHandler",
        ('''            if (removeIfConnected) {
                this.removeConnection(world, firstRelay, secondRelay);
                return true;
            }''','''            if (removeIfConnected) {
                for(IConnectionPair link:firstNetwork.connections)if(link.contains(firstRelay)&&link.contains(secondRelay)){
                    this.removeConnection(world,firstRelay,secondRelay);return true;
                }
                return false;
            }'''))
    source=(r.src/"main/java/de/ellpeck/actuallyadditions/mod/tile/TileEntityLaserRelayEnergy.java").read_text("utf8")
    old=source[source.index("        int transmitted = 0;\n        //Keeps track"):source.index("    private int calcDeduction")]
    r.patch("tile/TileEntityLaserRelayEnergy",
        ("private Mode mode = Mode.BOTH;", "private Mode mode = Mode.BOTH;\n    private boolean transmitting;"),
        ("new IEnergyStorage[6]","new IEnergyStorage[7]"),
        ("Direction facing = Direction.values()[i];","Direction facing = i==6?null:Direction.values()[i];"),
        ("this.energyStorages[facing == null\n            ? 0","this.energyStorages[facing == null\n            ? 6"),
        ("public boolean canReceive() {\n                    return true;", "public boolean canReceive() {\n                    return !isRemoved()&&mode!=Mode.OUTPUT_ONLY;"),
        ("if (maxTransmit > 0 && this.mode != Mode.OUTPUT_ONLY) {", "if (!isRemoved()&&!transmitting&&level!=null&&!level.isClientSide&&maxTransmit>0&&this.mode!=Mode.OUTPUT_ONLY) {"),
        ("transmitted = this.transferEnergyToReceiverInNeed(from, network, maxTransmit, simulate);",
         "transmitting=true;\n                try {transmitted=this.transferEnergyToReceiverInNeed(from,network,maxTransmit,simulate);}finally{transmitting=false;}"),
        ("MathHelper.ceil(theoreticalReceived * (highestLoss / 100))","(int)(theoreticalReceived * (highestLoss / 100D))"),
        (old,'''        // r59 按本次已送出的总量扣除额度。多台接收机不能各用一份完整额度。
        int limit=Math.min(maxTransfer,getEnergyCap()),sent=0;
        BlockPos source=from==null?null:worldPosition.relative(from);
        java.util.SortedSet<BlockPos> positions=new java.util.TreeSet<>();
        for(IConnectionPair pair:network.connections)for(BlockPos pos:pair.getPositions())if(pos!=null)positions.add(pos);
        Set<BlockPos> visited=new ObjectOpenHashSet<>();
        Set<IEnergyStorage> seen=java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        for(BlockPos pos:positions){
            if(!level.hasChunkAt(pos))continue;
            TileEntity found=level.getBlockEntity(pos);
            if(!(found instanceof TileEntityLaserRelayEnergy)||found.isRemoved())continue;
            TileEntityLaserRelayEnergy relay=(TileEntityLaserRelayEnergy)found;
            if(relay.mode==Mode.INPUT_ONLY)continue;
            int bound=Math.min(limit,relay.getEnergyCap());
            double loss=Math.max(getLossPercentage(),relay.getLossPercentage());
            for(Direction side:Direction.values()){
                int available=bound-sent;
                if(available<=0)break;
                TileEntity target=relay.receiversAround.get(side);
                if(target==null||target.isRemoved()||target.getLevel()!=level)continue;
                BlockPos at=target.getBlockPos();
                // 同一机器可能贴着两个中继器。排除整个输入位置，不能从另一侧送回自身。
                if(at.equals(source)||visited.contains(at)||!level.hasChunkAt(at)||level.getBlockEntity(at)!=target)continue;
                IEnergyStorage cap=target.getCapability(CapabilityEnergy.ENERGY,side.getOpposite()).orElse(null);
                if(cap==null||!cap.canReceive()||seen.contains(cap))continue;
                int room=Math.min(available,cap.receiveEnergy(available,true));
                if(room<=0)continue;
                int deduction=calcDeduction(room,loss),offer=room-deduction;
                if(offer<=0)continue;
                int accepted=Math.min(offer,cap.receiveEnergy(offer,simulate));
                if(accepted<=0)continue;
                visited.add(at);seen.add(cap);
                sent+=accepted+(int)((long)deduction*accepted/offer);
                if(sent>=limit)return sent;
            }
        }
        return sent;
    }

'''))
    for kind in ("Energy","Fluids"):
        r.patch("tile/TileEntityLaserRelay"+kind,
            ("this.mode = Mode.valueOf(modeStrg);","try{this.mode=Mode.valueOf(modeStrg);}catch(IllegalArgumentException unknown){this.mode=Mode.BOTH;}"))

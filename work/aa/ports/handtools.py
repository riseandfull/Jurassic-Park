"""随身工作台与吹叶机的旧式交互。"""

def install(r):
    # 客户端无位置时可以创建占位菜单。服务端需要上下文，原版才会计算配方和回收格子。
    r.patch("items/ItemCrafterOnAStick",
        ("super(ActuallyItems.defaultNonStacking());","super(ActuallyItems.defaultNonStacking().rarity(net.minecraft.item.Rarity.EPIC));"),
        ("new WorkbenchContainer(windowId, playerInventory)",'''new WorkbenchContainer(windowId,playerInventory,net.minecraft.util.IWorldPosCallable.create(world,player.blockPosition())){
                @Override public boolean stillValid(PlayerEntity viewer){
                    return viewer==player&&viewer.isAlive()&&viewer.level==world;
                }
            }'''))
    filling(r)
    original=(r.src/"main/java/de/ellpeck/actuallyadditions/mod/items/ItemLeafBlower.java").read_text("utf8")
    start=original.index("                    Block block = world.getBlockState(pos).getBlock();")
    end=original.index("    @Override\n    public boolean update(",start)
    r.patch("items/ItemLeafBlower",
        ("        super(ActuallyItems.defaultProps().stacksTo(1));","        super(ActuallyItems.defaultProps().stacksTo(1).rarity(isAdvanced?net.minecraft.item.Rarity.EPIC:net.minecraft.item.Rarity.RARE));"),
        (", count, stack);",", count, stack,player instanceof PlayerEntity?(PlayerEntity)player:null);"),
        ("int time, ItemStack stack) {","int time, ItemStack stack,PlayerEntity actor) {"),
        ("this.breakStuff(world, x, y, z);","this.breakStuff(world,x,y,z,actor);"),
        ("SoundCategory.PLAYERS, 0.2F","SoundCategory.PLAYERS, 0.3F"),
        ("elapsedTicks, stack);","elapsedTicks,stack,null);"),
        ("        ArrayList<BlockPos> breakPositions",'''        return breakStuff(world,x,y,z,null);
    }

    private boolean breakStuff(World world,int x,int y,int z,PlayerEntity actor){
        if(world.isClientSide||actor!=null&&(actor.isSpectator()||!actor.abilities.mayBuild))return false;
        ArrayList<BlockPos> breakPositions'''),
        (original[start:end],'''                    if(!world.hasChunkAt(pos))continue;
                    BlockState state=world.getBlockState(pos);
                    // r59 只处理草本植物。高级版可额外清除树叶，不能误伤其他可剪切的方块。
                    if(!(state.getBlock() instanceof BushBlock)&&!(isAdvanced&&state.is(net.minecraft.tags.BlockTags.LEAVES)))continue;
                    if(state.getDestroySpeed(world,pos)<0||state.hasTileEntity()||actor!=null&&!world.mayInteract(actor,pos))continue;
                    breakPositions.add(pos);
                }
            }
        }
        if(breakPositions.isEmpty())return false;
        BlockPos target=breakPositions.get(world.random.nextInt(breakPositions.size()));
        if(actor instanceof net.minecraft.entity.player.ServerPlayerEntity&&world instanceof net.minecraft.world.server.ServerWorld){
            net.minecraft.entity.player.ServerPlayerEntity player=(net.minecraft.entity.player.ServerPlayerEntity)actor;
            BlockState state=world.getBlockState(target);
            if(net.minecraftforge.common.ForgeHooks.onBlockBreakEvent(world,player.gameMode.getGameModeForPlayer(),player,target)<0
                ||state!=world.getBlockState(target))return false;
        }
        // 只调用一次原版破坏，保留含水方块里的流体，避免重复特效和掉落。
        return world.destroyBlock(target,true,actor);
    }

'''))

def filling(r):
    source=(r.src/"main/java/de/ellpeck/actuallyadditions/mod/items/ItemFillingWand.java").read_text("utf8")
    begin=source.index("    private static boolean removeFittingItem(")
    end=source.index("    @OnlyIn(Dist.CLIENT)",begin)
    r.patch("items/ItemFillingWand",(source[begin:end],'''    private static Optional<BlockState> loadData(ItemStack stack){
        if(!stack.hasTag()||!stack.getTag().contains("state",10))return Optional.empty();
        BlockState state=NBTUtil.readBlockState(stack.getTag().getCompound("state"));
        return state.getBlock().asItem() instanceof net.minecraft.item.BlockItem?Optional.of(state):Optional.empty();
    }
    private static void end(ItemStack stack){
        if(stack.hasTag())ItemPhantomConnector.clearStorage(stack,"FirstX","FirstY","FirstZ","FirstWorld",
            "SecondX","SecondY","SecondZ","CurrX","CurrY","CurrZ");
    }
    private static boolean sameWorld(CompoundNBT data,World world){
        return data.contains("FirstX")&&data.getString("FirstWorld").equals(world.dimension().location().toString());
    }
    private static BlockPos readPosition(CompoundNBT data,String prefix){
        return new BlockPos(data.getInt(prefix+"X"),data.getInt(prefix+"Y"),data.getInt(prefix+"Z"));
    }
    private static void savePosition(CompoundNBT data,String prefix,BlockPos pos){
        data.putInt(prefix+"X",pos.getX());
        data.putInt(prefix+"Y",pos.getY());
        data.putInt(prefix+"Z",pos.getZ());
    }

    @Override public ActionResultType useOn(ItemUseContext context){
        PlayerEntity player=context.getPlayer();
        if(player==null||player.isSpectator())return ActionResultType.PASS;
        World world=context.getLevel();
        ItemStack wand=context.getItemInHand();
        BlockPos pos=context.getClickedPos();
        if(player.isShiftKeyDown()){
            BlockState sample=world.getBlockState(pos);
            if(!(sample.getBlock().asItem() instanceof net.minecraft.item.BlockItem))return ActionResultType.PASS;
            if(!world.isClientSide){
                end(wand);
                wand.getOrCreateTag().put("state",NBTUtil.writeBlockState(sample));
            }
            return ActionResultType.SUCCESS;
        }
        if(!player.abilities.mayBuild||!loadData(wand).isPresent()||player.isUsingItem())return ActionResultType.PASS;
        if(!world.isClientSide){
            end(wand);
            CompoundNBT data=wand.getOrCreateTag();
            savePosition(data,"First",pos);
            data.putString("FirstWorld",world.dimension().location().toString());
        }
        player.startUsingItem(context.getHand());
        return ActionResultType.SUCCESS;
    }

    @Override public void releaseUsing(ItemStack stack, World world, LivingEntity entity, int remaining){
        if(!world.isClientSide){
            boolean valid=false;
            CompoundNBT data=stack.getTag();
            if(entity instanceof PlayerEntity&&data!=null&&sameWorld(data,world)){
                RayTraceResult trace=WorldUtil.getNearestBlockWithDefaultReachDistance(world,(PlayerEntity)entity);
                // 射线落空也会返回 BlockRayTraceResult，必须再次检查命中类型。
                if(trace instanceof BlockRayTraceResult&&trace.getType()==RayTraceResult.Type.BLOCK){
                    savePosition(data,"Second",((BlockRayTraceResult)trace).getBlockPos());
                    valid=true;
                }
            }
            if(!valid)end(stack);
        }
        super.releaseUsing(stack,world,entity,remaining);
    }
    private static boolean place(World world,PlayerEntity player,BlockState sample,BlockPos pos){
        net.minecraft.item.Item material=sample.getBlock().asItem();
        ItemStack source=ItemStack.EMPTY;
        if(!player.isCreative()){
            for(int i=0;i<player.inventory.getContainerSize();i++){
                ItemStack candidate=player.inventory.getItem(i);
                if(!candidate.isEmpty()&&candidate.getItem()==material){source=candidate;break;}
            }
            if(source.isEmpty())return false;
        }
        ItemStack attempt=player.isCreative()?new ItemStack(material):source.copy();
        attempt.setCount(1);
        BlockRayTraceResult hit=new BlockRayTraceResult(net.minecraft.util.math.vector.Vector3d.atCenterOf(pos),
            net.minecraft.util.Direction.UP,pos,false);
        net.minecraft.item.BlockItemUseContext context=new net.minecraft.item.BlockItemUseContext(player,net.minecraft.util.Hand.MAIN_HAND,attempt,hit);
        if(!context.getClickedPos().equals(pos)||!context.canPlace()||!world.mayInteract(player,pos)
                ||!player.mayUseItemAt(pos,net.minecraft.util.Direction.UP,attempt))return false;
        // 交给普通方块物品处理朝向、占位、材料状态和 Forge 取消事件，不能复制样品的方块实体。
        if(!attempt.useOn(context).consumesAction()||world.getBlockState(pos).getBlock().asItem()!=material)return false;
        if(!player.isCreative()){
            source.shrink(1);
            player.inventory.setChanged();
        }
        return true;
    }

    @Override public void inventoryTick(ItemStack stack,World world,Entity entity,int slot,boolean selected){
        super.inventoryTick(stack,world,entity,slot,selected);
        if(world.isClientSide||!stack.hasTag()||!stack.getTag().contains("FirstX"))return;
        CompoundNBT data=stack.getTag();
        if(!selected||!(entity instanceof PlayerEntity)||!sameWorld(data,world)){end(stack);return;}
        if(!data.contains("SecondX"))return;
        PlayerEntity player=(PlayerEntity)entity;
        Optional<BlockState> sample=loadData(stack);
        int use=1500;
        if(!sample.isPresent()||player.isSpectator()||!player.abilities.mayBuild
                ||!player.isCreative()&&getEnergyStored(stack)<use){end(stack);return;}
        BlockPos first=readPosition(data,"First"),second=readPosition(data,"Second"),offset=readPosition(data,"Curr");
        int dx=offset.getX(),dy=offset.getY(),dz=offset.getZ();
        BlockPos pos=new BlockPos(Math.min(first.getX(),second.getX())+dx,Math.min(first.getY(),second.getY())+dy,
                                  Math.min(first.getZ(),second.getZ())+dz);
        if(!world.hasChunkAt(pos)||!world.getWorldBorder().isWithinBounds(pos)||pos.getY()<0||pos.getY()>=world.getMaxBuildHeight()){
            end(stack);return;
        }
        if(world.getBlockState(pos).getMaterial().isReplaceable()){
            if(!place(world,player,sample.get(),pos)){end(stack);return;}
            if(!player.isCreative())extractEnergyInternal(stack,use,false);
        }
        if(++dx>Math.abs(second.getX()-first.getX())){
            dx=0;
            if(++dy>Math.abs(second.getY()-first.getY())){
                dy=0;
                if(++dz>Math.abs(second.getZ()-first.getZ())){end(stack);return;}
            }
        }
        savePosition(data,"Curr",new BlockPos(dx,dy,dz));
    }

'''))

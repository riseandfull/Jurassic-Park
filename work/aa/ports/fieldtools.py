"""旧包中开启的水碗、传送法杖、充电物品和世界交互。"""
def install(r):
    def part(name,start,stop):
        src=(r.src/"main/java/de/ellpeck/actuallyadditions/mod"/(name+".java")).read_text("utf8")
        begin=src.index(start)
        return src[begin:src.index(stop,begin)]

    r.patch("util/WorldUtil",
        (part("util/WorldUtil","        float f = player.xRot;","    public static RayTraceResult getNearestBlockWithDefaultReachDistance"),'''        return player.pick(distance,1F,p1);
    }

'''),
        ('''        return new BlockRayTraceResult(Vector3d.ZERO, Direction.DOWN, BlockPos.ZERO, false); //TODO
        //return getMovingObjectPosWithReachDistance(world, player, player.getAttribute(PlayerEntity.REACH_DISTANCE).getAttributeValue(), stopOnLiquids, ignoreBlockWithoutBoundingBox, returnLastUncollidableBlock);''',
        '''        double reach=player.getAttributeValue(net.minecraftforge.common.ForgeMod.REACH_DISTANCE.get());
        return getMovingObjectPosWithReachDistance(world,player,reach,stopOnLiquids,ignoreBlockWithoutBoundingBox,returnLastUncollidableBlock);'''))

    # r59 的水碗移动时不会溢出，保留上游新增开关供手动启用。
    r.patch("config/CommonConfig",('.define("waterBowlSpilling", true);','.define("waterBowlSpilling", false);'))
    r.patch("items/ItemWaterBowl",
        ("//MinecraftForge.EVENT_BUS.register(this);","net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(this);"),
        (part("items/ItemWaterBowl","        if (event.getWorld() != null)","    @Override\n    public ActionResult<ItemStack> use"),'''        ItemStack empty=event.getItemStack();
        if(empty.getItem()!=Items.BOWL||!CommonConfig.Other.WATER_BOWL.get())return;
        World world=event.getWorld();
        PlayerEntity player=event.getPlayer();
        RayTraceResult hit=WorldUtil.getNearestBlockWithDefaultReachDistance(world,player,true,false,false);
        if(!(hit instanceof BlockRayTraceResult)||hit.getType()!=RayTraceResult.Type.BLOCK)return;
        BlockRayTraceResult trace=(BlockRayTraceResult)hit;
        BlockPos pos=trace.getBlockPos();
        BlockState water=world.getBlockState(pos);
        if(!water.is(Blocks.WATER)||!water.getFluidState().isSource()||!world.mayInteract(player,pos)||
            !player.mayUseItemAt(pos.relative(trace.getDirection()),trace.getDirection(),empty))return;
        if(ForgeEventFactory.onBucketUse(player,world,empty,trace)!=null)return;
        if(!world.isClientSide){
            if(!world.setBlock(pos,Blocks.AIR.defaultBlockState(),11))return;
            ItemStack filled=new ItemStack(this);
            empty.shrink(1);
            if(empty.isEmpty())player.setItemInHand(event.getHand(),filled);
            else if(!player.inventory.add(filled))player.drop(filled,false);
            world.playSound(null,pos,SoundEvents.BUCKET_FILL,SoundCategory.PLAYERS,1F,1F);
        }
        event.setCancellationResult(ActionResultType.SUCCESS);
        event.setCanceled(true);
    }

'''),
        ("if (!player.mayUseItemAt(pos1, blockTrace.getDirection(), stack))", "if (!world.mayInteract(player,pos1)||!player.mayUseItemAt(pos1, blockTrace.getDirection(), stack))"),
        ("} else if (player.inventory.offhand.get(slot) == old) {\n            player.inventory.offhand.set(slot, stack);","} else if (player.getOffhandItem() == old) {\n            player.setItemInHand(Hand.OFF_HAND,stack);"),
        ("boolean replaceable = state.getMaterial().isReplaceable();","boolean replaceable=material.isReplaceable();\n        if(!world.mayInteract(player,pos)||!replaceable||!state.getFluidState().isEmpty())return false;"),
        ("world.setBlock(pos, placeState, 3);","if(!world.isClientSide&&!world.setBlock(pos,placeState,3))return false;"))

    r.patch("items/ItemTeleportStaff",
        ("super(250000, 1000);","super(500000, 10000);"),
        ("if (!world.isClientSide) {","if (!world.isClientSide && player instanceof ServerPlayerEntity && !player.getCooldowns().isOnCooldown(this)) {"),
        (part("items/ItemTeleportStaff","                Vector3d location = ","                    world.playSound("),'''                Vector3d target=rayTraceResult.getLocation();
                net.minecraft.util.Direction side=((net.minecraft.util.math.BlockRayTraceResult)rayTraceResult).getDirection();
                double x=target.x+.5D*side.getStepX(),z=target.z+.5D*side.getStepZ();
                double y=target.y+(side==net.minecraft.util.Direction.DOWN?-2D:side==net.minecraft.util.Direction.UP?.5D:0D);
                int use=200+(int)(200D*target.distanceTo(player.position()));
                net.minecraft.util.math.BlockPos arrival=new net.minecraft.util.math.BlockPos(x,y,z);
                if(this.getEnergyStored(stack)>=use&&world.hasChunkAt(arrival)&&world.getWorldBorder().isWithinBounds(arrival)
                        &&y>=0&&y+player.getBbHeight()<world.getMaxBuildHeight()
                        &&world.noCollision(player,player.getBoundingBox().move(x-player.getX(),y-player.getY(),z-player.getZ()))){
                    player.removeVehicle();
                    ((ServerPlayerEntity)player).connection.teleport(x,y,z,player.yRot,player.xRot);
                    player.fallDistance=0F;
'''))
    r.patch("items/ActuallyItems",*[(f"new ItemBattery({cap}, {rate})",f"new ItemBattery({1000000*i}, {5000*i})")
            for i,(cap,rate) in enumerate(((200000,1000),(350000,5000),(600000,10000),(1000000,30000),(2000000,100000)),1)])
    r.patch("util/ItemUtil",('return stack.getOrCreateTag().getBoolean("IsEnabled");','''if(!stack.hasTag())return false;
        net.minecraft.nbt.CompoundNBT tag=stack.getTag();
        if(!tag.contains("IsEnabled",99)&&stack.getItem() instanceof de.ellpeck.actuallyadditions.mod.items.ItemBattery)
            return tag.getBoolean("DischargeMode");
        return tag.getBoolean("IsEnabled");'''))
    r.patch("items/ItemBattery",
        ("ItemUtil.isEnabled(stack) && !isSelected","ItemUtil.isEnabled(stack)"),
        ("if (!slot.isEmpty() && slot.getCount() == 1) {","if (slot!=stack && !slot.isEmpty() && slot.getCount()==1 && !(slot.getItem() instanceof ItemBattery && ItemUtil.isEnabled(slot))) {"),
        ("int received = cap.receiveEnergy(extractable, false);","if(extractable<=0||!cap.canReceive())return;\n                        int received=cap.receiveEnergy(extractable,false);"))
    r.patch("items/ItemGrowthRing",("super(1000000, 2000);","super(1000000, 5000);"),
        ("Block theBlock = world.getBlockState(posInQuestion).getBlock();","if(!world.hasChunkAt(posInQuestion)||!world.mayInteract(player,posInQuestion))continue;\n                            Block theBlock = world.getBlockState(posInQuestion).getBlock();"))
    r.patch("items/ItemWaterRemovalRing",("world.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());","if(!world.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState()))continue;"))
    r.patch("items/ItemMagnetRing",("super(200000, 1000);","super(3000000, 5000);"),
        (part("items/ItemMagnetRing","            if (player.isCreative()","    @Nonnull\n    @Override\n    public ActionResult"),'''            if(player.isSpectator()||player.isShiftKeyDown())return;
            for(ItemEntity item:world.getEntitiesOfClass(ItemEntity.class,player.getBoundingBox().inflate(5D))){
                if(getEnergyStored(stack)<10)break;
                if(!item.isAlive()||item.hasPickUpDelay()||item.getPersistentData().getBoolean("PreventRemoteMovement"))continue;
                double dx=player.getX()-item.getX(),dy=player.getY()+1-item.getY(),dz=player.getZ()-item.getZ();
                double dist=dx*dx+dy*dy+dz*dz;
                if(dist<=1.5D){
                    int before=item.getItem().getCount();
                    item.playerTouch(player);
                    if(item.isAlive()&&item.getItem().getCount()==before)continue;
                }else{
                    double speed=.035D/dist;
                    net.minecraft.util.math.vector.Vector3d v=item.getDeltaMovement();
                    item.setDeltaMovement(v.x+dx*speed,dy>=0?.125D:v.y+dy*speed,v.z+dz*speed);
                    item.hasImpulse=true;
                }
                if(!player.isCreative())extractEnergyInternal(stack,10,false);
            }
        }
    }

'''))
    r.patch("items/DrillItem",("HARVEST_LEVEL), 250000, 1000);","HARVEST_LEVEL), 500000, 5000);"))

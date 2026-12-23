"""手钻按实际命中面挖掘，将原版破坏事件、掉落与扣电分开。"""

def install(r):
    def part(name,start,stop=None):
        src=(r.src/"main/java/de/ellpeck/actuallyadditions/mod"/(name+".java")).read_text("utf8")
        begin=src.index(start)
        return src[begin:src.index(stop,begin)] if stop else src[begin:]

    r.patch("items/DrillItem",
        (part("items/DrillItem","        PlayerEntity player = context.getPlayer();","    /**\n     * Checks if a certain Upgrade is installed and returns it"),'''        PlayerEntity player=context.getPlayer();
        if(player==null)return ActionResultType.PASS;
        Hand hand=context.getHand();
        ItemStack drill=player.getItemInHand(hand);
        ItemStack upgrade=getHasUpgradeAsStack(drill,ItemDrillUpgrade.UpgradeType.PLACER);
        if(upgrade.isEmpty())return ActionResultType.PASS;
        int slot=ItemDrillUpgrade.getSlotToPlaceFrom(upgrade);
        if(slot<0||slot>=9)return ActionResultType.PASS;
        ItemStack block=player.inventory.getItem(slot);
        if(block.isEmpty()||block==drill||block.getItem() instanceof DrillItem)return ActionResultType.PASS;
        BlockRayTraceResult hit=new BlockRayTraceResult(context.getClickLocation(),context.getClickedFace(),context.getClickedPos(),context.isInside());
        // 物品使用上下文会缓存手持物品。调用前换成对应快捷栏的物品，并保证总能换回手钻。
        ItemStack attempt=block.copy();
        player.inventory.setItem(slot,ItemStack.EMPTY);
        WorldUtil.setHandItemWithoutAnnoyingSound(player,hand,attempt);
        try{
            return attempt.useOn(new ItemUseContext(player,hand,hit));
        }finally{
            ItemStack left=player.isCreative()?block:player.getItemInHand(hand);
            WorldUtil.setHandItemWithoutAnnoyingSound(player,hand,drill);
            if(player.inventory.getItem(slot).isEmpty())player.inventory.setItem(slot,left);
            else if(!left.isEmpty()&&!player.inventory.add(left))player.drop(left,false);
            player.inventory.setChanged();
        }
    }

'''),
        ("        CompoundNBT compound = stack.getOrCreateTag();\n\n        ItemStackHandlerAA inv = ", "        if(!stack.hasTag())return ItemStack.EMPTY;\n        ItemStackHandlerAA inv = "),
        ('new AttributeModifier("Drill Modifier",','new AttributeModifier(BASE_ATTACK_DAMAGE_UUID,"Drill Modifier",'),
        ('new AttributeModifier("Tool Modifier",','new AttributeModifier(BASE_ATTACK_SPEED_UUID,"Tool Modifier",'),
        (part("items/DrillItem","    public ActionResultType interactLivingEntity(","    @Override\n    public Multimap"),'''    public boolean hurtEnemy(ItemStack stack,LivingEntity target,LivingEntity attacker){
        int cost=getEnergyUsePerBlock(stack);
        if(!attacker.level.isClientSide&&(!(attacker instanceof PlayerEntity)||!((PlayerEntity)attacker).isCreative())&&getEnergyStored(stack)>=cost)
            extractEnergyInternal(stack,cost,false);
        return true;
    }

'''),
        (part("items/DrillItem","        boolean toReturn = false;","    @Override\n    public boolean canHarvestBlock("),'''        if(player.level.isClientSide)return false;
        if(getEnergyStored(stack)<getEnergyUsePerBlock(stack))return !player.isCreative();
        RayTraceResult ray=WorldUtil.getNearestBlockWithDefaultReachDistance(player.level,player);
        Direction face=Direction.UP;
        int radius=0;
        if(ray instanceof BlockRayTraceResult&&ray.getType()==RayTraceResult.Type.BLOCK&&((BlockRayTraceResult)ray).getBlockPos().equals(pos)){
            face=((BlockRayTraceResult)ray).getDirection();
            if(!player.isShiftKeyDown()&&getHasUpgrade(stack,ItemDrillUpgrade.UpgradeType.THREE_BY_THREE))
                radius=getHasUpgrade(stack,ItemDrillUpgrade.UpgradeType.FIVE_BY_FIVE)?2:1;
        }
        // 仅为这一次采掘应用芯片效果，保留玩家原有附魔及其顺序。
        net.minecraft.nbt.INBT original=stack.hasTag()?stack.getTag().get("Enchantments"):null;
        if(original!=null)original=original.copy();
        try{
            if(getHasUpgrade(stack,ItemDrillUpgrade.UpgradeType.SILK_TOUCH))ItemUtil.addEnchantment(stack,Enchantments.SILK_TOUCH,1);
            else if(getHasUpgrade(stack,ItemDrillUpgrade.UpgradeType.FORTUNE))
                ItemUtil.addEnchantment(stack,Enchantments.BLOCK_FORTUNE,getHasUpgrade(stack,ItemDrillUpgrade.UpgradeType.FORTUNE_II)?3:1);
            breakBlocks(stack,radius,player.level,pos,face,player);
            return true;
        }finally{
            if(original!=null)stack.getOrCreateTag().put("Enchantments",original);
            else stack.removeTagKey("Enchantments");
        }
    }

'''),
        ("        int xRange = radius;", "        if(world.isClientSide||radius<0||radius>2)return false;\n        int xRange = radius;"),
        ("                            } else {\n                                return false;\n                            }","                            } else {\n                                return true;\n                            }"),
        (part("items/DrillItem","        BlockState state = world.getBlockState(pos);\n        Block block = state.getBlock();\n        float hardness","    private boolean hasExtraWhitelist("),'''        if(!world.hasChunkAt(pos)||getEnergyStored(stack)<use)return false;
        BlockState state=world.getBlockState(pos);
        if(state.isAir(world,pos)||!state.getFluidState().isEmpty()&&!state.getMaterial().isSolid()||state.getDestroySpeed(world,pos)<0F)return false;
        if(isExtra&&(state.hasTileEntity()||getDestroySpeed(stack,state)<=1F||!state.canHarvestBlock(world,pos,player)))return false;
        if(!WorldUtil.breakDrillBlock(stack,world,player,pos,isExtra))return false;
        if(!player.isCreative())extractEnergyInternal(stack,use,false);
        return true;
    }

'''))
    r.patch("util/WorldUtil",
        (part("util/WorldUtil","    public static boolean breakExtraBlock("),'''    public static boolean breakExtraBlock(ItemStack stack,World world,PlayerEntity player,BlockPos pos){
        return breakDrillBlock(stack,world,player,pos,true);
    }

    /** 中心方块已由玩家交互管理器发出破坏事件，额外方块逐一验证。 */
    public static boolean breakDrillBlock(ItemStack stack,World world,PlayerEntity player,BlockPos pos,boolean extra){
        if(!(world instanceof ServerWorld)||!(player instanceof ServerPlayerEntity)||player.isSpectator()||
           !world.hasChunkAt(pos)||!world.mayInteract(player,pos)||player.getMainHandItem()!=stack)return false;
        ServerPlayerEntity server=(ServerPlayerEntity)player;
        if(player.blockActionRestricted(world,pos,server.gameMode.getGameModeForPlayer()))return false;
        BlockState state=world.getBlockState(pos);
        if(state.isAir(world,pos)||state.getDestroySpeed(world,pos)<0F)return false;
        boolean harvest=!player.isCreative()&&state.canHarvestBlock(world,pos,player);
        if(extra&&!harvest&&!player.isCreative())return false;
        int xp=0;
        if(extra){
            xp=ForgeHooks.onBlockBreakEvent(world,server.gameMode.getGameModeForPlayer(),server,pos);
            if(xp<0||world.getBlockState(pos)!=state)return false;
        }else if(harvest){
            int fortune=net.minecraft.enchantment.EnchantmentHelper.getItemEnchantmentLevel(net.minecraft.enchantment.Enchantments.BLOCK_FORTUNE,stack);
            int silk=net.minecraft.enchantment.EnchantmentHelper.getItemEnchantmentLevel(net.minecraft.enchantment.Enchantments.SILK_TOUCH,stack);
            xp=state.getExpDrop(world,pos,fortune,silk);
        }
        TileEntity tile=world.getBlockEntity(pos);
        if(!state.removedByPlayer(world,pos,player,harvest,state.getFluidState()))return false;
        Block block=state.getBlock();
        block.destroy(world,pos,state);
        if(harvest){
            stack.mineBlock(world,state,pos,player);
            block.playerDestroy(world,player,pos,state,tile,stack);
            if(xp>0)block.popExperience((ServerWorld)world,pos,xp);
        }
        if(extra)world.levelEvent(2001,pos,Block.getId(state));
        return true;
    }
}
'''))

"""修复 1.16 NBT 中的 UUID 格式、连接范围和旧玩家句柄。"""
def install(r):
    reader="de.ellpeck.actuallyadditions.mod.jurassic.LegacyStorage.readId"
    r.patch("items/ItemPlayerProbe",
        ('if (!world.isClientSide) {','if (!world.isClientSide && entity instanceof PlayerEntity && stack.hasTag()) {'),
        ('compound.contains("UUIDMost")',reader+'(compound,"UUID")!=null'),
        ('compound.getUUID("UUID")',reader+'(compound,"UUID")'),
        ('"UUIDLeast", "UUIDMost", "Name"','"UUID", "UUIDLeast", "UUIDMost", "Name"'),
        ('ItemStack stack = player.getMainHandItem();','ItemStack stack = aStack;'),
        ('//TheAchievements.GET_UNPROBED.get(player);','de.ellpeck.actuallyadditions.mod.jurassic.Progress.award(player,"get_unprobed");'),
        ('if (stack.getOrCreateTag().contains("Name")) {','if (stack.hasTag() && stack.getTag().contains("Name")) {'))
    r.patch("blocks/BlockPlayerInterface",
        ('if (face.connectedPlayer == null) {','if (player instanceof PlayerEntity && face.connectedPlayer == null) {'),
        ('"Bound to: "','"绑定玩家  "'),('"Unknown"','"未绑定"'))
    r.patch("tile/TileEntityPlayerInterface",
        ('private int range;','private int range=DEFAULT_RANGE;'),
        ('<= this.range)', '<= (double)this.range*this.range)'),
        ('if (this.connectedPlayer != null && this.level != null) {','if (!isRemoved() && this.connectedPlayer != null && this.level != null) {'),
        ('compound.contains("PlayerLeast")',reader+'(compound,"Player")!=null'),
        ('compound.getUUID("Player")',reader+'(compound,"Player")'),
        ('compound.putString("PlayerName", this.playerName);','compound.putString("PlayerName", this.playerName==null?"":this.playerName);'),
        ('private PlayerEntity oldPlayer;','private PlayerEntity oldPlayer;\n    private LazyOptional<IItemHandler> liveView=LazyOptional.empty();'),
        ('''        if (this.oldPlayer != player) {
            this.oldPlayer = player;

            this.playerHandler = player == null
                ? null
                : new PlayerInvWrapper(player.inventory);
        }

        return LazyOptional.of(() -> this.playerHandler);''','''        updateView(player);
        return liveView;
    }

    private void updateView(PlayerEntity player) {
        if (oldPlayer==player) return;
        if(oldPlayer!=null)liveView.invalidate();
        oldPlayer=player;
        playerHandler=player==null?null:new PlayerInvWrapper(player.inventory);
        liveView=player==null?LazyOptional.empty():LazyOptional.of(()->playerHandler);
    }

    @Override public void invalidateCaps(){
        super.invalidateCaps();
        if (liveView!=null)updateView(null);'''),
        ('''            PlayerEntity player = this.getPlayer();
            if (player != null) {''','''            PlayerEntity player = this.getPlayer();
            updateView(player);
            if (player != null) {'''),
        ('this.storage.extractEnergyInternal(received, false);','this.storage.extractEnergyInternal(received, false);\n                                changed=true;'),
        ('this.playerName = compound.getString("PlayerName");','''this.playerName = compound.getString("PlayerName");
        } else if(type!=NBTType.SAVE_BLOCK) {
            this.connectedPlayer=null;this.playerName=null;'''))

    # 从前仅在序列化后才将电量写进物品标签，复制、改色或创造取物时可能读到旧数值。
    r.patch("items/base/ItemEnergy",
        ('charged.getOrCreateTag().putDouble("Energy", this.getMaxEnergyStored(charged));','this.setEnergy(charged,this.getMaxEnergyStored(charged));'),
        ('this.storage = new CustomEnergyStorage(item.maxPower, item.transfer, item.transfer);','''this.storage = new CustomEnergyStorage(item.maxPower, item.transfer, item.transfer){
                private void sync(){stack.getOrCreateTag().putInt("Energy",getEnergyStored());}
                @Override public int receiveEnergy(int amount,boolean simulate){
                    int n=super.receiveEnergy(amount,simulate);if(n>0&&!simulate)sync();return n;
                }
                @Override public int extractEnergy(int amount,boolean simulate){
                    int n=super.extractEnergy(amount,simulate);if(n>0&&!simulate)sync();return n;
                }
                @Override public void setEnergyStored(int value){
                    super.setEnergyStored(Math.max(0,Math.min(value,getMaxEnergyStored())));sync();
                }
            };'''),
        ('''            if (this.storage.isDirty())
                stack.getOrCreateTag().putInt("Energy", this.storage.getEnergyStored());
            this.storage.clearDirty();
            return new CompoundNBT();''','''            CompoundNBT tag=new CompoundNBT();
            tag.putInt("Energy",storage.getEnergyStored());
            return tag;'''),
        ('''            if (stack.getOrCreateTag().contains("Energy"))
                this.storage.setEnergyStored(stack.getOrCreateTag().getInt("Energy"));''','''            if (nbt.contains("Energy"))storage.setEnergyStored(nbt.getInt("Energy"));
            else if (stack.hasTag()&&stack.getTag().contains("Energy"))storage.setEnergyStored(stack.getTag().getInt("Energy"));'''))
    r.patch("crafting/RecipeKeepDataShaped",('''        return craftingResult;''','''        if (datasource.getItem() instanceof de.ellpeck.actuallyadditions.mod.items.base.ItemEnergy &&
            craftingResult.getItem() instanceof de.ellpeck.actuallyadditions.mod.items.base.ItemEnergy) {
            int charge=((de.ellpeck.actuallyadditions.mod.items.base.ItemEnergy)datasource.getItem()).getEnergyStored(datasource);
            ((de.ellpeck.actuallyadditions.mod.items.base.ItemEnergy)craftingResult.getItem()).setEnergy(craftingResult,charge);
        }
        return craftingResult;'''))

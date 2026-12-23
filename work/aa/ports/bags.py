"""旅行袋统一使用世界内的 SackData，虚空袋只保留四个过滤样品。"""
def install(r):
    def source(name):
        return (r.src/"main/java/de/ellpeck/actuallyadditions/mod"/(name+".java")).read_text("utf8")
    def section(name,before,after):
        full=source(name)
        i=full.index(before)
        return full[i:full.index(after,i)]
    r.patch("sack/SackManager",
        ("private static final HashMap<UUID, SackData> data","private final HashMap<UUID, SackData> data"),
        ("if (Thread.currentThread().getThreadGroup() == SidedThreadGroups.SERVER)","if (ServerLifecycleHooks.getCurrentServer()!=null&&ServerLifecycleHooks.getCurrentServer().isSameThread())"),
        ('if (stack.getOrCreateTag().contains("UUID"))','if (stack.hasTag()&&stack.getTag().hasUUID("UUID"))'),
        ('if (nbt.contains("Sacks")) {','data.clear();\n        if (nbt.contains("Sacks")) {'))
    r.patch("sack/SackData",('if (nbt.contains("UUID")) {','if (nbt.hasUUID("UUID")) {'))
    r.patch("items/Sack",
        ('ItemStack stack = context.getPlayer().getItemInHand(context.getHand());','if(context.getPlayer()==null)return ActionResultType.PASS;\n        ItemStack stack=context.getItemInHand();'),
        ('if (tile != null) {','if (tile != null && tile.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY,context.getClickedFace()).isPresent()) {'),
        ("ItemStackHandlerAA inv = new ItemStackHandlerAA(28);","ItemStackHandlerAA inv=getData(stack).getSpecialHandler();"),
        ("                            DrillItem.loadSlotsFromNBT(inv, stack);",""),
        ("DrillItem.writeSlotsToNBT(inv, stack);","SackManager.get().setDirty();tile.setChanged();"),
        (section("items/Sack",'            if (!isVoid) {','    public static SackData getData('),'''            UUID uuid=ensureId(sackStack);
            if(isVoid)de.ellpeck.actuallyadditions.mod.jurassic.SackStorage.prepare(sackStack,true);
            SackData data=isVoid?null:getData(sackStack);
            if(data!=null)data.updateAccessRecords(player.getName().getString(),System.currentTimeMillis());
            NetworkHooks.openGui((ServerPlayerEntity)player,new SimpleNamedContainerProvider((id,inv,entity)->
                new SackContainer(id,inv,uuid,isVoid?new ItemStackHandlerAA(1):data.getSpecialHandler(),isVoid),sackStack.getHoverName()),buffer->{
                    buffer.writeUUID(uuid);buffer.writeBoolean(isVoid);buffer.writeNbt(sackStack.getTag().getCompound("Filter"));
                    buffer.writeBoolean(sackStack.getTag().getBoolean("AutoInsert"));
                });
        }
        return hand==Hand.MAIN_HAND?ActionResult.success(sackStack):ActionResult.pass(sackStack);
    }

    private static UUID ensureId(ItemStack stack){
        CompoundNBT tag=stack.getOrCreateTag();
        if(!tag.hasUUID("UUID"))tag.putUUID("UUID",UUID.randomUUID());
        return tag.getUUID("UUID");
    }

'''),
        (section("items/Sack",'        UUID uuid;','\n    }\n}'),'''        UUID uuid=ensureId(stack);
        SackData data=SackManager.get().getOrCreateSack(uuid);
        if(!(stack.getItem() instanceof Sack)||!((Sack)stack.getItem()).isVoid)
            de.ellpeck.actuallyadditions.mod.jurassic.SackStorage.importItems(stack,data.getHandler());
        return data;'''))
    r.patch("event/CommonEvents", (section("event/CommonEvents","    public void onItemPickup(EntityItemPickupEvent event)","    //TODO Checking Achievements?"),'''    public void onItemPickup(EntityItemPickupEvent event) {
        if(event.isCanceled()||event.getResult()!=Event.Result.DEFAULT)return;
        PlayerEntity player=event.getPlayer();
        ItemEntity entity=event.getItem();
        if(player.level.isClientSide||entity==null||!entity.isAlive())return;
        ItemStack stack=entity.getItem();
        if(stack.isEmpty()||stack.getItem() instanceof Sack||stack.getItem().is(de.ellpeck.actuallyadditions.api.ActuallyTags.Items.HOLDS_ITEMS))return;
        for(int i=0;i<player.inventory.getContainerSize()&&!stack.isEmpty();i++){
            if(i==player.inventory.selected)continue;
            ItemStack bag=player.inventory.getItem(i);
            if(!(bag.getItem() instanceof Sack)||!bag.hasTag()||!bag.getTag().getBoolean("AutoInsert"))continue;
            de.ellpeck.actuallyadditions.mod.jurassic.SackStorage.prepare(bag,((Sack)bag.getItem()).isVoid);
            if(!bag.getTag().getBoolean("AutoInsert"))continue;
            FilterSettings filter=new FilterSettings(4,false,false,false);
            filter.readFromNBT(bag.getTag(),"Filter");
            if(!filter.check(stack))continue;
            if(((Sack)bag.getItem()).isVoid)stack.setCount(0);
            else{
                ItemStack rest=net.minecraftforge.items.ItemHandlerHelper.insertItemStacked(Sack.getData(bag).getHandler(),stack.copy(),false);
                stack.setCount(rest.getCount());
            }
        }
        if(stack.isEmpty())event.setResult(Event.Result.ALLOW);
        else entity.setItem(stack);
    }

'''))
    r.patch("inventory/SackContainer",
        ('    private boolean oldAutoInsert;', '''    public final boolean isVoid;
    private final UUID bagId;
    private final ItemStack original;
    private final int selected;
    private final net.minecraft.util.IntReferenceHolder flags=net.minecraft.util.IntReferenceHolder.standalone();'''),
        ('return new SackContainer(windowId, inv, data.readUUID(), new ItemStackHandlerAA(28));','''UUID id=data.readUUID();boolean empty=data.readBoolean();
        SackContainer c=new SackContainer(windowId,inv,id,new ItemStackHandlerAA(empty?1:28),empty);
        CompoundNBT filter=new CompoundNBT();filter.put("Filter",data.readNbt());
        c.filter.readFromNBT(filter,"Filter");c.autoInsert=data.readBoolean();c.syncFlags();
        return c;'''),
        ('public SackContainer(int windowId, PlayerInventory playerInventory, UUID uuid, ItemStackHandlerAA handler) {',
         'public SackContainer(int windowId, PlayerInventory playerInventory, UUID uuid, ItemStackHandlerAA handler,boolean empty) {'),
        ('this.bagInventory = handler;', '''this.bagInventory = handler;
        isVoid=empty;bagId=uuid;original=inventory.getSelected();selected=inventory.selected;addDataSlot(flags);'''),
        ('this.filter, row, 155, 10 + row * 18','this.filter,row,isVoid?98+row*18:155,isVoid?17:10+row*18'),
        ('if (false) { // TODO isvoid, move to its own container','if (isVoid) {'),
        ('this.bagInventory, 0, 64, 65','this.bagInventory, 0, 12, 17'),
        ('return SackContainer.this.filter.check(stack);','return accepts(stack);'),
        ('// Sack inventory\n        for (int row', '// 旅行袋为 28 格，虚空袋仅有一个销毁格。\n        if(!isVoid)for (int row'),
        ('return !stack.getItem().is(ActuallyTags.Items.HOLDS_ITEMS) && SackContainer.this.filter.check(stack);','return accepts(stack);'),
        (section("inventory/SackContainer",'    @Override\n    public void broadcastChanges()', '    @Override\n    public ItemStack quickMoveStack('),'''    private boolean accepts(ItemStack s){
        return !s.isEmpty()&&!(s.getItem() instanceof Sack)&&!s.getItem().is(ActuallyTags.Items.HOLDS_ITEMS)&&filter.check(s);
    }

    private void syncFlags(){
        flags.set((filter.isWhitelist?1:0)|(filter.respectNBT?2:0)|(filter.respectMod?4:0)|(autoInsert?8:0));
    }
    @Override public void broadcastChanges(){
        if(!inventory.player.level.isClientSide)syncFlags();
        super.broadcastChanges();
    }
    @Override public void setData(int id,int value){
        super.setData(id,value);
        if(id==0){filter.isWhitelist=(value&1)!=0;filter.respectNBT=(value&2)!=0;filter.respectMod=(value&4)!=0;autoInsert=(value&8)!=0;}
    }

'''),
        ('int inventoryStart = this.bagInventory.getSlots() + 4;','int inventoryStart = isVoid?5:32;\n        if(slot<4||slot>=slots.size()||getSlot(slot) instanceof SlotImmovable)return ItemStack.EMPTY;'),
        ('if (!this.filter.check(newStack) || !this.moveItemStackTo(newStack, 4, 32, false)) {','if(isVoid&&accepts(newStack)){theSlot.set(ItemStack.EMPTY);theSlot.setChanged();return currentStack;}\n                if (isVoid||!accepts(newStack) || !this.moveItemStackTo(newStack, 4, 32, false)) {'),
        ('if (SlotFilter.checkFilter(this, slotId, player)) {','if(slotId>=0&&slotId<4&&inventory.getCarried().getItem() instanceof Sack)return ItemStack.EMPTY;\n        if (SlotFilter.checkFilter(this, slotId, player)) {\n            saveSettings(player);'),
        (source("inventory/SackContainer")[source("inventory/SackContainer").index('    @Override\n    public void removed('):],'''    private void saveSettings(PlayerEntity player) {
        if(player.level.isClientSide||original.isEmpty()||!(original.getItem() instanceof Sack))return;
        CompoundNBT tag=original.getOrCreateTag();
        filter.writeToNBT(tag,"Filter");tag.putBoolean("AutoInsert",autoInsert);inventory.setChanged();
    }
    @Override public void removed(PlayerEntity player){
        saveSettings(player);
        if(!player.level.isClientSide&&!isVoid)de.ellpeck.actuallyadditions.mod.sack.SackManager.get().setDirty();
        super.removed(player);
    }
    @Override public boolean stillValid(PlayerEntity player) {
        ItemStack held=inventory.getSelected();
        return inventory.selected==selected&&held.getItem() instanceof Sack&&(player.level.isClientSide||
            (held==original&&held.hasTag()&&held.getTag().hasUUID("UUID")&&bagId.equals(held.getTag().getUUID("UUID"))));
    }
    @Override public boolean clickMenuButton(PlayerEntity player,int index){
        if(player.containerMenu!=this||index<0||index>3||!stillValid(player)||player.isSpectator())return false;
        if(index==3)autoInsert=!autoInsert;else filter.onButtonPressed(index);
        syncFlags();saveSettings(player);broadcastChanges();return true;
    }
    @Override public void onButtonPressed(int id,PlayerEntity p){clickMenuButton(p,id);}
}
'''))
    prefix="de.ellpeck.actuallyadditions.mod.jurassic.FilterRow"
    r.patch("inventory/gui/SackGui",
        ("private FilterSettingsGui filter;","private "+prefix+" filter;"),
        ("this.isVoid = false; //TODO fix later","this.isVoid = container.isVoid;"),
        ("        this.filter = new FilterSettingsGui(this.container.filter, this.leftPos + 138, this.topPos + 10, this.buttons);",
         '''        this.filter=new '''+prefix+'''(container.filter,isVoid?leftPos+58:leftPos+138,isVoid?topPos+37:topPos+10,b->addButton(b),id->minecraft.gameMode.handleInventoryButtonClick(menu.containerId,id));
        this.buttonAutoInsert=addButton(new Button(leftPos-21,topPos+8,20,20,net.minecraft.util.text.StringTextComponent.EMPTY,
            b->minecraft.gameMode.handleInventoryButtonClick(menu.containerId,3)));
        refresh();'''),
        ("        this.filter.tick();","        this.filter.tick();refresh();"),
        ("        this.filter.drawHover(stack, mouseX, mouseY);",'''        this.filter.drawHover(stack,mouseX,mouseY);
        if(buttonAutoInsert.isMouseOver(mouseX,mouseY))
            renderTooltip(stack,new net.minecraft.util.text.StringTextComponent(isVoid?"自动销毁匹配的掉落物，手持时暂停":"自动收取匹配的掉落物，手持时暂停"),mouseX,mouseY);'''),
        ("    @Override\n    protected void renderBg",'''    private void refresh(){
        buttonAutoInsert.setMessage(new net.minecraft.util.text.StringTextComponent(container.autoInsert?"开":"关").withStyle(container.autoInsert?net.minecraft.util.text.TextFormatting.GREEN:net.minecraft.util.text.TextFormatting.WHITE));
    }
    @Override
    protected void renderBg'''),
        ("this.blit(matrixStack, this.leftPos, this.topPos, 0, 0, 176, 90);",'''this.blit(matrixStack,this.leftPos,this.topPos,0,0,176,isVoid?43:90);
        if(isVoid){
            drawCenteredString(matrixStack,font,"立即销毁",leftPos+21,topPos+45,0xffb798);
            drawCenteredString(matrixStack,font,"样品过滤",leftPos+129,topPos+45,0xffedcf);
            if(container.autoInsert)drawCenteredString(matrixStack,font,"自动销毁已开启",leftPos+126,topPos+68,0xffad89);
        }'''))

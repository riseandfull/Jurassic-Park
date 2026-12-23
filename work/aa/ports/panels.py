"""按机器类型检查按钮回传和槽位约束，恢复实际可读的标题、计数和悬停提示。"""
def install(r):
    for menu,tile,field in [
            ("ContainerFurnaceDouble","TileEntityPoweredFurnace","furnace"),
            ("CrusherContainer","TileEntityCrusher","tileGrinder"),
            ("ContainerCoffeeMachine","TileEntityCoffeeMachine","machine")]:
        slot="public boolean stillValid("+("@Nonnull " if menu=="ContainerFurnaceDouble" else "")+"PlayerEntity player) {"
        r.patch("inventory/"+menu,(slot,f"""public boolean clickMenuButton(PlayerEntity player,int id){{
        if(id!=0||player.containerMenu!=this||!stillValid(player)||player.isSpectator())return false;
        {field}.onButtonPressed(id,player);
        return true;
    }}

    @Override
    """+slot))
        button="public void onButtonPressed(int buttonID, PlayerEntity player) {"
        r.patch("tile/"+tile,(button,button+f"""
        if(player==null||player.isSpectator()||!canPlayerUse(player)||!(player.containerMenu instanceof {menu})||
           (({menu})player.containerMenu).{field}!=this)return;"""))
        if menu!="ContainerCoffeeMachine":
            r.patch("tile/"+tile,("this.isAutoSplit = !this.isAutoSplit;","this.isAutoSplit=!this.isAutoSplit;this.sendUpdate();"))
    r.patch("inventory/gui/GuiFurnaceDouble",
        ('PacketHandlerHelper.sendButtonPacket(this.tileFurnace, 0)','minecraft.gameMode.handleInventoryButtonClick(menu.containerId,0)'),
        ('new StringTextComponent("S")','new StringTextComponent("分")'),
        ('".gui.autoSplitItems.', '".gui.autosplititems.'))
    r.patch("inventory/gui/CrusherScreen",
        ('PacketHandlerHelper.sendButtonPacket(this.tileGrinder, id)','minecraft.gameMode.handleInventoryButtonClick(menu.containerId,id)'),
        ('new StringTextComponent("S")','new StringTextComponent("分")'),
        ('drawString(matrixStack, font, new TranslationTextComponent("info.actuallyadditions.gui.autosplititems." + (tileGrinder.isAutoSplit?"on":"off")).withStyle(TextFormatting.BOLD), x , y, 0xffffff);',
         'renderTooltip(matrixStack,new StringTextComponent(tileGrinder.isAutoSplit?"自动均分原料已开启":"自动均分原料已关闭"),x,y);'))
    r.patch("inventory/gui/GuiCoffeeMachine",
        ('new TranslationTextComponent("info.actuallyadditions.gui.ok")','new net.minecraft.util.text.StringTextComponent("开始冲泡")'),
        ('PacketHandlerHelper.sendButtonPacket(this.machine, 0)','minecraft.gameMode.handleInventoryButtonClick(menu.containerId,0)'))
    r.patch("inventory/gui/GuiXPSolidifier",
        ('drawCenteredString(matrices, this.font, "库存  "+this.solidifier.amount+"    每份 8 点", this.leftPos + 88, this.topPos + 30, 0xFFFFFF);',
         '''String count=Integer.toString(Math.max(0,solidifier.amount));
        if(font.width(count)<36)count="库存 "+count;
        fill(matrices,leftPos+58,topPos+29,leftPos+118,topPos+41,0xff586162);
        drawCenteredString(matrices,font,count,leftPos+88,topPos+31,0xffffff);'''),
        ('    public void init() {','''    public void render(MatrixStack m,int x,int y,float partial){
        super.render(m,x,y,partial);
        if(x>=leftPos+56&&x<leftPos+121&&y>=topPos+29&&y<topPos+92)
            renderTooltip(m,new net.minecraft.util.text.StringTextComponent("每份消耗 8 点经验，全部仅转换完整份数"),x,y);
    }
    @Override
    public void init() {'''))
    r.patch("inventory/gui/GuiMiner",
        ('mining+="    Y "+Math.max(0,miner.checkY)+"    "+miner.storage.getEnergyStored()+" CF";',
         '''mining+="   Y "+Math.max(0,miner.checkY);
        String energy=miner.storage.getEnergyStored()+" CF";
        matrices.pushPose();
        matrices.translate(leftPos+131,topPos+44,0);
        matrices.scale(.75f,.75f,1);
        drawCenteredString(matrices,font,energy,0,0,0xffe3b7);
        matrices.popPose();'''))
    r.patch("inventory/gui/GuiFeeder",
        ('//this.drawHoveringText(Arrays.asList(array), x, y);','''renderTooltip(matrices,new net.minecraft.util.text.StringTextComponent(tileFeeder.currentAnimalAmount+" 只动物 · "+
                (tileFeeder.currentAnimalAmount<2?"至少需要两只":tileFeeder.currentAnimalAmount>=TileEntityFeeder.THRESHOLD?"数量已达上限":"可进行喂食")),x,y);'''))
    r.patch("tile/TileEntityFeeder",("return StringTextComponent.EMPTY;",'return new StringTextComponent("自动喂食器");'))
    for menu in ("ContainerEnergizer","ContainerEnervator"):
        r.patch("inventory/"+menu,
            ("return StackUtil.isValid(stack) && stack.getItem() instanceof ArmorItem;",
             "return !stack.isEmpty()&&stack.canEquip(slot,inventory.player);"),
            ("Slot theSlot = this.slots.get(slot);","if(slot<0||slot>=slots.size()||!getSlot(slot).mayPickup(player))return ItemStack.EMPTY;\n        Slot theSlot=this.slots.get(slot);"))
    r.patch("inventory/ContainerEnervator",
        ("                // TODO: [port] add this back","""                @Override public boolean mayPickup(PlayerEntity player){
                    return (getItem().isEmpty()||player.isCreative()||!net.minecraft.enchantment.EnchantmentHelper.hasBindingCurse(getItem()))&&super.mayPickup(player);
                }
                // TODO: [port] add this back"""))
    # 开着手持物品界面切换快捷栏时，仍只保存到原物品。
    for name,kind in (("Drill","DrillItem"),("Filter","de.ellpeck.actuallyadditions.mod.items.ItemFilter")):
        content=name.lower()+"Inventory"
        r.patch("inventory/Container"+name,
            ("private final PlayerInventory inventory;","private final PlayerInventory inventory;\n    private final ItemStack original;"),
            ("this.inventory = inventory;","this.inventory=inventory;original=inventory.getSelected();"),
            ("Slot theSlot = this.slots.get(slot);","if(slot<0||slot>=slots.size()||!getSlot(slot).mayPickup(player))return ItemStack.EMPTY;\n        Slot theSlot=this.slots.get(slot);"),
            ("ItemStack stack = this.inventory.getSelected();","ItemStack stack=original;"),
            (f"DrillItem.writeSlotsToNBT(this.{content}, this.inventory.getSelected());",f"if(!player.level.isClientSide){{DrillItem.writeSlotsToNBT(this.{content},original);inventory.setChanged();}}"),
            ("public boolean stillValid(PlayerEntity player) {\n        return true;",f"""public boolean stillValid(PlayerEntity player){{
        return player.level.isClientSide||(inventory.getSelected()==original&&original.getItem() instanceof {kind});"""))
    r.patch("inventory/ContainerFilter",
        ("if (SlotFilter.checkFilter(this, slotId, player)) {","""if(slotId>=0&&slotId<SLOT_AMOUNT&&SlotFilter.isFilter(inventory.getCarried()))return ItemStack.EMPTY;
        if (SlotFilter.checkFilter(this,slotId,player)) {"""))
    r.patch("items/DrillItem",("player.openMenu(new SimpleNamedContainerProvider((id, inv, p) -> new ContainerDrill(id, inv), new StringTextComponent(\"\")));",
        'net.minecraftforge.fml.network.NetworkHooks.openGui((net.minecraft.entity.player.ServerPlayerEntity)player,new SimpleNamedContainerProvider((id,inv,p)->new ContainerDrill(id,inv),new StringTextComponent("手钻升级")));'))
    r.patch("items/ItemFilter",("DrillItem.loadSlotsFromNBT(inv, stack);","if(!stack.hasTag())return;\n        DrillItem.loadSlotsFromNBT(inv,stack);"))
    for key,zh in {"container.actuallyadditions.filter.name":"物品过滤器","container.actuallyadditions.drill.name":"手钻升级",
            "info.actuallyadditions.gui.autosplititems.on":"自动均分原料已开启","info.actuallyadditions.gui.autosplititems.off":"自动均分原料已关闭"}.items():
        r.language["zh_cn"][key]=zh

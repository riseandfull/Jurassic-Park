"""收集器、高级物品激光中继与袋子的过滤器、样品槽和按钮。"""
def install(r):
    r.patch("tile/FilterSettings",("this.respectNBT = !this.respectNBT;", "this.respectNBT = !this.respectNBT;\n            if(this.respectNBT)this.respectMod=false;"))
    for name,field,limit in [("LaserRelayItemWhitelist","tile",8),("RangedCollector","collector",3)]:
        r.patch("inventory/Container"+name,
            ("if (SlotFilter.checkFilter(this, slotId, player)) {",f'''if (SlotFilter.checkFilter(this,slotId,player)) {{
            {field}.setChanged();{field}.sendUpdate();'''),
            ("    @Override\n    public boolean stillValid(PlayerEntity player) {",f'''    @Override
    public boolean clickMenuButton(PlayerEntity player,int index){{
        if(index<0||index>={limit}||player.containerMenu!=this||!stillValid(player)||player.isSpectator())return false;
        {field}.onButtonPressed(index,player);return true;
    }}

    @Override
    public boolean stillValid(PlayerEntity player) {{'''))
    r.patch("tile/TileEntityLaserRelayItemAdvanced",
        ('''        this.leftFilter.onButtonPressed(buttonID);
        this.rightFilter.onButtonPressed(buttonID);
        if (buttonID == 2) {
            this.addWhitelistSmart(false);
        } else if (buttonID == 3) {
            this.addWhitelistSmart(true);
        }''','''        if(!canPlayerUse(player)||!(player.containerMenu instanceof ContainerLaserRelayItemWhitelist)||
            ((ContainerLaserRelayItemWhitelist)player.containerMenu).tile!=this||buttonID<0||buttonID>=8)return;
        if(buttonID<3)leftFilter.onButtonPressed(buttonID);
        else if(buttonID<6)rightFilter.onButtonPressed(buttonID-3);
        else {saveDataOnChangeOrWorldStart();addWhitelistSmart(buttonID==7);}
        if(getNetwork()!=null)getNetwork().changeAmount++;
        setChanged();sendUpdate();'''),
        ("return StringTextComponent.EMPTY;",'return new StringTextComponent("高级物品激光中继器");'))
    r.patch("tile/TileEntityRangedCollector",
        ("//this.filter.onButtonPressed(buttonID);","""if(!canPlayerUse(player)||!(player.containerMenu instanceof ContainerRangedCollector)||
            ((ContainerRangedCollector)player.containerMenu).collector!=this)return;
        filter.onButtonPressed(buttonID);setChanged();sendUpdate();"""),
        ("return StringTextComponent.EMPTY;",'return new StringTextComponent("物品收集器");'))
    prefix="de.ellpeck.actuallyadditions.mod.jurassic.FilterRow"
    r.patch("inventory/gui/GuiRangedCollector",
        ("private FilterSettingsGui filter;","private "+prefix+" filter;"),
        ("//this.filter = new FilterSettingsGui(this.collector.filter, this.leftPos + 3, this.topPos + 6, this.buttonList);",
         "filter=new "+prefix+"(collector.filter,leftPos+3,topPos+6,b->addButton(b),id->minecraft.gameMode.handleInventoryButtonClick(menu.containerId,id));"),
        ("//this.filter.drawHover(matrices, x, y);","this.filter.drawHover(matrices,x,y);"))
    r.patch("inventory/gui/GuiLaserRelayItemWhitelist",
        ("private FilterSettingsGui ","private "+prefix+" "),
        ("        super.init();",'''        super.init();
        leftFilter=new '''+prefix+'''(tile.leftFilter,leftPos+3,topPos+6,b->addButton(b),id->minecraft.gameMode.handleInventoryButtonClick(menu.containerId,id));
        rightFilter=new '''+prefix+'''(tile.rightFilter,leftPos+157,topPos+6,b->addButton(b),id->minecraft.gameMode.handleInventoryButtonClick(menu.containerId,id+3));
        buttonSmartWhitelistLeft=addButton(new Button(leftPos+3,topPos+61,15,16,new net.minecraft.util.text.StringTextComponent("取"),b->minecraft.gameMode.handleInventoryButtonClick(menu.containerId,6)));
        buttonSmartWhitelistRight=addButton(new Button(leftPos+157,topPos+61,15,16,new net.minecraft.util.text.StringTextComponent("取"),b->minecraft.gameMode.handleInventoryButtonClick(menu.containerId,7)));'''),
        ('this.rightFilter.drawHover(matrices, x, y);','''this.rightFilter.drawHover(matrices, x, y);
        if(buttonSmartWhitelistLeft.isMouseOver(x,y)||buttonSmartWhitelistRight.isMouseOver(x,y))
            renderTooltip(matrices,new net.minecraft.util.text.StringTextComponent("读取相邻容器中的物品样品"),x,y);'''),
        ('AssetUtil.displayNameString(matrices, this.font, this.imageWidth, -10, this.tile);','drawCenteredString(matrices,font,title,88,-10,0xffffff);'),
        ('I18n.get("info." + ActuallyAdditions.MODID + ".gui.inbound")','"输入"'),
        ('I18n.get("info." + ActuallyAdditions.MODID + ".gui.outbound")','"输出"'))

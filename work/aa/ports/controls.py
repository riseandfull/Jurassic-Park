"""固态经验、采矿和烟花盒界面。操作均由服务器在已打开的菜单内检查。"""
def install(r):
    for cls,var,count in [("XPSolidifier","solidifier",9),("Miner","miner",2)]:
        r.patch("inventory/Container"+cls,("    @Override\n    public boolean stillValid(PlayerEntity player) {",f'''    @Override
    public boolean clickMenuButton(PlayerEntity player,int index){{
        if(index<0||index>={count}||player.containerMenu!=this||!stillValid(player)||player.isSpectator())return false;
        {var}.onButtonPressed(index,player);return true;
    }}

    @Override
    public boolean stillValid(PlayerEntity player) {{'''))
    r.patch("inventory/gui/GuiXPSolidifier",
        ("        super.init();",'''        super.init();
        String[] labels={"1","5","10","20","30","40","50","64","全"};
        for(int i=0;i<labels.length;i++){
            int index=i;
            addButton(new net.minecraft.client.gui.widget.button.Button(leftPos+56+i%3*22,topPos+43+i/3*17,20,16,
                new net.minecraft.util.text.StringTextComponent(labels[i]),b->minecraft.gameMode.handleInventoryButtonClick(menu.containerId,index)));
        }'''),
        ("Integer.toString(this.solidifier.amount)",'"库存  "+this.solidifier.amount+"    每份 8 点"'))
    r.patch("tile/TileEntityXPSolidifier",
        ('while (getExperienceForLevel(i) <= experience) {\n            i++;\n        }\n        return i - 1;', '''int high=21863;
        while(i<high){
            int mid=(i+high)>>>1;
            if(getExperienceForLevel(mid)<=experience)i=mid+1;else high=mid;
        }
        return i-1;'''),
        ('return (int) (getExperienceForLevel(player.experienceLevel) + player.experienceProgress * player.getXpNeededForNextLevel());',
         'return (int)Math.min(Integer.MAX_VALUE,(long)getExperienceForLevel(player.experienceLevel)+Math.round(player.experienceProgress*player.getXpNeededForNextLevel()));'),
        ('int experience = Math.max(0, getPlayerXP(player) + amount);','int experience=(int)Math.min(Integer.MAX_VALUE,Math.max(0L,(long)getPlayerXP(player)+amount));'),
        ('''                            this.singlePointAmount += orb.getValue();
                            orb.remove();

                            if (this.singlePointAmount >= ItemSolidifiedExperience.SOLID_XP_AMOUNT) {
                                this.amount += this.singlePointAmount / ItemSolidifiedExperience.SOLID_XP_AMOUNT;
                                this.singlePointAmount = 0;
                                this.setChanged();
                            }''','''                            long value=(long)this.singlePointAmount+orb.getValue();
                            int portions=(int)(value/ItemSolidifiedExperience.SOLID_XP_AMOUNT);
                            if(portions>Integer.MAX_VALUE-this.amount)continue;
                            this.amount+=portions;
                            this.singlePointAmount=(int)(value%ItemSolidifiedExperience.SOLID_XP_AMOUNT);
                            orb.remove();this.setChanged();'''),
        ('if (buttonID < this.buttonAmounts.length) {','if (buttonID>=0&&buttonID<this.buttonAmounts.length&&!this.level.isClientSide&&canPlayerUse(player)&&player.containerMenu instanceof ContainerXPSolidifier&&((ContainerXPSolidifier)player.containerMenu).solidifier==this) {'),
        ('this.amount < Integer.MAX_VALUE - xp','xp>0 && this.amount <= Integer.MAX_VALUE - xp'),
        ('this.amount += xp;', 'this.amount += xp;\n                        this.setChanged();this.sendUpdate();'),
        ('return StringTextComponent.EMPTY;', 'return new StringTextComponent("经验固化器");'))
    r.patch("inventory/gui/GuiMiner",("        super.init();",'''        super.init();
        addButton(new net.minecraft.client.gui.widget.button.Button(leftPos+33,topPos+76,54,16,new net.minecraft.util.text.StringTextComponent("切换模式"),
            b->minecraft.gameMode.handleInventoryButtonClick(menu.containerId,0)));
        addButton(new net.minecraft.client.gui.widget.button.Button(leftPos+89,topPos+76,54,16,new net.minecraft.util.text.StringTextComponent("从头开采"),
            b->minecraft.gameMode.handleInventoryButtonClick(menu.containerId,1)));'''),
        ('"Only Mining Ores"', '"仅采矿石"'),('"Mining Everything";','"全部开采";\n        mining+="    Y "+Math.max(0,miner.checkY)+"    "+miner.storage.getEnergyStored()+" CF";'))
    r.patch("config/values/ConfigStringListValues",("return this.currentValue;", "return this.currentValue==null?this.defaultValue:this.currentValue;"))
    r.patch("util/WorldUtil",('''              //return ForgeEventFactory.fireBlockHarvesting'''.strip(),
        '''return 1F; // Forge 1.16 的 BreakEvent 未被取消，按战利品表收集。 
                //return ForgeEventFactory.fireBlockHarvesting'''))
    r.patch("tile/TileEntityVerticalDigger",
        ('ENERGY_USE_PER_BLOCK = 650;', 'ENERGY_USE_PER_BLOCK = 1500;'),
        ('? 3\n            : 1);', '? 5\n            : 1);'),
        ('BlockState state = this.level.getBlockState(pos);', 'if(!this.level.hasChunkAt(pos))return false;\n            BlockState state = this.level.getBlockState(pos);'),
        ('if (!block.isAir(this.level.getBlockState(pos), this.level, pos)) {','if (!block.isAir(state,this.level,pos)&&state.getFluidState().isEmpty()) {'),
        ('if (!this.onlyMineOres) {','if (block.getTags().contains(new net.minecraft.util.ResourceLocation("forge","ores")))return true;\n                if (!this.onlyMineOres) {'),
        ('this.level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());','if(!this.level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState()))return false;'),
        ('if (buttonID == 0) {','if(!canPlayerUse(player)||!(player.containerMenu instanceof ContainerMiner)||((ContainerMiner)player.containerMenu).miner!=this)return;\n        setChanged();\n        if (buttonID == 0) {'),
        ('this.checkZ = 0;\n        }','this.checkZ = 0;\n            this.sendUpdate();\n        }'),
        ('return StringTextComponent.EMPTY;', 'return new StringTextComponent("垂直采矿机");'))
    r.patch("tile/TileEntityLongRangeBreaker",
        ("BlockState breakState = this.level.getBlockState(coordsBlock);","if(!this.level.hasChunkAt(coordsBlock))break;\n                BlockState breakState = this.level.getBlockState(coordsBlock);"),
        ('if (blockToBreak != null && !this.level.isEmptyBlock(coordsBlock)','if (breakState.getFluidState().isEmpty() && !this.level.isEmptyBlock(coordsBlock)'),
        ('this.level.setBlockAndUpdate(coordsBlock, Blocks.AIR.defaultBlockState());','if(!this.level.setBlockAndUpdate(coordsBlock, Blocks.AIR.defaultBlockState()))continue;'))
    r.patch("network/PacketHandler",("DATA_HANDLERS.add(de.ellpeck.actuallyadditions.mod.jurassic.Ribbons.OPEN);",
         "DATA_HANDLERS.add(de.ellpeck.actuallyadditions.mod.jurassic.Ribbons.OPEN);\n        DATA_HANDLERS.add(de.ellpeck.actuallyadditions.mod.jurassic.Fireworks.SLIDE);"))
    r.patch("inventory/ContainerFireworkBox",
        ('public class ContainerFireworkBox extends Container {','public class ContainerFireworkBox extends Container {\n    public final de.ellpeck.actuallyadditions.mod.tile.TileEntityFireworkBox box;'),
        ('return new ContainerFireworkBox(windowId, inv);', 'return new ContainerFireworkBox(windowId,inv,(de.ellpeck.actuallyadditions.mod.tile.TileEntityFireworkBox)inv.player.level.getBlockEntity(data.readBlockPos()));'),
        ('public ContainerFireworkBox(int windowId, PlayerInventory inventory) {','public ContainerFireworkBox(int windowId, PlayerInventory inventory,de.ellpeck.actuallyadditions.mod.tile.TileEntityFireworkBox box) {'),
        ('super(ActuallyContainers.FIREWORK_BOX_CONTAINER.get(), windowId);','super(ActuallyContainers.FIREWORK_BOX_CONTAINER.get(), windowId);\n        this.box=box;'),
        ('return true;', 'return box!=null&&box.canPlayerUse(playerIn);'))
    r.patch("tile/TileEntityFireworkBox",
        ('USE_PER_SHOT = 500;', 'USE_PER_SHOT = 300;'),
        ('return StringTextComponent.EMPTY;', 'return new StringTextComponent("烟花盒");'),
        ('return new ContainerFireworkBox(windowId, playerInventory);','return new ContainerFireworkBox(windowId,playerInventory,this);'),
        ('switch (id) {','''if(!(player.containerMenu instanceof ContainerFireworkBox)||((ContainerFireworkBox)player.containerMenu).box!=this||!canPlayerUse(player)||player.isSpectator())return;
        if(!de.ellpeck.actuallyadditions.mod.jurassic.Fireworks.valid(id,number))return;
        setChanged();
        switch (id) {'''),
        ('for (int i = 0; i < this.getRandomWithPlay(this.chargeAmount); i++) {','int count=this.getRandomWithPlay(this.chargeAmount);\n        for(int i=0;i<count;i++){'))
    r.patch("inventory/gui/GuiFireworkBox",
        ('public class GuiFireworkBox extends ContainerScreen<ContainerFireworkBox> {','public class GuiFireworkBox extends de.ellpeck.actuallyadditions.mod.jurassic.FireworkScreen {'),
        ('this.imageWidth = 300;', 'this.imageWidth = 300;'),
        ('this.imageHeight = 120;', 'this.imageHeight = 154;'),
        ('protected void renderBg(MatrixStack matrixStack, float partialTicks, int x, int y) {','protected void renderBg(MatrixStack matrixStack, float partialTicks, int x, int y) {\n        super.renderBg(matrixStack,partialTicks,x,y);'))

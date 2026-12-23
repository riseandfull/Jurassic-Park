"""根据 r59 整合包启用的提示和控制恢复客户端说明。"""

def install(r):
    r.patch("config/CommonConfig",
        ("public static ForgeConfigSpec.BooleanValue CTRL_INFO_FOR_EXTRA_INFO;", """public static ForgeConfigSpec.BooleanValue CTRL_INFO_FOR_EXTRA_INFO;
        public static ForgeConfigSpec.IntValue CTRL_NBT_LIMIT;
        public static ForgeConfigSpec.BooleanValue BOOKLET_QUICK_INFO;"""),
        ('.define("advancedInfoTooltips", true);', '''.define("advancedInfoTooltips", true);

            CTRL_NBT_LIMIT = BUILDER.comment("按住 Ctrl 和 Shift 查看物品数据时允许显示的字符数，0 表示不限制。")
                .defineInRange("advancedInfoNbtCharacterLimit", 1000, 0, 100000000);
            BOOKLET_QUICK_INFO = BUILDER.comment("手持手册对准实用拓展方块时显示快速查阅提示。")
                .define("bookletQuickOpeningInfo", true);'''))
    r.patch("event/ClientEvents",("public void onTooltipEvent(ItemTooltipEvent event) {", """public void onTooltipEvent(ItemTooltipEvent event) {
        de.ellpeck.actuallyadditions.mod.jurassic.ItemHints.tooltip(event);"""))
    r.patch("items/ItemBooklet",
        ("MainWindow resolution) {", """MainWindow resolution) {
        de.ellpeck.actuallyadditions.mod.jurassic.ItemHints.lookup(matrices, minecraft, player, rayCast, resolution);"""),
        ("context.getPlayer() != null && context.getPlayer().isShiftKeyDown()", """context.getPlayer() != null && context.getPlayer().isShiftKeyDown()
                && de.ellpeck.actuallyadditions.mod.jurassic.Frontier.hasBookEntry(context.getLevel().getBlockState(context.getClickedPos()).getBlock().asItem())"""))
    r.name("info.actuallyadditions.redstoneMode.deactivation","有信号时停机","Deactivation")
    r.name("info.actuallyadditions.redstoneMode.pulse","每个脉冲工作一次","Pulse")
    r.name("info.actuallyadditions.redstoneMode.invalidItem","手持%s右键切换","Right-click with %s to toggle")

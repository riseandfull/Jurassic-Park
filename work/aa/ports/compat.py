"""原实例生效的列表项与现有 1.16 工具注册名。保留 Forge 配置可修改。"""
def install(r):
    settings="de.ellpeck.actuallyadditions.mod.jurassic.LegacySettings"
    r.patch("config/CommonConfig",
        ("        ItemSettings.build();","        ItemSettings.build();\n        "+settings+".build(BUILDER);"),
        ('add("TConstruct:GravelOre");','add("tconstruct:gravel_ore");'))
    r.patch("tile/TileEntityBase",
        ("this.ticksElapsed % 5 == 0) { //TODO was a config TILE_ENTITY_UPDATE_INTERVAL",
         "this.ticksElapsed % "+settings+".updateInterval.get() == 0) {"))
    r.patch("event/CommonEvents",("ConfigBoolValues.DO_SPIDER_DROPS.isEnabled()",settings+".spiderWeb.get()"))
    r.patch("items/ItemWingsOfTheBats",("ConfigBoolValues.DO_BAT_DROPS.isEnabled()",settings+".batWing.get()"))
    r.patch("tile/TileEntityVerticalDigger",
        ("ConfigStringListValues.MINER_EXTRA_WHITELIST.getValue()",settings+".diggerExtra.get()"),
        ("ConfigStringListValues.MINER_BLACKLIST.getValue()",settings+".diggerBlocked.get()"))
    r.patch("items/AllInOneTool",
        ("    private final IItemTier tier;",'''    private final IItemTier tier;
    private boolean extra(net.minecraft.block.BlockState state){
        net.minecraft.util.ResourceLocation name=state.getBlock().getRegistryName();
        return name!=null&&'''+settings+'''.toolExtra.get().contains(name.toString());
    }
    @Override public boolean canHarvestBlock(ItemStack stack,net.minecraft.block.BlockState state){
        if(extra(state))return true;
        ToolType tool=state.getHarvestTool();
        if(tool!=null)return getToolTypes(stack).contains(tool)&&tier.getLevel()>=state.getHarvestLevel();
        return !state.requiresCorrectToolForDrops()||super.canHarvestBlock(stack,state);
    }
    @Override public float getDestroySpeed(ItemStack stack,net.minecraft.block.BlockState state){
        if(extra(state)||state.getHarvestTool()==null)return tier.getSpeed();
        return super.getDestroySpeed(stack,state);
    }'''))
    legacy="de.ellpeck.actuallyadditions.mod.jurassic.LegacyStorage"
    # 旧玩家记录的 ID 是两个 long。损坏的记录不可让整个维度的其余玩家和中继网络丢失。
    r.patch("data/WorldData",
        ("this.laserRelayNetworks.add(network);",legacy+".addNetworks(network,this.laserRelayNetworks);"),
        ('''            UUID id = player.getUUID("UUID");
            CompoundNBT data = player.getCompound("Data");''',
         '''            UUID id = '''+legacy+'''.playerId(player);
            if(id==null||!player.contains("Data",10)&&!player.contains("Tag",10))continue;
            CompoundNBT data = player.getCompound(player.contains("Data",10)?"Data":"Tag");'''))
    r.patch("misc/apiimpl/LaserRelayConnectionHandler",
        ("            pair.readFromNBT(list.getCompound(i));",
         "            if(!"+legacy+".validLink(list.getCompound(i)))continue;\n            pair.readFromNBT(list.getCompound(i));"))
    r.patch("tile/TileEntityLaserRelay",
        ("                    pair.readFromNBT(list.getCompound(i));",
         "                    if(!"+legacy+".validLink(list.getCompound(i)))continue;\n                    pair.readFromNBT(list.getCompound(i));"))
    # 文件中的额外标签只在存回文件时使用，不通过原作者的玩家同步消息转发。
    r.patch("data/PlayerData",
        ("        public UUID id;", """        public UUID id;
        private CompoundNBT originalData = new CompoundNBT();
        public int oldWrenchMode(){
            return originalData.contains("LaserWrenchMode",3)?originalData.getInt("LaserWrenchMode"):-1;
        }
        public CompoundNBT oldBooklet(){
            return originalData.getCompound("BookletData").copy();
        }"""),
        ('''            this.bookGottenAlready = compound.getBoolean("BookGotten");
            this.didBookTutorial = compound.getBoolean("DidTutorial");''',
         '''            if(savingToFile)this.originalData=compound.copy();
            this.bookGottenAlready = compound.getBoolean(compound.contains("BookGotten",99)?"BookGotten":"BookGottenAlready");
            this.didBookTutorial = compound.getBoolean(compound.contains("DidTutorial",99)?"DidTutorial":"BookAlreadyOpened");'''),
        ('            compound.putBoolean("BookGotten", this.bookGottenAlready);',
         '''            if(savingToFile)compound.merge(this.originalData);
            compound.putBoolean("BookGotten", this.bookGottenAlready);'''),
        ('            compound.put("Bookmarks", this.saveBookmarks());',
         '''            ListNBT savedBookmarks=this.saveBookmarks();
            if(savingToFile){
                // 开发版旧接口没有恢复 IBookletPage 的代码。未解析的标识符仍要保留。
                ListNBT old=this.originalData.getList("Bookmarks",8);
                for(int i=0;i<old.size();i++){
                    if(i>=savedBookmarks.size())savedBookmarks.add(old.get(i));
                    else if(this.bookmarks[i]==null)savedBookmarks.set(i,old.get(i));
                }
            }
            compound.put("Bookmarks",savedBookmarks);'''))
    r.patch("network/PacketHandler",
        ('''        World world = context.getSender().getServer().getLevel(RegistryKey.create(Registry.DIMENSION_REGISTRY, new ResourceLocation(compound.getString("World"))));
        PlayerEntity player = world.getServer().getPlayerList().getPlayer(compound.getUUID("UUID"));''',
         '''        PlayerEntity player=context.getSender();
        if(player==null||!compound.hasUUID("UUID")||!player.getUUID().equals(compound.getUUID("UUID")))return;'''),
        ("            WorldData.get(world).setDirty();","            PlayerData.playerWorld(player).setDirty();"))
    r.patch("config/CommonConfig",
        ("public static ForgeConfigSpec.BooleanValue LASER_RELAY_LOSS;", """public static ForgeConfigSpec.BooleanValue LASER_RELAY_LOSS;
        public static ForgeConfigSpec.ConfigValue<java.util.List<? extends String>> REPAIRER_EXTRA;
        public static ForgeConfigSpec.ConfigValue<java.util.List<? extends String>> SPAWNER_BLACKLIST;"""),
        ('.define("laserRelayLoss", true);','''.define("laserRelayLoss", true);
            REPAIRER_EXTRA=BUILDER.comment("可额外放入物品修复机的工具注册名。包含原包匠魂工具及其 1.16 名称。")
                .defineList("repairerExtraWhitelist",java.util.Arrays.asList(
                    "tconstruct:pickaxe","tconstruct:hand_axe","tconstruct:mattock","tconstruct:sword",
                    "tconstruct:sledge_hammer","tconstruct:excavator","tconstruct:broad_axe","tconstruct:cleaver",
                    "jurassic_tconstruct:shovel","jurassic_tconstruct:mattock","jurassic_tconstruct:broadsword",
                    "jurassic_tconstruct:longsword","jurassic_tconstruct:frypan","jurassic_tconstruct:battlesign",
                    "jurassic_tconstruct:excavator","jurassic_tconstruct:lumberaxe","jurassic_tconstruct:rapier"),v->v instanceof String);
            SPAWNER_BLACKLIST=BUILDER.comment("刷怪笼转换器禁止捕获的生物。玩家与首领另行排除。")
                .defineList("spawnerChangerBlacklist",java.util.Collections.singletonList("minecraft:iron_golem"),v->v instanceof String);'''))
    # 玩家领取记录与维度无关，不能换一次维度又得到一本手册。
    r.patch("data/PlayerData",
        ("    public static PlayerSave getDataFromPlayer(PlayerEntity player) {", """    public static WorldData playerWorld(PlayerEntity player){
        return WorldData.get(player.level.isClientSide||player.getServer()==null?player.level:player.getServer().overworld());
    }

    public static PlayerSave getDataFromPlayer(PlayerEntity player) {"""),
        ("WorldData worldData = WorldData.get(player.getCommandSenderWorld());","WorldData worldData=playerWorld(player);"),
        ("for (int i = 0; i < bookmarks.size(); i++) {","for (int i=0;i<Math.min(this.bookmarks.length,bookmarks.size());i++){"))
    r.patch("event/CommonEvents",
        ("WorldData.get(event.getPlayer().getCommandSenderWorld()).setDirty();","PlayerData.playerWorld(event.getPlayer()).setDirty();"),
        ('''String name = event.getCrafting().getItem().getRegistryName().toString();
                if (name != null && name.toLowerCase(Locale.ROOT).contains(ActuallyAdditions.MODID)) {''',
         '''net.minecraft.util.ResourceLocation name=event.getCrafting().getItem().getRegistryName();
                if(name!=null&&ActuallyAdditions.MODID.equals(name.getNamespace())&&!(event.getPlayer() instanceof net.minecraftforge.common.util.FakePlayer)){'''))

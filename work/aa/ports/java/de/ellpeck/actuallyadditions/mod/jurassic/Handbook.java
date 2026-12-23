package de.ellpeck.actuallyadditions.mod.jurassic;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import de.ellpeck.actuallyadditions.mod.ActuallyAdditions;
import de.ellpeck.actuallyadditions.mod.crafting.*;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundNBT;
import de.ellpeck.actuallyadditions.mod.network.*;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.*;
import net.minecraft.item.crafting.*;
import net.minecraft.util.*;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.api.distmarker.*;
import net.minecraftforge.registries.ForgeRegistries;
import java.util.*;

/** 双页物品手册。配方从当前世界读取，数据包重载后重新打开即可更新。 */
@OnlyIn(Dist.CLIENT)
public final class Handbook extends Screen {
    private static final ResourceLocation BOOK=new ResourceLocation(ActuallyAdditions.MODID,"textures/gui/booklet/gui_booklet.png");
    private static final int INK=0x332D29,LINK=0x214572,ACCENT=0x994817;
    private static final Map<String,String> HELP=new LinkedHashMap<>();
    private static int nextRequest;
    private final int request=++nextRequest;
    private boolean personal,restorePending,requested;
    static {
        note("主世界石层，Y 0 至 44。挖到矿石后用熔炉烧成焦黑石英。粉碎后能获得两份粉。","black_quartz_ore");
        note("可烧炼矿石，或将煤炭和下界石英一起合成。用于外壳、线圈和机器。","black_quartz");
        note("与机器紧挨放置。煤炭可持续 1600 刻，每刻 30 CF。也可用普通熔炉燃料。","coal_generator");
        note("对墙供电，把红石等材料扔在墙前。用红石火把右键切换脉冲模式，每次通电后延迟 10 刻发射。用 11 号唱片右键 500 次可解锁三格随机转换，空透镜槽时生效。","atomic_reconstructor");
        note("把红石粉、铁、青金石、钻石、煤或绿宝石放在原子再构机射线路径上。","restonia_crystal","enori_crystal","palis_crystal","diamatine_crystal","void_crystal","emeradic_crystal");
        note("铁矿石产出两份铁粉，另有 20% 概率出金粉。每槽每刻消耗 40 CF。","crusher");
        note("左右两组槽分别处理矿物，每批 150 刻。开启自动平分可均匀分配同种材料。","crusher_double");
        note("两条独立熔炼线。每槽消耗 25 CF/刻，80 刻完成一批。可开启自动平分。","powered_furnace");
        note("野生油菜长在草地。把种子播在耕地上，收获的油菜可压榨。吃种子可能导致反胃。","wild_canola","canola","canola_seeds");
        note("投入一份油菜，每刻消耗 35 CF，30 刻得到 80 mB 菜籽油。接入发酵桶可精制。","canola_press");
        note("每批 80 mB 菜籽油，发酵 100 刻得到同量精制菜籽油。无需供电。","fermenting_barrel");
        note("50 mB 精制油可发电 100 刻，每刻 76 CF。可用菜籽油、晶化油或充能油，产量各异。","oil_generator");
        note("主机四面各隔两格空气摆一个展示台，保持同一高度。给四个台座分别供电。","empowerer","display_stand");
        note("每座展示台放一个焦黑石英并供电，单颗水晶每座耗 50000 CF，历时 10 秒。也可翻页查看其他材料。","empowered_restonia_crystal","empowered_enori_crystal","empowered_palis_crystal","empowered_diamatine_crystal","empowered_void_crystal","empowered_emeradic_crystal");
        note("装在原子再构机上。射线最多前进 15 格，每经过一格消耗 150 CF，对格内生物造成 20 点伤害。","lens_of_certain_death");
        note("危险！射线接触方块会发生威力 10 的爆炸，破坏方块并可能起火。请让建筑和生物远离目标。至少蓄能 251000 CF 才能发射。","lens_of_detonation");
        note("装入原子再构机后对沿途生物造成玩家攻击伤害。每个目标另耗 2500 CF。","lens_of_the_killer");
        note("装到原子再构机上。每次照射可使羊毛、玻璃等变为下一种颜色，保留整叠物品和命名。","lens_of_color");
        note("放下单件带附魔的物品和一本书，射线会将一个附魔转移到书上。","lens_of_disenchanting");
        note("用再构机照射石头或下界岩，可随机得到矿石。主世界矿石中也有焦黑石英。","lens_of_the_miner");
        note("将四粒油菜种子分别放在展示台上，中央放晶化油菜种子。每座耗电 1000 CF。","empowered_canola_seed");
        note("用激光扳手依次右击同类型中继器。默认距离 15 格，再点同一对端点断开。","laser_wrench","laser_relay","laser_relay_fluids","laser_relay_item","laser_relay_advanced","laser_relay_extreme","laser_relay_item_advanced");
        note("用指南针右击，在双向、仅输出、仅输入间切换。中继器要紧贴机器。","laser_relay","laser_relay_advanced","laser_relay_extreme","laser_relay_fluids");
        note("每次最多传 1000 CF，默认损耗 5%。","laser_relay");
        note("每次最多传 10000 CF，默认损耗 8%。","laser_relay_advanced");
        note("每次最多传 100000 CF，默认损耗 10%。","laser_relay_extreme");
        note("两端规格不同，取较低上限和较高损耗。多台接收机共用输入端额度。","laser_relay","laser_relay_advanced","laser_relay_extreme");
        note("把物品接口紧贴本地中继器，箱子紧贴远端中继器。指南针右击中继器提高优先级，潜行右击降低。","laser_relay_item","laser_relay_item_advanced","item_interface");
        note("右击打开筛选。左侧限制送入箱子的物品，右侧限制从箱子取出的物品。","laser_relay_item_advanced");
        note("同一箱子贴着多个中继器时，只能从优先级最高的一条路径访问。高级中继器默认高 10 级。","laser_relay_item","laser_relay_item_advanced","item_interface");
        note("物品接口只应贴一个物品中继器。管道从接口侧操作远端库存，两端的过滤条件都要满足。","item_interface","hopping_item_interface");
        note("每 10 刻从上方容器抽取至多 4 件，再向出口送出至多 4 件。上方无容器时，每 20 刻检查掉落物。红石信号可暂停传输。","hopping_item_interface");
        note("仅输入模式会主动抽取相邻储罐的液体。其他模式需要泵或机器主动送入。","laser_relay_fluids");
        note("放入电池或其他可充电物品。连接发电机，等电量充满后再取出。","energizer");
        note("右键目标容器或机器，再用连接器右键幻灵接口。背包悬停查看坐标，潜行对空右键清除。","phantom_connector");
        note("用幻灵连接器绑定 16 格内的目标，用管道连接接口即可远程传输。上方叠加增幅器可延长距离。","phantom_itemface","phantom_liquiface","phantom_energyface","phantom_redstoneface");
        note("放在幻灵接口或玩家接口正上方。每个增幅器都能使距离翻倍，最多叠三层。","phantom_booster");
        note("用连接器绑定三格内的目标。右键打开物品栏，点击方向按钮指定放置面。可切成红石脉冲模式。","phantom_placer");
        note("用连接器选定要破坏的方块，再点破坏器。掉落物收入九格物品栏。上方可叠三层增幅器。","phantom_breaker");
        note("在中继器上右键安装。扩大到 35 格时，连接两端都需要安装。潜行空手右键取回。","laser_upgrade_range");
        note("没有记录端点时，潜行右击空气依次切换隐藏、只在主手持扳手时显示、始终显示。设置随玩家保存。已有端点时会先清除记录。","laser_wrench");
        note("在一条连接的两端各装一个可隐藏光束。戴工程师护目镜看到微弱光束。潜行空手右击取回。","laser_upgrade_invisibility");
        note("把带电物品放入放电器，电量将转移至旁边的用电设备。","enervator");
        for(DyeColor color:DyeColor.values())
            note("先充电，潜行右键装升级。按命中面开采，潜行只挖一格。用染料改色时保留电量、命名和升级。","drill_"+color.getName());
        note("手钻速度升级需逐级安装。保留低级升级才能启用更高一级，速度越快越耗电。","drill_upgrade_speed","drill_upgrade_speed_ii","drill_upgrade_speed_iii");
        note("安装 3×3 后沿命中面扩挖。再装 5×5 可扩大范围。潜行可只挖中心一格。","drill_upgrade_three_by_three","drill_upgrade_five_by_five");
        note("时运Ⅱ需要同时装入时运Ⅰ。若装有精准采集升级，采掘时优先精准采集。","drill_upgrade_silk_touch","drill_upgrade_fortune","drill_upgrade_fortune_ii");
        note("把放置卡放进一个快捷栏，选中后对空右键绑定。把卡装入手钻，在原槽放入方块。用手钻右键即可放置。","drill_upgrade_block_placing");
        note("手持探测器右键一名未潜行玩家，再右键玩家接口绑定。对方可先潜行取消探测。","player_probe");
        note("放下后自动绑定自己。32 格内可以用管道访问背包，通电可为背包中的设备充电。","player_interface");
        note("潜行右键切换自动充电。开启后为背包里其他可充电设备充电，手持时也可工作。","single_battery","double_battery","triple_battery","quadruple_battery","quintuple_battery");
        note("随身携带时吸引五格内的掉落物。潜行暂停，潜行右键切换开关。吸引一件物品消耗 10 CF。","ring_of_magnetizing");
        note("主手握住时催长周围植物，每 30 刻尝试一次。潜行可暂停。","ring_of_growth");
        note("主手握住时清除周围的水和岩浆。每格水消耗 350 CF，岩浆消耗 700 CF。潜行可暂停。","ring_of_liquid_banning");
        note("对准落脚处右键传送，目标位置需有容身空间。传送消耗 200 CF，另每格距离消耗 200 CF。","teleport_staff");
        note("对准水源使用空木碗可取水。对方块表面使用水碗可把水放回。","water_bowl");
        note("主手持锄头耕作草方块有机会得到蚯蚓。用它照料周围 3×3 耕地，不能挨得太近。","worm");
        note("喂食器检查五格内的动物，2 至 29 只时约每五秒随机选一只。请放入对应的繁殖饲料。","feeder");
        note("手持右键打开。24 个样品格用于扩充白名单或黑名单，把设置好的过滤卡放进机器的样品槽。","filter");
        note("把刷怪笼转换器用于目标生物以记录类型，再对原版刷怪笼使用。铁傀儡在默认黑名单内。","spawner_changer");
        note("右击使用，将经验转回人物。潜行时可一次使用一整叠。","solidified_experience");
        note("右键打开随身工作台。可以在没有工作台方块时进行 3×3 合成，关闭后材料退回。","crafter_on_a_stick");
        note("潜行右键选取填充材料。在第一角按住右键，瞄准另一角后松开。主手持有时逐格放置，每格消耗 1500 CF 和一份材料。切换快捷栏可中断。","handheld_filler");
        note("长按右键清理身边的杂草。高级型号可同时清理树叶。","leaf_blower","advanced_leaf_blower");
        note("在水边找野生水稻。三粒稻米沿工作台对角线排成一排可制三张纸，其他摆法得两份米面团。","wild_rice","rice","rice_seeds");
        note("在草地找野生亚麻并收获种子。在耕地上播种，成熟后可收集线。","wild_flax","flax_seeds");
        note("在草地收获野生咖啡。播种要用咖啡种子。咖啡豆可直接吃，也能放入咖啡机。","wild_coffee","coffee_seeds","coffee_beans");
        note("加入 8 粒咖啡豆、500 mB 水和空杯。糖使人加速，牛奶降一级并延长两分钟。","coffee_machine","empty_cup","coffee_cup");
        note("三粒稻米错开摆放可得米面团，斜排则变成纸。四份米面团围绕水桶或水瓶可合成四个米制黏液球。","rice_dough","rice_slimeball");
        note("用餐后返还一只碗。背包没有空位时，留意身边掉落的餐具。","pumpkin_stew","spaghetti");
        note("喝完后返还一个玻璃瓶。","carrot_juice");
        note("吃完后返还一个纸筒，可以再次装薯条。","french_fries","fish_n_chips");
        note("可在村庄的果酱商人处购买。每种果酱各有两种效果。","jam_cu_ba_ra","jam_gra_ki_ba","jam_pl_ap_le","jam_ch_ap_ci","jam_ho_me_ki","jam_pi_co");
        note("将刀和食材一起放上工作台。每次合成消耗一点耐久，菜刀共可用一百次。","knife","knife_blade","knife_handle");
        note("每页有 117 格。相邻等级可用对应升级器原地升级，储物箱保留器可保护物品。","small_crate","medium_crate","large_crate","crate_keeper","chest_to_crate_upgrade","small_to_medium_crate_upgrade","medium_to_large_crate_upgrade");
        note("每 8 点经验可固化一份。用按钮存入，也能收集周围五格内的经验球。通红石后暂停收集。","xp_solidifier");
        note("自动向下开采。普通模式每块 1500 CF，矿石模式每块 7500 CF。顶部增幅器扩大范围。","vertical_digger");
        note("给烟花盒供电，每发 300 CF。可调节爆炸数、飞行时间、闪烁、颜色和五种图案的权重。","firework_box");
        note("手持红石火把右键切换脉冲模式。开启后每次从无信号到有信号触发一次，延迟 10 刻。持续通电不会重复。","breaker","placer","dropper","fluid_collector","fluid_placer","long_range_breaker","ranged_collector","firework_box","phantom_breaker","phantom_placer");
        note("在左边设置样品，右边收集六格内掉落物。白名单仅收取匹配项，黑名单排除匹配项。","ranged_collector");
        note("28 格旅行袋。左侧开关控制自动收取，手持时暂停。手持袋子对容器使用可将物品转入容器。","travelers_sack");
        note("物品放入红叉格后立即销毁。自动销毁默认关闭，建议先设白名单并放入样品，再开启。","void_sack");
        note("放在无遮挡的露天位置。白天每刻发出 8 CF，从底面或侧面输出。","solar_panel");
        note("放在水面，用上方容器收取渔获。通红石信号会暂停工作。","fishing_net");
        note("4 份同种食物或植物加菜刀制成 8 份食物泥。默认排除咖啡杯。将 10 份食物泥投入堆肥箱可得 10 份肥料。","mashed_food","fertilizer");
        note("手持肥料右击作物，或让发射器朝向作物并给它红石脉冲。作物已经成熟时，肥料留在发射器里。","fertilizer");
        note("右键投入 10 份食物泥或 20 粒油菜种子，等待 150 秒。空手潜行右键退料。","compost");
        note("20 粒油菜种子堆肥制成一份生物质，放进熔炉可制生物煤。","biomass","biocoal");
        note("左槽放入可修复工具，每两刻消耗 3000 CF 修复一点耐久，修好后从右槽取出。","item_repairer");
        note("携带时可双击跳跃起飞。离开地面时请勿丢弃翅膀。","wings_of_the_bats");
        for(String kind:"speed haste strength jump_boost regeneration resistance fire_resistance water_breathing invisibility night_vision".split(" ")){
            note("主手握住时生效。放在通电展示台上时，给 16 格范围内的一名生物施加效果，消耗 325 CF/刻。","ring_of_"+kind);
            note("放在背包中即可生效。放在通电展示台上时，给 96 格范围内的生物施加效果，消耗 325 CF/刻。","advanced_ring_of_"+kind);
        }
        note("手持基础指环，或将高级指环放在背包中。放上展示台可向周围生物提供效果。","ring");
        note("左侧抽取，右侧送出。输入起点、终点后按回车。0 至 1 表示第一格，终点 0 表示末尾。","inputter");
        note("左右两组各 12 个样品格，放置物品复制样品，空手点击清除。两侧可分别设置黑白名单。","inputter_advanced");
        note("在海洋 Y25 至 45 寻找升起的气泡。右键打开箱子即可收集宝物，直接挖掘无掉落。","treasure_chest");
        note("驯服的猫偶尔掉落毛球。右键拆开可得到线、鱼、矿物等随机物品。","hairy_ball");
        note("需要末影合金粒。使用时在身边产生一次小爆炸，远离建筑与同伴。","resonant_rice");
        for(String id:new String[]{"emerald","obsidian","quartz","restonia","palis","diamatine","void","emeradic","enori"})
            note("镐、斧、剑、锹、锄五件合一，右键锄地，潜行右键修路，可以用同种材料在铁砧修复。",id+"_aiot");
        note("食用后获得力量 10 秒和抗火 30 秒，返还玻璃瓶。","jam_cu_ba_ra");
        note("食用后获得夜视 10 秒和水下呼吸 30 秒，返还玻璃瓶。","jam_gra_ki_ba");
        note("食用后失明 10 秒，获得急迫 30 秒，返还玻璃瓶。","jam_pl_ap_le");
        note("食用后获得生命恢复 10 秒和速度 30 秒，返还玻璃瓶。","jam_ch_ap_ci");
        note("食用后获得生命恢复 10 秒和隐形 30 秒，返还玻璃瓶。","jam_ho_me_ki");
        note("食用后反胃 10 秒，获得速度 30 秒，返还玻璃瓶。","jam_pi_co");
        note("与果酱商人交易获得。食用后获得生命恢复 10 秒和水下呼吸 30 秒，返还玻璃瓶。","jam_ho_me_co");
        note("果酱商人的工作站。放置者可翻到指定条目，点击下方保存。其他玩家右键可查看。","booklet_stand");
        note("右键起名，回车保存。可尝试 Pink Fluffy Unicloud 或 ellpeck 等名称，看看云朵会发生什么变化。","smiley_cloud");
        note("旗帜加此物可印上专属图案，可再放一份染料。会消耗图案材料。成品可与盾牌合成。","drill_white","phantom_connector","leaf_blower");
        note("输入中文名或英文注册名筛选，回车结束输入。按 U 查用途，按 R 看配方，点击材料可追溯来源。","booklet");
        note("打开手册后开始常规进度。潜行右击本模组方块可直接打开对应条目，也计入打开手册 50 次的进度。","booklet");
        note("关书后会记住所在页和搜索词。讲台和 JEI 打开的页面不会改变个人阅读位置。","booklet");
        note("首次合成燃煤发电机后，合成原子再构机并拾取基础水晶即可继续解锁充能台。单次拾取一整叠水晶也只累计一次。","atomic_reconstructor");
    }
    private static void note(String text,String... ids){for(String id:ids)HELP.merge(id,text,(a,b)->a+b);}
    private boolean stand,editable;
    private long standPos;
    private int savedAt=-100;
    static void openStand(long pos,boolean edit,String id,int page){
        Item item=id.isEmpty()?null:ForgeRegistries.ITEMS.getValue(new ResourceLocation("actuallyadditions",id));
        Handbook book=new Handbook(item);
        book.stand=true;book.editable=edit;book.standPos=pos;
        book.openPage(book.current,page);
        Minecraft.getInstance().setScreen(book);
    }
    private Screen recipeParent;
    static void openFromRecipe(Item target,int index){
        Handbook book=new Handbook(target);
        book.recipeParent=Minecraft.getInstance().screen;
        if(index>=0){book.switchMode(true);book.setChapter(index,false);}
        Minecraft.getInstance().setScreen(book);
    }
    @Override public void onClose(){
        if(recipeParent==null){super.onClose();return;}
        Screen previous=recipeParent;
        recipeParent=null;
        Minecraft.getInstance().setScreen(previous);
    }
    public static void open(Item item){
        Handbook book=new Handbook(item);
        book.personal=true;book.restorePending=item==null;
        if(item!=null&&Archive.chapter(item)>=0)book.switchMode(true);
        Minecraft.getInstance().setScreen(book);
    }

    private boolean archive;
    private int chapter,leaf,leafCount=1;
    private final List<Integer> chapterList=new ArrayList<>();
    private final Deque<Integer> history=new ArrayDeque<>();
    private CompoundNBT bookmarks;
    private String tip;
    static void receiveBookmarks(CompoundNBT tag){
        Screen screen=Minecraft.getInstance().screen;
        if(!(screen instanceof Handbook))return;
        Handbook book=(Handbook)screen;
        if(book.stand||tag.contains("Request",3)&&tag.getInt("Request")!=book.request)return;
        book.bookmarks=tag;
        if(book.restorePending&&tag.contains("Resume",10)){
            book.restorePending=false;
            book.restore(tag.getCompound("Resume"));
        }
    }
    private static int savedKey(CompoundNBT entry){
        int key=entry.getInt("Page"),idx=BookChapters.index(entry.getString("Chapter"));
        return key>=Ribbons.CHAPTER&&idx>=0?Ribbons.CHAPTER+16*idx+key%16:key;
    }
    private void restore(CompoundNBT entry){
        if(entry.isEmpty())return;
        String path=entry.getString("Item");
        if(!path.matches("[a-z0-9_./-]+"))return;
        Item item=ForgeRegistries.ITEMS.getValue(new ResourceLocation(ActuallyAdditions.MODID,path));
        if(!contents.contains(item))return;
        int key=savedKey(entry);
        switchMode(key>=Ribbons.CHAPTER);
        String query=entry.getString("SearchWord");
        if(!query.isEmpty())filter(query);
        if(!query.isEmpty()&&(archive?chapterList.isEmpty():shown.isEmpty()))return;
        openPage(item,key);
        if(archive&&Archive.ENTRIES.get(chapter).contains(item))current=item;
        trail.clear();history.clear();
    }
    @Override public void removed(){
        super.removed();
        if(!personal||restorePending||current==null||minecraft.player==null||minecraft.getConnection()==null)return;
        CompoundNBT data=new CompoundNBT(),entry=new CompoundNBT();
        entry.putString("Item",id(current));entry.putInt("Page",pageKey());entry.putString("SearchWord",search);
        data.put("Save",entry);
        PacketHandler.sendToServer(new PacketClientToServer(data,Ribbons.EDIT));
    }
    private int pageKey(){
        return archive?Ribbons.CHAPTER+chapter*16+Math.min(leaf,15):(uses?USES:0)+recipeIndex;
    }
    private void openPage(Item item,int key){
        if(key>=Ribbons.CHAPTER){
            int index=(key-Ribbons.CHAPTER)/16;
            if(index<Archive.ENTRIES.size()){
                switchMode(true);setChapter(index,false);leaf=(key-Ribbons.CHAPTER)%16;return;
            }
        }
        switchMode(false);select(item,true);
        restoreRecipe(key);
    }
    private void switchMode(boolean books){
        if(books&&Archive.ENTRIES.isEmpty())return;
        if(archive==books)return;
        focus=false;archive=books;search="";page=0;
        if(books){
            Item item=current;filter("");
            int index=Archive.chapter(item);
            if(index>=0){setChapter(index,false);current=item;}
        }else{
            shown.clear();shown.addAll(contents);select(current,false);
        }
    }
    private void setChapter(int index,boolean keep){
        if(index<0||index>=Archive.ENTRIES.size())return;
        if(keep&&index!=chapter){if(history.size()>=50)history.removeFirst();history.addLast(chapter*16+leaf);}
        if(!chapterList.contains(index)){search="";chapterList.clear();for(int i=0;i<Archive.ENTRIES.size();i++)chapterList.add(i);}
        chapter=index;page=chapterList.indexOf(index)/6;
        current=Archive.ENTRIES.get(index).icon();leaf=0;recipeIndex=0;
    }
    private void back(boolean exit){
        if(archive){
            if(history.isEmpty())switchMode(false);
            else{int key=history.removeLast();setChapter(key/16,false);leaf=key%16;}
        }else if(!trail.isEmpty()){
            Visit previous=trail.removeLast();
            select(previous.item,false);restoreRecipe(previous.key);
        }else if(uses)switchRecipe(false);
        else if(exit)onClose();
    }
    private void renderChapter(MatrixStack m){
        Archive.Entry entry=Archive.ENTRIES.get(chapter);
        List<net.minecraft.util.IReorderingProcessor> lines=font.split(new StringTextComponent(entry.text),112);
        int perPage=11;
        int textPages=Math.max(1,(lines.size()+perPage-1)/perPage);
        leafCount=textPages+(entry.image.isEmpty()?0:1);
        leaf=Math.min(leaf,leafCount-1);
        center(m,font.plainSubstrByWidth(entry.title,115),206,14,LINK);
        fill(m,left+151,top+26,left+263,top+27,0x60305080);
        if(leaf<textPages){
            for(int n=0;n<perPage&&leaf*perPage+n<lines.size();n++)
                font.draw(m,lines.get(leaf*perPage+n),left+151,top+31+n*10,INK);
        }else{
            RenderSystem.color4f(1,1,1,1);
            minecraft.getTextureManager().bind(new ResourceLocation("actuallyadditions","textures/gui/booklet/page_"+entry.image+".png"));
            blit(m,left+149,top+29,12F,12F,117,116,256,256);
        }
        center(m,leafCount==1?"原版资料":"<   "+(leaf+1)+" / "+leafCount+"   >",206,145,ACCENT);
    }
    private void tab(MatrixStack m,String name,int x,boolean on,int mx,int my){
        fill(m,left+x,top+183,left+x+51,top+200,on?0xff754029:inside(x,183,51,17,mx,my)?0xff486c84:0xff26445b);
        center(m,name,x+25,187,0xfff8e4);
    }
    private void footer(MatrixStack m,int mx,int my){
        tab(m,"本版配方",10,!archive,mx,my);
        tab(m,"旧版章节",220,archive,mx,my);
        if(inside(220,183,51,17,mx,my))tip="原版 r59 的资料。操作和数值以本版配方为准。";
        if(stand)return;
        for(int i=0;i<Ribbons.MAX;i++){
            int x=69+18*i;
            boolean over=inside(x,182,17,18,mx,my);
            fill(m,left+x,top+182,left+x+17,top+200,over?0xffbb8b48:0xff524536);
            CompoundNBT b=bookmarks==null?new CompoundNBT():bookmarks.getCompound(Integer.toString(i));
            String saved=b.getString("Item");
            if(saved.isEmpty()){
                center(m,bookmarks==null?"·":"+",x+8,187,0xf4dab7);
                if(over)tip=bookmarks==null?"正在同步书签":"点击保存当前页";
            }else{
                Item item=ForgeRegistries.ITEMS.getValue(new ResourceLocation("actuallyadditions",saved));
                if(item==null)continue;
                itemRenderer.renderAndDecorateItem(new ItemStack(item),left+x,top+183);
                if(over){
                    int key=b.getInt("Page"),idx=(key-Ribbons.CHAPTER)/16;
                    String info=key>=Ribbons.CHAPTER&&idx<Archive.ENTRIES.size()?Archive.ENTRIES.get(idx).title+" 第 "+(key%16+1)+" 页":title(item)+(key>=USES?" · 用途":"");
                    tip=info+"  ·  单击打开，Shift 单击删除";
                }
            }
        }
    }
    private void bookmark(int index,boolean erase){
        if(bookmarks==null||index<0||index>=Ribbons.MAX)return;
        CompoundNBT b=bookmarks.getCompound(Integer.toString(index));
        if(!erase&&!b.isEmpty()){
            Item item=ForgeRegistries.ITEMS.getValue(new ResourceLocation("actuallyadditions",b.getString("Item")));
            if(item!=null)openPage(item,savedKey(b));
            return;
        }
        CompoundNBT change=new CompoundNBT();
        change.putInt("Slot",index);change.putString("Item",erase?"":id(current));change.putInt("Page",erase?0:pageKey());
        PacketHandler.sendToServer(new PacketClientToServer(change,Ribbons.EDIT));
    }
    final List<Item> contents=new ArrayList<>(),shown=new ArrayList<>();
    final Map<Item,List<IRecipe<?>>> recipes=new HashMap<>();
    private static final int USES=Ribbons.USES;
    private static final class Visit {
        final Item item;final int key;
        Visit(Item item,int key){this.item=item;this.key=key;}
    }
    final Deque<Visit> trail=new ArrayDeque<>();
    final Map<Item,List<IRecipe<?>>> usage=new HashMap<>();
    boolean uses;
    private List<IRecipe<?>> currentRecipes(){
        return (uses?usage:recipes).getOrDefault(current,Collections.emptyList());
    }
    private void switchRecipe(boolean showUses){
        uses=showUses;recipeIndex=0;
    }
    private void restoreRecipe(int key){
        uses=key>=USES&&key<Ribbons.CHAPTER;
        int restored=uses?key-USES:key;
        recipeIndex=Math.min(Math.max(0,restored),Math.max(0,currentRecipes().size()-1));
    }
    private static List<Ingredient> inputs(IRecipe<?> r){
        if(r instanceof Workshop.Mash)return ((Workshop.Mash)r).handbook();
        if(r instanceof LaserRecipe)return Collections.singletonList(((LaserRecipe)r).getInput());
        if(r instanceof CrushingRecipe)return Collections.singletonList(((CrushingRecipe)r).getInput());
        if(r instanceof EmpowererRecipe){
            EmpowererRecipe e=(EmpowererRecipe)r;
            return Arrays.asList(Ingredient.EMPTY,e.getStandOne(),Ingredient.EMPTY,e.getStandTwo(),e.getInput(),e.getStandThree(),Ingredient.EMPTY,e.getStandFour(),Ingredient.EMPTY);
        }
        return r.getIngredients();
    }
    Item current;
    int page,recipeIndex,age;
    String search="";
    boolean focus;
    ItemStack hover=ItemStack.EMPTY;
    private int left,top;
    private Handbook(Item target){
        super(new StringTextComponent("实用拓展手册"));
        Map<String,Item> ordered=new TreeMap<>();
        for(Item item:ForgeRegistries.ITEMS){
            ResourceLocation id=item.getRegistryName();
            if(id!=null && ActuallyAdditions.MODID.equals(id.getNamespace()))ordered.put(id.getPath(),item);
        }
        for(String key:HELP.keySet())if(ordered.containsKey(key))contents.add(ordered.remove(key));
        contents.addAll(ordered.values());
        shown.addAll(contents);
        for(IRecipe<?> r:Minecraft.getInstance().level.getRecipeManager().getRecipes()){
            if(!r.getId().getNamespace().equals(ActuallyAdditions.MODID))continue;
            if(!(r instanceof ICraftingRecipe||r instanceof AbstractCookingRecipe||r instanceof LaserRecipe||r instanceof CrushingRecipe||r instanceof EmpowererRecipe))continue;
            ItemStack stack=r.getResultItem();
            if(stack.isEmpty())continue;
            recipes.computeIfAbsent(stack.getItem(),k->new ArrayList<>()).add(r);
            if(r instanceof CrushingRecipe){
                ItemStack extra=((CrushingRecipe)r).getOutputTwo();
                if(!extra.isEmpty()&&extra.getItem()!=stack.getItem())recipes.computeIfAbsent(extra.getItem(),k->new ArrayList<>()).add(r);
            }
            // 同一配方里多格使用相同材料时，只保留一个用途页。标签里的每种候选材料都能反查。
            Set<Item> unique=new HashSet<>();
            for(Ingredient ing:inputs(r))for(ItemStack s:ing.getItems())
                if(!s.isEmpty()&&unique.add(s.getItem()))usage.computeIfAbsent(s.getItem(),k->new ArrayList<>()).add(r);
        }
        for(Map<Item,List<IRecipe<?>>> index:Arrays.asList(recipes,usage))
            for(List<IRecipe<?>> list:index.values())list.sort(Comparator.comparing(a->a.getId().toString()));
        if(contents.isEmpty())return;
        current=contents.get(0);
        if(contents.contains(target))current=target;
        select(current,false);
    }
    private String id(Item item){return item.getRegistryName().getPath();}
    private String title(Item item){return new ItemStack(item).getHoverName().getString();}
    private void filter(String value){
        search=value.length()>36?value.substring(0,36):value;
        String q=search.trim().toLowerCase(Locale.ROOT);
        if(archive){
            chapterList.clear();
            for(int i=0;i<Archive.ENTRIES.size();i++)if(Archive.ENTRIES.get(i).match(q))chapterList.add(i);
            page=0;if(!chapterList.isEmpty())setChapter(chapterList.get(0),false);
            return;
        }
        shown.clear();
        for(Item item:contents)if(id(item).contains(q)||title(item).toLowerCase(Locale.ROOT).contains(q))shown.add(item);
        page=0;
        if(!shown.isEmpty())select(shown.get(0),false);
    }
    private void select(Item item,boolean keep){
        if(!contents.contains(item))return;
        if(keep&&item!=current){if(trail.size()>=50)trail.removeFirst();trail.addLast(new Visit(current,pageKey()));}
        if(!shown.contains(item)){shown.clear();shown.addAll(contents);search="";}
        current=item;switchRecipe(false);page=shown.indexOf(item)/6;
    }
    @Override protected void init(){
        left=(width-281)/2;top=(height-180)/2;
        if(!stand&&!requested){
            requested=true;
            CompoundNBT tag=new CompoundNBT();tag.putInt("Request",request);tag.putBoolean("Resume",restorePending);
            PacketHandler.sendToServer(new PacketClientToServer(tag,Ribbons.EDIT));
        }
    }
    @Override public boolean isPauseScreen(){return false;}
    @Override public void tick(){age++;}
    int pages(){return Math.max(1,((archive?chapterList.size():shown.size())+5)/6);}
    private void turn(int step){
        if(archive){
            if(!chapterList.isEmpty())setChapter(chapterList.get(Math.floorMod(page+step,pages())*6),true);
            return;
        }
        if(shown.isEmpty())return;
        int next=Math.floorMod(page+step,pages());
        select(shown.get(next*6),true);
    }
    private boolean inside(int x,int y,int w,int h,double mx,double my){return mx>=left+x&&mx<left+x+w&&my>=top+y&&my<top+y+h;}
    private void label(MatrixStack m,String s,int x,int y,int color){font.draw(m,s,left+x,top+y,color);}
    private void center(MatrixStack m,String s,int x,int y,int color){label(m,s,x-font.width(s)/2,y,color);}
    private void icon(MatrixStack m,ItemStack stack,int x,int y,int mx,int my){
        if(stack.isEmpty())return;
        itemRenderer.renderAndDecorateItem(stack,left+x,top+y);
        itemRenderer.renderGuiItemDecorations(font,stack,left+x,top+y);
        if(inside(x,y,16,16,mx,my))hover=stack;
    }
    private void mat(MatrixStack m,Ingredient ingredient,int x,int y,int mx,int my){
        fill(m,left+x-1,top+y-1,left+x+17,top+y+17,0x30476587);
        ItemStack[] stacks=ingredient.getItems();
        if(stacks.length>0)icon(m,stacks[(age/28)%stacks.length],x,y,mx,my);
    }
    @Override public void render(MatrixStack m,int mx,int my,float part){
        renderBackground(m);
        RenderSystem.color4f(1,1,1,1);
        minecraft.getTextureManager().bind(BOOK);
        blit(m,left,top,0F,0F,281,194,512,512);
        hover=ItemStack.EMPTY;tip=null;
        if(current==null)return;
        center(m,archive?"原版资料 · r59":"实 用 拓 展",73,13,LINK);
        fill(m,left+16,top+26,left+129,top+39,focus?0x40357AAC:0x22385678);
        label(m,search.isEmpty()&&!focus?(archive?"搜索旧章节和正文":"搜索物品或注册名"):font.plainSubstrByWidth(search,94,true)+(focus&&age%20<10?"_":""),19,29,LINK);
        label(m,"×",119,29,ACCENT);
        int count=archive?chapterList.size():shown.size();
        for(int n=0;n<6&&page*6+n<count;n++){
            Archive.Entry entry=archive?Archive.ENTRIES.get(chapterList.get(page*6+n)):null;
            Item i=archive?entry.icon():shown.get(page*6+n);
            boolean selected=archive?chapterList.get(page*6+n)==chapter:current==i;
            int y=42+n*18;
            if(selected||inside(15,y,114,18,mx,my))fill(m,left+15,top+y,left+129,top+y+18,selected?0x40D28C43:0x207F9563);
            icon(m,new ItemStack(i),17,y+1,mx,my);
            label(m,font.plainSubstrByWidth(archive?entry.title:title(i),92),36,y+5,selected?ACCENT:INK);
        }
        if(count==0)center(m,"没有匹配结果",73,87,INK);
        label(m,"< 上页",17,156,LINK);center(m,(page+1)+"/"+pages(),72,156,INK);label(m,"下页 >",98,156,LINK);
        if(archive)renderChapter(m);
        else{
        String fullTitle=title(current);
        label(m,font.plainSubstrByWidth(fullTitle,83),151,14,LINK);
        if(inside(151,11,83,14,mx,my))tip=fullTitle;
        boolean onTab=inside(235,10,30,16,mx,my);
        fill(m,left+235,top+11,left+264,top+24,onTab?0x5049789A:0x28347F98);
        center(m,uses?"配方":"用途",249,14,ACCENT);
        if(onTab)tip=uses?"R  查看本物品的制作方法":"U  查询本物品能做什么";
        fill(m,left+151,top+26,left+263,top+27,0x60305080);
        List<IRecipe<?>> all=currentRecipes();
        if(all.isEmpty()){
            icon(m,new ItemStack(current),199,42,mx,my);
            center(m,uses?"暂无配方用途":"获取与用途",206,75,ACCENT);
        }else{
            IRecipe<?> r=all.get(recipeIndex%all.size());
            int columns=r instanceof ShapedRecipe?((ShapedRecipe)r).getWidth():3;
            List<Ingredient> inputs=inputs(r);
            String type=r instanceof LaserRecipe?"原子再构":r instanceof CrushingRecipe?"粉碎":r instanceof EmpowererRecipe?"充能台":r instanceof AbstractCookingRecipe?"熔炼":"工作台";
            for(int n=0;n<inputs.size()&&n<9;n++){
                int col=inputs.size()==1?1:n%columns,row=inputs.size()==1?1:n/columns;
                mat(m,inputs.get(n),155+col*19,31+row*19,mx,my);
            }
            label(m,"→",218,54,ACCENT);
            if(r instanceof CrushingRecipe&&!((CrushingRecipe)r).getOutputTwo().isEmpty()){
                CrushingRecipe crush=(CrushingRecipe)r;
                icon(m,crush.getOutputOne(),238,30,mx,my);
                icon(m,crush.getOutputTwo(),238,54,mx,my);
                center(m,Math.round(crush.getSecondChance()*100)+"%",246,73,ACCENT);
            }else icon(m,r.getResultItem(),238,50,mx,my);
            center(m,type+(all.size()>1?"  < "+(recipeIndex+1)+"/"+all.size()+" >":""),206,89,ACCENT);
        }
        String basic=uses?"点击产物查看获取方法。按 R 返回本物品配方。":"点击材料追溯来源。按 U 查询本物品的用途。";
        String description=HELP.getOrDefault(id(current),basic);
        List<net.minecraft.util.IReorderingProcessor> lines=font.split(new StringTextComponent(description),111);
        int visible=lines.size()>5?4:lines.size();
        for(int n=0;n<visible;n++)font.draw(m,lines.get(n),left+152,top+103+n*10,INK);
        if(lines.size()>5){
            label(m,"悬停阅读完整说明",152,143,LINK);
            if(inside(151,101,113,51,mx,my))tip=description;
        }
        }
        footer(m,mx,my);
        label(m,"< 返回",152,156,!archive&&trail.isEmpty()?0x948874:LINK);
        label(m,"目录",202,156,LINK);label(m,"关闭",241,156,LINK);
        if(stand){
            fill(m,left+82,top+185,left+199,top+200,editable?0xff26445b:0xff4a4a4a);
            center(m,!editable?"仅放置者可保存":age-savedAt<40?"已提交":"保存到手册讲台",140,188,0xffffff);
        }
        if(tip!=null)renderTooltip(m,new StringTextComponent(tip),mx,my);
        else if(!hover.isEmpty())renderTooltip(m,hover,mx,my);
    }
    @Override public boolean mouseScrolled(double mx,double my,double delta){
        restorePending=false;
        if(archive&&inside(145,10,125,145,mx,my))leaf=Math.floorMod(leaf+(delta>0?-1:1),leafCount);
        else if(!archive&&inside(145,10,125,145,mx,my)&&currentRecipes().size()>1)recipeIndex=Math.floorMod(recipeIndex+(delta>0?-1:1),currentRecipes().size());
        else turn(delta>0?-1:1);return true;}
    @Override public boolean mouseClicked(double mx,double my,int button){
        restorePending=false;
        if(button==1){back(true);return true;}
        if(inside(10,183,51,17,mx,my)){switchMode(false);return true;}
        if(inside(220,183,51,17,mx,my)){switchMode(true);return true;}
        if(!stand&&inside(69,182,144,18,mx,my)){bookmark((int)(mx-left-69)/18,hasShiftDown());return true;}
        if(stand&&editable&&inside(82,185,117,15,mx,my)&&current!=null){
            DecorationClient.edit(standPos,false,id(current),pageKey());savedAt=age;return true;
        }
        focus=inside(16,26,113,13,mx,my);
        if(focus){if(inside(115,26,14,13,mx,my))filter("");return true;}
        if(inside(15,42,114,108,mx,my)){
            int idx=page*6+(int)(my-top-42)/18;
            if(archive){if(idx<chapterList.size())setChapter(chapterList.get(idx),true);}
            else if(idx<shown.size())select(shown.get(idx),true);
        }else if(inside(15,151,42,19,mx,my))turn(-1);
        else if(inside(94,151,39,19,mx,my))turn(1);
        else if(inside(151,152,38,18,mx,my))back(false);
        else if(inside(198,151,25,19,mx,my))filter("");
        else if(inside(237,151,30,19,mx,my))onClose();
        else if(archive){if(inside(147,26,119,125,mx,my))leaf=Math.floorMod(leaf+(mx<left+206?-1:1),leafCount);}
        else if(inside(235,10,30,16,mx,my))switchRecipe(!uses);
        else if(inside(155,86,106,16,mx,my)){
            int size=currentRecipes().size();
            if(size>1)recipeIndex=Math.floorMod(recipeIndex+(mx<left+206?-1:1),size);
        }else if(!hover.isEmpty())select(hover.getItem(),true);
        return true;
    }
    @Override public boolean charTyped(char c,int mods){
        if(focus&&c>=32){filter(search+c);return true;}
        return super.charTyped(c,mods);
    }
    @Override public boolean keyPressed(int key,int scan,int mods){
        if(key!=256)restorePending=false;
        if(focus){
            if(key==259){if(!search.isEmpty())filter(search.substring(0,search.length()-1));return true;}
            if(key==256||key==257){focus=false;return true;}
            if(isPaste(key)){filter(search+minecraft.keyboardHandler.getClipboard());return true;}
        }
        if(!archive&&!focus&&(key==85||key==82)){switchRecipe(key==85);return true;}
        if(archive&&(key==263||key==262)){leaf=Math.floorMod(leaf+(key==263?-1:1),leafCount);return true;}
        if(key==263||key==266){turn(-1);return true;}
        if(key==262||key==267){turn(1);return true;}
        if(key==268){filter("");return true;}
        if(key==259){back(false);return true;}
        return super.keyPressed(key,scan,mods);
    }
}

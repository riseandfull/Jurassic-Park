package local.test;

import de.ellpeck.actuallyadditions.mod.tile.*;
import de.ellpeck.actuallyadditions.mod.jurassic.Crates;
import de.ellpeck.actuallyadditions.mod.jurassic.Equipment;
import de.ellpeck.actuallyadditions.mod.jurassic.Workshop;
import de.ellpeck.actuallyadditions.mod.jurassic.Discovery;
import de.ellpeck.actuallyadditions.mod.jurassic.Ribbons;
import de.ellpeck.actuallyadditions.mod.jurassic.WrenchDisplay;
import de.ellpeck.actuallyadditions.mod.jurassic.LegacySettings;
import de.ellpeck.actuallyadditions.mod.data.WorldData;
import de.ellpeck.actuallyadditions.mod.data.PlayerData.PlayerSave;
import de.ellpeck.actuallyadditions.mod.items.DrillItem;
import de.ellpeck.actuallyadditions.mod.items.ItemPhantomConnector;
import de.ellpeck.actuallyadditions.mod.jurassic.Village;
import de.ellpeck.actuallyadditions.mod.jurassic.Decoration;
import de.ellpeck.actuallyadditions.mod.jurassic.Inputter;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.inventory.CraftingInventory;
import net.minecraft.item.crafting.*;
import net.minecraftforge.event.TickEvent;
import net.minecraft.world.GameType;
import net.minecraft.block.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.container.Container;
import net.minecraft.item.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.ListNBT;
import net.minecraft.nbt.StringNBT;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.server.ServerWorld;
import static local.test.Checks.*;

/** 只在隔离世界调用。用真实方块、配方、容器和客户端屏幕验证作者分支。 */
public final class ActuallyChecks {
    static final String AA="actuallyadditions:";
    // 从 r59 旧注册与变种展开，生成规则见 work/r7/swarm/aa/audit.py。
    static final String AA_BLOCKS=
        "atomic_reconstructor black_lotus black_quartz_block black_quartz_ore black_quartz_pillar_block "+
        "black_quartz_pillar_slab black_quartz_pillar_stair black_quartz_pillar_wall black_quartz_slab "+
        "black_quartz_stair black_quartz_wall booklet_stand breaker canola canola_press charcoal_block "+
        "chiseled_black_quartz_block chiseled_black_quartz_slab chiseled_black_quartz_stair "+
        "chiseled_black_quartz_wall coal_generator coffee coffee_machine compost crusher crusher_double "+
        "diamatine_crystal_block display_stand dropper emeradic_crystal_block empowered_diamatine_crystal_block "+
        "empowered_emeradic_crystal_block empowered_enori_crystal_block empowered_palis_crystal_block "+
        "empowered_restonia_crystal_block empowered_void_crystal_block empowerer ender_casing ender_pearl_block "+
        "energizer enervator enori_crystal_block ethetic_green_block ethetic_green_slab ethetic_green_stairs "+
        "ethetic_green_wall ethetic_white_block ethetic_white_slab ethetic_white_stairs ethetic_white_wall feeder "+
        "fermenting_barrel firework_box fishing_net flax fluid_collector fluid_placer greenhouse_glass heat_collector "+
        "inputter inputter_advanced iron_casing item_interface item_repairer lamp_black lamp_blue lamp_brown "+
        "lamp_controller lamp_cyan lamp_gray lamp_green lamp_light_blue lamp_light_gray lamp_lime lamp_magenta "+
        "lamp_orange lamp_pink lamp_purple lamp_red lamp_white lamp_yellow large_crate laser_relay "+
        "laser_relay_advanced laser_relay_extreme laser_relay_item laser_relay_item_advanced lava_factory_casing "+
        "lava_factory_controller leaf_generator long_range_breaker medium_crate oil_generator palis_crystal_block "+
        "phantom_booster phantom_breaker phantom_energyface phantom_itemface phantom_liquiface phantom_placer "+
        "phantom_redstoneface placer player_interface powered_furnace ranged_collector restonia_crystal_block rice "+
        "shock_suppressor small_crate smiley_cloud solar_panel tiny_torch treasure_chest vertical_digger "+
        "void_crystal_block wild_canola wild_coffee wild_flax wild_rice wood_casing xp_solidifier";
    static final String AA_ITEMS=
        "advanced_coil advanced_leaf_blower advanced_ring_of_fire_resistance advanced_ring_of_haste "+
        "advanced_ring_of_invisibility advanced_ring_of_jump_boost advanced_ring_of_night_vision "+
        "advanced_ring_of_regeneration advanced_ring_of_resistance advanced_ring_of_speed advanced_ring_of_strength "+
        "advanced_ring_of_water_breathing atomic_reconstructor bacon baguette basic_coil bats_wing big_cookie biocoal "+
        "biomass black_lotus black_quartz black_quartz_block black_quartz_ore black_quartz_pillar_block "+
        "black_quartz_pillar_slab black_quartz_pillar_stair black_quartz_pillar_wall black_quartz_slab "+
        "black_quartz_stair black_quartz_wall booklet booklet_stand breaker canola canola_press canola_seeds "+
        "carrot_juice charcoal_block cheese chest_to_crate_upgrade chiseled_black_quartz_block "+
        "chiseled_black_quartz_slab chiseled_black_quartz_stair chiseled_black_quartz_wall chocolate chocolate_cake "+
        "chocolate_toast coal_generator coffee_beans coffee_cup coffee_machine coffee_seeds compost "+
        "crafter_on_a_stick crate_keeper crushed_black_quartz crushed_coal crushed_diamond crushed_emerald "+
        "crushed_gold crushed_iron crushed_lapis crushed_quartz crusher crusher_double diamatine_aiot diamatine_axe "+
        "diamatine_boots diamatine_chestplate diamatine_crystal diamatine_crystal_block diamatine_helmet "+
        "diamatine_hoe diamatine_leggings diamatine_pickaxe diamatine_shovel diamatine_sword diamond_aiot "+
        "display_stand double_battery dough doughnut drill_black drill_blue drill_brown drill_core drill_cyan "+
        "drill_gray drill_green drill_light_blue drill_light_gray drill_lime drill_magenta drill_orange drill_pink "+
        "drill_purple drill_red drill_upgrade_block_placing drill_upgrade_five_by_five drill_upgrade_fortune "+
        "drill_upgrade_fortune_ii drill_upgrade_silk_touch drill_upgrade_speed drill_upgrade_speed_ii "+
        "drill_upgrade_speed_iii drill_upgrade_three_by_three drill_white drill_yellow dropper emeradic_aiot "+
        "emeradic_axe emeradic_boots emeradic_chestplate emeradic_crystal emeradic_crystal_block emeradic_helmet "+
        "emeradic_hoe emeradic_leggings emeradic_pickaxe emeradic_shovel emeradic_sword emerald_aiot emerald_axe "+
        "emerald_boots emerald_chestplate emerald_helmet emerald_hoe emerald_leggings emerald_pickaxe emerald_shovel "+
        "emerald_sword empowered_diamatine_crystal empowered_diamatine_crystal_block empowered_emeradic_crystal "+
        "empowered_emeradic_crystal_block empowered_enori_crystal empowered_enori_crystal_block "+
        "empowered_palis_crystal empowered_palis_crystal_block empowered_restonia_crystal "+
        "empowered_restonia_crystal_block empowered_void_crystal empowered_void_crystal_block empowerer empty_cup "+
        "ender_casing ender_pearl_block ender_star energizer enervator enori_aiot enori_axe enori_boots "+
        "enori_chestplate enori_crystal enori_crystal_block enori_helmet enori_hoe enori_leggings enori_pickaxe "+
        "enori_shovel enori_sword ethetic_green_block ethetic_green_slab ethetic_green_stairs ethetic_green_wall "+
        "ethetic_white_block ethetic_white_slab ethetic_white_stairs ethetic_white_wall feeder fermenting_barrel "+
        "fertilizer filter firework_box fish_n_chips fishing_net flax_seeds fluid_collector fluid_placer french_fries "+
        "french_fry gold_aiot greenhouse_glass hairy_ball hamburger heat_collector inputter inputter_advanced "+
        "iron_aiot iron_casing item_interface item_repairer jam_ch_ap_ci jam_cu_ba_ra jam_gra_ki_ba jam_ho_me_co "+
        "jam_ho_me_ki jam_pi_co jam_pl_ap_le knife knife_blade knife_handle lamp_black lamp_blue lamp_brown "+
        "lamp_controller lamp_cyan lamp_gray lamp_green lamp_light_blue lamp_light_gray lamp_lime lamp_magenta "+
        "lamp_orange lamp_pink lamp_purple lamp_red lamp_white lamp_yellow large_crate laser_relay "+
        "laser_relay_advanced laser_relay_extreme laser_relay_item laser_relay_item_advanced laser_wrench "+
        "lava_factory_casing lava_factory_controller leaf_blower leaf_generator lens lens_of_certain_death "+
        "lens_of_color lens_of_detonation lens_of_disenchanting long_range_breaker mashed_food medium_crate "+
        "medium_to_large_crate_upgrade noodle obsidian_aiot obsidian_axe obsidian_boots obsidian_chestplate "+
        "obsidian_helmet obsidian_hoe obsidian_leggings obsidian_pickaxe obsidian_shovel obsidian_sword oil_generator "+
        "palis_aiot palis_axe palis_boots palis_chestplate palis_crystal palis_crystal_block palis_helmet palis_hoe "+
        "palis_leggings palis_pickaxe palis_shovel palis_sword paper_cone phantom_booster phantom_breaker "+
        "phantom_connector phantom_energyface phantom_itemface phantom_liquiface phantom_placer phantom_redstoneface "+
        "pizza placer player_interface player_probe powered_furnace pumpkin_stew quadruple_battery quartz_aiot "+
        "quartz_axe quartz_boots quartz_chestplate quartz_helmet quartz_hoe quartz_leggings quartz_pickaxe "+
        "quartz_shovel quartz_sword quintuple_battery ranged_collector resonant_rice restonia_aiot restonia_axe "+
        "restonia_boots restonia_chestplate restonia_crystal restonia_crystal_block restonia_helmet restonia_hoe "+
        "restonia_leggings restonia_pickaxe restonia_shovel restonia_sword rice rice_bread rice_dough rice_seeds "+
        "rice_slimeball ring ring_of_fire_resistance ring_of_growth ring_of_haste ring_of_invisibility "+
        "ring_of_jump_boost ring_of_liquid_banning ring_of_magnetizing ring_of_night_vision ring_of_regeneration "+
        "ring_of_resistance ring_of_speed ring_of_strength ring_of_water_breathing shock_suppressor single_battery "+
        "small_crate small_to_medium_crate_upgrade smiley_cloud solar_panel solidified_experience spaghetti "+
        "spawner_changer spawner_shard stone_aiot submarine_sandwich teleport_staff tiny_charcoal tiny_coal "+
        "tiny_torch toast travelers_sack treasure_chest triple_battery vertical_digger void_aiot void_axe void_boots "+
        "void_chestplate void_crystal void_crystal_block void_helmet void_hoe void_leggings void_pickaxe void_sack "+
        "void_shovel void_sword water_bowl wild_canola wild_coffee wild_flax wild_rice wings_of_the_bats wood_casing "+
        "wooden_aiot worm xp_solidifier";
    static BlockPos spot;
    static ItemStack original;
    static ItemStack aa(String id){return stack(AA+id);}
    static boolean empty(ServerWorld w,BlockPos pos){
        return pos.func_177956_o()>=0&&pos.func_177956_o()<256&&w.func_175667_e(pos)&&w.func_175623_d(pos)&&w.func_204610_c(pos).func_206888_e();
    }
    static boolean room(ServerWorld w,BlockPos pos){
        // 对照各测试实际占用范围。两层保护边界避免上一次水流从侧面漫进来。
        if(pos.func_177956_o()<1||pos.func_177956_o()>237||!empty(w,pos))return false;
        for(int y=0;y<=11;y++)for(int x=-1;x<=2;x++)for(int z=-1;z<=1;z++)
            if(!empty(w,pos.func_177982_a(x,y,z)))return false;
        for(int i=2;i<=8;i++)if(!empty(w,pos.func_177982_a(0,4,-i)))return false;
        for(int x=-3;x<=3;x++)for(int z=-3;z<=3;z++)if(!empty(w,pos.func_177982_a(x,4,z)))return false;
        return empty(w,pos.func_177982_a(9,0,0))&&empty(w,pos.func_177982_a(7,10,0));
    }
    static BlockPos find(ServerWorld w,PlayerEntity p){
        BlockPos origin=p.func_233580_cy_();
        for(int y=1;y<=4;y++)for(int x=2;x<=4;x++){
            BlockPos pos=origin.func_177982_a(x,y,1);
            if(room(w,pos))return pos;
        }
        // 优先保证玩家能打开界面，再选择干燥高空。最高候选保留上方 18 格给树叶发电等测试。
        for(int radius=2;radius<=7;radius++)for(int y=1;y<=6;y++)
            for(int x=-radius;x<=radius;x++)for(int z=-radius;z<=radius;z++){
                if(Math.max(Math.abs(x),Math.abs(z))!=radius||x*x+z*z+(y+.5)*(y+.5)>62)continue;
                BlockPos pos=origin.func_177982_a(x,y,z);
                if(room(w,pos))return pos;
            }
        for(int y:new int[]{174,182,192,208,224,237})for(int x:new int[]{-6,4,-14,11})for(int z:new int[]{-6,4,12}){
            BlockPos pos=new BlockPos(origin.func_177958_n()+x,y,origin.func_177952_p()+z);
            if(room(w,pos))return pos;
        }
        throw new AssertionError("缺少空位");
    }
    static BlockPos toolSite(ServerWorld w,PlayerEntity p){
        // 吹叶机会扫描完整立方体，先保证试验半径内绝无原存档的方块。
        for(int y:new int[]{211,229,244,187,167}){
            BlockPos c=new BlockPos(p.func_233580_cy_().func_177958_n(),y,p.func_233580_cy_().func_177952_p());
            boolean free=true;
            scan:for(int dx=-5;dx<=5;dx++)for(int dz=-5;dz<=5;dz++)for(int dy=-5;dy<=5;dy++)
                if(!empty(w,c.func_177982_a(dx,dy,dz))){free=false;break scan;}
            if(free)return c;
        }
        throw new AssertionError("没有完整空旷的工具测试区域");
    }
    static java.util.List<AnimalEntity> feederAnimals(ServerWorld w,BlockPos c){
        int x=c.func_177958_n(),y=c.func_177956_o(),z=c.func_177952_p();
        return w.func_175647_a(AnimalEntity.class,new AxisAlignedBB(x-5,y-5,z-5,x+5,y+5,z+5),AnimalEntity::func_70089_S);
    }
    static BlockPos dryFeederSite(ServerWorld w,BlockPos first){
        // 位置已无方块也可能有旧场景留下的动物。只移动验收场地，不清除或传送原生动物。
        for(int y:new int[]{first.func_177956_o(),192,208,224,236,246,175}){
            BlockPos c=new BlockPos(first.func_177958_n(),y,first.func_177952_p());
            if(!empty(w,c)||!empty(w,c.func_177982_a(1,0,0))||!empty(w,c.func_177982_a(1,1,0)))continue;
            java.util.List<AnimalEntity> animals=feederAnimals(w,c);
            if(animals.isEmpty())return c;
            java.util.Map<String,Integer> detail=new java.util.TreeMap<>();
            for(AnimalEntity a:animals)detail.merge(String.valueOf(a.func_200600_R().getRegistryName()),1,Integer::sum);
            System.out.println("JC_NOTE AA_FEEDER 另选场地 "+c+" 周围有 "+detail);
        }
        throw new AssertionError("没有空闲的喂食器测试场地");
    }
    static TileEntity place(ServerWorld w,BlockPos pos,String id){
        ok(w.func_175656_a(pos,block(AA+id).func_176223_P()),"放置 "+id);
        TileEntity tile=w.func_175625_s(pos);ok(tile!=null,"方块实体 "+id);return tile;
    }
    static void clear(ServerWorld w,BlockPos pos){
        if(pos==null)return;
        TileEntity tile=w.func_175625_s(pos);
        net.minecraftforge.items.ItemStackHandler inv=tile instanceof TileEntityInventoryBase?((TileEntityInventoryBase)tile).inv:
            tile instanceof Crates.Storage?((Crates.Storage)tile).inv:
            tile instanceof Workshop.Machine?((Workshop.Machine)tile).inv:
            tile instanceof Inputter.Node?((Inputter.Node)tile).inv:null;
        if(inv!=null)for(int i=0;i<inv.getSlots();i++)inv.setStackInSlot(i,ItemStack.field_190927_a);
        w.func_175656_a(pos,Blocks.field_150350_a.func_176223_P());
    }
    static BlockRayTraceResult hit(BlockPos pos){return new BlockRayTraceResult(Vector3d.func_237489_a_(pos),Direction.UP,pos,false);}
    static void interact(ServerWorld w,BlockPos pos,PlayerEntity p){
        BlockState s=w.func_180495_p(pos);
        s.func_177230_c().func_225533_a_(s,w,pos,p,Hand.MAIN_HAND,hit(pos));
    }
    /** Forge 默认假玩家的坐标查询始终返回原点。保持真实朝向与位置以检查射线。 */
    static final class FieldPlayer extends net.minecraftforge.common.util.FakePlayer{
        FieldPlayer(ServerWorld w,BlockPos pos,float pitch){
            super(w,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"AAFieldTest"));
            func_70012_b(pos.func_177958_n()+.5,pos.func_177956_o(),pos.func_177952_p()+.5,0F,pitch);
        }
        @Override public Vector3d func_213303_ch(){return new Vector3d(func_226277_ct_(),func_226278_cu_(),func_226281_cx_());}
        @Override public BlockPos func_233580_cy_(){return new BlockPos(func_226277_ct_(),func_226278_cu_(),func_226281_cx_());}
    }
    static de.ellpeck.actuallyadditions.mod.items.base.ItemEnergy powered(ItemStack stack){
        return (de.ellpeck.actuallyadditions.mod.items.base.ItemEnergy)stack.func_77973_b();
    }
    /** 只拦截本组临时玩家的单个测试方块。 */
    public static final class DrillGuard{
        final PlayerEntity user;final BlockPos blocked;int hits,rejected;
        DrillGuard(PlayerEntity player,BlockPos pos){user=player;blocked=pos;}
        @net.minecraftforge.eventbus.api.SubscribeEvent
        public void onBreak(net.minecraftforge.event.world.BlockEvent.BreakEvent e){
            if(e.getPlayer()==user){
                hits++;
                if(e.getPos().equals(blocked)){rejected++;e.setCanceled(true);}
            }
        }
    }
    public static final class FillGuard{
        final PlayerEntity player;final BlockPos blocked;int rejected;
        FillGuard(PlayerEntity player,BlockPos pos){this.player=player;blocked=pos;}
        @net.minecraftforge.eventbus.api.SubscribeEvent
        public void onPlace(net.minecraftforge.event.world.BlockEvent.EntityPlaceEvent event){
            if(event.getEntity()==player&&event.getPos().equals(blocked)){
                rejected++;event.setCanceled(true);
            }
        }
    }
    static void markFill(ServerWorld w,FieldPlayer user,ItemStack wand,BlockPos first){
        wand.func_196084_a(new ItemUseContext(user,Hand.MAIN_HAND,hit(first)));
        ok(wand.func_77978_p().func_74764_b("FirstX"),"记录填充起点");
        wand.func_77974_b(w,user,5);user.func_184602_cy();
    }
    static ItemStack gridRecipe(ServerWorld w,String output,int count,String pattern,String... types){
        CraftingInventory grid=new CraftingInventory(new Container(null,0){public boolean func_75145_c(PlayerEntity p){return true;}},3,3);
        for(int i=0;i<pattern.length();i++){
            char key=pattern.charAt(i);
            if(key==' ')continue;
            String name=types[key-'A'];
            grid.func_70299_a(i,stack(name.contains(":")?name:AA+name));
        }
        ICraftingRecipe recipe=w.func_199532_z().func_215371_a(IRecipeType.field_222149_a,grid,w).orElse(null);
        ok(recipe!=null,"配方匹配 "+output+" "+java.util.Arrays.asList(types));
        ItemStack result=recipe.func_77572_b(grid);
        ok(result.func_77973_b()==item(output.contains(":")?output:AA+output)&&result.func_190916_E()==count,"工作台产物 "+output+" 实际 "+result);
        return result;
    }
    public static void run(ServerWorld w,PlayerEntity p){
        test("AA_LEGACY_IDS",()->{
            java.util.List<String> absent=new java.util.ArrayList<>();
            for(String id:AA_BLOCKS.split(" "))if(!net.minecraftforge.registries.ForgeRegistries.BLOCKS.containsKey(new ResourceLocation(AA+id)))absent.add("方块/"+id);
            for(String id:AA_ITEMS.split(" "))if(!net.minecraftforge.registries.ForgeRegistries.ITEMS.containsKey(new ResourceLocation(AA+id)))absent.add("物品/"+id);
            ok(absent.isEmpty(),"r59 注册遗漏 "+absent);
            for(String id:"rice canola coffee flax".split(" ")){
                Item seed=item(AA+id+"_seeds");
                ok(seed instanceof BlockItem&&((BlockItem)seed).func_179223_d()==block(AA+id),"栽种关联 "+id);
            }
        });
        test("AA_RECIPE_INDEX",()->{
            int count=0,workbench=0;
            java.util.List<String> broken=new java.util.ArrayList<>();
            for(IRecipe<?> r:w.func_199532_z().func_199510_b()){
                String id=r.func_199560_c().toString();
                if(!id.startsWith(AA))continue;
                count++;
                if(!(r instanceof ShapedRecipe||r instanceof ShapelessRecipe))continue;
                workbench++;
                CraftingInventory grid=new CraftingInventory(new Container(null,0){public boolean func_75145_c(PlayerEntity p){return true;}},3,3);
                int width=r instanceof ShapedRecipe?((ShapedRecipe)r).func_192403_f():3;
                int slot=0;
                boolean complete=true;
                for(Ingredient ingredient:r.func_192400_c()){
                    if(ingredient!=Ingredient.field_193370_a){
                        ItemStack[] alts=ingredient.func_193365_a();
                        if(alts.length==0||alts[0].func_190926_b()){complete=false;break;}
                        grid.func_70299_a(slot/width*3+slot%width,alts[0].func_77946_l());
                    }
                    slot++;
                }
                if(!complete){broken.add(id+" 空原料");continue;}
                ICraftingRecipe recipe=(ICraftingRecipe)r;
                if(!recipe.func_77569_a(grid,w)){broken.add(id+" 原料不匹配");continue;}
                ItemStack output=recipe.func_77572_b(grid),expected=recipe.func_77571_b();
                if(output.func_190926_b()||output.func_77973_b()!=expected.func_77973_b()||output.func_190916_E()!=expected.func_190916_E())broken.add(id+" 得到 "+output);
                ICraftingRecipe chosen=w.func_199532_z().func_215371_a(IRecipeType.field_222149_a,grid,w).orElse(null);
                if(chosen==null){broken.add(id+" 工作台没有命中");continue;}
                if(chosen!=recipe){
                    ItemStack result=chosen.func_77572_b(grid);
                    if(result.func_77973_b()!=expected.func_77973_b()||result.func_190916_E()!=expected.func_190916_E())
                        broken.add(id+" 被 "+chosen.func_199560_c()+" 抢占");
                }
            }
            // 此包默认开启四个小块煤炭配方，谐振米只在其他模组提供末影合金粒时加载。
            int optional=w.func_199532_z().func_215367_a(new ResourceLocation(AA+"resonant_rice")).isPresent()?1:0;
            ok(count>=607+optional&&workbench>=340+optional&&broken.isEmpty(),"配方加载 "+count+"，工作台 "+workbench+"，缺少或错误 "+broken);
        });
        test("AA_LEGACY_CRAFT",()->{
            gridRecipe(w,"black_quartz",1,"AB","minecraft:coal","minecraft:quartz");
            gridRecipe(w,"black_quartz_pillar_block",1,"A  A","black_quartz");
            gridRecipe(w,"chiseled_black_quartz_block",2,"A  A","black_quartz_block");
            for(String id:new String[]{"black_quartz","black_quartz_pillar","chiseled_black_quartz","ethetic_green","ethetic_white"}){
                gridRecipe(w,id+"_slab",6,"AAA",id+"_block");
                gridRecipe(w,id+"_wall",6,"AAAAAA",id+"_block");
                gridRecipe(w,id+(id.startsWith("ethetic")?"_stairs":"_stair"),6,"A  AA AAA",id+"_block");
            }
            for(String color:"white orange magenta light_blue yellow lime pink gray light_gray cyan purple blue brown green red black".split(" "))
                gridRecipe(w,"lamp_controller",4,"AAAABAAAA","restonia_crystal","lamp_"+color);
            gridRecipe(w,"minecraft:paper",3,"A   A   A","rice");
            gridRecipe(w,"minecraft:paper",3,"  A A A  ","rice");
            gridRecipe(w,"rice_dough",2,"AA A     ","rice");
            gridRecipe(w,"rice_dough",2,"   AAA   ","rice");
            gridRecipe(w,"rice_slimeball",4," A ABA A ","rice_dough","minecraft:water_bucket");
            gridRecipe(w,"rice_slimeball",4," A ABA A ","rice_dough","minecraft:potion");
            gridRecipe(w,"laser_relay",2,"ABACDCABA","minecraft:obsidian","minecraft:redstone_block","restonia_crystal","advanced_coil");
            gridRecipe(w,"drill_core",1,"ABABCBABA","enori_crystal_block","basic_coil","restonia_crystal");
            gridRecipe(w,"wings_of_the_bats",1,"ABAACAABA","bats_wing","empowered_diamatine_crystal_block","ender_star");
            gridRecipe(w,"firework_box",1,"AAABBBCCC","minecraft:gunpowder","minecraft:stick","enori_crystal");
            gridRecipe(w,"lava_factory_casing",32,"ABA","enori_crystal_block","iron_casing");
            gridRecipe(w,"medium_crate",1,"ABABCBABA","void_crystal_block","minecraft:oak_planks","small_crate");
            gridRecipe(w,"large_crate",1,"ABABCBABA","empowered_void_crystal_block","minecraft:oak_planks","medium_crate");
        });
        test("AA_CROPS",()->{
            BlockPos soil=find(w,p).func_177981_b(4),pos=soil.func_177984_a();
            FieldPlayer user=new FieldPlayer(w,pos.func_177981_b(2),90);
            AxisAlignedBB box=new AxisAlignedBB(pos).func_186662_g(1);
            java.util.List<ItemEntity> prior=w.func_217357_a(ItemEntity.class,box);
            String[] crops={"canola","rice","coffee","flax"},products={AA+"canola",AA+"rice",AA+"coffee_beans","minecraft:string"};
            int[] min={2,1,2,2},max={4,2,3,5};
            try{
                for(int n=0;n<4;n++){
                    w.func_175656_a(soil,block("minecraft:farmland").func_176223_P());
                    CropsBlock crop=(CropsBlock)block(AA+crops[n]);
                    ItemStack seed=aa(crops[n]+"_seeds");
                    Item seedItem=seed.func_77973_b();
                    user.func_184611_a(Hand.MAIN_HAND,seed);
                    seed.func_196084_a(new ItemUseContext(user,Hand.MAIN_HAND,hit(soil)));
                    ok(w.func_180495_p(pos).func_177230_c()==crop&&seed.func_190926_b(),"种子可播种 "+crops[n]);
                    java.util.List<ItemStack> unripe=Block.func_220070_a(w.func_180495_p(pos),w,pos,null);
                    ok(unripe.size()==1&&unripe.get(0).func_77973_b()==seedItem,"幼苗只掉种子 "+crops[n]);
                    BlockState ripe=crop.func_185528_e(7);
                    w.func_175656_a(pos,ripe);
                    for(BlockState candidate:new BlockState[]{ripe,block(AA+"wild_"+crops[n]).func_176223_P()}){
                        int amount=0,seeds=0;
                        for(ItemStack drop:Block.func_220070_a(candidate,w,pos,null)){
                            if(drop.func_77973_b()==item(products[n]))amount+=drop.func_190916_E();
                            if(drop.func_77973_b()==seedItem)seeds+=drop.func_190916_E();
                        }
                        ok(amount>=min[n]&&amount<=max[n]&&seeds>=1,"成熟与野生收成 "+crops[n]+" 产物 "+amount+" 种子 "+seeds);
                    }
                    interact(w,pos,user);
                    ok(w.func_180495_p(pos)==crop.func_185528_e(0),"右键收获后留苗 "+crops[n]);
                    int harvested=0;
                    for(ItemEntity e:w.func_217357_a(ItemEntity.class,box))if(!prior.contains(e)){
                        if(e.func_92059_d().func_77973_b()==item(products[n]))harvested+=e.func_92059_d().func_190916_E();
                        e.func_70106_y();
                    }
                    ok(harvested>=min[n]&&harvested<=max[n],"右键实际获得作物 "+crops[n]);
                    clear(w,pos);
                }
                ok(item(AA+"coffee_beans").func_219967_s().func_221466_a()==1&&aa("canola_seeds").func_77988_m()==10,"咖啡豆与油菜种子的食用属性");
            }finally{
                for(ItemEntity e:w.func_217357_a(ItemEntity.class,box))if(!prior.contains(e))e.func_70106_y();
                clear(w,pos);clear(w,soil);
            }
        });
        test("AA_TINKER_REPAIR",()->{
            BlockPos pos=find(w,p);
            try{
                Workshop.Machine repair=(Workshop.Machine)place(w,pos,"item_repairer");
                Class<?> tinker=Class.forName("local.test.TinkerChecks");
                String[] whitelist={"shovel","mattock","broadsword","longsword","frypan","battlesign","excavator","lumberaxe","rapier"};
                for(String id:whitelist){
                    ItemStack tool=(ItemStack)call(tinker,"build",w,p,id);
                    ok(repair.inv.isItemValid(0,tool),"旧匠魂工具通过白名单 "+id);
                    tool.func_196085_b(2);repair.energy.setEnergyStored(6000);repair.inv.setStackInSlot(0,tool);
                    for(int t=0;t<5;t++)repair.func_73660_a();
                    ItemStack out=repair.inv.getStackInSlot(1);
                    ok(!out.func_190926_b()&&out.func_77973_b()==item("jurassic_tconstruct:"+id)&&out.func_77952_i()==0&&repair.energy.getEnergyStored()==0,"修复 "+id);
                    repair.inv.setStackInSlot(1,ItemStack.field_190927_a);
                }
                ItemStack pick=(ItemStack)call(tinker,"build",w,p,"rapier");
                int max=pick.func_77958_k();pick.func_196085_b(max);
                ok(max>2&&pick.func_77952_i()==max,"匠魂工具损坏测试前置");
                repair.inv.setStackInSlot(0,pick);repair.energy.setEnergyStored(3000);
                repair.func_73660_a();repair.func_73660_a();
                ok(pick.func_77952_i()==max-1&&repair.energy.getEnergyStored()==0,"损坏后可恢复一点耐久");
                ok(!repair.inv.isItemValid(0,(ItemStack)call(tinker,"build",w,p,"shuriken")),"旧白名单不包含手里剑");
            }finally{clear(w,pos);}
        });
        test("AA_SPAWNER",()->{
            BlockPos pos=find(w,p);
            FieldPlayer user=new FieldPlayer(w,pos.func_177981_b(3),90);
            ItemStack wand=aa("spawner_changer");user.func_184611_a(Hand.MAIN_HAND,wand);
            net.minecraft.entity.LivingEntity iron=(net.minecraft.entity.LivingEntity)make("minecraft:iron_golem",w),cow=(net.minecraft.entity.LivingEntity)make("minecraft:cow",w);
            try{
                wand.func_111282_a_(user,iron,Hand.MAIN_HAND);
                ok(iron.func_70089_S()&&!wand.func_196082_o().func_74764_b("Entity"),"铁傀儡不可存入");
                wand.func_111282_a_(user,cow,Hand.MAIN_HAND);
                ok(!cow.func_70089_S()&&wand.func_196082_o().func_74779_i("Entity").equals("minecraft:cow"),"记录生物类型");
                w.func_175656_a(pos,block("minecraft:spawner").func_176223_P());
                net.minecraft.tileentity.MobSpawnerTileEntity tile=(net.minecraft.tileentity.MobSpawnerTileEntity)w.func_175625_s(pos);
                wand.func_196084_a(new ItemUseContext(user,Hand.MAIN_HAND,hit(pos)));
                CompoundNBT n=tile.func_189515_b(new CompoundNBT());tile.func_230337_a_(w.func_180495_p(pos),n);
                ok(wand.func_190926_b()&&tile.func_189515_b(new CompoundNBT()).func_74775_l("SpawnData").func_74779_i("id").equals("minecraft:cow"),"消耗转换器并写入刷怪笼");
            }finally{iron.func_70106_y();cow.func_70106_y();clear(w,pos);}
        });
        test("AA_ACHIEVEMENTS",()->{
            net.minecraft.advancements.AdvancementManager manager=w.func_73046_m().func_191949_aK();
            String[] names=("root name_smiley_cloud open_treasure_chest craft_coal_generator craft_leaf_generator craft_reconstructor make_first_crystal "+
                "craft_empowerer craft_phantom_face craft_liquiface craft_energyface craft_laser_relay craft_laser_relay_item craft_item_interface "+
                "craft_laser_relay_advanced craft_laser_relay_extreme craft_crusher craft_double_crusher pickup_coffee craft_coffee_machine "+
                "craft_firework_box get_unprobed get_crystals_milestone open_booklet_milestone").split(" ");
            for(String id:names){
                net.minecraft.advancements.Advancement a=manager.func_192778_a(new ResourceLocation(AA+id));
                ok(a!=null&&a.func_192073_f().size()==1,"旧版进度 "+id);
                if(id.equals("craft_item_interface"))ok(a.func_192070_b().func_192067_g().toString().equals(AA+"craft_laser_relay_item"),"物品传输接口的前置条件");
            }
            Class<?> goals=Class.forName("de.ellpeck.actuallyadditions.mod.jurassic.LegacyMilestones");
            ok("craft_double_crusher".equals(call(goals,"craft",AA+"crusher_double"))&&call(goals,"craft","minecraft:coal_generator")==null,"真实合成物品标识");
            BlockPos pos=find(w,p);
            FieldPlayer user=new FieldPlayer(w,pos,0);
            CompoundNBT values=new CompoundNBT();
            values.func_74768_a(AA+"open_booklet_milestone",48);
            values.func_74768_a(AA+"get_crystals_milestone",198);
            user.getPersistentData().func_218657_a(PlayerEntity.PERSISTED_NBT_TAG,values);
            try{
                place(w,pos,"coal_generator");
                ItemStack book=aa("booklet");user.func_184611_a(Hand.MAIN_HAND,book);
                book.func_77957_a(w,user,Hand.MAIN_HAND);
                ok(values.func_74762_e(AA+"open_booklet_milestone")==49,"普通开书计数");
                user.func_226284_e_(true);
                book.func_196084_a(new ItemUseContext(user,Hand.MAIN_HAND,hit(pos)));
                ok(values.func_74762_e(AA+"open_booklet_milestone")==50,"潜行右击机器计数");
                for(String input:new String[]{"empowered_restonia_crystal","restonia_crystal","enori_crystal_block","void_crystal"}){
                    ItemStack stack=aa(input);stack.func_190920_e(32);
                    ItemEntity dropped=new ItemEntity(w,0,0,0,stack);
                    call(de.ellpeck.actuallyadditions.mod.jurassic.Progress.class,"pickup",new net.minecraftforge.event.entity.player.PlayerEvent.ItemPickupEvent(user,dropped,stack));
                    int expected=input.startsWith("empowered_")?198:input.equals("restonia_crystal")?199:200;
                    ok(values.func_74762_e(AA+"get_crystals_milestone")==expected,"水晶按拾取事件累计 "+input);
                }
            }finally{clear(w,pos);}
        });
        test("AA_FIRST_BOOK",()->{
            de.ellpeck.actuallyadditions.mod.data.PlayerData.PlayerSave save=de.ellpeck.actuallyadditions.mod.data.PlayerData.getDataFromPlayer(p);
            boolean had=save.bookGottenAlready;
            AxisAlignedBB box=new AxisAlignedBB(p.func_233580_cy_()).func_186662_g(2);
            java.util.List<ItemEntity> prior=w.func_217357_a(ItemEntity.class,box);
            try{
                save.bookGottenAlready=false;
                de.ellpeck.actuallyadditions.mod.event.CommonEvents hooks=new de.ellpeck.actuallyadditions.mod.event.CommonEvents();
                for(String id:new String[]{"booklet","basic_coil","advanced_coil"}){
                    hooks.onCraftedEvent(new net.minecraftforge.event.entity.player.PlayerEvent.ItemCraftedEvent(p,aa(id),new net.minecraft.inventory.Inventory(9)));
                    ok(save.bookGottenAlready!=id.equals("booklet"),"首次合成判定 "+id);
                }
                int books=0;
                for(ItemEntity e:w.func_217357_a(ItemEntity.class,box))if(!prior.contains(e)&&e.func_92059_d().func_77973_b()==item(AA+"booklet"))books+=e.func_92059_d().func_190916_E();
                ok(books==1,"合成手册本身不赠送，首次制作其他物品恰好赠送一本 "+books);
                CompoundNBT n=new CompoundNBT();save.writeToNBT(n,true);save.bookGottenAlready=false;save.readFromNBT(n,true);
                ok(save.bookGottenAlready,"首次赠书标记存读");
            }finally{save.bookGottenAlready=had;for(ItemEntity e:w.func_217357_a(ItemEntity.class,box))if(!prior.contains(e)&&e.func_92059_d().func_77973_b()==item(AA+"booklet"))e.func_70106_y();}
        });
        test("AA_WORM",()->{
            BlockPos center=find(w,p).func_177981_b(4),crop=center.func_177984_a();
            FieldPlayer user=new FieldPlayer(w,center.func_177981_b(3),90);
            AxisAlignedBB box=new AxisAlignedBB(center).func_186662_g(1);
            Class<de.ellpeck.actuallyadditions.mod.entity.EntityWorm> type=de.ellpeck.actuallyadditions.mod.entity.EntityWorm.class;
            java.util.List<BlockPos> soil=new java.util.ArrayList<>();
            for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++){
                BlockPos pos=center.func_177982_a(x,0,z);
                ok(empty(w,pos)&&empty(w,pos.func_177984_a()),"空耕地测试位置");soil.add(pos);
            }
            ok(w.func_217357_a(type,box).isEmpty(),"无原有蚯蚓");
            try{
                for(BlockPos pos:soil)w.func_175656_a(pos,block("minecraft:dirt").func_176223_P());
                ItemStack worms=aa("worm");worms.func_190920_e(2);user.func_184611_a(Hand.MAIN_HAND,worms);
                worms.func_196084_a(new ItemUseContext(user,Hand.MAIN_HAND,hit(center)));
                worms.func_196084_a(new ItemUseContext(user,Hand.MAIN_HAND,hit(soil.get(0))));
                java.util.List<de.ellpeck.actuallyadditions.mod.entity.EntityWorm> list=w.func_217357_a(type,box);
                ok(worms.func_190916_E()==1&&list.size()==1,"蚯蚓相邻区域不能重复放置");
                de.ellpeck.actuallyadditions.mod.entity.EntityWorm worm=list.get(0);
                for(int t=0;t<49;t++)worm.func_70071_h_();
                ok(w.func_180495_p(center).func_177230_c()==block("minecraft:dirt"),"第49刻尚未翻土");
                CompoundNBT saved=worm.func_189511_e(new CompoundNBT());worm.timer=0;worm.func_70020_e(saved);
                ok(worm.timer==49,"蚯蚓进度存读");
                worm.func_70071_h_();ok(w.func_180495_p(center).func_177230_c()==block("minecraft:farmland"),"第50刻中心翻土");
                w.func_175656_a(crop,block("minecraft:wheat").func_176223_P());
                for(int n=0;n<45;n++){worm.timer=49;worm.func_70071_h_();}
                for(BlockPos pos:soil)ok(w.func_180495_p(pos).func_177230_c()==block("minecraft:farmland")&&w.func_180495_p(pos).func_177229_b(FarmlandBlock.field_176531_a)==7,"三乘三保湿 "+pos);
                ok(w.func_180495_p(crop).func_177230_c()==block("minecraft:wheat"),"保留耕地作物");
                clear(w,crop);clear(w,center);worm.timer=49;worm.func_70071_h_();ok(!worm.func_70089_S(),"移除中心后不再耕作");
            }finally{
                for(de.ellpeck.actuallyadditions.mod.entity.EntityWorm worm:w.func_217357_a(type,box))worm.func_70106_y();
                clear(w,crop);for(BlockPos pos:soil)clear(w,pos);
            }
        });
        test("AA_FEEDER",()->{
            BlockPos center=dryFeederSite(w,find(w,p).func_177981_b(11));
            java.util.List<net.minecraft.entity.passive.AnimalEntity> herd=new java.util.ArrayList<>();
            ItemStack food=stack("minecraft:wheat");food.func_190920_e(2);
            try{
                TileEntityFeeder feeder=(TileEntityFeeder)place(w,center,"feeder");
                for(int i=0;i<30;i++){
                    net.minecraft.entity.passive.AnimalEntity cow=(net.minecraft.entity.passive.AnimalEntity)make("minecraft:cow",w);
                    cow.func_70873_a(0);
                    cow.func_70107_b(center.func_177958_n()+1.5,center.func_177956_o(),center.func_177952_p()+.5);
                    herd.add(cow);ok(w.func_217376_c(cow),"加入喂食动物 "+i);
                    if(i==0){feeder.currentTimer=100;feeder.updateEntity();ok(feeder.currentAnimalAmount==1&&feeder.currentTimer==0,"仅一只时停止 "+center+" 实际动物数 "+feederAnimals(w,center).size()+" 机内 "+feeder.currentAnimalAmount+" 计时 "+feeder.currentTimer);}
                    if(i==1){
                        for(int t=0;t<100;t++)feeder.updateEntity();
                        ok(feeder.currentAnimalAmount==2&&feeder.currentTimer==100,"空槽仍识别动物并计时");
                        feeder.inv.setStackInSlot(0,food);feeder.updateEntity();
                        ok(food.func_190916_E()==1&&feeder.currentTimer==0&&herd.get(0).func_70880_s()!=herd.get(1).func_70880_s(),"两头成年牛中喂一头");
                    }
                }
                feeder.currentTimer=100;feeder.updateEntity();
                ok(feeder.currentAnimalAmount==30&&feeder.currentTimer==0&&food.func_190916_E()==1,"30 只动物时停机不消耗");
            }finally{for(net.minecraft.entity.passive.AnimalEntity animal:herd)animal.func_70106_y();clear(w,center);}
        });
        test("AA_FEEDER_RELOAD",()->{
            BlockPos center=dryFeederSite(w,find(w,p).func_177981_b(11));
            int x=center.func_177958_n(),y=center.func_177956_o(),z=center.func_177952_p();
            AnimalEntity pig=(AnimalEntity)make("minecraft:pig",w),cow=(AnimalEntity)make("minecraft:cow",w);
            try{
                pig.func_70107_b(x+1.5,y,z+.5);
                cow.func_70107_b(x+1.5,y,z+.5);
                ok(w.func_217376_c(pig),"野生猪在场");
                ok(!dryFeederSite(w,center).equals(center),"已有动物时另选验收场地");
                ok(w.func_217376_c(cow),"加入牛");
                TileEntityFeeder feeder=(TileEntityFeeder)place(w,center,"feeder");
                for(int t=0;t<49;t++)feeder.updateEntity();
                ok(feeder.currentAnimalAmount==2&&feeder.currentTimer==49,"已有动物也应计入");
                CompoundNBT data=feeder.func_189515_b(new CompoundNBT());
                clear(w,center);
                feeder=(TileEntityFeeder)place(w,center,"feeder");
                feeder.func_230337_a_(w.func_180495_p(center),data);
                feeder.updateEntity();
                ok(feeder.currentAnimalAmount==2&&feeder.currentTimer==50,"重载保留计时并重新点数");
                pig.func_70107_b(x+7.5,y,z+.5);feeder.updateEntity();
                ok(feeder.currentAnimalAmount==1&&feeder.currentTimer==0,"动物移出五格后重置");
                pig.func_70107_b(x+1.5,y,z+.5);feeder.updateEntity();
                ok(feeder.currentAnimalAmount==2&&feeder.currentTimer==1,"返回范围后重新计时");
            }finally{pig.func_70106_y();cow.func_70106_y();clear(w,center);}
        });
        test("AA_FILLER",()->{
            BlockPos b=toolSite(w,p),a=b.func_177982_a(-2,0,0),middle=b.func_177982_a(-1,0,0);
            FieldPlayer user=new FieldPlayer(w,b.func_177982_a(0,-1,-3),0);
            ItemStack wand=aa("handheld_filler"),source=stack("minecraft:stone");
            source.func_190920_e(2);
            powered(wand).setEnergy(wand,5000);
            user.func_184611_a(Hand.MAIN_HAND,wand);
            user.field_71071_by.func_70299_a(1,source);
            try{
                w.func_175656_a(a,block("minecraft:stone").func_176223_P());
                user.func_226284_e_(true);wand.func_196084_a(new ItemUseContext(user,Hand.MAIN_HAND,hit(a)));user.func_226284_e_(false);
                ok(wand.func_77978_p().func_74764_b("state"),"潜行记录填充材料");
                markFill(w,user,wand,a);
                ok(!wand.func_77978_p().func_74764_b("FirstX")&&!wand.func_77978_p().func_74764_b("SecondX"),"松手指向空气取消");
                w.func_175656_a(b,block("minecraft:dirt").func_176223_P());
                markFill(w,user,wand,a);
                for(int t=0;t<3;t++)wand.func_77945_a(w,user,0,true);
                ok(w.func_180495_p(middle).func_177230_c()==block("minecraft:stone")&&w.func_180495_p(b).func_177230_c()==block("minecraft:dirt"),"只填两端之间的空位");
                ok(source.func_190916_E()==1&&powered(wand).getEnergyStored(wand)==3500&&!wand.func_77978_p().func_74764_b("FirstX"),"只扣一份材料及 1500 CF");
                clear(w,middle);
                FillGuard guard=new FillGuard(user,middle);
                net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(guard);
                try{
                    markFill(w,user,wand,a);for(int t=0;t<3;t++)wand.func_77945_a(w,user,0,true);
                    ok(guard.rejected==1&&empty(w,middle)&&source.func_190916_E()==1&&powered(wand).getEnergyStored(wand)==3500,"拒绝放置不扣材料和能量");
                }finally{net.minecraftforge.common.MinecraftForge.EVENT_BUS.unregister(guard);}
                user.field_71071_by.func_70299_a(1,ItemStack.field_190927_a);
                markFill(w,user,wand,a);
                for(int t=0;t<3;t++)wand.func_77945_a(w,user,0,true);
                ok(empty(w,middle)&&powered(wand).getEnergyStored(wand)==3500&&!wand.func_77978_p().func_74764_b("FirstX"),"无材料取消");
                markFill(w,user,wand,a);wand.func_77945_a(w,user,0,false);
                ok(!wand.func_77978_p().func_74764_b("FirstX")&&wand.func_77978_p().func_74764_b("state"),"切槽取消保留样品");
            }finally{clear(w,a);clear(w,middle);clear(w,b);}
        });
        test("AA_BLOWER",()->{
            BlockPos center=toolSite(w,p),flower=center.func_177982_a(1,0,0),base=flower.func_177977_b(),leaves=center.func_177982_a(0,4,0);
            FieldPlayer user=new FieldPlayer(w,center,0);
            DrillGuard guard=new DrillGuard(user,flower);
            ItemStack blower=aa("leaf_blower"),advanced=aa("advanced_leaf_blower");
            user.func_184611_a(Hand.MAIN_HAND,blower);
            AxisAlignedBB region=new AxisAlignedBB(center).func_186662_g(5.5);
            java.util.List<ItemEntity> previous=w.func_217357_a(ItemEntity.class,region);
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(guard);
            try{
                w.func_175656_a(base,block("minecraft:dirt").func_176223_P());
                w.func_175656_a(flower,block("minecraft:dandelion").func_176223_P());
                w.func_175656_a(leaves,block("minecraft:oak_leaves").func_176223_P());
                blower.func_77973_b().onUsingTick(blower,user,2);
                ok(!empty(w,flower)&&guard.hits==0,"普通吹叶机每三刻处理");
                blower.func_77973_b().onUsingTick(blower,user,3);
                ok(!empty(w,flower)&&guard.rejected==1,"吹叶机尊重方块保护事件");
                TileEntityDisplayStand stand=(TileEntityDisplayStand)place(w,center,"display_stand");
                stand.inv.setStackInSlot(0,blower);stand.storage.setEnergyStored(180);
                for(int i=0;i<6;i++)stand.updateEntity();
                ok(empty(w,flower)&&!empty(w,leaves)&&stand.storage.getEnergyStored()==120,"普通吹叶机只处理草本植物");
                stand.inv.setStackInSlot(0,advanced);stand.updateEntity();
                ok(empty(w,leaves)&&stand.storage.getEnergyStored()==60,"高级吹叶机清理四格高树叶");
                stand.updateEntity();
                ok(stand.storage.getEnergyStored()==60,"空转不消耗");
            }finally{
                net.minecraftforge.common.MinecraftForge.EVENT_BUS.unregister(guard);
                clear(w,flower);clear(w,base);clear(w,leaves);clear(w,center);
                for(ItemEntity e:w.func_217357_a(ItemEntity.class,region))if(!previous.contains(e))e.func_70106_y();
            }
        });
        test("AA_DRILL_WALL",()->{
            BlockPos center=find(w,p).func_177981_b(4);
            FieldPlayer user=new FieldPlayer(w,center.func_177982_a(0,-1,-3),0);
            ItemStack stack=aa("drill_white");
            DrillItem drill=(DrillItem)stack.func_77973_b();
            net.minecraftforge.items.ItemStackHandler slots=new net.minecraftforge.items.ItemStackHandler(5);
            slots.setStackInSlot(0,aa("drill_upgrade_three_by_three"));slots.setStackInSlot(1,aa("drill_upgrade_silk_touch"));
            DrillItem.writeSlotsToNBT(slots,stack);
            stack.func_77966_a(net.minecraft.enchantment.Enchantments.field_185307_s,1);
            drill.setEnergy(stack,3000);user.func_184611_a(Hand.MAIN_HAND,stack);
            AxisAlignedBB box=new AxisAlignedBB(center).func_186662_g(2);
            java.util.List<ItemEntity> prior=w.func_217357_a(ItemEntity.class,box);
            java.util.List<BlockPos> wall=new java.util.ArrayList<>();
            for(int x=-1;x<=1;x++)for(int y=-1;y<=1;y++){
                BlockPos pos=center.func_177982_a(x,y,0);ok(empty(w,pos),"墙面空位");wall.add(pos);
            }
            BlockPos chest=center.func_177982_a(1,1,0),denied=center.func_177982_a(-1,1,0);
            DrillGuard guard=new DrillGuard(user,denied);
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(guard);
            try{
                for(BlockPos pos:wall)w.func_175656_a(pos,block(pos.equals(chest)?"minecraft:chest":"minecraft:stone").func_176223_P());
                BlockRayTraceResult ray=(BlockRayTraceResult)de.ellpeck.actuallyadditions.mod.util.WorldUtil.getNearestBlockWithDefaultReachDistance(w,user);
                ok(ray.func_216350_a().equals(center)&&ray.func_216354_b()==Direction.NORTH,"墙面射线 "+ray.func_216350_a());
                user.field_71134_c.func_180237_b(center);
                for(BlockPos pos:wall)ok(empty(w,pos)!= (pos.equals(chest)||pos.equals(denied)),"保护箱子与禁止采掘位 "+pos);
                ok(guard.hits==8&&guard.rejected==1,"中心和周围各发一次事件 "+guard.hits+"/"+guard.rejected);
                ok(drill.getEnergyStored(stack)==3000-210*7,"只对挖下的七块扣电 "+drill.getEnergyStored(stack));
                int stone=0;
                for(ItemEntity entity:w.func_217357_a(ItemEntity.class,box))if(!prior.contains(entity)&&entity.func_92059_d().func_77973_b()==item("minecraft:stone"))stone+=entity.func_92059_d().func_190916_E();
                ok(stone==7,"精准采集石头 "+stone);
                ok(net.minecraft.enchantment.EnchantmentHelper.func_77506_a(net.minecraft.enchantment.Enchantments.field_185306_r,stack)==0&&net.minecraft.enchantment.EnchantmentHelper.func_77506_a(net.minecraft.enchantment.Enchantments.field_185307_s,stack)==1,"去除临时精准采集并保留耐久");
                w.func_175656_a(center,block("minecraft:stone").func_176223_P());
                BlockPos side=center.func_177982_a(-1,0,0);w.func_175656_a(side,block("minecraft:stone").func_176223_P());
                user.func_226284_e_(true);user.field_71134_c.func_180237_b(center);
                ok(empty(w,center)&&!empty(w,side)&&drill.getEnergyStored(stack)==1320,"潜行单块开采");
                drill.setEnergy(stack,209);user.field_71134_c.func_180237_b(side);
                ok(!empty(w,side)&&drill.getEnergyStored(stack)==209,"欠电不挖掘");
            }finally{
                net.minecraftforge.common.MinecraftForge.EVENT_BUS.unregister(guard);
                for(BlockPos pos:wall)clear(w,pos);
                for(ItemEntity entity:w.func_217357_a(ItemEntity.class,box))if(!prior.contains(entity))entity.func_70106_y();
            }
        });
        test("AA_DRILL_FLOOR",()->{
            BlockPos center=find(w,p).func_177981_b(4);
            FieldPlayer user=new FieldPlayer(w,center.func_177981_b(3),90);
            ItemStack stack=aa("drill_blue");
            DrillItem drill=(DrillItem)stack.func_77973_b();
            net.minecraftforge.items.ItemStackHandler slots=new net.minecraftforge.items.ItemStackHandler(5);
            slots.setStackInSlot(1,aa("drill_upgrade_five_by_five"));DrillItem.writeSlotsToNBT(slots,stack);
            ok(drill.getEnergyUsePerBlock(stack)==100,"只有升级二时未开启大范围");
            slots.setStackInSlot(0,aa("drill_upgrade_three_by_three"));DrillItem.writeSlotsToNBT(slots,stack);
            ok(drill.getEnergyUsePerBlock(stack)==140,"两级范围升级费用");
            drill.setEnergy(stack,3500);user.func_184611_a(Hand.MAIN_HAND,stack);
            AxisAlignedBB box=new AxisAlignedBB(center).func_186662_g(3);
            java.util.List<ItemEntity> prior=w.func_217357_a(ItemEntity.class,box);
            java.util.List<BlockPos> floor=new java.util.ArrayList<>();
            for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++){
                BlockPos pos=center.func_177982_a(x,0,z);ok(empty(w,pos),"地面空位");floor.add(pos);
            }
            try{
                for(BlockPos pos:floor)w.func_175656_a(pos,block("minecraft:stone").func_176223_P());
                user.field_71134_c.func_180237_b(center);
                for(BlockPos pos:floor)ok(empty(w,pos),"垂直向下五乘五开采 "+pos);
                ok(drill.getEnergyStored(stack)==0,"正好耗尽 3500 CF");
            }finally{
                for(BlockPos pos:floor)clear(w,pos);
                for(ItemEntity entity:w.func_217357_a(ItemEntity.class,box))if(!prior.contains(entity))entity.func_70106_y();
            }
        });
        test("AA_DRILL_PLACE",()->{
            BlockPos base=find(w,p).func_177981_b(4),above=base.func_177984_a();
            FieldPlayer user=new FieldPlayer(w,base.func_177981_b(3),90);
            ItemStack drill=aa("drill_blue"),upgrade=aa("drill_upgrade_block_placing");
            user.field_71071_by.field_70461_c=4;user.func_184611_a(Hand.MAIN_HAND,upgrade);
            upgrade.func_77957_a(w,user,Hand.MAIN_HAND);
            ok(de.ellpeck.actuallyadditions.mod.items.ItemDrillUpgrade.getSlotToPlaceFrom(upgrade)==4,"记住第五个快捷槽");
            net.minecraftforge.items.ItemStackHandler slots=new net.minecraftforge.items.ItemStackHandler(5);
            slots.setStackInSlot(4,upgrade);DrillItem.writeSlotsToNBT(slots,drill);
            user.field_71071_by.field_70461_c=0;user.func_184611_a(Hand.MAIN_HAND,drill);
            ItemStack blocks=stack("minecraft:oak_planks");blocks.func_190920_e(2);user.field_71071_by.func_70299_a(4,blocks);
            try{
                w.func_175656_a(base,block("minecraft:stone").func_176223_P());
                drill.func_196084_a(new ItemUseContext(user,Hand.MAIN_HAND,hit(base)));
                ok(user.func_184614_ca()==drill&&user.field_71071_by.func_70301_a(4).func_190916_E()==1&&w.func_180495_p(above).func_177230_c()==block("minecraft:oak_planks"),"放置板材并换回手钻");
                user.field_71071_by.func_70299_a(4,aa("drill_black"));clear(w,above);
                drill.func_196084_a(new ItemUseContext(user,Hand.MAIN_HAND,hit(base)));
                ok(user.func_184614_ca()==drill&&empty(w,above),"手钻不能递归使用另一支手钻");
            }finally{clear(w,above);clear(w,base);}
        });
        test("AA_ELECTRIC",()->{
            int rank=0;
            for(String id:new String[]{"single","double","triple","quadruple","quintuple"}){
                ItemStack cell=aa(id+"_battery");rank++;
                ok(powered(cell).getMaxEnergyStored(cell)==rank*1000000,"电池 "+id+" 容量");
                ok(powered(cell).receiveEnergy(cell,99999,true)==rank*5000&&powered(cell).getEnergyStored(cell)==0,"模拟充电 "+id);
                ok(powered(cell).receiveEnergy(cell,99999,false)==rank*5000&&powered(cell).getEnergyStored(cell.func_77946_l())==rank*5000,"取电与复制 "+id);
            }
            FieldPlayer user=new FieldPlayer(w,find(w,p).func_177981_b(8),0);
            ItemStack cell=aa("single_battery"),drill=aa("drill_white");
            powered(cell).setEnergy(cell,8500);
            user.func_184611_a(Hand.MAIN_HAND,cell);user.field_71071_by.func_70299_a(1,drill);
            user.func_226284_e_(true);cell.func_77957_a(w,user,Hand.MAIN_HAND);user.func_226284_e_(false);
            cell.func_77945_a(w,user,0,true);
            ok(powered(cell).getEnergyStored(cell)==3500&&powered(drill).getEnergyStored(drill)==5000,"手持电池向背包供电");
            user.func_226284_e_(true);cell.func_77957_a(w,user,Hand.MAIN_HAND);user.func_226284_e_(false);
            cell.func_77945_a(w,user,0,true);
            ok(powered(cell).getEnergyStored(cell)==3500&&powered(drill).getEnergyStored(drill)==5000,"关闭放电不再耗电");
            cell.func_196082_o().func_74757_a("DischargeMode",true);
            cell.func_77945_a(w,user,0,true);
            ok(powered(cell).getEnergyStored(cell)==3500,"新版开关优先");
            cell.func_196082_o().func_82580_o("IsEnabled");cell.func_77945_a(w,user,0,true);
            ok(powered(cell).getEnergyStored(cell)==0&&powered(drill).getEnergyStored(drill)==8500,"旧放电模式继续给背包供电");
            user.func_226284_e_(true);cell.func_77957_a(w,user,Hand.MAIN_HAND);user.func_226284_e_(false);
            ok(!de.ellpeck.actuallyadditions.mod.util.ItemUtil.isEnabled(cell),"旧电池切换后由新版开关接管");
            ok(powered(drill).getMaxEnergyStored(drill)==500000&&powered(aa("teleport_staff")).getMaxEnergyStored(aa("teleport_staff"))==500000,"手钻与法杖各 50 万 CF");
        });
        test("AA_WATER_BOWL",()->{
            BlockPos base=find(w,p).func_177981_b(5),water=base.func_177984_a();
            FieldPlayer user=new FieldPlayer(w,base.func_177981_b(3),90);
            try{
                w.func_175656_a(base,block("minecraft:stone").func_176223_P());
                w.func_175656_a(water,block("minecraft:water").func_176223_P());
                user.func_184611_a(Hand.MAIN_HAND,stack("minecraft:bowl"));
                BlockRayTraceResult ray=(BlockRayTraceResult)de.ellpeck.actuallyadditions.mod.util.WorldUtil.getNearestBlockWithDefaultReachDistance(w,user,true,false,false);
                ok(ray.func_216350_a().equals(water)&&ray.func_216354_b()==Direction.UP,"水面射线 "+ray.func_216350_a());
                net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickItem e=new net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickItem(user,Hand.MAIN_HAND);
                net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(e);
                ItemStack bowl=user.func_184614_ca();
                ok(e.isCanceled()&&bowl.func_77973_b()==item(AA+"water_bowl")&&empty(w,water),"真实取水事件");
                ItemStack after=bowl.func_77957_a(w,user,Hand.MAIN_HAND).func_188398_b();
                ok(after.func_77973_b()==item("minecraft:bowl")&&w.func_180495_p(water).func_177230_c()==block("minecraft:water"),"放水并返回空碗");
                ItemStack ring=aa("ring_of_liquid_banning");powered(ring).setEnergy(ring,350);
                user.func_184611_a(Hand.MAIN_HAND,ring);user.func_226284_e_(true);
                ring.func_77945_a(w,user,0,true);ok(!empty(w,water)&&powered(ring).getEnergyStored(ring)==350,"潜行暂停除水");
                user.func_226284_e_(false);ring.func_77945_a(w,user,0,true);
                ok(empty(w,water)&&powered(ring).getEnergyStored(ring)==0,"禁液指环移除水源并扣 350 CF");
            }finally{clear(w,water);clear(w,base);}
        });
        test("AA_MAGNET",()->{
            BlockPos base=find(w,p).func_177981_b(10);
            FieldPlayer user=new FieldPlayer(w,base,0);
            ItemStack ring=aa("ring_of_magnetizing");
            ok(powered(ring).getMaxEnergyStored(ring)==3000000,"磁力指环上限");
            powered(ring).setEnergy(ring,20);
            ItemEntity drop=new ItemEntity(w,user.func_226277_ct_()+3,user.func_226278_cu_(),user.func_226281_cx_(),aa("canola"));
            try{
                drop.func_213293_j(0,0,0);ok(w.func_217376_c(drop),"加入专用掉落物");
                user.func_226284_e_(true);ring.func_77945_a(w,user,1,false);
                ok(powered(ring).getEnergyStored(ring)==20&&drop.func_213322_ci().field_72450_a==0,"潜行暂停磁吸");
                user.func_226284_e_(false);ring.func_77945_a(w,user,1,false);
                ok(powered(ring).getEnergyStored(ring)==10&&drop.func_70089_S()&&drop.func_213322_ci().field_72450_a<0,"向玩家移动并消耗 10 CF");
                drop.getPersistentData().func_74757_a("PreventRemoteMovement",true);
                ring.func_77945_a(w,user,1,false);ok(powered(ring).getEnergyStored(ring)==10,"尊重禁远程移动标记");
            }finally{drop.func_70106_y();}
        });
        test("AA_FLUID_LINK",()->{
            BlockPos a=find(w,p).func_177982_a(0,4,0),b=a.func_177972_a(Direction.EAST),top=b.func_177984_a(),side=b.func_177972_a(Direction.SOUTH);
            ItemStack held=p.func_184614_ca();boolean sneaking=p.func_225608_bj_();
            try{
                TileEntityLaserRelayFluids send=(TileEntityLaserRelayFluids)place(w,a,"laser_relay_fluids");
                TileEntityLaserRelayFluids receive=(TileEntityLaserRelayFluids)place(w,b,"laser_relay_fluids");
                TileEntityFluidCollector first=(TileEntityFluidCollector)place(w,top,"fluid_placer");
                TileEntityFluidCollector second=(TileEntityFluidCollector)place(w,side,"fluid_placer");
                ItemStack wrench=aa("laser_wrench");p.func_184611_a(Hand.MAIN_HAND,wrench);p.func_226284_e_(false);
                for(BlockPos pos:new BlockPos[]{a,b})wrench.func_196084_a(new ItemUseContext(p,Hand.MAIN_HAND,hit(pos)));
                send.saveDataOnChangeOrWorldStart();receive.saveDataOnChangeOrWorldStart();
                net.minecraftforge.fluids.capability.IFluidHandler pipe=send.getFluidHandler(Direction.DOWN).orElse(null);
                net.minecraftforge.fluids.capability.IFluidHandler.FluidAction exec=net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE,sim=net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.SIMULATE;
                net.minecraftforge.fluids.FluidStack water=new net.minecraftforge.fluids.FluidStack(net.minecraft.fluid.Fluids.field_204546_a,1000);
                first.tank.fill(new net.minecraftforge.fluids.FluidStack(net.minecraft.fluid.Fluids.field_204546_a,7900),exec);
                ok(send.getNetwork()!=null&&pipe.getTanks()==1&&pipe.isFluidValid(0,water),"液体管道与能力");
                ok(pipe.fill(water,sim)==1000&&first.tank.getFluidAmount()==7900&&second.tank.getFluidAmount()==0,"模拟分流不修改库存");
                ok(pipe.fill(water,exec)==1000&&first.tank.getFluidAmount()==8000&&second.tank.getFluidAmount()==900&&water.getAmount()==1000,"单桶分成 100 与 900 毫桶");
                water.setAmount(1);ok(pipe.fill(water,exec)==1&&second.tank.getFluidAmount()==901,"极小流量");
                send.onCompassAction(p);ok(pipe.fill(water,exec)==0,"仅输出端拒绝接收");
            }finally{clear(w,top);clear(w,side);clear(w,b);clear(w,a);p.func_184611_a(Hand.MAIN_HAND,held);p.func_226284_e_(sneaking);}
        });
        test("AA_ITEM_PRIORITY",()->{
            BlockPos box=find(w,p).func_177982_a(0,4,0),a=box.func_177972_a(Direction.WEST),b=box.func_177972_a(Direction.EAST),viewer=a.func_177984_a();
            ItemStack held=p.func_184614_ca();boolean sneaking=p.func_225608_bj_();
            try{
                TileEntityLaserRelayItem low=(TileEntityLaserRelayItem)place(w,a,"laser_relay_item");
                TileEntityLaserRelayItemAdvanced high=(TileEntityLaserRelayItemAdvanced)place(w,b,"laser_relay_item_advanced");
                Crates.Storage one=(Crates.Storage)place(w,box,"small_crate");
                TileEntityItemInterface inlet=(TileEntityItemInterface)place(w,viewer,"item_interface");
                high.leftFilter.filterInventory.setStackInSlot(0,aa("canola"));
                high.rightFilter.filterInventory.setStackInSlot(0,aa("rice"));
                ItemStack wrench=aa("laser_wrench");p.func_184611_a(Hand.MAIN_HAND,wrench);p.func_226284_e_(false);
                for(BlockPos pos:new BlockPos[]{a,b})wrench.func_196084_a(new ItemUseContext(p,Hand.MAIN_HAND,hit(pos)));
                low.saveDataOnChangeOrWorldStart();high.saveDataOnChangeOrWorldStart();inlet.saveDataOnChangeOrWorldStart();
                net.minecraftforge.items.IItemHandler view=inlet.getItemHandler(Direction.UP).orElse(null);
                ok(view!=null&&view.getSlots()==117,"同一个箱子只映射一次");
                ok(!view.isItemValid(0,aa("rice"))&&!view.insertItem(0,aa("rice"),false).func_190926_b(),"普通端不得绕过高优先级输入过滤");
                ok(view.insertItem(0,aa("canola"),true).func_190926_b()&&one.inv.getStackInSlot(0).func_190926_b(),"模拟插入保持库存");
                ok(view.insertItem(0,aa("canola"),false).func_190926_b()&&view.extractItem(0,1,false).func_190926_b(),"高级端输出过滤独立");
                p.func_184611_a(Hand.MAIN_HAND,stack("minecraft:compass"));
                for(int n=0;n<11;n++)interact(w,a,p);
                ok(low.getPriority()>high.getPriority()&&view.getSlots()==117,"指南针修改路径优先级");
                ok(view.extractItem(0,1,false).func_77973_b()==item(AA+"canola"),"高优先级切换后可以取出");
                p.func_226284_e_(true);
                net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock click=new net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock(p,Hand.MAIN_HAND,a,hit(a));
                net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(click);
                ok(!click.isCanceled()&&click.getUseBlock()==net.minecraftforge.eventbus.api.Event.Result.ALLOW,"潜行手持指南针仍会交互");
                for(int n=0;n<2;n++)interact(w,a,p);
                ok(low.getPriority()<high.getPriority()&&!view.isItemValid(0,aa("rice")),"潜行降低优先级后恢复筛选");
                p.func_226284_e_(false);
                for(int n=0;n<2;n++)interact(w,a,p);
                clear(w,box);
                ok(!view.insertItem(0,aa("canola"),false).func_190926_b()&&one.inv.getStackInSlot(0).func_190926_b(),"不得写入已拆除的容器");
                Crates.Storage replacement=(Crates.Storage)place(w,box,"medium_crate");
                low.saveDataOnChangeOrWorldStart();high.saveDataOnChangeOrWorldStart();
                ok(view.getSlots()==234&&view.insertItem(233,aa("rice"),false).func_190926_b()&&replacement.inv.getStackInSlot(233).func_77973_b()==item(AA+"rice"),"换箱后末槽按新容量更新");
            }finally{
                clear(w,viewer);clear(w,box);clear(w,b);clear(w,a);p.func_184611_a(Hand.MAIN_HAND,held);p.func_226284_e_(sneaking);
            }
        });
        test("AA_ITEM_LINK",()->{
            BlockPos viewer=find(w,p).func_177982_a(0,4,0),a=viewer.func_177972_a(Direction.EAST),b=a.func_177972_a(Direction.EAST);
            BlockPos top=a.func_177984_a(),back=b.func_177984_a(),src=viewer.func_177984_a(),dst=viewer.func_177977_b();
            ItemStack held=p.func_184614_ca();boolean sneaking=p.func_225608_bj_();
            try{
                TileEntityLaserRelayItem send=(TileEntityLaserRelayItem)place(w,a,"laser_relay_item");
                TileEntityLaserRelayItemAdvanced receive=(TileEntityLaserRelayItemAdvanced)place(w,b,"laser_relay_item_advanced");
                Crates.Storage lower=(Crates.Storage)place(w,top,"small_crate"),higher=(Crates.Storage)place(w,back,"small_crate");
                TileEntityItemInterfaceHopping hopper=(TileEntityItemInterfaceHopping)place(w,viewer,"hopping_item_interface");
                Crates.Storage source=(Crates.Storage)place(w,src,"small_crate"),target=(Crates.Storage)place(w,dst,"small_crate");
                receive.leftFilter.filterInventory.setStackInSlot(0,aa("canola"));
                ItemStack wrench=aa("laser_wrench");p.func_184611_a(Hand.MAIN_HAND,wrench);p.func_226284_e_(false);
                for(BlockPos pos:new BlockPos[]{a,b})wrench.func_196084_a(new ItemUseContext(p,Hand.MAIN_HAND,hit(pos)));
                send.saveDataOnChangeOrWorldStart();receive.saveDataOnChangeOrWorldStart();hopper.saveDataOnChangeOrWorldStart();
                net.minecraftforge.items.IItemHandler view=hopper.getItemHandler(Direction.UP).orElse(null);
                ok(view!=null&&view.getSlots()==234,"两个远端箱共 234 槽 "+(view==null?0:view.getSlots()));
                ok(!view.insertItem(0,aa("black_quartz"),false).func_190926_b()&&view.insertItem(117,aa("black_quartz"),false).func_190926_b(),"按优先级筛选和第二箱首槽");
                ok(lower.inv.getStackInSlot(0).func_77973_b()==item(AA+"black_quartz")&&higher.inv.getStackInSlot(0).func_190926_b(),"不同箱子的槽号不重叠");
                ok(!view.extractItem(117,1,false).func_190926_b(),"跨箱取出");
                ItemStack batch=aa("canola");batch.func_190920_e(7);source.inv.setStackInSlot(0,batch);
                for(int t=0;t<10;t++)hopper.updateEntity();
                ok(source.inv.getStackInSlot(0).func_190916_E()==3&&higher.inv.getStackInSlot(0).func_190916_E()==4&&target.inv.getStackInSlot(0).func_190926_b(),"漏斗抽四个且空输出白名单拦截");
                receive.rightFilter.filterInventory.setStackInSlot(0,aa("canola"));
                for(int t=0;t<10;t++)hopper.updateEntity();
                ok(source.inv.getStackInSlot(0).func_190926_b()&&higher.inv.getStackInSlot(0).func_190916_E()==3&&target.inv.getStackInSlot(0).func_190916_E()==4,"按过滤条件分配 7 件物品");
                clear(w,b);ok(view.getSlots()==0,"断开后清除旧槽号");
            }finally{clear(w,src);clear(w,dst);clear(w,viewer);clear(w,top);clear(w,back);clear(w,b);clear(w,a);p.func_184611_a(Hand.MAIN_HAND,held);p.func_226284_e_(sneaking);}
        });
        test("AA_LAVA",()->{
            BlockPos base=find(w,p).func_177982_a(0,3,0),top=base.func_177984_a();
            Direction[] sides={Direction.WEST,Direction.EAST,Direction.NORTH,Direction.SOUTH};
            ok(w.func_175623_d(base)&&w.func_175623_d(top),"工厂空位");
            for(Direction side:sides)ok(w.func_175623_d(top.func_177972_a(side)),"外壳空位");
            try{
                TileEntityLavaFactoryController machine=(TileEntityLavaFactoryController)place(w,base,"lava_factory_controller");
                machine.storage.setEnergyStored(3000000);
                ok(machine.storage.getEnergyStored()==3000000&&machine.isMultiblock()==0,"岩浆工厂储能与缺失外壳");
                for(Direction side:sides)w.func_175656_a(top.func_177972_a(side),block(AA+"lava_factory_casing").func_176223_P());
                ok(machine.isMultiblock()==2,"工厂结构完整");
                for(int n=0;n<199;n++)machine.updateEntity();
                ok(w.func_175623_d(top),"第 199 刻未出岩浆");
                CompoundNBT saved=machine.func_189515_b(new CompoundNBT());machine.func_230337_a_(w.func_180495_p(base),saved);
                machine.updateEntity();
                ok(machine.isMultiblock()==1&&machine.storage.getEnergyStored()==2850000,"第 200 刻耗 150000 CF");
                clear(w,top);clear(w,base);
                for(Direction side:sides)w.func_175656_a(top.func_177972_a(side),block("minecraft:lava").func_176223_P());
                TileEntityHeatCollector collector=(TileEntityHeatCollector)place(w,top,"heat_collector");
                collector.updateEntity();
                ok(collector.storage.getEnergyStored()==40,"四面热源产出 40 CF");
                w.func_175656_a(top.func_177972_a(Direction.NORTH),block("minecraft:magma_block").func_176223_P());
                collector.updateEntity();ok(collector.storage.getEnergyStored()==40,"三面源岩浆不启动");
            }finally{clear(w,top);clear(w,base);for(Direction side:sides)clear(w,top.func_177972_a(side));}
        });
        test("AA_FLUID",()->{
            BlockPos pos=find(w,p),target=pos.func_177972_a(Direction.NORTH);
            ok(w.func_175623_d(target),"流体空位");
            net.minecraftforge.fluids.capability.IFluidHandler.FluidAction execute=net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE;
            net.minecraftforge.fluids.FluidStack water=new net.minecraftforge.fluids.FluidStack(net.minecraft.fluid.Fluids.field_204546_a,2000);
            try{
                TileEntityFluidCollector fill=(TileEntityFluidCollector)place(w,pos,"fluid_placer");
                ok(fill.isPlacer&&fill.tank.fill(water,execute)==2000&&fill.tank.drain(1000,execute).isEmpty(),"只能从外部向放置器注水");
                fill.activateOnPulse();fill.activateOnPulse();
                ok(w.func_180495_p(target).func_177230_c()==block("minecraft:water")&&fill.tank.getFluidAmount()==1000,"两次脉冲只放一桶");
                clear(w,pos);
                TileEntityFluidCollector pull=(TileEntityFluidCollector)place(w,pos,"fluid_collector");
                ok(!pull.isPlacer&&pull.tank.fill(water,execute)==0,"收集器拒绝外来液体");
                pull.activateOnPulse();
                ok(w.func_175623_d(target)&&pull.tank.getFluidAmount()==1000&&pull.tank.drain(1000,execute).getAmount()==1000,"收回一桶并允许导出");
            }finally{clear(w,pos);clear(w,target);}
        });
        test("AA_BREAKER",()->{
            BlockPos pos=find(w,p).func_177982_a(0,4,0),near=pos.func_177972_a(Direction.NORTH),far=pos.func_177982_a(0,0,-8);
            for(int d=0;d<=8;d++)ok(w.func_175623_d(pos.func_177982_a(0,0,-d)),"八格直线空位");
            try{
                TileEntityBreaker place=(TileEntityBreaker)place(w,pos,"placer");
                place.inv.setStackInSlot(0,stack("minecraft:stone"));
                place.activateOnPulse();
                ok(w.func_180495_p(near).func_177230_c()==block("minecraft:stone")&&place.inv.getStackInSlot(0).func_190926_b(),"普通放置器放置石头");
                clear(w,pos);
                TileEntityBreaker breaker=(TileEntityBreaker)place(w,pos,"breaker");
                breaker.activateOnPulse();
                ok(w.func_175623_d(near)&&breaker.inv.getStackInSlot(0).func_77973_b()==item("minecraft:cobblestone"),"破坏器收取圆石");
                clear(w,pos);
                TileEntityLongRangeBreaker ranged=(TileEntityLongRangeBreaker)place(w,pos,"long_range_breaker");
                for(BlockPos target:new BlockPos[]{near,far})w.func_175656_a(target,block("minecraft:dirt").func_176223_P());
                ranged.storage.setEnergyStored(40);ranged.activateOnPulse();
                ok(w.func_175623_d(near)&&w.func_175623_d(far)&&ranged.inv.getStackInSlot(0).func_190916_E()==2&&ranged.storage.getEnergyStored()==30,"长距首末两格各耗 5 CF");
            }finally{clear(w,pos);clear(w,near);clear(w,far);}
        });
        test("AA_SHOCK",()->{
            BlockPos pos=find(w,p),wire=pos.func_177982_a(1,0,0),far=pos.func_177982_a(0,0,6);
            try{
                TileEntityShockSuppressor tile=(TileEntityShockSuppressor)place(w,pos,"shock_suppressor");
                tile.storage.setEnergyStored(600);tile.updateEntity();
                net.minecraft.world.Explosion scene=new net.minecraft.world.Explosion(w,null,pos.func_177958_n(),pos.func_177956_o(),pos.func_177952_p(),1F,new java.util.ArrayList<>(java.util.Arrays.asList(wire,far)));
                ItemEntity nearby=new ItemEntity(w,pos.func_177958_n()+.5,pos.func_177956_o()+.5,pos.func_177952_p()+.5,aa("canola"));
                net.minecraftforge.event.world.ExplosionEvent.Detonate event=new net.minecraftforge.event.world.ExplosionEvent.Detonate(w,scene,new java.util.ArrayList<>(java.util.Arrays.asList(nearby)));
                de.ellpeck.actuallyadditions.mod.blocks.BlockShockSuppressor machine=(de.ellpeck.actuallyadditions.mod.blocks.BlockShockSuppressor)block(AA+"shock_suppressor");
                w.func_175656_a(wire,block("minecraft:redstone_block").func_176223_P());machine.onExplosion(event);
                ok(event.getAffectedBlocks().size()==2&&tile.storage.getEnergyStored()==600,"红石关闭保护");
                clear(w,wire);machine.onExplosion(event);
                ok(event.getAffectedBlocks().size()==1&&event.getAffectedBlocks().contains(far)&&event.getAffectedEntities().isEmpty()&&tile.storage.getEnergyStored()==0,"五格内保护方块和实体，每个 300 CF");
            }finally{clear(w,pos);clear(w,wire);}
        });
        test("AA_XP",()->{
            BlockPos pos=find(w,p).func_177982_a(0,7,0);
            ok(w.func_175623_d(pos),"经验测试空位");
            net.minecraft.entity.item.ExperienceOrbEntity orb=new net.minecraft.entity.item.ExperienceOrbEntity(w,pos.func_177958_n()+.5,pos.func_177956_o()+.5,pos.func_177952_p()+.5,25);
            try{
                TileEntityXPSolidifier tile=(TileEntityXPSolidifier)place(w,pos,"xp_solidifier");
                tile.setRedstonePowered(true);ok(w.func_217376_c(orb),"加入经验球");tile.updateEntity();
                ok(orb.func_70089_S()&&tile.amount==0,"红石暂停吸取");
                tile.setRedstonePowered(false);tile.updateEntity();
                CompoundNBT n=tile.func_189515_b(new CompoundNBT());tile.func_230337_a_(w.func_180495_p(pos),n);
                ok(!orb.func_70089_S()&&tile.amount==3&&n.func_74762_e("SinglePointAmount")==1,"25 点经验形成三份并保留余数");
                tile.updateEntity();ok(tile.inv.getStackInSlot(0).func_190916_E()==3,"固态经验输出");
                for(int level:new int[]{0,5,15,30,101,1000,21862})ok(TileEntityXPSolidifier.getLevelForExperience(TileEntityXPSolidifier.getExperienceForLevel(level))==level,"经验换算 "+level);
            }finally{orb.func_70106_y();clear(w,pos);}
        });
        test("AA_GARDEN",()->{
            BlockPos soil=find(w,p),crop=soil.func_177984_a(),shade=crop.func_177984_a(),top=shade.func_177984_a();
            ok(w.func_175623_d(crop)&&w.func_175623_d(shade)&&w.func_175623_d(top),"温室空位");
            BlockPos wall=soil.func_177982_a(1,0,0);
            try{
                w.func_175656_a(soil,block("minecraft:stone").func_176223_P());
                BlockState torch=block(AA+"tiny_torch").func_176223_P();
                ok(torch.func_185906_d()==10&&torch.func_196955_c(w,crop)&&!torch.func_196955_c(w,top),"小火把亮度和支撑面");
                BlockState east=torch.func_206870_a(de.ellpeck.actuallyadditions.mod.jurassic.Garden.SmallTorch.FACE,Direction.EAST);
                ok(east.func_196955_c(w,wall)&&!east.func_196955_c(w,crop),"东墙面方向");
                w.func_175656_a(soil,block("minecraft:farmland").func_176223_P());
                w.func_175656_a(crop,block("minecraft:wheat").func_176223_P());
                de.ellpeck.actuallyadditions.mod.jurassic.Garden.Glass glass=(de.ellpeck.actuallyadditions.mod.jurassic.Garden.Glass)block(AA+"greenhouse_glass");
                w.func_175656_a(top,glass.func_176223_P());
                ok(w.func_180495_p(top).func_185901_i()==BlockRenderType.MODEL&&w.func_205220_G_().func_205359_a(top,glass),"玻璃可见并有计划刻");
                ok(crop.equals(glass.target(w,top)),"可对下方作物生效");
                w.func_175656_a(shade,block("minecraft:stone").func_176223_P());
                ok(glass.target(w,top)==null,"中间有遮挡停止生长");
            }finally{clear(w,top);clear(w,shade);clear(w,crop);clear(w,soil);}
        });
        test("AA_LAMPS",()->{
            BlockPos source=find(w,p),lamp=source.func_177972_a(Direction.EAST),adjacent=lamp.func_177984_a(),wire=source.func_177984_a();
            ok(w.func_175623_d(adjacent)&&w.func_175623_d(wire),"彩灯空位");
            boolean sneaking=p.func_225608_bj_();ItemStack hand=p.func_184614_ca(),off=p.func_184592_cb();
            try{
                w.func_175656_a(source,block(AA+"lamp_controller").func_176223_P().func_206870_a(net.minecraft.state.properties.BlockStateProperties.field_208155_H,Direction.EAST));
                w.func_175656_a(lamp,block(AA+"lamp_red").func_176223_P());
                w.func_175656_a(adjacent,block(AA+"lamp_blue").func_176223_P());
                w.func_175656_a(wire,block("minecraft:redstone_block").func_176223_P());
                ok(w.func_180495_p(lamp).func_185906_d()==15&&w.func_180495_p(adjacent).func_185906_d()==0,"控制器只点亮朝向上的灯");
                clear(w,wire);ok(w.func_180495_p(lamp).func_185906_d()==0,"撤去红石");
                p.func_226284_e_(true);p.func_184611_a(Hand.MAIN_HAND,aa("black_quartz"));interact(w,lamp,p);p.func_226284_e_(false);
                ok(w.func_180495_p(lamp).func_185906_d()==15,"潜行开关");
                p.func_184611_a(Hand.OFF_HAND,stack("minecraft:blue_dye"));
                BlockState before=w.func_180495_p(lamp);
                before.func_177230_c().func_225533_a_(before,w,lamp,p,Hand.OFF_HAND,hit(lamp));
                ok(p.func_184614_ca().func_77973_b()==item(AA+"black_quartz")&&w.func_180495_p(lamp).func_177230_c()==block(AA+"lamp_blue")&&w.func_180495_p(lamp).func_185906_d()==15,"副手染色后主手与亮度保留");
            }finally{p.func_226284_e_(sneaking);p.func_184611_a(Hand.MAIN_HAND,hand);p.func_184611_a(Hand.OFF_HAND,off);clear(w,wire);clear(w,source);clear(w,lamp);clear(w,adjacent);}
        });
        test("AA_OLD_SETTINGS",()->{
            int[] defaults={10,6,8,15,14};
            for(int i=0;i<defaults.length;i++)ok(LegacySettings.attempts(i)==defaults[i],"原包植物尝试次数 "+i);
            ok(LegacySettings.caveChance.get()==20&&LegacySettings.quartz.get()&&LegacySettings.groves.get()&&LegacySettings.treasure.get(),"石英、洞穴和海底宝箱");
            ok(LegacySettings.jamHouse.get()&&LegacySettings.farm.get()&&LegacySettings.noOre.get().isEmpty()&&LegacySettings.noPlants.get().isEmpty(),"村庄和默认维度名单");
            ok(LegacySettings.updateInterval.get()==5&&LegacySettings.diggerExtra.get().isEmpty()&&LegacySettings.diggerBlocked.get().isEmpty(),"机器同步间隔及两种开采名单");
            ok(LegacySettings.solidXP.get()&&LegacySettings.spiderWeb.get()&&LegacySettings.batWing.get(),"掉落开关");
        });
        test("AA_DROPS",()->{
            for(String mob:new String[]{"bat","spider"}){
                net.minecraft.entity.LivingEntity target=(net.minecraft.entity.LivingEntity)net.minecraftforge.registries.ForgeRegistries.ENTITIES.getValue(new ResourceLocation("minecraft:"+mob)).func_200721_a(w);
                java.util.List<ItemEntity> drops=new java.util.ArrayList<>();
                net.minecraftforge.event.entity.living.LivingDropsEvent event=new net.minecraftforge.event.entity.living.LivingDropsEvent(target,DamageSource.func_76365_a(p),drops,10,true);
                if(mob.equals("bat"))Equipment.drops(event);else new de.ellpeck.actuallyadditions.mod.event.CommonEvents().onEntityDropEvent(event);
                Item expected=item(mob.equals("bat")?AA+"bats_wing":"minecraft:cobweb");
                ok(drops.stream().anyMatch(d->d.func_92059_d().func_77973_b()==expected),mob+" 玩家击败时掉落");
                target.func_70106_y();
            }
        });
        test("AA_LEAVES",()->{
            BlockPos pos=find(w,p).func_177982_a(0,10,0),leaf=pos.func_177982_a(7,0,0);
            ok(w.func_175623_d(pos)&&w.func_175623_d(leaf),"树叶测试空位");
            try{
                TileEntityLeafGenerator tile=(TileEntityLeafGenerator)place(w,pos,"leaf_generator");
                w.func_175656_a(leaf,block("minecraft:oak_leaves").func_176223_P());
                tile.setRedstonePowered(true);
                for(int n=0;n<7;n++)tile.updateEntity();
                ok(tile.storage.getEnergyStored()==0&&!w.func_175623_d(leaf),"红石暂停");
                tile.setRedstonePowered(false);
                for(int n=0;n<6;n++)tile.updateEntity();
                ok(tile.storage.getEnergyStored()==300&&w.func_175623_d(leaf),"边界树叶六刻产出 300 CF");
            }finally{clear(w,pos);clear(w,leaf);}
        });
        test("AA_FILTER",()->{
            FilterSettings f=new FilterSettings(12,true,false,false);
            ItemStack raw=aa("canola"),named=raw.func_77946_l();named.func_196082_o().func_74778_a("QA","测试");
            ok(!f.check(raw),"空白名单拦截全部");
            f.filterInventory.setStackInSlot(11,named);
            ok(f.check(raw)&&!f.check(aa("black_quartz")),"只看物品");
            f.onButtonPressed(1);ok(!f.check(raw)&&f.check(named),"严格标签");
            f.onButtonPressed(2);ok(f.respectMod&&!f.respectNBT&&f.check(aa("black_quartz"))&&!f.check(stack("minecraft:iron_ore")),"同模组筛选");
            f.onButtonPressed(1);f.onButtonPressed(0);
            ok(!f.respectMod&&f.respectNBT&&f.check(raw)&&!f.check(named),"黑名单保留标签差异");
            ItemStack filter=aa("filter");
            net.minecraftforge.items.ItemStackHandler rows=new net.minecraftforge.items.ItemStackHandler(24);
            rows.setStackInSlot(23,aa("black_quartz"));DrillItem.writeSlotsToNBT(rows,filter);
            f.filterInventory.setStackInSlot(0,filter);
            CompoundNBT n=new CompoundNBT();f.writeToNBT(n,"Test");
            f=new FilterSettings(12,true,false,false);f.readFromNBT(n,"Test");
            ok(!f.check(aa("black_quartz"))&&f.check(raw)&&!f.check(named),"额外 24 格过滤卡与存读");
            f.onButtonPressed(0);
            BlockPos pos=find(w,p);
            ItemEntity drop=new ItemEntity(w,pos.func_177958_n()+.5,pos.func_177956_o()+.5,pos.func_177952_p()+.5,named.func_77946_l());
            try{
                TileEntityRangedCollector c=(TileEntityRangedCollector)place(w,pos,"ranged_collector");
                c.filter=f;
                ok(w.func_217376_c(drop),"加入收集区域");
                c.activateOnPulse();
                ok(!drop.func_70089_S()&&c.inv.getStackInSlot(0).func_77973_b()==raw.func_77973_b(),"脉冲收集匹配物");
            }finally{drop.func_70106_y();clear(w,pos);}
        });
        test("AA_SACK",()->{
            ItemStack bag=aa("travelers_sack"),voidBag=aa("void_sack");
            de.ellpeck.actuallyadditions.mod.event.CommonEvents events=new de.ellpeck.actuallyadditions.mod.event.CommonEvents();
            net.minecraftforge.items.ItemStackHandler old=new net.minecraftforge.items.ItemStackHandler(28);
            old.setStackInSlot(27,aa("canola"));DrillItem.writeSlotsToNBT(old,bag);
            de.ellpeck.actuallyadditions.mod.sack.SackData data=de.ellpeck.actuallyadditions.mod.items.Sack.getData(bag);
            net.minecraftforge.items.IItemHandler slots=data.getHandler();
            int secondary=(p.field_71071_by.field_70461_c+1)%9;
            ItemStack save=p.field_71071_by.func_70301_a(secondary),hand=p.func_184614_ca();
            BlockPos pos=find(w,p);
            try{
                ok(slots.getSlots()==28&&slots.getStackInSlot(0).func_77973_b()==item(AA+"canola")&&!bag.func_196082_o().func_74764_b("Items"),"旧 28 格内容迁移一次");
                FilterSettings f=new FilterSettings(4,true,false,false);f.filterInventory.setStackInSlot(0,aa("canola"));
                f.writeToNBT(bag.func_196082_o(),"Filter");f.writeToNBT(voidBag.func_196082_o(),"Filter");
                bag.func_196082_o().func_74757_a("AutoInsert",true);voidBag.func_196082_o().func_74757_a("AutoInsert",true);
                ItemStack drops=aa("canola");drops.func_190920_e(35);
                ItemEntity entity=new ItemEntity(w,0,0,0,drops);
                p.func_184611_a(Hand.MAIN_HAND,bag);
                events.onItemPickup(new net.minecraftforge.event.entity.player.EntityItemPickupEvent(p,entity));
                ok(entity.func_92059_d().func_190916_E()==35&&slots.getStackInSlot(0).func_190916_E()==1,"手持暂停");
                p.func_184611_a(Hand.MAIN_HAND,ItemStack.field_190927_a);p.field_71071_by.func_70299_a(secondary,bag);
                events.onItemPickup(new net.minecraftforge.event.entity.player.EntityItemPickupEvent(p,entity));
                ok(entity.func_92059_d().func_190926_b()&&slots.getStackInSlot(0).func_190916_E()==36,"拾取合并到同一份存档");
                ok(de.ellpeck.actuallyadditions.mod.sack.SackData.fromNBT(data.toNBT()).get().getHandler().getStackInSlot(0).func_190916_E()==36,"世界数据读回");
                ItemEntity stone=new ItemEntity(w,0,0,0,aa("black_quartz"));
                p.field_71071_by.func_70299_a(secondary,voidBag);p.func_184611_a(Hand.MAIN_HAND,bag);
                events.onItemPickup(new net.minecraftforge.event.entity.player.EntityItemPickupEvent(p,stone));
                ok(!stone.func_92059_d().func_190926_b(),"虚空袋保留非白名单物品");
                ItemEntity seed=new ItemEntity(w,0,0,0,aa("canola"));
                events.onItemPickup(new net.minecraftforge.event.entity.player.EntityItemPickupEvent(p,seed));
                ok(seed.func_92059_d().func_190926_b(),"虚空袋销毁匹配物品");
                Crates.Storage box=(Crates.Storage)place(w,pos,"small_crate");
                bag.func_196084_a(new ItemUseContext(p,Hand.MAIN_HAND,hit(pos)));
                ok(box.inv.getStackInSlot(0).func_190916_E()==36&&slots.getStackInSlot(0).func_190926_b(),"向储物箱倾倒全部");
            }finally{
                p.field_71071_by.func_70299_a(secondary,save);p.func_184611_a(Hand.MAIN_HAND,hand);
                de.ellpeck.actuallyadditions.mod.sack.SackManager.get().removeSack(data.getUuid());clear(w,pos);
            }
        });
        test("AA_SACK_LEGACY",()->{
            ItemStack bag=aa("travelers_sack"),voidBag=aa("void_sack"),hand=p.func_184614_ca();
            int secondary=(p.field_71071_by.field_70461_c+1)%9;
            ItemStack save=p.field_71071_by.func_70301_a(secondary);
            BlockPos pos=find(w,p);
            net.minecraftforge.items.ItemStackHandler old=new net.minecraftforge.items.ItemStackHandler(32);
            old.setStackInSlot(3,aa("black_quartz"));
            ItemStack batch=aa("canola");batch.func_190920_e(9);old.setStackInSlot(31,batch);
            DrillItem.writeSlotsToNBT(old,bag);
            de.ellpeck.actuallyadditions.mod.sack.SackData data=de.ellpeck.actuallyadditions.mod.items.Sack.getData(bag);
            net.minecraftforge.items.IItemHandlerModifiable slots=data.getSpecialHandler();
            Crates.Storage box=null;
            try{
                FilterSettings filter=new FilterSettings(4,false,false,false);
                filter.readFromNBT(bag.func_196082_o(),"Filter");
                ok(!filter.check(aa("black_quartz"))&&filter.check(aa("canola")),"第 4 格是过滤样品");
                ok(slots.getStackInSlot(0).func_190916_E()==9&&slots.getStackInSlot(1).func_190926_b()&&!bag.func_196082_o().func_74764_b("Items"),"第 32 格是真实物品，样品没有变成实物");
                p.func_184611_a(Hand.MAIN_HAND,bag);
                place(w,pos,"shock_suppressor");
                ok(bag.func_196084_a(new ItemUseContext(p,Hand.MAIN_HAND,hit(pos)))==net.minecraft.util.ActionResultType.PASS,"不吞掉非物品容器的右击");
                clear(w,pos);
                box=(Crates.Storage)place(w,pos,"small_crate");
                ItemStack full=aa("black_quartz");full.func_190920_e(64);
                for(int i=1;i<box.inv.getSlots();i++)box.inv.setStackInSlot(i,full.func_77946_l());
                ItemStack partial=aa("canola");partial.func_190920_e(60);box.inv.setStackInSlot(0,partial);
                bag.func_196084_a(new ItemUseContext(p,Hand.MAIN_HAND,hit(pos)));
                ok(box.inv.getStackInSlot(0).func_190916_E()==64&&slots.getStackInSlot(0).func_190916_E()==5,"箱内只余四个空位时袋中留下五个");
                for(int i=1;i<slots.getSlots();i++)slots.setStackInSlot(i,full.func_77946_l());
                slots.setStackInSlot(0,partial.func_77946_l());slots.getStackInSlot(0).func_190920_e(60);
                net.minecraftforge.items.ItemStackHandler previous=new net.minecraftforge.items.ItemStackHandler(28);
                previous.setStackInSlot(27,batch);previous.setStackInSlot(26,aa("black_quartz"));DrillItem.writeSlotsToNBT(previous,bag);
                bag.func_196082_o().func_150295_c("Items",10).func_150305_b(26).func_74778_a("id","minecraft:air");
                de.ellpeck.actuallyadditions.mod.items.Sack.getData(bag);
                ok(slots.getStackInSlot(0).func_190916_E()==64&&bag.func_196082_o().func_150295_c("Items",10).func_150305_b(27).func_74771_c("Count")==5,"导入后保留余量");
                slots.setStackInSlot(0,ItemStack.field_190927_a);
                de.ellpeck.actuallyadditions.mod.items.Sack.getData(bag);
                de.ellpeck.actuallyadditions.mod.items.Sack.getData(bag);
                ok(slots.getStackInSlot(0).func_190916_E()==5&&"minecraft:air".equals(bag.func_196082_o().func_150295_c("Items",10).func_150305_b(26).func_74779_i("id")),"重复打开不复制，未知旧物保留原标签");
                net.minecraftforge.items.ItemStackHandler oldVoid=new net.minecraftforge.items.ItemStackHandler(5);
                oldVoid.setStackInSlot(0,aa("canola"));DrillItem.writeSlotsToNBT(oldVoid,voidBag);
                voidBag.func_196082_o().func_74757_a("AutoInsert",true);
                p.field_71071_by.func_70299_a(secondary,voidBag);
                de.ellpeck.actuallyadditions.mod.event.CommonEvents events=new de.ellpeck.actuallyadditions.mod.event.CommonEvents();
                ItemEntity safe=new ItemEntity(w,0,0,0,aa("canola")),discard=new ItemEntity(w,0,0,0,aa("black_quartz"));
                events.onItemPickup(new net.minecraftforge.event.entity.player.EntityItemPickupEvent(p,safe));
                events.onItemPickup(new net.minecraftforge.event.entity.player.EntityItemPickupEvent(p,discard));
                ok(!safe.func_92059_d().func_190926_b()&&discard.func_92059_d().func_190926_b(),"旧虚空袋首次拾取前先恢复黑名单");
                ItemStack damaged=aa("void_sack");DrillItem.writeSlotsToNBT(oldVoid,damaged);
                damaged.func_196082_o().func_74757_a("AutoInsert",true);
                damaged.func_196082_o().func_150295_c("Items",10).func_150305_b(0).func_74778_a("id","minecraft:air");
                p.field_71071_by.func_70299_a(secondary,damaged);
                events.onItemPickup(new net.minecraftforge.event.entity.player.EntityItemPickupEvent(p,safe));
                ok(!safe.func_92059_d().func_190926_b()&&!damaged.func_196082_o().func_74767_n("AutoInsert")&&damaged.func_196082_o().func_74764_b("LegacyFilterItems"),"失效样品会暂停自动销毁并保留原标签");
            }finally{
                if(box!=null)for(int i=0;i<box.inv.getSlots();i++)box.inv.setStackInSlot(i,ItemStack.field_190927_a);
                p.field_71071_by.func_70299_a(secondary,save);p.func_184611_a(Hand.MAIN_HAND,hand);
                de.ellpeck.actuallyadditions.mod.sack.SackManager.get().removeSack(data.getUuid());clear(w,pos);
            }
        });
        test("AA_MINING",()->{
            BlockPos ore=find(w,p),pos=ore.func_177984_a();
            ok(w.func_175623_d(pos),"采矿机空位");
            try{
                TileEntityVerticalDigger digger=(TileEntityVerticalDigger)place(w,pos,"vertical_digger");
                digger.onlyMineOres=true;digger.checkX=0;digger.checkZ=0;digger.checkY=ore.func_177956_o();
                w.func_175656_a(ore,block("minecraft:dirt").func_176223_P());
                digger.storage.setEnergyStored(7500);
                ok((boolean)call(digger,"mine")&&!w.func_175623_d(ore)&&digger.storage.getEnergyStored()==7500,"矿石模式跳过泥土");
                w.func_175656_a(ore,block("minecraft:iron_ore").func_176223_P());
                digger.storage.setEnergyStored(7499);
                ok(!(boolean)call(digger,"mine")&&!w.func_175623_d(ore),"能量少一点不推进");
                digger.storage.setEnergyStored(7500);
                for(int s=0;s<9;s++)digger.inv.setStackInSlot(s,aa("booklet"));
                ok(!(boolean)call(digger,"mine")&&!w.func_175623_d(ore),"满仓不挖");
                digger.inv.setStackInSlot(8,ItemStack.field_190927_a);
                for(int n=0;n<5;n++)digger.updateEntity();
                ok(w.func_175623_d(ore)&&digger.inv.getStackInSlot(8).func_77973_b()==item("minecraft:iron_ore")&&digger.storage.getEnergyStored()==0,"五刻消耗 7500 CF 收矿");
                digger.onlyMineOres=false;digger.checkX=0;digger.checkZ=0;digger.checkY=ore.func_177956_o();
                digger.inv.setStackInSlot(8,ItemStack.field_190927_a);digger.storage.setEnergyStored(1500);
                w.func_175656_a(ore,block("minecraft:dirt").func_176223_P());
                ok((boolean)call(digger,"mine")&&w.func_175623_d(ore)&&digger.storage.getEnergyStored()==0,"全采模式 1500 CF");
            }finally{clear(w,pos);clear(w,ore);}
        });
        test("AA_FIREWORK",()->{
            BlockPos pos=find(w,p);
            try{
                TileEntityFireworkBox box=(TileEntityFireworkBox)place(w,pos,"firework_box");
                box.intValuePlay=0;box.flightTime=3;box.chargeAmount=4;box.colorAmount=6;
                box.typeChance0=0;box.typeChance4=1;
                ItemStack rocket=(ItemStack)call(box,"makeFirework");
                CompoundNBT values=rocket.func_196082_o().func_74775_l("Fireworks");
                net.minecraft.nbt.ListNBT effects=values.func_150295_c("Explosions",10);
                ok(values.func_74771_c("Flight")==3&&effects.size()==4&&TileEntityFireworkBox.USE_PER_SHOT==300,"飞行时间、装药与能耗");
                for(int k=0;k<4;k++)ok(effects.func_150305_b(k).func_74771_c("Type")==4&&effects.func_150305_b(k).func_74759_k("Colors").length==6,"烟花形状和颜色数");
                ok(!de.ellpeck.actuallyadditions.mod.jurassic.Fireworks.valid(1,0)&&!de.ellpeck.actuallyadditions.mod.jurassic.Fireworks.valid(2,Double.NaN),"越界与无效输入");
            }finally{clear(w,pos);}
        });
        test("AA_RECIPES",()->{
            for(String id:new String[]{"coal_generator","crusher","crusher_double","powered_furnace","fermenting_barrel","canola_press","oil_generator","medium_crate","large_crate","knife","pizza","booklet"}){
                ok(!aa(id).func_190926_b()&&w.func_199532_z().func_215367_a(new ResourceLocation(AA+id)).isPresent(),id+" 注册与配方");
            }
            ok(aa("pizza").func_77988_m()==45&&aa("knife").getContainerItem().func_77952_i()==1,"营养时长与耐久");
        });
        test("AA_INPUTTER",()->{
            BlockPos west=find(w,p),pos=west.func_177982_a(1,0,0),east=west.func_177982_a(2,0,0),top=pos.func_177984_a();
            ok(w.func_175623_d(east)&&w.func_175623_d(top),"输入输出器测试空位");
            try{
                Crates.Storage source=(Crates.Storage)place(w,west,"small_crate");
                Crates.Storage target=(Crates.Storage)place(w,east,"small_crate");
                Inputter.Node route=(Inputter.Node)place(w,pos,"inputter_advanced");
                route.pull.side=5;route.push.side=3;route.pull.start=1;route.pull.end=2;route.push.start=7;route.push.end=8;
                ItemStack whole=aa("canola");whole.func_190920_e(19);
                source.inv.setStackInSlot(0,aa("canola"));source.inv.setStackInSlot(1,whole);
                route.func_73660_a();ok(route.inv.getStackInSlot(0).func_190926_b(),"空白名单阻止抽取");
                route.pull.samples.setStackInSlot(0,aa("canola"));
                w.func_175656_a(top,block("minecraft:redstone_block").func_176223_P());route.func_73660_a();
                ok(source.inv.getStackInSlot(1).func_190916_E()==19,"红石暂停");
                clear(w,top);route.func_73660_a();
                ok(source.inv.getStackInSlot(0).func_190916_E()==1&&source.inv.getStackInSlot(1).func_190926_b()&&route.inv.getStackInSlot(0).func_190916_E()==19,"限定抽取和独立过滤");
                route.push.flags=2;route.push.samples.setStackInSlot(0,aa("black_quartz"));
                CompoundNBT saved=route.func_189515_b(new CompoundNBT());route.func_230337_a_(w.func_180495_p(pos),saved);
                ok(!route.push.allows(aa("black_quartz"))&&route.push.allows(aa("canola")),"黑名单存读");
                ItemStack partial=aa("canola");partial.func_190920_e(57);target.inv.setStackInSlot(7,partial);
                route.func_73660_a();
                ok(target.inv.getStackInSlot(7).func_190916_E()==64&&route.inv.getStackInSlot(0).func_190916_E()==12&&target.inv.getStackInSlot(8).func_190926_b(),"限槽部分插入");
                target.inv.setStackInSlot(7,ItemStack.field_190927_a);route.func_73660_a();
                ok(target.inv.getStackInSlot(7).func_190916_E()==12&&route.inv.getStackInSlot(0).func_190926_b(),"余量再送出");
                clear(w,pos);
                Inputter.Node plain=(Inputter.Node)place(w,pos,"inputter");plain.pull.side=5;plain.push.side=3;plain.func_73660_a();
                ok(target.inv.getStackInSlot(0).func_190916_E()==1&&source.inv.getStackInSlot(0).func_190926_b(),"普通型同刻转运");
            }finally{clear(w,west);clear(w,top);clear(w,pos);clear(w,east);}
        });
        test("AA_VILLAGE",()->{
            net.minecraft.entity.merchant.villager.VillagerProfession job=Village.VENDOR.get();
            ok(net.minecraft.village.PointOfInterestType.func_221047_b(block(AA+"booklet_stand").func_176223_P()).orElse(null)==job.func_221149_b(),"讲台工作站");
            it.unimi.dsi.fastutil.ints.Int2ObjectMap<net.minecraft.entity.merchant.villager.VillagerTrades.ITrade[]> trades=net.minecraft.entity.merchant.villager.VillagerTrades.field_221239_a.get(job);
            ok(trades!=null,"果酱商人交易表");
            java.util.Set<Item> jams=new java.util.HashSet<>(),prices=new java.util.HashSet<>();
            int count=0;
            java.util.Random rng=new java.util.Random(59);
            for(int tier=1;tier<=5;tier++){
                ok(trades.get(tier)!=null&&trades.get(tier).length>=2,"商人等级 "+tier);
                for(net.minecraft.entity.merchant.villager.VillagerTrades.ITrade trade:trades.get(tier)){
                    MerchantOffer offer=trade.func_221182_a(p,rng);
                    if(offer==null||!offer.func_222200_d().func_77973_b().getRegistryName().toString().startsWith(AA+"jam_"))continue;
                    ItemStack output=offer.func_222200_d();jams.add(output.func_77973_b());prices.add(offer.func_222218_a().func_77973_b());
                    ok(output.func_190916_E()>=1&&output.func_190916_E()<=3,"果酱份数");count++;
                }
            }
            ok(count==63&&prices.size()==9&&jams.size()==7,"收购与果酱组合 "+count+"/"+prices.size()+"/"+jams.size());
            for(String region:new String[]{"plains","desert","savanna","taiga","snowy"}){
                net.minecraft.world.gen.feature.jigsaw.JigsawPattern pool=Village.pool(w.func_73046_m(),region);
                ok(pool!=null,"拼图列表 "+region);
                int houses=0,farms=0;
                for(Object piece:pool.func_214943_b(rng)){
                    if(piece.toString().contains(AA+"village/jam_house"))houses++;
                    if(piece.toString().contains(AA+"village/mixed_farm"))farms++;
                }
                ok(houses==5&&farms==5,"村庄权重 "+region+"/"+houses+"/"+farms);
            }
            net.minecraft.world.gen.feature.template.TemplateManager manager=w.func_73046_m().func_240792_aT_();
            net.minecraft.world.gen.feature.template.Template house=manager.func_200219_b(new ResourceLocation(AA+"village/jam_house"));
            net.minecraft.world.gen.feature.template.Template farm=manager.func_200219_b(new ResourceLocation(AA+"village/mixed_farm"));
            ok(house!=null&&house.func_186259_a().equals(new BlockPos(11,8,12))&&farm!=null&&farm.func_186259_a().equals(new BlockPos(13,4,9)),"房屋农田尺寸");
            net.minecraft.world.gen.feature.template.PlacementSettings settings=new net.minecraft.world.gen.feature.template.PlacementSettings();
            ok(house.func_215381_a(new BlockPos(0,0,0),settings,block(AA+"booklet_stand")).size()==1,"果酱屋工作站");
            int plants=0;
            for(String crop:new String[]{"flax","coffee","rice","canola"})plants+=farm.func_215381_a(new BlockPos(0,0,0),settings,block(AA+crop)).size();
            ok(plants==56,"特色田 56 株 "+plants);
        });
        test("AA_DECORATION",()->{
            BlockPos pos=find(w,p),other=pos.func_177982_a(1,0,0);
            try{
                Decoration.Mark stand=(Decoration.Mark)place(w,pos,"booklet_stand");
                ok(!stand.edit(p,false,"coal_generator",0),"无主讲台禁止改写");
                block(AA+"booklet_stand").func_180633_a(w,pos,w.func_180495_p(pos),p,aa("booklet_stand"));
                ok(stand.edit(p,false,"coal_generator",0)&&!stand.edit(p,false,"does_not_exist",0),"讲台存页与物品校验");
                CompoundNBT saved=stand.func_189515_b(new CompoundNBT());
                stand.func_230337_a_(w.func_180495_p(pos),saved);
                ok("coal_generator".equals(stand.text)&&stand.edit(p,false,"crusher",0),"讲台存读与归属");
                CompoundNBT old=saved.func_74737_b(),entry=new CompoundNBT();
                old.func_82580_o("Owner");old.func_82580_o("Text");old.func_82580_o("Recipe");
                old.func_74778_a("Player","AA_test_other");
                entry.func_74778_a("Chapter","empowerer");entry.func_74768_a("Page",2);old.func_218657_a("SavedEntry",entry);
                stand.func_230337_a_(w.func_180495_p(pos),old);
                ok(stand.recipe==2129&&"empowerer".equals(stand.text)&&!stand.edit(p,false,"crusher",0),"旧讲台读入章节且拒绝他人编辑");
                old.func_74778_a("Player",p.func_146103_bH().getName());
                stand.func_230337_a_(w.func_180495_p(pos),old);
                ok(!stand.edit(p,false,"crusher",4095)&&stand.edit(p,false,"crusher",0)&&stand.func_189515_b(new CompoundNBT()).func_186855_b("Owner"),"旧讲台校验页码，首次编辑后绑定放置者 ID");
                Decoration.Mark cloud=(Decoration.Mark)place(w,other,"smiley_cloud");
                ok(cloud.edit(p,true,"Pink Fluffy Unicloud",0)&&w.func_180495_p(other).func_177229_b(Decoration.FLUFFY),"特殊名称");
                saved=cloud.func_189515_b(new CompoundNBT());
                cloud.func_230337_a_(w.func_180495_p(other),saved);
                ok(cloud.text.equals("Pink Fluffy Unicloud")&&!cloud.edit(p,false,"crusher",0),"云朵存读");
                ok(cloud.edit(p,true,"微笑云",0)&&!w.func_180495_p(other).func_177229_b(Decoration.FLUFFY)&&cloud.text.equals("微笑云"),"中文名称复原");
                saved.func_82580_o("Text");saved.func_74778_a("Name","旧云");
                cloud.func_230337_a_(w.func_180495_p(other),saved);
                ok("旧云".equals(cloud.text),"旧微笑云名称");
            }finally{clear(w,pos);clear(w,other);}
        });
        test("AA_CHARGE",()->{
            BlockPos pos=find(w,p);
            try{
                TileEntityEnergizer charge=(TileEntityEnergizer)place(w,pos,"energizer");
                ItemStack battery=aa("single_battery");
                de.ellpeck.actuallyadditions.mod.items.base.ItemEnergy cell=(de.ellpeck.actuallyadditions.mod.items.base.ItemEnergy)battery.func_77973_b();
                int cap=cell.getMaxEnergyStored(battery);
                cell.setEnergy(battery,cap-932);charge.inv.setStackInSlot(0,battery);charge.storage.setEnergyStored(1000);charge.updateEntity();
                battery=charge.inv.getStackInSlot(1);
                ok(!battery.func_190926_b()&&cell.getEnergyStored(battery)==cap&&charge.storage.getEnergyStored()==68,"充满转入输出槽并保留多余电量");
                clear(w,pos);
                TileEntityEnervator discharge=(TileEntityEnervator)place(w,pos,"enervator");
                cell.setEnergy(battery,973);discharge.inv.setStackInSlot(0,battery);discharge.updateEntity();
                ItemStack drained=discharge.inv.getStackInSlot(1);
                ok(!drained.func_190926_b()&&cell.getEnergyStored(drained)==0&&discharge.storage.getEnergyStored()==973,"移动电池放电并转入输出槽");
            }finally{clear(w,pos);}
        });
        test("AA_EMPOWER",()->{
            BlockPos pos=find(w,p).func_177982_a(0,4,0);
            BlockPos[] slots=new BlockPos[4];
            TileEntityDisplayStand[] stands=new TileEntityDisplayStand[4];
            ok(w.func_175623_d(pos),"充能台空位");
            for(int i=0;i<4;i++)ok(w.func_175623_d(slots[i]=pos.func_177967_a(Direction.func_176731_b(i),3)),"展示台空位 "+i);
            try{
                TileEntityEmpowerer device=(TileEntityEmpowerer)place(w,pos,"empowerer");
                for(int i=0;i<4;i++){
                    stands[i]=(TileEntityDisplayStand)place(w,slots[i],"display_stand");
                    stands[i].inv.setStackInSlot(0,aa("black_quartz"));
                    if(i!=3)stands[i].storage.setEnergyStored(50000);
                }
                for(String kind:"restonia enori palis diamatine void emeradic".split(" "))for(String suffix:new String[]{"","_block"}){
                    String id=kind+"_crystal"+suffix;
                    de.ellpeck.actuallyadditions.mod.crafting.EmpowererRecipe recipe=TileEntityEmpowerer.findMatchingRecipe(aa(id),aa("black_quartz"),aa("black_quartz"),aa("black_quartz"),aa("black_quartz"));
                    ok(recipe!=null&&recipe.getEnergyPerStand()==(suffix.isEmpty()?50000:500000)&&recipe.getOutput().func_77973_b()==item(AA+"empowered_"+id),"旧版四石英配方 "+id);
                }
                device.inv.setStackInSlot(0,aa("restonia_crystal"));device.updateEntity();
                ok(device.processTime==0&&stands[0].storage.getEnergyStored()==50000,"供能不足不启动");
                stands[3].storage.setEnergyStored(50000);
                for(int i=0;i<100;i++)device.updateEntity();
                CompoundNBT saved=device.func_189515_b(new CompoundNBT());
                device.func_230337_a_(w.func_180495_p(pos),saved);
                ok(device.processTime==100,"充能过半存读");
                for(int i=0;i<100;i++)device.updateEntity();
                ok(device.inv.getStackInSlot(0).func_77973_b()==item(AA+"empowered_restonia_crystal")&&device.processTime==0,"充能 200 刻");
                for(TileEntityDisplayStand stand:stands){
                    ok(stand.storage.getEnergyStored()==0&&stand.inv.getStackInSlot(0).func_190926_b(),"每台耗 50000 CF 与一枚石英");
                    stand.storage.setEnergyStored(1000);stand.inv.setStackInSlot(0,aa("canola_seeds"));
                }
                device.inv.setStackInSlot(0,aa("crystallized_canola_seed"));
                for(int i=0;i<30;i++)device.updateEntity();
                ok(device.inv.getStackInSlot(0).func_77973_b()==item(AA+"empowered_canola_seed"),"油菜种子充能");
                for(TileEntityDisplayStand stand:stands)ok(stand.storage.getEnergyStored()==0,"1000/30 余数");
            }finally{for(BlockPos slot:slots)clear(w,slot);clear(w,pos);}
        });
        test("AA_DISC_11",()->{
            BlockPos pos=toolSite(w,p),target=pos.func_177972_a(Direction.NORTH);
            FieldPlayer user=new FieldPlayer(w,pos.func_177982_a(0,0,2),0);
            ItemEntity loose=null;
            try{
                TileEntityAtomicReconstructor tile=(TileEntityAtomicReconstructor)place(w,pos,"atomic_reconstructor");
                user.func_184611_a(Hand.MAIN_HAND,stack("minecraft:music_disc_13"));
                interact(w,pos,user);ok(tile.counter==0,"其他唱片不触发");
                ItemStack disc=stack("minecraft:music_disc_11");
                user.func_184611_a(Hand.MAIN_HAND,disc);
                for(int i=0;i<499;i++)interact(w,pos,user);
                ok(tile.counter==499&&tile.getLens().getDistance()==10&&disc.func_190916_E()==1,"未满五百次仍用默认透镜");
                CompoundNBT data=tile.func_189515_b(new CompoundNBT());clear(w,pos);
                tile=(TileEntityAtomicReconstructor)place(w,pos,"atomic_reconstructor");tile.func_230337_a_(w.func_180495_p(pos),data);
                interact(w,pos,user);
                ok(tile.counter==500&&tile.getLens().getDistance()==3&&disc.func_190916_E()==1,"计数存读及隐藏透镜");
                user.func_184611_a(Hand.MAIN_HAND,aa("lens_of_color"));interact(w,pos,user);
                ok(tile.getLens()==de.ellpeck.actuallyadditions.api.ActuallyAdditionsAPI.lensColor&&user.func_184614_ca().func_190926_b(),"实体镜片优先");
                interact(w,pos,user);
                ok(tile.getLens().getDistance()==3&&user.func_184614_ca().func_77973_b()==item(AA+"lens_of_color"),"取回镜片后恢复");
                w.func_175656_a(target,block("minecraft:stone").func_176223_P());
                ItemStack raw=stack("minecraft:gravel");raw.func_190920_e(4);
                loose=new ItemEntity(w,target.func_177958_n()+.5,target.func_177956_o()+.5,target.func_177952_p()+.5,raw);
                ok(w.func_217376_c(loose),"加入随机转换测试物品");
                tile.storage.setEnergyStored(150999);tile.activateOnPulse();
                ok(tile.getEnergy()==150999&&!loose.func_92059_d().func_77942_o(),"不足时不开火");
                tile.storage.setEnergyStored(151000);tile.activateOnPulse();
                ItemStack out=loose.func_92059_d();
                ok(tile.getEnergy()==0&&out.func_190916_E()==4&&out.func_77942_o()&&out.func_77978_p().func_74767_n("actuallyadditionsDisruptedAlready"),"随机转换保留数量和标记");
                tile.storage.setEnergyStored(151000);tile.activateOnPulse();
                ok(tile.getEnergy()==150000&&out==loose.func_92059_d(),"已转换物品不会被重复处理");
            }finally{if(loose!=null)loose.func_70106_y();clear(w,target);clear(w,pos);}
        });
        test("AA_LENS_ENERGY",()->{
            BlockPos pos=toolSite(w,p),stop=pos.func_177982_a(0,0,-3);
            try{
                TileEntityAtomicReconstructor tile=(TileEntityAtomicReconstructor)place(w,pos,"atomic_reconstructor");
                w.func_175656_a(stop,block("minecraft:stone").func_176223_P());
                tile.inv.setStackInSlot(0,aa("lens_of_certain_death"));
                tile.storage.setEnergyStored(2000);tile.activateOnPulse();
                ok(tile.getEnergy()==550,"致死射线穿三格，基础 1000 再每格 150 CF，余 "+tile.getEnergy());
                tile.inv.setStackInSlot(0,aa("lens_of_detonation"));
                // 只查询阈值，测试中不执行爆破。
                tile.storage.setEnergyStored(250999);
                ok(!tile.getLens().canInvoke(tile,Direction.NORTH,1000),"爆破能量不足");
                tile.storage.setEnergyStored(251000);
                ok(tile.getLens().canInvoke(tile,Direction.NORTH,1000)&&tile.getLens().getDistance()==30,"爆破能耗和射程");
            }finally{clear(w,stop);clear(w,pos);}
        });
        test("AA_RECONSTRUCT",()->{
            BlockPos pos=find(w,p).func_177982_a(0,4,0),target=pos.func_177972_a(Direction.NORTH);
            ok(w.func_175623_d(pos)&&w.func_175623_d(target),"原子再构机空位");
            ItemEntity wool=null;
            try{
                TileEntityAtomicReconstructor converter=(TileEntityAtomicReconstructor)place(w,pos,"atomic_reconstructor");
                ok(converter.getOrientation()==Direction.NORTH,"默认方向");
                w.func_175656_a(target,block("minecraft:redstone_block").func_176223_P());
                converter.storage.setEnergyStored(1400);converter.activateOnPulse();
                ok(converter.storage.getEnergyStored()==0&&w.func_180495_p(target).func_177230_c()==block(AA+"restonia_crystal_block"),"红石块转水晶块并扣除 1400 CF");
                clear(w,target);
                ItemStack stack=stack("minecraft:white_wool");stack.func_190920_e(17);stack.func_196082_o().func_74778_a("AAUnit","r59");
                wool=new ItemEntity(w,target.func_177958_n()+.5,target.func_177956_o()+.5,target.func_177952_p()+.5,stack);
                ok(w.func_217376_c(wool),"投放羊毛");
                converter.inv.setStackInSlot(0,aa("lens_of_color"));converter.storage.setEnergyStored(1200);converter.activateOnPulse();
                ItemStack tinted=wool.func_92059_d();
                ok(tinted.func_77973_b()!=stack.func_77973_b()&&tinted.func_190916_E()==17&&converter.storage.getEnergyStored()==0&&"r59".equals(tinted.func_196082_o().func_74779_i("AAUnit")),"色彩透镜整叠保留和标签");
            }finally{if(wool!=null)wool.func_70106_y();clear(w,target);clear(w,pos);}
        });
        test("AA_MACHINES",()->{
            BlockPos pos=find(w,p);
            String names="feeder crusher crusher_double energizer enervator lava_factory_controller canola_press fermenting_barrel oil_generator coal_generator leaf_generator xp_solidifier breaker placer dropper fluid_placer fluid_collector farmer bio_reactor vertical_digger atomic_reconstructor ranged_collector long_range_breaker coffee_machine powered_furnace empowerer display_stand player_interface item_interface hopping_item_interface phantom_itemface phantom_placer phantom_liquiface phantom_energyface phantom_redstoneface phantom_breaker phantom_booster battery_box firework_box shock_suppressor heat_collector laser_relay laser_relay_advanced laser_relay_extreme laser_relay_fluids laser_relay_item laser_relay_item_advanced";
            java.util.List<String> errors=new java.util.ArrayList<>();
            for(String id:names.split(" ")){
                try{
                    TileEntity tile=place(w,pos,id);
                    ok(tile.func_200662_C().func_223045_a(block(AA+id))&&(AA+id).equals(String.valueOf(tile.func_200662_C().getRegistryName())),"方块实体类型不对应 "+tile.getClass().getSimpleName());
                    CompoundNBT data=tile.func_189515_b(new CompoundNBT());
                    TileEntity loaded=TileEntity.func_235657_b_(w.func_180495_p(pos),data);
                    ok(loaded!=null&&loaded.getClass()==tile.getClass()&&pos.equals(loaded.func_174877_v()),"读档后实体类型或位置改变");
                }catch(Throwable e){errors.add(id+" "+e);}
                finally{clear(w,pos);}
            }
            ok(errors.isEmpty(),"47 种原作者机器查验 "+errors);
        });
        test("AA_LEGACY_DATA",()->{
            // 独立内存对象，避免用损坏样本污染存档。把旧版、新版及残缺记录放在同一张表。
            CompoundNBT root=new CompoundNBT(),legacy=new CompoundNBT(),oldTag=new CompoundNBT(),current=new CompoundNBT();
            ListNBT players=new ListNBT(),marks=new ListNBT();
            java.util.UUID a=new java.util.UUID(102L,590L),b=new java.util.UUID(116L,52L);
            legacy.func_74772_a("MostSignificant",a.getMostSignificantBits());
            legacy.func_74772_a("LeastSignificant",a.getLeastSignificantBits());
            oldTag.func_74757_a("BookGottenAlready",true);oldTag.func_74757_a("BookAlreadyOpened",true);
            oldTag.func_74768_a("LaserWrenchMode",2);oldTag.func_74768_a("Deaths",12);
            for(int i=0;i<15;i++)marks.add(StringNBT.func_229705_a_("r59-"+i));
            oldTag.func_218657_a("Bookmarks",marks);legacy.func_218657_a("Tag",oldTag);
            players.add(legacy);
            CompoundNBT invalid=new CompoundNBT();invalid.func_74783_a("UUID",new int[]{0,1});
            invalid.func_218657_a("Data",new CompoundNBT());players.add(invalid);
            current.func_186854_a("UUID",b);current.func_218657_a("Data",new CompoundNBT());players.add(current);
            root.func_218657_a("PlayerData",players);
            ListNBT networks=new ListNBT(),links=new ListNBT();CompoundNBT group=new CompoundNBT();
            for(int i=0;i<6;i++){
                CompoundNBT edge=new CompoundNBT();
                for(int j=0;j<2;j++){
                    edge.func_74768_a("x"+j,i+(i==5?0:j));edge.func_74768_a("y"+j,64);edge.func_74768_a("z"+j,7);
                }
                if(i==0)edge.func_74757_a("SuppressRender",true);
                if(i==1)edge.func_74778_a("Type","UNKNOWN");
                if(i==2||i==3)edge.func_74778_a("Type","ITEM");
                if(i==4)edge.func_82580_o("x1");
                links.add(edge);
            }
            group.func_218657_a("Network",links);networks.add(group);root.func_218657_a("Networks",networks);
            WorldData world=new WorldData();
            for(int round=0;round<2;round++){
                world.func_76184_a(root);
                ok(world.playerSaveData.size()==2&&world.playerSaveData.containsKey(b),"新旧玩家同表读取");
                PlayerSave saved=world.playerSaveData.get(a);
                ok(saved!=null&&saved.bookGottenAlready&&saved.didBookTutorial&&saved.oldWrenchMode()==2,"继承首次赠书与光束模式");
                CompoundNBT sync=new CompoundNBT(),disk=new CompoundNBT();
                saved.writeToNBT(sync,false);saved.writeToNBT(disk,true);
                ok(!sync.func_74764_b("Deaths")&&!sync.func_74764_b("LaserWrenchMode")&&sync.func_150295_c("Bookmarks",8).size()==12,"未知文件标签不进入客户端同步");
                ok(disk.func_74762_e("Deaths")==12&&"r59-14".equals(disk.func_150295_c("Bookmarks",8).func_150307_f(14)),"保留未解析的历史书签及计数");
                FieldPlayer user=new FieldPlayer(w,find(w,p),0);WrenchDisplay.restore(user,saved.oldWrenchMode());
                WrenchDisplay.restore(user,1);ok(WrenchDisplay.mode(user)==2,"只恢复第一次，保护当前选择");
                int edges=0,hidden=0;
                for(de.ellpeck.actuallyadditions.api.laser.Network network:world.laserRelayNetworks)
                    for(de.ellpeck.actuallyadditions.api.laser.IConnectionPair edge:network.connections){edges++;if(edge.doesSuppressRender())hidden++;}
                ok(world.laserRelayNetworks.size()==2&&edges==3&&hidden==1,"缺类型旧连接有效，剔除异常后应分成两网");
                root=world.func_189551_b(new CompoundNBT());
            }
        });
        test("AA_WRENCH_MODE",()->{
            FieldPlayer user=new FieldPlayer(w,find(w,p),0);
            ItemStack wrench=aa("laser_wrench");
            user.func_184611_a(Hand.MAIN_HAND,wrench);
            ok(WrenchDisplay.mode(user)==0&&WrenchDisplay.visible(user),"初始显示光束");
            user.func_226284_e_(true);
            ItemPhantomConnector.storeConnection(wrench,22,68,9,w);
            wrench.func_77957_a(w,user,Hand.MAIN_HAND);
            ok(ItemPhantomConnector.getStoredPosition(wrench)==null&&WrenchDisplay.mode(user)==0,"先清除绑定，保留显示设置");
            wrench.func_77957_a(w,user,Hand.MAIN_HAND);
            ok(WrenchDisplay.mode(user)==1&&!WrenchDisplay.visible(user),"始终隐藏");
            wrench.func_77957_a(w,user,Hand.MAIN_HAND);
            ok(WrenchDisplay.mode(user)==2&&WrenchDisplay.visible(user),"持扳手可见");
            user.func_184611_a(Hand.MAIN_HAND,aa("canola"));
            ok(!WrenchDisplay.visible(user),"收起扳手后隐藏");
            FieldPlayer copy=new FieldPlayer(w,find(w,p),0);
            copy.getPersistentData().func_218657_a(PlayerEntity.PERSISTED_NBT_TAG,user.getPersistentData().func_74775_l(PlayerEntity.PERSISTED_NBT_TAG).func_74737_b());
            ok(WrenchDisplay.mode(copy)==2&&!WrenchDisplay.visible(copy),"持久数据重读");
            user.func_184611_a(Hand.MAIN_HAND,aa("laser_wrench"));
            user.func_184614_ca().func_77957_a(w,user,Hand.MAIN_HAND);
            ok(WrenchDisplay.mode(user)==0&&WrenchDisplay.visible(user),"更换扳手后恢复始终显示");
        });
        test("AA_ENERGY_BUS",()->{
            BlockPos center=find(w,p).func_177982_a(0,4,0),a=center.func_177972_a(Direction.WEST),b=center.func_177972_a(Direction.EAST);
            BlockPos c=b.func_177984_a(),d=b.func_177972_a(Direction.SOUTH);
            ItemStack held=p.func_184614_ca();boolean sneaking=p.func_225608_bj_();
            try{
                TileEntityLaserRelayEnergy send=(TileEntityLaserRelayEnergy)place(w,a,"laser_relay");
                TileEntityLaserRelayEnergy recv=(TileEntityLaserRelayEnergy)place(w,b,"laser_relay_advanced");
                TileEntityEnergizer source=(TileEntityEnergizer)place(w,center,"energizer");
                TileEntityEnergizer left=(TileEntityEnergizer)place(w,c,"energizer");
                TileEntityEnergizer right=(TileEntityEnergizer)place(w,d,"energizer");
                ItemStack wrench=aa("laser_wrench");p.func_184611_a(Hand.MAIN_HAND,wrench);p.func_226284_e_(false);
                for(BlockPos pos:new BlockPos[]{a,b})wrench.func_196084_a(new ItemUseContext(p,Hand.MAIN_HAND,hit(pos)));
                send.saveDataOnChangeOrWorldStart();recv.saveDataOnChangeOrWorldStart();
                net.minecraftforge.energy.IEnergyStorage line=send.getEnergyStorage(Direction.EAST).orElse(null);
                ok(line!=null&&line.canReceive()&&line.receiveEnergy(2000,true)==1000,"多个接收端共享入口额度");
                ok(source.storage.getEnergyStored()+left.storage.getEnergyStored()+right.storage.getEnergyStored()==0,"模拟传输不写入");
                ok(line.receiveEnergy(7,false)==7&&left.storage.getEnergyStored()+right.storage.getEnergyStored()==7,"小额传输按原版向下取整");
                int expected=de.ellpeck.actuallyadditions.mod.config.CommonConfig.Machines.LASER_RELAY_LOSS.get()?920:1000;
                ok(line.receiveEnergy(2000,false)==1000&&left.storage.getEnergyStored()+right.storage.getEnergyStored()==7+expected,"共享总量及两端最高损耗");
                ok(source.storage.getEnergyStored()==0,"同一供电设备不能从另一面回送");
                recv.onCompassAction(p);recv.onCompassAction(p);
                ok(line.receiveEnergy(50,false)==0,"仅输入的远端不能输出");
                send.onCompassAction(p);
                CompoundNBT saved=send.func_189515_b(new CompoundNBT());
                send.onCompassAction(p);send.func_230337_a_(w.func_180495_p(a),saved);
                ok(!line.canReceive()&&line.receiveEnergy(10,false)==0,"仅输出方向存档恢复");
                saved.func_74778_a("Mode","UNKNOWN_MODE");send.func_230337_a_(w.func_180495_p(a),saved);
                ok(line.canReceive()&&send.getEnergyStorage(null).orElse(null).receiveEnergy(10,true)==10,"未知方向兼容和无面能力");
            }finally{
                clear(w,c);clear(w,d);clear(w,center);clear(w,b);clear(w,a);
                p.func_184611_a(Hand.MAIN_HAND,held);p.func_226284_e_(sneaking);
            }
        });
        test("AA_LASER",()->{
            BlockPos pos=find(w,p),end=pos.func_177982_a(1,0,0),machine=end.func_177984_a();
            ok(w.func_175623_d(machine),"激光目标空位");
            ServerPlayerEntity user=(ServerPlayerEntity)p;
            GameType originalMode=user.field_71134_c.func_73081_b();
            CompoundNBT abilities=new CompoundNBT();p.field_71075_bZ.func_75091_a(abilities);
            ItemStack saved=p.func_184614_ca();boolean sneaking=p.func_225608_bj_();
            try{
                TileEntityLaserRelayEnergy a=(TileEntityLaserRelayEnergy)place(w,pos,"laser_relay");
                TileEntityLaserRelayEnergy b=(TileEntityLaserRelayEnergy)place(w,end,"laser_relay_advanced");
                TileEntityCrusher target=(TileEntityCrusher)place(w,machine,"crusher");
                ok(a.getEnergyCap()==1000&&b.getEnergyCap()==10000,"普通与高级中继上限");
                p.func_226284_e_(false);user.func_71033_a(GameType.SURVIVAL);
                p.func_184611_a(Hand.MAIN_HAND,aa("laser_upgrade_range"));
                interact(w,pos,p);
                ok(a.getMaxRange()==35&&p.func_184614_ca().func_190926_b()&&a.inv.getStackInSlot(0).func_77973_b()==item(AA+"laser_upgrade_range"),"安装最后一个升级件");
                ItemStack wrench=aa("laser_wrench");p.func_184611_a(Hand.MAIN_HAND,wrench);
                wrench.func_196084_a(new ItemUseContext(p,Hand.MAIN_HAND,hit(pos)));
                ok(pos.equals(ItemPhantomConnector.getStoredPosition(wrench)),"记录首个中继器");
                wrench.func_196084_a(new ItemUseContext(p,Hand.MAIN_HAND,hit(end)));
                ok(a.getNetwork()!=null&&a.getNetwork()==b.getNetwork()&&a.getNetwork().connections.size()==1,"扳手组网");
                CompoundNBT data=de.ellpeck.actuallyadditions.mod.misc.apiimpl.LaserRelayConnectionHandler.writeNetworkToNBT(a.getNetwork());
                ok(de.ellpeck.actuallyadditions.mod.misc.apiimpl.LaserRelayConnectionHandler.readNetworkFromNBT(data).connections.equals(a.getNetwork().connections),"网络存读与端点比较");
                a.saveDataOnChangeOrWorldStart();b.saveDataOnChangeOrWorldStart();
                net.minecraftforge.energy.IEnergyStorage line=a.getEnergyStorage(Direction.DOWN).orElse(null);
                ok(line!=null&&line.receiveEnergy(100,true)==100&&target.storage.getEnergyStored()==0,"模拟输电");
                int expected=de.ellpeck.actuallyadditions.mod.config.CommonConfig.Machines.LASER_RELAY_LOSS.get()?92:100;
                ok(line.receiveEnergy(100,false)==100&&target.storage.getEnergyStored()==expected,"实际输电及损耗 "+target.storage.getEnergyStored());
                a.onCompassAction(p);ok(line.receiveEnergy(100,false)==0,"仅输出模式拒绝输入");
                a.onCompassAction(p);a.onCompassAction(p);
                clear(w,end);
                ok(a.getNetwork()==null&&line.receiveEnergy(100,false)==0,"中继断开后停止传输");
            }finally{
                clear(w,machine);clear(w,end);clear(w,pos);
                p.func_226284_e_(sneaking);p.func_184611_a(Hand.MAIN_HAND,saved);
                user.func_71033_a(originalMode);p.field_71075_bZ.func_75095_b(abilities);user.func_71016_p();
            }
        });
        test("AA_PHANTOM",()->{
            ItemStack saved=p.func_184614_ca();
            BlockPos pos=find(w,p),base=pos.func_177982_a(1,0,0),target=base.func_177984_a();
            ok(w.func_175623_d(target),"目标上方空位");
            try{
                ItemStack link=aa("phantom_connector");p.func_184611_a(Hand.MAIN_HAND,link);
                ItemPhantomConnector.storeConnection(link,0,0,0,w);
                ok(BlockPos.field_177992_a.equals(ItemPhantomConnector.getStoredPosition(link)),"原点存读");
                CompoundNBT linkTag=link.func_196082_o();
                linkTag.func_74768_a("WorldOfTileStored",-1);
                ok(ItemPhantomConnector.getStoredWorld(link)==net.minecraft.world.World.field_234919_h_,"下界旧维度");
                linkTag.func_74768_a("WorldOfTileStored",1);
                ok(ItemPhantomConnector.getStoredWorld(link)==net.minecraft.world.World.field_234920_i_,"末地旧维度");
                linkTag.func_74768_a("WorldOfTileStored",7);
                ok(ItemPhantomConnector.getStoredWorld(link)==null,"未知旧维度必须重连");
                linkTag.func_74778_a("WorldOfTileStored","bad name");
                ok(ItemPhantomConnector.getStoredWorld(link)==null,"忽略不合法维度名");
                linkTag.func_74768_a("WorldOfTileStored",0);
                ok(ItemPhantomConnector.getStoredWorld(link)==net.minecraft.world.World.field_234918_g_,"主世界旧维度");
                Crates.Storage box=(Crates.Storage)place(w,base,"small_crate");
                TileEntityPhantomItemface face=(TileEntityPhantomItemface)place(w,pos,"phantom_itemface");
                link.func_196084_a(new ItemUseContext(p,Hand.MAIN_HAND,hit(base)));
                ok(base.equals(ItemPhantomConnector.getStoredPosition(link))&&link.func_77973_b().getShareTag(link)!=null,"客户端同步目标");
                link.func_196084_a(new ItemUseContext(p,Hand.MAIN_HAND,hit(pos)));
                ok(face.isBoundThingInRange()&&ItemPhantomConnector.getStoredPosition(link)==null,"接口绑定");
                net.minecraftforge.items.IItemHandler view=face.getCapability(net.minecraftforge.items.CapabilityItemHandler.ITEM_HANDLER_CAPABILITY,Direction.UP).orElse(null);
                ok(view!=null&&view.insertItem(10,aa("booklet"),false).func_190926_b()&&box.inv.getStackInSlot(10).func_77973_b()==item(AA+"booklet"),"远程存入");
                face.setBoundPosition(pos);
                ok(!face.hasBoundPosition(),"拒绝连接自己");
                clear(w,pos);clear(w,base);
                w.func_175656_a(base,block("minecraft:stone").func_176223_P());
                TileEntityPhantomPlacer placer=(TileEntityPhantomPlacer)place(w,pos,"phantom_placer");
                placer.setBoundPosition(base);placer.inv.setStackInSlot(0,stack("minecraft:dirt"));placer.activateOnPulse();
                ok(w.func_180495_p(target).func_177230_c()==block("minecraft:dirt")&&placer.inv.getStackInSlot(0).func_190926_b(),"向上放置方块");
                clear(w,pos);
                TileEntityPhantomBreaker breaker=(TileEntityPhantomBreaker)place(w,pos,"phantom_breaker");
                breaker.setBoundPosition(target);breaker.activateOnPulse();
                ok(w.func_175623_d(target)&&breaker.inv.getStackInSlot(0).func_77973_b()==item("minecraft:dirt"),"破坏与收集掉落");
            }finally{p.func_184611_a(Hand.MAIN_HAND,saved);clear(w,pos);clear(w,base);clear(w,target);}
        });
        test("AA_BANNERS",()->{
            CraftingInventory grid=new CraftingInventory(new Container(null,0){
                public boolean func_75145_c(PlayerEntity p){return true;}
            },3,3);
            String[] sources={"booklet","drill_white","leaf_blower","phantom_connector"};
            String[] hashes={"Book","Drill","LeafBlo","PhanCon"};
            ItemStack banner=stack("minecraft:white_banner");
            for(int i=0;i<6;i++){
                grid.func_70299_a(8,banner);grid.func_70299_a(2,aa(sources[i%4]));
                if(i>0)grid.func_70299_a(3,stack("minecraft:red_dye"));
                ICraftingRecipe r=w.func_199532_z().func_215371_a(IRecipeType.field_222149_a,grid,w).orElse(null);
                ok(r!=null,"旗帜配方 "+i);banner=r.func_77572_b(grid);
                ok(net.minecraft.tileentity.BannerTileEntity.func_175113_c(banner)==i+1,"旗帜层数 "+i);
                CompoundNBT layer=net.minecraft.tileentity.BannerTileEntity.func_230139_a_(banner).func_150305_b(i);
                String hash=layer.func_74779_i("Pattern");
                ok(hash.equals("actuallyadditions"+hashes[i%4])&&net.minecraft.tileentity.BannerPattern.func_190994_a(hash)!=null,"图案 "+hash);
                ok(layer.func_74762_e("Color")== (i==0?15:14),"颜料 "+i);
            }
            grid.func_70299_a(8,banner);
            ok(!w.func_199532_z().func_215371_a(IRecipeType.field_222149_a,grid,w).isPresent(),"拒绝第七个图案");
            grid.func_70299_a(2,stack("minecraft:shield"));grid.func_70299_a(3,ItemStack.field_190927_a);
            ICraftingRecipe r=w.func_199532_z().func_215371_a(IRecipeType.field_222149_a,grid,w).orElse(null);
            ok(r!=null,"盾牌配方");
            ItemStack shield=r.func_77572_b(grid);
            ok(shield.func_77973_b()==item("minecraft:shield")&&net.minecraft.tileentity.BannerTileEntity.func_175113_c(shield)==6,"盾牌保留全部六层");
        });
        test("AA_BOOK_HISTORY",()->{
            FieldPlayer reader=new FieldPlayer(w,find(w,p),0);
            CompoundNBT history=new CompoundNBT(),entry=new CompoundNBT(),missing=new CompoundNBT();
            ListNBT bookmarks=new ListNBT();
            entry.func_74778_a("Chapter","empowerer");entry.func_74768_a("Page",2);
            missing.func_74778_a("Chapter","unavailable");
            bookmarks.add(entry);bookmarks.add(missing);bookmarks.add(entry.func_74737_b());
            history.func_218657_a("SavedEntry",entry);history.func_74778_a("SearchWord","充能台");history.func_218657_a("Bookmarks",bookmarks);
            ok(Ribbons.update(reader,2,"rice",1025),"预存新书签");
            Ribbons.restore(reader,history);
            CompoundNBT page=Ribbons.last(reader);
            ok("empowerer".equals(page.func_74779_i("Chapter"))&&page.func_74762_e("Page")==2048+16*5+1&&"充能台".equals(page.func_74779_i("SearchWord")),"继承旧版章节、第二页和搜索词");
            CompoundNBT marks=Ribbons.read(reader);
            ok(marks.func_74775_l("0").func_74762_e("Page")==2129&&!marks.func_74764_b("1")&&"rice".equals(marks.func_74775_l("2").func_74779_i("Item")),"旧书签按槽读取并保留新版书签");
            Ribbons.update(reader,0,"",0);Ribbons.restore(reader,history);
            ok(!Ribbons.read(reader).func_74764_b("0"),"已删书签不会被旧记录重新覆盖");
            ok(!Ribbons.remember(reader,"rice",4050,"")&&!Ribbons.remember(reader,"unknown",0,"")&&!Ribbons.remember(reader,"rice",1,"0123456789012345678901234567890123456")&&Ribbons.last(reader).equals(page),"无效章节、物品和过长搜索不应覆盖历史");
        });
        test("AA_BOOKMARK",()->{
            CompoundNBT before=Ribbons.read(p).func_74737_b();
            try{
                for(int i=0;i<8;i++)ok(Ribbons.update(p,i,"black_quartz",i+2050),"绑定书签 "+i);
                ok(!Ribbons.update(p,8,"booklet",0)&&!Ribbons.update(p,-1,"booklet",0),"书签序号限制");
                ok(!Ribbons.update(p,0,"unknown",0)&&!Ribbons.update(p,0,"booklet",4096),"书签条目和页码限制");
                for(int i=0;i<8;i++){
                    CompoundNBT mark=Ribbons.read(p).func_74775_l(Integer.toString(i));
                    ok(mark.func_74762_e("Page")==2050+i&&"black_quartz".equals(mark.func_74779_i("Item")),"八个书签保存 "+i);
                    ok(Ribbons.update(p,i,"",0)&&!Ribbons.read(p).func_74764_b(Integer.toString(i)),"移除书签 "+i);
                }
            }finally{
                CompoundNBT saved=p.getPersistentData().func_74775_l(PlayerEntity.PERSISTED_NBT_TAG);
                if(before.func_150296_c().isEmpty())saved.func_82580_o(Ribbons.KEY);else saved.func_218657_a(Ribbons.KEY,before);
            }
        });
        test("AA_DRILL",()->{
            net.minecraftforge.items.ItemStackHandler upgrades=new net.minecraftforge.items.ItemStackHandler(5);
            upgrades.setStackInSlot(0,aa("drill_upgrade_speed"));
            ItemStack drill=aa("drill_light_blue");
            DrillItem.writeSlotsToNBT(upgrades,drill);
            ((DrillItem)drill.func_77973_b()).setEnergy(drill,142381);
            drill=ItemStack.func_199557_a(drill.func_77955_b(new CompoundNBT()));
            ok(((DrillItem)drill.func_77973_b()).getEnergyStored(drill)==142381,"手钻能量存读");
            CraftingInventory grid=new CraftingInventory(new Container(null,0){
                public boolean func_75145_c(PlayerEntity p){return true;}
            },3,3);
            for(String color:"white orange magenta light_blue yellow lime pink gray light_gray cyan purple blue brown green red black".split(" ")){
                grid.func_70299_a(8,drill);grid.func_70299_a(1,stack("minecraft:"+color+"_dye"));
                ICraftingRecipe r=w.func_199532_z().func_215371_a(IRecipeType.field_222149_a,grid,w).orElse(null);
                ok(r!=null,"缺少染色配方 "+color);drill=r.func_77572_b(grid);
                ok(drill.func_77973_b()==item(AA+"drill_"+color),"手钻颜色 "+color);
                ok(((DrillItem)drill.func_77973_b()).getEnergyStored(drill)==142381,"手钻电量 "+color);
                net.minecraftforge.items.ItemStackHandler read=new net.minecraftforge.items.ItemStackHandler(5);
                DrillItem.loadSlotsFromNBT(read,drill);
                ok(read.getStackInSlot(0).func_77973_b()==item(AA+"drill_upgrade_speed"),"保留升级芯片 "+color);
            }
            for(String id:new String[]{"name_smiley_cloud","open_treasure_chest","craft_firework_box","get_unprobed","get_crystals_milestone","open_booklet_milestone"})
                ok(w.func_73046_m().func_191949_aK().func_192778_a(new ResourceLocation(AA+id))!=null,"新增成就 "+id);
        });
        test("AA_PLAYER",()->{
            ItemStack saved=p.func_184614_ca();boolean sneaking=p.func_225608_bj_();
            BlockPos near=find(w,p),far=near.func_177982_a(9,0,0);
            ok(w.func_175623_d(far),"玩家接口测试空位");
            try{
                p.func_226284_e_(false);
                ItemStack probe=aa("player_probe");p.func_184611_a(Hand.MAIN_HAND,probe);
                probe.func_77973_b().func_111207_a(probe,p,p,Hand.MAIN_HAND);
                ok(probe.func_196082_o().func_186855_b("UUID"),"记录探测对象");
                TileEntityPlayerInterface face=(TileEntityPlayerInterface)place(w,near,"player_interface");
                probe.func_196084_a(new ItemUseContext(p,Hand.MAIN_HAND,hit(near)));
                ok(p.func_110124_au().equals(face.connectedPlayer)&&!probe.func_196082_o().func_186855_b("UUID"),"绑定与清空探测器");
                CompoundNBT data=face.func_189515_b(new CompoundNBT());
                TileEntityPlayerInterface restored=(TileEntityPlayerInterface)place(w,far,"player_interface");
                data.func_74768_a("x",far.func_177958_n());data.func_74768_a("y",far.func_177956_o());data.func_74768_a("z",far.func_177952_p());
                restored.func_230337_a_(w.func_180495_p(far),data);
                restored.updateEntity();
                ok(p.func_110124_au().equals(restored.connectedPlayer)&&restored.getItemHandler(Direction.UP).isPresent(),"玩家接口远距离与存读");
                net.minecraftforge.common.util.LazyOptional<?> view=restored.getItemHandler(Direction.UP);
                restored.connectedPlayer=null;restored.updateEntity();
                ok(!view.isPresent()&&!restored.getItemHandler(Direction.UP).isPresent(),"解除连接后不再保留旧视图");
                java.util.UUID uid=p.func_110124_au();
                data.func_82580_o("Player");data.func_74772_a("PlayerMost",uid.getMostSignificantBits());
                data.func_74772_a("PlayerLeast",uid.getLeastSignificantBits());
                restored.func_230337_a_(w.func_180495_p(far),data);restored.updateEntity();
                ok(uid.equals(restored.connectedPlayer)&&restored.getItemHandler(Direction.UP).isPresent(),"旧接口的两段玩家 ID");
                data.func_82580_o("PlayerLeast");restored.func_230337_a_(w.func_180495_p(far),data);restored.updateEntity();
                ok(restored.connectedPlayer==null&&!restored.getItemHandler(Direction.UP).isPresent(),"残缺玩家 ID 不得绑定");
                probe.func_196082_o().func_74772_a("UUIDMost",uid.getMostSignificantBits());
                probe.func_196082_o().func_74772_a("UUIDLeast",uid.getLeastSignificantBits());
                probe.func_196082_o().func_74778_a("Name",p.func_200200_C_().getString());
                probe.func_196084_a(new ItemUseContext(p,Hand.MAIN_HAND,hit(far)));
                ok(uid.equals(restored.connectedPlayer)&&!probe.func_196082_o().func_74764_b("UUIDMost")&&!probe.func_196082_o().func_74764_b("UUIDLeast"),"使用旧探测器后清空两个字段");
                probe.func_77973_b().func_111207_a(probe,p,p,Hand.MAIN_HAND);
                p.func_226284_e_(true);probe.func_77945_a(w,p,0,true);
                ok(!probe.func_196082_o().func_186855_b("UUID"),"潜行取消探测");
            }finally{p.func_226284_e_(sneaking);p.func_184611_a(Hand.MAIN_HAND,saved);clear(w,near);clear(w,far);}
        });
        test("AA_DISCOVERY",()->{
            for(String kind:new String[]{"cu_ba_ra","gra_ki_ba","pl_ap_le","ch_ap_ci","ho_me_ki","pi_co","ho_me_co"}){
                Food f=aa("jam_"+kind).func_77973_b().func_219967_s();
                ok(f!=null&&f.func_221466_a()==6&&f.func_221468_d()&&f.func_221464_f().size()==2,"果酱营养 "+kind);
                ok(f.func_221464_f().get(0).getFirst().func_76459_b()==200&&f.func_221464_f().get(1).getFirst().func_76459_b()==600,"双药效 "+kind);
            }
            BlockPos pos=find(w,p);
            for(int i=0;i<32;i++){
                int n=Discovery.loot(w,pos,true).size();
                ok(n>=3&&n<=6&&Discovery.loot(w,pos,false).size()==1,"宝箱与毛球战利品 "+n);
            }
            AxisAlignedBB room=new AxisAlignedBB(pos);
            java.util.List<ItemEntity> prev=w.func_217357_a(ItemEntity.class,room);
            try{
                ok(w.func_175656_a(pos,block(AA+"treasure_chest").func_176223_P()),"放置宝箱");
                interact(w,pos,p);
                ok(w.func_175623_d(pos),"打开后移除");
            }finally{
                for(ItemEntity item:w.func_217357_a(ItemEntity.class,room))if(!prev.contains(item))item.func_70106_y();
                clear(w,pos);
            }
        });
        test("AA_RINGS",()->{
            String[] kinds="speed haste strength jump_boost regeneration resistance fire_resistance water_breathing invisibility night_vision".split(" ");
            FieldPlayer user=new FieldPlayer(w,toolSite(w,p),0);
            for(int i=0;i<kinds.length;i++){
                net.minecraft.potion.Effect effect=net.minecraftforge.registries.ForgeRegistries.POTIONS.getValue(new ResourceLocation("minecraft",kinds[i]));
                ok(effect!=null,"原版药效 "+kinds[i]);
                ItemStack basic=aa("ring_of_"+kinds[i]),advanced=aa("advanced_ring_of_"+kinds[i]);
                Rarity rarity=i==0||i==6?Rarity.UNCOMMON:i==1||i==5||i==8?Rarity.EPIC:Rarity.RARE;
                ok(basic.func_77953_t()==rarity&&advanced.func_77953_t()==rarity,"指环稀有度 "+kinds[i]);
                user.func_184611_a(Hand.MAIN_HAND,ItemStack.field_190927_a);
                user.field_71071_by.func_70299_a(1,basic);basic.func_77945_a(w,user,1,false);
                ok(!user.func_70644_a(effect),"普通指环在背包中不生效 "+kinds[i]);
                user.field_71071_by.func_70299_a(1,advanced);user.func_184611_a(Hand.MAIN_HAND,basic);
                basic.func_77945_a(w,user,0,true);
                net.minecraft.potion.EffectInstance prev=user.func_70660_b(effect);
                int time=i==4?50:i==9?300:10;
                ok(prev!=null&&prev.func_76459_b()==time&&prev.func_76458_c()==0&&prev.func_82720_e()&&!prev.func_188418_e(),"基础指环时长及等级 "+kinds[i]);
                user.func_195063_d(effect);user.func_184611_a(Hand.MAIN_HAND,ItemStack.field_190927_a);
                advanced.func_77945_a(w,user,1,false);
                prev=user.func_70660_b(effect);
                ok(prev!=null&&prev.func_76459_b()==time&&prev.func_76458_c()==(i<=5?1:0),"高级指环背包效果 "+kinds[i]);
                user.func_195063_d(effect);
                user.func_195064_c(new net.minecraft.potion.EffectInstance(effect,720,2));
                advanced.func_77945_a(w,user,1,false);
                ok(user.func_70660_b(effect).func_76458_c()==2&&user.func_70660_b(effect).func_76459_b()==720,"不覆盖已有强效药水 "+kinds[i]);
                user.func_195063_d(effect);
            }
        });
        test("AA_RING_STAND",()->{
            BlockPos pos=toolSite(w,p);
            AnimalEntity near=(AnimalEntity)make("minecraft:cow",w),far=(AnimalEntity)make("minecraft:pig",w);
            net.minecraft.potion.Effect haste=net.minecraft.potion.Effects.field_76422_e;
            try{
                near.func_70107_b(pos.func_177958_n()+1.5,pos.func_177956_o(),pos.func_177952_p()+.5);
                far.func_70107_b(pos.func_177958_n()+18.5,pos.func_177956_o(),pos.func_177952_p()+.5);
                ok(w.func_217376_c(near)&&w.func_217376_c(far),"加入展示台范围内外的动物");
                TileEntityDisplayStand stand=(TileEntityDisplayStand)place(w,pos,"display_stand");
                stand.inv.setStackInSlot(0,aa("ring_of_haste"));stand.storage.setEnergyStored(324);stand.updateEntity();
                ok(!near.func_70644_a(haste)&&!far.func_70644_a(haste)&&stand.storage.getEnergyStored()==324,"供能不足时保持原状");
                stand.storage.setEnergyStored(700);stand.updateEntity();
                ok(near.func_70644_a(haste)&&!far.func_70644_a(haste)&&stand.storage.getEnergyStored()==375,"普通指环的范围和能耗");
                stand.inv.setStackInSlot(0,aa("advanced_ring_of_haste"));stand.updateEntity();
                ok(near.func_70644_a(haste)&&far.func_70644_a(haste)&&stand.storage.getEnergyStored()==50,"高级指环的范围和能耗");
                ok(near.func_70660_b(haste).func_76458_c()==1&&far.func_70660_b(haste).func_76458_c()==1,"高级指环急迫二级");
            }finally{near.func_70106_y();far.func_70106_y();clear(w,pos);}
        });
        test("AA_GEAR",()->{
            String[] materials={"emerald","obsidian","quartz","restonia","palis","diamatine","void","emeradic","enori"};
            int[] uses={2000,8000,280,300,300,1600,280,2200,280},levels={3,3,2,2,2,3,2,4,2},defense={9,4,6,7,7,8,4,9,6};
            for(int i=0;i<materials.length;i++){
                String id=materials[i]+"_";
                for(String suffix:new String[]{"pickaxe","sword","axe","shovel","hoe","aiot","helmet","chestplate","leggings","boots"})
                    ok(!aa(id+suffix).func_190926_b()&&w.func_199532_z().func_215367_a(new ResourceLocation(AA+id+suffix)).isPresent(),id+suffix+" 注册和合成");
                ItemStack tool=aa(id+"pickaxe"),multi=aa(id+"aiot");
                ok(tool.func_77958_k()==uses[i]&&multi.func_77958_k()==uses[i]*4,id+" 耐久 "+tool.func_77958_k()+"/"+multi.func_77958_k());
                ok(((TieredItem)tool.func_77973_b()).func_200891_e().func_200925_d()==levels[i],id+" 等级");
                ok(((ArmorItem)aa(id+"chestplate").func_77973_b()).func_200881_e()==defense[i],id+" 胸甲");
                ok(multi.func_150997_a(block("minecraft:stone").func_176223_P())>=4F,id+" 多功能工具挖掘速度");
                ok(multi.func_77973_b().canHarvestBlock(multi,Blocks.field_150343_Z.func_176223_P())==(levels[i]>=3),id+" 黑曜石采集等级");
                ok(multi.func_150997_a(block("minecraft:glass").func_176223_P())>=4F,id+" 无指定工具的方块达到工具效率");
            }
            CraftingInventory grid=new CraftingInventory(new Container(null,0){
                public boolean func_75145_c(PlayerEntity p){return true;}
            },3,3);
            int index=0;
            for(String part:new String[]{"axe","sword","pickaxe","hoe","shovel"})grid.func_70299_a(index++,aa("emeradic_"+part));
            ICraftingRecipe recipe=w.func_199532_z().func_215371_a(IRecipeType.field_222149_a,grid,w).orElse(null);
            ok(recipe!=null&&recipe.func_77572_b(grid).func_77973_b()==item(AA+"emeradic_aiot"),"五件工具装配");
            ItemStack result=recipe.func_77572_b(grid);
            ok(result.func_77973_b().func_82789_a(result,aa("emeradic_crystal"))&&!result.func_77973_b().func_82789_a(result,stack("minecraft:emerald")),"修复材料");
            ok(aa("biocoal").func_77973_b().getBurnTime(aa("biocoal"),IRecipeType.field_222150_b)==180,"生物煤燃值");
        });
        test("AA_COAL",()->{
            BlockPos pos=find(w,p);
            try{
                TileEntityCoalGenerator g=(TileEntityCoalGenerator)place(w,pos,"coal_generator");
                g.inv.setStackInSlot(0,stack("minecraft:coal"));g.updateEntity();g.updateEntity();
                ok(g.storage.getEnergyStored()==30&&g.currentBurnTime==1599,"发电 "+g.storage.getEnergyStored()+" / "+g.currentBurnTime);
                CompoundNBT n=g.func_189515_b(new CompoundNBT());
                g.func_230337_a_(w.func_180495_p(pos),n);g.updateEntity();
                ok(g.currentBurnTime==1598&&g.storage.getEnergyStored()==60,"燃料存读");
            }finally{clear(w,pos);}
        });
        test("AA_FURNACE",()->{
            BlockPos pos=toolSite(w,p);
            try{
                TileEntityPoweredFurnace furnace=(TileEntityPoweredFurnace)place(w,pos,"powered_furnace");
                ItemStack first=stack("minecraft:iron_ore"),second=stack("minecraft:iron_ore");
                first.func_190920_e(3);second.func_190920_e(12);
                furnace.inv.setStackInSlot(0,first);furnace.inv.setStackInSlot(2,second);
                furnace.isAutoSplit=true;furnace.updateEntity();
                ok(first.func_190916_E()==3&&second.func_190916_E()==12,"均分不修改原始物品引用");
                ok(furnace.inv.getStackInSlot(0).func_190916_E()==8&&furnace.inv.getStackInSlot(2).func_190916_E()==7,"双槽 3+12 均分成 8+7");
                ItemStack branded=stack("minecraft:iron_ingot");branded.func_196082_o().func_74778_a("Batch","特别批次");
                furnace.inv.setStackInSlot(1,branded);
                furnace.storage.setEnergyStored(7000);
                for(int t=0;t<39;t++)furnace.updateEntity();
                ok(furnace.firstSmeltTime==0&&furnace.secondSmeltTime==39&&furnace.storage.getEnergyStored()==6025,"输出标签不相容只阻塞一路");
                furnace.finishBurning(0,1);
                ok(furnace.inv.getStackInSlot(0).func_190916_E()==8&&branded.func_190916_E()==1,"拒绝错误合并");
                CompoundNBT save=furnace.func_189515_b(new CompoundNBT());clear(w,pos);
                furnace=(TileEntityPoweredFurnace)place(w,pos,"powered_furnace");
                furnace.func_230337_a_(w.func_180495_p(pos),save);
                ok(furnace.isAutoSplit&&furnace.firstSmeltTime==0&&furnace.secondSmeltTime==39&&furnace.storage.getEnergyStored()==6025,"均分和加工进度存读");
                furnace.inv.setStackInSlot(1,ItemStack.field_190927_a);
                for(int t=0;t<41;t++)furnace.updateEntity();
                ok(furnace.firstSmeltTime==41&&furnace.secondSmeltTime==0&&furnace.storage.getEnergyStored()==3975,"两路耗能和进度独立");
                ok(furnace.inv.extractItem(3,1,false).func_77973_b()==item("minecraft:iron_ingot"),"成品可自动抽取");
                for(int t=0;t<39;t++)furnace.updateEntity();
                ok(furnace.inv.getStackInSlot(1).func_77973_b()==item("minecraft:iron_ingot")&&furnace.storage.getEnergyStored()==2025,"第一路完成");
                ok(furnace.inv.getStackInSlot(0).func_190916_E()+furnace.inv.getStackInSlot(2).func_190916_E()==13,"双槽总量守恒");
                ok(furnace.inv.extractItem(0,1,false).func_190926_b()&&!furnace.inv.insertItem(1,stack("minecraft:iron_ingot"),false).func_190926_b(),"自动化不能提原料或塞产物");
            }finally{clear(w,pos);}
        });
        test("AA_CRUSH_LIMIT",()->{
            BlockPos pos=toolSite(w,p);
            try{
                TileEntityCrusher machine=(TileEntityCrusher)place(w,pos,"crusher");
                machine.inv.setStackInSlot(0,stack("minecraft:iron_ore"));
                ItemStack output=aa("crushed_iron");output.func_190920_e(63);
                machine.inv.setStackInSlot(1,output);
                machine.storage.setEnergyStored(4000);machine.updateEntity();
                ok(machine.firstCrushTime==0&&machine.storage.getEnergyStored()==4000,"余一格放不下两份铁粉");
                output.func_190920_e(62);
                ItemStack second=aa("crushed_gold");second.func_196082_o().func_74778_a("Batch","特别批次");
                machine.inv.setStackInSlot(2,second);
                machine.updateEntity();machine.finishCrushing(0,1,2);
                ok(machine.firstCrushTime==0&&machine.storage.getEnergyStored()==4000&&machine.inv.getStackInSlot(0).func_190916_E()==1,"副产物标签不相容不扣料");
                machine.inv.setStackInSlot(2,ItemStack.field_190927_a);
                for(int n=0;n<100;n++)machine.updateEntity();
                ok(machine.inv.getStackInSlot(1).func_190916_E()==64&&machine.inv.getStackInSlot(0).func_190926_b()&&machine.storage.getEnergyStored()==0,"单槽粉碎 100 刻恰好补满");
            }finally{clear(w,pos);}
        });
        test("AA_CRUSH",()->{
            BlockPos pos=find(w,p);
            try{
                TileEntityCrusherDouble c=(TileEntityCrusherDouble)place(w,pos,"crusher_double");
                ok(c.isDouble&&c.inv.getSlots()==6,"双粉碎入口");
                c.storage.setEnergyStored(12000);c.inv.setStackInSlot(0,stack("minecraft:iron_ore"));c.inv.setStackInSlot(3,stack("minecraft:bone"));
                for(int i=0;i<150;i++)c.updateEntity();
                ok(c.inv.getStackInSlot(1).func_77973_b()==item(AA+"crushed_iron")&&c.inv.getStackInSlot(1).func_190916_E()==2&&c.inv.getStackInSlot(4).func_190916_E()==6&&c.storage.getEnergyStored()==0,"双路产物 "+c.inv.getStackInSlot(1)+"/"+c.inv.getStackInSlot(4));
            }finally{clear(w,pos);}
        });
        test("AA_OIL",()->{
            BlockPos west=find(w,p),pos=west.func_177982_a(1,0,0),east=west.func_177982_a(2,0,0);
            ok(w.func_175623_d(east),"发酵测试空位");
            try{
                TileEntityCanolaPress press=(TileEntityCanolaPress)place(w,west,"canola_press");
                TileEntityFermentingBarrel barrel=(TileEntityFermentingBarrel)place(w,pos,"fermenting_barrel");
                TileEntityOilGenerator generator=(TileEntityOilGenerator)place(w,east,"oil_generator");
                press.storage.setEnergyStored(1050);press.inv.setStackInSlot(0,aa("canola"));
                for(int i=0;i<30;i++)press.updateEntity();
                ok(press.tank.getFluidAmount()==80,"压榨菜籽油");
                net.minecraftforge.fluids.FluidStack raw=press.tank.getFluid().copy();
                ok(barrel.tanks.fill(raw,net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.SIMULATE)==80&&barrel.tanks.getFluidInTank(0).isEmpty(),"模拟注入无副作用");
                for(int i=0;i<64&&!press.tank.isEmpty();i++)press.updateEntity();
                ok(press.tank.isEmpty()&&barrel.tanks.getFluidInTank(0).getAmount()==80,"相邻压榨机向发酵桶自动供油 "+press.tank.getFluidAmount()+"/"+barrel.tanks.getFluidInTank(0).getAmount());
                for(int i=0;i<43;i++)barrel.updateEntity();
                ok(barrel.currentProcessTime==43,"发酵时间 "+barrel.currentProcessTime);
                CompoundNBT saved=barrel.func_189515_b(new CompoundNBT());
                barrel.func_230337_a_(w.func_180495_p(pos),saved);
                for(int i=43;i<100;i++)barrel.updateEntity();
                ok(barrel.tanks.getFluidInTank(0).isEmpty()&&barrel.tanks.getFluidInTank(1).getAmount()==80&&generator.tank.isEmpty(),"发酵存读和精制油产量");
                for(int i=0;i<64&&!barrel.tanks.getFluidInTank(1).isEmpty();i++)barrel.updateEntity();
                ok(generator.tank.getFluidAmount()==80&&barrel.tanks.getFluidInTank(1).isEmpty(),"相邻油发电机自动接收");
                generator.storage.setEnergyStored(45000);generator.updateEntity();
                ok(generator.tank.getFluidAmount()==80&&generator.currentBurnTime==0,"电量接近上限时保留精制油");
                generator.storage.setEnergyStored(0);generator.updateEntity();
                ok(generator.tank.getFluidAmount()==30&&generator.currentEnergyProduce==76&&generator.currentBurnTime==100,"50 mB 发电预备");
                for(int i=0;i<46;i++)generator.updateEntity();
                saved=generator.func_189515_b(new CompoundNBT());
                generator.func_230337_a_(w.func_180495_p(east),saved);
                for(int i=46;i<100;i++)generator.updateEntity();
                ok(generator.storage.getEnergyStored()==7600&&generator.currentBurnTime==0&&generator.tank.getFluidAmount()==30,"100 刻油发电存读 "+generator.storage.getEnergyStored());
            }finally{clear(w,west);clear(w,pos);clear(w,east);}
        });
        test("AA_PRESS",()->{
            BlockPos pos=find(w,p);
            try{
                TileEntityCanolaPress c=(TileEntityCanolaPress)place(w,pos,"canola_press");
                c.inv.setStackInSlot(0,aa("canola"));c.storage.setEnergyStored(1050);
                for(int i=0;i<30;i++)c.updateEntity();
                ok(c.storage.getEnergyStored()==0&&c.tank.getFluidAmount()==80,"油量 "+c.tank.getFluidAmount());
            }finally{clear(w,pos);}
        });
        test("AA_FOODS",()->{
            String[] names="cheese pumpkin_stew carrot_juice fish_n_chips french_fries french_fry spaghetti noodle chocolate_cake chocolate toast submarine_sandwich big_cookie hamburger pizza baguette rice rice_bread doughnut chocolate_toast bacon".split(" ");
            int[] food={1,10,6,20,16,3,18,1,16,5,3,10,6,14,20,7,2,8,4,8,4};
            int[] duration={3,30,20,40,32,3,38,3,45,15,25,40,20,40,45,25,10,25,10,40,30};
            float[] saturation={.05F,.4F,.2F,1F,.8F,.025F,.6F,.015F,1F,.45F,.08F,1F,.5F,.9F,1F,.8F,.05F,.8F,.1F,.8F,.1F};
            for(int i=0;i<names.length;i++){
                ItemStack meal=aa(names[i]);
                Food stats=meal.func_77973_b().func_219967_s();
                ok(stats!=null&&stats.func_221466_a()==food[i]&&Math.abs(stats.func_221469_b()-saturation[i])<.0001F,"食物属性 "+names[i]);
                ok(meal.func_77988_m()==duration[i]&&meal.func_77975_n()==(i==1||i==2?UseAction.DRINK:UseAction.EAT),"时长及动作 "+names[i]);
                Rarity rarity=i==18?Rarity.EPIC:i==19?Rarity.RARE:(i==3||i==8||i==11||i==12||i==14||i==16||i==17)?Rarity.UNCOMMON:Rarity.COMMON;
                ok(meal.func_77953_t()==rarity,"食物稀有度 "+names[i]);
            }
            String[] kinds={"pumpkin_stew","spaghetti","carrot_juice","french_fries","fish_n_chips","jam_cu_ba_ra"};
            String[] remainders={"minecraft:bowl","minecraft:bowl","minecraft:glass_bottle",AA+"paper_cone",AA+"paper_cone","minecraft:glass_bottle"};
            BlockPos dining=toolSite(w,p);
            for(int i=0;i<kinds.length;i++){
                FieldPlayer user=new FieldPlayer(w,dining,0);
                ItemStack meal=aa(kinds[i]);user.func_184611_a(Hand.MAIN_HAND,meal);
                ItemStack left=meal.func_77950_b(w,user);
                ok(left.func_77973_b()==item(remainders[i])&&left.func_190916_E()==1,"吃完归还容器 "+kinds[i]+" "+left);
            }
        });
        test("AA_DISPENSER",()->{
            BlockPos soil=find(w,p),crop=soil.func_177984_a(),pos=crop.func_177972_a(Direction.EAST);
            try{
                w.func_175656_a(soil,block("minecraft:farmland").func_176223_P());
                BlockState wheat=block("minecraft:wheat").func_176223_P();
                w.func_175656_a(crop,wheat);
                BlockState dispenser=block("minecraft:dispenser").func_176223_P().func_206870_a(DispenserBlock.field_176441_a,Direction.WEST);
                w.func_175656_a(pos,dispenser);
                net.minecraft.tileentity.DispenserTileEntity inv=(net.minecraft.tileentity.DispenserTileEntity)w.func_175625_s(pos);
                ItemStack stack=aa("fertilizer");stack.func_190920_e(3);
                inv.func_70299_a(0,stack);
                dispenser.func_177230_c().func_225534_a_(dispenser,w,pos,w.field_73012_v);
                ok(w.func_180495_p(crop).func_177229_b(CropsBlock.field_176488_a)>0&&inv.func_70301_a(0).func_190916_E()==2,"小麦生长并消耗一份肥料");
                w.func_175656_a(crop,wheat.func_206870_a(CropsBlock.field_176488_a,7));
                dispenser.func_177230_c().func_225534_a_(dispenser,w,pos,w.field_73012_v);
                ok(inv.func_70301_a(0).func_190916_E()==2,"成熟后不应继续投出肥料");
                inv.func_70299_a(0,ItemStack.field_190927_a);
            }finally{clear(w,pos);clear(w,crop);clear(w,soil);}
        });
        test("AA_MASH",()->{
            CraftingInventory grid=new CraftingInventory(new Container(null,0){
                public boolean func_75145_c(PlayerEntity p){return true;}
            },3,3);
            grid.func_70299_a(0,aa("knife"));
            for(int i=1;i<=4;i++)grid.func_70299_a(i,stack("minecraft:apple"));
            ICraftingRecipe recipe=w.func_199532_z().func_215371_a(IRecipeType.field_222149_a,grid,w).orElse(null);
            ok(recipe!=null&&recipe.func_77572_b(grid).func_77973_b()==item(AA+"mashed_food")&&recipe.func_77572_b(grid).func_190916_E()==8,"四份苹果加菜刀");
            ItemStack spent=recipe.func_179532_b(grid).get(0);
            ok(spent.func_77973_b()==item(AA+"knife")&&spent.func_77952_i()==1&&grid.func_70301_a(0).func_77952_i()==0,"只消耗菜刀一点耐久，不改动输入物");
            grid.func_70299_a(1,stack("minecraft:carrot"));
            ok(!recipe.func_77569_a(grid,w),"拒绝混用不同材料");
            for(int i=1;i<=4;i++)grid.func_70299_a(i,stack("minecraft:wheat_seeds"));
            ok(recipe.func_77569_a(grid,w),"同种植物可制作食物泥");
            for(int i=1;i<=4;i++)grid.func_70299_a(i,aa("coffee_cup"));
            ok(!recipe.func_77569_a(grid,w),"保留原实例咖啡杯例外");
            BlockPos pos=find(w,p);
            try{
                Workshop.Machine c=(Workshop.Machine)place(w,pos,"compost");
                ItemStack mash=aa("mashed_food");mash.func_190920_e(11);
                ok(c.inv.insertItem(0,mash,false).func_190916_E()==1,"限制十份食物泥");
                for(int i=0;i<3000;i++)c.func_73660_a();
                ok(c.inv.getStackInSlot(0).func_77973_b()==item(AA+"fertilizer")&&c.inv.getStackInSlot(0).func_190916_E()==10,"3000 刻堆肥");
                ItemStack seed=aa("canola_seeds");seed.func_190920_e(20);c.inv.setStackInSlot(0,seed);c.time=2999;
                CompoundNBT saved=c.func_189515_b(new CompoundNBT());c.func_230337_a_(w.func_180495_p(pos),saved);c.func_73660_a();
                ok(c.inv.getStackInSlot(0).func_77973_b()==item(AA+"biomass"),"油菜堆肥存读");
            }finally{clear(w,pos);}
        });
        test("AA_REPAIR",()->{
            BlockPos pos=find(w,p),other=pos.func_177982_a(1,0,0);
            try{
                Workshop.Machine panel=(Workshop.Machine)place(w,pos,"solar_panel");
                Workshop.Machine tool=(Workshop.Machine)place(w,other,"item_repairer");
                panel.energy.setEnergyStored(6000);panel.func_73660_a();
                ok(tool.energy.getEnergyStored()>=6000&&tool.energy.getEnergyStored()<=6008,"太阳能板向侧面传输 "+tool.energy.getEnergyStored());
                ItemStack pick=stack("minecraft:diamond_pickaxe");pick.func_196085_b(2);pick.func_196082_o().func_74757_a("AA_Test",true);
                tool.inv.setStackInSlot(0,pick);
                int energy=tool.energy.getEnergyStored();
                for(int i=0;i<5;i++)tool.func_73660_a();
                ItemStack result=tool.inv.getStackInSlot(1);
                ok(!result.func_190926_b()&&result.func_77952_i()==0&&tool.inv.getStackInSlot(0).func_190926_b()&&result.func_196082_o().func_74767_n("AA_Test")&&energy-tool.energy.getEnergyStored()==6000,"工具修复与数据保留 "+result);
            }finally{clear(w,pos);clear(w,other);}
        });
        test("AA_FISH",()->{
            BlockPos base=find(w,p).func_177981_b(8),net=base.func_177984_a(),top=net.func_177984_a();
            ok(w.func_175623_d(base)&&w.func_175623_d(net)&&w.func_175623_d(top),"渔网测试空间");
            try{
                w.func_175656_a(base,Blocks.field_150355_j.func_176223_P());
                Workshop.Machine fish=(Workshop.Machine)place(w,net,"fishing_net");
                Crates.Storage box=(Crates.Storage)place(w,top,"small_crate");
                fish.func_73660_a();ok(fish.time>=15000&&fish.time<22500,"渔网计时");
                fish.time=1;fish.func_73660_a();
                ok(!box.inv.getStackInSlot(0).func_190926_b(),"上方箱子接收渔获");
            }finally{clear(w,base);clear(w,top);clear(w,net);}
        });
        test("AA_WINGS",()->{
            ServerPlayerEntity user=(ServerPlayerEntity)p;
            GameType old=user.field_71134_c.func_73081_b();
            CompoundNBT abilities=new CompoundNBT();p.field_71075_bZ.func_75091_a(abilities);
            ItemStack hand=p.func_184614_ca().func_77946_l();
            boolean prior=p.getPersistentData().func_74767_n("AAWingsGranted");
            TickEvent.PlayerTickEvent end=new TickEvent.PlayerTickEvent(TickEvent.Phase.END,p);
            try{
                user.func_71033_a(GameType.SURVIVAL);
                p.getPersistentData().func_82580_o("AAWingsGranted");
                p.field_71075_bZ.field_75101_c=false;
                p.func_184611_a(Hand.MAIN_HAND,aa("wings_of_the_bats"));
                Equipment.flight(end);
                ok(p.field_71075_bZ.field_75101_c&&p.getPersistentData().func_74767_n("AAWingsGranted"),"持翅授权");
                p.field_71075_bZ.field_75100_b=true;
                CompoundNBT saved=new CompoundNBT();p.field_71075_bZ.func_75091_a(saved);
                ItemStack wing=ItemStack.func_199557_a(p.func_184614_ca().func_77955_b(new CompoundNBT()));
                p.func_184611_a(Hand.MAIN_HAND,wing);
                p.field_71075_bZ.field_75100_b=false;p.field_71075_bZ.func_75095_b(saved);Equipment.flight(end);
                ok(p.field_71075_bZ.field_75100_b&&p.field_71075_bZ.field_75101_c,"飞行状态与道具存读");
                p.func_184611_a(Hand.MAIN_HAND,ItemStack.field_190927_a);Equipment.flight(end);
                ok(!p.field_71075_bZ.field_75101_c&&!p.field_71075_bZ.field_75100_b,"收起翅膀");
                p.field_71075_bZ.field_75101_c=true;p.func_184611_a(Hand.MAIN_HAND,wing);Equipment.flight(end);
                p.func_184611_a(Hand.MAIN_HAND,ItemStack.field_190927_a);Equipment.flight(end);
                ok(p.field_71075_bZ.field_75101_c,"保留原有飞行来源");
                for(GameType mode:new GameType[]{GameType.CREATIVE,GameType.SPECTATOR}){
                    user.func_71033_a(mode);p.getPersistentData().func_74757_a("AAWingsGranted",true);Equipment.flight(end);
                    ok(p.field_71075_bZ.field_75101_c&&!p.getPersistentData().func_74767_n("AAWingsGranted"),"保留模式 "+mode);
                }
            }finally{
                p.func_184611_a(Hand.MAIN_HAND,hand);
                if(prior)p.getPersistentData().func_74757_a("AAWingsGranted",true);else p.getPersistentData().func_82580_o("AAWingsGranted");
                user.func_71033_a(old);p.field_71075_bZ.func_75095_b(abilities);user.func_71016_p();
            }
        });
        test("AA_COFFEE",()->{
            BlockPos pos=find(w,p);
            try{
                TileEntityCoffeeMachine c=(TileEntityCoffeeMachine)place(w,pos,"coffee_machine");
                c.storage.setEnergyStored(75000);
                c.tank.fill(new net.minecraftforge.fluids.FluidStack(net.minecraft.fluid.Fluids.field_204546_a,500),net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
                ItemStack beans=aa("coffee_beans");beans.func_190920_e(8);
                c.inv.setStackInSlot(0,beans);for(int i=0;i<8;i++)c.storeCoffee();
                c.inv.setStackInSlot(1,aa("empty_cup"));
                c.inv.setStackInSlot(3,stack("minecraft:sugar"));c.inv.setStackInSlot(4,stack("minecraft:sugar"));
                c.inv.setStackInSlot(5,stack("minecraft:milk_bucket"));
                for(int i=0;i<500;i++)c.brew();
                ItemStack cup=c.inv.getStackInSlot(2);
                ok(cup.func_77973_b()==item(AA+"coffee_cup")&&c.tank.getFluidAmount()==0&&c.storage.getEnergyStored()==0&&c.coffeeCacheAmount==1,"500 刻冲泡 "+cup+" 水 "+c.tank.getFluidAmount()+" 粉 "+c.coffeeCacheAmount);
                net.minecraft.potion.EffectInstance[] effects=de.ellpeck.actuallyadditions.api.ActuallyAdditionsAPI.methodHandler.getEffectsFromStack(cup);
                ok(effects!=null&&effects.length==1&&effects[0].func_76459_b()==150&&effects[0].func_76458_c()==0,"两份糖与牛奶效果");
            }finally{clear(w,pos);}
        });
        test("AA_CRATE",()->{
            BlockPos pos=find(w,p);
            try{
                Crates.Storage c=(Crates.Storage)place(w,pos,"large_crate");
                c.inv.setStackInSlot(350,stack("minecraft:diamond"));
                c.inv.setStackInSlot(0,aa("crate_keeper"));
                CompoundNBT tag=c.func_189515_b(new CompoundNBT());
                c.func_230337_a_(w.func_180495_p(pos),tag);
                ok(c.inv.getSlots()==351&&c.inv.getStackInSlot(350).func_77973_b()==item("minecraft:diamond"),"第351格");
                ItemStack packed=Block.func_220070_a(w.func_180495_p(pos),w,pos,c).get(0);
                ok(packed.func_196082_o().func_150295_c("Items",10).size()==1,"打包保留器");
            }finally{clear(w,pos);}
        });
    }
    // 独立场景 aaextra 的前七轮中，每轮先打开菜单、截图点击，约 20 刻后读取回传结果。
    static BlockPos extraSpot;
    static ItemStack extraHand;
    static int extraLevel,extraTotal;
    static float extraFraction;
    static void extra(ServerWorld w,PlayerEntity p,int t)throws Exception{
        if(t==45){
            extraSpot=find(w,p);extraHand=p.func_184614_ca();
            extraLevel=p.field_71068_ca;extraTotal=p.field_71067_cb;extraFraction=p.field_71106_cc;
            p.field_71068_ca=5;p.field_71067_cb=55;p.field_71106_cc=0;
        }
        if(extraSpot==null)return;
        p.func_71053_j();
        if(t==405&&p.func_184614_ca().func_77973_b()==item(AA+"travelers_sack")){
            de.ellpeck.actuallyadditions.mod.sack.SackManager.get().removeSack(de.ellpeck.actuallyadditions.mod.items.Sack.getData(p.func_184614_ca()).getUuid());
        }
        clear(w,extraSpot);p.func_184611_a(Hand.MAIN_HAND,ItemStack.field_190927_a);
        if(t==465){
            p.func_184611_a(Hand.MAIN_HAND,extraHand);extraSpot=null;
            p.field_71068_ca=extraLevel;p.field_71067_cb=extraTotal;p.field_71106_cc=extraFraction;return;
        }
        if(t==345||t==405){
            p.func_184611_a(Hand.MAIN_HAND,aa(t==345?"travelers_sack":"void_sack"));
            p.func_184614_ca().func_77957_a(w,p,Hand.MAIN_HAND);
            ok(p.field_71070_bA.getClass().getSimpleName().equals("SackContainer"),"背包菜单 "+p.field_71070_bA);return;
        }
        String id=t==45?"xp_solidifier":t==105?"vertical_digger":t==165?"firework_box":t==225?"ranged_collector":"laser_relay_item_advanced";
        TileEntity tile=place(w,extraSpot,id);
        if(t==225){
            // 只验证菜单与过滤器回传，避免切成黑名单时吸走场景里其他测试用的掉落物。
            TileEntityRangedCollector collector=(TileEntityRangedCollector)tile;
            collector.isPulseMode=true;
            collector.filter.filterInventory.setStackInSlot(0,aa("canola"));
        }
        if(t==285){
            TileEntityLaserRelayItemAdvanced relay=(TileEntityLaserRelayItemAdvanced)tile;
            relay.leftFilter.filterInventory.setStackInSlot(0,aa("canola"));
            relay.rightFilter.filterInventory.setStackInSlot(11,aa("black_quartz"));
        }
        interact(w,extraSpot,p);
        ok(p.field_71070_bA.getClass().getSimpleName().startsWith("Container"),"机器菜单 "+id+" "+p.field_71070_bA);
    }
    static void press(Screen screen,int x,int y){
        screen.func_231044_a_(x,y,0);screen.func_231048_c_(x,y,0);
    }
    static void inspectExtra(Minecraft mc,int t)throws Exception{
        int i=(t-70)/60;
        boolean first=t==70+60*i;
        String name=new String[]{"GuiXPSolidifier","GuiMiner","GuiFireworkBox","GuiRangedCollector","GuiLaserRelayItemWhitelist","SackGui","SackGui"}[i];
        Screen screen=mc.field_71462_r;Container menu=mc.field_71439_g.field_71070_bA;
        ok(screen!=null&&screen.getClass().getSimpleName().equals(name),"界面 "+screen+" 预期 "+name);
        int count=new int[]{38,45,0,54,60,68,41}[i];
        ok(menu.field_75151_b.size()==count,"同步槽数 "+menu.field_75151_b.size()+" 预期 "+count);
        int x=(screen.field_230708_k_-(i==2?300:176))/2,y=(screen.field_230709_l_-new int[]{179,179,154,172,179,176,176}[i])/2;
        ScreenShotHelper.func_148259_a(mc.field_71412_D,"QA-aa-extra-"+t+".png",mc.func_228018_at_().func_198109_k(),mc.func_228018_at_().func_198091_l(),mc.func_147110_a(),msg->System.out.println("JC_QA AA "+msg.getString()));
        if(i==0){
            if(first)press(screen,x+88,y+51);
            else ok(menu.func_75139_a(0).func_75211_c().func_190916_E()==5,"消耗 40 点经验后产出五份 "+menu.func_75139_a(0).func_75211_c());
        }else if(i==1){
            if(first)press(screen,x+60,y+84);
            else{
                ok(((TileEntityVerticalDigger)read(menu,"miner")).onlyMineOres,"只挖矿石模式");
                press(screen,x+116,y+84);
            }
        }else if(i==2){
            if(first){press(screen,x+9,y+27);press(screen,x+290,y+127);}
            else{
                TileEntityFireworkBox box=(TileEntityFireworkBox)read(menu,"box");
                ok(box.intValuePlay==0&&box.areaOfEffect==4,"烟花间隔与范围 "+box.intValuePlay+"/"+box.areaOfEffect);
            }
        }else if(i==3){
            TileEntityRangedCollector c=(TileEntityRangedCollector)read(menu,"collector");
            if(first){press(screen,x+10,y+14);press(screen,x+10,y+31);}
            else ok(!c.filter.isWhitelist&&c.filter.respectNBT&&c.filter.filterInventory.getStackInSlot(0).func_77973_b()==item(AA+"canola"),"收集器黑名单与标签");
        }else if(i==4){
            TileEntityLaserRelayItemAdvanced relay=(TileEntityLaserRelayItemAdvanced)read(menu,"tile");
            if(first){press(screen,x+10,y+14);press(screen,x+164,y+48);}
            else ok(!relay.leftFilter.isWhitelist&&!relay.leftFilter.respectMod&&relay.rightFilter.isWhitelist&&relay.rightFilter.respectMod,"双向中继器独立筛选");
        }else{
            ok((boolean)read(menu,"isVoid")==(i==6),"背包类型");
            if(first){press(screen,x+(i==6?65:145),y+(i==6?45:18));press(screen,x-11,y+18);}
            else ok((boolean)read(menu,"autoInsert")&&((FilterSettings)read(menu,"filter")).isWhitelist,"白名单与自动开关");
        }
    }
    // 单独的 aamachines 场景。每台机器由服务端真实放置后右键打开，再核对客户端槽位和回传。
    static final String[] TEST_IDS={"powered_furnace","crusher_double","energizer","enervator","fermenting_barrel","oil_generator","coffee_machine","breaker","long_range_breaker","fluid_placer","feeder","drill_white","filter","dropper","crafter_on_a_stick"};
    static final String[] TEST_SCREENS={"GuiFurnaceDouble","CrusherScreen","GuiEnergizer","GuiEnervator","GuiFermentingBarrel","GuiOilGenerator","GuiCoffeeMachine","GuiBreaker","GuiDirectionalBreaker","GuiFluidCollector","GuiFeeder","GuiDrill","GuiFilter","GuiDropper","CraftingScreen"};
    static final int[] TEST_SLOTS={40,42,42,42,36,36,47,45,45,36,37,41,60,45,46};
    static BlockPos pulseSite;
    static void preparePulse(ServerWorld w,PlayerEntity p){
        BlockPos pos=toolSite(w,p);pulseSite=pos;
        TileEntityAtomicReconstructor tile=(TileEntityAtomicReconstructor)place(w,pos,"atomic_reconstructor");
        FieldPlayer user=new FieldPlayer(w,pos.func_177982_a(1,0,1),0);
        user.func_184611_a(Hand.MAIN_HAND,stack("minecraft:redstone_torch"));
        interact(w,pos,user);
        ok(tile.isPulseMode,"红石火把切换脉冲模式");
        CompoundNBT saved=tile.func_189515_b(new CompoundNBT());
        clear(w,pos);tile=(TileEntityAtomicReconstructor)place(w,pos,"atomic_reconstructor");
        tile.func_230337_a_(w.func_180495_p(pos),saved);
        ok(tile.isPulseMode,"脉冲模式存档");
        tile.storage.setEnergyStored(5000);
        w.func_175656_a(pos.func_177972_a(Direction.NORTH),block("minecraft:iron_block").func_176223_P());
        w.func_175656_a(pos.func_177972_a(Direction.EAST),block("minecraft:redstone_block").func_176223_P());
        ok(tile.isRedstonePowered&&tile.getEnergy()==5000&&w.func_205220_G_().func_205359_a(pos,block(AA+"atomic_reconstructor")),"上升沿应排入计划刻，未立即耗能");
    }
    static void finishPulse(ServerWorld w){
        BlockPos pos=pulseSite;
        ok(pos!=null,"上升沿场景初始化");
        try{
            TileEntityAtomicReconstructor tile=(TileEntityAtomicReconstructor)w.func_175625_s(pos);
            ok(tile!=null&&tile.isRedstonePowered&&tile.isPulseMode,"持续供电且保持脉冲模式");
            ok(tile.getEnergy()==3200&&w.func_180495_p(pos.func_177972_a(Direction.NORTH)).func_177230_c()==block(AA+"enori_crystal_block"),"持续供电仅触发一次 1800 CF 充能，余 "+tile.getEnergy());
            clear(w,pos.func_177972_a(Direction.EAST));
            ok(!tile.isRedstonePowered&&!w.func_205220_G_().func_205359_a(pos,block(AA+"atomic_reconstructor")),"下降沿不触发");
        }finally{
            clear(w,pos.func_177972_a(Direction.EAST));clear(w,pos.func_177972_a(Direction.NORTH));clear(w,pos);pulseSite=null;
        }
    }
    static void checkPortableCraft(Container menu){
        ok(menu instanceof net.minecraft.inventory.container.WorkbenchContainer,"原版工作台菜单");
        ItemStack output=menu.func_75139_a(0).func_75211_c();
        ok(output.func_77973_b()==item("minecraft:paper")&&output.func_190916_E()==3,"便携工作台实际产物 "+output);
        for(int i:new int[]{1,5,9})ok(menu.func_75139_a(i).func_75211_c().func_77973_b()==item(AA+"rice"),"配方斜排第 "+i+" 格");
    }
    static void machine(ServerWorld w,PlayerEntity p,int t)throws Exception{
        int i=(t-45)/50;
        if(t==45){extraSpot=find(w,p);extraHand=p.func_184614_ca();}
        if(extraSpot==null)return;
        if(i==TEST_IDS.length){
            test("AA_PULSE_END",()->finishPulse(w));
            try{
                Container menu=p.field_71070_bA;checkPortableCraft(menu);
                net.minecraft.inventory.container.Slot result=menu.func_75139_a(0);
                ItemStack taken=result.func_75209_a(3);result.func_190901_a(p,taken);
                ok(taken.func_77973_b()==item("minecraft:paper")&&taken.func_190916_E()==3,"实际取出纸");
                for(int k=1;k<10;k++)ok(menu.func_75139_a(k).func_75211_c().func_190926_b(),"取出后消耗原料 "+k);
                ItemStack unused=aa("coffee_beans");unused.func_196082_o().func_74778_a("AAProbe","portable");
                menu.func_75139_a(3).func_75215_d(unused);
                p.func_71053_j();
                int returned=0;
                for(int k=0;k<36;k++){
                    ItemStack in=p.field_71071_by.func_70301_a(k);
                    if(in.func_77973_b()==item(AA+"coffee_beans")&&in.func_77942_o()&&"portable".equals(in.func_77978_p().func_74779_i("AAProbe"))){
                        returned+=in.func_190916_E();
                        p.field_71071_by.func_70299_a(k,ItemStack.field_190927_a);
                    }
                }
                ok(returned==1,"便携工作台关闭退回一粒未用咖啡豆，实际 "+returned);
            }finally{p.func_71053_j();p.func_184611_a(Hand.MAIN_HAND,extraHand);extraSpot=null;}
            return;
        }
        p.func_71053_j();clear(w,extraSpot);
        p.func_184611_a(Hand.MAIN_HAND,ItemStack.field_190927_a);
        String id=TEST_IDS[i];
        if(i==14){
            test("AA_PULSE_START",()->preparePulse(w,p));
            ItemStack tool=aa(id);
            p.func_184611_a(Hand.MAIN_HAND,tool);tool.func_77957_a(w,p,Hand.MAIN_HAND);
            Container menu=p.field_71070_bA;
            ok(menu instanceof net.minecraft.inventory.container.WorkbenchContainer&&menu.func_75145_c(p),"不依赖放下方块的便携工作台");
            for(int slot:new int[]{1,5,9})menu.func_75139_a(slot).func_75215_d(aa("rice"));
            checkPortableCraft(menu);
            return;
        }
        if(i==11||i==12){
            ItemStack tool=aa(id);
            net.minecraftforge.items.ItemStackHandler slots=new net.minecraftforge.items.ItemStackHandler(i==11?5:24);
            slots.setStackInSlot(slots.getSlots()-1,aa(i==11?"drill_upgrade_speed":"canola"));
            DrillItem.writeSlotsToNBT(slots,tool);
            p.func_184611_a(Hand.MAIN_HAND,tool);
            boolean sneak=p.func_225608_bj_();p.func_226284_e_(i==11);
            try{tool.func_77957_a(w,p,Hand.MAIN_HAND);}finally{p.func_226284_e_(sneak);}
            ok(p.field_71070_bA.getClass().getSimpleName().equals(i==11?"ContainerDrill":"ContainerFilter"),"服务端手持菜单 "+id);
            return;
        }
        TileEntityBase tile=(TileEntityBase)place(w,extraSpot,id);
        net.minecraftforge.fluids.capability.IFluidHandler.FluidAction exec=net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE;
        if(i==0||i==1){
            ItemStack ore=stack("minecraft:iron_ore");ore.func_190920_e(7);
            ((TileEntityInventoryBase)tile).inv.setStackInSlot(0,ore);
            if(i==0)((TileEntityPoweredFurnace)tile).storage.setEnergyStored(10000);
            else ((TileEntityCrusher)tile).storage.setEnergyStored(10000);
        }else if(i==2||i==3){
            ItemStack battery=aa("single_battery");
            de.ellpeck.actuallyadditions.mod.items.base.ItemEnergy cell=(de.ellpeck.actuallyadditions.mod.items.base.ItemEnergy)battery.func_77973_b();
            cell.setEnergy(battery,i==2?cell.getMaxEnergyStored(battery)-932:973);
            if(i==2)((TileEntityEnergizer)tile).storage.setEnergyStored(1000);
            ((TileEntityInventoryBase)tile).inv.setStackInSlot(0,battery);
        }else if(i==4||i==5){
            net.minecraft.fluid.Fluid oil=net.minecraftforge.registries.ForgeRegistries.FLUIDS.getValue(new ResourceLocation(AA+(i==4?"canola_oil":"refined_canola_oil")));
            net.minecraftforge.fluids.FluidStack fluid=new net.minecraftforge.fluids.FluidStack(oil,1000);
            if(i==4)((TileEntityFermentingBarrel)tile).tanks.fill(fluid,exec);else ((TileEntityOilGenerator)tile).tank.fill(fluid,exec);
        }else if(i==6){
            TileEntityCoffeeMachine c=(TileEntityCoffeeMachine)tile;
            c.storage.setEnergyStored(75000);
            c.tank.fill(new net.minecraftforge.fluids.FluidStack(net.minecraft.fluid.Fluids.field_204546_a,500),exec);
            ItemStack beans=aa("coffee_beans");beans.func_190920_e(8);c.inv.setStackInSlot(0,beans);
            for(int n=0;n<8;n++)c.storeCoffee();
            c.inv.setStackInSlot(1,aa("empty_cup"));c.inv.setStackInSlot(3,stack("minecraft:sugar"));
        }else if(i==9){
            tile.isPulseMode=true;
            ((TileEntityFluidCollector)tile).tank.fill(new net.minecraftforge.fluids.FluidStack(net.minecraft.fluid.Fluids.field_204546_a,3000),exec);
        }else if(i==10){
            ((TileEntityFeeder)tile).inv.setStackInSlot(0,stack("minecraft:wheat"));
        }else{
            tile.isPulseMode=true;
            ((TileEntityInventoryBase)tile).inv.setStackInSlot(4,aa("black_quartz"));
        }
        tile.sendUpdate();interact(w,extraSpot,p);
        ok(p.field_71070_bA.getClass().getSimpleName().startsWith("Container")||p.field_71070_bA.getClass().getSimpleName().equals("CrusherContainer"),"服务端机器菜单 "+id+" "+p.field_71070_bA);
    }
    static void inspectMachine(Minecraft mc,int t)throws Exception{
        int i=(t-64)/50;boolean first=t==64+i*50;
        Screen screen=mc.field_71462_r;Container menu=mc.field_71439_g.field_71070_bA;
        ok(screen!=null&&screen.getClass().getSimpleName().equals(TEST_SCREENS[i]),"界面 "+screen+" 预期 "+TEST_SCREENS[i]);
        ScreenShotHelper.func_148259_a(mc.field_71412_D,"QA-aa-machine-"+t+".png",mc.func_228018_at_().func_198109_k(),mc.func_228018_at_().func_198091_l(),mc.func_147110_a(),msg->System.out.println("JC_QA AA "+msg.getString()));
        ok(menu.field_75151_b.size()==TEST_SLOTS[i],"槽数 "+menu.field_75151_b.size()+" 预期 "+TEST_SLOTS[i]);
        int x=(screen.field_230708_k_-176)/2,y=(screen.field_230709_l_-179)/2;
        if(i==0||i==1){
            if(first)press(screen,x+(i==0?8:-2),y+8);
            else{
                boolean split=i==0?((TileEntityPoweredFurnace)read(menu,"furnace")).isAutoSplit:((TileEntityCrusher)read(menu,"tileGrinder")).isAutoSplit;
                ok(split&&menu.func_75139_a(0).func_75211_c().func_190916_E()==4&&menu.func_75139_a(i==0?2:3).func_75211_c().func_190916_E()==3,"自动均分原料应为 4+3");
            }
        }else if(i==2||i==3){
            ok(menu.func_75139_a(1).func_75211_c().func_77973_b()==item(AA+"single_battery"),"充放电完成");
            ok(menu.func_75139_a(38).func_75214_a(stack("minecraft:iron_helmet"))&&!menu.func_75139_a(38).func_75214_a(stack("minecraft:iron_boots")),"护甲部位");
        }else if(i==4)ok(((TileEntityFermentingBarrel)read(menu,"barrel")).currentProcessTime>0,"发酵进度同步");
        else if(i==5)ok(((TileEntityOilGenerator)read(menu,"generator")).storage.getEnergyStored()>0,"油料发电进度同步");
        else if(i==6){
            if(first)press(screen,x+87,y+21);
            else ok(((TileEntityCoffeeMachine)read(menu,"machine")).brewTime>0,"冲泡进度同步");
        }else if(i==9)ok(((TileEntityFluidCollector)read(menu,"collector")).tank.getFluidAmount()==3000,"放置器三桶水");
        else if(i==10)ok(menu.func_75139_a(0).func_75211_c().func_77973_b()==item("minecraft:wheat"),"饲料位置");
        else if(i==14)checkPortableCraft(menu);
        else if(i==11||i==12)ok(menu.func_75139_a(i==11?4:23).func_75211_c().func_77973_b()==item(AA+(i==11?"drill_upgrade_speed":"canola")),"末位升级或过滤样品");
        else ok(menu.func_75139_a(4).func_75211_c().func_77973_b()==item(AA+"black_quartz"),"九宫格中间槽");
    }
    private static volatile int wrenchModeBefore=-1;
    private static boolean wrenchModeSaved;
    private static CompoundNBT bookBefore,marksBefore;
    public static void ui(ServerWorld w,PlayerEntity p,int t)throws Exception{
        if(t>=2000){machine(w,p,t-2000);return;}
        if(t>=1000){extra(w,p,t-1000);return;}
        if(t==45){
            spot=find(w,p);original=p.func_184614_ca().func_77946_l();
            wrenchModeBefore=WrenchDisplay.mode(p);
            wrenchModeSaved=p.getPersistentData().func_74775_l(PlayerEntity.PERSISTED_NBT_TAG).func_74764_b(WrenchDisplay.KEY);
            bookBefore=Ribbons.last(p);marksBefore=Ribbons.read(p).func_74737_b();
            ok(Ribbons.remember(p,"rice",1025,"rice"),"准备本次手册续读");
            WrenchDisplay.cycle(p);
            p.func_184611_a(Hand.MAIN_HAND,aa("booklet"));return;
        }
        if(t==105&&wrenchModeBefore>=0){
            CompoundNBT saved=p.getPersistentData().func_74775_l(PlayerEntity.PERSISTED_NBT_TAG);
            if(wrenchModeSaved)saved.func_74768_a(WrenchDisplay.KEY,wrenchModeBefore);else saved.func_82580_o(WrenchDisplay.KEY);
            WrenchDisplay.send(p);
            test("AA_BOOK_SAVE",()->{
                CompoundNBT end=Ribbons.last(p);
                ok("empowerer".equals(end.func_74779_i("Chapter"))&&end.func_74762_e("Page")>=2129&&end.func_74762_e("Page")<2144,"关书回传充能台插图页 "+end);
            });
            if(bookBefore.func_150296_c().isEmpty())saved.func_82580_o(Ribbons.LAST);else saved.func_218657_a(Ribbons.LAST,bookBefore);
            if(marksBefore.func_150296_c().isEmpty())saved.func_82580_o(Ribbons.KEY);else saved.func_218657_a(Ribbons.KEY,marksBefore);
        }
        if(t==625){spot=find(w,p);original=p.func_184614_ca().func_77946_l();}
        if(spot==null)return;
        p.func_71053_j();
        if(t==610||t==726){clear(w,spot);p.func_184611_a(Hand.MAIN_HAND,original);spot=null;return;}
        if(t==315){
            p.func_184611_a(Hand.MAIN_HAND,aa("medium_to_large_crate_upgrade"));p.func_226284_e_(true);
            try{p.func_184614_ca().func_196084_a(new ItemUseContext(p,Hand.MAIN_HAND,hit(spot)));}
            finally{p.func_226284_e_(false);p.func_184611_a(Hand.MAIN_HAND,ItemStack.field_190927_a);}
            Crates.Storage b=(Crates.Storage)w.func_175625_s(spot);
            ok(b.inv.getSlots()==351&&b.inv.getStackInSlot(0).func_77973_b()==item(AA+"canola"),"原位升级");
            b.inv.setStackInSlot(350,stack("minecraft:diamond"));call(b,"open",p,2);return;
        }
        clear(w,spot);p.func_184611_a(Hand.MAIN_HAND,ItemStack.field_190927_a);
        if(t==105){
            TileEntityCoalGenerator c=(TileEntityCoalGenerator)place(w,spot,"coal_generator");
            ItemStack coal=stack("minecraft:coal");coal.func_190920_e(8);c.inv.setStackInSlot(0,coal);
        }else if(t==160){
            TileEntityCrusher c=(TileEntityCrusher)place(w,spot,"crusher_double");
            c.storage.setEnergyStored(35000);c.inv.setStackInSlot(0,stack("minecraft:iron_ore"));c.inv.setStackInSlot(3,stack("minecraft:bone"));
        }else if(t==212){
            TileEntityCanolaPress c=(TileEntityCanolaPress)place(w,spot,"canola_press");c.storage.setEnergyStored(32000);
            ItemStack seeds=aa("canola");seeds.func_190920_e(16);c.inv.setStackInSlot(0,seeds);
        }else if(t==264){
            Crates.Storage c=(Crates.Storage)place(w,spot,"medium_crate");
            int i=0;for(String id:new String[]{"canola","black_quartz","restonia_crystal","iron_casing","coal_generator","crusher","atomic_reconstructor","laser_wrench","pizza","knife","basic_coil","canola_press","booklet"})c.inv.setStackInSlot(i++,aa(id));
        }else if(t==370){
            Workshop.Machine c=(Workshop.Machine)place(w,spot,"item_repairer");
            c.energy.setEnergyStored(235000);
            ItemStack tool=stack("minecraft:diamond_pickaxe");tool.func_196085_b(670);c.inv.setStackInSlot(0,tool);
        }else if(t==425){
            Inputter.Node route=(Inputter.Node)place(w,spot,"inputter_advanced");
            route.pull.samples.setStackInSlot(0,aa("black_quartz"));route.push.samples.setStackInSlot(11,aa("canola"));
            route.inv.setStackInSlot(0,aa("black_quartz"));route.pull.end=117;
        }else if(t==625||t==685){
            TileEntityPhantomPlacer machine=(TileEntityPhantomPlacer)place(w,spot,t==625?"phantom_placer":"phantom_breaker");
            machine.inv.setStackInSlot(4,stack(t==625?"minecraft:oak_planks":"minecraft:dirt"));
        }else if(t==495){
            place(w,spot,"smiley_cloud");
        }else if(t==555){
            place(w,spot,"booklet_stand");
            block(AA+"booklet_stand").func_180633_a(w,spot,w.func_180495_p(spot),p,aa("booklet_stand"));
        }else return;
        interact(w,spot,p);
    }
    private static final String[] JEI_PATHS={"crushing","coffee","pressing","fermenting_jei","laser_jei","empowerer_jei","booklet"};
    private static final int[] JEI_RECIPES={44,8,1,1,26,25,76};
    private static int jeiChapter=-1;
    private static Object jeiRuntime()throws Exception{
        Object runtime=read(Class.forName("de.ellpeck.actuallyadditions.mod.jurassic.JeiPages"),"runtime");
        ok(runtime!=null,"JEI 客户端尚未就绪");
        return runtime;
    }
    private static void jeiCounts()throws Exception{
        Class<?> pages=Class.forName("de.ellpeck.actuallyadditions.mod.jurassic.JeiPages");
        for(int i=0;i<JEI_PATHS.length;i++){
            int[] n=(int[])call(pages,"status",JEI_PATHS[i]);
            ok(n[0]>=JEI_RECIPES[i]&&n[1]>=(i==0?2:1),"JEI "+JEI_PATHS[i]+" 配方 "+n[0]+" 机器 "+n[1]);
        }
        for(String alias:new String[]{"drill_white","drill_upgrade_five_by_five","small_crate","lamp_blue","advanced_ring_of_haste","laser_wrench"}){
            int[] n=(int[])call(pages,"lookup",aa(alias));
            ok(n[0]>0&&n[1]>0,"手册用途和配方索引 "+alias+" "+n[0]+"/"+n[1]);
        }
        for(String ingredient:new String[]{"minecraft:apple","minecraft:wheat_seeds",AA+"rice",AA+"coffee_cup"}){
            int count=(int)call(pages,"mashPages",stack(ingredient));
            ok(count==(ingredient.endsWith("coffee_cup")?0:1),"JEI 食物泥用途 "+ingredient+" 数量 "+count);
        }
    }
    private static void jeiShot(Minecraft mc,String name){
        ScreenShotHelper.func_148259_a(mc.field_71412_D,"QA-aa-jei-"+name+".png",mc.func_228018_at_().func_198109_k(),mc.func_228018_at_().func_198091_l(),mc.func_147110_a(),msg->System.out.println("JC_QA AA "+msg.getString()));
    }
    private static Object jeiLayout(Minecraft mc,int i)throws Exception{
        Screen screen=mc.field_71462_r;
        ok(screen==call(jeiRuntime(),"getRecipesGui"),"JEI 未打开 "+JEI_PATHS[i]+" "+screen);
        java.util.List<?> layouts=(java.util.List<?>)read(screen,"recipeLayouts");
        ok(!layouts.isEmpty(),"配方区域为空 "+JEI_PATHS[i]);
        Object layout=layouts.get(0);
        Object category=call(layout,"getRecipeCategory");
        ok(new ResourceLocation(AA+JEI_PATHS[i]).equals(call(category,"getUid")),"分类不匹配 "+call(category,"getUid"));
        ok(call(category,"getIcon")!=null&&call(layout,"getRecipe")!=null,"缺少图标或配方 "+JEI_PATHS[i]);
        return layout;
    }
    private static java.util.Map<?,?> jeiSlots(Object layout,String group,int minimum)throws Exception{
        java.util.Map<?,?> slots=(java.util.Map<?,?>)call(call(layout,group),"getGuiIngredients");
        ok(slots.size()>=minimum,"可查询的槽位 "+group+" "+slots.size()+"/"+minimum);
        for(int n=0;n<minimum;n++){
            Object entry=slots.get(n);
            ok(entry!=null&&!((java.util.List<?>)call(entry,"getAllIngredients")).isEmpty(),group+" 空槽 "+n);
        }
        return slots;
    }
    private static void jeiBook(Minecraft mc,int i)throws Exception{
        Screen book=mc.field_71462_r;
        ok(book!=null&&book.getClass().getSimpleName().equals("Handbook"),"配方说明未打开 "+book);
        if(i==6)ok((boolean)read(book,"archive")&&(int)read(book,"chapter")==jeiChapter&&jeiChapter>=0,"原书章节 "+jeiChapter);
        else ok(read(book,"current")==item(AA+new String[]{"crusher","coffee_machine","canola_press","fermenting_barrel","atomic_reconstructor","empowerer"}[i]),"机器说明页 "+JEI_PATHS[i]);
        jeiShot(mc,JEI_PATHS[i]+"-book");
        book.func_231046_a_(256,0,0);
        jeiLayout(mc,i);
    }
    // 真实打开 7 个分类，检查 JEI 渲染后的槽位，走按钮打开手册并按 Esc 返回。
    private static void inspectJei(Minecraft mc,int t)throws Exception{
        if(t==340){jeiBook(mc,6);return;}
        if(t==360){jeiLayout(mc,6);mc.field_71462_r.func_231175_as__();return;}
        if(t==380){ok(mc.field_71462_r==null,"退出 JEI 后仍有界面 "+mc.field_71462_r);return;}
        int i=(t-60)/40;
        if(i<0||i>=JEI_PATHS.length)throw new AssertionError("JEI 未约定的时刻 "+t);
        if((t-60)%40==0){
            if(i==0){jeiChapter=-1;jeiCounts();}
            if(i>=1)jeiBook(mc,i-1);
            call(call(jeiRuntime(),"getRecipesGui"),"showCategories",java.util.Collections.singletonList(new ResourceLocation(AA+JEI_PATHS[i])));
            return;
        }
        Object layout=jeiLayout(mc,i);
        jeiShot(mc,JEI_PATHS[i]);
        java.util.Map<?,?> items=jeiSlots(layout,"getItemStacks",new int[]{2,4,1,0,3,6,1}[i]);
        java.util.Map<?,?> fluids=jeiSlots(layout,"getFluidStacks",new int[]{0,1,1,2,0,0,0}[i]);
        if(i==1){
            ItemStack beans=(ItemStack)call(items.get(0),"getDisplayedIngredient");
            ItemStack drink=(ItemStack)call(items.get(3),"getDisplayedIngredient");
            net.minecraftforge.fluids.FluidStack water=(net.minecraftforge.fluids.FluidStack)call(fluids.get(0),"getDisplayedIngredient");
            ok(beans.func_77973_b()==item(AA+"coffee_beans")&&beans.func_190916_E()==8&&drink.func_77973_b()==item(AA+"coffee_cup")&&water.getAmount()==500,"咖啡机配方用量");
        }
        if(i==6)jeiChapter=(int)read(call(layout,"getRecipe"),"index");
        Object bg=call(call(layout,"getRecipeCategory"),"getBackground");
        int x=(int)call(layout,"getPosX")+(int)call(bg,"getWidth")/2;
        int y=(int)call(layout,"getPosY")+(int)call(bg,"getHeight")-8;
        ok(mc.field_71462_r.func_231044_a_(x,y,0),"手册按钮未接收点击 "+JEI_PATHS[i]);
    }
    public static void inspect(Minecraft mc,int t)throws Exception{
        if(t>=3000){inspectJei(mc,t-3000);return;}
        if(t>=2000){inspectMachine(mc,t-2000);return;}
        if(t>=1000){inspectExtra(mc,t-1000);return;}
        if((t==55||t==65)&&mc.field_71462_r==null)mc.field_71439_g.func_184614_ca().func_77957_a(mc.field_71441_e,mc.field_71439_g,Hand.MAIN_HAND);
        if(t==55)return;
        Screen screen=mc.field_71462_r;
        if(t>=625){
            ok(screen!=null&&screen.getClass().getSimpleName().equals("GuiPhantomPlacer"),"幻灵机界面 "+screen);
            Container menu=mc.field_71439_g.field_71070_bA;
            TileEntityPhantomPlacer machine=(TileEntityPhantomPlacer)read(menu,"placer");
            ok(machine.isBreaker==(t==710)&&menu.field_75151_b.size()==45,"幻灵机九个工作槽");
            if(t==650){
                ok(machine.side==0,"默认朝上");
                screen.func_231044_a_((screen.field_230708_k_-176)/2+86,(screen.field_230709_l_-179)/2+84,0);
            }else if(t==675)ok(machine.side==1,"切换朝下 "+machine.side);
            else ok(read(screen,"direction")==null,"破坏器没有放置方向按钮");
            ScreenShotHelper.func_148259_a(mc.field_71412_D,"QA-aa-"+t+".png",mc.func_228018_at_().func_198109_k(),mc.func_228018_at_().func_198091_l(),mc.func_147110_a(),msg->System.out.println("JC_QA AA "+msg.getString()));
            return;
        }
        if(t>=521){
            if(t==521){
                ok(screen!=null&&screen.getClass().getSimpleName().equals("CloudScreen"),"微笑云界面 "+screen);
                for(char letter:"Pink Fluffy Unicloud".toCharArray())ok(screen.func_231042_a_(letter,0),"输入框未接收字符 "+letter);
                ok("Pink Fluffy Unicloud".equals(((net.minecraft.client.gui.widget.TextFieldWidget)read(screen,"name")).func_146179_b()),"保存前名称校验");
                screen.func_231046_a_(257,0,0);
            }else if(t==545){
                Decoration.Mark mark=(Decoration.Mark)mc.field_71441_e.func_175625_s(spot);
                ok(mark!=null&&"Pink Fluffy Unicloud".equals(mark.text)&&mc.field_71441_e.func_180495_p(spot).func_177229_b(Decoration.FLUFFY),"命名与粉色状态同步 "+(mark==null?"无方块":mark.text));
            }else if(t==576){
                ok(screen!=null&&screen.getClass().getSimpleName().equals("Handbook")&&(boolean)read(screen,"editable"),"讲台可保存 "+screen);
                call(screen,"filter","coal_generator");
                screen.func_231044_a_((screen.field_230708_k_-281)/2+135,(screen.field_230709_l_-180)/2+190,0);
            }else if(t==598){
                Decoration.Mark mark=(Decoration.Mark)mc.field_71441_e.func_175625_s(spot);
                ok(mark!=null&&"coal_generator".equals(mark.text),"讲台页面同步 "+(mark==null?"无方块":mark.text));
                mc.func_147108_a(null);
            }
            ScreenShotHelper.func_148259_a(mc.field_71412_D,"QA-aa-"+t+".png",mc.func_228018_at_().func_198109_k(),mc.func_228018_at_().func_198091_l(),mc.func_147110_a(),msg->System.out.println("JC_QA AA "+msg.getString()));
            return;
        }
        String expected=t<=96?"Handbook":t==130?"GuiCoalGenerator":t==185?"CrusherScreen":t==238?"GuiCanolaPress":t==395?"RepairScreen":t>=450?"InputterScreen":"CrateScreen";
        ok(screen!=null&&screen.getClass().getSimpleName().equals(expected),"屏幕 "+screen+" 预期 "+expected);
        if(t<=96)ok((int)call(screen,"pages")>=1,"手册目录");
        if(t>96){
            Container c=mc.field_71439_g.field_71070_bA;
            ok(c.field_75151_b.size()==(t==185?42:t==395?38:t>=450?61:t>=290?153:37),"同步槽数 "+c.field_75151_b.size());
            if(t>=450){
                Inputter.Menu route=(Inputter.Menu)c;
                ok(route.advanced&&route.func_75139_a(1).func_75211_c().func_77973_b()==item(AA+"black_quartz")&&route.func_75139_a(24).func_75211_c().func_77973_b()==item(AA+"canola"),"双侧样品同步");
                if(t==450){
                    ok(route.field(2)==117,"末槽同步");
                    int x=(screen.field_230708_k_-176)/2,y=(screen.field_230709_l_-230)/2;
                    screen.func_231044_a_(x+77,y+96,0);
                    screen.func_231044_a_(x+59,y+131,0);
                    for(char digit:"351".toCharArray())screen.func_231042_a_(digit,0);
                    screen.func_231046_a_(257,0,0);
                    screen.func_231044_a_(x+162,y+11,0);
                }else ok(route.field(0)==1&&route.field(2)==351&&route.field(7)==2,"方向、终点、黑名单同步 "+route.field(0)+"/"+route.field(2)+"/"+route.field(7));
            }
            if(t==395)ok((int)call(c,"energy")>0&&c.func_75139_a(0).func_75211_c().func_77952_i()<670,"客户端修复状态");
            if(t==340)ok((int)read(c,"page")==2&&c.func_75139_a(116).func_75211_c().func_77973_b()==item("minecraft:diamond"),"第三页");
        }
        ScreenShotHelper.func_148259_a(mc.field_71412_D,"QA-aa-"+t+".png",mc.func_228018_at_().func_198109_k(),mc.func_228018_at_().func_198091_l(),mc.func_147110_a(),msg->System.out.println("JC_QA AA "+msg.getString()));
        int bx=(screen.field_230708_k_-281)/2,by=(screen.field_230709_l_-180)/2;
        if(t==65){
            test("AA_WRENCH_SYNC",()->ok(wrenchModeBefore>=0&&WrenchDisplay.mode(mc.field_71439_g)==(wrenchModeBefore+1)%3,"扳手模式客户端同步"));
            test("AA_JEI",ActuallyChecks::jeiCounts);
            test("AA_BOOK_RESUME",()->{
                ok(read(screen,"current")==item(AA+"rice")&&"rice".equals(read(screen,"search"))&&(int)call(screen,"pageKey")==1025,"个人手册应恢复稻米第二个用途及搜索词");
            });
            test("AA_BOOK_HINTS",()->{
                Class<?> hints=Class.forName("de.ellpeck.actuallyadditions.mod.jurassic.ItemHints");
                ok(((String)call(hints,"chapterHint",item(AA+"lamp_blue"),false)).contains("潜行"),"手持手册显示快捷提示");
                ok(((String)call(hints,"chapterHint",item(AA+"lamp_blue"),true)).contains("灯具"),"蓝灯切换到旧书灯具章");
                ok("".equals(call(hints,"chapterHint",item("minecraft:dirt"),true)),"普通方块无快捷查阅提示");
                Class<?> decoration=Class.forName("de.ellpeck.actuallyadditions.mod.jurassic.DecorationClient");
                ok("充能台  第 2 页".equals(call(decoration,"pageLabel",aa("empowerer"),2129)),"讲台章节页码");
                ok(((String)call(decoration,"pageLabel",aa("rice"),1025)).endsWith("用途 2"),"讲台用途页码");
            });
            call(screen,"filter","");
            test("AA_HANDBOOK_USE",()->{
            // 实际按键切页，确认旧版配方和来自标签的多种原料都能查询用途。
            call(screen,"select",item(AA+"mashed_food"),false);
            java.util.List<?> mash=(java.util.List<?>)call(screen,"currentRecipes");
            ok(mash.size()==1,"手册只保留一张同步轮换的食物泥页");
            java.util.List<?> inputs=(java.util.List<?>)call(screen,"inputs",mash.get(0));
            ok(inputs.size()==5&&((Ingredient)inputs.get(4)).test(aa("knife")),"四份原料和一把菜刀");
            for(int n=0;n<4;n++){
                Ingredient food=(Ingredient)inputs.get(n);
                ok(food==inputs.get(0)&&food.test(stack("minecraft:apple"))&&food.test(aa("rice"))&&!food.test(aa("coffee_cup")),"四个材料槽同步且排除咖啡杯");
            }
            call(screen,"select",item(AA+"rice"),false);
            ok(screen.func_231046_a_(85,0,0)&&(boolean)read(screen,"uses"),"U 打开用途页");
            java.util.Set<String> rice=new java.util.HashSet<>();
            for(Object r:(java.util.List<?>)call(screen,"currentRecipes"))rice.add(((IRecipe<?>)r).func_199560_c().toString());
            ok(rice.contains(AA+"rice_paper")&&rice.contains(AA+"rice_dough"),"两种稻米用途 "+rice);
            screen.func_231044_a_(bx+240,by+94,0);
            int usage=(int)call(screen,"pageKey");
            ok(usage==1025,"用途索引 "+usage);
            call(screen,"select",item(AA+"black_quartz"),true);
            screen.func_231046_a_(259,0,0);
            ok(read(screen,"current")==item(AA+"rice")&&(int)call(screen,"pageKey")==usage,"返回保留用途与页码");
            screen.func_231046_a_(82,0,0);
            ok(!(boolean)read(screen,"uses")&&(int)call(screen,"pageKey")==0,"R 返回制作方法");
            call(screen,"select",item(AA+"drill_white"),false);
            screen.func_231044_a_(bx+248,by+15,0);
            ok((boolean)read(screen,"uses")&&((java.util.List<?>)call(screen,"currentRecipes")).size()>=16,"手钻的标签染色用途");
            java.util.Map<?,?> notes=(java.util.Map<?,?>)read(screen,"HELP");
            String drill=String.valueOf(notes.get("drill_white"));
            ok(drill.contains("潜行")&&drill.contains("旗帜")&&String.valueOf(notes.get("drill_upgrade_block_placing")).contains("快捷栏"),"手钻和放置卡说明完整");
            });
            test("AA_ITEM_HINTS",()->{
            ItemStack hinted=aa("drill_white");
            hinted.func_196082_o().func_74778_a("aa_long",String.join("",java.util.Collections.nCopies(1030,"测")));
            CompoundNBT before=hinted.func_77978_p().func_74737_b();
            java.util.List<net.minecraft.util.text.ITextComponent> hints=new java.util.ArrayList<>();
            Class<?> hintType=Class.forName("de.ellpeck.actuallyadditions.mod.jurassic.ItemHints");
            call(hintType,"describe",hinted,hints,false,1000);
            String brief=hints.toString();
            ok(brief.contains("actuallyadditions:drill_white")&&brief.contains("#actuallyadditions:drills")&&brief.contains("Shift")&&!brief.contains("aa_long"),"Ctrl 详细信息 "+brief);
            hints.clear();call(hintType,"describe",hinted,hints,true,1000);
            ok(hints.toString().contains("aa_long")&&hints.toString().contains("另有")&&before.equals(hinted.func_77978_p()),"Ctrl+Shift 长标签截断不改原物品");
            });
            screen.func_231044_a_(bx+240,by+191,0);
            ok((boolean)read(screen,"archive")&&(int)call(screen,"pages")==13,"原手册应有 76 章");
            test("AA_BOOK_ALIASES",()->{
                ok(read(screen,"current")==item(AA+"drill_white")&&(int)read(screen,"chapter")==70,"白色手钻应打开手钻章并保留变种");
                call(screen,"filter","drill_upgrade_five_by_five");
                ok(read(screen,"current")==item(AA+"drill_light_blue"),"按升级卡 ID 找到手钻原章");
                String translated=aa("lamp_blue").func_200301_q().getString();
                call(screen,"filter",translated);
                ok(read(screen,"current")==item(AA+"lamp_green"),"按灯的译名找到彩灯原章 "+translated);
            });
            call(screen,"filter","empowerer");
            ok(read(screen,"current")==item(AA+"empowerer"),"按英文名筛选章节");
            call(screen,"bookmark",7,true);call(screen,"bookmark",6,true);
        }
        if(t==80){
            ok((int)read(screen,"leafCount")>=2,"充能台旧图文");
            screen.func_231044_a_(bx+77+18*7,by+191,0);
            int pages=(int)read(screen,"leafCount");
            for(int i=1;i<pages;i++)screen.func_231046_a_(262,0,0);
            screen.func_231044_a_(bx+77+18*6,by+191,0);
            screen.func_231044_a_(bx+33,by+191,0);
            call(screen,"filter","crusher");
        }
        if(t==96){
            ok(!(boolean)read(screen,"archive")&&read(screen,"current")==item(AA+"crusher"),"跳转本版配方");
            call(screen,"bookmark",7,false);
            ok((boolean)read(screen,"archive")&&read(screen,"current")==item(AA+"empowerer")&&(int)read(screen,"leaf")==0,"客户端书签及网络同步");
            call(screen,"bookmark",6,false);
            ok((int)read(screen,"leaf")>=1,"书签保留插图页");
            call(screen,"bookmark",7,true);call(screen,"bookmark",6,true);
            mc.func_147108_a(null);
        }
    }
}

package local.test;

import static local.test.Checks.*;
import com.mojang.authlib.GameProfile;
import java.util.*;
import local.tinker.*;
import net.minecraft.block.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.model.IBakedModel;
import net.minecraft.entity.*;
import net.minecraft.entity.player.*;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.play.server.SChangeBlockPacket;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import slimeknights.tconstruct.smeltery.block.controller.SmelteryControllerBlock;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import slimeknights.tconstruct.library.materials.MaterialRegistry;
import slimeknights.tconstruct.library.materials.definition.MaterialId;
import slimeknights.tconstruct.library.recipe.partbuilder.Pattern;
import slimeknights.tconstruct.library.tools.context.ToolAttackContext;
import slimeknights.tconstruct.library.tools.definition.PartRequirement;
import slimeknights.tconstruct.library.tools.helper.ToolDamageUtil;
import slimeknights.tconstruct.library.tools.item.ModifiableItem;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;
import slimeknights.tconstruct.library.tools.part.ToolPartItem;
import slimeknights.tconstruct.library.tools.stat.ToolStats;
import slimeknights.tconstruct.tables.tileentity.table.PartBuilderTileEntity;
import slimeknights.tconstruct.tables.tileentity.table.TinkerStationTileEntity;

/** 仅供隔离验证实例。用匠魂的实际配方管理器、装配台和部件制造台计算输出。 */
public final class TinkerChecks {
    static final String J="jurassic_tconstruct:",T="tconstruct:";
    static final String[] TOOLS="frypan battlesign longsword rapier shuriken broadsword shovel mattock excavator lumberaxe".split(" ");
    static final String[] PARTS="pan_head sign_head hand_guard wide_guard cross_guard shovel_head excavator_head knife_blade tough_binding".split(" ");
    static final String[] MATS={"iron","wood","bone","cobalt"};
    static final Hand HAND=Hand.MAIN_HAND;
    static final ItemStack EMPTY=ItemStack.field_190927_a;
    static void run(ServerWorld w,PlayerEntity p) {
        test("TINKER_PARTS",()->parts(w,p));
        test("TINKER_ASSEMBLY",()->assembly(w,p));
        test("TINKER_MATERIALS",()->materials(w,p));
        test("TINKER_MATERIAL_SWAP",()->materialSwap(w,p));
        test("TINKER_MATERIAL_HIT",()->materialHit(w,p));
        test("TINKER_MATERIAL_FIELD",()->materialField(w,p));
        test("TINKER_SMELTERY",()->smeltery(w,p));
        test("TINKER_OLD_ALLOYS",()->foundry(w,p));
        test("TINKER_FURNACE_RECIPES",()->furnaceRecipes(w));
        test("TINKER_FURNACE",()->furnace(w,p));
        test("TINKER_SHARDS",()->shardMolds(w,p));
        test("TINKER_UPGRADE_REPAIR",()->upgrade(w,p));
        test("TINKER_OLD_UPGRADES",()->oldUpgrades(w,p));
        test("TINKER_EXPANDER",()->expand(w,p));
        test("TINKER_LAPIS",()->lapis(w,p));
        test("TINKER_CLAY_CASTS",()->clay(w,p));
        test("TINKER_BOUNCE",()->bounce(w,p));
        test("TINKER_WORKSHOP_RECIPES",()->workshopRecipes(w));
        test("TINKER_WORKSHOP",()->workshop(w,p));
        test("TINKER_ROADS",()->roads(w,p));
        test("TINKER_GADGETS",()->implementsOld(w,p));
        test("TINKER_DRYING",()->drying(w,p));
        test("TINKER_RACK",()->rack(w,p));
        test("TINKER_SWORDS",()->swords(w,p));
        test("TINKER_FRYING_PAN",()->pan(w,p));
        test("TINKER_BATTLESIGN",()->sign(w,p));
        test("TINKER_SHURIKEN",()->shuriken(w,p));
    }
    static void parts(ServerWorld w,PlayerEntity p) {
        for(String name:PARTS) {
            ok(item(J+name) instanceof ToolPartItem,name+" 未注册官方部件");
            for(String suffix:new String[]{"_cast","_sand_cast","_red_sand_cast"})
                ok(item(J+name+suffix)!=null && item(J+name+suffix)!=Items.field_190931_a,"铸模缺失 "+name+suffix);
            for(String path:new String[]{"tools/parts/builder/$","tools/parts/casting/$_gold_cast",
                "tools/parts/casting/$_sand_cast","tools/parts/casting/$_composite",
                "smeltery/casts/gold_casts/$","smeltery/casts/sand_casts/$","smeltery/casts/red_sand_casts/$"})
                ok(w.func_199532_z().func_215367_a(new ResourceLocation(J+path.replace("$",name))).isPresent(),"未载入 "+path+" "+name);
            PartBuilderTileEntity table=new PartBuilderTileEntity();
            table.func_70299_a(0,new ItemStack(item("minecraft:oak_planks"),10));
            table.func_70299_a(1,stack(T+"pattern"));
            table.func_226984_a_(w,p.func_233580_cy_());
            table.selectRecipe(new Pattern(J+name));
            ok(table.calcResult(p).func_77973_b()==item(J+name),"部件台不能用橡木制作 "+name);
        }
    }
    static ItemStack[] components(String name) {
        ModifiableItem tool=(ModifiableItem)item(J+name);
        List<PartRequirement> parts=tool.getToolDefinition().getData().getParts();
        ok(!parts.isEmpty() && parts.size()<=4,"工作站部件列表 "+name);
        ItemStack[] result=new ItemStack[parts.size()];
        for(int i=0;i<parts.size();i++) {
            result[i]=parts.get(i).getPart().withMaterial(MaterialRegistry.getMaterial(new MaterialId(T+MATS[i])));
            ok(!result[i].func_190926_b(),"无法选用材料 "+name+" "+MATS[i]);
        }
        return result;
    }
    static ItemStack assemble(ServerWorld w,PlayerEntity p,ItemStack tool,ItemStack... ingredients) {
        // 先在离线工作台上填槽，再挂接世界查询配方，杜绝无对应客户端方块的测试同步报文。
        TinkerStationTileEntity station=new TinkerStationTileEntity();
        station.func_70299_a(0,tool);
        for(int i=0;i<ingredients.length;i++)station.func_70299_a(1+i,ingredients[i]);
        station.func_226984_a_(w,p.func_233580_cy_());
        return station.calcResult(p);
    }
    static ItemStack build(ServerWorld w,PlayerEntity p,String name) {
        ItemStack result=assemble(w,p,EMPTY,components(name));
        ok(!result.func_190926_b() && result.func_77973_b()==item(J+name),"组装结果 "+name+" = "+result);
        return result;
    }
    static void assembly(ServerWorld w,PlayerEntity p) {
        for(String name:TOOLS) {
            ItemStack stack=build(w,p,name);
            ToolStack tool=ToolStack.from(stack);
            ok(!tool.isBroken() && tool.getStats().getInt(ToolStats.DURABILITY)>1,"耐久 "+name);
            ok(tool.getStats().getFloat(ToolStats.ATTACK_DAMAGE)>0,"攻击力 "+name);
            for(int i=0;i<components(name).length;i++)
                ok(tool.getMaterials().getMaterial(i).getIdentifier().toString().equals(T+MATS[i]),"组装材料顺序 "+name+" "+i);
        }
    }
    static void materials(ServerWorld w,PlayerEntity p) {
        String[][] checks={
            {"cactus","minecraft:cactus","prickly"},{"obsidian","minecraft:obsidian","duritos"},
            {"prismarine","minecraft:prismarine","jagged"},{"endstone","minecraft:end_stone","alien"},
            {"paper","minecraft:paper","writable"},{"sponge","minecraft:sponge","squeaky"},
            {"firewood",T+"blazewood","autosmelt"},{"knightslime",T+"knightslime_ingot","crumbling"},
            {"slime",T+"earth_slime_crystal","slimey_green"},{"blueslime",T+"sky_slime_crystal","slimey_blue"},
            {"magmaslime",J+"magma_slime_crystal","superheat"},{"netherrack","minecraft:netherrack","aridiculous"},
            {"ardite",J+"ardite_ingot","stonebound"}
        };
        for(String[] pair:checks) {
            ToolPartItem head=(ToolPartItem)item(J+"pan_head");
            ItemStack part=head.withMaterial(MaterialRegistry.getMaterial(new MaterialId(J+pair[0])));
            if(!pair[0].equals("ardite")) {
                PartBuilderTileEntity table=new PartBuilderTileEntity();
                table.func_70299_a(0,new ItemStack(item(pair[1]),16));
                table.func_70299_a(1,stack(T+"pattern"));
                table.func_226984_a_(w,p.func_233580_cy_());
                table.selectRecipe(new Pattern(J+"pan_head"));
                part=table.calcResult(p);
            }
            ok(part.func_77973_b()==head,"无法制件 "+pair[0]);
            ItemStack tool=assemble(w,p,EMPTY,part,components("frypan")[1]);
            ok(tool.func_77973_b()==item(J+"frypan"),"不能组装平底锅 "+pair[0]);
            ToolStack info=ToolStack.from(tool);
            ok(info.getMaterials().getMaterial(0).getIdentifier().toString().equals(J+pair[0]),"实际材质 "+pair[0]);
            ok(info.getModifierList().stream().anyMatch(m->m.getModifier().getRegistryName().func_110623_a().equals(pair[2])),"头部特性 "+pair[0]);
            if(pair[0].equals("paper"))ok(info.getFreeUpgrades()>=5,"纸头可书写额外两槽");
            if(pair[0].equals("magmaslime")) {
                LivingEntity golem=(LivingEntity)make("minecraft:iron_golem",w);
                golem.func_70015_d(4);
                ToolAttackContext c=new ToolAttackContext(p,p,HAND,golem,golem,false,1,false);
                float damage=10;
                for(slimeknights.tconstruct.library.modifiers.ModifierEntry m:info.getModifierList())
                    damage=m.getModifier().getEntityDamage(info,m.getLevel(),c,10,damage);
                ok(damage>13,"过热特性伤害");
                golem.func_70106_y();
            }
        }
    }
    static OldMaterialTraits oldTraits(ToolStack tool){
        return (OldMaterialTraits)tool.getModifierList().stream().map(m->m.getModifier())
            .filter(m->m instanceof OldMaterialTraits).findFirst().orElseThrow(AssertionError::new);
    }
    static void swap(ToolStack tool,int index,String name){
        String id=(name.contains(":")?"":T)+name;
        tool.replaceMaterial(index,MaterialRegistry.getMaterial(new MaterialId(id)));
        ok(tool.getMaterial(index).getIdentifier().toString().equals(id),"已更换部件 "+id);
    }
    static void materialSwap(ServerWorld w,PlayerEntity p){
        ItemStack weapon=build(w,p,"longsword");
        ToolStack tool=ToolStack.from(weapon);
        OldMaterialTraits m=oldTraits(tool);
        int expected=OldMaterialTraits.part(T+"iron",true)|OldMaterialTraits.part(T+"wood",false)|OldMaterialTraits.part(T+"bone",false);
        ok(expected!=0&&OldMaterialTraits.flags(tool)==expected,"铁刃、木柄和骨护手 "+OldMaterialTraits.flags(tool));
        ok(m.getDescriptionList(tool,1).size()==Integer.bitCount(expected),"显示每项旧特性");
        ok(OldMaterialTraits.flags(ToolStack.from(weapon.func_77946_l()))==expected,"物品复制后保留派生数据");
        swap(tool,1,"iron");swap(tool,2,"iron");
        ok(OldMaterialTraits.flags(tool)==OldMaterialTraits.part(T+"iron",true),"同材料不重复叠加磁力");
        swap(tool,0,"stone");swap(tool,1,"stone");swap(tool,2,"stone");
        ok(Math.abs(m.getRepairFactor(tool,1,1)-1.05f)<.001,"石制非头部修理加成");
        swap(tool,0,"copper");swap(tool,1,"copper");swap(tool,2,"copper");
        ok(OldMaterialTraits.flags(tool)==OldMaterialTraits.part(T+"copper",true)&&m.getRepairFactor(tool,1,1)==1,"替换后移除石制加成");
        // 兼容金属可能被官方条件禁用，不为不可用材料创建虚假部件。
        for(String id:new String[]{"iron","copper","wood","stone","bone","flint","manyullyn","cobalt","pig_iron","lead","bronze","steel","electrum"}){
            if(!MaterialRegistry.getMaterial(new MaterialId(T+id)).getIdentifier().toString().equals(T+id))continue;
            swap(tool,0,id);swap(tool,1,id);swap(tool,2,id);
            ok(OldMaterialTraits.flags(tool)!=0,"同名材料的旧式特性 "+id);
        }
        for(int i=0;i<3;i++)swap(tool,i,J+"cactus");
        ok(OldMaterialTraits.flags(tool)==0,"仙人掌使用原独有特性，不附着前一种材料的旧特性");
        for(String name:TOOLS)ok(mod(build(w,p,name),J+"old_materials")==1,"每种旧工具只有一份材料效果 "+name);
    }
    static void materialHit(ServerWorld w,PlayerEntity p){
        ToolStack tool=ToolStack.from(build(w,p,"frypan"));
        OldMaterialTraits m=oldTraits(tool);
        LivingEntity target=(LivingEntity)make("minecraft:cow",w),actor=(LivingEntity)make("minecraft:iron_golem",w);
        ToolAttackContext ctx=new ToolAttackContext(actor,null,HAND,target,target,false,1,false);
        swap(tool,0,"flint");swap(tool,1,"manyullyn");
        ok(Math.abs(m.getEntityDamage(tool,1,ctx,10,10)-16)<.001,"燧石头对无甲加一、玛玉灵柄对满血加五");
        target.func_70606_j(target.func_110138_aP()-1);
        ok(Math.abs(m.getEntityDamage(tool,1,ctx,10,10)-11)<.001,"冷血不对受伤目标生效");
        swap(tool,0,"bone");swap(tool,1,"iron");
        for(int i=0;i<9;i++)m.afterEntityHit(tool,1,ctx,3);
        ok(Math.abs(m.getEntityDamage(tool,1,ctx,10,10)-11.8)<.001,"骨片额外伤害六层封顶");
        net.minecraft.potion.EffectInstance lodged=target.func_70660_b(ForgeRegistries.POTIONS.getValue(new ResourceLocation(J+"bone_splinter")));
        ok(lodged!=null&&lodged.func_76459_b()==40&&lodged.func_76458_c()==5,"骨片保留两秒");
        if(MaterialRegistry.getMaterial(new MaterialId(T+"lead")).getIdentifier().toString().equals(T+"lead")){
            swap(tool,0,"lead");m.afterEntityHit(tool,1,ctx,3);
            ok(target.func_70660_b(net.minecraft.potion.Effects.field_76436_u).func_76459_b()==101,"铅中毒时长");
        }
        if(MaterialRegistry.getMaterial(new MaterialId(T+"steel")).getIdentifier().toString().equals(T+"steel")){
            swap(tool,0,"steel");m.afterEntityHit(tool,1,ctx,3);
            net.minecraft.potion.Effect bleed=ForgeRegistries.POTIONS.getValue(new ResourceLocation(J+"steel_bleeding"));
            ok(target.func_70660_b(bleed).func_76459_b()==121&&bleed.func_76397_a(120,0)&&!bleed.func_76397_a(119,0),"钢刃流血每十五刻");
        }
    }
    static void materialField(ServerWorld w,PlayerEntity p){
        ItemStack stack=build(w,p,"shovel");ToolStack tool=ToolStack.from(stack);
        OldMaterialTraits m=oldTraits(tool);
        LivingEntity actor=(LivingEntity)make("minecraft:iron_golem",w);
        actor.func_70012_b(p.func_226277_ct_(),251,p.func_226281_cx_(),0,0);
        swap(tool,1,"iron");
        slimeknights.tconstruct.library.tools.context.ToolHarvestContext harvest=
            new slimeknights.tconstruct.library.tools.context.ToolHarvestContext(w,actor,Blocks.field_150346_d.func_176223_P(),actor.func_233580_cy_(),Direction.UP,true,true);
        m.afterBlockBreak(tool,1,harvest);
        net.minecraft.potion.Effect magnet=ForgeRegistries.POTIONS.getValue(new ResourceLocation(J+"iron_magnet"));
        net.minecraft.potion.EffectInstance active=actor.func_70660_b(magnet);
        ok(active!=null&&active.func_76459_b()==30&&active.func_76458_c()==2&&magnet.func_76397_a(30,2)&&!magnet.func_76397_a(29,2),"铁制工具头磁力二级");
        net.minecraft.entity.item.ItemEntity testItem=new net.minecraft.entity.item.ItemEntity(w,actor.func_226277_ct_()+2.3,251,actor.func_226281_cx_(),new ItemStack(Items.field_151055_y));
        testItem.func_213293_j(0,0,0);
        ok(w.func_217376_c(testItem),"放置磁力测试掉落物");
        try{
            magnet.func_76394_a(actor,2);
            ok(Math.abs(testItem.func_213322_ci().field_72450_a+.07)<.001,"吸向持有者");
        }finally{testItem.func_70106_y();}
        swap(tool,0,"cobalt");
        for(int n=0;n<36;n++)m.afterBlockBreak(tool,1,harvest);
        net.minecraft.potion.EffectInstance boost=actor.func_70660_b(ForgeRegistries.POTIONS.getValue(new ResourceLocation(J+"cobalt_momentum")));
        ok(boost!=null&&boost.func_76458_c()==32,"连续采掘提速上限");
    }
    static Object recipe(ServerWorld w,String path){
        return w.func_199532_z().func_215367_a(new ResourceLocation(J+path)).orElseThrow(()->new AssertionError("冶炼配方缺失 "+path));
    }
    static void smeltery(ServerWorld w,PlayerEntity p){
        net.minecraft.inventory.Inventory ore=new net.minecraft.inventory.Inventory(stack(J+"ardite_ore"));
        ok(!w.func_199532_z().func_215371_a(net.minecraft.item.crafting.IRecipeType.field_222150_b,ore,w).isPresent(),"旧包启用冶炼炉时阿迪特矿不能放进普通熔炉");
        ok(block(J+"ardite_ore")!=null && item(J+"ardite_ingot")!=null,"阿迪特矿石和锭");
        ok(net.minecraftforge.registries.ForgeRegistries.FEATURES.containsKey(new ResourceLocation(J+"ardite")),"阿迪特生成器");
        for(String name:new String[]{"ardite","knightslime","obsidian"}){
            slimeknights.tconstruct.library.recipe.casting.material.MaterialFluidRecipe cast=
                (slimeknights.tconstruct.library.recipe.casting.material.MaterialFluidRecipe)recipe(w,"tools/materials/casting/"+name);
            ok(cast.getOutput().getIdentifier().toString().equals(J+name),"浇铸材料 "+name);
            net.minecraft.fluid.Fluid fluid=net.minecraftforge.registries.ForgeRegistries.FLUIDS.getValue(new ResourceLocation((name.equals("ardite")?J:T)+"molten_"+name));
            ok(!cast.getFluids().isEmpty() && cast.getFluidAmount(fluid)==(name.equals("obsidian")?1000:144),"浇铸流体用量 "+name);
            recipe(w,"tools/materials/melting/"+name);
        }
        for(String name:new String[]{"knightslime","manyullyn"}){
            slimeknights.tconstruct.library.recipe.alloying.AlloyRecipe alloy=
                (slimeknights.tconstruct.library.recipe.alloying.AlloyRecipe)recipe(w,"smeltery/alloys/"+name);
            ok(alloy.getOutput().getFluid().getRegistryName().toString().equals(T+"molten_"+name),"合金产物 "+name);
            ok(alloy.getDisplayInputs().size()==(name.equals("knightslime")?3:2) && alloy.getDisplayInputs().stream().noneMatch(List::isEmpty),"合金材料 "+name);
        }
        for(String type:new String[]{"melting/metal/ardite/ore","casting/metal/ardite/ingot_gold_cast","casting/metal/ardite/ingot_sand_cast",
            "casting/metal/ardite/block","melting/metal/ardite/block"})recipe(w,"smeltery/"+type);
        for(String color:new String[]{"green","blue","magma"}){recipe(w,"mud/"+color);recipe(w,"mud/"+color+"_crystal");}
    }
    static void upgrade(ServerWorld w,PlayerEntity p) {
        for(String name:TOOLS) {
            ItemStack base=build(w,p,name), upgraded=assemble(w,p,base,stack("minecraft:diamond"));
            ok(upgraded.func_77973_b()==base.func_77973_b() && upgraded.func_77958_k()>base.func_77958_k(),"钻石强化 "+name);
            ToolDamageUtil.directDamage(ToolStack.from(upgraded),5,null,upgraded);
            int before=ToolDamageUtil.getCurrentDamage(upgraded);
            ok(before>0,"强化后损耗 "+name);
            ItemStack repaired=assemble(w,p,upgraded,stack("minecraft:iron_ingot"));
            ok(repaired.func_77973_b()==base.func_77973_b() && ToolDamageUtil.getCurrentDamage(repaired)<before,"铁锭修理 "+name);
        }
    }
    static int mod(ItemStack stack,String name){
        return ToolStack.from(stack).getModifierList().stream()
            .filter(m->m.getModifier().getRegistryName().toString().equals(name))
            .mapToInt(slimeknights.tconstruct.library.modifiers.ModifierEntry::getLevel).sum();
    }
    static void oldUpgrades(ServerWorld w,PlayerEntity p){
        ItemStack sword=build(w,p,"longsword"),shovel=build(w,p,"shovel");
        ok(mod(assemble(w,p,sword,stack("minecraft:ender_pearl"),stack("minecraft:obsidian")),T+"severing")==1,"末影珍珠斩首");
        ok(mod(assemble(w,p,sword,stack("minecraft:nether_star")),T+"soulbound")==1,"下界之星绑定");
        ok(mod(assemble(w,p,sword,stack(T+"necrotic_bone")),T+"necrotic")==1,"凋零骨吸血");
        ok(mod(assemble(w,p,sword,stack("minecraft:piston")),T+"knockback")==1,"活塞击退");
        ok(mod(assemble(w,p,sword,stack(J+"consecrated_soil")),T+"smite")==1,"神圣土亡灵杀手");
        ok(mod(assemble(w,p,sword,stack(J+"reinforcement")),J+"reinforced")==1,"黑曜石加固板");
        ok(mod(assemble(w,p,shovel,stack(T+"silky_jewel")),T+"silky")==1,"丝滑宝石");
        ItemStack kit=((slimeknights.tconstruct.library.tools.part.IMaterialItem)item(T+"repair_kit")).withMaterial(MaterialRegistry.getMaterial(new MaterialId(J+"ardite")));
        ItemStack hardened=assemble(w,p,shovel,kit,stack("minecraft:flint"));
        ok(hardened.func_77973_b()==item(J+"shovel") && mod(hardened,J+"fortify")==1,"磨锐配方");
        ok(ToolStack.from(hardened).getStats().getInt(ToolStats.HARVEST_LEVEL)==4,"阿迪特套件提升采掘等级");
        ok(ToolStack.from(hardened).getFreeUpgrades()==ToolStack.from(shovel).getFreeUpgrades(),"磨锐不扣升级槽");
        LivingEntity undead=(LivingEntity)make("minecraft:zombie",w);
        undead.func_70606_j(10);
        block(J+"graveyard_soil").func_176199_a(w,p.func_233580_cy_(),undead);
        ok(undead.func_110143_aJ()>10,"墓地土治疗亡灵");
        block(J+"consecrated_soil").func_176199_a(w,p.func_233580_cy_(),undead);
        ok(undead.func_110143_aJ()<=10 && undead.func_70027_ad(),"神圣土灼烧亡灵");
        undead.func_70106_y();
    }
    /** 在当前区块内避开遗留设施、液体与实体，确保连锁采掘不会碰到其他测试场地。 */
    static BlockPos freeSite(ServerWorld w,PlayerEntity p,String scene){
        BlockPos origin=p.func_233580_cy_(),last=origin;
        int west=origin.func_177958_n()&~15,north=origin.func_177952_p()&~15;
        String reason="无匹配区块";
        for(int y:new int[]{249,240,232,224,216,208,200,192,184,176,168,160})
            for(int ox:new int[]{8,3,12})for(int oz:new int[]{8,3,12}){
                BlockPos c=new BlockPos(west+ox,y,north+oz);
                last=c;
                if(!w.isAreaLoaded(c,3)){reason="未加载";continue;}
                if(!w.func_217357_a(Entity.class,new AxisAlignedBB(c).func_186662_g(2.75)).isEmpty()){reason="有实体";continue;}
                boolean empty=true;
                for(int ix=-2;ix<=2&&empty;ix++)for(int iz=-2;iz<=2&&empty;iz++)for(int iy=-2;iy<=2;iy++){
                    BlockPos at=c.func_177982_a(ix,iy,iz);
                    if(!w.func_175723_af().func_177746_a(at)||!w.func_175623_d(at)||!w.func_204610_c(at).func_206888_e()){
                        last=at;reason=w.func_180495_p(at).toString();empty=false;break;
                    }
                }
                if(empty)return c;
            }
        throw new AssertionError(scene+" 未找到净空，玩家 "+origin+"，最后尝试 "+last+"，原因 "+reason);
    }
    static void expand(ServerWorld w,PlayerEntity p){
        ItemStack shovel=build(w,p,"shovel");
        ItemStack wide=assemble(w,p,shovel,stack(J+"expander_w")),tall=assemble(w,p,shovel,stack(J+"expander_h"));
        ok(mod(wide,J+"harvest_width")==1 && mod(tall,J+"harvest_height")==1,"两种扩展件组装");
        FakePlayer user=wearer(w,p);
        user.func_184611_a(HAND,wide);
        BlockPos center=freeSite(w,p,"扩展件");
        user.func_70012_b(center.func_177958_n()+.5,center.func_177956_o(),center.func_177952_p()-1.5,0,0);
        BlockState dirt=block("minecraft:dirt").func_176223_P();
        BlockPos up=center.func_177984_a(),right=center.func_177972_a(Direction.NORTH.func_176746_e());
        ok(w.func_175623_d(up) && w.func_175623_d(right),"扩展件试验区净空 "+center);
        try {
            w.func_175656_a(up,dirt);w.func_175656_a(right,dirt);
            slimeknights.tconstruct.library.tools.context.ToolHarvestContext ctx=
                new slimeknights.tconstruct.library.tools.context.ToolHarvestContext(w,user,dirt,center,Direction.NORTH,true,true);
            LegacyUpgrades.WIDTH.get().finishBreakingBlocks(ToolStack.from(wide),1,ctx);
            ok(w.func_175623_d(right)&&!w.func_175623_d(up),"横向只扩一列");
            user.func_184611_a(HAND,tall);
            LegacyUpgrades.HEIGHT.get().finishBreakingBlocks(ToolStack.from(tall),1,ctx);
            ok(w.func_175623_d(up),"纵向增加一行");
        } finally {
            w.func_175656_a(up,Blocks.field_150350_a.func_176223_P());
            w.func_175656_a(right,Blocks.field_150350_a.func_176223_P());
        }
    }
    static void lapis(ServerWorld w,PlayerEntity p) {
        ItemStack sword=build(w,p,"longsword");
        int slots=ToolStack.from(sword).getFreeUpgrades();
        ItemStack first=assemble(w,p,sword,new ItemStack(Items.field_196128_bn,60));
        ok(first.func_77973_b()==sword.func_77973_b() && mod(first,J+"luck")==1,"60 颗青金石开启时运");
        ok(ToolStack.from(first).getFreeUpgrades()==slots-1,"青金石时运只扣一个升级槽");
        ok(LegacyLuck.LUCK.get().getLootingValue(ToolStack.from(first),1,p,null,null,0)==1,"时运一级");
        ItemStack second=assemble(w,p,first,new ItemStack(item("minecraft:lapis_block"),13),new ItemStack(Items.field_196128_bn,3));
        ok(LegacyLuck.LUCK.get().getLootingValue(ToolStack.from(second),1,p,null,null,0)==2,"累计 180 点时运二级");
        TinkerStationTileEntity table=new TinkerStationTileEntity();
        table.func_70299_a(0,second);table.func_70299_a(1,new ItemStack(item("minecraft:lapis_block"),25));
        slimeknights.tconstruct.tables.tileentity.table.crafting.TinkerStationInventoryWrapper input=
            new slimeknights.tconstruct.tables.tileentity.table.crafting.TinkerStationInventoryWrapper(table);
        LegacyLuck.Recipe formula=(LegacyLuck.Recipe)recipe(w,"upgrades/lapis");
        ItemStack third=formula.getCraftingResult(input);
        formula.updateInputs(third,input);
        ok(input.getInput(0).func_190916_E()==5,"最多消耗 20 块");
        ok(LegacyLuck.LUCK.get().getLootingValue(ToolStack.from(third),1,p,null,null,0)==3,"累计 360 点时运三级");
        ok(ToolStack.from(third).getFreeUpgrades()==slots-1,"后续升级免槽");
        ok(assemble(w,p,third,stack("minecraft:lapis_lazuli")).func_190926_b(),"满级后不能继续扣料");
    }
    static ItemStack craftGrid(ServerWorld w,String path,String expected,int count,String... slots) {
        net.minecraft.inventory.container.Container menu=new net.minecraft.inventory.container.Container(null,-1) {
            @Override public boolean func_75145_c(PlayerEntity player){return true;}
        };
        net.minecraft.inventory.CraftingInventory inv=new net.minecraft.inventory.CraftingInventory(menu,3,3);
        for(int n=0;n<slots.length;n++)if(!slots[n].isEmpty())inv.func_70299_a(n,stack(slots[n]));
        net.minecraft.item.crafting.ICraftingRecipe r=(net.minecraft.item.crafting.ICraftingRecipe)recipe(w,"gadgets/"+path);
        ok(r.func_77569_a(inv,w),"旧配方不接受实际输入 "+path+" "+Arrays.toString(slots));
        ItemStack result=r.func_77572_b(inv);
        ok(result.func_77973_b()==item(expected)&&result.func_190916_E()==count,"成品或产量错误 "+path);
        return result;
    }
    static final class Pour implements slimeknights.tconstruct.smeltery.recipe.ICastingInventory {
        final ItemStack cast;
        final net.minecraft.fluid.Fluid fluid;
        Pour(ItemStack stack,String fluid){
            this.cast=stack;
            this.fluid=net.minecraftforge.registries.ForgeRegistries.FLUIDS.getValue(new ResourceLocation(fluid));
        }
        @Override public ItemStack getStack(){return cast;}
        @Override public net.minecraft.fluid.Fluid getFluid(){return fluid;}
    }
    static final class Melt implements slimeknights.tconstruct.library.recipe.melting.IMeltingInventory {
        final ItemStack input;
        Melt(ItemStack stack){input=stack;}
        @Override public ItemStack getStack(){return input;}
        @Override public int getNuggetsPerOre(){return 18;}
    }
    static void verifyMelt(ServerWorld w,ItemStack in,String fluid,int amount){
        Melt inv=new Melt(in);
        slimeknights.tconstruct.library.recipe.melting.IMeltingRecipe recipe=w.func_199532_z().func_215371_a(
            slimeknights.tconstruct.library.recipe.RecipeTypes.MELTING,inv,w).orElseThrow(()->new AssertionError("未找到冶炼入口 "+in));
        net.minecraftforge.fluids.FluidStack output=recipe.getOutput(inv);
        ok(output.getAmount()==amount&&output.getFluid().getRegistryName().toString().equals(fluid),"熔化 "+in+" 得到 "+output.getAmount()+" "+output.getFluid().getRegistryName());
    }
    static ItemStack castLegacy(ServerWorld w,String path,ItemStack cast,String fluid,int amount,boolean single){
        Pour pour=new Pour(cast,fluid);
        slimeknights.tconstruct.library.recipe.casting.ICastingRecipe recipe=(slimeknights.tconstruct.library.recipe.casting.ICastingRecipe)recipe(w,"smeltery/"+path);
        ok(recipe.func_77569_a(pour,w)&&recipe.getFluidAmount(pour)==amount&&recipe.isConsumed()==single,"铸模条件 "+path);
        return recipe.func_77572_b(pour);
    }
    static void furnaceRecipes(ServerWorld w){
        String b=T+"seared_brick",id="workshop/",core="smeltery_controller",out="seared_drain";
        craftGrid(w,id+core,J+core,1,b,b,b,b,"",b,b,b,b);
        craftGrid(w,id+out,J+out,1,b,"",b,b,"",b,b,"",b);
        craftGrid(w,id+"seared_bricks_slab",T+"seared_bricks_slab",1,b,b);
        verifyMelt(w,stack(T+"seared_bricks_slab"),T+"seared_stone",288);
        for(String name:new String[]{core,out}){
            boolean controller=name.equals(core);
            ItemStack old=stack(J+name),modern=stack(T+name);
            ok(old.func_77973_b()!=modern.func_77973_b(),"零铜机器必须保留独立身份 "+name);
            verifyMelt(w,modern,T+"molten_copper",controller?576:288);
            verifyMelt(w,old,T+"seared_stone",controller?1152:864);
            Melt inv=new Melt(old);
            FluidTank products=new FluidTank(4000);
            w.func_199532_z().func_215371_a(slimeknights.tconstruct.library.recipe.RecipeTypes.MELTING,inv,w)
                .get().handleByproducts(inv,products);
            ok(products.getFluidAmount()==0,"旧机器不得附带铜或其他副产物 "+name);
        }
        net.minecraft.inventory.container.Container menu=new net.minecraft.inventory.container.Container(null,-1){
            @Override public boolean func_75145_c(PlayerEntity p){return true;}
        };
        net.minecraft.inventory.CraftingInventory ring=new net.minecraft.inventory.CraftingInventory(menu,3,3);
        for(int i=0;i<9;i++)if(i!=4)ring.func_70299_a(i,stack(b));
        Set<Item> products=new HashSet<>();
        w.func_199532_z().func_215370_b(net.minecraft.item.crafting.IRecipeType.field_222149_a,ring,w)
            .forEach(r->products.add(r.func_77572_b(ring).func_77973_b()));
        ok(products.contains(item(J+core))&&products.contains(item(T+"seared_heater"))&&!products.contains(item(T+core)),"焦黑砖环保留加热器与旧式控制器两种结果");
    }
    static void furnaceBlock(ServerWorld w,PlayerEntity p,BlockPos pos,BlockState state){
        w.func_175656_a(pos,state);
        ((ServerPlayerEntity)p).field_71135_a.func_147359_a(new SChangeBlockPacket(w,pos));
    }
    static IFluidHandler handler(TileEntity tile){
        return tile.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY,Direction.UP)
            .orElseThrow(()->new AssertionError("方块无液体接口 "+tile));
    }
    static void furnace(ServerWorld w,PlayerEntity p){
        BlockPos c=freeSite(w,p,"旧式冶炼炉");
        BlockPos at=c.func_177982_a(0,0,-1),drain=c.func_177982_a(1,0,0),fuel=c.func_177982_a(-1,0,0),
            floor=c.func_177982_a(0,-1,0),back=c.func_177982_a(0,0,1);
        BlockState bricks=block(T+"seared_bricks").func_176223_P();
        try {
            furnaceBlock(w,p,floor,bricks);
            furnaceBlock(w,p,back,bricks);
            furnaceBlock(w,p,fuel,block(T+"seared_fuel_tank").func_176223_P());
            furnaceBlock(w,p,drain,block(J+"seared_drain").func_176223_P());
            furnaceBlock(w,p,at,block(J+"smeltery_controller").func_176223_P().func_206870_a(SmelteryControllerBlock.FACING,Direction.NORTH));
            OldSmeltery.Core core=(OldSmeltery.Core)w.func_175625_s(at);
            core.updateStructure();
            core.func_73660_a();
            ok(core.getStructure()!=null&&core.getTank().getCapacity()==1152,"单格炉未成形 "+core.getStructureResult().getMessage()+" "+at);
            ok(w.func_180495_p(at).func_177229_b(SmelteryControllerBlock.IN_STRUCTURE),"控制器未显示成形");
            for(BlockPos pos:new BlockPos[]{at,drain}){
                TileEntity te=w.func_175625_s(pos);
                BlockState state=w.func_180495_p(pos);
                ok(te.func_200662_C().func_223045_a(state.func_177230_c()),"方块实体类型不兼容 "+pos);
                List<ItemStack> drops=Block.func_220070_a(state,w,pos,te);
                ok(drops.size()==1 && drops.get(0).func_77973_b()==item(J+(pos.equals(at)?"smeltery_controller":"seared_drain")),"挖下旧机器必须仍是原件 "+pos);
            }
            IFluidHandler.FluidAction action=IFluidHandler.FluidAction.EXECUTE;
            IFluidHandler tank=handler(w.func_175625_s(fuel));
            ok(tank.fill(new FluidStack(net.minecraftforge.registries.ForgeRegistries.FLUIDS.getValue(new ResourceLocation("minecraft:lava")),1000),action)==1000,"注入熔岩");
            ok(core.getMeltingInventory().insertItem(0,stack(T+"seared_brick"),false).func_190926_b(),"装入焦黑砖");
            int ticks=0;
            while(core.getTank().getFluidInTank(0).isEmpty()&&ticks++<1200)core.func_73660_a();
            ok(tank.getFluidInTank(0).getAmount()<1000&&core.getTank().getFluidInTank(0).getAmount()==144,"实际耗燃料熔成一块焦黑砖 "+ticks);
            OldSmeltery.Outlet outlet=(OldSmeltery.Outlet)w.func_175625_s(drain);
            TileEntity restored=TileEntity.func_235657_b_(w.func_180495_p(at),core.func_189515_b(new CompoundNBT()));
            TileEntity io=TileEntity.func_235657_b_(w.func_180495_p(drain),outlet.func_189515_b(new CompoundNBT()));
            ok(restored instanceof OldSmeltery.Core&&((OldSmeltery.Core)restored).getTank().getFluidInTank(0).getAmount()==144,"炉体和熔液的存读");
            ok(io instanceof OldSmeltery.Outlet&&at.equals(((OldSmeltery.Outlet)io).getMasterPos()),"排液口所接炉体存读");
            FluidStack liquid=handler(outlet).drain(144,action);
            ok(liquid.getAmount()==144&&liquid.getFluid().getRegistryName().toString().equals(T+"seared_stone")&&core.getTank().getFluidInTank(0).isEmpty(),"实际从旧排液口抽出焦黑石液");
            furnaceBlock(w,p,back,Blocks.field_150350_a.func_176223_P());
            core.updateStructure();
            core.func_73660_a();
            ok(core.getStructure()==null,"拆墙应使炉体停止工作");
        }finally{
            TileEntity te=w.func_175625_s(at);
            if(te instanceof OldSmeltery.Core){
                OldSmeltery.Core core=(OldSmeltery.Core)te;
                if(core.getMeltingInventory().getSlots()>0)core.getMeltingInventory().setStackInSlot(0,EMPTY);
            }
            for(BlockPos pos:new BlockPos[]{at,drain,fuel,back,floor})furnaceBlock(w,p,pos,Blocks.field_150350_a.func_176223_P());
        }
    }
    static void foundry(ServerWorld w,PlayerEntity p){
        String dirt=J+"molten_dirt",stone=T+"seared_stone";
        for(String soil:new String[]{"dirt","podzol","coarse_dirt"})verifyMelt(w,stack("minecraft:"+soil),dirt,144);
        for(String rock:new String[]{"stone","cobblestone"})verifyMelt(w,stack("minecraft:"+rock),stone,144);
        ok(castLegacy(w,"casting/seared_cobble",stack("minecraft:cobblestone"),stone,432,true).func_77973_b()==item(T+"seared_cobble"),"浇焦黑圆石");
        for(String style:new String[]{"gold","sand"}){
            ItemStack mold=stack(T+("sand".equals(style)?"ingot_sand_cast":"ingot_cast"));
            ok(castLegacy(w,"casting/mud_brick_"+style,mold,dirt,144,"sand".equals(style)).func_77973_b()==item(J+"mud_brick"),"泥砖浇铸 "+style);
        }
        String b=J+"mud_brick";
        craftGrid(w,"mud_bricks",T+"mud_bricks",1,b,b,"",b,b);
        craftGrid(w,"mud_bricks_slab",T+"mud_bricks_slab",1,b,b);
        for(String material:new String[]{"pig_iron","clay"}){
            slimeknights.tconstruct.library.recipe.alloying.AlloyRecipe alloy=(slimeknights.tconstruct.library.recipe.alloying.AlloyRecipe)recipe(w,"smeltery/alloys/"+material);
            ok(alloy.getOutput().getFluid().getRegistryName().toString().equals(T+"molten_"+material),"合金目标 "+material);
            ok(alloy.getOutput().getAmount()==(material.equals("clay")?250:144),"合金产量 "+material);
            List<List<net.minecraftforge.fluids.FluidStack>> inputs=alloy.getDisplayInputs();
            ok(inputs.size()==3&&inputs.stream().noneMatch(List::isEmpty),"三种液体来源 "+material);
            int total=0;for(List<net.minecraftforge.fluids.FluidStack> values:inputs)total+=values.get(0).getAmount();
            ok(total==(material.equals("clay")?538:97),"合金耗量 "+material);
        }
    }
    static void shardMolds(ServerWorld w,PlayerEntity p){
        OldPatterns.Output made=OldPatterns.make(w,OldPatterns.stencil(8),stack("minecraft:oak_log"),EMPTY);
        ok(made.shards.func_190916_E()==2,"木材碎片前提");
        ItemStack cast=castLegacy(w,"casts/gold_casts/shard",made.shards,T+"molten_gold",144,true);
        ok(cast.func_77973_b()==item(J+"shard_cast"),"碎片翻模");
        for(String name:"iron copper cobalt manyullyn pig_iron obsidian ardite knightslime".split(" ")){
            String fluid=(name.equals("ardite")?J:T)+"molten_"+name;
            String material=(Arrays.asList("ardite","knightslime","obsidian").contains(name)?J:T)+name;
            int cost=name.equals("obsidian")?500:72;
            ItemStack shard=castLegacy(w,"casting/shard/"+name,cast,fluid,cost,false);
            ok(shard.func_77973_b()==item(J+"shard")&&shard.func_77978_p()!=null&&material.equals(shard.func_77978_p().func_74779_i("Material")),"碎片材质 "+name);
            verifyMelt(w,shard,fluid,cost);
            slimeknights.tconstruct.library.recipe.SingleItemInventory in=new slimeknights.tconstruct.library.recipe.SingleItemInventory();in.setStack(shard);
            slimeknights.tconstruct.library.recipe.material.MaterialRecipe repair=w.func_199532_z().func_215371_a(
                slimeknights.tconstruct.library.recipe.RecipeTypes.MATERIAL,in,w).orElseThrow(()->new AssertionError("碎片缺失材料 "+name));
            ok(repair.getMaterial().getIdentifier().toString().equals(material)&&repair.getNeeded()==2&&repair.getValue()==1,"半份材料 "+name);
            if(name.equals("iron")){
                ItemStack sword=build(w,p,"longsword");
                ToolDamageUtil.directDamage(ToolStack.from(sword),10,null,sword);
                ItemStack repaired=assemble(w,p,sword,shard);
                ok(repaired.func_77973_b()==sword.func_77973_b()&&ToolDamageUtil.getCurrentDamage(repaired)<10,"铁碎片修复剑刃");
            }
        }
    }
    static void clay(ServerWorld w,PlayerEntity p){
        List<String> names=new ArrayList<>(Arrays.asList(PARTS));
        Collections.addAll(names,"tough_handle small_blade tool_handle repair_kit broad_axe_head small_axe_head tool_binding large_plate hammer_head pickaxe_head broad_blade".split(" "));
        for(String name:names){
            String ns=Arrays.asList(PARTS).contains(name)?J:T;
            slimeknights.tconstruct.library.tools.part.IMaterialItem part=(slimeknights.tconstruct.library.tools.part.IMaterialItem)item(ns+name);
            Pour copy=new Pour(part.withMaterial(MaterialRegistry.getMaterial(new MaterialId(T+"wood"))),T+"molten_clay");
            slimeknights.tconstruct.library.recipe.casting.ICastingRecipe mold=(slimeknights.tconstruct.library.recipe.casting.ICastingRecipe)recipe(w,"smeltery/casts/clay_casts/"+name);
            ok(mold.func_77569_a(copy,w)&&mold.getFluidAmount(copy)==500&&mold.isConsumed()&&mold.switchSlots(),"两团黏土翻模 "+name);
            ItemStack cast=mold.func_77572_b(copy);
            ok(cast.func_77973_b()==item(J+name+"_clay_cast"),"原部件应变为铸模 "+name);
            Pour pour=new Pour(cast,T+"molten_iron");
            ResourceLocation id=new ResourceLocation(ns+"tools/parts/casting/"+name+"_sand_cast");
            slimeknights.tconstruct.library.recipe.casting.ICastingRecipe metal=(slimeknights.tconstruct.library.recipe.casting.ICastingRecipe)w.func_199532_z().func_215367_a(id).get();
            ok(metal.func_77569_a(pour,w)&&metal.getFluidAmount(pour)>0&&metal.isConsumed(),"黏土铸模应限用一次 "+name);
            ItemStack out=metal.func_77572_b(pour);
            ok(out.func_77973_b()==item(ns+name)&&out.func_77978_p()!=null&&out.func_77978_p().func_74779_i("Material").equals(T+"iron"),"铁制部件 "+name+" 得到 "+out.func_77978_p());
        }
    }
    static void bounce(ServerWorld w,PlayerEntity p){
        String green="minecraft:slime_ball",blue=T+"sky_slime_ball",block=T+"earth_congealed_slime";
        craftGrid(w,"slime_boots",J+"slime_boots",1,green,"",blue,block,"",T+"sky_congealed_slime");
        String rod="minecraft:stick",leather="minecraft:leather";
        craftGrid(w,"piggy_backpack",T+"piggy_backpack",1,"",rod,"",leather,"",leather,"",rod);
        String nugget="minecraft:gold_nugget",obsidian="minecraft:obsidian",purple=T+"manyullyn_nugget";
        craftGrid(w,"gold_frame",T+"gold_item_frame",1,nugget,nugget,nugget,nugget,obsidian,nugget,nugget,nugget,nugget);
        craftGrid(w,"manyullyn_frame",T+"manyullyn_item_frame",1,"",purple,"",purple,obsidian,purple,"",purple);
        FakePlayer user=wearer(w,p);
        ItemStack boots=stack(J+"slime_boots");
        ok(boots.func_77958_k()==0,"旧式靴子不应损坏");
        user.func_184201_a(net.minecraft.inventory.EquipmentSlotType.FEET,boots);
        user.func_226284_e_(false);
        user.func_213293_j(.19,-1,-.285);user.field_70143_R=6;
        net.minecraftforge.event.entity.living.LivingFallEvent fall=new net.minecraftforge.event.entity.living.LivingFallEvent(user,6,1);
        MinecraftForge.EVENT_BUS.post(fall);
        Vector3d v=user.func_213322_ci();
        ok(fall.isCanceled()&&fall.getDamageMultiplier()==0&&Math.abs(v.field_72448_b-.9)<.001&&Math.abs(v.field_72450_a-.2)<.001,"落地反弹 "+v);
        user.func_226284_e_(true);user.func_213293_j(0,-1,0);
        net.minecraftforge.event.entity.living.LivingFallEvent brake=new net.minecraftforge.event.entity.living.LivingFallEvent(user,6,1);
        MinecraftForge.EVENT_BUS.post(brake);
        ok(!brake.isCanceled()&&Math.abs(brake.getDamageMultiplier()-.1)<.001&&user.func_213322_ci().field_72448_b<0,"潜行落地");
        user.func_184201_a(net.minecraft.inventory.EquipmentSlotType.FEET,EMPTY);
    }
    static void roads(ServerWorld w,PlayerEntity p){
        String sand="minecraft:sandstone",red="minecraft:redstone";
        craftGrid(w,"brownstone_rough",J+"brownstone_rough",3,"",sand,"",red,sand,red,"",sand);
        for(String name:"brownstone_smooth brownstone_brick_cracked".split(" "))recipe(w,"gadgets/"+name);
        String prev="smooth";
        for(String finish:"paver brick brick_fancy brick_square brick_triangle creeper brick_small tile road paver".split(" ")){
            craftGrid(w,"brownstone_"+finish+"_from_"+prev,J+"brownstone_"+finish,1,J+"brownstone_"+prev);
            prev=finish;
        }
        FakePlayer walker=wearer(w,p);
        for(String finish:"rough smooth paver brick brick_cracked brick_fancy brick_square brick_triangle creeper brick_small tile road".split(" ")){
            for(String suffix:new String[]{"","_slab","_stairs"}){
                String name="brownstone_"+finish+suffix;
                if(!suffix.isEmpty())recipe(w,"gadgets/"+name);
                walker.func_213293_j(.08,.4,-.16);
                block(J+name).func_176199_a(w,walker.func_233580_cy_(),walker);
                Vector3d speed=walker.func_213322_ci();
                ok(Math.abs(speed.field_72450_a-.1)<1e-6&&Math.abs(speed.field_72448_b-.4)<1e-6&&Math.abs(speed.field_72449_c+.2)<1e-6,"棕石应仅水平加速 "+name);
            }
        }
    }
    static void workshopRecipes(ServerWorld w){
        String path="workshop/",m="minecraft:",plank=m+"oak_planks",rod=m+"stick",chest=m+"chest",pattern=T+"pattern",bench=m+"crafting_table";
        craftGrid(w,path+"pattern",pattern,4,plank,rod,"",rod,plank);
        craftGrid(w,path+"crafting_station",T+"crafting_station",1,bench);
        for(String base:new String[]{plank,T+"lavawood",m+"rail",m+"melon"})
            craftGrid(w,path+"stencil_table",J+"stencil_table",1,pattern,"","",base);
        for(String base:new String[]{m+"oak_log",T+"blazewood",m+"powered_rail",m+"cactus"})
            craftGrid(w,path+"part_builder",J+"part_builder",1,pattern,"","",base);
        craftGrid(w,path+"pattern_chest",J+"pattern_chest",1,pattern,"","",chest);
        craftGrid(w,path+"pattern_chest_planks",J+"pattern_chest",1,plank,plank,plank,plank,pattern,plank,plank,plank,plank);
        craftGrid(w,path+"part_chest",T+"part_chest",1,"",pattern,"",rod,chest,rod,"",plank);
        craftGrid(w,path+"tinker_station",T+"tinker_station",1,pattern,"","",bench);
        String brick=T+"seared_bricks";
        for(String material:new String[]{"iron","gold","cobalt","ardite","manyullyn","pig_iron","knightslime","copper"}){
            String metal=(material.equals("iron")||material.equals("gold")?m:material.equals("ardite")?J:T)+material+"_block";
            String id=path+"tool_forge"+(material.equals("iron")?"":"_"+material);
            ItemStack out=craftGrid(w,id,T+"tinkers_anvil",1,brick,brick,brick,metal,T+"tinker_station",metal,metal,"",metal);
            ok(slimeknights.mantle.item.RetexturedBlockItem.getTexture(out)==block(metal),"工匠砧纹理 "+metal);
        }
        String thread=m+"string";
        craftGrid(w,path+"silky_cloth",T+"silky_cloth",1,thread,thread,thread,thread,m+"gold_ingot",thread,thread,thread,thread);
        craftGrid(w,path+"slime_sling",T+"earth_slime_sling",1,thread,T+"earth_congealed_slime",thread,m+"slime_ball","",T+"sky_slime_ball","",T+"ender_slime_ball");
        net.minecraft.inventory.container.Container tmp=new net.minecraft.inventory.container.Container(null,-1) {
            @Override public boolean func_75145_c(PlayerEntity actor){return true;}
        };
        net.minecraft.inventory.CraftingInventory mixed=new net.minecraft.inventory.CraftingInventory(tmp,3,3);
        for(int i:new int[]{0,1,2})mixed.func_70299_a(i,stack(brick));
        for(int i:new int[]{3,5,6})mixed.func_70299_a(i,stack(m+"iron_block"));
        mixed.func_70299_a(4,stack(T+"tinker_station"));
        mixed.func_70299_a(8,stack(m+"gold_block"));
        ok(w.func_199532_z().func_215370_b(net.minecraft.item.crafting.IRecipeType.field_222149_a,mixed,w).stream()
            .noneMatch(r->r.func_77572_b(mixed).func_77973_b()==item(T+"tinkers_anvil")),"金铁不可混作旧式工匠砧");
        for(String base:new String[]{bench,m+"oak_log"}){
            net.minecraft.inventory.CraftingInventory grid=new net.minecraft.inventory.CraftingInventory(tmp,3,3);
            grid.func_70299_a(0,stack(pattern));grid.func_70299_a(3,stack(base));
            Set<Item> results=new HashSet<>();
            w.func_199532_z().func_215370_b(net.minecraft.item.crafting.IRecipeType.field_222149_a,grid,w).forEach(r->results.add(r.func_77572_b(grid).func_77973_b()));
            ok(results.contains(item(T+"crafting_station"))&&results.contains(item(base.equals(bench)?T+"tinker_station":J+"part_builder")),"工作台两种结果 "+base);
        }
    }
    static LegacyWorkshop.Bench bench(ServerWorld w,PlayerEntity p,BlockPos pos,String name){
        w.func_175656_a(pos,block(J+name).func_176223_P());
        ((ServerPlayerEntity)p).field_71135_a.func_147359_a(new SChangeBlockPacket(w,pos));
        return (LegacyWorkshop.Bench)w.func_175625_s(pos);
    }
    static void clearBench(ServerWorld w,BlockPos at){
        if(at==null)return;
        TileEntity te=w.func_175625_s(at);
        if(te instanceof LegacyWorkshop.Bench){
            LegacyWorkshop.Bench bench=(LegacyWorkshop.Bench)te;
            if(bench.kind()!=LegacyWorkshop.CHEST)for(int i=0;i<4;i++)bench.put(i,EMPTY);
            w.func_175656_a(at,Blocks.field_150350_a.func_176223_P());
        }
    }
    static ItemStack amount(String id,int count){return new ItemStack(item(id),count);}
    static void workshop(ServerWorld w,PlayerEntity p){
        BlockPos center=freeSite(w,p,"旧式工作台"),left=center.func_177976_e(),right=center.func_177974_f();
        FakePlayer actor=wearer(w,p);
        actor.func_70012_b(center.func_177958_n()+.5,center.func_177956_o()+1,center.func_177952_p()+.5,0,0);
        try{
            LegacyWorkshop.Bench cut=bench(w,p,left,"stencil_table"),box=bench(w,p,center,"pattern_chest"),builder=bench(w,p,right,"part_builder");
            WorkshopMenu cutMenu=new WorkshopMenu(90,actor.field_71071_by,cut,0);
            WorkshopMenu makeMenu=new WorkshopMenu(91,actor.field_71071_by,builder,1);
            cut.put(0,amount(T+"pattern",20));
            for(int i=0;i<20;i++){
                ok(cutMenu.func_75140_a(actor,i),"模具选择 "+i+" 距离 "+actor.func_70092_e(left.func_177958_n()+.5,left.func_177956_o()+.5,left.func_177952_p()+.5));
                ok(OldPatterns.index(cutMenu.preview())==i,"预览 "+i);
                ok(cutMenu.func_75140_a(actor,21),"模具刻制 "+i);
                ok(OldPatterns.index(box.get(i))==i,"自动收纳 "+i);
            }
            ok(cut.get(0).func_190926_b()&&!cutMenu.func_75140_a(actor,21),"空输入须停止");
            ok(!box.accepts(OldPatterns.stencil(3),-1)&&!box.accepts(stack(T+"ingot_cast"),-1),"拒收重复模具和铸模混存");
            cut.put(0,OldPatterns.stencil(1));cutMenu.func_75140_a(actor,8);
            ok(OldPatterns.index(cut.take(false))==8&&cut.get(0).func_190926_b(),"旧模具改刻");
            for(int i=0;i<20;i++){
                ok(makeMenu.func_75140_a(actor,i),"从箱中换模 "+i);
                builder.put(1,amount("minecraft:oak_planks",10));builder.put(2,EMPTY);builder.put(3,EMPTY);
                ItemStack result=builder.take(false);
                ok(!result.func_190926_b()&&result.func_77973_b().getRegistryName().func_110623_a().equals(OldPatterns.NAMES[i]),"旧式台制件 "+i);
                ok(OldPatterns.index(builder.get(0))==i,"模具不能消耗 "+i);
                ok(builder.get(1).func_190916_E()==10-(int)Math.ceil(OldPatterns.cost(i)),"旧式用量 "+i);
            }
            ok(builder.get(3).func_77973_b()==item(J+"shard")&&builder.get(3).func_190916_E()==1,"木制修补套件返半份");
            ok(builder.exchange(8),"换平底锅头模具");
            builder.put(1,amount("minecraft:oak_planks",2));builder.put(2,amount("minecraft:stick",2));builder.put(3,EMPTY);
            ok(builder.take(false).func_77973_b()==item(J+"pan_head")&&builder.get(1).func_190926_b()&&builder.get(2).func_190926_b(),"双格同材扣料");
            builder.put(1,stack("minecraft:oak_log"));
            ok(builder.take(false).func_77973_b()==item(J+"pan_head")&&builder.get(3).func_190916_E()==2,"原木返两片");
            builder.put(1,amount("minecraft:oak_planks",2));builder.put(2,builder.get(3));builder.put(3,EMPTY);
            ok(builder.take(false).func_77973_b()==item(J+"pan_head")&&builder.get(2).func_190926_b(),"碎片重新投料");
            builder.put(1,amount("minecraft:iron_ingot",8));ok(builder.preview().func_190926_b(),"铁必须经过浇铸");
            builder.put(1,amount("minecraft:oak_planks",2));builder.put(2,amount("minecraft:cobblestone",2));
            ok(builder.preview().func_190926_b(),"拒绝混材");
            box.put(255,stack(T+"pattern"));
            WorkshopMenu chestMenu=new WorkshopMenu(92,actor.field_71071_by,box,2);
            ok(chestMenu.func_75140_a(actor,4)&&chestMenu.func_75139_a(39).func_75211_c().func_77973_b()==item(T+"pattern"),"第五页最后一格");
            ok(!chestMenu.func_75140_a(actor,5)&&!chestMenu.func_75139_a(40).func_75214_a(OldPatterns.stencil(8)),"翻页与边界保护");
            List<ItemStack> loot=Block.func_220070_a(w.func_180495_p(center),w,center,box);
            ok(loot.size()==1&&loot.get(0).func_179543_a("BlockEntityTag")!=null,"拆下模具箱应保留库存");
            clearBench(w,center);
            box=bench(w,p,center,"pattern_chest");
            ok(BlockItem.func_179224_a(w,actor,center,loot.get(0)),"模具箱复放");
            ok(box.get(255).func_77973_b()==item(T+"pattern")&&box.get(1).func_77973_b() instanceof OldPatterns,"模具箱库存存读");
            clearBench(w,center);
            box=bench(w,p,center,"pattern_chest");
            ok(box.accepts(stack(T+"ingot_cast"),-1)&&box.accepts(stack(J+"pan_head_clay_cast"),-1),"金铸模和黏土铸模均可收纳");
            box.put(0,stack(T+"ingot_cast"));
            ok(!box.accepts(OldPatterns.stencil(8),-1),"铸模箱不能混入木模具");
        }finally{clearBench(w,left);clearBench(w,center);clearBench(w,right);}
    }
    static void implementsOld(ServerWorld w,PlayerEntity p){
        String m="minecraft:",c=m+"cobblestone",r=J+"stone_stick",s=m+"sugar_cane",pl=m+"oak_planks";
        craftGrid(w,"stone_stick_from_cobblestone",r,1,c,"","",c);
        craftGrid(w,"stone_stick_from_stone",r,1,m+"stone","","",m+"stone");
        craftGrid(w,"stone_torch",J+"stone_torch",4,m+"charcoal","","",r);
        craftGrid(w,"stone_ladder",J+"stone_ladder",3,r,"",r,r,r,r,r,"",r);
        craftGrid(w,"jack_o_lantern",m+"jack_o_lantern",1,m+"carved_pumpkin","","",J+"stone_torch");
        craftGrid(w,"wood_rail",J+"wood_rail",4,pl,"",pl,pl,m+"stick",pl,pl,"",pl);
        craftGrid(w,"punji",T+"punji",3,s,"",s,"",s,"",s,"",s);
        craftGrid(w,"flint",m+"flint",1,m+"gravel",m+"gravel",m+"gravel");
        craftGrid(w,"efln_ball",T+"efln_ball",1,m+"flint",m+"gunpowder");
        ok(block(J+"stone_wall_torch").func_199767_j()==item(J+"stone_torch"),"墙上石火把物品");
        ok(net.minecraft.tags.BlockTags.field_232878_as_.func_230235_a_(block(J+"stone_ladder")),"石梯攀爬");
        ok(net.minecraft.tags.BlockTags.field_203437_y.func_230235_a_(block(J+"wood_rail")),"木轨连接");
    }
    static void drying(ServerWorld w,PlayerEntity p){
        String[] rows={
            "minecraft:rotten_flesh jerky_monster 4","minecraft:beef jerky_beef 8","minecraft:chicken jerky_chicken 6",
            "minecraft:porkchop jerky_pork 8","minecraft:mutton jerky_mutton 6","minecraft:rabbit jerky_rabbit 5",
            "minecraft:cod jerky_fish 5","minecraft:salmon jerky_salmon 6","minecraft:tropical_fish jerky_clownfish 3",
            "minecraft:pufferfish jerky_pufferfish 3","minecraft:slime_ball slimedrop_green 1",
            "tconstruct:sky_slime_ball slimedrop_blue 3","tconstruct:ender_slime_ball slimedrop_purple 3",
            "tconstruct:blood_slime_ball slimedrop_blood 3","tconstruct:ichor_slime_ball slimedrop_magma 6"
        };
        for(String row:rows){
            String[] fields=row.split(" ");
            LegacyGadgets.Drying dry=LegacyGadgets.lookup(stack(fields[0]));
            ok(dry!=null&&dry.ticks==6000&&dry.make().func_77973_b()==item(J+fields[1]),"晾晒配方 "+row);
            Food food=dry.make().func_77973_b().func_219967_s();
            ok(food!=null&&food.func_221466_a()==Integer.parseInt(fields[2]),"营养值 "+row);
            if(fields[1].startsWith("slimedrop_"))
                ok(food.func_221464_f().size()==1&&food.func_221464_f().get(0).getFirst().func_76459_b()==1800,"药效 "+row);
            else ok(food.func_221464_f().isEmpty(),"肉干有额外药效 "+row);
        }
        for(String in:"beef chicken cod salmon porkchop mutton rabbit".split(" ")){
            LegacyGadgets.Drying dry=LegacyGadgets.lookup(stack("minecraft:cooked_"+in));
            ok(dry!=null&&dry.ticks==10200&&dry.make().func_77973_b()==item("minecraft:leather"),"皮革 "+in);
        }
        for(String row:new String[]{"clay_ball "+J+"dried_brick 2400","clay "+J+"dried_clay 7200",
                    "wet_sponge minecraft:sponge 2400","oak_sapling minecraft:dead_bush 7200"}){
            String[] f=row.split(" ");
            LegacyGadgets.Drying dry=LegacyGadgets.lookup(stack("minecraft:"+f[0]));
            ok(dry!=null&&dry.ticks==Integer.parseInt(f[2])&&dry.make().func_77973_b()==item(f[1]),"风干 "+row);
        }
        ok(LegacyGadgets.lookup(stack("minecraft:rabbit_hide"))==null,"兔皮不应晾成皮革");
        for(String wood:"oak spruce birch jungle acacia dark_oak crimson warped lavawood greenheart skyroot bloodshroom".split(" ")){
            for(String suffix:new String[]{"_item_rack","_drying_rack"}){
                String id=wood+suffix;
                ok(block(J+id) instanceof LegacyRack&&recipe(w,"gadgets/"+id)!=null,"架子 "+id);
            }
        }
        for(String name:"dried_clay_bricks dried_clay_slab dried_clay_stairs dried_clay_bricks_slab dried_clay_bricks_stairs slab_from_bricks".split(" "))recipe(w,"gadgets/"+name);
    }
    static void rack(ServerWorld w,PlayerEntity p){
        BlockPos pos=freeSite(w,p,"晾晒架");
        try {
            LegacyRack block=(LegacyRack)block(J+"oak_drying_rack");
            BlockState state=block.func_176223_P();
            w.func_175656_a(pos,state);
            ((ServerPlayerEntity)p).field_71135_a.func_147359_a(new SChangeBlockPacket(w,pos));
            LegacyRack.Hook rack=(LegacyRack.Hook)w.func_175625_s(pos);
            net.minecraftforge.items.IItemHandler io=rack.getCapability(net.minecraftforge.items.CapabilityItemHandler.ITEM_HANDLER_CAPABILITY,Direction.DOWN).orElse(null);
            ok(io!=null&&io.getSlots()==2,"漏斗接口");
            ItemStack batch=new ItemStack(item("minecraft:beef"),3);
            ok(io.insertItem(0,batch,true).func_190916_E()==2&&rack.stack().func_190926_b(),"模拟入架误消耗");
            ok(io.insertItem(0,batch,false).func_190916_E()==2&&rack.duration()==6000,"挂入一件生肉");
            ok(io.extractItem(0,1,false).func_190926_b()&&io.extractItem(1,1,false).func_190926_b(),"提前取走");
            ok(block.func_180641_l(state,w,pos)==0,"加工中比较器");
            for(int n=0;n<37;n++)rack.func_73660_a();
            CompoundNBT saved=rack.func_189517_E_();
            ok(saved.func_74762_e("Time")==37,"进度序列化");
            saved.func_74768_a("Time",5998);
            rack.func_230337_a_(state,saved);
            rack.func_73660_a();
            ok(!rack.ready()&&rack.elapsed()==5999,"倒数一刻提前出料");
            rack.func_73660_a();
            ok(rack.ready()&&block.func_180641_l(state,w,pos)==15,"完成后比较器");
            ok(io.extractItem(1,1,true).func_77973_b()==item(J+"jerky_beef"),"模拟取出");
            ok(io.extractItem(1,1,false).func_77973_b()==item(J+"jerky_beef")&&rack.stack().func_190926_b(),"风干完成");
            ok(io.extractItem(1,1,false).func_190926_b()&&block.func_180641_l(state,w,pos)==0,"重复出料");
            w.func_175656_a(pos,block(J+"spruce_item_rack").func_176223_P());
            ((ServerPlayerEntity)p).field_71135_a.func_147359_a(new SChangeBlockPacket(w,pos));
            LegacyRack.Hook show=(LegacyRack.Hook)w.func_175625_s(pos);
            ok(show.getSlots()==1&&show.insertItem(0,stack("minecraft:beef"),false).func_190926_b(),"陈列架挂入");
            show.func_73660_a();
            ok(show.duration()==0&&show.extractItem(0,1,false).func_77973_b()==item("minecraft:beef"),"陈列架不应加工");
        }finally{
            w.func_175656_a(pos,Blocks.field_150350_a.func_176223_P());
            ((ServerPlayerEntity)p).field_71135_a.func_147359_a(new SChangeBlockPacket(w,pos));
        }
    }
    static FakePlayer wearer(ServerWorld w,PlayerEntity p) {
        FakePlayer user=new FakePlayer(w,new GameProfile(UUID.fromString("1c4655c2-9ad9-45d5-81b6-f70b32bf47ba"),"TinkerQA"));
        user.func_70012_b(p.func_226277_ct_()+.1,249,p.func_226281_cx_()+.1,0,0);
        user.field_71075_bZ.field_75098_d=false;
        user.func_230245_c_(true);
        return user;
    }
    static ItemStack use(ServerWorld w,PlayerEntity p,PlayerEntity user,String name) {
        ItemStack tool=build(w,p,name);
        user.func_184611_a(HAND,tool);
        ActionResult<ItemStack> result=tool.func_77973_b().func_77659_a(w,user,HAND);
        ok(result.func_188397_a().func_226246_a_(),"右键 "+name);
        return tool;
    }
    static void swords(ServerWorld w,PlayerEntity p) {
        FakePlayer user=wearer(w,p);
        ItemStack sword=use(w,p,user,"longsword");
        sword.func_77973_b().func_77615_a(sword,w,user,197);
        ok(user.func_213322_ci().func_72433_c()<.01,"短按不跃进");
        sword.func_77973_b().func_77615_a(sword,w,user,180);
        ok(user.func_213322_ci().field_72449_c>.9 && user.func_213322_ci().field_72448_b>.55,"长剑蓄力跃进");
        user.func_184602_cy();
        user.func_213293_j(0,0,0);
        user.func_230245_c_(true);
        sword=use(w,p,user,"rapier");
        ok(user.func_213322_ci().field_72449_c<-.49 && user.func_213322_ci().field_72448_b>.3,"刺剑后跃");
        LivingEntity dummy=(LivingEntity)make("minecraft:iron_golem",w);
        dummy.func_70012_b(user.func_226277_ct_(),249,user.func_226281_cx_()+2,0,0);
        float life=dummy.func_110143_aJ();
        ToolAttackContext ctx=new ToolAttackContext(user,user,HAND,dummy,dummy,false,1,false);
        ok(((LegacySword)sword.func_77973_b()).dealDamage(ToolStack.from(sword),ctx,8)
            && life-dummy.func_110143_aJ()>4,"刺剑二段伤害");
        dummy.func_70106_y();
    }
    static void pan(ServerWorld w,PlayerEntity p) {
        FakePlayer user=wearer(w,p);
        ItemStack pan=use(w,p,user,"frypan");
        LivingEntity dummy=(LivingEntity)make("minecraft:iron_golem",w);
        dummy.func_70012_b(user.func_226277_ct_(),249,user.func_226281_cx_()+2.5,0,0);
        ok(w.func_217376_c(dummy),"加入试验目标");
        try {
            float life=dummy.func_110143_aJ();
            pan.func_77973_b().func_77615_a(pan,w,user,70);
            ok(life>dummy.func_110143_aJ(),"蓄力命中");
            ok(dummy.func_213322_ci().field_72449_c>2 && dummy.func_213322_ci().field_72448_b>.3,"击飞");
            ok(!dummy.func_70027_ad(),"满蓄力点火还原");
        } finally {dummy.func_70106_y();}
    }
    static void sign(ServerWorld w,PlayerEntity p)throws Exception {
        FakePlayer user=wearer(w,p);
        ItemStack sign=use(w,p,user,"battlesign");
        java.lang.reflect.Field time=LivingEntity.class.getDeclaredField("field_184628_bn");
        time.setAccessible(true);time.setInt(user,71990);
        ok(user.func_184585_cz(),"战斗牌格挡状态");
        LivingEntity dummy=(LivingEntity)make("minecraft:iron_golem",w);
        dummy.func_70012_b(user.func_226277_ct_(),249,user.func_226281_cx_()+2,0,0);
        float life=dummy.func_110143_aJ();
        LivingHurtEvent hurt=new LivingHurtEvent(user,DamageSource.func_76358_a(dummy),10);
        BattleSign.hurt(hurt);
        ok(Math.abs(hurt.getAmount()-7)<.01 && life>dummy.func_110143_aJ(),"减伤与反击");
        ok(ToolDamageUtil.getCurrentDamage(sign)>0,"战斗牌格挡损耗");
        ProjectileEntity arrow=(ProjectileEntity)make("minecraft:arrow",w);
        arrow.func_213293_j(0,0,-2);
        ProjectileImpactEvent event=new ProjectileImpactEvent(arrow,new EntityRayTraceResult(user));
        BattleSign.reflect(event);
        ok(event.isCanceled() && arrow.func_213322_ci().field_72449_c>2,"正面反弹");
        ProjectileImpactEvent behind=new ProjectileImpactEvent(arrow,new EntityRayTraceResult(user));
        BattleSign.reflect(behind);
        ok(!behind.isCanceled(),"背面投射物不反弹");
        dummy.func_70106_y();
        arrow.func_70106_y();
    }
    static void shuriken(ServerWorld w,PlayerEntity p)throws Exception {
        FakePlayer user=wearer(w,p);
        ItemStack tool=use(w,p,user,"shuriken");
        List<ThrownBlade> entities=w.func_217357_a(ThrownBlade.class,user.func_174813_aQ().func_186662_g(2));
        try {
            ok(ToolDamageUtil.getCurrentDamage(tool)==1 && user.func_184811_cZ().func_185141_a(tool.func_77973_b()),"手里剑消耗与冷却");
            ok(entities.size()==1,"实际投射物 "+entities.size());
            ThrownBlade blade=entities.get(0);
            ok(Math.abs(blade.func_213322_ci().func_72433_c()-2.1)<.01,"飞行初速度");
            call(blade,"func_230299_a_",new BlockRayTraceResult(user.func_213303_ch(),Direction.UP,user.func_233580_cy_(),false));
            CompoundNBT nbt=new CompoundNBT();
            blade.func_213281_b(nbt);
            ok(nbt.func_74767_n("Paid") && nbt.func_74767_n("Landed"),"手里剑落地记录");
            blade.func_70100_b_(user);
            ok(ToolDamageUtil.getCurrentDamage(tool)==0 && blade.field_70128_L,"落地回收");
            ToolDamageUtil.directDamage(ToolStack.from(tool),1,null,tool);
            blade.func_70100_b_(user);
            ok(ToolDamageUtil.getCurrentDamage(tool)==1,"不能重复回收");
        } finally {for(ThrownBlade blade:entities)blade.func_70106_y();}
    }
    static void workshopMenu(ServerWorld w,PlayerEntity p,int t){
        String name=t==230?"stencil_table":t==275?"part_builder":"pattern_chest";
        LegacyWorkshop.Bench main=bench(w,p,scene,name);
        LegacyWorkshop.Bench box=main;
        if(t!=320){
            extra=scene.func_177974_f();
            box=bench(w,p,extra,"pattern_chest");
        }
        for(int i=0;i<20;i++)if(t==320||i!=8)box.put(i,OldPatterns.stencil(i));
        if(t==230)main.put(0,amount(T+"pattern",4));
        if(t==275){
            main.put(0,OldPatterns.stencil(8));
            main.put(1,amount("minecraft:oak_planks",2));
            main.put(2,amount("minecraft:stick",2));
        }
        BlockState state=w.func_180495_p(scene);
        state.func_177230_c().func_225533_a_(state,w,scene,p,HAND,new BlockRayTraceResult(Vector3d.func_237489_a_(scene),Direction.NORTH,scene,false));
        ok(p.field_71070_bA instanceof WorkshopMenu,"旧式台菜单 "+t);
        WorkshopMenu menu=(WorkshopMenu)p.field_71070_bA;
        if(t==230)ok(menu.func_75140_a(p,8),"选中平底锅模具");
        if(t!=320)ok(menu.available(9)&&menu.preview().func_77973_b()==item(J+(t==230?"pan_head_stencil":"pan_head")),"邻箱选择与预览 "+t);
    }
    static void workshopView(Minecraft mc,int t){
        ok(mc.field_71462_r instanceof WorkshopScreen,"旧工作台界面 "+t);
        WorkshopMenu menu=(WorkshopMenu)mc.field_71439_g.field_71070_bA;
        ok(menu.kind==(t==260?0:t==305?1:2),"工作台类型 "+t);
        if(t==350){
            for(int i=0;i<20;i++)ok(OldPatterns.index(menu.func_75139_a(i).func_75211_c())==i,"箱中模具同步 "+i);
        }else{
            ok(menu.selection()==8&&menu.available(9)&&!menu.available(8),"邻箱标记同步 "+t+" / "+menu.selection());
            ok(menu.preview().func_77973_b()==item(J+(t==260?"pan_head_stencil":"pan_head")),"模具台/部件台成品同步 "+t);
        }
        for(int i=0;i<20;i++){
            IBakedModel model=mc.func_175599_af().func_184393_a(OldPatterns.stencil(i),mc.field_71441_e,mc.field_71439_g);
            ok(!model.func_200117_a(null,null,new Random(0)).isEmpty()&&!model.func_177554_e().func_195668_m().toString().contains("missing"),"模具图层 "+i);
        }
    }
    static BlockPos scene,extra;
    static void cleanup(ServerWorld w,PlayerEntity p) {
        if(scene==null)return;
        p.func_71053_j();
        TileEntity table=w.func_175625_s(scene);
        if(table instanceof PartBuilderTileEntity || table instanceof TinkerStationTileEntity) {
            IInventory inv=(IInventory)table;
            for(int i=0;i<inv.func_70302_i_();i++)inv.func_70299_a(i,EMPTY);
            w.func_175656_a(scene,Blocks.field_150350_a.func_176223_P());
        }
        clearBench(w,scene);clearBench(w,extra);
        scene=null;extra=null;
    }
    static void ui(ServerWorld w,PlayerEntity p,int t) {
        if(t!=45 && t!=100 && t!=155 && t!=210 && t!=230 && t!=275 && t!=320 && t!=365)return;
        cleanup(w,p);
        if(t==210||t==365)return;
        for(int dy=0;dy<=3 && scene==null;dy++)for(int dz:new int[]{-3,3,-2,2}) {
            BlockPos at=p.func_233580_cy_().func_177982_a(0,dy,dz);
            if(w.func_175623_d(at)&&w.func_204610_c(at).func_206888_e()&&w.func_175623_d(at.func_177974_f())&&w.func_204610_c(at.func_177974_f()).func_206888_e()){scene=at;break;}
        }
        ok(scene!=null,"工作站附近没有空位");
        if(t>210){workshopMenu(w,p,t);return;}
        BlockState state=block(T+(t==45?"part_builder":"tinkers_anvil")).func_176223_P();
        w.func_175656_a(scene,state);
        ((ServerPlayerEntity)p).field_71135_a.func_147359_a(new SChangeBlockPacket(w,scene));
        TileEntity te=w.func_175625_s(scene);
        if(t==45) {
            PartBuilderTileEntity builder=(PartBuilderTileEntity)te;
            builder.func_70299_a(0,new ItemStack(item("minecraft:oak_planks"),8));
            builder.func_70299_a(1,stack(T+"pattern"));
            builder.selectRecipe(new Pattern(J+"pan_head"));
            ok(builder.calcResult(p).func_77973_b()==item(J+"pan_head"),"平底锅头预览");
        } else {
            TinkerStationTileEntity station=(TinkerStationTileEntity)te;
            String name=t==100?"shuriken":"longsword";
            ItemStack[] inputs=components(name);
            for(int i=0;i<inputs.length;i++)station.func_70299_a(i+1,inputs[i]);
            ok(station.calcResult(p).func_77973_b()==item(J+name),"工匠砧预览 "+name);
        }
        state.func_177230_c().func_225533_a_(state,w,scene,p,HAND,
            new BlockRayTraceResult(Vector3d.func_237489_a_(scene),Direction.NORTH,scene,false));
        if(t!=45)((TinkerStationTileEntity)te).syncRecipe(p);
    }
    static void books() {
        for(slimeknights.mantle.client.book.data.BookData book:new slimeknights.mantle.client.book.data.BookData[]{
                slimeknights.tconstruct.library.book.TinkerBook.MATERIALS_AND_YOU,
                slimeknights.tconstruct.library.book.TinkerBook.ENCYCLOPEDIA}) {
            book.load();
            slimeknights.mantle.client.book.data.SectionData section=book.findSection("jurassic_tools");
            ok(section!=null && section.pages.size()>=40,"旧式工具章节未完整加载");
            ok("旧式工具".equals(book.translate("jurassic_tools")),"章节中文名称 "+book.translate("jurassic_tools"));
            long pages=section.pages.stream().filter(page->page.content instanceof slimeknights.tconstruct.library.book.content.ContentTool).count();
            ok(pages==10,"原生工具页数量 "+pages);
            ok(book.sections.size()>2,"保留官方章节");
        }
    }
    @SuppressWarnings("unchecked")
    static void dryingJei() {
        ok(DryingJei.runtime!=null,"JEI 尚未连接");
        mezz.jei.api.recipe.IRecipeManager manager=DryingJei.runtime.getRecipeManager();
        mezz.jei.api.recipe.category.IRecipeCategory<DryingJei.Row> panel=
            (mezz.jei.api.recipe.category.IRecipeCategory<DryingJei.Row>)manager.getRecipeCategory(DryingJei.UID,true);
        ok(panel!=null&&panel.getTitle().equals("晾晒架"),"缺少晾晒页");
        List<DryingJei.Row> all=manager.getRecipes(panel,null,true);
        ok(all.size()==26,"晾晒查询配方数量 "+all.size());
        ok(manager.getRecipeCatalysts(panel,true).size()==12,"不同木色的架子应可查询");
        mezz.jei.api.recipe.IFocus<ItemStack> beef=manager.createFocus(mezz.jei.api.recipe.IFocus.Mode.INPUT,stack("minecraft:beef"));
        mezz.jei.api.recipe.IFocus<ItemStack> jerky=manager.createFocus(mezz.jei.api.recipe.IFocus.Mode.OUTPUT,stack(J+"jerky_beef"));
        List<DryingJei.Row> input=manager.getRecipes(panel,beef,true),output=manager.getRecipes(panel,jerky,true);
        ok(input.size()==1&&output.size()==1&&input.get(0)==output.get(0)&&input.get(0).ticks==6000,"原料与产物反查");
        ok(manager.createRecipeLayoutDrawable(panel,input.get(0),beef)!=null,"JEI 晾晒布局");
        ok(panel.getBackground().getWidth()==160&&panel.getBackground().getHeight()==60,"旧晾晒面板");
    }
    static void furnaceView(Minecraft mc){
        int total=0;
        for(String id:new String[]{"smeltery_controller","seared_drain"}){
            IBakedModel itemModel=mc.func_175599_af().func_184393_a(stack(J+id),mc.field_71441_e,mc.field_71439_g);
            ok(itemModel!=mc.func_209506_al().func_174951_a()&&!itemModel.func_177554_e().func_195668_m().toString().contains("missing"),"旧机器物品模型 "+id);
            for(BlockState state:block(J+id).func_176194_O().func_177619_a()){
                IBakedModel model=mc.func_175602_ab().func_184389_a(state);
                ok(model!=mc.func_209506_al().func_174951_a(),"旧机器方块状态 "+state);
                for(Direction dir:Direction.values()){
                    List<net.minecraft.client.renderer.model.BakedQuad> face=model.func_200117_a(state,dir,new Random(1));
                    ok(!face.isEmpty()&&face.get(0).func_187508_a().func_195668_m().toString().startsWith(J+"block/smeltery/"),"旧机器贴图 "+state+" "+dir);
                }
                ++total;
            }
        }
        ok(total==24,"控制器和排液口状态数 "+total);
        mezz.jei.api.recipe.IRecipeManager manager=DryingJei.runtime.getRecipeManager();
        for(String type:new String[]{"melting","alloy"}){
            mezz.jei.api.recipe.category.IRecipeCategory<?> category=manager.getRecipeCategory(new ResourceLocation(T+type),true);
            ok(category!=null&&manager.getRecipeCatalysts(category,true).stream().anyMatch(
                obj->obj instanceof ItemStack&&((ItemStack)obj).func_77973_b()==item(J+"smeltery_controller")),"旧式控制器 JEI "+type);
        }
    }
    static void inspect(Minecraft mc,int t)throws Exception {
        if(t==80 || t==120 || t==135 || t==175 || t==190 || t==260 || t==305 || t==350)mc.func_193033_an().func_191788_b();
        if(t==120){
            test("TINKER_BOOKS",TinkerChecks::books);
            test("TINKER_DRYING_JEI",TinkerChecks::dryingJei);
            test("TINKER_FURNACE_VIEW",()->furnaceView(mc));
        }
        if(t==120 || t==175) {
            String name=t==120?"shuriken":"longsword";
            ok(mc.field_71462_r instanceof slimeknights.tconstruct.tables.client.inventory.table.TinkerStationScreen,"客户端工匠砧");
            slimeknights.tconstruct.library.tools.layout.StationSlotLayout layout=
                slimeknights.tconstruct.library.tools.layout.StationSlotLayoutLoader.getInstance().get(new ResourceLocation(J+name));
            ok(layout!=null && layout.getInputCount()==components(name).length,"工作站布局 "+name);
            ((slimeknights.tconstruct.tables.client.inventory.table.TinkerStationScreen)mc.field_71462_r).onToolSelection(layout);
            return;
        }
        if(t!=80 && t!=135 && t!=190 && t!=260 && t!=305 && t!=350)return;
        if(t>190)workshopView(mc,t);
        else if(t==80)ok(mc.field_71462_r instanceof slimeknights.tconstruct.tables.client.inventory.table.PartBuilderScreen,"部件制造界面");
        else {
            String name=t==135?"shuriken":"longsword";
            Object menu=mc.field_71439_g.field_71070_bA;
            ItemStack result=(ItemStack)call(menu,"getResult");
            ok(result.func_77973_b()==item(J+name),"组装结果同步 "+name);
            IBakedModel model=mc.func_175599_af().func_184393_a(result,mc.field_71441_e,mc.field_71439_g);
            ok(!model.func_200117_a(null,null,new Random(0)).isEmpty(),"成品模型为空 "+name);
            ok(!model.func_177554_e().func_195668_m().toString().contains("missing"),"成品缺失纹理 "+name);
        }
        ScreenShotHelper.func_148259_a(mc.field_71412_D,"QA-tinker-"+t+".png",mc.func_228018_at_().func_198109_k(),
            mc.func_228018_at_().func_198091_l(),mc.func_147110_a(),msg->System.out.println("JC_QA TINKER_SHOT "+msg.getString()));
    }
}

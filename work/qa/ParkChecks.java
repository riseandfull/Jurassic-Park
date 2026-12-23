package local.test;
import java.util.*;
import net.minecraft.block.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.inventory.CreativeScreen;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.CraftingInventory;
import net.minecraft.inventory.container.Container;
import net.minecraft.item.*;
import net.minecraft.item.crafting.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.GameType;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.registries.ForgeRegistries;
import static local.test.Checks.*;

final class ParkChecks {
    static final String J="jurassicraft:";
    static ItemGroup[] tabs()throws Exception{return (ItemGroup[])read(Class.forName("local.jurassic.Catalog"),"ALL");}
    static void run(ServerWorld w,PlayerEntity p){
        test("PARK_KEEPER",()->{
            net.minecraft.entity.passive.AnimalEntity animal=(net.minecraft.entity.passive.AnimalEntity)make(J+"triceratops",w);
            Object life=read(animal,"life"),hunger=read(animal,"appetite");
            int full=(int)read(life,"full");
            for(int[] trial:new int[][]{{250,0},{259,0},{260,1},{500,1},{509,1},{510,2},{750,2},{759,2},{760,3},{1000,3}}){
                animal.func_70873_a(-full+(int)((long)full*trial[0]/1000));
                call(life,"grow");
                ok((int)call(life,"stage")==trial[1],"百分比边界 "+trial[0]);
            }
            net.minecraftforge.common.util.FakePlayer keeper=new net.minecraftforge.common.util.FakePlayer(w,new com.mojang.authlib.GameProfile(UUID.randomUUID(),"QA_ParkKeeper"));
            keeper.field_71075_bZ.field_75098_d=false;
            keeper.func_184611_a(Hand.MAIN_HAND,new ItemStack(Items.field_151015_O,3));
            write(hunger,"energy",100);
            write(hunger,"digesting",0);
            ok((boolean)call(hunger,"hungry"),"饥饿条件");
            write(life,"owner",p.func_110124_au());
            call(animal,"func_230254_b_",keeper,Hand.MAIN_HAND);
            ok(keeper.func_184586_b(Hand.MAIN_HAND).func_190916_E()==3&&(int)read(hunger,"energy")==100,"非主人误喂");
            write(life,"owner",keeper.func_110124_au());
            call(animal,"func_230254_b_",keeper,Hand.MAIN_HAND);
            ok(keeper.func_184586_b(Hand.MAIN_HAND).func_190916_E()==2&&(int)read(hunger,"energy")==200&&(int)read(hunger,"digesting")==1000,"主人手喂");
            ok(animal.getPickedResult(null).func_77973_b()==item(J+"triceratops_spawn_egg"),"获取同种刷怪蛋");
            int sleep=(int)read(life,"SLEEP");
            call(life,"flag",sleep,true);
            ok(!animal.func_70104_M(),"不应推动睡眠动物");
            call(animal,"func_82167_n",make(J+"triceratops",w));
            ok((boolean)call(life,"has",sleep),"同类不惊醒");
            call(animal,"func_82167_n",make(J+"velociraptor",w));
            ok(!(boolean)call(life,"has",sleep)&&(int)read(life,"awake")==400,"异种唤醒与清醒期");
        });
        test("PARK_DANGER",()->{
            Class<?> ai=Class.forName("local.jurassic.Behaviour");
            Class<?> lure=Class.forName("local.jurassic.Behaviour$Lure");
            java.lang.reflect.Constructor<?> build=lure.getDeclaredConstructors()[0];build.setAccessible(true);
            net.minecraft.entity.passive.AnimalEntity galli=(net.minecraft.entity.passive.AnimalEntity)make(J+"gallimimus",w),
                neighbour=(net.minecraft.entity.passive.AnimalEntity)make(J+"gallimimus",w),
                predator=(net.minecraft.entity.passive.AnimalEntity)make(J+"velociraptor",w),
                giant=(net.minecraft.entity.passive.AnimalEntity)make(J+"brachiosaurus",w);
            Object life=read(galli,"life"),peer=read(neighbour,"life");
            int full=(int)read(life,"full");
            galli.func_70873_a(-full*51/100);call(life,"grow");
            Object grass=build.newInstance(galli),flesh=build.newInstance(predator);
            ok((boolean)call(grass,"eligible")&&(boolean)call(grass,"func_188508_a",stack("minecraft:carrot")),"49% 幼龙引食");
            ok(!(boolean)call(grass,"func_188508_a",stack("minecraft:beef")),"幼年食草拒绝生肉");
            ok((boolean)call(flesh,"func_188508_a",stack("minecraft:porkchop"))&&!(boolean)call(flesh,"func_188508_a",stack("minecraft:wheat")),"食肉引导");
            galli.func_70873_a(-full/2);call(life,"grow");ok(!(boolean)call(grass,"eligible"),"半成长后停止引导");
            ok((boolean)call(ai,"hunts",predator,galli)&&!(boolean)call(ai,"hunts",predator,giant)&&
                !(boolean)call(ai,"hunts",predator,predator),"猎物范围");
            double x=p.func_226277_ct_(),y=Math.min(217,p.func_226278_cu_()+49),z=p.func_226281_cx_();
            try{
                galli.func_70012_b(x,y,z,0,0);neighbour.func_70012_b(x-9,y,z,0,0);predator.func_70012_b(x+8,y,z,0,0);
                for(net.minecraft.entity.passive.AnimalEntity a:Arrays.asList(galli,neighbour,predator)){
                    a.func_94061_f(true);ok(w.func_217376_c(a),"放入模拟兽群");
                }
                ok(call(ai,"danger",galli)==predator&&call(ai,"danger",neighbour)==null,"未受击前辨认十格内天敌");
                int sleep=(int)read(life,"SLEEP");call(peer,"flag",sleep,true);
                call(ai,"warnHerd",galli,predator);
                ok((int)read(life,"avoid")>0&&read(peer,"threat")==predator&&!(boolean)call(peer,"has",sleep),"群体预警、惊醒与逃跑");
                write(read(predator,"life"),"owner",p.func_110124_au());write(life,"owner",p.func_110124_au());
                ok(call(ai,"danger",galli)==null,"同一主人的恐龙不误报");
            }finally{galli.func_70106_y();neighbour.func_70106_y();predator.func_70106_y();}
        });
        test("PARK_SERUM",()->{
            net.minecraft.entity.passive.AnimalEntity baby=(net.minecraft.entity.passive.AnimalEntity)make(J+"triceratops",w);
            Object life=read(baby,"life");int full=(int)read(life,"full");
            baby.func_70873_a(-full);call(life,"grow");
            net.minecraftforge.common.util.FakePlayer player=new net.minecraftforge.common.util.FakePlayer(w,new com.mojang.authlib.GameProfile(UUID.randomUUID(),"QA_Growth"));
            ItemStack serum=stack(J+"growth_serum");serum.func_190920_e(6);player.func_184611_a(Hand.MAIN_HAND,serum);
            player.field_71075_bZ.field_75098_d=false;
            for(int i=0;i<5;i++)ok(serum.func_77973_b().func_111207_a(serum,player,baby,Hand.MAIN_HAND)==ActionResultType.SUCCESS,"血清叠加 "+i);
            int empty=0;
            for(int i=0;i<player.field_71071_by.func_70302_i_();i++){
                ItemStack s=player.field_71071_by.func_70301_a(i);if(s.func_77973_b()==item(J+"empty_syringe"))empty+=s.func_190916_E();
            }
            ok(empty==5&&serum.func_190916_E()==1&&(int)read(baby,"boost")==1200,"退还针筒和增速存储");
            net.minecraft.nbt.CompoundNBT data=baby.func_189511_e(new net.minecraft.nbt.CompoundNBT());
            call(baby,"func_70037_a",data);
            int before=baby.func_70874_b();baby.field_70173_aa=8;call(life,"tick",before);
            ok((int)read(baby,"boost")==1190&&baby.func_70874_b()==before+960*8,"重载后每八刻上限和衰减");
            call(life,"flag",(int)read(life,"DEAD"),true);
            ok(serum.func_77973_b().func_111207_a(serum,player,baby,Hand.MAIN_HAND)==ActionResultType.PASS&&serum.func_190916_E()==1,"遗体不接受生长血清");
            for(String name:LabChecks.species){
                ok(stack(J+name+"_egg").func_77976_d()==1&&stack(J+name+"_hatched_egg").func_77976_d()==1,"实验用蛋单件 "+name);
                ok(stack(J+name+"_spawn_egg").func_77976_d()>1,"刷怪蛋仍能堆叠 "+name);
            }
        });
        test("PARK_GROUPS",()->{
            ItemGroup[] groups=tabs();
            ok(groups.length==7,"七栏");
            String[] samples={"amber","gypsum_bricks","small_royal_fern","triceratops_skull","tyrannosaurus_sample","gallimimus_steak","mural"};
            Set<Item> all=new HashSet<>();
            StringBuilder sizes=new StringBuilder();
            for(int i=0;i<groups.length;i++){
                ItemGroup g=groups[i];
                NonNullList<ItemStack> content=NonNullList.func_191196_a();g.func_78018_a(content);
                ok(!content.isEmpty()&&!g.func_151244_d().func_190926_b(),"图标和内容 "+i);
                boolean hit=false;
                for(ItemStack s:content){
                    ok(all.add(s.func_77973_b()),"重复分类 "+s);
                    if(s.func_77973_b()==item(J+samples[i]))hit=true;
                }
                ok(hit,"缺项 "+samples[i]);sizes.append(content.size()).append(" ");
                for(int t=0;t<21;t++){
                    String icon=(String)call(g,"nameAt",(long)t);
                    ok(!stack(J+icon).func_190926_b(),"轮换图标 "+icon);
                }
            }
            for(Item i:ForgeRegistries.ITEMS)if(i.getRegistryName()!=null&&"jurassicraft".equals(i.getRegistryName().func_110624_b()))
                ok(all.contains(i),"未进入标签页 "+i.getRegistryName());
            ok(item(J+"ajuginucula_smithii_leaves").func_219967_s().func_221466_a()==1,"筋骨草叶片可食用");
            System.out.println("JC_QA PARK_COUNTS "+sizes+"合计 "+all.size());
        });
        test("PARK_FIGURES",()->{
            BlockPos base=WorldPortChecks.freeCamp(w,p),top=base.func_177984_a();
            ItemStack saved=p.func_184614_ca();
            try{
                w.func_175656_a(base,Blocks.field_150348_b.func_176223_P());
                BlockRayTraceResult ray=new BlockRayTraceResult(Vector3d.func_237489_a_(base).func_72441_c(0,.5,0),Direction.UP,base,false);
                for(String animal:LabChecks.species){
                    ItemStack figure=stack(J+"action_figure_"+animal);
                    Item want=figure.func_77973_b();
                    p.func_184611_a(Hand.MAIN_HAND,figure);
                    figure.func_196084_a(new ItemUseContext(p,Hand.MAIN_HAND,ray));
                    BlockState state=w.func_180495_p(top);
                    ok(state.func_177230_c()==block(J+"action_figure_block"),"放置 "+animal);
                    BlockRayTraceResult pick=new BlockRayTraceResult(Vector3d.func_237489_a_(top),Direction.NORTH,top,false);
                    ok(state.getPickBlock(pick,w,top,p).func_77973_b()==want,"拾取物种 "+animal);
                    List<ItemStack> loot=Block.func_220070_a(state,w,top,w.func_175625_s(top));
                    ok(loot.size()==1&&loot.get(0).func_77973_b()==want&&loot.get(0).func_190916_E()==1,"掉落 "+animal+" "+loot);
                    w.func_175656_a(top,Blocks.field_150350_a.func_176223_P());
                }
            }finally{
                p.func_184611_a(Hand.MAIN_HAND,saved);
                w.func_175656_a(top,Blocks.field_150350_a.func_176223_P());
                w.func_175656_a(base,Blocks.field_150350_a.func_176223_P());
            }
        });
        if(System.getProperty("jurassic.scenario","").startsWith("parkui"))test("PARK_SPAWN",()->{
            BlockPos base=WorldPortChecks.freeCamp(w,p);
            ItemStack saved=p.func_184614_ca();
            boolean sneak=p.func_225608_bj_(),creative=p.field_71075_bZ.field_75098_d;
            try{
                BlockRayTraceResult hit=new BlockRayTraceResult(Vector3d.func_237489_a_(base).func_72441_c(0,.5,0),Direction.UP,base,false);
                p.field_71075_bZ.field_75098_d=false;
                ItemStack egg=stack(J+"triceratops_spawn_egg");
                p.func_184611_a(Hand.MAIN_HAND,egg);
                w.func_175656_a(base,block("minecraft:spawner").func_176223_P());
                egg.func_196084_a(new ItemUseContext(p,Hand.MAIN_HAND,hit));
                Object logic=call(w.func_175625_s(base),"func_145881_a");
                ok((J+"triceratops").equals(String.valueOf(call(logic,"func_190895_g")))&&egg.func_190926_b(),"生存设置刷怪笼");
                p.field_71075_bZ.field_75098_d=true;
                w.func_175656_a(base,block("minecraft:oak_fence").func_176223_P());
                egg=stack(J+"gallimimus_spawn_egg");
                egg.func_200302_a(new net.minecraft.util.text.StringTextComponent("实验站·似鸡龙"));
                p.func_184611_a(Hand.MAIN_HAND,egg);
                for(int n=1;n<=3;n++){
                    p.func_226284_e_(n==2);
                    egg.func_77973_b().func_77659_a(w,p,Hand.MAIN_HAND);
                    ok(egg.func_77978_p().func_74762_e("GenderMode")==n%3,"性别轮换 "+n);
                    if(n==3)break;
                    // 同一逻辑刻的区块索引可能仍保留刚移除的上一只。核对本次实际新增数和未移除数。
                    AxisAlignedBB area=new AxisAlignedBB(base).func_186662_g(3);
                    List<net.minecraft.entity.MobEntity> before=w.func_217357_a(net.minecraft.entity.MobEntity.class,area);
                    for(net.minecraft.entity.MobEntity d:before)ok(!d.func_70089_S(),"场地仍有活动生物 "+d);
                    egg.func_196084_a(new ItemUseContext(p,Hand.MAIN_HAND,hit));
                    List<net.minecraft.entity.MobEntity> all=new ArrayList<>(w.func_217357_a(net.minecraft.entity.MobEntity.class,area));
                    all.removeAll(before);
                    ok(all.size()==1&&all.get(0).func_70089_S()&&!egg.func_190926_b(),"围栏刷怪 "+n+" 新增 "+all+" 残留 "+before);
                    net.minecraft.entity.MobEntity d=all.get(0);
                    try{
                        net.minecraft.nbt.CompoundNBT tag=d.func_189511_e(new net.minecraft.nbt.CompoundNBT());
                        ok(d.func_200200_C_().getString().equals("实验站·似鸡龙")&&d.func_70631_g_()==(n==2),"幼体和名称");
                        ok(tag.func_74767_n("IsMale")==(n==1)&&tag.func_74762_e("DNAQuality")==100&&!tag.func_186855_b("OwnerUUID"),"性别、品质与野生");
                        ok(Math.abs(d.func_226278_cu_()-base.func_177956_o()-1.5)<.001,"围栏高度");
                    }finally{d.func_70106_y();}
                }
            }finally{
                p.func_226284_e_(sneak);p.field_71075_bZ.field_75098_d=creative;p.func_184611_a(Hand.MAIN_HAND,saved);
                w.func_175656_a(base,Blocks.field_150350_a.func_176223_P());
            }
        });
        if(System.getProperty("jurassic.scenario","").startsWith("parkui"))test("PARK_DIG",()->{
            BlockPos pos=WorldPortChecks.freeCamp(w,p);
            ItemStack pick=stack("minecraft:iron_pickaxe"),fortune=pick.func_77946_l(),silk=pick.func_77946_l();
            fortune.func_77966_a(net.minecraft.enchantment.Enchantments.field_185308_t,3);
            silk.func_77966_a(net.minecraft.enchantment.Enchantments.field_185306_r,1);
            ItemStack saved=p.func_184614_ca();
            try{
                p.func_184611_a(Hand.MAIN_HAND,pick);
                for(String key:new String[]{"nest_fossil","nest_fossil_2","nest_fossil_3","deposit_brachiosaurus","deposit_tyrannosaurus","fossil_block_3"}){
                    BlockState raw=block(J+key).func_176223_P();
                    w.func_175656_a(pos,raw);
                    ok(!raw.canHarvestBlock(w,pos,p)&&Block.func_220077_a(raw,w,pos,null,p,silk).isEmpty(),"直接挖原矿 "+key);
                    ItemStack wrap=stack(J+"plaster_and_bandage");
                    p.func_184611_a(Hand.MAIN_HAND,wrap);
                    BlockRayTraceResult hit=new BlockRayTraceResult(Vector3d.func_237489_a_(pos),Direction.UP,pos,false);
                    wrap.func_196084_a(new ItemUseContext(p,Hand.MAIN_HAND,hit));
                    p.func_184611_a(Hand.MAIN_HAND,pick);
                    BlockState packed=w.func_180495_p(pos);
                    String target=key.startsWith("nest")?"encased_"+key:key.replace("deposit_","encased_").replace("fossil_block_","encased_fossil_");
                    ok(packed.func_177230_c()==block(J+target)&&packed.canHarvestBlock(w,pos,p),"包裹后采掘 "+target);
                    List<ItemStack> drops=Block.func_220077_a(packed,w,pos,null,p,pick);
                    ok(drops.size()==1&&drops.get(0).func_77973_b()==item(J+target),"包裹物掉落 "+target);
                }
                int many=0;
                for(String key:new String[]{"gypsum_stone","plant_fossil_block","amber_ore"}){
                    BlockState state=block(J+key).func_176223_P();
                    w.func_175656_a(pos,state);
                    List<ItemStack> silkDrops=Block.func_220077_a(state,w,pos,null,p,silk);
                    ok(silkDrops.size()==1&&silkDrops.get(0).func_77973_b()==item(J+key),"精准采集 "+key);
                    Set<String> ids=new TreeSet<>();
                    for(int i=0;i<192;i++){
                        List<ItemStack> drops=Block.func_220077_a(state,w,pos,null,p,fortune);
                        int total=0;
                        for(ItemStack v:drops){ids.add(v.func_77973_b().getRegistryName().toString());total+=v.func_190916_E();}
                        if(key.startsWith("gypsum"))ok(total>=4&&total<=8&&ids.contains(J+"gypsum_powder"),"石膏粉 "+total);
                        if(key.startsWith("amber")){ok(total>=1&&total<=4,"琥珀 "+total);if(total>1)many++;}
                    }
                    System.out.println("JC_QA PARK_LOOT "+key+" "+ids+" 时运增产 "+many);
                    ok(ids.size()==(key.startsWith("gypsum")?1:key.startsWith("plant")?5:2),"采掘产物 "+ids);
                }
                ok(many>0,"时运未增加掉落");
            }finally{
                p.func_184611_a(Hand.MAIN_HAND,saved);
                w.func_175656_a(pos,Blocks.field_150350_a.func_176223_P());
            }
        });
        test("PARK_GENERATION",()->{
            Class<?> config=Class.forName("local.jurassic.Behaviour");
            for(String seed:"fossil nestFossil trackway plantFossil amber gypsum petrifiedTree moss peat flower gracilaria".split(" ")){
                Object field=read(config,seed+"Generation");
                ok((boolean)call(field,"get"),"旧包已启用 "+seed);
            }
        });
        test("PARK_CRAFT",()->{
            int count=0;
            for(IRecipe<?> rec:w.func_199532_z().func_199510_b()){
                String id=rec.func_199560_c().toString();
                if(!id.startsWith(J+"original/"))continue;
                count++;
                if(rec instanceof ICraftingRecipe){
                    ICraftingRecipe cr=(ICraftingRecipe)rec;
                    CraftingInventory grid=new CraftingInventory(new Container(null,-1){public boolean func_75145_c(PlayerEntity p){return false;}},3,3);
                    int width=cr instanceof ShapedRecipe?((ShapedRecipe)cr).func_192403_f():3;
                    NonNullList<Ingredient> req=cr.func_192400_c();
                    for(int n=0;n<req.size();n++){
                        ItemStack[] choices=req.get(n).func_193365_a();
                        if(choices.length!=0)grid.func_70299_a(n/width*3+n%width,choices[0].func_77946_l());
                    }
                    ok(cr.func_77569_a(grid,w),"无法合成 "+id);
                    ItemStack made=cr.func_77572_b(grid);
                    ok(!made.func_190926_b(),"空结果 "+id);
                    if(id.endsWith("/growth_serum")){
                        ok(cr.func_179532_b(grid).get(2).func_77973_b()==item("minecraft:bucket"),"血清返空桶");
                        for(String animal:LabChecks.species){
                            grid.func_70299_a(3,stack(J+animal+"_steak"));ok(cr.func_77569_a(grid,w),animal+" 血清");
                        }
                    }
                }else if(id.endsWith("/dna_base_material")){
                    Ingredient water=rec.func_192400_c().get(0);
                    ok(water.test(net.minecraft.potion.PotionUtils.func_185188_a(stack("minecraft:potion"),net.minecraft.potion.Potions.field_185230_b)),"接收水瓶");
                    ok(!water.test(net.minecraft.potion.PotionUtils.func_185188_a(stack("minecraft:potion"),net.minecraft.potion.Potions.field_185250_v)),"不得消耗药水");
                }
            }
            System.out.println("JC_QA PARK_RECIPES "+count);
            ok(count==22,"旧配方条数 "+count);
        });
        test("PARK_ALGA",()->{
            BlockPos base=WorldPortChecks.freeCamp(w,p);
            ItemStack saved=p.func_184614_ca(),alga=stack(J+"gracilaria");
            boolean creative=p.field_71075_bZ.field_75098_d;
            try{
                p.field_71075_bZ.field_75098_d=false;
                p.func_184611_a(Hand.MAIN_HAND,alga);
                w.func_175656_a(base,Blocks.field_150354_m.func_176223_P());
                BlockRayTraceResult hit=new BlockRayTraceResult(Vector3d.func_237489_a_(base).func_72441_c(0,.5,0),Direction.UP,base,false);
                ok(alga.func_196084_a(new ItemUseContext(p,Hand.MAIN_HAND,hit))==ActionResultType.PASS&&!alga.func_190926_b(),"旱地拒种");
                for(int i=1;i<=2;i++)w.func_175656_a(base.func_177981_b(i),Blocks.field_150355_j.func_176223_P());
                alga.func_196084_a(new ItemUseContext(p,Hand.MAIN_HAND,hit));
                ok(alga.func_190926_b()&&w.func_180495_p(base.func_177984_a()).func_177230_c()==block(J+"gracilaria_seaweed"),"水下种植江蓠");
            }finally{
                p.func_184611_a(Hand.MAIN_HAND,saved);p.field_71075_bZ.field_75098_d=creative;
                for(int i=2;i>=0;i--)w.func_175656_a(base.func_177981_b(i),Blocks.field_150350_a.func_176223_P());
            }
        });
    }
    static void ui(ServerWorld w,PlayerEntity p,int t){
        if(t==45)((ServerPlayerEntity)p).func_71033_a(GameType.CREATIVE);
    }
    static void inspect(Minecraft m,int t)throws Exception{
        m.func_193033_an().func_191788_b();
        m.field_71474_y.field_74319_N=false;
        if(t==64){
            ItemStack disc=stack(J+"gallimimus_genome");
            disc.func_196082_o().func_74768_a("DNAQuality",65);
            disc.func_196082_o().func_74778_a("Genetics","CGGATCATTA");
            StringBuilder lines=new StringBuilder();
            for(net.minecraft.util.text.ITextComponent line:disc.func_82840_a(m.field_71439_g,net.minecraft.client.util.ITooltipFlag.TooltipFlags.NORMAL))lines.append(line.getString());
            ok(lines.toString().contains("CGGATCATTA")&&lines.toString().contains("65%")&&lines.toString().contains("组合机"),"DNA 说明 "+lines);
            int[] qualities={25,26,50,51,75,76,100};String colors="c66eeaa";
            for(int i=0;i<qualities.length;i++){
                disc.func_196082_o().func_74768_a("DNAQuality",qualities[i]);
                boolean seen=false;
                for(net.minecraft.util.text.ITextComponent line:disc.func_82840_a(m.field_71439_g,net.minecraft.client.util.ITooltipFlag.TooltipFlags.NORMAL))
                    if(line.getString().contains("§"+colors.charAt(i)+"DNA 品质 · "+qualities[i]+"%"))seen=true;
                ok(seen,"原版品质颜色阈值 "+qualities[i]);
            }
            ok(stack(J+"storage_disc").func_82840_a(m.field_71439_g,net.minecraft.client.util.ITooltipFlag.TooltipFlags.NORMAL).stream().anyMatch(line->line.getString().contains("空白光盘")),"空盘说明");
            m.func_147108_a(new CreativeScreen(m.field_71439_g));return;
        }
        if(t==244){m.func_147108_a(null);return;}
        CreativeScreen view=(CreativeScreen)m.field_71462_r;
        int group=(t-80)/22;
        ItemGroup tab=tabs()[group];
        if((t-80)%22==0){
            java.lang.reflect.Field page=CreativeScreen.class.getDeclaredField("tabPage");
            page.setAccessible(true);page.setInt(null,tab.getTabPage());
            call(view,"func_147050_b",tab);
            return;
        }
        ok((int)read(CreativeScreen.class,"field_147058_w")==tab.func_78021_a(),"分类切换 "+group);
        ok(tab.func_242392_c().getString().contains("侏罗纪"),"标签名 "+tab.func_242392_c().getString());
        ScreenShotHelper.func_148259_a(m.field_71412_D,"QA-park-"+group+".png",m.func_228018_at_().func_198109_k(),m.func_228018_at_().func_198091_l(),m.func_147110_a(),msg->System.out.println("JC_QA park "+msg.getString()));
    }
}

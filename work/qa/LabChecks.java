package local.test;
import java.util.*;
import net.minecraft.entity.item.PaintingEntity;
import net.minecraft.loot.*;
import net.minecraft.block.*;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.*;
import net.minecraft.inventory.container.*;
import net.minecraft.item.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.tileentity.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.items.*;
import static local.test.Checks.*;

class LabChecks {
    static final String J="jurassicraft:";
    static final Random RNG=new Random(117021);
    static final String[] species={"brachiosaurus","dilophosaurus","gallimimus","parasaurolophus","triceratops","tyrannosaurus","velociraptor"};
    static boolean ui(){return System.getProperty("jurassic.scenario","").startsWith("labui");}
    static Class<?> c()throws Exception{return Class.forName("local.jurassic.Specimens");}
    static ItemStack finish(ItemStack stack,int step)throws Exception{return (ItemStack)call(c(),"finish",stack,ItemStack.field_190927_a,step,RNG,70);}
    static void run(ServerWorld w,PlayerEntity p){
        test("MURAL",()->gallery(w,p));
        test("DISC_LOOT",()->loot(w,p));
        test("CROPS",()->crops(w,p));
        test("LAB_LAYERS",()->layers(w,p));
        test("LAB_FOSSILS",()->fossils(w,p));
        test("LAB_PLANTS",()->botany(w,p));
        test("LAB_PARALLEL",()->batch(w,p));
        test("LAB_DISPATCH",()->dispatch(w,p));
        test("LAB_RECOVERY",()->recovery(w,p));
    }
    static void gallery(ServerWorld w,PlayerEntity p)throws Exception{
        BlockPos anchor=p.func_233580_cy_().func_177982_a(0,4,14);
        // 复进同一 QA 世界时复用原画，避免每次加高墙面直至与旧画相撞。
        PaintingEntity mural=null;
        for(PaintingEntity a:w.func_217357_a(PaintingEntity.class,new AxisAlignedBB(anchor).func_186662_g(8))){
            if(!a.func_200600_R().getRegistryName().toString().equals(J+"mural")||!a.func_70089_S()||!anchor.equals(a.func_174857_n()))continue;
            ok(mural==null,"同一锚点重复生成壁画");
            ok(a.func_70518_d()&&a.func_82329_d()==128&&a.func_82330_g()==64,"重载壁画存续");
            System.out.println("JC_QA MURAL_RELOAD OK");mural=a;
        }
        boolean reloaded=mural!=null;
        if(!reloaded){
            for(int x=-6;x<=6;x++)for(int y=-4;y<=4;y++){
                BlockPos q=anchor.func_177982_a(x,y,0);
                w.func_175656_a(q.func_177972_a(Direction.SOUTH),Blocks.field_150348_b.func_176223_P());
                w.func_175656_a(q,Blocks.field_150350_a.func_176223_P());
            }
            mural=(PaintingEntity)make(J+"mural",w);
        }
        for(int i=0;i<11;i++){
            call(mural,"anchor",anchor,Direction.NORTH,i);
            ok(mural.func_70518_d(),"墙面 "+i);
            CompoundNBT save=mural.func_189511_e(new CompoundNBT());
            PaintingEntity copy=(PaintingEntity)make(J+"mural",w);copy.func_70020_e(save);
            ok(mural.field_70522_e==copy.field_70522_e&&copy.func_82329_d()>=64,"画作存读 "+i);
        }
        call(mural,"anchor",anchor,Direction.NORTH,1);
        if(!reloaded)ok(w.func_217376_c(mural),"挂画");
        ok(mural.func_70518_d()&&mural.func_70089_S(),"切换后挂画存续");
    }
    static void loot(ServerWorld w,PlayerEntity p)throws Exception{
        for(String n:new String[]{"jurassicraft_theme","dont_move_a_muscle","troodons_and_raptors"}){
            MusicDiscItem disc=(MusicDiscItem)item(J+"disc_"+n);ok(disc.func_185075_h()!=null&&disc.func_185075_h().getRegistryName().toString().equals(J+"music_disc."+n),"唱片 "+n);
        }
        LootContext ctx=new LootContext.Builder(w).func_216015_a(LootParameters.field_237457_g_,p.func_213303_ch()).func_216022_a(LootParameterSets.field_216261_b);
        for(String kind:new String[]{J+"chests/relics","minecraft:chests/simple_dungeon","minecraft:chests/desert_pyramid"}){
            LootTable table=w.func_73046_m().func_200249_aQ().func_186521_a(new ResourceLocation(kind));
            boolean figure=false,disc=false;
            for(int i=0;i<30;i++)for(ItemStack s:table.func_216113_a(ctx)){
                String id=s.func_77973_b().getRegistryName().toString();
                if(id.startsWith(J+"action_figure_"))figure=true;
                if(id.startsWith(J+"disc_"))disc=true;
            }
            ok(figure&&disc,"探索战利品 "+kind);
        }
    }
    static void crops(ServerWorld w,PlayerEntity p)throws Exception{
        BlockPos b=p.func_233580_cy_().func_177982_a(-3,0,-3);
        for(String key:new String[]{"wild_onion","ajuginucula_smithii"}){
            CropsBlock crop=(CropsBlock)block(J+key);
            w.func_175656_a(b,Blocks.field_150458_ak.func_176223_P());
            for(int i=0;i<=crop.func_185526_g();i++)w.func_175656_a(b.func_177984_a(),crop.func_185528_e(i));
            List<ItemStack> drops=Block.func_220070_a(crop.func_185528_e(crop.func_185526_g()),w,b.func_177984_a(),null);
            ok(!drops.isEmpty()&&drops.get(0).func_77973_b()==item(J+(key.equals("wild_onion")?"onion":"ajuginucula_smithii_seeds")),"作物种子 "+key);
            w.func_175656_a(b.func_177984_a(),Blocks.field_150350_a.func_176223_P());
        }
        Block peat=block(J+"peat");
        w.func_175656_a(b,peat.func_176223_P());w.func_175656_a(b.func_177972_a(Direction.EAST),Blocks.field_150355_j.func_176223_P());
        peat.func_225542_b_(peat.func_176223_P(),w,b,RNG);
        ok(w.func_180495_p(b).func_177229_b(net.minecraft.state.properties.BlockStateProperties.field_208133_ah)==7,"泥炭保水");
        w.func_175656_a(b.func_177972_a(Direction.EAST),Blocks.field_150350_a.func_176223_P());w.func_175656_a(b,Blocks.field_150350_a.func_176223_P());
    }
    static void layers(ServerWorld w,PlayerEntity p)throws Exception{
        int x=p.func_233580_cy_().func_177958_n(),z=p.func_233580_cy_().func_177952_p();
        int early=0,late=0;
        BlockPos.Mutable m=new BlockPos.Mutable();
        for(int dx=-48;dx<48;dx++)for(int dz=-48;dz<48;dz++){
            if(!w.func_175667_e(new BlockPos(x+dx,45,z+dz)))continue;
            for(int y=28;y<=65;y++){
                m.func_181079_c(x+dx,y,z+dz);String id=w.func_180495_p(m).func_177230_c().getRegistryName().func_110623_a();
                if(!id.startsWith("deposit_"))continue;
                if(id.endsWith("brachiosaurus")||id.endsWith("dilophosaurus")){ok(y>=37&&y<=50,"侏罗纪 "+y);early++;}
                else{ok(y>=43&&y<=60,"白垩纪 "+y);late++;}
            }
        }
        System.out.println("JC_QA 地层 early="+early+" late="+late);ok(early>0&&late>0,"缺地层");
    }
    static void fossils(ServerWorld w,PlayerEntity p)throws Exception{
        int count=0;
        String[][] names=(String[][])read(c(),"BONES");
        for(int i=0;i<species.length;i++){
            String code=J+species[i]+"_";
            for(String part:names[i]){
                ItemStack raw=stack(code+part),fresh=stack(code+part+"_fresh");
                ok(!fresh.func_190926_b()&&!raw.func_190926_b(),"缺骨 "+code+part);
                fresh.func_196082_o().func_74768_a("DNAQuality",65);
                fresh.func_196082_o().func_74778_a("Genetics","GGAAACTTCA");
                ItemStack s=finish(fresh,0);
                ok(s.func_77973_b()==item(code+"tissue"),"鲜骨组织");
                s=finish(s,2);
                ok(s.func_77973_b()==item(code+"genome")&&s.func_77978_p().func_74762_e("DNAQuality")==65&&s.func_77978_p().func_74779_i("Genetics").equals("GGAAACTTCA"),"鲜骨光盘");
                ok(call(c(),"process",raw.func_77973_b(),0,RNG)==item(code+"tissue"),"古骨输入");
                count++;
            }
            ItemStack meat=stack(code+"meat");
            meat.func_196082_o().func_74768_a("DNAQuality",80);
            ItemStack disk=finish(meat,1);
            ok(disk.func_77973_b()==item(code+"genome")&&disk.func_77978_p().func_74762_e("DNAQuality")==80,"鲜肉光盘");
            for(int j=0;j<15;j++)ok(finish(stack(J+"encased_"+species[i]),8).func_77973_b().getRegistryName().toString().startsWith(code),"包裹物种串号");
        }
        ok(count==59,"59 个部件");
        for(int i=0;i<8;i++)ok(finish(stack(J+"amber_aphid"),1).func_77973_b().getRegistryName().toString().endsWith("_plant_genome"),"蚜虫琥珀");
    }
    static ItemUseContext ctx(PlayerEntity p,BlockPos a){
        return new ItemUseContext(p,Hand.MAIN_HAND,new BlockRayTraceResult(new Vector3d(a.func_177958_n()+.5,a.func_177956_o()+1,a.func_177952_p()+.5),Direction.UP,a,false));
    }
    static void botany(ServerWorld w,PlayerEntity p)throws Exception{
        List<?> plants=(List<?>)read(c(),"PLANTS");ok(plants.size()==21,"古植物数量");
        BlockPos base=p.func_233580_cy_().func_177982_a(3,0,-2);
        ItemStack previous=p.func_184614_ca();
        try{
            for(Object key:plants){
                String prefix=J+key;
                ItemStack tissue=stack(prefix+"_plant_tissue");
                ItemStack disk=finish(tissue,2);
                ok(disk.func_77973_b()==item(prefix+"_plant_genome"),"植物测序 "+key);
                ItemStack spare=disk.func_77946_l();spare.func_196082_o().func_74768_a("DNAQuality",100);
                disk=(ItemStack)call(c(),"finish",disk,spare,7,RNG,0);
                ok(disk.func_77978_p().func_74762_e("DNAQuality")==100,"组合");
                ItemStack dna=finish(disk,3),callus=finish(dna,4);
                ok(dna.func_77973_b()==item(prefix+"_plant_dna")&&callus.func_77973_b()==item(prefix+"_callus"),"植物 DNA 合成 "+key);
                w.func_175656_a(base.func_177984_a(),Blocks.field_150350_a.func_176223_P());
                w.func_175656_a(base,Blocks.field_150458_ak.func_176223_P());
                p.func_184611_a(Hand.MAIN_HAND,callus);
                ok(callus.func_77973_b().func_195939_a(ctx(p,base))==ActionResultType.SUCCESS,"种植 "+key);
                ok(w.func_180495_p(base.func_177984_a()).func_177230_c()==block(prefix)&&callus.func_190926_b(),"愈伤组织未落地 "+key);
            }
        }finally{p.func_184611_a(Hand.MAIN_HAND,previous);w.func_175656_a(base.func_177984_a(),Blocks.field_150350_a.func_176223_P());w.func_175656_a(base,Blocks.field_150350_a.func_176223_P());}
    }
    static void batch(ServerWorld w,PlayerEntity p)throws Exception{
        int x=-5;
        while((w.func_82737_E()+p.func_233580_cy_().func_177958_n()+x)%10!=0)x++;
        BlockPos a=p.func_233580_cy_().func_177982_a(x,1,-2);
        for(int n:new int[]{3,5}){
            BlockState st=block(J+(n==3?"dna_sequencer":"incubator")).func_176223_P();
            w.func_175656_a(a,Blocks.field_150350_a.func_176223_P());w.func_175656_a(a,st);
            TileEntity te=w.func_175625_s(a);ISidedInventory inv=(ISidedInventory)te;ITickableTileEntity tick=(ITickableTileEntity)te;
            IItemHandler top=te.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY,Direction.UP).orElseThrow(IllegalStateException::new);
            IItemHandler out=te.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY,Direction.DOWN).orElseThrow(IllegalStateException::new);
            ok(!top.insertItem(0,new ItemStack(Items.field_151045_i),false).func_190926_b(),"拒收错误材料");
            for(int i=0;i<n;i++)ok(top.insertItem(i,stack(J+species[i]+(n==3?"_tissue":"_egg")),false).func_190926_b(),"漏斗入口");
            ItemStack cost=stack(J+(n==3?"storage_disc":"peat_moss"));cost.func_190920_e(n);inv.func_70299_a(9,cost);
            int[] heat=(int[])read(te,"heat");for(int i=0;i<5;i++)heat[i]=10+i*20;
            tick.func_73660_a();
            CompoundNBT pending=te.func_189517_E_();
            ok(pending.func_74767_n("Automatic")&&inv.func_191420_l(),"并行耗材");
            pending.func_74772_a("Finish",w.func_82737_E());
            for(int i=0;i<n-1;i++){ok(pending.func_74764_b("Batch"+i),"缺通道 "+i);pending.func_74772_a("Until"+i,w.func_82737_E());}
            te.func_230337_a_(st,pending);
            for(int i=18;i<27;i++)inv.func_70299_a(i,new ItemStack(Items.field_151045_i));
            tick.func_73660_a();ok(te.func_189517_E_().func_74764_b("Sample"),"成品满时保留材料");
            for(int i=18;i<27;i++)inv.func_70304_b(i);
            tick.func_73660_a();
            for(int i=0;i<n;i++){
                ItemStack result=out.extractItem(i,1,false);
                ok(result.func_77973_b()==item(J+species[i]+(n==3?"_genome":"_hatched_egg")),"产物错位 "+i);
                if(n==5)ok(result.func_77978_p().func_74767_n("Gender")==(i>2),"温度 "+i);
            }
            tick.func_73660_a();ok(inv.func_191420_l(),"重复出料");
            w.func_175656_a(a,Blocks.field_150350_a.func_176223_P());
        }
    }
    static BlockPos labPos(ServerWorld w,PlayerEntity p,int dz){
        int x=-5;while((w.func_82737_E()+p.func_233580_cy_().func_177958_n()+x)%10!=0)x++;
        return p.func_233580_cy_().func_177982_a(x,2,dz);
    }
    static TileEntity placeLab(ServerWorld w,PlayerEntity p,BlockPos at,String id,String name)throws Exception{
        Block device=block(J+id);
        BlockState st=device.func_176223_P();
        w.func_175656_a(at,Blocks.field_150350_a.func_176223_P());
        ok(w.func_175656_a(at,st),"摆放 "+id);
        ItemStack named=stack(J+id);named.func_200302_a(new net.minecraft.util.text.StringTextComponent(name));
        device.func_180633_a(w,at,st,p,named);
        TileEntity tile=w.func_175625_s(at);
        CompoundNBT data=tile.func_189515_b(new CompoundNBT());
        ok(data.func_74779_i("CustomName").equals(name),"放置时丢名 "+id);
        tile.func_230337_a_(st,data);
        ok(((net.minecraft.util.text.ITextComponent)call(tile,"title")).getString().equals(name),"读档时丢名 "+id);
        return tile;
    }
    static void accelerate(TileEntity tile,ServerWorld w){
        CompoundNBT n=tile.func_189515_b(new CompoundNBT());
        n.func_74772_a("Finish",w.func_82737_E());
        tile.func_230337_a_(tile.func_195044_w(),n);
        ((ITickableTileEntity)tile).func_73660_a();
    }
    static ItemStack marked(String id,String name){
        ItemStack s=stack(J+id);s.func_196082_o().func_74778_a("ResearchSample",name);return s;
    }
    static void supplies(IInventory inv,int count){
        ItemStack tubes=marked("empty_test_tube","A"),bases=marked("dna_base_material","B");
        tubes.func_190920_e(count);bases.func_190920_e(count);inv.func_70299_a(9,tubes);inv.func_70299_a(10,bases);
    }
    static void dispatch(ServerWorld w,PlayerEntity p)throws Exception{
        BlockPos at=labPos(w,p,-3);
        TileEntity te=placeLab(w,p,at,"dna_synthesizer","研究所A线");
        ISidedInventory inv=(ISidedInventory)te;
        ITickableTileEntity tick=(ITickableTileEntity)te;
        ItemStack master=marked("brachiosaurus_genome","原盘");
        master.func_196082_o().func_74768_a("DNAQuality",100);
        master.func_196082_o().func_74778_a("Genetics","AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA");
        inv.func_70299_a(0,master.func_77946_l());supplies(inv,1);
        tick.func_73660_a();
        for(int i=19;i<27;i++)inv.func_70299_a(i,new ItemStack(Items.field_151045_i,64));
        accelerate(te,w);
        CompoundNBT data=te.func_189517_E_();
        ok(inv.func_70301_a(18).func_190926_b()&&data.func_74764_b("Sample"),"单个空位提前返还母盘");
        NonNullList<ItemStack> pending=NonNullList.func_191197_a(5,ItemStack.field_190927_a);
        ItemStackHelper.func_191283_b(data.func_74775_l("Prepared"),pending);
        ItemStack product=pending.get(0);
        ok(!product.func_190926_b()&&product.func_77973_b()==item(J+"brachiosaurus_sample"),"堵塞时固定产物");
        te.func_230337_a_(te.func_195044_w(),data);
        ItemStack incompatible=product.func_77946_l();
        incompatible.func_196082_o().func_74778_a("Genetics","不同基因");
        inv.func_70299_a(20,incompatible);tick.func_73660_a();
        ok(inv.func_70301_a(18).func_190926_b()&&incompatible.func_190916_E()==1,"不同基因不得合堆");
        inv.func_70299_a(20,product.func_77946_l());
        tick.func_73660_a();
        ok(ItemStack.func_77989_b(master,inv.func_70301_a(18))&&inv.func_70301_a(20).func_190916_E()==2,"返还原盘及同标签成品合堆");
        inv.func_174888_l();
        java.lang.reflect.Constructor<?> constructor=Class.forName("local.jurassic.LabMenu").getDeclaredConstructors()[0];
        constructor.setAccessible(true);
        Container menu=(Container)constructor.newInstance(27,p.field_71071_by,te,3);
        ok(!menu.func_75140_a(p,1)&&!menu.func_75140_a(p,106)&&menu.func_75140_a(p,105),"合成仪按钮范围");
        te.func_230337_a_(te.func_195044_w(),te.func_189517_E_());
        ok(te.func_189517_E_().func_74767_n("CycleDisc"),"连续合成模式读档");
        inv.func_70299_a(0,master.func_77946_l());supplies(inv,2);
        for(int i=0;i<2;i++){
            tick.func_73660_a();
            ok(inv.func_70301_a(0).func_190926_b(),"自动投入母盘");
            accelerate(te,w);
            ok(ItemStack.func_77989_b(master,inv.func_70301_a(0)),"连续合成母盘返回");
            ok(inv.func_70301_a(18).func_77973_b()==item(J+"brachiosaurus_sample")&&inv.func_70301_a(18).func_190916_E()==1,"连续合成产物 "+i);
            inv.func_70304_b(18);
        }
        tick.func_73660_a();
        ok(ItemStack.func_77989_b(master,inv.func_70301_a(0))&&inv.func_70301_a(9).func_190926_b()&&inv.func_70301_a(10).func_190926_b(),"无耗材不拿走母盘");
        inv.func_174888_l();w.func_175656_a(at,Blocks.field_150350_a.func_176223_P());
    }
    static void recovery(ServerWorld w,PlayerEntity p)throws Exception{
        BlockPos at=labPos(w,p,4);
        placeLab(w,p,at,"feeder","食草区");
        TileEntity te=placeLab(w,p,at,"dna_synthesizer","研究所B线");
        ISidedInventory inv=(ISidedInventory)te;
        inv.func_70299_a(0,marked("brachiosaurus_genome","原盘"));supplies(inv,1);
        ((ITickableTileEntity)te).func_73660_a();
        CompoundNBT data=te.func_189517_E_();
        ok(data.func_74767_n("Automatic")&&inv.func_191420_l(),"拆机前确实已开始");
        te.func_230337_a_(te.func_195044_w(),data);
        w.func_175656_a(at,Blocks.field_150350_a.func_176223_P());
        List<String> returned=new ArrayList<>();
        for(net.minecraft.entity.item.ItemEntity entity:w.func_217357_a(net.minecraft.entity.item.ItemEntity.class,new AxisAlignedBB(at).func_186662_g(1))){
            ItemStack item=entity.func_92059_d();
            if(item.func_77978_p()!=null&&item.func_77978_p().func_74764_b("ResearchSample")){
                ok(item.func_190916_E()==1,"拆机退料份数");
                returned.add(item.func_77978_p().func_74779_i("ResearchSample"));entity.func_70106_y();
            }
        }
        Collections.sort(returned);
        ok(returned.equals(Arrays.asList("A","B","原盘")),"拆机退还原盘与两件原耗材 "+returned);
    }
    static void openSynth(ServerWorld w,PlayerEntity p)throws Exception{
        TileEntity te=placeLab(w,p,labPos(w,p,-3),"dna_synthesizer","研究所A线");
        call(te,"open",p);
    }
    static void checkSynth(Minecraft mc,int t)throws Exception{
        net.minecraft.client.gui.screen.Screen view=mc.field_71462_r;
        ok(view!=null&&view.getClass().getName().equals("local.jurassic.LabView"),"合成仪界面 "+view);
        ok("研究所A线".equals(((net.minecraft.util.text.ITextComponent)read(view,"field_230704_d_")).getString()),"自定义标题同步");
        int[] data=(int[])read(mc.field_71439_g.field_71070_bA,"view");
        ok(data[11]==(t==317?0:1),"母盘返回按钮回传 "+t);
        if(t==317){
            int x=(int)read(view,"field_147003_i"),y=(int)read(view,"field_147009_r");
            ok(view.func_231044_a_(x+207,y+176,0),"母盘回送按钮单击");
        }else{
            mc.func_193033_an().func_191788_b();
            ScreenShotHelper.func_148259_a(mc.field_71412_D,"QA-synthesizer.png",mc.func_228018_at_().func_198109_k(),
                mc.func_228018_at_().func_198091_l(),mc.func_147110_a(),msg->System.out.println("JC_QA LAB_SYNTH_SHOT "+msg.getString()));
        }
    }
    static void open(PlayerEntity p,ServerWorld w)throws Exception{
        BlockPos pos=p.func_233580_cy_().func_177982_a(3,1,3);
        TileEntity te=w.func_175625_s(pos);ok(te!=null,"测试设备");
        IInventory inv=(IInventory)te;
        for(int i=0;i<5;i++)inv.func_70299_a(i,stack(J+species[i]+"_egg"));
        call(te,"open",p);
        Container menu=p.field_71070_bA;
        ok(menu.getClass().getName().equals("local.jurassic.LabMenu"),"打开孵化器");
        p.field_71071_by.func_70299_a(22,stack(J+"peat_moss"));
        ok(!menu.func_82846_b(p,40).func_190926_b()&&inv.func_70301_a(9).func_77973_b()==item(J+"peat_moss"),"Shift 耗材");
        for(int i=0;i<5;i++)ok(menu.func_75140_a(p,i*21+2+4*i),"调整通道 "+i);
        ok(!menu.func_75140_a(p,105)&&!menu.func_75140_a(p,-1),"拒绝越界");
    }
    static void inspect(Minecraft m)throws Exception{
        ok(m.field_71462_r!=null&&m.field_71462_r.getClass().getName().equals("local.jurassic.LabView"),"界面同步 "+m.field_71462_r);
        int[] view=(int[])read(m.field_71439_g.field_71070_bA,"view");
        ok(view[5]==10&&view[9]==90,"温度同步 "+Arrays.toString(view));
        net.minecraft.util.ScreenShotHelper.func_148259_a(m.field_71412_D,"QA-incubator.png",m.func_228018_at_().func_198109_k(),m.func_228018_at_().func_198091_l(),m.func_147110_a(),msg->System.out.println("JC_QA labui "+msg.getString()));
    }
}


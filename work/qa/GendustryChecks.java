package local.test;
import java.util.*;
import forestry.api.apiculture.*;
import forestry.api.apiculture.genetics.*;
import forestry.api.arboriculture.genetics.*;
import forestry.api.lepidopterology.genetics.*;
import genetics.api.root.*;
import genetics.api.root.components.*;
import genetics.api.alleles.*;
import genetics.api.individual.*;
import genetics.api.organism.*;
import genetics.api.mutation.*;
import net.minecraft.client.Minecraft;
import net.minecraft.block.*;
import net.minecraft.entity.player.*;
import net.minecraft.item.*;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.container.Container;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.tileentity.*;
import net.minecraft.util.Direction;
import net.minecraft.util.math.*;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.items.*;
import net.minecraftforge.fluids.*;
import net.minecraftforge.fluids.capability.*;
import net.minecraftforge.energy.*;
import static local.test.Checks.*;

@SuppressWarnings({"unchecked","rawtypes"})
final class GendustryChecks{
    static final String ID="gendustry:";
    static Class<?> gene()throws Exception{return Class.forName("jurassic.ports.GendustryGenes");}
    static IIndividualRoot root(String id)throws Exception{return (IIndividualRoot)call(gene(),"root",id);}
    static ItemStack full(IIndividualRoot r)throws Exception{
        ItemStack out=stack(ID+"gene_template");IIndividual member=r.getDefaultMember();
        for(IChromosomeType t:r.getKaryotype())if(t!=null&&!t.isEmpty())call(gene(),"write",out,r,t,member.getGenome().getActiveAllele(t));
        return out;
    }
    static TileEntity setup(ServerWorld w,BlockPos pos,String name)throws Exception{
        w.func_217377_a(pos,false);w.func_175656_a(pos,block(ID+name).func_176223_P());
        TileEntity tile=w.func_175625_s(pos);ok(tile!=null&&read(tile,"type").equals(name),"设备 "+name);
        IEnergyStorage power=tile.getCapability(CapabilityEnergy.ENERGY).orElse(null);
        if(power!=null)for(int i=0;i<1200&&power.receiveEnergy(10000,false)>0;i++){}
        return tile;
    }
    static IInventory machine(TileEntity u)throws Exception{return (IInventory)read(u,"work");}
    static IFluidHandler tank(TileEntity u){return u.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY,Direction.EAST).orElse(null);}
    static IItemHandler pipe(TileEntity u,Direction face){return u.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY,face).orElse(null);}
    static FluidStack liquid(String id,int n){return new FluidStack(net.minecraftforge.registries.ForgeRegistries.FLUIDS.getValue(new net.minecraft.util.ResourceLocation(ID+id)),n);}
    static void tick(TileEntity tile,int n){for(int i=0;i<n;i++)((ITickableTileEntity)tile).func_73660_a();}
    static void fill(IInventory inv,int k,String id,int count){ItemStack s=stack(ID+id);s.func_190920_e(count);inv.func_70299_a(k,s);}
    static void redstone(ServerWorld w,BlockPos pos)throws Exception{
        TileEntity unit=setup(w,pos,"industrial_apiary");
        IInventory hive=(IInventory)call(unit,"apiary");
        BlockPos signal=pos.func_177984_a();
        ok(w.func_175623_d(signal)&&!w.func_175640_z(pos),"测试蜂箱上方应为空且未通电");
        ok((int)read(unit,"redstoneMode")==0,"新蜂箱默认始终运行");
        IIndividualRoot bees=root("bee");
        ItemStack drone=bees.createStack(bees.getDefaultMember(),EnumBeeType.DRONE);
        fill(hive,2,"upgrade_auto",1);fill(hive,3,"upgrade_territory",4);
        ok((float)call(hive,"getTerritoryModifier",null,1F)==5F,"活动范围升级上限");
        try{
            for(int pulse=0;pulse<2;pulse++){
                if(pulse==1)w.func_175656_a(signal,block("minecraft:redstone_block").func_176223_P());
                ok(w.func_175640_z(pos)==(pulse==1),"相邻红石电平 "+pulse);
                for(int mode=0;mode<4;mode++){
                    boolean allowed=mode==0||mode==1&&pulse==1||mode==2&&pulse==0;
                    write(unit,"redstoneMode",mode);
                    // 检查真实蜂箱 tick 是否把暂存的雄蜂装回，不依赖天气、花或蜂后状态。
                    hive.func_70299_a(1,ItemStack.field_190927_a);hive.func_70299_a(9,drone.func_77946_l());
                    tick(unit,1);
                    ok(hive.func_70301_a(1).func_190926_b()!=allowed&&hive.func_70301_a(9).func_190926_b()==allowed,"自动补蜂模式 "+mode+" 电平 "+pulse);
                    CompoundNBT data=unit.func_189515_b(new CompoundNBT());
                    TileEntity back=TileEntity.func_235657_b_(w.func_180495_p(pos),data);
                    ok(data.func_74764_b("rsmode")&&data.func_74771_c("rsmode")==mode&&back!=null&&(int)read(back,"redstoneMode")==mode,"写盘重读 "+mode);
                    ok(((IInventory)call(back,"apiary")).func_70301_a(3).func_190916_E()==4,"保留升级卡");
                }
            }
            CompoundNBT old=unit.func_189515_b(new CompoundNBT());old.func_82580_o("rsmode");
            TileEntity back=TileEntity.func_235657_b_(w.func_180495_p(pos),old);
            ok((int)read(back,"redstoneMode")==2,"旧本地蜂箱继续断电运行");
            old.func_74774_a("rsmode",(byte)99);
            ok((int)read(TileEntity.func_235657_b_(w.func_180495_p(pos),old),"redstoneMode")==3,"非法档位停止");
        }finally{
            if(w.func_180495_p(signal).func_177230_c()==block("minecraft:redstone_block"))w.func_217377_a(signal,false);
            hive.func_174888_l();
        }
        TileEntity other=setup(w,pos,"sampler");
        ok(!other.func_189515_b(new CompoundNBT()).func_74764_b("rsmode"),"不改变其他机器存档");
    }
    static void run(ServerWorld w,PlayerEntity p){
        BlockPos pos=p.func_233580_cy_().func_177982_a(2,57,4);
        test("GEND_REDSTONE",()->redstone(w,pos));
        for(String kind:new String[]{"bee","tree","butterfly"})test("GEND_ROOT_"+kind,()->{
            IIndividualRoot r=root(kind);ok(r!=null,"林业未注册 "+kind);
            IIndividual base=r.getDefaultMember();
            IOrganismType type=r instanceof IBeeRoot?EnumBeeType.DRONE:r instanceof ITreeRoot?EnumGermlingType.SAPLING:EnumFlutterType.BUTTERFLY;
            ItemStack target=r.createStack(base,type);
            ok(r==call(gene(),"root",target),"识别 "+target);
            ItemStack tmpl=full(r);
            System.out.println("JC_QA GEND_SPECIES "+kind+" traits="+call(gene(),"size",r)+" defaults="+r.getIndividualTemplates().size()+" stack="+target.func_77973_b().getRegistryName());
            for(IChromosomeType t:r.getKaryotype())if(!t.isEmpty()){
                IAllele a=base.getGenome().getActiveAllele(t);
                genetics.api.alleles.IAlleleRegistry registry=genetics.api.GeneticsAPI.apiInstance.getAlleleRegistry();
                if(!t.isValid(a)||registry.isBlacklisted(a.getRegistryName())||!registry.getAllele(a.getRegistryName()).isPresent())
                    System.out.println("JC_QA GEND_TRAIT "+t.getName()+" "+a.getRegistryName()+" valid="+t.isValid(a)+" blacklisted="+registry.isBlacklisted(a.getRegistryName())+" present="+registry.getAllele(a.getRegistryName()).isPresent());
            }
            ItemStack clone=(ItemStack)call(gene(),"replicate",tmpl);
            ok(r.getType(clone).orElse(null)==(r instanceof IBeeRoot?EnumBeeType.QUEEN:type),"完整模板 "+kind);
            ItemStack mark=(ItemStack)call(gene(),"sample",target,new Random(13));
            ItemStack imprint=(ItemStack)call(gene(),"imprint",target,tmpl);
            ok(r.getType(imprint).orElse(null)==type,"刻印保留形态");
            ItemStack added=(ItemStack)call(gene(),"merge",stack(ID+"gene_template"),mark);
            ok(((Map)call(gene(),"readCard",r,added)).size()==1,"样本模板");
            if(kind.equals("bee")){
                ItemStack legacy=stack(ID+"gene_template");
                CompoundNBT old=legacy.func_190925_c("GendustryBee");
                old.func_74778_a("speed","forestry:bool_true");old.func_74778_a("tolerates_rain","forestry:bool_false");
                Map restored=(Map)call(gene(),"readCard",r,legacy);
                ok(restored.size()==2&&restored.containsKey(BeeChromosomes.TOLERATES_RAIN)&&restored.containsKey(BeeChromosomes.CAVE_DWELLING),"旧重名键");
                ItemStack queen=(ItemStack)call(gene(),"imprint",clone,added);
                ok(((IIndividual)call(gene(),"member",queen)).getMate().isPresent(),"蜂王配偶保留");
            }
        });
        test("GEND_COLORS",()->{
            IBeeRoot r=(IBeeRoot)root("bee");
            IMutationContainer container=r.getComponent(ComponentKeys.MUTATIONS);
            int n=0;
            for(Object obj:container.getMutations(true)){
                IMutation route=(IMutation)obj;
                IAlleleBeeSpecies species=(IAlleleBeeSpecies)route.getResultingSpecies();
                if(!"gendustry".equals(species.getRegistryName().func_110624_b()))continue;
                String id=species.getRegistryName().func_110623_a().replace("species_","");
                ItemStack bee=r.createStack(species,EnumBeeType.DRONE);
                ok(r.create(bee).get().getGenome().getPrimary()==species,"新蜂种读回 "+id);
                ok(!species.getProducts().getPossibleStacks().isEmpty(),"蜂巢产出 "+id);
                if(!id.equals("derpious")){
                    ItemStack product=species.getProducts().getPossibleStacks().iterator().next();
                    ok(product.func_77973_b()==item(ID+"honey_comb_"+id),"彩色蜂巢 "+id+" "+product);
                    forestry.api.recipes.ICentrifugeRecipe recipe=(forestry.api.recipes.ICentrifugeRecipe)w.func_199532_z().func_215367_a(new net.minecraft.util.ResourceLocation(ID+"centrifuge/"+id)).get();
                    ok(recipe.getInput().test(product)&&recipe.getProducts(new Random(4)).stream().anyMatch(s->s.func_77973_b()==item(ID+"honey_drop_"+id)),"离心产物 "+id);
                }
                n++;
            }
            ok(n==17&&r.getIndividualTemplates().size()>=61,"原整合包的额外蜂种 "+n+" 总共 "+r.getIndividualTemplates().size());
            System.out.println("JC_QA GEND_BEE_COUNT "+r.getIndividualTemplates().size()+" custom="+n);
        });
        test("GEND_TOOLS",()->{
            net.minecraft.inventory.CraftingInventory grid=new net.minecraft.inventory.CraftingInventory(new Container(null,5){public boolean func_75145_c(PlayerEntity p){return true;}},3,3);
            net.minecraft.item.crafting.IRecipe recipe=w.func_199532_z().func_215367_a(new net.minecraft.util.ResourceLocation(ID+"gene_and_charge")).orElseThrow(IllegalArgumentException::new);
            grid.func_70299_a(0,stack(ID+"industrial_scoop"));grid.func_70299_a(1,stack("minecraft:redstone"));
            ItemStack tool=recipe.func_77572_b(grid);IEnergyStorage energy=tool.getCapability(CapabilityEnergy.ENERGY).orElse(null);
            ok(energy!=null&&energy.getEnergyStored()==25000&&energy.receiveEnergy(90000,true)==25000&&energy.receiveEnergy(90000,false)==25000,"捕蜂网充电");
            grid.func_70299_a(0,tool);ok(recipe.func_77572_b(grid).func_190926_b(),"拒绝浪费红石");
            grid.func_70299_a(0,stack(ID+"gene_template"));
            ItemStack bee=(ItemStack)call(gene(),"sample",root("bee").createStack(root("bee").getDefaultMember(),EnumBeeType.DRONE),new Random(7));
            grid.func_70299_a(1,bee);ok(!recipe.func_77572_b(grid).func_190926_b(),"样本转模板");
            IIndividualRoot r=root("tree");
            grid.func_70299_a(2,(ItemStack)call(gene(),"sample",r.createStack(r.getDefaultMember(),EnumGermlingType.SAPLING),new Random(8)));
            ok(recipe.func_77572_b(grid).func_190926_b(),"拒绝混合物种");
        });
        test("GEND_COVERS",()->{
            TileEntity tile=setup(w,pos,"sampler");IInventory inv=machine(tile);
            Object covers=read(tile,"covers");int[] sides=(int[])read(covers,"sides");
            BlockPos in=pos.func_177982_a(1,0,0),out=pos.func_177982_a(-1,0,0);
            for(BlockPos at:new BlockPos[]{in,out}){w.func_217377_a(at,false);w.func_175656_a(at,block("minecraft:chest").func_176223_P());}
            IInventory input=(IInventory)w.func_175625_s(in),output=(IInventory)w.func_175625_s(out);
            fill(input,0,"labware",2);fill(input,1,"blank_sample",2);
            sides[Direction.EAST.func_176745_a()]=1;sides[Direction.WEST.func_176745_a()]=2;sides[Direction.NORTH.func_176745_a()]=3;
            tick(tile,24);ok(inv.func_70301_a(1).func_190916_E()==2&&inv.func_70301_a(2).func_190916_E()==2&&input.func_191420_l(),"自动取料");
            ok((int)call(covers,"signal",Direction.NORTH)==15,"缺料指示");
            fill(inv,3,"waste",7);tick(tile,8);ok(inv.func_70301_a(3).func_190926_b()&&output.func_70301_a(0).func_190916_E()==7&&inv.func_70301_a(2).func_190916_E()==2,"只输出成品");
        });
        test("GEND_FLUID",()->{
            int n=0;
            for(String row:new String[]{"mutagen_producer redstone_block 900 mutagen","liquifier porkchop 500 protein","extractor bee_drone_ge 100 liquiddna"}){
                String[] f=row.split(" ");
                TileEntity u=setup(w,pos,f[0]);IInventory inv=machine(u);IFluidHandler t=tank(u);int each=Integer.parseInt(f[2]);
                IItemHandler top=pipe(u,Direction.UP);
                ok(t.fill(liquid(f[3],200),IFluidHandler.FluidAction.EXECUTE)==0,"产液端拒绝灌入");
                ItemStack charge=stack((n==2?"forestry:":"minecraft:")+f[1]);charge.func_190920_e(2);
                ok(top.insertItem(0,charge,false).func_190926_b(),"上侧原料 "+f[0]);
                if(n==2)fill(inv,2,"labware",4);
                tick(u,8);
                ok((int)read(inv,"paid")>0&&inv.func_70301_a(0).func_190916_E()==2,"进度 "+f[0]+" "+read(inv,"status"));
                int paid=(int)read(inv,"paid");w.func_175656_a(pos.func_177984_a(),block("minecraft:redstone_block").func_176223_P());
                tick(u,20);
                ok((int)read(inv,"paid")==paid&&!u.func_189515_b(new CompoundNBT()).func_74764_b("rsmode"),f[0]+" 持续通电停机，不写蜂箱模式");
                w.func_217377_a(pos.func_177984_a(),false);
                CompoundNBT saved=u.func_189515_b(new CompoundNBT());u.func_230337_a_(w.func_180495_p(pos),saved);tick(u,1);
                ok((int)read(inv,"paid")>paid,"中间读档");
                tick(u,2450);
                ok(t.getFluidInTank(0).getAmount()==each*2,"产量 "+t.getFluidInTank(0).getAmount()+" 状态 "+read(inv,"status"));
                if(each*2>=1000){
                    inv.func_70299_a(4,stack("minecraft:bucket"));tick(u,2);
                    ItemStack bucket=pipe(u,Direction.DOWN).extractItem(1,1,false);
                    ok(bucket.func_77973_b()==item(ID+f[3]+"_bucket")&&t.getFluidInTank(0).getAmount()==each*2-1000,"出桶 "+bucket);
                }
                n++;
            }
        });
        test("GEND_JOB",()->{
            IIndividualRoot bee=root("bee");ItemStack card=full(bee);
            TileEntity u=setup(w,pos,"replicator");IInventory inv=machine(u);IFluidHandler t=tank(u);
            inv.func_70299_a(0,card.func_77946_l());tick(u,10);ok((int)read(inv,"status")==3,"缺液停止 "+read(inv,"status"));
            ok(t.fill(liquid("mutagen",1000),IFluidHandler.FluidAction.EXECUTE)==0,"拒收错误液体");
            inv.func_70299_a(4,stack(ID+"liquiddna_bucket"));tick(u,1);
            ok(t.getFluidInTank(0).getAmount()==1000&&inv.func_70301_a(5).func_77973_b()==item("minecraft:bucket"),"空桶返还 "+t.getFluidInTank(0).getAmount()+" in="+inv.func_70301_a(4)+" out="+inv.func_70301_a(5));
            t.fill(liquid("protein",5000),IFluidHandler.FluidAction.EXECUTE);inv.func_70299_a(3,stack("minecraft:stone"));
            tick(u,10);ok((int)read(inv,"status")==4&&t.getFluidInTank(1).getAmount()==5000,"堵塞不扣液体");
            inv.func_70299_a(3,ItemStack.field_190927_a);tick(u,1350);
            ItemStack queen=pipe(u,Direction.DOWN).extractItem(0,1,false);
            ok(bee.getType(queen).orElse(null)==EnumBeeType.QUEEN&&!inv.func_70301_a(0).func_190926_b(),"保留模板输出蜂王 "+read(inv,"status"));
            ok(t.getFluidInTank(1).isEmpty()&&t.getFluidInTank(0).isEmpty(),"两种液体结算");
            u=setup(w,pos,"sampler");inv=machine(u);
            ItemStack drone=bee.createStack(bee.getDefaultMember(),EnumBeeType.DRONE);
            inv.func_70299_a(0,drone.func_77946_l());fill(inv,1,"blank_sample",1);fill(inv,2,"labware",1);
            tick(u,600);ItemStack sample=inv.func_70301_a(3).func_77946_l();
            ok(inv.func_70301_a(0).func_190926_b()&&inv.func_70301_a(1).func_190926_b()&&inv.func_70301_a(2).func_190926_b()&&sample.func_77973_b()==item(ID+"gene_sample"),"取样消耗");
            u=setup(w,pos,"transposer");inv=machine(u);inv.func_70299_a(0,sample);fill(inv,1,"blank_sample",1);fill(inv,2,"labware",1);tick(u,430);
            ok(ItemStack.func_77989_b(sample,inv.func_70301_a(3)),"转录副本");
            u=setup(w,pos,"imprinter");inv=machine(u);inv.func_70299_a(0,drone);inv.func_70299_a(1,card);fill(inv,2,"labware",1);tick(u,740);
            ok(bee.getType(inv.func_70301_a(3)).orElse(null)==EnumBeeType.DRONE&&inv.func_70301_a(1)==card,"刻印 "+read(inv,"status")+" out="+inv.func_70301_a(3)+" tpl="+inv.func_70301_a(1));
        });
        for(String kind:new String[]{"bee","tree"})test("GEND_MUT_"+kind,()->{
            TileEntity u=setup(w,pos,"mutatron_adv");
            prepare(u,kind);IInventory inv=machine(u);
            tick(u,1);ok((int)read(inv,"status")==9&&!(boolean)call(inv,"choose",5000),"选择前保护");
            ok((boolean)call(inv,"choose",0),"选择第一个");
            tick(u,400);ItemStack result=inv.func_70301_a(3);
            ok(!result.func_190926_b()&&tank(u).getFluidInTank(0).isEmpty()&&inv.func_70301_a(0).func_190926_b(),"已结算 "+read(inv,"status"));
            ok(root(kind).getType(result).orElse(null)==(kind.equals("bee")?EnumBeeType.QUEEN:EnumGermlingType.SAPLING),"变异结果 "+result);
        });
    }
    static void prepare(TileEntity u,String kind)throws Exception{
        IIndividualRoot r=root(kind);IMutationContainer all=(IMutationContainer)r.getComponent(ComponentKeys.MUTATIONS);
        IInventory inv=machine(u);
        for(Object obj:all.getMutations(true)){
            IMutation m=(IMutation)obj;
            ItemStack a=r.createStack(m.getFirstParent(),kind.equals("bee")?EnumBeeType.PRINCESS:EnumGermlingType.SAPLING);
            ItemStack b=r.createStack(m.getSecondParent(),kind.equals("bee")?EnumBeeType.DRONE:EnumGermlingType.POLLEN);
            if(((List)call(gene(),"options",u,a,b)).isEmpty())continue;
            inv.func_70299_a(0,a);inv.func_70299_a(1,b);fill(inv,2,"labware",1);
            tank(u).fill(liquid("mutagen",1000),IFluidHandler.FluidAction.EXECUTE);return;
        }
        throw new AssertionError("找不到有效组合 "+kind+" "+all.getMutations(true).size());
    }
    static TileEntity shown;
    static void ui(ServerWorld w,PlayerEntity p,int time)throws Exception{
        if(time>55)p.func_71053_j();if(time==289)return;
        String id=time==55?"mutatron_adv":time==113?"replicator":time==171?"industrial_apiary":"extractor";
        shown=setup(w,p.func_233580_cy_().func_177982_a(2,1,-2),id);
        if(time==55)prepare(shown,"bee");
        if(time==113){
            machine(shown).func_70299_a(0,full(root("bee")));
            tank(shown).fill(liquid("liquiddna",3000),IFluidHandler.FluidAction.EXECUTE);
            tank(shown).fill(liquid("protein",45000),IFluidHandler.FluidAction.EXECUTE);
        }
        if(time==171){
            IInventory hive=(IInventory)call(shown,"apiary");IIndividualRoot r=root("bee");
            hive.func_70299_a(0,r.createStack(r.getDefaultMember(),EnumBeeType.PRINCESS));hive.func_70299_a(1,r.createStack(r.getDefaultMember(),EnumBeeType.DRONE));
            int k=2;for(String name:new String[]{"auto","sieve","sky","light","plains","sealing","prod"})fill(hive,k++,"upgrade_"+name,1);
        }
        if(time==229){fill(machine(shown),2,"labware",16);machine(shown).func_70299_a(0,stack("forestry:bee_drone_ge"));}
        call(Class.forName("jurassic.ports.GendustryMenu"),"open",p,shown);
        Container c=p.field_71070_bA;ok(c.getClass().getName().endsWith("GendustryMenu"),"面板 "+id);
        if(time!=171){ok(c.func_75140_a(p,0)&&c.func_75140_a(p,0)&&!c.func_75140_a(p,3)&&!c.func_75140_a(p,120),"暂停与无效按钮");}
        else{
            int[] v=(int[])read(c,"v");
            ok(!c.func_75140_a(p,0)&&!c.func_75140_a(p,10)&&!c.func_75140_a(p,120),"拒绝非蜂箱按钮");
            for(int step=1;step<=6;step++){
                ok(c.func_75140_a(p,3)&&v[14]==(step&3)&&(int)read(shown,"redstoneMode")==v[14],"服务端切换模式 "+step);
                ok((v[8]==5)==(boolean)call(shown,"redstoneBlocked"),"控件状态 "+step);
            }
        }
    }
    static void browse(Minecraft m,int t)throws Exception{
        Object jei=read(Class.forName("jurassic.ports.GuideBook$Bridge"),"jei");
        if(t==300){
            Map<?,?> counts=(Map<?,?>)read(Class.forName("jurassic.ports.GendustryJei"),"counts");
            System.out.println("JC_QA GEND_JEI_COUNTS "+counts);
            ok(counts.size()==9&&(Integer)counts.get("sampler")>=131&&(Integer)counts.get("mutatron_adv")>=17,"JEI 机器配方");
            Object gui=call(jei,"getRecipesGui");call(gui,"showCategories",Arrays.asList(new net.minecraft.util.ResourceLocation(ID+"replicator")));
        }else if(t==336){
            ok(m.field_71462_r!=null&&m.field_71462_r.getClass().getName().startsWith("mezz.jei."),"JEI 展示 "+m.field_71462_r);
            net.minecraft.util.ScreenShotHelper.func_148259_a(m.field_71412_D,"QA-gd-jei.png",m.func_228018_at_().func_198109_k(),m.func_228018_at_().func_198091_l(),m.func_147110_a(),msg->System.out.println("JC_QA jei "+msg.getString()));
            m.field_71439_g.func_71053_j();
        }
    }
    static void inspect(Minecraft mc,int time)throws Exception{
        ok(mc.field_71462_r!=null&&mc.field_71462_r.getClass().getName().endsWith("GendustryView"),"界面 "+time);
        // 仅在测试客户端清理前置场景的大量进度提示，以便检查右侧状态和红石按钮。
        mc.func_193033_an().func_191788_b();
        Container c=mc.field_71439_g.field_71070_bA;int[] v=(int[])read(c,"v");
        if(time==95)ok(v[13]>0&&v[8]==9,"待选项");
        if(time==153)ok((v[16]&65535)==45000&&(int)call(c,"value",4)>0,"大储液量及动态进度 "+Arrays.toString(v));
        if(time==211){
            ok(net.minecraft.client.resources.I18n.func_135052_a("gendustry.use.industrial_apiary").contains("切换红石模式"),"工业蜂箱操作提示");
            ok(v[9]>20&&v[14]==2,"升级卡耗电和客户端同步断电运行");
            boolean button=false;
            for(int[] target:(List<int[]>)read(mc.field_71462_r,"targets"))if(target[4]==3)button=true;
            ok(button,"红石模式按钮");
        }
        net.minecraft.util.ScreenShotHelper.func_148259_a(mc.field_71412_D,"QA-gd-"+time+".png",mc.func_228018_at_().func_198109_k(),mc.func_228018_at_().func_198091_l(),mc.func_147110_a(),msg->System.out.println("JC_QA gene "+msg.getString()));
    }
}

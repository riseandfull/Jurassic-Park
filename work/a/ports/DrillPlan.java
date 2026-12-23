package jurassic.local;

import java.util.*;
import net.minecraft.block.*;
import net.minecraft.item.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.state.properties.RailShape;
import net.minecraftforge.common.*;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.registries.ForgeRegistries;

/** 样品格只写物品注册名，不持有可取出的物品。材料另从每个仓的输入半区取。 */
final class DrillPlan {
    static final ForgeConfigSpec.Builder BUILDER=new ForgeConfigSpec.Builder();
    static final ForgeConfigSpec.BooleanValue BEDROCK=BUILDER.comment("允许掘进机破坏基岩，原整合包默认关闭").define("breakBedrock",false);
    static final ForgeConfigSpec.BooleanValue SOUND=BUILDER.comment("移动时播放活塞声").define("sounds",true);
    static final ForgeConfigSpec.BooleanValue SPARK=BUILDER.comment("机头移动粒子").define("particles",true);
    static final ForgeConfigSpec.BooleanValue TUTOR=BUILDER.comment("首次使用时打开教程页").define("firstUseTutorial",true);
    static void init(){ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON,BUILDER.build());}
    static final int[] X={-2,-1,0,1,-2,-2,-2,-2,2,2,2,2,-1,0,1,2};
    static final int[] Y={2,2,2,2,1,0,-1,-2,2,1,0,-1,-2,-2,-2,-2};
    static final int[] DX={-1,-1,-1,0,0,1,1,1}, DY={1,0,-1,1,-1,1,0,-1};
    static final int[] DEFAULT_MASK={14,6,6,7};
    final int[] mask=DEFAULT_MASK.clone();
    final Item[] ghost=new Item[108]; // 加固 16，装饰 10×8，焚烧 12
    int enabled=7;
    int phase;
    boolean legacy;
    DrillPlan(){
        for(int i=0;i<16;i++)ghost[i]=Blocks.field_150347_e.func_199767_j();
        for(int i=0;i<10;i++)ghost[16+i*8+4]=Blocks.field_150448_aq.func_199767_j();
        for(int i:new int[]{0,3,5})ghost[56+i]=Blocks.field_196662_n.func_199767_j();
        for(int i:new int[]{1,2,6,7})ghost[56+i]=Blocks.field_180407_aO.func_199767_j();
        for(int i:new int[]{2,7})ghost[64+i]=Blocks.field_150478_aa.func_199767_j();
        ghost[74]=Blocks.field_150429_aA.func_199767_j();ghost[76]=Blocks.field_196552_aC.func_199767_j();
        ghost[96]=Blocks.field_150346_d.func_199767_j();ghost[97]=Blocks.field_150351_n.func_199767_j();ghost[98]=Blocks.field_150354_m.func_199767_j();
    }
    CompoundNBT save(){
        CompoundNBT tag=new CompoundNBT();
        tag.func_74768_a("Version",2);tag.func_74768_a("Enabled",enabled);tag.func_74768_a("Phase",phase);
        tag.func_74757_a("Legacy",legacy);tag.func_74783_a("Replace",mask);
        for(int i=0;i<108;i++)if(ghost[i]!=null)tag.func_74778_a("Item"+i,ghost[i].getRegistryName().toString());
        return tag;
    }
    void read(CompoundNBT tag){
        if(tag.func_74762_e("Version")!=2)return;
        enabled=tag.func_74762_e("Enabled")&7;phase=Math.floorMod(tag.func_74762_e("Phase"),10);
        legacy=tag.func_74767_n("Legacy");
        int[] modes=tag.func_74759_k("Replace");
        if(modes.length==4)for(int i=0;i<4;i++)mask[i]=modes[i]&31;
        for(int i=0;i<108;i++){
            ResourceLocation id=tag.func_74764_b("Item"+i)?ResourceLocation.func_208304_a(tag.func_74779_i("Item"+i)):null;
            Item it=id==null?null:ForgeRegistries.ITEMS.getValue(id);
            ghost[i]=valid(i,it)?it:null;
        }
    }
    static boolean valid(int i,Item it){
        if(it==null||it==Items.field_190931_a)return false;
        if(i>=96)return true;
        if(!(it instanceof BlockItem))return false;
        Block b=((BlockItem)it).func_179223_d();
        return !(b instanceof Drill.Segment)&&!b.func_176223_P().hasTileEntity()&&!(b instanceof DoublePlantBlock)&&!(b instanceof DoorBlock)&&!(b instanceof BedBlock);
    }
    void edit(int at,ItemStack sample,boolean clear){
        if(at<0||at>=ghost.length)return;
        if(clear||sample.func_190926_b())ghost[at]=null;
        else if(valid(at,sample.func_77973_b()))ghost[at]=sample.func_77973_b();
        else return;
        legacy=false;
    }
    boolean burn(ItemStack s){
        if((enabled&4)==0||s.func_190926_b()||s.func_77942_o())return false;
        for(int i=96;i<108;i++)if(s.func_77973_b()==ghost[i])return true;
        return false;
    }
    static int drag(String name){return name.equals("decoration")||name.equals("drillbase")?25:50;}
    static int material(BlockState b,ServerWorld w,BlockPos p){
        if(b.isAir(w,p))return 1;
        if(b.func_177230_c()==Blocks.field_150355_j)return 2;
        if(b.func_177230_c()==Blocks.field_150353_l)return 4;
        if(b.func_177230_c() instanceof SandBlock||b.func_177230_c()==Blocks.field_150351_n)return 8;
        return 16;
    }
    void install(Drill.Engine engine,ServerWorld w,PlayerEntity player,BlockPos p,Direction side,int i,int mask,int pages){
        Item wanted=ghost[i];if(wanted==null||!valid(i,wanted)||p.func_177956_o()<1||p.func_177956_o()>254||!w.func_175667_e(p)||!w.func_175660_a(player,p)||!w.func_175723_af().func_177746_a(p))return;
        BlockState old=w.func_180495_p(p);Block original=old.func_177230_c();
        if(old.hasTileEntity()||old.func_185887_b(w,p)<0||original instanceof Drill.Segment||original==Drill.BLADE.get())return;
        int type=material(old,w,p);if((mask&type)==0&&(mask&16)==0)return;
        Block b=((BlockItem)wanted).func_179223_d();if(b==original)return;
        BlockState state=b.func_176223_P();
        if(i>=16&&i<96){
            int x=DX[(i-16)%8];
            if(x!=0&&(b==Blocks.field_150478_aa||b==Blocks.field_150429_aA)){
                Block torch=b==Blocks.field_150478_aa?Blocks.field_196591_bQ:Blocks.field_196677_cy;
                BlockState wall=torch.func_176223_P().func_206870_a(WallTorchBlock.field_196532_a,x>0?side.func_176734_d():side);
                if(wall.func_196955_c(w,p))state=wall;
            }else if(b==Blocks.field_150448_aq||b==Blocks.field_196552_aC){
                RailShape axis=side.func_176740_k()==Direction.Axis.X?RailShape.NORTH_SOUTH:RailShape.EAST_WEST;
                state=b==Blocks.field_150448_aq?state.func_206870_a(RailBlock.field_176565_b,axis):state.func_206870_a(PoweredRailBlock.field_176568_b,axis);
            }
        }
        if(!state.func_196955_c(w,p))return;
        for(int bank=0;bank<pages;bank++)for(int slot=1;slot<=12;slot++){
            ItemStack supply=engine.box.func_70301_a(bank*24+slot);
            if(supply.func_190926_b()||supply.func_77973_b()!=wanted||supply.func_77942_o())continue;
            if(type>4&&MinecraftForge.EVENT_BUS.post(new BlockEvent.BreakEvent(w,p,old,player)))return;
            net.minecraftforge.common.util.BlockSnapshot before=net.minecraftforge.common.util.BlockSnapshot.create(w.func_234923_W_(),w,p);
            // 先临时写入并交给 Forge 领地/放置事件审核，取消后恢复，不触发掉落或扣料。
            if(!w.func_180501_a(p,state,2))return;
            if(net.minecraftforge.event.ForgeEventFactory.onBlockPlace(player,before,Direction.UP)){
                before.restore(true,false);return;
            }
            if(type>4)Block.func_220054_a(old,w,p,null,player,ItemStack.field_190927_a);
            supply.func_190918_g(1);engine.func_70296_d();w.func_195593_d(p,b);return;
        }
    }
    void build(Drill.Engine engine,ServerWorld w,PlayerEntity who,BlockPos center,Direction dir,String part,int pages){
        Direction right=dir.func_176746_e();
        if(part.equals("reinforcements")&&(enabled&1)!=0){
            for(int i=0;i<16;i++)install(engine,w,who,center.func_177967_a(right,X[i]).func_177981_b(Y[i]),right,i,mask[i/4],pages);
        }
        if(part.equals("decoration")&&(enabled&2)!=0){
            int index=Math.abs((dir.func_82601_c()*center.func_177958_n()+dir.func_82599_e()*center.func_177952_p())%10);
            if(dir==Direction.WEST||dir==Direction.SOUTH)index=9-index;
            phase=index;
            for(int i=0;i<8;i++)install(engine,w,who,center.func_177967_a(right,DX[i]).func_177981_b(DY[i]),right,16+8*index+i,1,pages);
        }
    }
}


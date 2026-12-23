package jurassic.local;

import java.util.*;
import net.minecraft.entity.player.*;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.*;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.*;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.world.World;
import net.minecraftforge.fml.network.*;

/** 由服务端把书签保存在玩家的存档中。每个维度独立，旧镜身标记首次访问时导入。 */
final class BinocularsData {
    static final int READ=0, MARK=1, ADD=2, CHANGE=3, REMOVE=4, VISIT=5, OPEN=6;
    static final int MAX=512;
    static final String KEY="JurassicBinocular";
    static final class Way {
        final String name;
        final double x,y,z;
        Way(String name,double x,double y,double z){
            this.name=name;this.x=x;this.y=y;this.z=z;
        }
        static Way on(String name,BlockPos p){return new Way(name,p.func_177958_n()+.5,p.func_177956_o()+1.0,p.func_177952_p()+.5);}
        static Way parse(String name,String text){
            String[] parts=text.trim().split("[,，/\\s]+");
            if(parts.length!=3)return null;
            try{
                Way w=new Way(name,Double.parseDouble(parts[0]),Double.parseDouble(parts[1]),Double.parseDouble(parts[2]));
                return w.valid()?w:null;
            }catch(NumberFormatException ex){return null;}
        }
        boolean valid(){return name.length()<=40&&Math.abs(x)<30000000&&Math.abs(z)<30000000&&y>=0&&y<256;}
        String coords(){return String.format(Locale.ROOT,"%.4f %.4f %.4f",x,y,z);}
        BlockPos feet(){return new BlockPos(x,y+.0001,z);}
        CompoundNBT save(){
            CompoundNBT t=new CompoundNBT();
            t.func_74778_a("Name",name);t.func_74780_a("X",x);t.func_74780_a("Y",y);t.func_74780_a("Z",z);return t;
        }
        static Way load(CompoundNBT t){return new Way(t.func_74779_i("Name"),t.func_74769_h("X"),t.func_74769_h("Y"),t.func_74769_h("Z"));}
    }
    static final class Edit {
        final int op,index,revision;
        final String dimension,name,text;
        Edit(int op,int index,int revision,String dimension,String name,String text){
            this.op=op;this.index=index;this.revision=revision;this.dimension=dimension;this.name=name;this.text=text;
        }
        void encode(PacketBuffer b){
            b.writeByte(op);b.writeInt(index);b.writeInt(revision);
            b.func_211400_a(dimension,256);b.func_211400_a(name,40);b.func_211400_a(text,96);
        }
        static Edit decode(PacketBuffer b){return new Edit(b.readUnsignedByte(),b.readInt(),b.readInt(),b.func_150789_c(256),b.func_150789_c(40),b.func_150789_c(96));}
    }
    static final class State {
        final CompoundNBT root;
        State(CompoundNBT t){root=t;}
    }
    static void register(){
        Binoculars.WIRE.registerMessage(0,Edit.class,Edit::encode,Edit::decode,(msg,s)->{
            NetworkEvent.Context ctx=s.get();ServerPlayerEntity p=ctx.getSender();
            if(p!=null)ctx.enqueueWork(()->handle(p,msg));ctx.setPacketHandled(true);
        },Optional.of(NetworkDirection.PLAY_TO_SERVER));
        Binoculars.WIRE.registerMessage(1,State.class,(msg,b)->b.func_150786_a(msg.root),b->new State(b.func_150793_b()),(msg,s)->{
            NetworkEvent.Context ctx=s.get();
            if(msg.root!=null)ctx.enqueueWork(()->BinocularsBook.update(msg.root));ctx.setPacketHandled(true);
        },Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }
    static CompoundNBT branch(CompoundNBT t,String key){
        if(!t.func_150297_b(key,10))t.func_218657_a(key,new CompoundNBT());
        return t.func_74775_l(key);
    }
    static CompoundNBT data(PlayerEntity p){
        String dimension=Binoculars.dimension(p);
        CompoundNBT root=branch(branch(p.getPersistentData(),PlayerEntity.PERSISTED_NBT_TAG),KEY);
        CompoundNBT record=branch(root,dimension);
        if(!record.func_74764_b("Points")){
            ListNBT entries=new ListNBT();
            ItemStack lens=Binoculars.lens(p);
            if(lens.func_77942_o())for(long value:lens.func_77978_p().func_74775_l("Markers").func_197645_o(dimension)){
                if(entries.size()>=MAX)break;
                Way point=Way.on("旧标记 "+(entries.size()+1),BlockPos.func_218283_e(value));
                if(point.valid())entries.add(point.save());
            }
            record.func_218657_a("Points",entries);
            record.func_74778_a("Dimension",dimension);
        }
        return record;
    }
    static void send(ServerPlayerEntity p,CompoundNBT t,boolean open,String message,int index){
        CompoundNBT out=t.func_74737_b();
        out.func_74757_a("Open",open);out.func_74778_a("Status",message);out.func_74768_a("Selected",index);
        Binoculars.WIRE.send(PacketDistributor.PLAYER.with(()->p),new State(out));
        if(!message.isEmpty())p.func_146105_b(new StringTextComponent(message),true);
    }
    static boolean teleport(ServerPlayerEntity p,Way dest){
        if(dest==null||!dest.valid()||p.func_184187_bx()!=null||p.func_175149_v())return false;
        World w=p.field_70170_p;
        BlockPos feet=dest.feet();
        if(!w.func_175667_e(feet)||!w.func_175723_af().func_177746_a(feet)||!w.func_175660_a(p,feet))return false;
        if(!net.minecraft.block.Block.func_220064_c(w,feet.func_177977_b())){
            if(!net.minecraft.block.Block.func_220064_c(w,feet))return false;
            feet=feet.func_177984_a();
        }
        if(feet.func_177956_o()>=255||!w.func_175623_d(feet)||!w.func_175623_d(feet.func_177984_a()))return false;
        double y=feet.func_177956_o()+.01;
        AxisAlignedBB box=p.func_174813_aQ().func_72317_d(dest.x-p.func_226277_ct_(),y-p.func_226278_cu_(),dest.z-p.func_226281_cx_());
        if(!w.func_226665_a__(p,box))return false;
        p.func_184602_cy();p.func_70634_a(dest.x,y,dest.z);p.field_70143_R=0;return true;
    }
    static void handle(ServerPlayerEntity p,Edit edit){
        if(!(Binoculars.lens(p).func_77973_b() instanceof Binoculars.Lens)||!p.func_70089_S()||p.func_175149_v()||!Binoculars.dimension(p).equals(edit.dimension))return;
        CompoundNBT t=data(p);
        ListNBT points=t.func_150295_c("Points",10);
        int revision=t.func_74762_e("Revision");
        if(edit.op==READ||edit.op==OPEN){send(p,t,edit.op==OPEN,"",-1);return;}
        if(edit.op!=MARK&&edit.revision!=revision){send(p,t,false,"列表已更新，请重新选择",-1);return;}
        int index=edit.index;
        boolean valid=index>=0&&index<points.size();
        String name=edit.name.replaceAll("[\\p{Cc}§]","").trim();
        if(name.isEmpty())name="标记 "+(points.size()+1);
        String message="";
        if(edit.op==MARK){
            // 先沿视线检查现有区块，避免为标记生成远处地形。
            double range=1000;
            net.minecraft.util.math.vector.Vector3d eye=p.func_174824_e(1),dir=p.func_70040_Z();
            for(int span=1;span<=1000;span++){
                BlockPos pos=new BlockPos(eye.func_178787_e(dir.func_186678_a(span)));
                if(pos.func_177956_o()<0||pos.func_177956_o()>255||!p.field_70170_p.func_175667_e(pos)){range=span-1;break;}
            }
            RayTraceResult hit=p.func_213324_a(range,1,false);
            if(hit.func_216346_c()!=RayTraceResult.Type.BLOCK){send(p,t,false,"未瞄准方块",-1);return;}
            BlockPos block=((BlockRayTraceResult)hit).func_216350_a();
            Way target=Way.on(name,block);if(!target.valid())return;
            index=-1;
            for(int i=0;i<points.size();i++)if(target.feet().equals(Way.load(points.func_150305_b(i)).feet())){index=i;break;}
            if(index>=0){points.remove(index);message="已移除标记";index=-1;}
            else if(points.size()<MAX){points.add(0,target.save());index=0;message="已标记目标";}
            else{send(p,t,false,"本维度的标记已满",-1);return;}
        }else if(edit.op==REMOVE&&valid){
            points.remove(index);index=-1;message="已移除标记";
        }else if(edit.op==VISIT){
            Way target=Way.parse(name,edit.text);
            if(target==null&&valid&&edit.text.trim().isEmpty())target=Way.load(points.func_150305_b(index));
            boolean moved=teleport(p,target);
            CompoundNBT result=t.func_74737_b();result.func_74757_a("Travel",moved);
            send(p,result,false,moved?"已抵达标记":"位置未加载、越界或没有安全落脚点",index);return;
        }else if(edit.op==ADD||edit.op==CHANGE&&valid){
            Way target=Way.parse(name,edit.text);
            if(target==null){send(p,t,false,"请输入有效的 X Y Z 坐标",index);return;}
            if(edit.op==CHANGE){points.set(index,target.save());message="已修改标记";}
            else if(points.size()<MAX){points.add(target.save());index=points.size()-1;message="已添加标记";}
            else{send(p,t,false,"本维度的标记已满",-1);return;}
        }else return;
        t.func_74768_a("Revision",revision+1);send(p,t,false,message,index);
    }
}

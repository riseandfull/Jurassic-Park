package jurassic.forest;

import net.minecraft.block.*;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.container.*;
import net.minecraft.item.*;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.world.World;
import net.minecraftforge.items.*;
import net.minecraftforge.registries.ForgeRegistries;
import static jurassic.forest.Greenhouse.*;

public final class GreenMenu extends Container {
    final boolean hatch;
    final BlockPos pos;
    final PlayerEntity player;
    final World world;
    final GreenTile target,master;
    final int[] data=new int[19];
    static final int[][] COLLECT={{60,40},{80,27},{101,40},{80,53}};
    static final int[][] APPEARANCE={{8,16},{8,37},{35,37}};
    GreenMenu(int id,PlayerInventory inv,BlockPos pos,boolean hatch){
        super(SCREEN.get(),id);
        this.hatch=hatch;this.pos=pos;this.player=inv.field_70458_d;this.world=player.field_70170_p;
        target=tile(world,pos);
        GreenNetwork.Room room=GreenNetwork.room(world,pos);
        master=room==null?null:tile(world,room.low);
        ItemStackHandler handler=master==null||target==null?new ItemStackHandler(5):(hatch?target:master).storage();
        if(hatch){
            for(int i=0;i<4;i++)func_75146_a(new SlotItemHandler(handler,i+1,COLLECT[i][0],COLLECT[i][1]){
                @Override public boolean func_75214_a(ItemStack stack){return false;}
            });
        }else func_75146_a(new SlotItemHandler(handler,0,125,37){
            @Override public int func_75219_a(){return 1;}
        });
        for(int i=0;i<27;i++)func_75146_a(new Slot(inv,i+9,8+i%9*18,(hatch?87:84)+i/9*18));
        for(int i=0;i<9;i++)func_75146_a(new Slot(inv,i,8+i*18,hatch?145:142));
        for(int i=0;i<data.length;i++)func_216958_a(IntReferenceHolder.func_221497_a(data,i));
        refresh();
    }
    static int stateId(String id){
        if(id.isEmpty())return 0;
        ResourceLocation key=ResourceLocation.func_208304_a(id);
        Block b=key==null?null:ForgeRegistries.BLOCKS.getValue(key);
        return b==null?0:Block.func_196246_j(b.func_176223_P());
    }
    void put(int at,int value){data[at]=value&32767;data[at+1]=value>>>15;}
    int get(int at){return data[at]|(data[at+1]<<15);}
    void refresh(){
        if(master==null||target==null)return;
        GreenNetwork.Room room=GreenNetwork.room(world,pos);if(room==null)return;
        data[0]=master.water;put(1,master.energy);
        data[3]=Math.round((room.baseTemp+master.temperature)*100);
        data[4]=Math.round((room.baseHum+master.humidity)*100);
        data[5]=room.width;data[6]=room.height;data[7]=room.depth;data[8]=room.paused(world)?1:0;
        put(9,stateId(master.plain));put(11,stateId(master.glass));put(13,stateId(target.skin));
        data[15]=target.kind()==Kind.GLASS?1:0;
        data[16]=room.access;data[17]=room.owns(player)?1:0;data[18]=room.edit(player)?1:0;
    }
    @Override public void func_75142_b(){refresh();super.func_75142_b();}
    @Override public boolean func_75145_c(PlayerEntity p){
        if(world.field_72995_K)return true;
        if(p!=player||!p.func_70089_S()||p.func_175149_v()||p.field_70170_p!=world||!world.func_175660_a(p,pos)||
           p.func_70092_e(pos.func_177958_n()+.5,pos.func_177956_o()+.5,pos.func_177952_p()+.5)>64)return false;
        GreenNetwork.Room room=GreenNetwork.room(world,pos);
        return room!=null&&room.view(p)&&target!=null&&target==tile(world,pos)&&master!=null&&master==tile(world,room.low);
    }
    boolean edit(PlayerEntity p){
        if(world.field_72995_K)return data[18]==1;
        if(!func_75145_c(p))return false;
        GreenNetwork.Room room=GreenNetwork.room(world,pos);
        return room!=null&&room.edit(p);
    }
    @Override public ItemStack func_184996_a(int index,int button,ClickType type,PlayerEntity p){
        return edit(p)?super.func_184996_a(index,button,type,p):ItemStack.field_190927_a;
    }
    @Override public boolean func_75140_a(PlayerEntity p,int code){
        if(!edit(p)||master==null||world.field_72995_K)return false;
        if(code==3){
            boolean changed=GreenNetwork.room(world,pos).toggle(world,p);
            if(changed)refresh();
            return changed;
        }
        if(hatch&&code!=2||code<0||code>2)return false;
        ItemStack onCursor=p.field_71071_by.func_70445_o();
        boolean transparent=code==1||code==2&&target.kind()==Kind.GLASS;
        String skin="";
        if(!onCursor.func_190926_b()){
            Block block=onCursor.func_77973_b() instanceof BlockItem?((BlockItem)onCursor.func_77973_b()).func_179223_d():null;
            if(block==null||kind(block)!=null||block.getRegistryName()==null)return false;
            BlockState state=block.func_176223_P();
            if(state.hasTileEntity()||!state.func_204520_s().func_206888_e())return false;
            if(transparent?!(block instanceof GlassBlock||block instanceof StainedGlassBlock):!state.func_200015_d(world,pos)){
                p.func_146105_b(new StringTextComponent(transparent?"请使用普通玻璃或染色玻璃。":"请使用完整的不透明方块。"),true);
                return false;
            }
            skin=block.getRegistryName().toString();
        }
        if(code==2){target.skin=skin;target.func_70296_d();target.refreshSkin(master);}
        else{
            if(code==0)master.plain=skin;else master.glass=skin;
            master.func_70296_d();
            for(BlockPos at:GreenNetwork.room(world,pos).parts){
                GreenTile t=tile(world,at);if(t!=null)t.refreshSkin(master);
            }
        }
        GreenNetwork.room(world,pos).refreshSun=0;
        refresh();return true;
    }
    @Override public ItemStack func_82846_b(PlayerEntity p,int index){
        if(index<0||index>=field_75151_b.size()||!edit(p))return ItemStack.field_190927_a;
        int slots=hatch?4:1;
        Slot slot=field_75151_b.get(index);
        if(!slot.func_75216_d()||!slot.func_82869_a(p))return ItemStack.field_190927_a;
        ItemStack raw=slot.func_75211_c(),copy=raw.func_77946_l();
        boolean moved=index<slots?func_75135_a(raw,slots,field_75151_b.size(),true):!hatch&&func_75135_a(raw,0,1,false);
        if(!moved||copy.func_190916_E()==raw.func_190916_E())return ItemStack.field_190927_a;
        if(raw.func_190926_b())slot.func_75215_d(ItemStack.field_190927_a);else slot.func_75218_e();
        slot.func_190901_a(p,raw);
        return copy;
    }
}

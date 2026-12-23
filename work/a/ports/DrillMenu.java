package jurassic.local;

import net.minecraft.entity.player.*;
import net.minecraft.inventory.*;
import net.minecraft.inventory.container.*;
import net.minecraft.item.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.*;
import net.minecraft.util.text.*;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.extensions.IForgeContainerType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.network.NetworkHooks;
import net.minecraftforge.registries.*;

/** 原版容器包负责库存传输。样品和仓号都由服务端根据当前玩家和机器校验。 */
final class DrillMenu extends Container {
    static final DeferredRegister<ContainerType<?>> MENUS=DeferredRegister.create(ForgeRegistries.CONTAINERS,Drill.ID);
    static final RegistryObject<ContainerType<DrillMenu>> TYPE=MENUS.register("head",()->IForgeContainerType.create((id,inv,buf)->new DrillMenu(id,inv,null,buf.readUnsignedByte())));
    static void init(IEventBus bus){
        MENUS.register(bus);
        if(FMLEnvironment.dist==Dist.CLIENT)bus.addListener(DrillView::setup);
    }
    static void show(PlayerEntity owner,Drill.Engine e){
        if(!(owner instanceof ServerPlayerEntity))return;
        CompoundNBT data=owner.getPersistentData();
        int tab=DrillPlan.TUTOR.get()&&!data.func_74767_n("JurassicDrillSeen")?4:0;
        data.func_74757_a("JurassicDrillSeen",true);
        NetworkHooks.openGui((ServerPlayerEntity)owner,new SimpleNamedContainerProvider((id,inv,p)->new DrillMenu(id,inv,e,tab),new StringTextComponent("自动掘进机")),buf->buf.writeByte(tab));
    }
    final Drill.Engine engine;
    final int[] view=new int[52];
    int bank,tab,frame,lesson,profile;
    boolean closed;
    final IInventory inventory;
    int real(int index){return index==0?0:bank*24+index;}
    // 直接映射机器库存。改变页码前后均不拷贝或回填物品，避免多人开箱时覆盖。
    final class Bank extends Inventory{
        Bank(){super(25);}
        @Override public ItemStack func_70301_a(int i){return engine.box.func_70301_a(real(i));}
        @Override public ItemStack func_70298_a(int i,int n){return engine.box.func_70298_a(real(i),n);}
        @Override public ItemStack func_70304_b(int i){return engine.box.func_70304_b(real(i));}
        @Override public void func_70299_a(int i,ItemStack s){engine.box.func_70299_a(real(i),s);}
        @Override public void func_70296_d(){engine.func_70296_d();}
    }
    DrillMenu(int id,PlayerInventory inv,Drill.Engine e,int section){
        super(TYPE.get(),id);engine=e;view[0]=tab=section;
        inventory=e==null?new Inventory(25):new Bank();
        if(e!=null){e.box.func_174889_b(inv.field_70458_d);e.scan();}
        for(int i=0;i<25;i++){
            final int index=i;
            int x=i==0?14:55+(i-1)%6*18,y=i==0?36:24+(i-1)/12*50+(i-1)%12/6*18;
            func_75146_a(new Slot(inventory,i,x,y){
                @Override public boolean func_75214_a(ItemStack s){
                    return index==0?ForgeHooks.getBurnTime(s)>0:index<=12&&editable();
                }
            });
        }
        for(int i=0;i<27;i++)func_75146_a(new Slot(inv,9+i,8+i%9*18,132+i/9*18));
        for(int i=0;i<9;i++)func_75146_a(new Slot(inv,i,8+i*18,190));
        for(int i=0;i<view.length;i++)func_216958_a(IntReferenceHolder.func_221497_a(view,i));
        refresh();
    }
    boolean editable(){return engine==null?view[1]<view[2]:bank<engine.pages;}
    int sample(int i){
        if(i<0)return -1;
        if(tab==1&&i<16)return i;
        if(tab==2&&i<8)return 16+8*frame+i;
        if(tab==3&&i<12)return 96+i;
        return -1;
    }
    void pair(int i,int n){view[i]=n&65535;view[i+1]=n>>>16;}
    int number(int i){return (view[i]&65535)|(view[i+1]<<16);}
    void refresh(){
        if(engine==null||closed)return;
        engine.scan();DrillPlan plan=engine.plan;
        view[0]=tab;view[1]=bank;view[2]=engine.pages;view[3]=Math.max(bank+1,engine.visible());
        view[4]=engine.segments;view[5]=engine.cost;view[6]=engine.types;view[7]=plan.enabled;
        view[8]=frame;view[9]=lesson;view[10]=plan.legacy?1:0;view[11]=profile;
        pair(12,engine.fuel);pair(14,engine.steps);
        for(int i=0;i<4;i++)view[16+i]=plan.mask[i];
        for(int i=0;i<16;i++){
            int at=sample(i);Item item=at<0?null:plan.ghost[at];
            pair(20+i*2,item==null?0:Item.func_150891_b(item));
        }
    }
    @Override public void func_75142_b(){refresh();super.func_75142_b();}
    @Override public boolean func_75145_c(PlayerEntity p){
        return !closed&&(engine==null||engine.box.func_70300_a(p)&&p.field_70170_p.func_175660_a(p,engine.func_174877_v()));
    }
    @Override public void func_75134_a(PlayerEntity p){
        super.func_75134_a(p);
        if(!closed&&engine!=null)engine.box.func_174886_c(p);
        closed=true;
    }
    @Override public boolean func_75140_a(PlayerEntity p,int code){
        if(engine==null||code<0||code>116||p.field_71070_bA!=this||p.func_175149_v()||!func_75145_c(p))return false;
        engine.scan();DrillPlan plan=engine.plan;
        if(code<16||code>=56&&code<72){
            int at=sample(code<16?code:code-56);if(at<0)return false;
            plan.edit(at,p.field_71071_by.func_70445_o(),code>=56);
        }else if(code>=16&&code<36&&tab==1){
            plan.mask[(code-16)/5]^=1<<(code-16)%5;plan.legacy=false;
        }else if(code>=36&&code<46&&tab==2)frame=code-36;
        else if(code>=72&&code<=76)tab=code-72;
        else if(code>=77&&code<=93&&code-77<engine.visible())bank=code-77;
        else if(code==94&&engine.viewers==1){
            engine.operator=p.func_110124_au();engine.active=true;
            p.func_71053_j();engine.queue();engine.message(p,"started");
        }else if(code==95)engine.plan=new DrillPlan();
        else if(code>=96&&code<=104&&tab==4)lesson=code-96;
        else if(code>=105&&code<=107){
            plan.enabled^=1<<(code-105);plan.legacy=false;
        }else if(code==108)p.getPersistentData().func_218657_a("JurassicDrillPlan"+profile,plan.save());
        else if(code==109&&p.getPersistentData().func_74764_b("JurassicDrillPlan"+profile)){
            plan.read(p.getPersistentData().func_74775_l("JurassicDrillPlan"+profile));
        }else if(code==110)plan.legacy=!plan.legacy;
        else if(code>=111&&code<=115)profile=code-111;
        else if(code==116&&tab==2)for(int i=0;i<80;i++)plan.ghost[16+i]=plan.ghost[16+8*frame+i%8];
        else{if(code==94)engine.message(p,"busy");return false;}
        engine.func_70296_d();func_75142_b();return true;
    }
    @Override public ItemStack func_82846_b(PlayerEntity p,int index){
        if(index<0||index>=61||!func_75145_c(p))return ItemStack.field_190927_a;
        Slot slot=func_75139_a(index);
        if(!slot.func_75216_d()||!slot.func_82869_a(p))return ItemStack.field_190927_a;
        ItemStack raw=slot.func_75211_c(),old=raw.func_77946_l();
        boolean moved;
        if(index<25)moved=func_75135_a(raw,25,61,true);
        else{
            moved=ForgeHooks.getBurnTime(raw)>0&&func_75135_a(raw,0,1,false);
            if(!moved&&editable())moved=func_75135_a(raw,1,13,false);
            if(!moved)moved=index<52?func_75135_a(raw,52,61,false):func_75135_a(raw,25,52,false);
        }
        if(!moved||old.func_190916_E()==raw.func_190916_E())return ItemStack.field_190927_a;
        if(raw.func_190926_b())slot.func_75215_d(ItemStack.field_190927_a);else slot.func_75218_e();
        slot.func_190901_a(p,raw);return old;
    }
}

package jurassic.local;
import java.util.*;
import net.minecraft.block.*;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.container.*;
import net.minecraft.item.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.*;
import net.minecraft.world.World;
import net.minecraftforge.common.extensions.IForgeContainerType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.fml.network.NetworkHooks;
import net.minecraftforge.registries.*;
import static jurassic.local.Cyberware.*;
import static jurassic.local.CyberwareAnatomy.*;

/** 手术计划不会提前扣料。提交时以及第 60 刻均检查操作者、设备、背包和部件依赖。 */
final class CyberwareClinic extends Container {
    static final DeferredRegister<ContainerType<?>> MENUS=DeferredRegister.create(ForgeRegistries.CONTAINERS,ID);
    static final RegistryObject<ContainerType<CyberwareClinic>> TYPE=MENUS.register("operation",()->IForgeContainerType.create((id,inv,buf)->new CyberwareClinic(id,inv,buf.func_179259_c())));
    static void init(IEventBus bus){MENUS.register(bus);}
    static void open(ServerPlayerEntity who,BlockPos pos){
        NetworkHooks.openGui(who,new SimpleNamedContainerProvider((id,inv,p)->new CyberwareClinic(id,inv,pos),new StringTextComponent("义体手术台")),b->b.func_179255_a(pos));
    }
    final BlockPos pos;final PlayerEntity user;
    final List<String> keys=new ArrayList<>(PARTS.keySet());
    final List<Edit> plan=new ArrayList<>();
    final int[] view=new int[106];
    BlockPos room;
    long started=-1;
    boolean closed,committed;
    int tab,selected=-1,feedback;
    CompoundNBT preview;
    static final class Edit{
        final int kind,index;final ItemStack item;final String key;
        Edit(int k,int i,ItemStack s,String id){kind=k;index=i;item=s.func_77946_l();key=id;}
    }
    CyberwareClinic(int n,PlayerInventory inv,BlockPos p){
        super(TYPE.get(),n);user=inv.field_70458_d;pos=p;
        for(int j=0;j<36;j++){
            int i=j<27?j+9:j-27;
            func_75146_a(new Slot(inv,i,8+j%9*18,j<27?150+j/9*18:208){
                @Override public boolean func_75214_a(ItemStack s){return false;}
                @Override public boolean func_82869_a(PlayerEntity p){return false;}
            });
        }
        for(int i=0;i<view.length;i++)func_216958_a(IntReferenceHolder.func_221497_a(view,i));
        if(!user.field_70170_p.field_72995_K){preview=data(user,true).func_74737_b();refresh();}
    }
    @Override public boolean func_75145_c(PlayerEntity p){
        if(closed||p!=user||!p.func_70089_S()||p.func_175149_v()||p.func_70092_e(pos.func_177958_n()+.5,pos.func_177956_o()+.5,pos.func_177952_p()+.5)>36)return false;
        World w=p.field_70170_p;if(w.field_72995_K)return true;
        if(!w.func_175667_e(pos)||!w.func_175660_a(p,pos))return false;
        Block block=w.func_180495_p(pos).func_177230_c();if(block!=ROBOT.get()&&block!=CHAMBER.get())return false;
        return CyberwareChamber.pair(w,pos)!=null;
    }
    @Override public void func_75134_a(PlayerEntity p){closed=true;plan.clear();if(!p.field_70170_p.field_72995_K)CyberwareChamber.door(p.field_70170_p,room,true);super.func_75134_a(p);}
    @Override public ItemStack func_82846_b(PlayerEntity p,int index){return ItemStack.field_190927_a;}
    @Override public ItemStack func_184996_a(int i,int button,ClickType type,PlayerEntity p){return ItemStack.field_190927_a;}
    boolean check(){
        CompoundNBT test=data(user,true).func_74737_b();int[] counts=new int[36];
        for(Edit edit:plan){
            if(edit.kind==0){
                ItemStack s=user.field_71071_by.func_70301_a(edit.index);
                if(!ItemStack.func_77970_a(s,edit.item)||s.func_77973_b()!=edit.item.func_77973_b()||s.func_190916_E()<++counts[edit.index]||!reason(test,s).isEmpty())return false;
                if(s.func_77973_b() instanceof Native){
                    int n=((Native)s.func_77973_b()).part;String key=EQUIV[n];
                    if(!key.isEmpty())set(test,key,ItemStack.field_190927_a,0);
                    nativeAt(test,n,true);
                }else{
                    String key=edit.key;int n=index(key);if(n>=0)nativeAt(test,n,false);
                    set(test,key,s,rank(test,key)+1);
                }
            }else if(edit.kind==1){
                if(!canRemove(test,edit.key))return false;
                set(test,edit.key,installed(test,edit.key),rank(test,edit.key)-1);
            }else{
                if(!nativeAt(test,edit.index))return false;
                nativeAt(test,edit.index,false);
            }
        }
        preview=test;return true;
    }
    void reset(int why){
        CyberwareChamber.door(user.field_70170_p,room,true);room=null;started=-1;plan.clear();selected=-1;feedback=why;preview=data(user,true).func_74737_b();
    }
    boolean commit(){
        if(committed||!func_75145_c(user)||user.field_71070_bA!=this||plan.isEmpty()||!check()){reset(3);return false;}
        CompoundNBT d=data(user,true);
        for(Edit e:plan){
            if(e.kind==0)install(user,d,user.field_71071_by.func_70301_a(e.index));
            else if(e.kind==1)CyberwareAnatomy.remove(user,d,e.key,false);
            else{nativeAt(d,e.index,false);give(user,new ItemStack(NATIVE.get(e.index).get()));}
        }
        user.field_71071_by.func_70296_d();sync(user,d);plan.clear();committed=true;feedback=4;
        preview=d.func_74737_b();return true;
    }
    void refresh(){
        if(preview==null||closed)return;
        CompoundNBT live=data(user,true);
        int ticks=started<0?0:(int)Math.max(1,user.field_70170_p.func_82737_E()-started+1);
        if(started>=0&&!committed&&ticks>=60)commit();
        if(ticks>=80){CyberwareChamber.door(user.field_70170_p,room,true);room=null;started=-1;committed=false;ticks=0;}
        if(plan.isEmpty())preview=live.func_74737_b();
        view[0]=tab;view[1]=plan.size();view[2]=ticks;view[3]=feedback;view[4]=selected+1;
        int current=essence(live),after=essence(preview),threshold=CyberwareRules.LOW.get();
        view[5]=current&65535;view[6]=after&65535;view[100]=current>>>16;view[101]=after>>>16;view[102]=threshold&65535;view[103]=threshold>>>16;view[7]=lost(preview);view[8]=lost(live);
        view[9]=power(live)&65535;view[10]=power(live)>>>16;view[11]=capacity(preview)&65535;view[12]=capacity(preview)>>>16;
        view[13]=view[14]=0;
        for(int i=0;i<12;i++){
            if(nativeAt(live,i))view[13]|=1<<i;
            if(nativeAt(preview,i))view[14]|=1<<i;
        }
        for(int i=0;i<keys.size();i++){
            view[16+i]=rank(live,keys.get(i));view[56+i]=rank(preview,keys.get(i));
        }
        view[96]=preview.func_74762_e("count");
        view[97]=has(preview,"solar_skin")||has(preview,"coupler")||has(preview,"metabolic")||has(preview,"creative_battery")?1:0;
        view[98]=committed?1:0;view[99]=Math.max(0,(int)Math.min(30000,(live.func_74763_f("immune")-user.field_70170_p.func_82737_E())/20));
    }
    @Override public void func_75142_b(){refresh();super.func_75142_b();}
    @Override public boolean func_75140_a(PlayerEntity p,int code){
        if(p.field_71070_bA!=this||p.field_70170_p.field_72995_K||!func_75145_c(p)||code<0||code>104)return false;
        if(started>=0){if(code==100&&!committed)reset(5);else return false;func_75142_b();return true;}
        if(code>=88&&code<100){tab=code-88;selected=-1;}
        else if(code==100)reset(0);
        else if(code==101){
            if(plan.isEmpty()||!check()){reset(3);return false;}
            int vital=lost(preview)&(2|4|8|64|128);
            if(vital!=0&&feedback!=6){feedback=6;func_75142_b();return true;}
            room=CyberwareChamber.pair(p.field_70170_p,pos);CyberwareChamber.door(p.field_70170_p,room,false);
            started=p.field_70170_p.func_82737_E();committed=false;feedback=0;
        }else if(code==102&&!plan.isEmpty()){
            plan.remove(plan.size()-1);if(!check())reset(3);feedback=0;
        }else{
            if(plan.size()>=32)return false;
            Edit action;
            if(code<36){
                int inv=code<27?code+9:code-27;ItemStack s=p.field_71071_by.func_70301_a(inv);
                if(!(s.func_77973_b() instanceof Implant||s.func_77973_b() instanceof Native))return false;
                String k=s.func_77973_b() instanceof Implant?((Implant)s.func_77973_b()).key:"";
                tab=k.isEmpty()?group(((Native)s.func_77973_b()).part):section(k);selected=code;
                action=new Edit(0,inv,s,k);
            }else if(code<76){
                int i=code-36;if(i>=keys.size())return false;
                String k=keys.get(i);if(!has(preview,k))return false;
                tab=section(k);action=new Edit(1,i,ItemStack.field_190927_a,k);
            }else if(code<88){
                int n=code-76;if(!nativeAt(preview,n))return false;
                tab=group(n);action=new Edit(2,n,ItemStack.field_190927_a,"");
            }else return false;
            plan.add(action);
            if(!check()){plan.remove(plan.size()-1);feedback=action.kind==0?1:2;func_75142_b();return false;}
            feedback=0;
        }
        func_75142_b();return true;
    }
}

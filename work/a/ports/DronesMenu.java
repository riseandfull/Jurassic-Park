package jurassic.local;
import java.util.*;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.*;
import net.minecraft.inventory.container.*;
import net.minecraft.item.*;
import net.minecraft.item.crafting.*;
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
import static jurassic.local.Drones.*;
import static jurassic.local.DronesFrame.*;

/** 装配台、维护面板、分区喷漆及远程控制器使用四种布局。服务端只接收界面动作。 */
final class DronesMenu extends Container {
    static final DeferredRegister<ContainerType<?>> MENUS=DeferredRegister.create(ForgeRegistries.CONTAINERS,"drones");
    static final RegistryObject<ContainerType<DronesMenu>> TYPE=MENUS.register("station",()->IForgeContainerType.create((id,inv,b)->new DronesMenu(id,inv,b.readUnsignedByte(),b.readInt(),null,null)));
    static void init(IEventBus bus){MENUS.register(bus);DronesSystems.init();}
    static void table(PlayerEntity p,BlockPos q){
        if(!(p instanceof ServerPlayerEntity))return;
        NetworkHooks.openGui((ServerPlayerEntity)p,new SimpleNamedContainerProvider((id,inv,u)->new DronesMenu(id,inv,0,-1,null,q),new StringTextComponent("无人机工作台")),b->{b.writeByte(0);b.writeInt(-1);});
    }
    static void show(PlayerEntity p,Copter d,int kind){
        if(!(p instanceof ServerPlayerEntity)||!p.func_110124_au().equals(d.owner)||p.func_175149_v()||kind<1||kind>3)return;
        NetworkHooks.openGui((ServerPlayerEntity)p,new SimpleNamedContainerProvider((id,inv,u)->new DronesMenu(id,inv,kind,d.func_145782_y(),d,null),
            new StringTextComponent(kind==1?"机体维护":kind==2?"无人机涂装":"遥控器")),b->{b.writeByte(kind);b.writeInt(d.func_145782_y());});
    }
    final int kind,id,start;
    final int[] view=new int[120];
    final DronesSurvey survey=new DronesSurvey();
    final Copter drone;
    final BlockPos table;
    final PlayerEntity user;
    final IInventory bag;
    boolean closed;
    int page,chosen,channel,profile;
    final int[] parts={1,1,1,1};
    final List<IRecipe<?>> recipes=new ArrayList<>();
    DronesMenu(int window,PlayerInventory inv,int k,int entity,Copter d,BlockPos pos){
        super(TYPE.get(),window);kind=k;id=entity;table=pos;drone=d;user=inv.field_70458_d;
        bag=d==null?new Inventory(54):d.slots;start=k==1?54:0;
        if(kind==0){
            for(IRecipe<?> r:user.field_70170_p.func_199532_z().func_199510_b()){
                if(!(r instanceof ShapedRecipe||r instanceof ShapelessRecipe)||!r.func_199560_c().func_110624_b().equals("drones"))continue;
                ItemStack s=r.func_77571_b();
                if(s.func_190926_b()||s.func_77973_b() instanceof Aircraft||!s.func_77973_b().getRegistryName().func_110624_b().equals("drones"))continue;
                recipes.add(r);
            }
            recipes.sort(Comparator.comparing(r->r.func_199560_c().toString()));
        }
        if(kind==1){
            if(d!=null){d.slots.func_174889_b(user);d.modules();}
            for(int i=0;i<54;i++){
                final int n=i;
                func_75146_a(new Slot(bag,i,8+i%9*18,i<9?18:50+(i-9)/9*18){
                    @Override public boolean func_75214_a(ItemStack s){return accepts(n,s);}
                    @Override public void func_75218_e(){
                        super.func_75218_e();
                        if(drone!=null&&n<8){if(!func_75216_d())drone.frame.off&=~(1<<n);drone.modules();}
                    }
                });
            }
        }
        for(int i=0;i<27;i++)func_75146_a(new Slot(inv,9+i,8+(i%9)*18,149+(i/9)*18));
        for(int i=0;i<9;i++)func_75146_a(new Slot(inv,i,8+i*18,207));
        for(int i=0;i<view.length;i++)func_216958_a(IntReferenceHolder.func_221497_a(view,i));
        refresh();
    }
    boolean accepts(int n,ItemStack s){
        int chip=drone==null?view[1]:drone.level;
        if(n==8)return energy(s.func_77973_b())>0||repair(s.func_77973_b())>0;
        if(n>=9)return drone==null?(view[11]&1)!=0&&n<9+9*view[3]:drone.has("inventory")&&n<drone.frame.end();
        if(n>=SLOTS[limit(chip,0,4)]||!(s.func_77973_b() instanceof Drones.Module))return false;
        Drones.Module mod=(Drones.Module)s.func_77973_b();
        if(mod.grade>chip)return false;
        for(int i=0;i<SLOTS[chip];i++)if(i!=n&&bag.func_70301_a(i).func_77973_b()==mod)return false;
        return true;
    }
    static final String[] PART={"chip","core","case","engine"};
    static final int[] NUM={1,1,3,4};
    static List<Ingredient> needs(int[] grades){
        List<Ingredient> out=new ArrayList<>();
        for(int i=0;i<4;i++)for(int j=0;j<NUM[i];j++)out.add(Ingredient.func_199804_a(part(PART[i]+grades[i])));
        return out;
    }
    static boolean craft(PlayerEntity p,List<Ingredient> materials,ItemStack result){
        if(result.func_190926_b()||materials.isEmpty())return false;
        int[] take=new int[36];PlayerInventory inv=p.field_71071_by;
        List<ItemStack> rests=new ArrayList<>();
        if(!p.func_184812_l_()){
            for(Ingredient need:materials){
                if(need.func_203189_d())continue;
                int match=-1;
                for(int i=0;i<36;i++){
                    ItemStack s=inv.func_70301_a(i);
                    if(take[i]<s.func_190916_E()&&need.test(s)){match=i;break;}
                }
                if(match<0)return false;
                take[match]++;
                ItemStack sample=inv.func_70301_a(match).func_77946_l();sample.func_190920_e(1);
                if(sample.hasContainerItem())rests.add(sample.getContainerItem());
            }
            // 先完整校验再统一扣料，失败不会吃掉前几种零件。
            for(int i=0;i<36;i++)if(take[i]>0)inv.func_70298_a(i,take[i]);
        }
        rests.add(result.func_77946_l());
        for(ItemStack s:rests)if(!s.func_190926_b()&&!inv.func_70441_a(s)&&!s.func_190926_b())p.func_71019_a(s,false);
        inv.func_70296_d();return true;
    }
    @Override public boolean func_75145_c(PlayerEntity p){
        if(closed||p!=user||p.func_175149_v())return false;
        if(p.field_70170_p.field_72995_K)return true;
        if(kind==0)return table!=null&&p.field_70170_p.func_180495_p(table).func_177230_c()==TABLE.get()&&
            p.func_70092_e(table.func_177958_n()+.5,table.func_177956_o()+.5,table.func_177952_p()+.5)<64&&p.field_70170_p.func_175660_a(p,table);
        if(drone==null||!drone.func_70089_S()||drone.field_70170_p!=p.field_70170_p||!p.func_110124_au().equals(drone.owner))return false;
        if(kind!=3)return drone.slots.func_70300_a(p);
        for(Hand h:Hand.values()){
            ItemStack s=p.func_184586_b(h);
            if(s.func_77973_b()==RADIO.get()&&s.func_77942_o()&&s.func_77978_p().func_186855_b("drone")&&drone.func_110124_au().equals(s.func_77978_p().func_186857_a("drone")))return true;
        }
        return false;
    }
    @Override public void func_75134_a(PlayerEntity p){
        super.func_75134_a(p);
        if(!closed&&kind==1&&drone!=null)drone.slots.func_174886_c(p);closed=true;
    }
    void pair(int i,int n){view[i]=n&65535;view[i+1]=n>>>16;}
    int number(int i){return (view[i]&65535)|(view[i+1]<<16);}
    void loc(int i,BlockPos q){
        pair(i,q==null?0:q.func_177958_n());view[i+2]=q==null?-999:q.func_177956_o();pair(i+3,q==null?0:q.func_177952_p());
    }
    void refresh(){
        if(user.field_70170_p.field_72995_K||closed)return;
        view[0]=page;
        if(kind==0){
            for(int i=0;i<4;i++)view[i+1]=parts[i];
            view[5]=chosen;view[6]=recipes.size();return;
        }
        if(drone==null)return;
        Copter d=drone;DronesFrame f=d.frame;
        view[1]=d.level;view[2]=f.core;view[3]=f.casing;view[4]=f.engine;view[5]=d.battery;view[6]=(int)Math.ceil(d.hp);
        view[7]=d.mode;view[8]=f.power;view[9]=f.off;view[10]=f.model;
        String[] flags={"inventory","control","path","follow","camera","xp","scan","scan2","ore","return","shooting","player","animals","deposit","collect"};
        view[11]=0;for(int i=0;i<flags.length;i++)if(d.has(flags[i]))view[11]|=1<<i;
        pair(12,f.storedXp);view[14]=f.pitch;view[15]=f.camera;view[16]=f.radius();view[17]=f.scanMax();
        view[18]=f.loop?1:0;view[19]=d.rank("mine");view[20]=f.area?1:0;view[21]=f.autoFight?1:0;
        view[22]=d.path.size();view[23]=d.cursor;view[24]=channel;view[25]=profile;
        for(int i=0;i<8;i++)pair(26+2*i,f.colors[i]&0xffffff);
        loc(42,d.base);loc(47,d.target);loc(52,f.corner1);loc(57,f.corner2);loc(62,d.systems.closestOre);loc(67,d.func_233580_cy_());
        view[72]=d.systems.monsters;view[73]=d.systems.animals;view[74]=d.systems.players;view[75]=d.systems.oreCount;
        view[76]=d.rank("armor");view[77]=d.rank("weapon");view[78]=d.rank("save");
        view[79]=(int)Math.round(f.cost(false)*10);pair(80,(int)Math.max(0,d.battery/Math.max(.01,f.cost(false))));
        pair(82,d.systems.remaining);view[84]=(int)Math.round(f.speed()*200);view[85]=d.func_184207_aI()?1:0;
        view[86]=f.shots%30000;view[87]=d.has("solar")?1:0;view[88]=d.has("heat")?1:0;
        if(page==3&&(kind==1||kind==3))survey.write(this);
    }
    @Override public void func_75142_b(){refresh();super.func_75142_b();}
    boolean assembly(PlayerEntity p,int code){
        if(code<16)parts[code/4]=code%4+1;
        else if(code==16){
            if(!craft(p,needs(parts),make(parts[0],parts[1],parts[2],parts[3])))tell("零件不足，请核对四项需求");
            else tell("无人机已装配");
        }else if(code==17&&chosen>=0&&chosen<recipes.size()){
            IRecipe<?> recipe=recipes.get(chosen);
            if(!craft(p,recipe.func_192400_c(),recipe.func_77571_b()))tell("材料不足");
        }else if(code>=18&&code<20)page=code-18;
        else if(code>=20&&code-20<recipes.size())chosen=code-20;
        else return false;return true;
    }
    void tell(String line){user.func_146105_b(new StringTextComponent(line),true);}
    boolean painter(PlayerEntity p,int code){
        DronesFrame f=drone.frame;String key="JurassicDronePalette"+profile;
        if(code<8)channel=code;
        else if(code>=8&&code<13)f.paint(COLORS[code-8]);
        else if(code==13)f.model^=1;
        else if(code>=14&&code<19)profile=code-14;
        else if(code==19)p.getPersistentData().func_74783_a(key,f.colors.clone());
        else if(code==20)f.paint(p.getPersistentData().func_74759_k(key));
        else if(code>=21&&code<=32){
            int k=code-21,shift=(2-k/4)*8,old=f.colors[channel],n=(old>>shift)&255;
            int v=limit(n+(new int[]{-16,-1,1,16})[k%4],0,255);
            f.colors[channel]=(old&~(255<<shift))|(v<<shift);
        }else if(code>=33&&code<=80){
            int i=code-33,shift=(2-i/16)*8;
            f.colors[channel]=(f.colors[channel]&~(255<<shift))|((i%16)*17<<shift);
        }else if(code==81)Arrays.fill(f.colors,f.colors[channel]);
        else return false;
        drone.func_184212_Q().func_187227_b(Copter.PALETTE,0x1000000|(f.colors[4]&0xffffff));f.sync();return true;
    }
    boolean action(PlayerEntity p,int code){
        Copter d=drone;DronesFrame f=d.frame;
        if(code<8&&kind==1&&code<SLOTS[d.level]&&bag.func_70301_a(code).func_77973_b() instanceof Drones.Module){
            f.off^=1<<code;d.modules();
        }else if(code>=8&&code<=11)page=code-8;
        else if(code>=12&&code<=16){
            int old=d.mode;d.mode=code-12;
            if(!d.available()){d.mode=old;return false;}
            f.area=false;d.cursor=-1;
        }else if(code>=17&&code<=37)f.power=(code-17)*5;
        else if(code==38&&kind==1&&f.storedXp>0){
            int amount=Math.min(10000,f.storedXp);f.storedXp-=amount;p.func_195068_e(amount);
        }else if(code==39)d.func_184226_ay();
        else if(code==40)d.base=d.func_233580_cy_();
        else if(code==41&&d.has("path"))f.loop=!f.loop;
        else if(code==42&&d.has("path")&&!d.path.isEmpty()){f.area=false;d.cursor=0;d.target=d.path.get(0);d.mode=3;}
        else if(code==43&&d.has("path")&&d.path.size()<32)d.path.add(d.func_233580_cy_().func_177977_b());
        else if(code==44&&!d.path.isEmpty()){d.path.remove(d.path.size()-1);d.mode=0;d.cursor=-1;}
        else if(code==45&&d.rank("mine")>0)d.systems.mark(p,d.func_233580_cy_().func_177977_b(),false);
        else if(code==46&&d.rank("mine")>0&&f.corner1!=null)d.systems.mark(p,d.func_233580_cy_().func_177977_b(),true);
        else if(code==47&&d.rank("mine")>0){if(f.area){f.area=false;d.mode=0;}else d.systems.start();}
        else if(code==48)f.autoFight=!f.autoFight;
        else if(code>=49&&code<=61)f.range=limit(code-49,0,f.scanMax());
        else if(code>=62&&code<=96&&d.has("camera"))f.pitch=limit((code-79)*5,-85,85);
        else if(code>=97&&code<=99&&d.has("camera"))f.camera=code-97;
        else if(code>=106&&code<=108&&page==3&&(d.has("scan")||d.has("scan2")||d.has("ore")))return survey.button(code);
        else if(code==100&&kind==1){p.func_71053_j();d.pack();}
        else if(code==101&&kind==1){f.off=0;d.modules();}
        else if(code==102&&kind==1){f.off=255;d.modules();}
        else if(code==103&&kind==1&&d.has("player"))p.func_184220_m(d);
        else if(code==104&&d.has("path")){d.path.clear();d.cursor=-1;d.mode=0;d.target=null;}
        else if(code==105&&kind==1&&d.has("animals")&&!d.func_184207_aI()){
            for(net.minecraft.entity.passive.AnimalEntity a:d.field_70170_p.func_217357_a(net.minecraft.entity.passive.AnimalEntity.class,d.func_174813_aQ().func_186662_g(2)))if(!a.func_184218_aH()&&a.func_184220_m(d))break;
        }else return false;
        f.sync();return true;
    }
    @Override public boolean func_75140_a(PlayerEntity p,int code){
        if(code<0||code>127||p.field_71070_bA!=this||!func_75145_c(p)||p.field_70170_p.field_72995_K)return false;
        boolean accept=kind==0?assembly(p,code):kind==2?painter(p,code):action(p,code);
        if(accept&&!closed)func_75142_b();return accept;
    }
    @Override public ItemStack func_82846_b(PlayerEntity p,int index){
        if(index<0||index>=start+36||!func_75145_c(p))return ItemStack.field_190927_a;
        Slot slot=func_75139_a(index);
        if(!slot.func_75216_d()||!slot.func_82869_a(p))return ItemStack.field_190927_a;
        ItemStack s=slot.func_75211_c(),copy=s.func_77946_l();boolean moved=false;
        if(index<start)moved=func_75135_a(s,start,start+36,true);
        else{
            if(kind==1){
                if(s.func_77973_b() instanceof Drones.Module)moved=func_75135_a(s,0,8,false);
                else if(accepts(8,s))moved=func_75135_a(s,8,9,false);
                if(!moved&&accepts(9,s))moved=func_75135_a(s,9,9+9*view[3],false);
            }
            if(!moved)moved=index<start+27?func_75135_a(s,start+27,start+36,false):func_75135_a(s,start,start+27,false);
        }
        if(!moved||copy.func_190916_E()==s.func_190916_E())return ItemStack.field_190927_a;
        if(s.func_190926_b())slot.func_75215_d(ItemStack.field_190927_a);else slot.func_75218_e();
        slot.func_190901_a(p,s);return copy;
    }
}

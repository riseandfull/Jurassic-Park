package jurassic.local;
import java.util.*;
import net.minecraft.entity.player.*;
import net.minecraft.item.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.text.*;
import net.minecraftforge.fml.RegistryObject;
import flaxbeard.cyberware.api.*;
import flaxbeard.cyberware.api.ICyberware.EnumSlot;
import flaxbeard.cyberware.api.ICyberware.ISidedLimb.EnumSide;
import static jurassic.local.Cyberware.*;

/** 记录原生部位、义体等级和安装时的物品数据。每侧独立，旧版没有记录的部位视为原生。 */
final class CyberwareAnatomy{
    static final String[] NAMES="eyes brain heart lungs stomach skin muscles bones left_arm right_arm left_leg right_leg".split(" ");
    static final String[] EQUIV={"cybereyes","","cyberheart","","","","","","left_arm","right_arm","left_leg","right_leg"};
    static final String[] SECTION={"双眼","颅内","心脏","肺部","腹部","皮肤","肌肉","骨骼","手臂","手掌","腿部","足部"};
    static final String[] KEYS={"cybereyes night_vision underwater_vision hud targeting zoom",
        "cortical_stack ender_jammer transmitter contextualizer matrix","cyberheart defibrillator platelets medkit coupler","oxygen hyperoxygenation",
        "liver_filter metabolic battery adrenaline dense_battery creative_battery","solar_skin spikes synth_skin","reflexes muscles","bone_lacing bone_flex",
        "left_arm right_arm","craft_hands claws mining","left_leg right_leg jump","spurs"};
    static final Map<Integer,RegistryObject<Native>> NATIVE=new LinkedHashMap<>();
    static void init(){
        for(int i=0;i<NAMES.length;i++){final int part=i;NATIVE.put(i,ITEMS.register("body_"+NAMES[i],()->new Native(part)));}
    }
    static int group(int i){return i<8?i:i<10?8:10;}
    static int index(String id){if(id.isEmpty())return -1;return Arrays.asList(EQUIV).indexOf(id);}
    static int section(String key){for(int i=0;i<KEYS.length;i++)if(Arrays.asList(KEYS[i].split(" ")).contains(key))return i;return -1;}
    static int maximum(String k){return k.equals("bone_lacing")?5:k.equals("battery")?4:k.equals("hyperoxygenation")||k.equals("reflexes")?3:1;}
    static int rank(CompoundNBT d,String k){return !has(d,k)?0:Math.max(1,Math.min(maximum(k),d.func_74762_e("rank_"+k)));}
    static int slotOf(CompoundNBT d,String k){for(int i=0;i<d.func_74762_e("count");i++)if(k.equals(d.func_74779_i("slot"+i)))return i;return -1;}
    static boolean nativeAt(CompoundNBT d,int i){return i>=0&&i<12&&(d.func_74762_e("missing")&(1<<i))==0&&(EQUIV[i].isEmpty()||!has(d,EQUIV[i]));}
    static boolean present(CompoundNBT d,int i){return nativeAt(d,i)||!EQUIV[i].isEmpty()&&has(d,EQUIV[i]);}
    static void nativeAt(CompoundNBT d,int i,boolean available){
        int mask=d.func_74762_e("missing");d.func_74768_a("missing",available?mask&~(1<<i):mask|(1<<i));
    }
    static class Native extends Item implements ICyberware,ICyberware.ISidedLimb,ICyberwareTabItem{
        final int part;
        Native(int slot){super(new Properties().func_200917_a(1).func_200916_a(ItemGroup.field_78040_i));part=slot;}
        @Override public EnumSlot getSlot(ItemStack s){return EnumSlot.values()[group(part)];}
        @Override public EnumSide getSide(ItemStack s){return part%2==0?EnumSide.LEFT:EnumSide.RIGHT;}
        @Override public EnumCategory getCategory(ItemStack s){return EnumCategory.BODYPARTS;}
        @Override public boolean isEssential(ItemStack s){return true;}
        @Override public boolean isIncompatible(ItemStack s,ItemStack other){
            ICyberware link=CyberwareAPI.getCyberware(other);
            if(link==null||!link.isEssential(other)||link.getSlot(other)!=getSlot(s))return false;
            return part<8||link instanceof ICyberware.ISidedLimb&&((ICyberware.ISidedLimb)link).getSide(other)==getSide(s);
        }
    }
    static class Battery extends Implant implements ISpecialBattery{
        Battery(String id,int cost){super(id,cost);}
        public int getStoredEnergy(ItemStack s){return key.equals("creative_battery")?getCapacity(s):s.func_77942_o()?Math.min(getCapacity(s),Math.max(0,s.func_77978_p().func_74762_e("power"))):0;}
        public int add(ItemStack s,ItemStack input,int n,boolean simulate){
            if(input!=null&&!input.func_190926_b())return 0;
            int got=Math.max(0,Math.min(n,getCapacity(s)-getStoredEnergy(s)));
            if(got>0&&!simulate)s.func_196082_o().func_74768_a("power",getStoredEnergy(s)+got);return got;
        }
        public int extract(ItemStack s,int n,boolean simulate){
            int got=Math.max(0,Math.min(getStoredEnergy(s),n));if(got>0&&!simulate&&!key.equals("creative_battery"))s.func_196082_o().func_74768_a("power",getStoredEnergy(s)-got);return got;
        }
    }
    static int capacityOf(String k,int n){
        switch(k){case "battery":return 3000*n;case "dense_battery":return 60000;case "creative_battery":return 999999;
            case "defibrillator":return 500;case "metabolic":return 25;default:return 0;}
    }
    static ItemStack stack(String key){return new ItemStack(PARTS.get(key).get());}
    static ItemStack installed(CompoundNBT d,String key){
        if(!has(d,key))return ItemStack.field_190927_a;
        ItemStack s=d.func_74764_b("ware_"+key)?ItemStack.func_199557_a(d.func_74775_l("ware_"+key)):stack(key);
        if(s.func_77973_b()!=PARTS.get(key).get())s=stack(key);
        s.func_190920_e(rank(d,key));return s;
    }
    static ItemStack[][] required(String key){
        if(key.equals("targeting"))return new ItemStack[][]{{stack("cybereyes")},{stack("hud")}};
        if(eyeUpgrade(key))return new ItemStack[][]{{stack("cybereyes")}};
        if(section(key)==9)return new ItemStack[][]{{stack("left_arm"),stack("right_arm")}};
        if(key.equals("jump"))return new ItemStack[][]{{stack("left_leg"),stack("right_leg")}};
        return new ItemStack[0][];
    }
    static boolean conflict(String k,String other){
        if(k.equals(other))return false;
        if(section(k)==9&&section(other)==9||section(k)==7&&section(other)==7)return true;
        return pair(k,other,"cortical_stack","transmitter")||pair(k,other,"cyberheart","defibrillator")||
            pair(k,other,"cyberheart","coupler")||pair(k,other,"battery","dense_battery");
    }
    static boolean pair(String a,String b,String x,String y){return (a.equals(x)&&b.equals(y))||(a.equals(y)&&b.equals(x));}
    static boolean prereq(CompoundNBT d,String k,String removing){
        for(ItemStack[] group:required(k)){
            boolean found=false;
            for(ItemStack s:group){
                String key=((Implant)s.func_77973_b()).key;
                if(!key.equals(removing)&&has(d,key)){found=true;break;}
            }
            if(!found)return false;
        }
        return true;
    }
    static String reason(CompoundNBT d,ItemStack s){
        Item it=s.func_77973_b();if(it instanceof Native){
            int i=((Native)it).part;
            if(nativeAt(d,i))return "该部位已有原生部件";
            if(!EQUIV[i].isEmpty()&&has(d,EQUIV[i])&&!canRemove(d,EQUIV[i]))return "请先卸下依赖该部位的附属件";
            return "";
        }
        if(!(it instanceof Implant))return "请选中原生部位或义体";
        Implant ware=(Implant)it;String key=ware.key;
        if(rank(d,key)>=maximum(key))return "已到该部件的安装上限";
        if(!prereq(d,key,""))return "缺少前置部件，请查看物品提示";
        if(!has(d,key)&&essence(d)<=ware.cost)return "安装后精华不足";
        for(String k:PARTS.keySet())if(has(d,k)&&conflict(key,k))return "与"+stack(k).func_200301_q().getString()+"冲突";
        return "";
    }
    static boolean canRemove(CompoundNBT d,String key){
        if(!has(d,key))return false;
        if(rank(d,key)>1)return true;
        for(String other:PARTS.keySet())if(!other.equals(key)&&has(d,other)&&prereq(d,other,"")&&!prereq(d,other,key))return false;
        return true;
    }
    static void give(PlayerEntity p,ItemStack s){
        if(!s.func_190926_b()&&!p.func_191521_c(s)&&!s.func_190926_b())p.func_71019_a(s,false);
    }
    static void set(CompoundNBT d,String key,ItemStack s,int n){
        int count=d.func_74762_e("count"),index=slotOf(d,key);
        if(n<=0){
            CyberwarePhysiology.forget(d,key);
            d.func_82580_o("part_"+key);d.func_82580_o("rank_"+key);d.func_82580_o("ware_"+key);
            if(index>=0){
                for(int i=index;i<count-1;i++)d.func_74778_a("slot"+i,d.func_74779_i("slot"+(i+1)));
                d.func_82580_o("slot"+(count-1));d.func_74768_a("count",count-1);
            }
        }else{
            if(index<0){d.func_74778_a("slot"+count,key);d.func_74768_a("count",count+1);}
            d.func_74757_a("part_"+key,true);d.func_74768_a("rank_"+key,Math.min(maximum(key),n));
            ItemStack copy=s.func_77946_l();copy.func_190920_e(1);
            d.func_218657_a("ware_"+key,copy.func_77955_b(new CompoundNBT()));
        }
    }
    static boolean install(PlayerEntity p,CompoundNBT d,ItemStack s){
        String why=reason(d,s);
        if(!why.isEmpty()){message(p,why);return false;}
        Item it=s.func_77973_b();ItemStack source=s.func_77946_l();source.func_190920_e(1);
        if(!p.func_184812_l_())s.func_190918_g(1);
        if(it instanceof Native){
            int i=((Native)it).part;
            if(!EQUIV[i].isEmpty()&&has(d,EQUIV[i]))remove(p,d,EQUIV[i],false);
            nativeAt(d,i,true);return true;
        }
        Implant ware=(Implant)it;String key=ware.key;int i=index(key),qty=rank(d,key);
        if(i>=0&&nativeAt(d,i)){
            nativeAt(d,i,false);give(p,new ItemStack(NATIVE.get(i).get()));
        }
        int stored=0;
        if(ware instanceof Battery&&key.equals("dense_battery")){
            stored=((Battery)ware).getStoredEnergy(source);source.func_196082_o().func_74768_a("power",0);
        }
        set(d,key,source,qty+1);change(d,stored);ware.onAdded(p,source);return true;
    }
    static boolean remove(PlayerEntity p,CompoundNBT d,String key,boolean restore){
        if(!canRemove(d,key)){message(p,"请先卸下依赖此部件的附属件");return false;}
        int n=rank(d,key),i=index(key),before=power(d);
        ItemStack s=installed(d,key);s.func_190920_e(1);
        set(d,key,s,n-1);
        if(i>=0&&restore&&!nativeAt(d,i)){
            for(int j=0;j<36;j++){
                ItemStack natural=p.field_71071_by.func_70301_a(j);
                if(natural.func_77973_b()==NATIVE.get(i).get()){
                    natural.func_190918_g(1);nativeAt(d,i,true);break;
                }
            }
        }
        if(key.equals("dense_battery")){
            // 电量先归还给拆下的电容，余量留给身体内其他储能部件。
            int reserved=Math.min(60000,Math.max(0,before-200));
            s.func_196082_o().func_74768_a("power",reserved);d.func_74768_a("power",Math.max(0,before-reserved));
        }
        change(d,0);((Implant)s.func_77973_b()).onRemoved(p,s);give(p,s);return true;
    }
    static void message(PlayerEntity p,String line){p.func_146105_b(new StringTextComponent(line),true);}
    static int lost(CompoundNBT d){
        if(d==null)return 0;int mask=0;for(int i=0;i<12;i++)if(!present(d,i))mask|=1<<i;return mask;
    }
    static boolean vital(int i){return i==1||i==2||i==3||i==6||i==7;}
    static int visual(CompoundNBT d){
        if(d==null)return 0;int mask=lost(d);
        if(!has(d,"synth_skin")){
            for(int i:new int[]{0,2,8,9,10,11})if(has(d,EQUIV[i]))mask|=1<<(12+i);
            if(has(d,"muscles"))mask|=1<<24;
        }
        return mask;
    }
}

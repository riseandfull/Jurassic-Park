package jurassic.local;
import java.util.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.block.Blocks;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.registries.ForgeRegistries;
import static jurassic.local.Drones.*;

/** 芯片、核心、外壳、引擎可独立装配。沿用旧版模块数字编号的次序，前四种是原空白模块。 */
final class DronesFrame {
    static final String[] LEGACY=("blank1 blank2 blank3 blank4 inventory animals player transport collect xp both_collect deposit scan scan2 ore both_scan "+
        "control path follow movement camera weapon1 weapon2 weapon3 weapon4 armor1 armor2 armor3 armor4 shooting save1 save2 save3 save4 "+
        "heat solar power return deflect deflame deexplosion defense mine1 mine2 mine3 mine4").split(" ");
    static final String[] AREAS={"Wing","Engine","Arm","Core","Body top","Body","Body bottom","Leg"};
    static final int[][] COLORS={
        {0x22282d,0xb9c8d2,0x71787e,0xffc64a,0xc8d1d7,0x83888e,0x454951,0x323940},
        {-1792,-15103,-15103,-1792,-4963827,-5961206,-5961206,-5961206},
        {-1774371,-9393742,-14321761,-9393742,-14321761,-15256231,-15392463,-15256231},
        {-15600764,-13539243,-13539243,-15600764,-2755681,-13539243,-11245519,-11245519},
        {-1,-3355444,-10066330,-1,-11184811,-15592942,-13355980,-13421773}
    };
    final Copter d;
    int core=1,casing=1,engine=1,power=100,off,storedXp,model,frequency=-1,pitch,range,camera;
    int[] colors=COLORS[0].clone();
    double debt;
    boolean loop,area,autoFight=true,paused;
    BlockPos corner1,corner2;
    int shots,delay;
    DronesFrame(Copter drone){d=drone;}
    static int tier(int x){return Math.max(1,Math.min(4,x));}
    static int limit(int x,int min,int max){return Math.max(min,Math.min(max,x));}
    static Item part(String key){return ForgeRegistries.ITEMS.getValue(new ResourceLocation("drones",key));}
    int capacity(){return CAPACITY[core];}
    int health(){return HP[casing];}
    int end(){return 9+casing*9;}
    double speed(){return (new double[]{0,.25,.50,1,1.5})[engine]*power/100.0;}
    int scanMax(){return (d.level+(d.has("scan2")?2:1))*2;}
    int radius(){return range<=0?scanMax():Math.min(range,scanMax());}
    double attack(){return core+1.5*d.rank("weapon");}
    double efficiency(){return 1.0-d.rank("save")*.1;}
    double cost(boolean idle){
        int occupied=0;
        for(int i=9;i<end();i++)if(!d.slots.func_70301_a(i).func_190926_b())occupied++;
        double amount=d.level*.5+engine*(power/100.0)+(core+casing)*.25+occupied*.2;
        return (idle?amount/60:amount)*efficiency();
    }
    void spend(double amount){
        debt+=amount;
        int n=(int)debt;
        if(n!=0){d.battery=limit(d.battery-n,0,capacity());debt-=n;}
    }
    void parts(int chip,int co,int ca,int en){
        d.level=tier(chip);core=tier(co);casing=tier(ca);engine=tier(en);
        d.battery=capacity();d.hp=health();
    }
    static ItemStack make(int chip,int core,int casing,int engine){
        ItemStack item=new ItemStack(AIRCRAFT.get(tier(chip)-1).get());
        CompoundNBT data=new CompoundNBT();
        data.func_74768_a("level",chip);data.func_74768_a("core",core);
        data.func_74768_a("casing",casing);data.func_74768_a("engine",engine);
        data.func_74768_a("charge",CAPACITY[tier(core)]);data.func_74776_a("hp",HP[tier(casing)]);
        item.func_196082_o().func_218657_a("machine",data);return item;
    }
    static int energy(Item it){
        return it==Items.field_151044_h?10:it==Items.field_151042_j?100:it==Items.field_151043_k?200:
               it==Items.field_151045_i?1000:it==Items.field_151166_bC?2000:it==Items.field_151137_ax?200:0;
    }
    static int repair(Item i){
        return i==Blocks.field_150339_S.func_199767_j()?10:i==Blocks.field_150340_R.func_199767_j()?20:
            i==Blocks.field_150484_ah.func_199767_j()?40:i==Blocks.field_150475_bE.func_199767_j()?60:0;
    }
    boolean apply(ItemStack s,PlayerEntity p){
        if(s.func_190926_b())return false;
        Item it=s.func_77973_b();int heal=repair(it),charge=energy(it);
        if(it==Items.field_151042_j&&d.hp<health()&&(p==null||!p.func_225608_bj_()))heal=5;
        if(heal>0&&d.hp<health())d.hp=Math.min(health(),d.hp+heal);
        else if(charge>0&&d.battery<capacity())d.battery=Math.min(capacity(),d.battery+charge);
        else return false;
        if(p==null||!p.func_184812_l_())s.func_190918_g(1);
        return true;
    }
    void paint(int[] source){
        if(source.length!=8)return;
        for(int i=0;i<8;i++)colors[i]=source[i]&0xffffff;
        sync();
    }
    void sync(){
        CompoundNBT style=new CompoundNBT();
        style.func_74783_a("colors",colors.clone());style.func_74768_a("model",model);
        style.func_74768_a("power",d.battery>0?power:0);style.func_74768_a("pitch",pitch);
        style.func_74768_a("camera",camera);style.func_74768_a("mine",d.rank("mine"));
        style.func_74768_a("mode",d.mode);style.func_74768_a("charge",d.battery);style.func_74768_a("max",capacity());
        style.func_74757_a("pilot",d.has("control"));
        d.func_184212_Q().func_187227_b(Copter.STYLE,style);
    }
    void save(CompoundNBT tag){
        tag.func_74768_a("core",core);tag.func_74768_a("casing",casing);tag.func_74768_a("engine",engine);
        tag.func_74768_a("throttle",power);tag.func_74768_a("disabled",off);
        tag.func_74768_a("xp",storedXp);tag.func_74768_a("model",model);tag.func_74768_a("frequency",frequency);
        tag.func_74768_a("pitch",pitch);tag.func_74768_a("camera",camera);tag.func_74768_a("radius",range);
        tag.func_74783_a("palette",colors.clone());tag.func_74780_a("consumption",debt);
        tag.func_74757_a("loop",loop);tag.func_74757_a("mineArea",area);tag.func_74757_a("passive",!autoFight);
        if(corner1!=null)tag.func_74772_a("point1",corner1.func_218275_a());
        if(corner2!=null)tag.func_74772_a("point2",corner2.func_218275_a());
        if(d.func_145818_k_())tag.func_74778_a("title",d.func_200201_e().getString());
    }
    void title(String name){
        String clean=name.replaceAll("[\\p{Cntrl}§]","").trim();
        if(clean.length()>32)clean=clean.substring(0,32);
        if(!clean.isEmpty()&&!clean.equals("#$Drone"))d.func_200203_b(new StringTextComponent(clean));
    }
    void read(CompoundNBT tag){
        int level=tier(tag.func_74762_e("level"));
        parts(level,tag.func_74764_b("core")?tag.func_74762_e("core"):level,tag.func_74764_b("casing")?tag.func_74762_e("casing"):level,
            tag.func_74764_b("engine")?tag.func_74762_e("engine"):level);
        power=tag.func_74764_b("throttle")?limit(tag.func_74762_e("throttle"),0,100):100;
        off=tag.func_74762_e("disabled")&255;storedXp=Math.max(0,tag.func_74762_e("xp"));
        model=tag.func_74762_e("model")&1;frequency=tag.func_74764_b("frequency")?tag.func_74762_e("frequency"):-1;
        pitch=limit(tag.func_74762_e("pitch"),-85,85);camera=limit(tag.func_74762_e("camera"),0,2);
        range=limit(tag.func_74762_e("radius"),0,12);debt=tag.func_74769_h("consumption");
        if(!Double.isFinite(debt)||Math.abs(debt)>1)debt=0;
        loop=tag.func_74767_n("loop");autoFight=!tag.func_74767_n("passive");
        corner1=tag.func_74764_b("point1")?BlockPos.func_218283_e(tag.func_74763_f("point1")):null;
        corner2=tag.func_74764_b("point2")?BlockPos.func_218283_e(tag.func_74763_f("point2")):null;
        area=corner1!=null&&corner2!=null&&tag.func_74767_n("mineArea");
        title(tag.func_74779_i("title"));
        if(tag.func_74759_k("palette").length==8)paint(tag.func_74759_k("palette"));
        else mono(d.paint());
    }
    void mono(int rgb){
        int c=(rgb&0x1000000)!=0?rgb&0xffffff:new int[]{0xe9e8df,0xb63025,0xeb8a30,0xe8cb38,0x56bb4a,0x1984a3}[Math.floorMod(rgb,6)];
        colors[1]=colors[4]=c;sync();
    }
    static ItemStack oldStack(CompoundNBT old){
        if(old.func_74762_e("Count")<=0)return ItemStack.field_190927_a;
        String id=old.func_74779_i("id");
        if(id.startsWith("minecraft:")){
            try{
                com.mojang.serialization.Dynamic<net.minecraft.nbt.INBT> value=new com.mojang.serialization.Dynamic<>(net.minecraft.nbt.NBTDynamicOps.field_210820_a,old.func_74737_b());
                CompoundNBT upgraded=(CompoundNBT)net.minecraft.util.datafix.DataFixesManager.func_210901_a().update(net.minecraft.util.datafix.TypeReferences.field_211295_k,value,512,2586).getValue();
                ItemStack n=ItemStack.func_199557_a(upgraded);
                if(!n.func_190926_b())return n;
            }catch(RuntimeException ignored){}
        }
        return ItemStack.func_199557_a(old);
    }
    // 旧机体数据来自原模组的 Drone Info，按当时的实际注册顺序映射模块，旧数字不再参与运行。
    void legacy(CompoundNBT tag){
        CompoundNBT t=tag.func_74775_l("Drone Info");
        parts(t.func_74762_e("Chip"),t.func_74762_e("Core"),t.func_74762_e("Casing"),t.func_74762_e("Engine"));
        if(t.func_74764_b("Battery"))d.battery=limit((int)Math.ceil(t.func_74769_h("Battery")),0,capacity());
        if(t.func_74764_b("Damage"))d.hp=limit((int)Math.ceil(t.func_74769_h("Damage")),1,health());
        power=t.func_74764_b("EngineLevel")?limit((int)Math.round(t.func_74769_h("EngineLevel")*100),0,100):100;
        title(t.func_74779_i("Name"));frequency=t.func_74762_e("Controller Frequency");
        CompoundNBT mods=t.func_74775_l("Modules"),disabled=t.func_74775_l("Disabled Modules"),inv=t.func_74775_l("Inv");
        off=0;
        for(int i=0;i<Math.min(8,mods.func_74762_e("Count"));i++){
            int n=mods.func_74762_e(""+i);
            if(n<0||n>=LEGACY.length)continue;
            d.slots.func_70299_a(i,new ItemStack(part(LEGACY[n])));
            for(int j=0;j<Math.min(8,disabled.func_74762_e("Count"));j++)if(disabled.func_74762_e(""+j)==n)off|=1<<i;
        }
        for(int i=0;i<36;i++)if(inv.func_74764_b("IS "+i)){
            CompoundNBT old=inv.func_74775_l("IS "+i);
            ItemStack s=oldStack(old);
            d.slots.func_70299_a(9+i,s);
        }
        CompoundNBT aux=mods.func_74775_l("MNBT");
        storedXp=Math.max(0,aux.func_74762_e("Collected XP"));
        if(aux.func_74764_b("Return X"))d.base=new BlockPos(aux.func_74769_h("Return X"),aux.func_74769_h("Return Y"),aux.func_74769_h("Return Z"));
        if(aux.func_74764_b("x0")&&aux.func_74764_b("x1")){
            corner1=new BlockPos(aux.func_74762_e("x0"),aux.func_74762_e("y0"),aux.func_74762_e("z0"));
            corner2=new BlockPos(aux.func_74762_e("x1"),aux.func_74762_e("y1"),aux.func_74762_e("z1"));
        }
        CompoundNBT a=t.func_74775_l("Appearance"),v=a.func_74775_l("Palette").func_74775_l("Palette");
        model=a.func_74762_e("Model ID")&1;
        for(int i=0;i<8;i++)if(v.func_74764_b(AREAS[i]))colors[i]=(int)v.func_74763_f(AREAS[i])&0xffffff;
        d.mode=0;d.cursor=-1;d.modules();sync();
    }
}

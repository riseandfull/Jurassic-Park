package jurassic.local;

import java.util.*;
import net.minecraft.item.*;
import net.minecraft.nbt.*;
import static jurassic.local.Cyberware.*;
import static jurassic.local.CyberwareAnatomy.*;

/** 旧 ForgeCaps 中的 12 个部位数组使用驼峰物品名和 Damage 子类型。只在识别出旧数据时转换。 */
final class CyberwareLegacy {
    static final Map<String,String[]> OLD=new LinkedHashMap<>();
    static {
        part("cybereyes","cybereyes");part("cyberheart","cyberheart");
        part("cybereyeUpgrades","night_vision underwater_vision hud targeting zoom");
        part("brainUpgrades",KEYS[1]);part("denseBattery","dense_battery");part("creativeBattery","creative_battery");
        part("heartUpgrades","defibrillator platelets medkit coupler");part("lungsUpgrades",KEYS[3]);
        part("lowerOrgansUpgrades","liver_filter metabolic battery adrenaline");part("skinUpgrades",KEYS[5]);
        part("muscleUpgrades",KEYS[6]);part("boneUpgrades",KEYS[7]);part("handUpgrades",KEYS[9]);
        part("legUpgrades","jump");part("footUpgrades","spurs");part("cyberlimbs","left_arm right_arm left_leg right_leg");
    }
    static void part(String id,String values){OLD.put(("cyberware:"+id).toLowerCase(Locale.ROOT),values.split(" "));}
    static CompoundNBT migrate(CompoundNBT t){
        ListNBT groups=t.func_150295_c("cyberware",9),discard=t.func_150295_c("discard",1);
        CompoundNBT d=new CompoundNBT();int energy=Math.max(0,t.func_74762_e("storedPower"));
        for(int i=0;i<12;i++){
            int n=group(i)*2+(i>=8?i%2:0);
            if(n<discard.size()&&((ByteNBT)discard.get(n)).func_150290_f()>0)nativeAt(d,i,false);
        }
        ListNBT extra=new ListNBT();
        for(int i=0;i<Math.min(12,groups.size());i++){
            ListNBT contents=groups.func_202169_e(i);
            for(int j=0;j<Math.min(10,contents.size());j++){
                CompoundNBT old=contents.func_150305_b(j);
                String id=old.func_74779_i("id").toLowerCase(Locale.ROOT);
                if(id.isEmpty()||old.func_74762_e("Count")<=0)continue;
                int k=old.func_74762_e("Damage");
                if(id.equals("cyberware:bodypart")&&k>=0&&k<12){nativeAt(d,k,true);continue;}
                String[] variants=OLD.get(id);if(variants==null||k<0||k>=variants.length){extra.add(old.func_74737_b());continue;}
                String key=variants[k];ItemStack s=stack(key);
                if(old.func_74764_b("tag"))s.func_77982_d(old.func_74775_l("tag").func_74737_b());
                if(key.equals("dense_battery")&&s.func_77942_o()){
                    energy+=Math.min(60000,Math.max(0,s.func_77978_p().func_74762_e("power")));s.func_77978_p().func_74768_a("power",0);
                }
                if(index(key)>=0)nativeAt(d,index(key),false);
                set(d,key,s,rank(d,key)+old.func_74762_e("Count"));
            }
        }
        if(!extra.isEmpty())d.func_218657_a("unmapped110",extra);
        d.func_74768_a("power",Math.min(capacity(d),energy));
        d.func_74757_a("from110",true);return d;
    }
}

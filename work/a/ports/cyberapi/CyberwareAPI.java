package flaxbeard.cyberware.api;
import java.util.*;
import net.minecraft.item.*;
import net.minecraft.entity.*;
import net.minecraftforge.common.capabilities.*;
import jurassic.local.CyberwareBridge;

/** 1.16.5 源码兼容接口，使用 LivingEntity、CompoundNBT 及 Forge 能力系统。 */
public final class CyberwareAPI{
    @CapabilityInject(ICyberwareUserData.class)
    public static Capability<ICyberwareUserData> CYBERWARE_CAPABILITY=null;
    public static final Map<ItemStack,ICyberware> linkedWare=new LinkedHashMap<>();
    public static void linkCyberware(ItemStack s,ICyberware ware){if(!s.func_190926_b()&&ware!=null)linkedWare.put(s.func_77946_l(),ware);}
    public static void linkCyberware(Item it,ICyberware ware){linkCyberware(new ItemStack(it),ware);}
    public static ICyberware getCyberware(ItemStack s){
        if(s==null||s.func_190926_b())return null;Item it=s.func_77973_b();
        if(it instanceof ICyberware)return (ICyberware)it;
        for(Map.Entry<ItemStack,ICyberware> pair:linkedWare.entrySet())if(pair.getKey().func_77973_b()==it&&(!pair.getKey().func_77942_o()||ItemStack.func_77970_a(s,pair.getKey())))return pair.getValue();
        return null;
    }
    public static boolean isCyberware(ItemStack stack){return getCyberware(stack)!=null;}
    public static ICyberwareUserData getCapability(Entity e){
        return e==null||CYBERWARE_CAPABILITY==null?null:e.getCapability(CYBERWARE_CAPABILITY).orElse(null);
    }
    public static boolean hasCapability(Entity e){return getCapability(e)!=null;}
    public static boolean isCyberwareInstalled(Entity e,ItemStack s){return hasCapability(e)&&getCapability(e).isCyberwareInstalled(s);}
    public static ItemStack getCyberware(Entity e,ItemStack s){return hasCapability(e)?getCapability(e).getCyberware(s):ItemStack.field_190927_a;}
    public static int getCyberwareRank(Entity e,ItemStack s){return hasCapability(e)?getCapability(e).getCyberwareRank(s):0;}
    public static void updateData(Entity e){CyberwareBridge.send(e);}
}

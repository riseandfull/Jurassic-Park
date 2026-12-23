package jurassic.local;

import java.util.*;
import net.minecraft.entity.*;
import net.minecraft.entity.player.*;
import net.minecraft.item.*;
import net.minecraft.nbt.*;
import net.minecraft.util.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.*;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import flaxbeard.cyberware.api.*;
import flaxbeard.cyberware.api.ICyberware.EnumSlot;
import flaxbeard.cyberware.api.ICyberware.ISidedLimb.EnumSide;
import static jurassic.local.Cyberware.*;
import static jurassic.local.CyberwareAnatomy.*;

/** 让游戏内义体、原生部位及第三方扩展共享同一份数据。玩家沿用先前版本的 ForgeData 存储。 */
public final class CyberwareBridge implements ICyberwareUserData{
    final LivingEntity owner;
    final CompoundNBT local=new CompoundNBT();
    final List<ItemStack> outages=new ArrayList<>();
    final List<Integer> when=new ArrayList<>();
    boolean immune;
    public CyberwareBridge(){this(null);}
    CyberwareBridge(LivingEntity e){owner=e;}
    static void init(IEventBus bus){
        bus.addListener(CyberwareBridge::setup);
        MinecraftForge.EVENT_BUS.addGenericListener(Entity.class,CyberwareBridge::attach);
    }
    static void setup(FMLCommonSetupEvent e){
        CapabilityManager.INSTANCE.register(ICyberwareUserData.class,new Capability.IStorage<ICyberwareUserData>(){
            public INBT writeNBT(Capability<ICyberwareUserData> c,ICyberwareUserData d,Direction side){return d.serializeNBT();}
            public void readNBT(Capability<ICyberwareUserData> c,ICyberwareUserData d,Direction side,INBT tag){if(tag instanceof CompoundNBT)d.deserializeNBT((CompoundNBT)tag);}
        },CyberwareBridge::new);
    }
    static void attach(AttachCapabilitiesEvent<Entity> e){
        if(!(e.getObject() instanceof PlayerEntity||e.getObject() instanceof CyberZombie))return;
        LivingEntity target=(LivingEntity)e.getObject();
        LazyOptional<ICyberwareUserData> ref=LazyOptional.of(()->new CyberwareBridge(target));
        e.addCapability(new ResourceLocation(ID,"cyberware"),new ICapabilitySerializable<CompoundNBT>(){
            public CompoundNBT serializeNBT(){return ref.map(ICyberwareUserData::serializeNBT).orElseGet(CompoundNBT::new);}
            public void deserializeNBT(CompoundNBT t){ref.ifPresent(x->x.deserializeNBT(t));}
            public <T> LazyOptional<T> getCapability(Capability<T> cap,Direction side){
                return cap!=null&&cap==CyberwareAPI.CYBERWARE_CAPABILITY?ref.cast():LazyOptional.empty();
            }
        });
        e.addListener(ref::invalidate);
    }
    public static void send(Entity e){if(e instanceof ServerPlayerEntity)sync((PlayerEntity)e,data((PlayerEntity)e,true));}
    CompoundNBT state(){
        if(owner==null)return local;
        if(owner instanceof PlayerEntity)return data((PlayerEntity)owner,true);
        CompoundNBT doc=owner.getPersistentData();
        if(!doc.func_74764_b("cyberware"))doc.func_218657_a("cyberware",new CompoundNBT());
        return doc.func_74775_l("cyberware");
    }
    @Override public CompoundNBT serializeNBT(){return state().func_74737_b();}
    @Override public void deserializeNBT(CompoundNBT n){
        CompoundNBT copy=n.func_150297_b("cyberware",9)?CyberwareLegacy.migrate(n):n.func_74737_b(),d=state();
        if(owner==null||!owner.field_70170_p.field_72995_K){copy.func_82580_o("displayLimit");copy.func_82580_o("displayCritical");}
        for(String key:new HashSet<>(d.func_150296_c()))d.func_82580_o(key);
        d.func_74768_a("count",0);d.func_197643_a(copy);updateCapacity();
    }
    @Override public ItemStack[] getInstalledCyberware(EnumSlot slot){
        CompoundNBT d=state();ItemStack[] out=new ItemStack[10];Arrays.fill(out,ItemStack.field_190927_a);int n=0;
        for(int i=0;i<12;i++)if(group(i)==slot.ordinal()&&nativeAt(d,i))out[n++]=new ItemStack(NATIVE.get(i).get());
        for(String key:KEYS[slot.ordinal()].split(" "))if(n<10&&has(d,key))out[n++]=installed(d,key);
        for(int i=0;i<10&&n<10;i++)if(d.func_74764_b(key(slot,i)))out[n++]=ItemStack.func_199557_a(d.func_74775_l(key(slot,i)));
        return out;
    }
    static String key(EnumSlot slot,int i){return "addon_"+slot.ordinal()+"_"+i;}
    @Override public void setInstalledCyberware(LivingEntity e,EnumSlot slot,ItemStack[] stacks){
        if(stacks==null||owner!=null&&e!=null&&owner!=e)return;
        CompoundNBT d=state();
        for(ItemStack old:getInstalledCyberware(slot)){
            ICyberware link=CyberwareAPI.getCyberware(old);if(link!=null&&e!=null)link.onRemoved(e,old);
        }
        for(int i=0;i<12;i++)if(group(i)==slot.ordinal())nativeAt(d,i,false);
        for(String k:KEYS[slot.ordinal()].split(" "))set(d,k,ItemStack.field_190927_a,0);
        for(int i=0;i<10;i++)d.func_82580_o(key(slot,i));
        int accepted=0;
        for(ItemStack value:stacks){
            ICyberware ware=CyberwareAPI.getCyberware(value);
            if(ware==null||ware.getSlot(value)!=slot||accepted>=10)continue;
            ItemStack s=value.func_77946_l();s.func_190920_e(Math.min(Math.max(1,ware.installedStackSize(s)),s.func_190916_E()));
            if(s.func_77973_b() instanceof Native)nativeAt(d,((Native)s.func_77973_b()).part,true);
            else if(s.func_77973_b() instanceof Implant)set(d,((Implant)s.func_77973_b()).key,s,s.func_190916_E());
            else d.func_218657_a(key(slot,accepted),s.func_77955_b(new CompoundNBT()));
            if(e!=null)ware.onAdded(e,s);accepted++;
        }
        updateCapacity();send(owner);
    }
    @Override public ItemStack getCyberware(ItemStack search){
        ICyberware ware=CyberwareAPI.getCyberware(search);
        if(ware!=null)for(ItemStack s:getInstalledCyberware(ware.getSlot(search)))if(!s.func_190926_b()&&s.func_77973_b()==search.func_77973_b())return s;
        return ItemStack.field_190927_a;
    }
    @Override public boolean isCyberwareInstalled(ItemStack s){return !getCyberware(s).func_190926_b();}
    @Override public int getCyberwareRank(ItemStack s){return getCyberware(s).func_190916_E();}
    @Override public boolean hasEssential(EnumSlot s){return hasEssential(s,EnumSide.LEFT)&&hasEssential(s,EnumSide.RIGHT);}
    @Override public boolean hasEssential(EnumSlot s,EnumSide side){
        if(!s.hasEssential())return true;
        int index=s==EnumSlot.ARM?8:s==EnumSlot.LEG?10:s.ordinal();
        if(present(state(),index+(s.isSided()&&side==EnumSide.RIGHT?1:0)))return true;
        for(ItemStack it:getInstalledCyberware(s)){
            ICyberware w=CyberwareAPI.getCyberware(it);
            if(w!=null&&w.isEssential(it)&&(!(w instanceof ICyberware.ISidedLimb)||!s.isSided()||((ICyberware.ISidedLimb)w).getSide(it)==side))return true;
        }
        return false;
    }
    @Override public void setHasEssential(EnumSlot s,boolean left,boolean right){
        for(int i=0;i<12;i++)if(group(i)==s.ordinal()&&(EQUIV[i].isEmpty()||!has(state(),EQUIV[i])))nativeAt(state(),i,i<8||i%2==0?left:right);
    }
    @Override public void updateCapacity(){
        CompoundNBT d=state();int bonus=0,cost=0;
        for(String k:d.func_150296_c())if(k.startsWith("addon_")){
            ItemStack s=ItemStack.func_199557_a(d.func_74775_l(k));ICyberware ware=CyberwareAPI.getCyberware(s);
            if(ware!=null){bonus+=Math.max(0,ware.getCapacity(s));cost+=Math.max(0,ware.getEssenceCost(s));}
        }
        d.func_74768_a("addonPower",bonus);d.func_74768_a("addonCost",cost);change(d,0);
    }
    @Override public int getMaxEssence(){return state().func_74764_b("displayLimit")?state().func_74762_e("displayLimit"):CyberwareRules.MAX.get();}
    @Override public int getEssence(){return essence(state());}
    @Override public void setEssence(int n){CompoundNBT d=state();d.func_74768_a("adjust",0);d.func_74768_a("adjust",Math.min(getMaxEssence(),n)-essence(d));}
    @Override public int getStoredPower(){return power(state());}
    @Override public int getCapacity(){return capacity(state());}
    @Override public void resetBuffer(){outages.clear();when.clear();}
    @Override public void addPower(int n,ItemStack source){if(n>0)change(state(),Math.min(n,getCapacity()));}
    @Override public boolean isAtCapacity(ItemStack s){return isAtCapacity(s,0);}
    @Override public boolean isAtCapacity(ItemStack s,int n){return getCapacity()-getStoredPower()<=n;}
    @Override public float getPercentFull(){return getStoredPower()/(float)Math.max(1,getCapacity());}
    @Override public boolean usePower(ItemStack s,int amount){return usePower(s,amount,true);}
    @Override public boolean usePower(ItemStack s,int amount,boolean passive){
        if(amount<0)return false;if(immune)return true;
        if(amount>getStoredPower()){
            if(outages.size()>=32){outages.remove(0);when.remove(0);}
            outages.add(s==null?ItemStack.field_190927_a:s.func_77946_l());when.add(owner==null?0:owner.field_70173_aa);return false;
        }
        change(state(),-amount);return true;
    }
    @Override public List<ItemStack> getPowerOutages(){return outages;}
    @Override public List<Integer> getPowerOutageTimes(){return when;}
    @Override public void setImmune(){immune=true;}
    @Override public void resetWare(){immune=false;resetBuffer();deserializeNBT(CyberwareRules.initial());send(owner);}
}

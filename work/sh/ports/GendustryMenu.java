package jurassic.ports;
import java.util.*;
import genetics.api.mutation.IMutation;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.*;
import net.minecraft.inventory.container.*;
import net.minecraft.item.*;
import net.minecraft.util.IntReferenceHolder;
import net.minecraft.util.text.*;
import net.minecraftforge.common.extensions.IForgeContainerType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.fml.network.NetworkHooks;
import net.minecraftforge.registries.*;
import static jurassic.ports.Gendustry.*;
import static jurassic.ports.GendustryGenes.*;

final class GendustryMenu extends Container {
    static final DeferredRegister<ContainerType<?>> MENUS=DeferredRegister.create(ForgeRegistries.CONTAINERS,"gendustry");
    static final RegistryObject<ContainerType<GendustryMenu>> TYPE=MENUS.register("lab",()->IForgeContainerType.create((i,inv,b)->new GendustryMenu(i,inv,null,b.func_150789_c(40))));
    static void init(IEventBus bus){MENUS.register(bus);}
    static void open(PlayerEntity p,Unit tile){
        if(!(p instanceof ServerPlayerEntity))return;
        NetworkHooks.openGui((ServerPlayerEntity)p,new SimpleNamedContainerProvider((id,inv,user)->new GendustryMenu(id,inv,tile,tile.type),new TranslationTextComponent("block.gendustry."+tile.type)),b->b.func_180714_a(tile.type));
    }
    final Unit unit;
    final boolean hive,adv;
    final String machine;
    final IInventory inv;
    final int size;
    final int[] v=new int[34];
    int page;
    GendustryMenu(int id,PlayerInventory p,Unit tile,String name){
        super(TYPE.get(),id);unit=tile;machine=name;hive=name.equals("industrial_apiary");adv=name.equals("mutatron_adv");size=hive?27:7;
        inv=tile==null?new Inventory(size):tile.inventory();
        for(int i=0;i<size;i++){
            final int k=i;int[] pos=position(i);
            func_75146_a(new Slot(inv,i,pos[0],pos[1]){
                @Override public boolean func_75214_a(ItemStack s){return allowed(k,s);}
                @Override public int func_75219_a(){return hive&&k==0?1:64;}
            });
        }
        int dy=adv?22:0;
        for(int i=0;i<27;i++)func_75146_a(new Slot(p,9+i,8+18*(i%9),84+dy+18*(i/9)));
        for(int i=0;i<9;i++)func_75146_a(new Slot(p,i,8+18*i,142+dy));
        for(int i=0;i<v.length;i++)func_216958_a(IntReferenceHolder.func_221497_a(v,i));
        refresh();
    }
    boolean allowed(int k,ItemStack s){
        if(unit!=null)return inv.func_94041_b(k,s);
        if(hive)return k<2||k<9&&s.func_77973_b() instanceof Upgrade;
        if(k==3||k==5||position(k)[0]<0)return false;
        if(k==2)return s.func_77973_b()==LAB.get();
        if(k==6)return s.func_77973_b()==Items.field_151137_ax||s.func_77973_b()==Items.field_221858_em;
        if(k==4)return net.minecraftforge.fluids.FluidUtil.getFluidHandler(s).isPresent();
        if(machine.startsWith("mutatron"))return parent(s,k==1);
        if(k==1)return machine.equals("sampler")?s.func_77973_b()==BLANK.get():s.func_77973_b()==TEMPLATE.get()||machine.equals("transposer")&&s.func_77973_b()==BLANK.get();
        if(machine.equals("sampler")||machine.equals("imprinter"))return !(s.func_77973_b() instanceof Card)&&root(s)!=null;
        if(machine.equals("transposer")||machine.equals("replicator"))return s.func_77973_b() instanceof Card&&!entries(s).isEmpty();
        return GendustryMedia.yieldFor(machine,s)>0;
    }
    boolean tanks(){return machine.startsWith("mutat")||machine.equals("replicator")||machine.equals("liquifier")||machine.equals("extractor")||machine.equals("mutagen_producer");}
    int[] position(int i){
        if(hive){
            if(i<2)return new int[]{39,29+23*i};
            if(i<9)return new int[]{8+18*(i-2),175};
            if(i>=18)return new int[]{191+18*((i-18)%5),122+18*((i-18)/5)};
            return new int[]{116+18*((i-9)%3),25+18*((i-9)/3)}; // 下九格改放侧栏。
        }
        int[] hidden={-500,-500};
        if(i==4||i==5)return tanks()?new int[]{i==4?192:230,160}:hidden;
        if(i==6)return new int[]{282,160};
        if(machine.startsWith("mutatron"))return new int[][]{{60,30},{60,53},{98,17},{142,41}}[i];
        if(machine.equals("replicator"))return i==0?new int[]{98,17}:i==3?new int[]{142,41}:hidden;
        if(machine.equals("mutagen_producer")||machine.equals("extractor")||machine.equals("liquifier")){
            if(i==0)return new int[]{44,41};
            if(machine.equals("extractor")&&i==2)return new int[]{94,19};
            if(machine.equals("extractor")&&i==3)return new int[]{192,115};
            return hidden;
        }
        return new int[][]{{41,49},{74,28},{98,28},{137,49}}[i];
    }
    void number(int key,int data){v[key]=data&65535;v[key+1]=data>>>16;}
    int value(int key){return (v[key]&65535)|(v[key+1]<<16);}
    void refresh(){
        if(unit==null)return;
        number(0,unit.power.getEnergyStored());number(2,unit.power.getMaxEnergyStored());
        for(int i=0;i<6;i++)v[26+i]=unit.covers.sides[i];
        if(hive){
            Apiary a=unit.apiary();v[8]=a.getQueen().func_190926_b()?1:unit.power.getEnergyStored()<a.energy()?6:0;
            v[9]=a.energy();v[10]=a.logic==null?0:a.logic.getBeeProgressPercent();v[11]=a.getTemperature().ordinal();v[12]=a.getHumidity().ordinal();
            v[13]=0;
            if(a.errors.hasErrors())for(forestry.api.core.IErrorState err:a.errors.getErrorStates())if(err instanceof forestry.core.errors.EnumErrorCode){v[13]=1+((forestry.core.errors.EnumErrorCode)err).ordinal();break;}
            v[14]=unit.redstoneMode;
            if(unit.redstoneBlocked())v[8]=5;
            return;
        }
        GendustryWork x=unit.work;x.refresh();number(4,x.paid);number(6,x.cost);v[8]=x.status;v[9]=x.speed();v[10]=x.labRate;
        v[11]=x.paused?1:0;v[12]=x.selected+1;v[13]=x.options.size();
        for(int i=0;i<2;i++){v[14+2*i]=x.media.amount(i);v[15+2*i]=x.media.getTankCapacity(i);}
        v[18]=x.outputMb;
        page=Math.min(page,Math.max(0,(v[13]-1)/6));v[19]=page;
        for(int i=0;i<6;i++){
            int idx=i+page*6;
            v[20+i]=idx>=x.options.size()?0:x.options.get(idx).getResultingSpecies().getRegistryName().toString().hashCode()&32767;
        }
    }
    @Override public void func_75142_b(){refresh();super.func_75142_b();}
    @Override public boolean func_75145_c(PlayerEntity p){return inv.func_70300_a(p);}
    @Override public boolean func_75140_a(PlayerEntity p,int code){
        if(unit==null||p.func_175149_v()||!func_75145_c(p))return false;
        if(hive){
            if(code!=3)return false;
            unit.redstoneMode=(unit.redstoneMode+1)&3;
            unit.func_70296_d();refresh();return true;
        }
        if(code==0){unit.work.paused=!unit.work.paused;unit.func_70296_d();}
        else if(!adv)return false;
        else if(code==1&&page>0)page--;
        else if(code==2&&(page+1)*6<unit.work.options.size())page++;
        else if(code<10||code>15||!unit.work.choose(page*6+code-10))return false;
        refresh();return true;
    }
    @Override public ItemStack func_82846_b(PlayerEntity p,int i){
        if(i<0||i>=field_75151_b.size())return ItemStack.field_190927_a;
        Slot slot=field_75151_b.get(i);
        if(!slot.func_75216_d()||!slot.func_82869_a(p))return ItemStack.field_190927_a;
        ItemStack raw=slot.func_75211_c(),copy=raw.func_77946_l();boolean moved=false;
        if(i<size)moved=func_75135_a(raw,size,size+36,true);
        else{
            for(int j=0;j<(hive?9:7);j++){
                if(!allowed(j,raw))continue;
                if(func_75135_a(raw,j,j+1,false)){moved=true;break;}
            }
            if(!moved)moved=i<size+27?func_75135_a(raw,size+27,size+36,false):func_75135_a(raw,size,size+27,false);
        }
        if(!moved||copy.func_190916_E()==raw.func_190916_E())return ItemStack.field_190927_a;
        if(raw.func_190926_b())slot.func_75215_d(ItemStack.field_190927_a);else slot.func_75218_e();
        slot.func_190901_a(p,raw);return copy;
    }
}

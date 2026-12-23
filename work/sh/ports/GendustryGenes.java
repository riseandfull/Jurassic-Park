package jurassic.ports;

import java.util.*;
import forestry.api.apiculture.*;
import forestry.api.apiculture.genetics.*;
import forestry.api.arboriculture.TreeManager;
import forestry.api.arboriculture.genetics.*;
import forestry.api.lepidopterology.ButterflyManager;
import forestry.api.lepidopterology.genetics.*;
import genetics.api.GeneticHelper;
import genetics.api.GeneticsAPI;
import genetics.api.root.*;
import genetics.api.root.components.ComponentKeys;
import genetics.api.alleles.*;
import genetics.api.individual.*;
import genetics.api.mutation.*;
import genetics.api.organism.IOrganismType;
import net.minecraft.item.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.ResourceLocation;
import static jurassic.ports.Gendustry.*;

/** 只使用 Forestry 已启用的游戏物种。每次装卡、读回和合并都校验类型，绝不跨物种套用同名字段。 */
@SuppressWarnings({"rawtypes","unchecked"})
final class GendustryGenes {
    static IIndividualRoot root(String key){
        switch(key){
            case "bee":return BeeManager.beeRootDefinition.maybe().orElse(null);
            case "tree":return TreeManager.treeRootDefinition.maybe().orElse(null);
            case "butterfly":return ButterflyManager.butterflyRootDefinition.maybe().orElse(null);
            default:return null;
        }
    }
    static String kind(IIndividualRoot r){
        return r instanceof IBeeRoot?"bee":r instanceof ITreeRoot?"tree":r instanceof IButterflyRoot?"butterfly":"";
    }
    static IIndividualRoot root(ItemStack s){
        if(s.func_190926_b())return null;
        if(s.func_77973_b() instanceof Card){
            String type=s.func_77942_o()?s.func_77978_p().func_74779_i("GendustryRoot"):"";
            // 上次移植的卡片只有 GendustryBee 键。
            return root(type.isEmpty()?"bee":type);
        }
        IIndividual i=GeneticHelper.<IIndividual>getIndividual(s).orElse(null);
        return i!=null&&!kind(i.getRoot()).isEmpty()?i.getRoot():null;
    }
    static IIndividual member(ItemStack s){
        IIndividualRoot r=root(s);
        if(r==null||s.func_77973_b() instanceof Card)throw new IllegalArgumentException();
        return (IIndividual)r.create(s).orElse(null);
    }
    static int size(IIndividualRoot root){
        int n=0;for(IChromosomeType t:root.getKaryotype())if(t!=null&&!t.isEmpty())n++;return n;
    }
    // Forestry 6.0.14 中 SPEED 和 TOLERATES_RAIN 的 getName() 同为 speed，CAVE_DWELLING 也被误命名。
    static String field(IChromosomeType t){
        if(t==BeeChromosomes.TOLERATES_RAIN)return "tolerates_rain";
        if(t==BeeChromosomes.CAVE_DWELLING)return "cave_dwelling";
        return t.getName();
    }
    static CompoundNBT normalize(ItemStack stack,CompoundNBT old){
        if(old.isEmpty()||stack.func_77978_p().func_74762_e("GendustrySchema")>=2)return old;
        CompoundNBT n=old.func_74737_b();
        if(n.func_74764_b("tolerates_rain")){
            n.func_74778_a("cave_dwelling",n.func_74779_i("tolerates_rain"));n.func_82580_o("tolerates_rain");
        }
        if(n.func_74779_i("speed").matches("forestry:bool_(true|false)")){
            n.func_74778_a("tolerates_rain",n.func_74779_i("speed"));n.func_82580_o("speed");
        }
        return n;
    }
    static Map<IChromosomeType,IAllele> readCard(IIndividualRoot r,ItemStack s){
        if(!(s.func_77973_b() instanceof Card)||r==null||(!entries(s).isEmpty()&&root(s)!=r))throw new IllegalArgumentException();
        CompoundNBT n=entries(s);
        Map<IChromosomeType,IAllele> result=new LinkedHashMap<>();
        IAlleleRegistry registry=GeneticsAPI.apiInstance.getAlleleRegistry();
        for(IChromosomeType t:r.getKaryotype()){
            if(t==null||t.isEmpty()||!n.func_74764_b(field(t)))continue;
            ResourceLocation key=new ResourceLocation(n.func_74779_i(field(t)));
            IAllele a=registry.getAllele(key).orElse(null);
            if(registry.isBlacklisted(key))throw new IllegalArgumentException("林业禁用 "+t.getName()+" "+key);
            if(a==null||!key.equals(a.getRegistryName())||!t.isValid(a))throw new IllegalArgumentException("性状与模板不符 "+field(t)+" "+key);
            result.put(t,a);
        }
        if(result.size()!=n.func_186856_d()||s.func_77973_b()==SAMPLE.get()&&result.size()!=1)throw new IllegalArgumentException();
        return result;
    }
    static ItemStack copyOne(ItemStack s){ItemStack out=s.func_77946_l();if(!out.func_190926_b())out.func_190920_e(1);return out;}
    static void write(ItemStack s,IIndividualRoot r,IChromosomeType t,IAllele a){
        if(!s.func_77942_o()||s.func_77978_p().func_74762_e("GendustrySchema")<2){
            CompoundNBT migrated=entries(s).func_74737_b();
            s.func_196082_o().func_218657_a("GendustryBee",migrated);s.func_196082_o().func_74768_a("GendustrySchema",2);
        }
        s.func_196082_o().func_74778_a("GendustryRoot",kind(r));
        s.func_190925_c("GendustryBee").func_74778_a(field(t),a.getRegistryName().toString());
    }
    static ItemStack sample(ItemStack s,Random rng){
        IIndividual i=member(s);IIndividualRoot r=i.getRoot();
        List<IChromosomeType> pool=new ArrayList<>();
        for(IChromosomeType t:r.getKaryotype())if(t!=null&&!t.isEmpty())pool.add(t);
        IChromosomeType t=pool.get(rng.nextInt(pool.size()));
        ItemStack out=new ItemStack(SAMPLE.get());
        write(out,r,t,rng.nextBoolean()?i.getGenome().getActiveAllele(t):i.getGenome().getInactiveAllele(t));
        readCard(r,out);return out;
    }
    static ItemStack merge(ItemStack target,ItemStack source){
        IIndividualRoot r=root(source);
        Map<IChromosomeType,IAllele> changes=readCard(r,source);
        if(changes.isEmpty())throw new IllegalArgumentException();
        if(target.func_77973_b()==BLANK.get()&&source.func_77973_b()==SAMPLE.get())return copyOne(source);
        if(target.func_77973_b()!=TEMPLATE.get())throw new IllegalArgumentException();
        readCard(r,target);
        ItemStack out=copyOne(target);changes.forEach((type,allele)->write(out,r,type,allele));readCard(r,out);return out;
    }
    static IIndividual change(IIndividual original,ItemStack card,boolean full){
        IIndividualRoot r=original.getRoot();
        Map<IChromosomeType,IAllele> changes=readCard(r,card);
        if(changes.isEmpty()||full&&changes.size()!=size(r))throw new IllegalArgumentException();
        IIndividualBuilder b=original.toBuilder();
        changes.forEach((t,a)->b.set(t,a,true).set(t,a,false));
        IIndividual created=b.build();
        for(Map.Entry<IChromosomeType,IAllele> e:changes.entrySet()){
            if(!e.getValue().equals(created.getGenome().getActiveAllele(e.getKey()))||
               !e.getValue().equals(created.getGenome().getInactiveAllele(e.getKey())))throw new IllegalArgumentException();
        }
        return created;
    }
    static ItemStack checked(ItemStack stack,IIndividual expected){
        IIndividual loaded=member(ItemStack.func_199557_a(stack.func_77955_b(new CompoundNBT())));
        if(loaded==null||!loaded.getGenome().isGeneticEqual(expected.getGenome())||loaded.getMate().isPresent()!=expected.getMate().isPresent())throw new IllegalArgumentException();
        if(expected instanceof IBee&&(((IBee)loaded).getGeneration()!=((IBee)expected).getGeneration()||((IBee)loaded).isNatural()!=((IBee)expected).isNatural()))throw new IllegalArgumentException();
        return stack;
    }
    static ItemStack imprint(ItemStack target,ItemStack card){
        IIndividual old=member(target);IIndividualRoot r=old.getRoot();IIndividual made=change(old,card,false);
        // 只替换游戏中个体的 Genome，保留已配对信息、世代、耐久等。
        CompoundNBT n=old.write(new CompoundNBT());
        n.func_218657_a("Genome",made.getGenome().writeToNBT(new CompoundNBT()));
        IIndividual fresh=r.create(n);
        if(!fresh.getGenome().isGeneticEqual(made.getGenome())||fresh.getMate().isPresent()!=old.getMate().isPresent())throw new IllegalArgumentException();
        if(old.isAnalyzed()||entries(card).func_186856_d()==size(r))fresh.analyze();
        ItemStack out=copyOne(target);if(!GeneticHelper.setIndividual(out,fresh))throw new IllegalArgumentException();
        return checked(out,fresh);
    }
    static ItemStack product(IIndividual i,boolean natural){
        IIndividualRoot r=i.getRoot();IOrganismType type;
        if(i instanceof IBee){
            IBee bee=(IBee)i;bee.setIsNatural(natural);
            if(!bee.getMate().isPresent())bee.mate(bee.getGenome());
            if(!bee.getMate().isPresent())throw new IllegalArgumentException();
            type=EnumBeeType.QUEEN;
        }else if(r instanceof ITreeRoot)type=EnumGermlingType.SAPLING;
        else if(r instanceof IButterflyRoot)type=EnumFlutterType.BUTTERFLY;
        else throw new IllegalArgumentException();
        return checked(r.createStack(i,type),i);
    }
    static ItemStack replicate(ItemStack card){
        IIndividualRoot r=root(card);if(r==null)throw new IllegalArgumentException();
        IIndividual i=change(r.getDefaultMember(),card,true);i.analyze();return product(i,false);
    }
    static boolean parent(ItemStack s,boolean second){
        IIndividualRoot r=root(s);if(r==null||s.func_77973_b() instanceof Card)return false;
        Object type=r.getType(s).orElse(null);
        return r instanceof IBeeRoot?type==(second?EnumBeeType.DRONE:EnumBeeType.PRINCESS):
            r instanceof ITreeRoot&&type==(second?EnumGermlingType.POLLEN:EnumGermlingType.SAPLING);
    }
    static List<IMutation> options(Unit u,ItemStack first,ItemStack second){
        List<IMutation> list=new ArrayList<>();
        IIndividualRoot r=root(first);
        if(r==null||r!=root(second)||!parent(first,false)||!parent(second,true)||!r.hasComponent(ComponentKeys.MUTATIONS))return list;
        IGenome a=member(first).getGenome(),b=member(second).getGenome();
        IMutationContainer all=(IMutationContainer)r.getComponent(ComponentKeys.MUTATIONS);
        for(Object o:all.getCombinations(a.getPrimary(),b.getPrimary(),true)){
            IMutation m=(IMutation)o;
            if(m.getBaseChance()<=0||GeneticsAPI.apiInstance.getAlleleRegistry().isBlacklisted(m.getResultingSpecies().getRegistryName()))continue;
            String name=m.getResultingSpecies().getRegistryName().func_110623_a().toLowerCase(Locale.ROOT);
            // 原配置中特殊的节庆组合仍然交给 Forestry 判定。
            if(m instanceof IBeeMutation&&name.matches(".*(leporine|merry|tipsy|tricky)$")){
                if(u==null||((IBeeMutation)m).getChance(u.apiary(),(IAlleleBeeSpecies)a.getPrimary(),(IAlleleBeeSpecies)b.getPrimary(),a,b)<=0)continue;
            }
            list.add(m);
        }
        list.sort(Comparator.comparing(m->m.getResultingSpecies().getRegistryName().toString()));
        return list;
    }
    static ItemStack mutate(ItemStack from,IMutation result){
        IIndividual parent=member(from);
        return product(result.getRoot().templateAsIndividual(result.getTemplate()),parent instanceof IBee&&((IBee)parent).isNatural());
    }
    static IMutation select(List<IMutation> candidates,Random rng){
        List<IMutation> secret=new ArrayList<>(),normal=new ArrayList<>();
        for(IMutation m:candidates)(m.isSecret()?secret:normal).add(m);
        List<IMutation> pool=normal.isEmpty()||!secret.isEmpty()&&rng.nextInt(100)<10?secret:normal;
        return pool.get(rng.nextInt(pool.size()));
    }
    static boolean fragile(ItemStack s){
        IIndividualRoot r=root(s);
        return r instanceof IBeeRoot&&r.getType(s).orElse(null)!=EnumBeeType.DRONE&&!((IBee)member(s)).isNatural();
    }
}


package jurassic.ports;
import java.util.*;
import genetics.api.*;
import genetics.api.root.*;
import genetics.api.root.components.*;
import genetics.api.classification.*;
import genetics.api.alleles.*;
import forestry.api.apiculture.BeeManager;
import forestry.api.apiculture.genetics.*;
import forestry.apiculture.genetics.BeeDefinition;
import forestry.apiculture.genetics.alleles.AlleleEffects;
import forestry.core.genetics.alleles.EnumAllele;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.registries.ForgeRegistries;

/** 恢复原包启用的 bees_color.cfg 和 bees_patreon.cfg，向林业自身注册蜂种、模板及 17 条组合。 */
@GeneticPlugin(modId="gendustry",priority=EventPriority.LOWEST)
public final class GendustryBeePlugin implements IGeneticPlugin{
    static final String[] IDS="black red green brown blue purple cyan silver gray pink lime yellow lightblue magenta orange white derpious".split(" ");
    static final String[] BINOMIAL="Atrum Rubrum Prasinus Cerinus Cumatilis Ferrugineus Cyanus Argentum Pullus Albens Ferris Croceus Aer Magentas Crocotulus Albus Asinalis".split(" ");
    static final int[] RGB={0x1e1b1b,0xb3312c,0x3b511a,0x51301a,0x253192,0x7b2fbe,0x287697,0xababab,0x434343,0xd88198,0x41cd34,0xdecf2a,0x6689d3,0xc354cd,0xeb8844,0xf0f0f0,0x6fbaf7};
    static final String[] FIRST="DILIGENT DILIGENT yellow DILIGENT DILIGENT blue green white white red green DILIGENT blue pink red DILIGENT CULTIVATED".split(" ");
    static final String[] SECOND="white COMMON blue TROPICAL FOREST red blue gray black white white MODEST white blue yellow WINTRY MARSHY".split(" ");
    static final int[] SPEED={1,1,2,1,1,2,3,2,2,3,3,1,3,3,2,1};
    final Map<String,IAlleleBeeSpecies> bees=new LinkedHashMap<>();
    IClassification colors,extra;
    @Override public void registerClassifications(IClassificationRegistry registry){
        if(BeeManager.beeFactory==null)return;
        colors=BeeManager.beeFactory.createBranch("gendustry_color","Chromatis");
        extra=BeeManager.beeFactory.createBranch("gendustry_patreon","Patreoni");
        IClassification family=registry.getClassification("family.apidae");
        if(family!=null){family.addMemberGroup(colors);family.addMemberGroup(extra);}
    }
    @Override public void registerAlleles(IAlleleRegistry registry){
        if(colors==null)return;
        for(int i=0;i<IDS.length;i++){
            String id=IDS[i];boolean special=i==16;
            IAlleleBeeSpeciesBuilder b=BeeManager.beeFactory.createSpecies("gendustry","species_"+id,id);
            b.setBranch(special?extra:colors).setDominant(true).setBinomial(BINOMIAL[i]).setAuthority(special?"Evan B.":"BDEW")
                .setTranslationKey("gendustry.bee."+id).setDescriptionKey("gendustry.bee.about."+id).setColour(RGB[i]|0xff000000,0xffe8d56a);
            ResourceLocation comb=new ResourceLocation(special?"forestry:bee_comb_stringy":"gendustry:honey_comb_"+id);
            b.addProduct(()->new ItemStack(ForgeRegistries.ITEMS.getValue(comb)),special?.15F:.30F);
            IAlleleBeeSpecies bee=b.build();registry.registerAllele(bee,BeeChromosomes.SPECIES);bees.put(id,bee);
        }
    }
    IAlleleBeeSpecies parent(String id){return bees.containsKey(id)?bees.get(id):BeeDefinition.valueOf(id).getSpecies();}
    // 必须在 Forestry 为根对象构造不可变个体列表之前提供模板，后期只注册配对。
    final Map<String,IAlleleTemplate> templates=new LinkedHashMap<>();
    @Override public void registerListeners(IGeneticListenerRegistry registry){
        if(colors!=null)registry.add("rootBees",new IGeneticListener<IBee>(){
            @Override public <C extends IRootComponent<IBee>> void onComponentSetup(C component){
                if(component instanceof ITemplateContainer)install((ITemplateContainer<IBee>)component);
            }
        });
    }
    void install(ITemplateContainer<IBee> target){
        for(int i=0;i<IDS.length;i++){
            boolean special=i==16;
            IAlleleTemplateBuilder b=(special?forestry.apiculture.genetics.BeeBranchDefinition.BOGGY:forestry.apiculture.genetics.BeeBranchDefinition.INDUSTRIOUS).getTemplateBuilder();
            if(!special)b.set(BeeChromosomes.LIFESPAN,EnumAllele.Lifespan.SHORT).set(BeeChromosomes.FLOWERING,EnumAllele.Flowering.SLOW);
            b.set(BeeChromosomes.SPECIES,bees.get(IDS[i]));
            if(special)b.set(BeeChromosomes.EFFECT,AlleleEffects.effectNone).set(BeeChromosomes.FLOWER_PROVIDER,EnumAllele.Flowers.VANILLA).set(BeeChromosomes.FLOWERING,EnumAllele.Flowering.FASTEST);
            else b.set(BeeChromosomes.SPEED,SPEED[i]==1?EnumAllele.Speed.FAST:SPEED[i]==2?EnumAllele.Speed.FASTER:EnumAllele.Speed.FASTEST);
            IAlleleTemplate template=b.build();templates.put(IDS[i],template);target.registerTemplate(template);
        }
    }
    @Override public void onFinishRegistration(IRootManager manager,IGeneticApiInstance instance){
        if(bees.isEmpty()||BeeManager.beeRoot==null)return;
        for(int i=0;i<IDS.length;i++){
            IAlleleTemplate template=templates.get(IDS[i]);
            BeeManager.beeMutationFactory.createMutation(parent(FIRST[i]),parent(SECOND[i]),template.alleles(),10);
        }
    }
}


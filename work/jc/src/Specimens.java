package local.jurassic;

import java.util.*;
import net.minecraft.block.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import static local.jurassic.Jurassic.*;

// 2.0.2 的物种编号在四组矿石中并不连续。新存档用明确的注册名携带物种，不依赖旧 metadata。
final class Specimens {
    static final int[] ORIGINAL={3,7,9,13,19,20,0};
    static final String[][] BONES={
        "skull tooth tail_vertebrae shoulder ribcage pelvis neck_vertebrae hind_leg_bones front_leg_bones".split(" "),
        "skull tooth arm_bones leg_bones neck pelvis ribcage shoulder tail_vertebrae".split(" "),
        "skull tail_vertebrae shoulder ribcage pelvis neck_vertebrae leg_bones foot_bones arm_bones".split(" "),
        "ribcage front_leg_bones hind_leg_bones neck_vertebrae pelvis shoulder_bone skull tail_vertebrae teeth".split(" "),
        "front_leg_bones hind_leg_bones horn neck_vertebrae pelvis ribcage shoulder_bone skull tail_vertebrae tooth".split(" "),
        "arm_bones foot_bones leg_bones neck_vertebrae pelvis ribcage shoulder_bone skull tail_vertebrae tooth".split(" "),
        "claw tooth skull".split(" ")
    };
    static final Map<String,Kind> BONE=new HashMap<>();
    static final List<String> PLANTS=new ArrayList<>();
    static final Map<String,String> TISSUE=new HashMap<>(),DISK=new HashMap<>(),DNA=new HashMap<>();
    static final String[] PARTS={"_plant_tissue","_plant_genome","_plant_dna","_callus"};
    static final String[] EGGS={"fossilized_egg_1","fossilized_egg_2","fossilized_egg_3"};
    static void init(){
        for(Kind k:Kind.values()){
            for(String part:BONES[k.ordinal()]){
                String key=k.id+"_"+part;
                BONE.put(key,k);BONE.put(key+"_fresh",k);
                if(!part.equals("skull"))add(key,()->new Item(props(Catalog.FOSSILS)));
                add(key+"_fresh",()->new Item(props(Catalog.FOSSILS)));
            }
            block("encased_"+k.id,()->Excavation.deposit(true));
            block("deposit_"+k.id,()->Excavation.deposit(false));
        }
        for(int i=0;i<4;i++)block("encased_fossil_"+i,()->Excavation.deposit(true));
        for(String egg:EGGS)add(egg,()->new Item(props(Catalog.FOSSILS)));
        for(String key:"amber_aphid twig_fossil petri_dish_agar plant_cells plant_cells_petri_dish laser mr_dna_keychain liquid_agar ajuginucula_smithii_oil".split(" "))add(key,()->new Item(props(Catalog.supply(key))));
        add("ajuginucula_smithii_leaves",()->new Item(props(Catalog.PLANTS).func_221540_a(new Food.Builder().func_221456_a(1).func_221454_a(.5f).func_221453_d())));
        add("empty_syringe",Syringe::new);
        add("chilean_sea_bass",()->new Item(props(Catalog.FOODS).func_221540_a(new Food.Builder().func_221456_a(10).func_221454_a(1f).func_221453_d())));
        add("onion",()->new Botany.Seed("wild_onion",true));
        add("ajuginucula_smithii_seeds",()->new Botany.Seed("ajuginucula_smithii",false));
        add("gracilaria",()->new Botany.Seed("gracilaria_seaweed",false));
        PLANTS.addAll(Arrays.asList(Lab.FLORA));PLANTS.remove("west_indian_lilac");PLANTS.add("liriodendrites");
        for(String id:PLANTS){
            TISSUE.put(id+PARTS[0],id);DISK.put(id+PARTS[1],id);DNA.put(id+PARTS[2],id);
            for(String suffix:PARTS)add(id+suffix,()->suffix.equals("_callus")?new Callus(id):new Item(props(Catalog.PLANTS)));
        }
    }
    static Block stone(){return new Block(AbstractBlock.Properties.func_200950_a(Blocks.field_150348_b));}
    static String id(Item it){
        ResourceLocation key=it.getRegistryName();
        return key!=null&&ID.equals(key.func_110624_b())?key.func_110623_a():"";
    }
    static Kind choose(int group,Random r){
        List<Kind> choices=new ArrayList<>();
        for(Kind k:Kind.values())if(ORIGINAL[k.ordinal()]/16==group)choices.add(k);
        return choices.isEmpty()?Kind.values()[r.nextInt(Kind.values().length)]:choices.get(r.nextInt(choices.size()));
    }
    static String plant(Random r){return PLANTS.get(r.nextInt(PLANTS.size()));}
    static Item bone(Kind k,Random r){
        String[] parts=BONES[k.ordinal()];
        return item(k.id+"_"+parts[r.nextInt(parts.length)]);
    }
    static void skeleton(Dino d){
        for(String part:BONES[d.k.ordinal()])if(d.func_70681_au().nextInt(10)!=0){
            ItemStack stack=new ItemStack(item(d.k.id+"_"+part+"_fresh"));
            stack.func_196082_o().func_74768_a("DNAQuality",d.life.quality);
            stack.func_196082_o().func_74778_a("Genetics",d.genes);
            d.func_199701_a_(stack);
        }
    }
    static Item process(Item it,int step,Random r){
        String n=id(it);if(n.isEmpty())return null;
        if(step==8){
            if(n.equals("encased_fossil"))return item(choose(-1,r).id+"_skull");
            for(int i=0;i<3;i++)if(n.equals("encased_"+Prehistory.NEST[i])||n.equals(Prehistory.NEST[i]))return item(EGGS[i]);
            if(n.equals("plant_fossil_block"))return item(r.nextDouble()<.7?"plant_fossil":"twig_fossil");
            if(n.startsWith("encased_fossil_"))return bone(choose(n.charAt(n.length()-1)-'0',r),r);
            for(Kind k:Kind.values())if(n.equals("encased_"+k.id))return bone(k,r);
        }
        if(step==0){
            if(BONE.containsKey(n))return item(BONE.get(n).id+"_tissue");
            if(n.equals("plant_fossil"))return item(plant(r)+PARTS[0]);
            if(n.equals("twig_fossil"))return item((r.nextBoolean()?"ginkgo":"calamites")+"_sapling"+PARTS[0]);
            if(n.endsWith("_log_petrified"))return item(n.replace("_log_petrified","_sapling")+PARTS[0]);
            if(n.startsWith("fossilized_egg_"))return item(choose(-1,r).id+"_tissue");
        }
        if(step==1){
            if(n.equals("amber"))return item(choose(-1,r).id+"_genome");
            if(n.equals("amber_aphid"))return item(plant(r)+PARTS[1]);
            for(Kind k:Kind.values())if(n.equals(k.id+"_meat"))return item(k.id+"_genome");
        }
        if(step==2){
            if(TISSUE.containsKey(n))return item(TISSUE.get(n)+PARTS[1]);
            for(Kind k:Kind.values())if(n.equals(k.id+"_tissue"))return item(k.id+"_genome");
        }
        if(step==3&&DISK.containsKey(n))return item(DISK.get(n)+PARTS[2]);
        if(step==4&&DNA.containsKey(n))return item(DNA.get(n)+PARTS[3]);
        if(step==7&&DISK.containsKey(n))return it;
        for(Kind k:Kind.values()){
            if(step==7&&n.equals(k.id+"_genome"))return it;
            // 保留本地 0.6 版的软组织提取和试管测序入口。
            if(step>=1&&step<=6&&n.equals(k.id+STAGES[step]))return item(k.id+STAGES[step+1]);
        }
        return null;
    }
    static boolean extract(String key){return key.equals("amber")||key.equals("amber_aphid")||key.endsWith("_meat");}
    static Item[] cost(int k,Item raw){
        String n=id(raw);
        if(k==2||k==1&&extract(n))return new Item[]{item("storage_disc")};
        if(k==3)return new Item[]{item("empty_test_tube"),item("dna_base_material")};
        if(k==4)return new Item[]{item(DNA.containsKey(n)?"plant_cells_petri_dish":"petri_dish"),item("empty_syringe")};
        if(k==5)return new Item[]{Items.field_151110_aK};
        if(k==6)return new Item[]{item("peat_moss")};
        if(k==7)return new Item[]{raw};
        return new Item[0];
    }
    static boolean supply(int k,Item it){
        if(k==7)return process(it,7,new Random(0))!=null;
        if(k==8)return it==Items.field_151131_as;
        if(k==1)return it==item("storage_disc");
        if(k==4&&it==item("plant_cells_petri_dish"))return true;
        for(Item wanted:cost(k,Items.field_190931_a))if(it==wanted)return true;
        return false;
    }
    static ItemStack refuse(Random r){return new ItemStack(r.nextBoolean()?Items.field_196106_bc:Items.field_151145_ak);}
    static ItemStack finish(ItemStack in,ItemStack other,int step,Random r,int temperature){
        String key=id(in.func_77973_b());
        Item it=process(in.func_77973_b(),step,r);
        if(it==null)return in.func_77946_l();
        ItemStack result=new ItemStack(it);
        if(step==8){
            if(key.equals("encased_fossil"))result.func_190920_e(2);
            if(key.contains("nest_fossil")){
                if(!r.nextBoolean())return refuse(r);
                result.func_190920_e(1+r.nextInt(7));
            }
            return result;
        }
        if(step==0&&!key.endsWith("_fresh")&&Behaviour.YIELD.get()){
            int range=key.startsWith("fossilized_egg_")?3:key.equals("plant_fossil")||key.equals("twig_fossil")?4:6;
            int draw=r.nextInt(range);
            if(draw!=range-1)return new ItemStack(draw<range/2?Items.field_196106_bc:Items.field_151145_ak);
        }
        CompoundNBT tag=in.func_77978_p(),out=result.func_196082_o();
        boolean exact=tag!=null&&tag.func_74764_b("DNAQuality");
        String name=id(it);
        if(!TISSUE.containsKey(name)&&!DISK.containsKey(name)&&!DNA.containsKey(name)&&!name.endsWith("_callus"))out.func_74778_a("Genetics",Park.read(tag,r));
        if(step==7)Genetics.mark(result,Math.min(100,Genetics.quality(in)+Genetics.quality(other)));
        else if(step==2||step==1&&extract(key))Genetics.mark(result,exact?Genetics.quality(in):(r.nextInt(20)+1)*5);
        else if(step>=3||exact)out.func_74768_a("DNAQuality",Genetics.quality(in));
        if(name.endsWith("_genome"))out.func_74778_a("StorageId",DISK.containsKey(name)?"PlantDNA":"DinoDNA");
        if(step==6)out.func_74757_a("Gender",temperature>50);
        return result;
    }
    static class Syringe extends Item {
        Syringe(){super(props());}
        @Override public ActionResultType func_195939_a(ItemUseContext c){
            World w=c.func_195991_k();BlockPos pos=c.func_195995_a();PlayerEntity p=c.func_195999_j();
            if(!(w.func_180495_p(pos).func_177230_c() instanceof BushBlock)||p==null)return ActionResultType.PASS;
            if(!w.field_72995_K){
                ItemStack stack=c.func_195996_i();
                if(!p.field_71075_bZ.field_75098_d)stack.func_190918_g(1);
                Genetics.give(p,new ItemStack(item("plant_cells")));
            }
            return ActionResultType.SUCCESS;
        }
    }
    static class Callus extends Item {
        final String plant;
        Callus(String id){super(props(Catalog.PLANTS));plant=id;}
        @Override public ActionResultType func_195939_a(ItemUseContext c){
            World w=c.func_195991_k();BlockPos pos=c.func_195995_a(),p=pos.func_177984_a();
            PlayerEntity owner=c.func_195999_j();ItemStack stack=c.func_195996_i();
            if(c.func_196000_l()!=Direction.UP||w.func_180495_p(pos).func_177230_c()!=Blocks.field_150458_ak||!w.func_175623_d(p)||p.func_177956_o()>254)return ActionResultType.PASS;
            if(owner!=null&&!owner.func_175151_a(p,Direction.UP,stack))return ActionResultType.FAIL;
            Block b=blocks.get(plant).get();
            if(b instanceof DoublePlantBlock&&!w.func_175623_d(p.func_177984_a()))return ActionResultType.FAIL;
            if(!w.field_72995_K){
                BlockState soil=w.func_180495_p(pos);
                if(!(b instanceof CropsBlock))w.func_175656_a(pos,Blocks.field_150346_d.func_176223_P());
                if(!w.func_175656_a(p,b.func_176223_P())){w.func_175656_a(pos,soil);return ActionResultType.FAIL;}
                if(b instanceof DoublePlantBlock)w.func_175656_a(p.func_177984_a(),b.func_176223_P().func_206870_a(DoublePlantBlock.field_176492_b,net.minecraft.state.properties.DoubleBlockHalf.UPPER));
                if(owner==null||!owner.field_71075_bZ.field_75098_d)stack.func_190918_g(1);
            }
            return ActionResultType.SUCCESS;
        }
    }
}


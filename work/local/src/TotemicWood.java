package local.heritage;
import static local.heritage.Totemic.*;
import java.util.Random;
import net.minecraft.block.*;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.EquipmentSlotType;
import net.minecraft.item.*;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.potion.Effects;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.math.shapes.*;
import net.minecraft.world.*;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.fml.RegistryObject;

final class TotemicWood {
    static RegistryObject<Block> register(String id, java.util.function.Supplier<Block> fn) {
        RegistryObject<Block> b=B.register(id,fn);
        I.register(id,()->new BlockItem(b.get(),props()));
        return b;
    }
    static final RegistryObject<Block> LOG=register("cedar_log",()->new RotatedPillarBlock(AbstractBlock.Properties.func_200950_a(Blocks.field_196617_K)));
    static final RegistryObject<Block> STRIPPED=register("stripped_cedar_log",()->new RotatedPillarBlock(AbstractBlock.Properties.func_200950_a(Blocks.field_196617_K)));
    static final RegistryObject<Block> PLANKS=register("cedar_planks",()->new Block(AbstractBlock.Properties.func_200950_a(Blocks.field_196662_n)));
    static final RegistryObject<Block> LEAVES=register("cedar_leaves",()->new LeavesBlock(AbstractBlock.Properties.func_200950_a(Blocks.field_196642_W)));
    static final RegistryObject<Block> SAPLING=register("cedar_sapling",Cedar::new);
    static final RegistryObject<Block> TORCH=register("totem_torch",Torch::new);
    static final RegistryObject<Item> STAFF=I.register("totemic_staff",Staff::new);
    static final RegistryObject<Item> DRESS=I.register("jingle_dress",Dress::new);
    static final RegistryObject<Item> STRIPPER=I.register("bark_stripper",Stripper::new);
    static final RegistryObject<Item> BELLS=I.register("iron_bells",()->new Item(props()));
    static final RegistryObject<Item> NUGGET=I.register("iron_nugget",()->new Item(props()));
    static void init() {}
    static int wood(Block block){
        if(block==LOG.get()||block==STRIPPED.get())return 6;
        if(block==Blocks.field_196618_L)return 1;
        if(block==Blocks.field_196619_M)return 2;
        if(block==Blocks.field_196620_N)return 3;
        if(block==Blocks.field_196621_O)return 4;
        if(block==Blocks.field_196623_P)return 5;
        return 0;
    }
    static final class Cedar extends SaplingBlock {
        Cedar(){super(null,AbstractBlock.Properties.func_200950_a(Blocks.field_196674_t));}
        @Override public void func_226942_a_(ServerWorld w,BlockPos pos,BlockState st,Random rand){
            if(!w.isAreaLoaded(pos,3))return;
            if(st.func_177229_b(field_176479_b)==0){
                w.func_180501_a(pos,st.func_206870_a(field_176479_b,1),4);return;
            }
            grow(w,pos,rand);
        }
        static boolean grow(ServerWorld w,BlockPos pos,Random rand){
            int h=7+rand.nextInt(3);
            if(pos.func_177956_o()<1||pos.func_177956_o()+h+1>=256||!w.isAreaLoaded(pos,3))return false;
            BlockPos ground=pos.func_177977_b();
            BlockState soil=w.func_180495_p(ground);
            if(!soil.canSustainPlant(w,ground,Direction.UP,(Cedar)SAPLING.get()))return false;
            for(int y=1;y<=h+1;y++){
                int radius=y>=h-1?1:2;
                for(int x=-radius;x<=radius;x++)for(int z=-radius;z<=radius;z++){
                    BlockPos at=pos.func_177982_a(x,y,z);
                    BlockState b=w.func_180495_p(at);
                    if(!b.isAir(w,at)&&!b.func_235714_a_(BlockTags.field_206952_E)&&!b.func_185904_a().func_76222_j())return false;
                }
            }
            if(soil.func_177230_c()==Blocks.field_196658_i)w.func_175656_a(ground,Blocks.field_150346_d.func_176223_P());
            for(int y=0;y<h;y++)w.func_180501_a(pos.func_177981_b(y),LOG.get().func_176223_P(),3);
            // 旧生成器的八层树冠。直接计算到主干的最短距离，避免新叶先枯萎。
            for(int y=h-7;y<=h;y++){
                int radius=1+(h-y)/3;
                for(int x=-radius;x<=radius;x++)for(int z=-radius;z<=radius;z++){
                    if(Math.abs(x)==radius&&Math.abs(z)==radius&&(y==h||rand.nextBoolean()))continue;
                    BlockPos at=pos.func_177982_a(x,y,z);
                    BlockState b=w.func_180495_p(at);
                    if(!b.isAir(w,at)&&!b.func_235714_a_(BlockTags.field_206952_E))continue;
                    int dist=Math.abs(x)+Math.abs(z)+(y==h?1:0);
                    w.func_180501_a(at,LEAVES.get().func_176223_P().func_206870_a(LeavesBlock.field_208494_a,Math.max(1,dist)),3);
                }
            }
            return true;
        }
    }
    static final class Stripper extends Item {
        Stripper(){super(props().func_200915_b(126));}
        @Override public ActionResultType func_195939_a(ItemUseContext c){
            World w=c.func_195991_k();BlockPos p=c.func_195995_a();PlayerEntity player=c.func_195999_j();
            BlockState st=w.func_180495_p(p);
            if(player==null||player.func_225608_bj_()||st.func_177230_c()!=LOG.get())return ActionResultType.PASS;
            if(!w.field_72995_K){
                ItemStack stack=c.func_195996_i();CompoundNBT tag=stack.func_196082_o();
                int n=tag.func_74762_e("time")+1;tag.func_74768_a("time",n>=5?0:n);
                w.func_184133_a(null,p,SoundEvents.field_203255_y,SoundCategory.BLOCKS,.7f,.7f+n*.1f);
                if(n>=5){
                    w.func_175656_a(p,STRIPPED.get().func_176223_P().func_206870_a(RotatedPillarBlock.field_176298_M,st.func_177229_b(RotatedPillarBlock.field_176298_M)));
                    stack.func_222118_a(1,player,e->e.func_213334_d(c.func_221531_n()));
                }
                tip(player,"红柏剥皮  "+n+"/5");
            }
            return ActionResultType.SUCCESS;
        }
    }
    static final class Staff extends Item {
        Staff(){super(props().func_200917_a(1).func_208103_a(Rarity.UNCOMMON));}
        @Override public ActionResultType func_195939_a(ItemUseContext c){
            BlockPos p=c.func_195995_a();World w=c.func_195991_k();PlayerEntity player=c.func_195999_j();
            int i=piece(w,p);
            if(player==null||i<0||i>7)return ActionResultType.PASS;
            if(!w.field_72995_K){
                if(i>0)tip(player,"图腾效果 · "+modes[i]);
                else if(w.func_175625_s(p) instanceof TotemicMusic)tip(player,((TotemicMusic)w.func_175625_s(p)).status());
            }
            return ActionResultType.SUCCESS;
        }
    }
    static final class Torch extends Block {
        Torch(){super(AbstractBlock.Properties.func_200945_a(Material.field_151575_d).func_200948_a(.05f,.05f).func_226896_b_().func_235838_a_(s->15));}
        @Override public VoxelShape func_220053_a(BlockState s,IBlockReader w,BlockPos p,ISelectionContext c){return Block.func_208617_a(5,0,5,11,20.8,11);}
        @Override public void func_180655_c(BlockState st,World w,BlockPos p,Random r){
            for(int i=0;i<18;i++)w.func_195594_a(i<2?ParticleTypes.field_197631_x:ParticleTypes.field_197601_L,p.func_177958_n()+.5,p.func_177956_o()+1.1,p.func_177952_p()+.5,0,0,0);
        }
    }
    static final class Dress extends ArmorItem {
        Dress(){super(new IArmorMaterial(){
            public int func_200896_a(EquipmentSlotType slot){return 126*15;}
            public int func_200902_b(EquipmentSlotType slot){return 1;}
            public int func_200900_a(){return 15;}
            public SoundEvent func_200899_b(){return SoundEvents.field_187728_s;}
            public Ingredient func_200898_c(){return Ingredient.func_199804_a(HIDE.get());}
            public String func_200897_d(){return "totemic:jingle_dress";}
            public float func_200901_e(){return 0;}
            public float func_230304_f_(){return 0;}
        },EquipmentSlotType.LEGS,props().func_208103_a(Rarity.UNCOMMON));}
        @Override public void onArmorTick(ItemStack stack,World world,PlayerEntity p){
            if(world.field_72995_K||world.func_82737_E()%20!=0)return;
            CompoundNBT n=stack.func_196082_o();double x=p.func_226277_ct_(),z=p.func_226281_cx_();
            boolean moved=n.func_74764_b("lastX")&&(Math.abs(x-n.func_74769_h("lastX"))+Math.abs(z-n.func_74769_h("lastZ"))>.01||p.func_213322_ci().func_189985_c()>0.01);
            n.func_74780_a("lastX",x);n.func_74780_a("lastZ",z);
            if(moved){
                int t=n.func_74762_e("time")+1;
                if(t>=(p.func_70644_a(Effects.field_76424_c)?2:3)){
                    play((ServerWorld)world,p,p.func_233580_cy_(),4,6);t=0;
                }
                n.func_74768_a("time",t);
            }
        }
    }
}

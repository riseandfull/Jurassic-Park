package local.jurassic;
import net.minecraft.block.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.state.*;
import net.minecraft.tileentity.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.math.shapes.*;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.world.*;
import net.minecraftforge.fml.RegistryObject;
import static local.jurassic.Jurassic.*;

// 旧方块实体的物种、性别与朝向用方块状态保存。手办渲染共享对应物种的静止姿态。
final class Figures {
    static final IntegerProperty SPECIES=IntegerProperty.func_177719_a("species",0,6);
    static final BooleanProperty FEMALE=BooleanProperty.func_177716_a("female");
    static final RegistryObject<Block> BASE=BLOCKS.register("action_figure_block",Base::new);
    static final RegistryObject<TileEntityType<Statue>> TILE=Lab.TILES.register("action_figure",()->TileEntityType.Builder.<Statue>func_223042_a(Statue::new,BASE.get()).func_206865_a(null));
    static void init(){
        blocks.put("action_figure_block",BASE);
        for(Kind k:Kind.values())add("action_figure_"+k.id,()->new Figure(k));
    }
    public static final class Statue extends TileEntity {Statue(){super(TILE.get());}}
    static final class Figure extends BlockItem {
        final Kind dinosaur;
        Figure(Kind k){super(BASE.get(),props(Catalog.DECORATIONS));dinosaur=k;}
        // 七个手办共用同一基座，按默认 BlockItem 逻辑会全部显示成最后登记的物种。
        @Override public void func_150895_a(ItemGroup tab,NonNullList<ItemStack> out){
            if(func_194125_a(tab))out.add(new ItemStack(this));
        }
        @Override public String func_77658_a(){return "item.jurassicraft.action_figure_"+dinosaur.id;}
        @Override public ActionResult<ItemStack> func_77659_a(World w,PlayerEntity p,Hand h){
            ItemStack s=p.func_184586_b(h);
            if(!w.field_72995_K){
                net.minecraft.nbt.CompoundNBT n=s.func_190925_c("jurassicraft");
                int mode=(n.func_74762_e("GenderMode")+1)%3;n.func_74768_a("GenderMode",mode);
                p.func_146105_b(new StringTextComponent("手办外观 · "+new String[]{"随机","雄性","雌性"}[mode]),true);
            }
            return ActionResult.func_226248_a_(s);
        }
    }
    static final class Base extends HorizontalBlock {
        Base(){super(AbstractBlock.Properties.func_200950_a(Blocks.field_196662_n).func_226896_b_().func_200946_b());}
        @Override protected void func_206840_a(StateContainer.Builder<Block,BlockState> b){b.func_206894_a(field_185512_D,FEMALE,SPECIES);}
        @Override public BlockState func_196258_a(BlockItemUseContext c){
            ItemStack s=c.func_195996_i();
            if(!(s.func_77973_b() instanceof Figure))return null;
            int mode=s.func_190925_c("jurassicraft").func_74762_e("GenderMode");
            return func_176223_P().func_206870_a(field_185512_D,c.func_195992_f().func_176734_d())
                .func_206870_a(FEMALE,mode==0?c.func_195991_k().field_73012_v.nextBoolean():mode==2)
                .func_206870_a(SPECIES,((Figure)s.func_77973_b()).dinosaur.ordinal());
        }
        @Override public ItemStack func_185473_a(IBlockReader w,BlockPos p,BlockState state){
            return new ItemStack(item("action_figure_"+Kind.values()[state.func_177229_b(SPECIES)].id));
        }
        @Override public boolean func_196260_a(BlockState s,IWorldReader w,BlockPos p){return Block.func_220064_c(w,p.func_177977_b());}
        @Override public BlockState func_196271_a(BlockState s,Direction dir,BlockState adj,IWorld w,BlockPos p,BlockPos other){
            return dir==Direction.DOWN&&!func_196260_a(s,w,p)?Blocks.field_150350_a.func_176223_P():super.func_196271_a(s,dir,adj,w,p,other);
        }
        @Override public VoxelShape func_220053_a(BlockState s,IBlockReader w,BlockPos p,ISelectionContext c){
            Kind k=Kind.values()[s.func_177229_b(SPECIES)];
            double half=Math.min(8,2.5+k.w);return Block.func_208617_a(8-half,0,8-half,8+half,Math.min(16,4+2*k.h),8+half);
        }
        @Override public boolean hasTileEntity(BlockState s){return true;}
        @Override public TileEntity createTileEntity(BlockState s,IBlockReader w){return new Statue();}
        @Override public BlockRenderType func_149645_b(BlockState s){return BlockRenderType.ENTITYBLOCK_ANIMATED;}
    }
    static final class Render extends net.minecraft.client.renderer.tileentity.TileEntityRenderer<Statue>{
        final java.util.Map<Kind,Client.Body> bodies=new java.util.EnumMap<>(Kind.class);
        Render(net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher dispatcher){super(dispatcher);}
        @Override public void func_225616_a_(Statue t,float partial,com.mojang.blaze3d.matrix.MatrixStack m,net.minecraft.client.renderer.IRenderTypeBuffer buf,int light,int overlay){
            BlockState s=t.func_195044_w();if(!(s.func_177230_c() instanceof Base))return;
            Kind k=Kind.values()[s.func_177229_b(SPECIES)];
            Client.Body body=bodies.computeIfAbsent(k,key->{Client.Body b=new Client.Body(key);b.func_225597_a_(null,0,0,0,0,0);return b;});
            String sex=s.func_177229_b(FEMALE)?"female":"male";
            float scale=Math.min(.28f,.2f*k.scale);
            m.func_227860_a_();m.func_227861_a_(.5,1.5*scale,.5);
            m.func_227863_a_(net.minecraft.util.math.vector.Vector3f.field_229181_d_.func_229187_a_(180-s.func_177229_b(HorizontalBlock.field_185512_D).func_176736_b()*90f));
            m.func_227862_a_(scale,-scale,scale);
            body.func_225598_a_(m,buf.getBuffer(net.minecraft.client.renderer.RenderType.func_228644_e_(new ResourceLocation(ID,"textures/entity/"+k.id+"_"+sex+"_adult.png"))),light,overlay,1,1,1,1);
            m.func_227865_b_();
        }
    }
}


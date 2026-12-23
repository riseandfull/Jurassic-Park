package jurassic.forest;

import java.util.*;
import net.minecraft.block.*;
import net.minecraft.block.material.Material;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.container.*;
import net.minecraft.item.*;
import net.minecraft.state.*;
import net.minecraft.tileentity.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.math.shapes.*;
import net.minecraft.util.text.*;
import net.minecraft.world.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.extensions.IForgeContainerType;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.minecraftforge.fml.network.NetworkHooks;
import net.minecraftforge.registries.*;
import static jurassic.forest.Forest.*;

final class Greenhouse {
    enum Kind {
        PLAIN("砖墙及玻璃构成完整外壳，最小 5×5×5。右键查看温室。"),
        GLASS("白天缓慢升温。可在温室界面设置玻璃颜色。"),
        HATCH_INPUT("从外侧接入内侧紧邻的容器、储罐或能源设备。"),
        HATCH_OUTPUT("让室内设备访问外侧紧邻的容器、储罐或能源设备。"),
        GEARBOX("接入 FE 能源，最高输入 2,000 FE，容量 100,000 FE。"),
        VALVE("接入清水或用水桶加水，温室最多储水 10,000 mB。"),
        FAN("消耗 50 FE，连续降低温度 5 刻。"),
        HEATER("消耗 50 FE，连续提高温度 5 刻。"),
        DRYER("消耗 50 FE，连续降低湿度 5 刻。"),
        CONTROL("通入红石信号可暂停温室的主动调节。"),
        SPRINKLER("挂在内侧屋顶下或嵌入外壳。消耗 2 mB 清水，增湿 4 刻。"),
        DOOR("温室门可用手或红石打开。开门会稍微降温并降低湿度。"),
        BUTTERFLY_HATCH("每座温室限装一个，收集蝴蝶破茧后的掉落物。");
        final String tip;
        Kind(String tip){this.tip=tip;}
        boolean regulates(){return this==FAN||this==HEATER||this==DRYER||this==SPRINKLER;}
        boolean relay(){return this==HATCH_INPUT||this==HATCH_OUTPUT;}
        boolean glass(){return this==GLASS||this==DOOR||this==SPRINKLER;}
        String code(){return "greenhouse_"+name().toLowerCase(Locale.ROOT);}
    }
    static final DeferredRegister<Block> BLOCKS=DeferredRegister.create(ForgeRegistries.BLOCKS,ID);
    static final DeferredRegister<TileEntityType<?>> TILES=DeferredRegister.create(ForgeRegistries.TILE_ENTITIES,ID);
    static final Map<Kind,RegistryObject<Block>> PARTS=new EnumMap<>(Kind.class);
    static final RegistryObject<TileEntityType<GreenTile>> TILE=TILES.register("greenhouse",()->TileEntityType.Builder
        .<GreenTile>func_223042_a(GreenTile::new,PARTS.entrySet().stream().filter(e->e.getKey()!=Kind.SPRINKLER)
            .map(e->e.getValue().get()).toArray(Block[]::new)).func_206865_a(null));
    static final RegistryObject<TileEntityType<GreenTile.Sprinkler>> SPRAY=TILES.register("greenhouse_sprinkler",()->TileEntityType.Builder
        .<GreenTile.Sprinkler>func_223042_a(GreenTile.Sprinkler::new,PARTS.get(Kind.SPRINKLER).get()).func_206865_a(null));
    static final RegistryObject<ContainerType<GreenMenu>> SCREEN=MENUS.register("greenhouse",()->IForgeContainerType.create(
        (id,inv,b)->new GreenMenu(id,inv,b.func_179259_c(),b.readBoolean())));
    static final BooleanProperty ACTIVE=BooleanProperty.func_177716_a("active");
    static void register(IEventBus bus){
        for(Kind k:Kind.values()){
            RegistryObject<Block> block=BLOCKS.register(k.code(),()->k==Kind.DOOR?new Gate():new Panel(k));
            PARTS.put(k,block);
            ITEMS.register(k.code(),()->new BlockItem(block.get(),new Item.Properties().func_200916_a(GROUP)){
                @Override public void func_77624_a(ItemStack stack,World w,List<ITextComponent> t,ITooltipFlag f){
                    t.add(new StringTextComponent(k.tip));
                }
            });
        }
        ITEMS.register("camouflaged_paneling",()->new Item(new Item.Properties().func_200916_a(GROUP)));
        BLOCKS.register(bus);TILES.register(bus);
        bus.addListener(Greenhouse::load);
        MinecraftForge.EVENT_BUS.register(new GreenNetwork());
    }
    static void load(FMLLoadCompleteEvent e){e.enqueueWork(GreenClimate::install);}
    static GreenTile tile(World w,BlockPos pos){
        if(w==null||pos==null||!w.func_175667_e(pos))return null;
        TileEntity t=w.func_175625_s(pos);
        return t instanceof GreenTile?(GreenTile)t:null;
    }
    static Kind kind(Block b){return b instanceof Gate?Kind.DOOR:b instanceof Panel?((Panel)b).kind:null;}
    static void label(World w,BlockPos pos,LivingEntity actor){
        if(w.field_72995_K||!(actor instanceof PlayerEntity))return;
        GreenTile t=tile(w,pos);
        if(t==null)return;
        t.builder=actor.func_110124_au();
        t.func_70296_d();
        GreenNetwork.grid(w).dirty=true;
    }
    static boolean mayAlter(World w,BlockPos pos,PlayerEntity player){
        if(w.field_72995_K)return true;
        GreenNetwork.Room room=GreenNetwork.room(w,pos);
        return room==null||room.edit(player);
    }
    static void unload(World w,BlockPos pos,BlockState old,BlockState next){
        if(!w.field_72995_K&&old.func_177230_c()!=next.func_177230_c()){
            GreenTile t=tile(w,pos);
            if(t!=null)t.breakPart();
        }
    }
    static final class Gate extends DoorBlock {
        Gate(){super(AbstractBlock.Properties.func_200945_a(Material.field_151575_d).func_200948_a(2,4).func_226896_b_());}
        @Override public boolean hasTileEntity(BlockState s){return true;}
        @Override public TileEntity createTileEntity(BlockState s,IBlockReader w){return new GreenTile();}
        @Override public void func_180633_a(World w,BlockPos pos,BlockState s,LivingEntity actor,ItemStack item){
            super.func_180633_a(w,pos,s,actor,item);
            label(w,pos,actor);label(w,pos.func_177984_a(),actor);
        }
        @Override public boolean removedByPlayer(BlockState s,World w,BlockPos pos,PlayerEntity p,boolean harvest,net.minecraft.fluid.FluidState f){
            return mayAlter(w,pos,p)&&super.removedByPlayer(s,w,pos,p,harvest,f);
        }
        @Override public ActionResultType func_225533_a_(BlockState s,World w,BlockPos pos,PlayerEntity p,Hand hand,BlockRayTraceResult hit){
            return mayAlter(w,pos,p)?super.func_225533_a_(s,w,pos,p,hand,hit):ActionResultType.FAIL;
        }
        @Override public void func_220082_b(BlockState s,World w,BlockPos pos,BlockState old,boolean moving){
            super.func_220082_b(s,w,pos,old,moving);GreenNetwork.add(w,pos,Kind.DOOR);
        }
        @Override public void func_196243_a(BlockState s,World w,BlockPos pos,BlockState next,boolean move){
            unload(w,pos,s,next);super.func_196243_a(s,w,pos,next,move);
        }
    }
    static final class Panel extends Block {
        final Kind kind;
        Panel(Kind k){
            super(properties(k));kind=k;
            func_180632_j(func_176223_P().func_206870_a(ACTIVE,false));
        }
        static AbstractBlock.Properties properties(Kind k){
            AbstractBlock.Properties p=AbstractBlock.Properties.func_200945_a(k.glass()?Material.field_151592_s:Material.field_151576_e)
                .func_200948_a(1.5f,5f);
            return k.glass()?p.func_226896_b_():p;
        }
        @Override protected void func_206840_a(StateContainer.Builder<Block,BlockState> b){b.func_206894_a(ACTIVE);}
        @Override public void func_180633_a(World w,BlockPos pos,BlockState s,LivingEntity actor,ItemStack item){
            super.func_180633_a(w,pos,s,actor,item);label(w,pos,actor);
        }
        @Override public boolean canConnectRedstone(BlockState s,IBlockReader w,BlockPos pos,Direction side){
            return kind==Kind.CONTROL;
        }
        @Override public boolean func_200122_a(BlockState s,BlockState next,Direction side){
            return kind==Kind.GLASS&&next.func_177230_c()==this||super.func_200122_a(s,next,side);
        }
        @Override public boolean removedByPlayer(BlockState s,World w,BlockPos pos,PlayerEntity p,boolean harvest,net.minecraft.fluid.FluidState f){
            return mayAlter(w,pos,p)&&super.removedByPlayer(s,w,pos,p,harvest,f);
        }
        @Override public boolean hasTileEntity(BlockState s){return true;}
        @Override public TileEntity createTileEntity(BlockState s,IBlockReader w){
            return kind==Kind.SPRINKLER?new GreenTile.Sprinkler():new GreenTile();
        }
        @Override public void func_220082_b(BlockState s,World w,BlockPos pos,BlockState old,boolean moving){
            super.func_220082_b(s,w,pos,old,moving);GreenNetwork.add(w,pos,kind);
        }
        @Override public VoxelShape func_220053_a(BlockState s,IBlockReader w,BlockPos pos,ISelectionContext c){
            return kind==Kind.SPRINKLER?Block.func_208617_a(4,2,4,12,16,12):super.func_220053_a(s,w,pos,c);
        }
        @Override public void func_196243_a(BlockState s,World w,BlockPos pos,BlockState next,boolean move){
            unload(w,pos,s,next);super.func_196243_a(s,w,pos,next,move);
        }
        @Override public ActionResultType func_225533_a_(BlockState s,World w,BlockPos pos,PlayerEntity p,Hand hand,BlockRayTraceResult hit){
            // 玩家需要在现有墙面连续放置部件。不可拦截手持方块时的放置事件。
            if(p.func_226563_dT_()||p.func_184586_b(hand).func_77973_b() instanceof BlockItem)return ActionResultType.PASS;
            if(w.field_72995_K)return ActionResultType.SUCCESS;
            if(!(p instanceof ServerPlayerEntity)||p.func_175149_v()||!w.func_175660_a(p,pos))return ActionResultType.FAIL;
            GreenTile t=tile(w,pos);
            GreenNetwork.Room room=GreenNetwork.room(w,pos);
            if(t==null||room==null){
                if(!p.func_184586_b(hand).func_190926_b())return ActionResultType.PASS;
                p.func_146105_b(new StringTextComponent(GreenNetwork.reason(w,pos)),true);
                return ActionResultType.CONSUME;
            }
            if(!room.view(p)){
                p.func_146105_b(new StringTextComponent("此温室已设为私有。"),true);return ActionResultType.FAIL;
            }
            if(kind==Kind.VALVE&&room.edit(p)&&t.interactTank(p,hand))return ActionResultType.CONSUME;
            boolean hatch=kind==Kind.BUTTERFLY_HATCH;
            NetworkHooks.openGui((ServerPlayerEntity)p,new SimpleNamedContainerProvider(
                (id,inv,user)->new GreenMenu(id,inv,pos,hatch),new StringTextComponent(hatch?"温室蝴蝶收集口":"温室")),
                b->{b.func_179255_a(pos);b.writeBoolean(hatch);});
            return ActionResultType.CONSUME;
        }
    }
}

package jurassic.ports;

import java.util.*;
import de.maxhenkel.gravestone.tileentity.GraveStoneTileEntity;
import de.maxhenkel.gravestone.corelib.death.Death;
import net.minecraft.block.*;
import net.minecraft.block.material.Material;
import net.minecraft.entity.*;
import net.minecraft.entity.monster.ZombieEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.EquipmentSlotType;
import net.minecraft.item.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.tileentity.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.math.shapes.*;
import net.minecraft.util.text.*;
import net.minecraft.world.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.*;

// 死亡物品由 GraveStone Mod 保管，守墓者只记录墓碑位置、死亡事件和玩家标识。
@Mod("graves")
@Mod.EventBusSubscriber(modid="graves")
public final class Graves {
    static final DeferredRegister<Block> BLOCKS=DeferredRegister.create(ForgeRegistries.BLOCKS,"graves");
    static final DeferredRegister<Item> ITEMS=DeferredRegister.create(ForgeRegistries.ITEMS,"graves");
    static final DeferredRegister<TileEntityType<?>> TILES=DeferredRegister.create(ForgeRegistries.TILE_ENTITIES,"graves");
    static final DeferredRegister<SoundEvent> SOUNDS=DeferredRegister.create(ForgeRegistries.SOUND_EVENTS,"graves");
    static final RegistryObject<Block> GRAVE=BLOCKS.register("grave",Stone::new);
    static final RegistryObject<TileEntityType<Inscription>> TILE=TILES.register("grave",()->TileEntityType.Builder.func_223042_a(Inscription::new,GRAVE.get()).func_206865_a(null));
    static final Map<String,RegistryObject<SoundEvent>> CLIPS=new HashMap<>();
    static final DeferredRegister<EntityType<?>> ENTITIES=DeferredRegister.create(ForgeRegistries.ENTITIES,"graves");
    public Graves(){
        GravesSettings.init();ENTITIES.register(FMLJavaModLoadingContext.get().getModEventBus());
        FMLJavaModLoadingContext.get().getModEventBus().addListener(Graves::attributes);
        ITEMS.register("grave",()->new BlockItem(GRAVE.get(),new Item.Properties().func_200916_a(ItemGroup.field_78031_c)));
        for(String sound:Arrays.asList("spawn","idle","attack","death")){
            String id="playerzombie."+sound;
            CLIPS.put(sound,SOUNDS.register(id,()->new SoundEvent(new ResourceLocation("graves",id))));
        }
        BLOCKS.register(FMLJavaModLoadingContext.get().getModEventBus());
        ITEMS.register(FMLJavaModLoadingContext.get().getModEventBus());
        TILES.register(FMLJavaModLoadingContext.get().getModEventBus());
        SOUNDS.register(FMLJavaModLoadingContext.get().getModEventBus());
    }
    static final class Stone extends Block {
        Stone(){super(AbstractBlock.Properties.func_200945_a(Material.field_151576_e).func_200948_a(2f,6f).func_226896_b_());}
        @Override public boolean hasTileEntity(BlockState state){return true;}
        @Override public TileEntity createTileEntity(BlockState state,IBlockReader world){return new Inscription();}
        @Override public VoxelShape func_220053_a(BlockState state,IBlockReader w,BlockPos p,ISelectionContext ctx){
            return Block.func_208617_a(1,0,1,15,17,15);
        }
        @Override public void func_180633_a(World w,BlockPos pos,BlockState state,LivingEntity placer,ItemStack stack){
            super.func_180633_a(w,pos,state,placer,stack);
            TileEntity t=w.func_175625_s(pos);
            if(t instanceof Inscription && stack.func_82837_s()){
                ((Inscription)t).title=stack.func_200301_q();
                t.func_70296_d();
            }
        }
        @Override public ActionResultType func_225533_a_(BlockState s,World w,BlockPos pos,PlayerEntity p,Hand hand,BlockRayTraceResult hit){
            TileEntity t=w.func_175625_s(pos);
            if(!w.field_72995_K&&t instanceof Inscription)p.func_146105_b(((Inscription)t).func_200200_C_(),true);
            return ActionResultType.SUCCESS;
        }
    }
    public static final class Inscription extends TileEntity implements INameable {
        ITextComponent title;
        Inscription(){super(TILE.get());}
        @Override public ITextComponent func_200201_e(){return title;}
        @Override public ITextComponent func_200200_C_(){return title==null?new TranslationTextComponent("block.graves.grave"):title;}
        @Override public CompoundNBT func_189515_b(CompoundNBT tag){
            super.func_189515_b(tag);
            if(title!=null)tag.func_74778_a("CustomName",ITextComponent.Serializer.func_150696_a(title));
            return tag;
        }
        @Override public void func_230337_a_(BlockState state,CompoundNBT tag){
            super.func_230337_a_(state,tag);
            title=tag.func_74764_b("CustomName")?ITextComponent.Serializer.func_240643_a_(tag.func_74779_i("CustomName")):null;
        }
    }
    static final String DONE="GravesCleared",GUARD="GravesGuard",MISSING="GravesMissing";
    static final RegistryObject<EntityType<GravesGuard>> SPIRIT=ENTITIES.register("player_zombie",()->
        EntityType.Builder.<GravesGuard>func_220322_a(GravesGuard::new,EntityClassification.MONSTER)
            .func_220321_a(.6f,1.8f).setTrackingRange(8).setUpdateInterval(3).func_206830_a("graves:player_zombie"));
    static void attributes(net.minecraftforge.event.entity.EntityAttributeCreationEvent e){
        e.put(SPIRIT.get(),net.minecraft.entity.monster.MonsterEntity.func_234295_eP_().func_233813_a_());
    }
    static void clear(GraveStoneTileEntity t){
        CompoundNBT n=t.getTileData();n.func_82580_o(GUARD);n.func_82580_o(MISSING);n.func_74757_a(DONE,true);t.func_70296_d();
    }
    static boolean enabled(World w){
        return GravesSettings.ENABLED.get()&&w.func_175659_aa()!=Difficulty.PEACEFUL&&w.func_82736_K().func_223586_b(GameRules.field_223601_d);
    }
    static GravesGuard active(net.minecraft.world.server.ServerWorld w,GraveStoneTileEntity t){
        CompoundNBT n=t.getTileData();if(!n.func_186855_b(GUARD))return null;
        Entity z=w.func_217461_a(n.func_186857_a(GUARD));
        return z instanceof GravesGuard&&z.func_70089_S()&&((GravesGuard)z).matches(t)?(GravesGuard)z:null;
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void dig(BlockEvent.BreakEvent e){
        PlayerEntity player=e.getPlayer();
        if(player==null||!(player.field_70170_p instanceof net.minecraft.world.server.ServerWorld)||player.func_184812_l_()||player.func_175149_v())return;
        if(!new ResourceLocation("gravestone","gravestone").equals(e.getState().func_177230_c().getRegistryName()))return;
        net.minecraft.world.server.ServerWorld w=(net.minecraft.world.server.ServerWorld)player.field_70170_p;
        TileEntity tile=w.func_175625_s(e.getPos());
        if(!(tile instanceof GraveStoneTileEntity)||!de.maxhenkel.gravestone.GraveUtils.canBreakGrave(w,player,e.getPos()))return;
        GraveStoneTileEntity t=(GraveStoneTileEntity)tile;
        Death d=t.getDeath();
        if(d==null||d.getId()==null||d.getId().equals(de.maxhenkel.gravestone.GraveUtils.EMPTY_UUID))return;
        CompoundNBT n=t.getTileData();
        if(n.func_74767_n(DONE))return;
        if(!enabled(w)){clear(t);return;}
        if(n.func_186855_b(GUARD)){
            GravesGuard g=active(w,t);
            if(g!=null){
                n.func_82580_o(MISSING);e.setCanceled(true);g.challenge(player);
                player.func_146105_b(new StringTextComponent("击败守墓者后再取回物品"),true);return;
            }
            // 重载区块时实体会稍后加入。超时则解锁，避免实体被指令移除后墓碑永久封闭。
            long now=w.func_82737_E();
            if(!n.func_74764_b(MISSING)){n.func_74772_a(MISSING,now);t.func_70296_d();}
            if(now>=n.func_74763_f(MISSING)&&now-n.func_74763_f(MISSING)<60){
                e.setCanceled(true);player.func_146105_b(new StringTextComponent("正在确认守墓者的状态"),true);return;
            }
            clear(t);return;
        }
        e.setCanceled(true);
        GravesSettings.Tier level=GravesSettings.tier(w);
        if(w.field_73012_v.nextInt(100)<level.chance.get()){
            GravesGuard guard=SPIRIT.get().func_200721_a(w);
            if(guard!=null){
                guard.bind(t,d,player,level.roll(w.field_73012_v));
                n.func_186854_a(GUARD,guard.func_110124_au());t.func_70296_d();
                if(w.func_217376_c(guard)){
                    guard.func_184185_a(CLIPS.get("spawn").get(),.65f,1f);
                    player.func_146105_b(new StringTextComponent("守墓者已苏醒"),true);return;
                }
            }
        }
        clear(t);
        player.func_146105_b(new StringTextComponent("墓碑已解封，再挖一次取回物品"),true);
    }
    /** 物品只进入原墓的附加物品列表。外部模组仍统一负责备份、保留物品规则和取物。 */
    public static boolean reclaimDeath(de.maxhenkel.gravestone.corelib.death.PlayerDeathEvent e){
        if(e==null||e.getSource()==null||!(e.getSource().func_76346_g() instanceof GravesGuard)||!GravesSettings.MERGE.get())return false;
        GravesGuard g=(GravesGuard)e.getSource().func_76346_g();
        PlayerEntity p=e.getPlayer();
        if(p==null||p.field_70170_p!=g.field_70170_p||de.maxhenkel.gravestone.events.DeathEvents.keepInventory(p))return false;
        GraveStoneTileEntity t=g.bound();
        Death next=e.getDeath();
        if(t==null||next==null||!p.func_110124_au().equals(t.getDeath().getPlayerUUID())||!p.func_110124_au().equals(next.getPlayerUUID()))return false;
        List<ItemStack> incoming=next.getAllItems();
        if(incoming.isEmpty()||t.getDeath().getId().equals(next.getId()))return false;
        t.getDeath().getAdditionalItems().addAll(incoming);
        clear(t);e.removeDrops();e.storeDeath();
        if(de.maxhenkel.gravestone.Main.SERVER_CONFIG.giveObituaries.get())p.field_71071_by.func_70441_a(de.maxhenkel.gravestone.Main.OBITUARY.toStack(t.getDeath()));
        g.retire();return true;
    }
}


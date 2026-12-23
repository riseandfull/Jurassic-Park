package local.survival;

import java.util.*;
import net.minecraft.block.*;
import net.minecraft.entity.*;
import net.minecraft.entity.ai.attributes.*;
import net.minecraft.entity.player.*;
import net.minecraft.item.*;
import net.minecraft.loot.*;
import net.minecraft.loot.conditions.RandomChance;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.potion.*;
import net.minecraft.util.*;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.world.*;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.*;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.registries.*;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.network.*;

@Mod(Survival.ID)
public final class Survival {
    static final String ID="jurassic_survival";
    static final DeferredRegister<Item> ITEMS=DeferredRegister.create(ForgeRegistries.ITEMS,ID);
    static final DeferredRegister<Block> BLOCKS=DeferredRegister.create(ForgeRegistries.BLOCKS,ID);
    static final DeferredRegister<Effect> EFFECTS=DeferredRegister.create(ForgeRegistries.POTIONS,ID);
    static final DeferredRegister<Potion> POTIONS=DeferredRegister.create(ForgeRegistries.POTION_TYPES,ID);
    static final DeferredRegister<EntityType<?>> ENTITIES=DeferredRegister.create(ForgeRegistries.ENTITIES,ID);
    static final UUID START=UUID.fromString("050f240e-868f-4164-a67e-374084daca71");
    static final UUID LIFE=UUID.fromString("b04db09d-ed8a-4b82-b1ef-adb425174925");
    static final RegistryObject<Item> CRYSTAL=ITEMS.register("lifeblood_crystal",Crystal::new);
    static Item.Properties prop(){return new Item.Properties().func_200916_a(ItemGroup.field_78040_i);}
    static void tell(PlayerEntity p,String text){p.func_146105_b(new StringTextComponent(text),true);}
    static final net.minecraftforge.fml.network.simple.SimpleChannel NET=NetworkRegistry.newSimpleChannel(new ResourceLocation(ID,"climate"),()->"2","2"::equals,"2"::equals);
    static final class Reading{
        final int current,target;
        Reading(int current,int target){this.current=current;this.target=target;}
    }
    static volatile int clientTemperature=12,clientTarget=12;
    public Survival(){
        TrailSettings.register();
        IEventBus bus=FMLJavaModLoadingContext.get().getModEventBus(),game=MinecraftForge.EVENT_BUS;
        NET.registerMessage(0,Reading.class,(r,b)->{b.writeByte(r.current);b.writeByte(r.target);},
            b->new Reading(b.readUnsignedByte(),b.readUnsignedByte()),(r,ctx)->{
                NetworkEvent.Context c=ctx.get();c.enqueueWork(()->{clientTemperature=r.current;clientTarget=r.target;});c.setPacketHandled(true);
            },Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        TrailProgress.setup(game);FieldLights.setup();WinterCrops.setup(game);Farmstead.setup(bus,game);WildGardens.setup(bus,game);OldDrinks.setup(game);WinterAnimals.setup(game);TrailItems.setup(bus);Shelter.setup();Frost.setup(bus,game);RiverScreens.setup();
        BLOCKS.register(bus);ITEMS.register(bus);EFFECTS.register(bus);POTIONS.register(bus);ENTITIES.register(bus);
        TrailCommands.setup(game);
        game.addListener(Survival::tick);game.addListener(Survival::clonePlayer);
        game.addListener(Survival::loot);game.addListener(EventPriority.LOWEST,Survival::ice);
        if(FMLEnvironment.dist==Dist.CLIENT)bus.addListener(ClimateView::setup);
    }
    static void tick(TickEvent.PlayerTickEvent e){
        if(e.phase!=TickEvent.Phase.END||!(e.player instanceof ServerPlayerEntity))return;
        ServerPlayerEntity p=(ServerPlayerEntity)e.player;
        adjust(p,p.field_70170_p.func_175659_aa());
        if(!TrailSettings.TEMPERATURE.get()){
            if(p.func_70644_a(TrailItems.HYPO.get()))p.func_195063_d(TrailItems.HYPO.get());
            if(p.func_70644_a(TrailItems.HYPER.get()))p.func_195063_d(TrailItems.HYPER.get());
            if(TrailCommands.watching.remove(p.func_110124_au()))TrailCommands.send(p,new ClimateTrace(false),0,0);
        }
        if(!p.func_175149_v()&&p.func_70089_S()){
            if(TrailSettings.TEMPERATURE.get())Climate.tick(p);
            TrailProgress.year(p);
        }
    }
    static ModifiableAttributeInstance health(PlayerEntity p){return p.func_110148_a(Attributes.field_233818_a_);}
    static double value(PlayerEntity p,UUID key){
        AttributeModifier a=health(p).func_111127_a(key);return a==null?0:a.func_111164_d();
    }
    static void modifier(PlayerEntity p,UUID id,double n){
        ModifiableAttributeInstance attr=health(p);
        AttributeModifier prev=attr.func_111127_a(id);
        if(prev!=null&&prev.func_111164_d()==n)return;
        if(prev!=null)attr.func_188479_b(id);
        if(n==0)return;
        AttributeModifier m=new AttributeModifier(id,id.equals(LIFE)?"生命水晶":"起始生命",n,AttributeModifier.Operation.ADDITION);
        if(id.equals(LIFE))attr.func_233769_c_(m);else attr.func_233767_b_(m);
    }
    static void adjust(PlayerEntity p,Difficulty difficulty){
        double loss=difficulty==Difficulty.HARD?14:difficulty==Difficulty.NORMAL?10:difficulty==Difficulty.EASY?6:0;
        if(!TrailSettings.HEALTH.get())loss=0;
        // 只调整本模组的起始值，其他装备和种族加成仍由各自的属性修改器处理。
        modifier(p,START,-Math.max(loss,value(p,LIFE)));
        if(p.func_110143_aJ()>p.func_110138_aP())p.func_70606_j(p.func_110138_aP());
    }
    static void clonePlayer(PlayerEvent.Clone e){
        PlayerEntity current=e.getPlayer(),old=e.getOriginal();
        if(current.field_70170_p.field_72995_K)return;
        modifier(current,LIFE,value(old,LIFE));
        if(!e.isWasDeath()&&old.getPersistentData().func_74764_b(ID))
            current.getPersistentData().func_218657_a(ID,old.getPersistentData().func_74775_l(ID).func_74737_b());
        adjust(current,current.field_70170_p.func_175659_aa());
    }
    static final class Crystal extends Item {
        Crystal(){super(prop().func_208103_a(Rarity.RARE));}
        @Override public boolean func_77636_d(ItemStack stack){return true;}
        @Override public ActionResult<ItemStack> func_77659_a(World world,PlayerEntity p,Hand hand){
            ItemStack held=p.func_184586_b(hand);
            if(world.field_72995_K)return ActionResult.func_226248_a_(held);
            if(!TrailSettings.HEALTH.get()){
                tell(p,"当前世界已关闭降低初始生命");return ActionResult.func_226251_d_(held);
            }
            adjust(p,world.func_175659_aa());
            if(value(p,START)+value(p,LIFE)>=0){tell(p,"起始生命已补满");return ActionResult.func_226251_d_(held);}
            modifier(p,LIFE,Math.min(14,value(p,LIFE)+2));
            if(!p.field_71075_bZ.field_75098_d)held.func_190918_g(1);
            ((ServerWorld)world).func_195598_a(ParticleTypes.field_197633_z,p.func_226277_ct_(),p.func_226278_cu_()+1,p.func_226281_cx_(),8,.3,.5,.3,.02);
            world.func_184133_a(null,p.func_233580_cy_(),SoundEvents.field_187802_ec,SoundCategory.PLAYERS,.75f,1);
            TrailProgress.grant(p,"life_or_death");
            tell(p,"已恢复一颗生命之心");return ActionResult.func_226248_a_(held);
        }
    }
    static boolean chips(Block b,ItemStack pick,boolean survival){
        // 精准采集直接掉落完整冰块，不再同时获得旧版冰粒。
        return survival&&b==Blocks.field_150432_aD&&net.minecraft.enchantment.EnchantmentHelper.func_77506_a(net.minecraft.enchantment.Enchantments.field_185306_r,pick)==0;
    }
    static void ice(BlockEvent.BreakEvent e){
        PlayerEntity p=e.getPlayer();
        if(p==null||p.field_70170_p.field_72995_K||!chips(e.getState().func_177230_c(),p.func_184614_ca(),!p.field_71075_bZ.field_75098_d))return;
        if(p.field_70170_p.field_73012_v.nextBoolean())Block.func_180635_a(p.field_70170_p,e.getPos(),new ItemStack(TrailItems.ICE.get()));
    }
    static void pool(LootTableLoadEvent e,String key,Item i,float chance){
        String name=ID+":"+key;
        if(e.getTable().getPool(name)==null)e.getTable().addPool(LootPool.func_216096_a().name(name)
            .func_212840_b_(RandomChance.func_216004_a(chance)).func_216045_a(ItemLootEntry.func_216168_a(i)).func_216044_b());
    }
    static void loot(LootTableLoadEvent e){
        // 1.16 的原版池由数据包提供，另加独立池以免替换宝箱里的其他掉落。
        if(e.getName().equals(LootTables.field_186425_g))pool(e,"crystal",CRYSTAL.get(),.055f);
        if(e.getName().equals(LootTables.field_186431_m)){
            pool(e,"ice_cube",TrailItems.ICE.get(),.32f);
            pool(e,"freeze_powder",TrailItems.POWDER.get(),.16f);
            pool(e,"freeze_rod",TrailItems.ROD.get(),.08f);
        }
        if(e.getName().equals(LootTables.field_186420_b)){
            Item can=ForgeRegistries.ITEMS.getValue(new ResourceLocation("toughasnails","empty_canteen"));
            if(can!=null&&can!=Items.field_190931_a)pool(e,"canteen",can,.4f);
        }
    }
}

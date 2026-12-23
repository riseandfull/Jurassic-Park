package local.jurassic;

import java.util.*;
import net.minecraft.entity.*;
import net.minecraft.entity.item.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.loot.*;
import net.minecraft.network.*;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.fml.common.registry.IEntityAdditionalSpawnData;
import net.minecraftforge.fml.network.NetworkHooks;
import net.minecraftforge.registries.*;
import static local.jurassic.Jurassic.*;

final class Gallery {
    static final DeferredRegister<PaintingType> PAINTINGS=DeferredRegister.create(ForgeRegistries.PAINTING_TYPES,ID);
    static final List<RegistryObject<PaintingType>> ART=new ArrayList<>();
    static final RegistryObject<EntityType<Mural>> TYPE=TYPES.register("mural",()->EntityType.Builder.<Mural>func_220322_a(Mural::new,EntityClassification.MISC).func_220321_a(.5f,.5f).func_233606_a_(10).func_233608_b_(Integer.MAX_VALUE).func_206830_a(ID+":mural"));
    static final String[] MUSIC={"jurassicraft_theme","dont_move_a_muscle","troodons_and_raptors"};
    static void init(IEventBus bus){
        PAINTINGS.register(bus);
        for(String key:"creation_lab fossils hunt_left hunt_middle hunt_right mosasaurus park_entrance riding sketch triceratops valley".split(" ")){
            int w=key.equals("fossils")||key.equals("triceratops")?128:64;
            int h=key.equals("fossils")||key.startsWith("hunt_")?64:32;
            ART.add(PAINTINGS.register("mural_"+key,()->new PaintingType(w,h)));
        }
        add("mural",Roll::new);
        for(int i=0;i<MUSIC.length;i++){
            String key=MUSIC[i];int signal=i+1;
            RegistryObject<SoundEvent> song=sound("music_disc."+key);
            add("disc_"+key,()->new MusicDiscItem(signal,song,props().func_200917_a(1)));
        }
        MinecraftForge.EVENT_BUS.addListener(Gallery::treasure);
    }
    static void treasure(LootTableLoadEvent event){
        if(!"minecraft".equals(event.getName().func_110624_b()))return;
        String key=event.getName().func_110623_a();
        if(key.equals("gameplay/fishing")){
            event.getTable().addPool(LootPool.func_216096_a().name("jurassicraft_gracilaria").func_216045_a(ItemLootEntry.func_216168_a(item("gracilaria"))).func_216044_b());
        }else if(key.matches("chests/(simple_dungeon|abandoned_mineshaft|nether_bridge|stronghold_corridor|desert_pyramid|village/village_(weaponsmith|toolsmith|armorer))")){
            event.getTable().addPool(LootPool.func_216096_a().name("jurassicraft_treasure").func_216045_a(TableLootEntry.func_216171_a(new ResourceLocation(ID,"chests/relics"))).func_216044_b());
        }
    }
    static final class Mural extends PaintingEntity implements IEntityAdditionalSpawnData{
        Mural(EntityType<? extends Mural> t,World w){super(t,w);field_70522_e=ART.get(0).get();}
        void anchor(BlockPos p,Direction side,int i){
            field_174861_a=p;field_70522_e=ART.get(Math.max(0,Math.min(ART.size()-1,i))).get();func_174859_a(side);
        }
        boolean arrange(BlockPos p,Direction face){
            List<Integer> choices=new ArrayList<>();
            for(int n=0;n<ART.size();n++){
                anchor(p,face,n);if(func_70518_d())choices.add(n);
            }
            if(choices.isEmpty())return false;
            anchor(p,face,choices.get(field_70146_Z.nextInt(choices.size())));return true;
        }
        @Override public void func_110128_b(Entity breaker){
            if(!field_70170_p.func_82736_K().func_223586_b(GameRules.field_223604_g))return;
            func_184185_a(SoundEvents.field_187691_dJ,1,1);
            if(!(breaker instanceof PlayerEntity)||!((PlayerEntity)breaker).field_71075_bZ.field_75098_d)func_199701_a_(new ItemStack(item("mural")));
        }
        @Override public ItemStack getPickedResult(net.minecraft.util.math.RayTraceResult target){return new ItemStack(item("mural"));}
        @Override public IPacket<?> func_213297_N(){return NetworkHooks.getEntitySpawningPacket(this);}
        @Override public void writeSpawnData(PacketBuffer buf){
            buf.func_179255_a(field_174861_a);buf.writeByte(field_174860_b.func_176736_b());
            int n=0;for(int i=0;i<ART.size();i++)if(ART.get(i).get()==field_70522_e)n=i;buf.writeByte(n);
        }
        @Override public void readSpawnData(PacketBuffer buf){anchor(buf.func_179259_c(),Direction.func_176731_b(buf.readUnsignedByte()),buf.readUnsignedByte());}
    }
    static final class Roll extends Item{
        Roll(){super(props(Catalog.DECORATIONS));}
        @Override public ActionResultType func_195939_a(ItemUseContext c){
            PlayerEntity p=c.func_195999_j();World w=c.func_195991_k();Direction face=c.func_196000_l();
            BlockPos pos=c.func_195995_a().func_177972_a(face);
            if(face.func_176740_k()==Direction.Axis.Y||p==null||!p.func_175151_a(pos,face,c.func_195996_i()))return ActionResultType.PASS;
            if(!w.field_72995_K){
                Mural art=new Mural(TYPE.get(),w);
                if(!art.arrange(pos,face)){Genetics.tip(p,"需要至少 4×2 格无遮挡的墙面");return ActionResultType.FAIL;}
                if(!w.func_217376_c(art))return ActionResultType.FAIL;
                art.func_184523_o();if(!p.field_71075_bZ.field_75098_d)c.func_195996_i().func_190918_g(1);
            }
            return ActionResultType.SUCCESS;
        }
    }
}


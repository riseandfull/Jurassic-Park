package jurassic.display;

import java.util.*;
import me.ferdz.placeableitems.block.PlaceableItemsBlock;
import me.ferdz.placeableitems.block.component.IBlockComponent;
import me.ferdz.placeableitems.block.component.impl.*;
import me.ferdz.placeableitems.init.PlaceableItemsMap;
import net.minecraft.block.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.potion.*;
import net.minecraft.state.IntegerProperty;
import net.minecraft.tileentity.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.ForgeRegistries;

/** 为 1.10.2 的可食摆件保留七口吃完的机制，继续用新版的模型、挂法、堆叠和掉落。 */
final class Servings extends EdibleBlockComponent {
    static final Map<String,Servings> FOODS=new LinkedHashMap<>();
    static final RegistryObject<TileEntityType<Progress>> TILE=ClassicDisplay.TILES.register("serving",()->
        TileEntityType.Builder.<Progress>func_223042_a(Progress::new,java.util.stream.Stream.concat(
            FOODS.keySet().stream(),java.util.stream.Stream.of("milk_bucket")).map(Servings::placed)
            .filter(Objects::nonNull).toArray(Block[]::new)).func_206865_a(null));
    final String name;
    final int amount;
    final float saturation;
    Servings(String name,int amount,float saturation){
        this.name=name;this.amount=amount;this.saturation=saturation;
        FOODS.put(name,this);
    }
    static void register(){
        new Servings("bread",5,1.2f);new Servings("carrot",3,3.6f);new Servings("golden_carrot",6,14.4f);
        new Servings("apple",4,.6f);new Servings("potato",1,.6f);new Servings("baked_potato",5,1.44f);
        new Servings("poisonous_potato",2,.6f);new Servings("beetroot",1,1.2f);new Servings("beetroot_soup",6,1.2f);
        new Servings("cookie",2,.2f);new Servings("chorus_fruit",4,2.4f);new Servings("melon_slice",2,1.2f);
        new Servings("chicken",2,1.2f);new Servings("cooked_chicken",6,7.2f);new Servings("pumpkin_pie",8,4.8f);
        new Servings("beef",3,1.8f);new Servings("cooked_beef",8,12.8f);
        new Servings("porkchop",3,.6f);new Servings("cooked_porkchop",8,12.8f);
        new Servings("mutton",2,1.2f);new Servings("cooked_mutton",6,9.6f);
    }
    static PlaceableItemsBlock placed(String key){
        return PlaceableItemsMap.instance().get(ForgeRegistries.ITEMS.getValue(new ResourceLocation("minecraft",key)));
    }
    static void setup(){
        Drinks.setup();
        for(Servings servings:FOODS.values()){
            PlaceableItemsBlock block=placed(servings.name);
            if(block==null||block.hasTileEntity(block.func_176223_P()))continue;
            List<IBlockComponent> parts=block.getComponents();
            parts.removeIf(c->c instanceof EdibleBlockComponent);
            if(servings.name.equals("cookie")){
                for(int i=0;i<parts.size();i++)if(parts.get(i) instanceof StackableBlockComponent){
                    final IBlockComponent existing=parts.get(i);
                    parts.set(i,new CookieStack((StackableBlockComponent)existing));
                    break;
                }
            }
            parts.add(servings);
        }
    }
    /** 右键空手进食，手持饼干继续堆叠，潜行空手保留新版逐块取回。 */
    static final class CookieStack extends StackableBlockComponent {
        final StackableBlockComponent original;
        CookieStack(StackableBlockComponent original){super(4);this.original=original;}
        @Override public boolean use(BlockState s,World w,BlockPos pos,PlayerEntity p,Hand h,BlockRayTraceResult hit){
            if(!p.func_225608_bj_()&&p.func_184586_b(h).func_190926_b())return false;
            return original.use(s,w,pos,p,h,hit);
        }
        @Override public List<ItemStack> getDrops(BlockState s,net.minecraft.loot.LootContext.Builder builder){return original.getDrops(s,builder);}
    }
    static final class Progress extends TileEntity {
        int bites;
        Progress(){super(TILE.get());}
        @Override public void func_230337_a_(BlockState state,CompoundNBT data){
            super.func_230337_a_(state,data);bites=Math.min(6,Math.max(0,data.func_74762_e("eaten")));
        }
        @Override public CompoundNBT func_189515_b(CompoundNBT tag){
            tag=super.func_189515_b(tag);tag.func_74768_a("eaten",bites);return tag;
        }
    }
    @Override public Class<? extends TileEntity> getTileEntityClass(BlockState s){return Progress.class;}
    @Override public TileEntity createTileEntity(BlockState s,IBlockReader w){return new Progress();}
    @Override public boolean use(BlockState s,World w,BlockPos pos,PlayerEntity p,Hand h,BlockRayTraceResult hit){
        if(name.equals("cookie")&&(p.func_225608_bj_()||!p.func_184586_b(h).func_190926_b()))return false;
        if(w.field_72995_K)return true;
        TileEntity tile=w.func_175625_s(pos);
        if(tile==null){
            tile=new Progress();
            w.func_175690_a(pos,tile);
        }
        if(!(tile instanceof Progress))return false;
        Progress progress=(Progress)tile;
        boolean soup=name.equals("beetroot_soup");
        w.func_184133_a(null,pos,soup?SoundEvents.field_187664_bz:SoundEvents.field_187537_bA,
            SoundCategory.BLOCKS,.5f,.9f+w.field_73012_v.nextFloat()*.1f);
        progress.bites=(progress.bites+1)%7;
        progress.func_70296_d();
        if(progress.bites!=0)return true;
        if(soup){
            BlockState bowl=placed("bowl").func_176223_P().func_206870_a(PlaceableItemsBlock.ROTATION,s.func_177229_b(PlaceableItemsBlock.ROTATION));
            if(!w.func_175656_a(pos,bowl))return false;
        }else if(name.equals("cookie")){
            IntegerProperty count=(IntegerProperty)s.func_177230_c().func_176194_O().func_185920_a("count");
            int n=s.func_177229_b(count);
            if(n>1)w.func_175656_a(pos,s.func_206870_a(count,n-1));
            else if(!w.func_217377_a(pos,false))return false;
        }else if(!w.func_217377_a(pos,false))return false;
        p.func_71024_bL().func_75122_a(amount,saturation);
        if(name.equals("chicken")&&w.field_73012_v.nextInt(100)<30)p.func_195064_c(new EffectInstance(Effects.field_76438_s,600));
        if(name.equals("poisonous_potato")&&w.field_73012_v.nextInt(100)<=60)p.func_195064_c(new EffectInstance(Effects.field_76436_u,80));
        if(name.equals("chorus_fruit"))for(int step=0;step<16;step++){
            double x=p.func_226277_ct_()+(w.field_73012_v.nextDouble()-.5)*16;
            double y=MathHelper.func_151237_a(p.func_226278_cu_()+w.field_73012_v.nextInt(16)-8,0,w.func_234938_ad_()-1);
            double z=p.func_226281_cx_()+(w.field_73012_v.nextDouble()-.5)*16;
            if(p.func_213373_a(x,y,z,true)){
                w.func_184133_a(null,pos,SoundEvents.field_187544_ad,SoundCategory.PLAYERS,1,1);
                p.func_184185_a(SoundEvents.field_187544_ad,1,1);break;
            }
        }
        return true;
    }
}

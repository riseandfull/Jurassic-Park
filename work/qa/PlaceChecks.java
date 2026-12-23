package local.test;

import java.util.*;
import net.minecraft.block.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.model.IBakedModel;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.EquipmentSlotType;
import net.minecraft.item.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.potion.Effects;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import static local.test.Checks.*;

/** 真实地调用官方摆放模组的右击处理，不直接放置补充方块。 */
final class PlaceChecks {
    static final String MOD="jurassicdisplay",ROOT="me.ferdz.placeableitems.";
    static final String[] ALL=("golden_apple enchanted_golden_apple cod cooked_cod salmon cooked_salmon "+
            "pufferfish tropical_fish arrow spectral_arrow tipped_arrow clock compass stick blaze_rod").split(" ");
    static final String[] SWORDS="wooden_sword stone_sword iron_sword golden_sword diamond_sword".split(" ");
    static boolean decor(){return net.minecraftforge.registries.ForgeRegistries.BLOCKS.containsKey(new ResourceLocation(MOD,"wooden_sword"));}
    static List<String> keys(){
        List<String> keys=new ArrayList<>(Arrays.asList(ALL));
        if(decor()){keys.addAll(Arrays.asList(SWORDS));Collections.addAll(keys,"writable_book","snowball","magma_cream");}
        return keys;
    }
    static final String[][] SHOW={
        {"cod","cooked_salmon","golden_apple","pufferfish","tropical_fish"},
        {"arrow","spectral_arrow","tipped_arrow","stick","blaze_rod"},
        {"compass","clock","clock","clock","compass"},
        {"cooked_cod","salmon","enchanted_golden_apple","pufferfish","tropical_fish"}};
    static BlockPos origin;
    static Map<?,?> map()throws Exception{return (Map<?,?>)call(Class.forName(ROOT+"init.PlaceableItemsMap"),"instance");}
    static Object handler()throws Exception{return call(call(Class.forName(ROOT+"PlaceableItems"),"getInstance"),"getPlaceHandler");}
    static void run(ServerWorld w,PlayerEntity p){
        if(!net.minecraftforge.fml.ModList.get().isLoaded(MOD)&&!System.getProperty("jurassic.scenario","").contains("placeui"))return;
        test("PLACE_MAP",()->{
            Map<?,?> values=map();
            for(String id:keys()){
                Block b=block(MOD+":"+id);
                ok(b!=null&&b.func_199767_j()==item("minecraft:"+id)&&values.get(b.func_199767_j())==b,"官方摆放表 "+id);
            }
            for(String key:"apple carrot book clock golden_apple glass_bottle water_bucket diamond_sword firework_rocket".split(" "))
                ok(values.get(item("minecraft:"+key))!=null,"已有官方表项 "+key);
            System.out.println("JC_QA PLACE_COUNT "+values.size());
        });
    }
    static BlockRayTraceResult hit(BlockPos anchor,Direction side){
        return new BlockRayTraceResult(Vector3d.func_237492_c_(anchor),side,anchor,false);
    }
    static void raw(ServerWorld w,PlayerEntity p,BlockPos target,Direction side,ItemStack st)throws Exception{
        Object handler=handler();UUID id=p.func_110124_au();
        ItemStack old=p.func_184614_ca();boolean before=(boolean)call(handler,"isHoldingKey",id);
        BlockPos anchor=target.func_177972_a(side.func_176734_d());
        w.func_175656_a(anchor,block("minecraft:smooth_stone").func_176223_P());
        try{
            p.func_184201_a(EquipmentSlotType.MAINHAND,st);
            call(handler,"setHoldingKey",id,true);
            PlayerInteractEvent.RightClickBlock right=new PlayerInteractEvent.RightClickBlock(p,Hand.MAIN_HAND,anchor,hit(anchor,side));
            call(handler,"onRightClickBlock",right);
            ok(w.func_180495_p(target).func_177230_c()==map().get(st.func_77973_b()),"实际摆放 "+st+" "+w.func_180495_p(target));
        }finally{
            call(handler,"setHoldingKey",id,before);
            p.func_184201_a(EquipmentSlotType.MAINHAND,old);
        }
    }
    static BlockState place(ServerWorld w,PlayerEntity p,BlockPos at,Direction side,String key)throws Exception{
        ItemStack st=new ItemStack(item("minecraft:"+key),2);
        if(key.equals("writable_book")&&at.func_177958_n()>origin.func_177958_n())writeBook(st);
        if(key.equals("tipped_arrow"))st.func_196082_o().func_74778_a("Potion","minecraft:long_poison");
        st.func_200302_a(new net.minecraft.util.text.StringTextComponent("原摆件 · "+key));
        raw(w,p,at,side,st);
        BlockState state=w.func_180495_p(at);
        TileEntity tile=w.func_175625_s(at);
        ok(tile!=null,"储存摆件 "+key);
        CompoundNBT nbt=tile.func_189515_b(new CompoundNBT());
        tile.func_230337_a_(state,nbt);
        List<ItemStack> drops=Block.func_220070_a(state,w,at,tile);
        ok(drops.size()==1&&drops.get(0).func_190916_E()==1&&ItemStack.func_77970_a(drops.get(0),st),"仅掉落一件并保留 NBT "+key);
        ItemStack pick=state.getPickBlock(hit(at,side),w,at,p);
        ok(pick.func_77973_b()==st.func_77973_b()&&ItemStack.func_77970_a(pick,st),"中键拾取 "+key);
        return state;
    }
    static void use(ServerWorld w,PlayerEntity p,BlockPos at){
        BlockState state=w.func_180495_p(at);
        state.func_177230_c().func_225533_a_(state,w,at,p,Hand.MAIN_HAND,hit(at,Direction.UP));
    }
    static void exercise(ServerWorld w,PlayerEntity p)throws Exception{
        BlockPos at=origin.func_177982_a(7,1,6);
        ItemStack held=p.func_184614_ca();
        CompoundNBT food=new CompoundNBT();p.func_71024_bL().func_75117_b(food);
        try{
            for(String key:keys()){
                w.func_217377_a(at,false);
                BlockState state=place(w,p,at,Direction.UP,key);
                if(key.equals("tipped_arrow"))ok(state.toString().contains("kind=6"),"剧毒箭贴图");
                if(key.equals("golden_apple")||key.equals("pufferfish")){
                    p.func_71024_bL().func_75114_a(6);
                    for(int i=0;i<6;i++)use(w,p,at);
                    ok(w.func_180495_p(at).toString().contains("bites=6"),"第六口保留 "+key);
                    use(w,p,at);
                    ok(w.func_175623_d(at)&&p.func_71024_bL().func_75116_a()>6,"第七口吃完 "+key);
                    ok(p.func_70644_a(key.equals("pufferfish")?Effects.field_76436_u:Effects.field_76428_l),"食用效果 "+key);
                    p.func_184596_c(Effects.field_76436_u);p.func_184596_c(Effects.field_76431_k);
                    p.func_184596_c(Effects.field_76438_s);p.func_184596_c(Effects.field_76428_l);p.func_184596_c(Effects.field_76444_x);
                }
                if(key.equals("blaze_rod")){
                    p.func_184201_a(EquipmentSlotType.MAINHAND,stack("minecraft:flint_and_steel"));use(w,p,at);
                    ok(w.func_180495_p(at).toString().contains("lit=true")&&w.func_180495_p(at).getLightValue(w,at)==15,"烈焰棒发光");
                }
                if(key.equals("clock"))ok(state.toString().contains("time="+(int)((w.func_72820_D()%24000)*63/24000+48)%64),"时间读数 "+state);
            }
        }finally{
            p.func_71024_bL().func_75112_a(food);p.func_184201_a(EquipmentSlotType.MAINHAND,held);
            w.func_217377_a(at,false);
        }
    }
    static void servings(ServerWorld w,PlayerEntity p)throws Exception{
        BlockPos at=origin.func_177982_a(6,1,4);
        ItemStack held=p.func_184614_ca();
        CompoundNBT food=new CompoundNBT();p.func_71024_bL().func_75117_b(food);
        try{
            p.func_184201_a(EquipmentSlotType.MAINHAND,ItemStack.field_190927_a);
            Map<?,?> foods=(Map<?,?>)read(Class.forName("jurassic.display.Servings"),"FOODS");
            ok(foods.size()==21,"旧版七口进食表 "+foods.size());
            for(Object entry:foods.keySet()){
                String key=(String)entry;
                w.func_217377_a(at,false);
                raw(w,p,at,Direction.UP,new ItemStack(item("minecraft:"+key),2));
                p.func_71024_bL().func_75114_a(3);
                TileEntity tile=w.func_175625_s(at);
                ok(tile!=null,"保存进食情况 "+key);
                for(int i=0;i<6;i++)use(w,p,at);
                CompoundNBT nbt=tile.func_189515_b(new CompoundNBT());
                tile.func_230337_a_(w.func_180495_p(at),nbt);
                ok((int)read(tile,"bites")==6&&p.func_71024_bL().func_75116_a()==3,"第六口存档 "+key);
                if(key.equals("chorus_fruit"))continue;
                use(w,p,at);
                if(key.equals("beetroot_soup"))ok(w.func_180495_p(at).func_177230_c()==map().get(item("minecraft:bowl")),"甜菜汤留下碗");
                else ok(w.func_175623_d(at),"第七口吃完 "+key);
                ok(p.func_71024_bL().func_75116_a()>3,"恢复饥饿值 "+key);
            }
        }finally{
            p.func_184596_c(Effects.field_76436_u);p.func_184596_c(Effects.field_76438_s);
            p.func_71024_bL().func_75112_a(food);p.func_184201_a(EquipmentSlotType.MAINHAND,held);w.func_217377_a(at,false);
        }
    }
    static void attract(ServerWorld w,PlayerEntity p)throws Exception{
        BlockPos at=origin.func_177982_a(5,1,6);
        Class<?> cls=Class.forName("jurassic.display.Attraction");
        for(String pair:"chicken:beetroot_seeds pig:carrot rabbit:golden_carrot villager:emerald wolf:bone horse:golden_apple cow:wheat mooshroom:wheat sheep:wheat ocelot:cooked_salmon".split(" ")){
            String[] split=pair.split(":");
            net.minecraft.entity.Entity mob=make("minecraft:"+split[0],w);
            mob.func_70012_b(at.func_177958_n()-3.5,at.func_177956_o(),at.func_177952_p()+.5,0,0);
            try{
                raw(w,p,at,Direction.UP,new ItemStack(item("minecraft:"+split[1]),2));
                ok(at.equals(call(cls,"nearest",mob)),"吸引目标 "+pair);
                mob.func_70012_b(at.func_177958_n()-6.5,at.func_177956_o(),at.func_177952_p()+.5,0,0);
                ok(call(cls,"nearest",mob)==null,"六格范围 "+pair);
            }finally{w.func_217377_a(at,false);}
        }
    }
    static void drinks(ServerWorld w,PlayerEntity p)throws Exception{
        BlockPos at=origin.func_177982_a(6,1,4);
        ItemStack held=p.func_184614_ca();
        List<net.minecraft.potion.EffectInstance> prior=new ArrayList<>();
        for(net.minecraft.potion.EffectInstance e:p.func_70651_bq())prior.add(new net.minecraft.potion.EffectInstance(e));
        try{
            p.func_184611_a(Hand.MAIN_HAND,ItemStack.field_190927_a);
            p.func_195063_d(Effects.field_76427_o);
            for(String key:new String[]{"potion","milk_bucket"}){
                boolean potion=key.equals("potion");
                w.func_217377_a(at,false);
                ItemStack stack=new ItemStack(item("minecraft:"+key),2);
                if(potion)stack.func_196082_o().func_74778_a("Potion","minecraft:water_breathing");
                raw(w,p,at,Direction.UP,stack);
                TileEntity tile=w.func_175625_s(at);
                ok(tile!=null,"饮用进度方块实体 "+key);
                for(int i=0;i<6;i++)use(w,p,at);
                CompoundNBT data=tile.func_189515_b(new CompoundNBT());
                tile.func_230337_a_(w.func_180495_p(at),data);
                ok(tile.getTileData().func_74762_e("JurassicDisplaySips")==6,"第六口读档 "+key);
                ok(p.func_70644_a(Effects.field_76427_o)!=potion,"第六口未生效 "+key);
                use(w,p,at);
                ok(p.func_70644_a(Effects.field_76427_o)==potion,"第七口饮用效果 "+key);
                ok(w.func_180495_p(at).func_177230_c()==map().get(item(potion?"minecraft:glass_bottle":"minecraft:bucket")),"原位置保留容器 "+key);
            }
            net.minecraftforge.common.util.FakePlayer other=new net.minecraftforge.common.util.FakePlayer(
                w,new com.mojang.authlib.GameProfile(UUID.randomUUID(),"QA_Drink")){
                @Override public boolean func_184812_l_(){return false;}
            };
            other.func_70107_b(at.func_177958_n()+.5,at.func_177956_o(),at.func_177952_p()+1.5);
            for(String key:new String[]{"milk_bucket","water_bucket","lava_bucket"}){
                w.func_217377_a(at,false);
                raw(w,p,at,Direction.UP,new ItemStack(item("minecraft:"+key),2));
                other.func_184611_a(Hand.MAIN_HAND,new ItemStack(item("minecraft:bucket"),3));
                use(w,other,at);
                ok(other.func_184614_ca().func_77973_b()==item("minecraft:bucket")&&other.func_184614_ca().func_190916_E()==2,"保留两只余桶 "+key);
                boolean found=false;
                for(ItemStack stack:other.field_71071_by.field_70462_a)if(stack.func_77973_b()==item("minecraft:"+key))found=true;
                ok(found,"收回整桶 "+key);
                ok(w.func_180495_p(at).func_177230_c()==map().get(item("minecraft:bucket")),"倒空后留下空桶摆件 "+key);
            }
        }finally{
            p.func_195063_d(Effects.field_76427_o);
            for(net.minecraft.potion.EffectInstance e:prior)p.func_195064_c(e);
            p.func_184611_a(Hand.MAIN_HAND,held);w.func_217377_a(at,false);
        }
    }
    static void writeBook(ItemStack st){
        net.minecraft.nbt.ListNBT pages=new net.minecraft.nbt.ListNBT();
        pages.add(net.minecraft.nbt.StringNBT.func_229705_a_("书稿测试"));
        st.func_196082_o().func_218657_a("pages",pages);
    }
    static void details(ServerWorld w,PlayerEntity p)throws Exception{
        BlockPos at=origin.func_177982_a(-6,1,4);
        ItemStack held=p.func_184614_ca();
        try{
            p.func_184201_a(EquipmentSlotType.MAINHAND,ItemStack.field_190927_a);
            for(String name:SWORDS){
                for(Direction side:new Direction[]{Direction.UP,Direction.NORTH,Direction.SOUTH,Direction.EAST,Direction.WEST}){
                    w.func_217377_a(at,false);place(w,p,at,side,name);
                    Set<BlockState> seen=new HashSet<>();
                    for(int i=0;i<(side==Direction.UP?8:25);i++){seen.add(w.func_180495_p(at));use(w,p,at);}
                    ok(seen.size()==(side==Direction.UP?8:25),"桌面和墙面姿态 "+side+" "+name+" 共 "+seen.size());
                }
            }
            w.func_217377_a(at,false);
            ok(place(w,p,at,Direction.UP,"writable_book").toString().contains("written=false"),"空白书");
            w.func_217377_a(at,false);
            ItemStack book=stack("minecraft:writable_book");writeBook(book);
            raw(w,p,at,Direction.UP,book);
            ok(w.func_180495_p(at).toString().contains("written=true"),"已写书页");
            w.func_217377_a(at,false);
            BlockState hot=place(w,p,at,Direction.UP,"magma_cream");
            ok(hot.isBurning(w,at)&&hot.getLightValue(w,at)==10,"岩浆膏灼热且保留官方光照");
            w.func_217377_a(at,false);
            BlockState snow=place(w,p,at,Direction.UP,"snowball");
            net.minecraft.entity.Entity cow=make("minecraft:cow",w);
            cow.func_70012_b(at.func_177958_n()+.5,at.func_177956_o()+.5,at.func_177952_p()+.5,0,0);
            snow.func_177230_c().func_176199_a(w,at,cow);
            ok(w.func_180495_p(at).func_177230_c()==block("minecraft:snow"),"雪球踩实");
            w.func_217377_a(at,false);
            raw(w,p,at,Direction.UP,stack("minecraft:experience_bottle"));
            use(w,p,at);
            int value=0;
            for(net.minecraft.entity.item.ExperienceOrbEntity orb:w.func_217357_a(net.minecraft.entity.item.ExperienceOrbEntity.class,new AxisAlignedBB(at))){
                value+=orb.func_70526_d();orb.func_70106_y();
            }
            ok(w.func_175623_d(at)&&value>=3&&value<=11,"经验瓶释放经验 "+value);
        }finally{
            p.func_184201_a(EquipmentSlotType.MAINHAND,held);
            for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)w.func_217377_a(at.func_177982_a(x,0,z),false);
        }
    }
    static void ui(ServerWorld w,PlayerEntity p,int time)throws Exception{
        if(time==45){
            origin=new BlockPos(p.func_226277_ct_()+19,226,p.func_226281_cx_()+16);
            for(int dx=-8;dx<=8;dx++)for(int z=-1;z<=8;z++)w.func_175656_a(origin.func_177982_a(dx,0,z),block("minecraft:smooth_stone").func_176223_P());
            for(int x:new int[]{-4,4})w.func_175656_a(origin.func_177982_a(x,3,2),block("minecraft:sea_lantern").func_176223_P());
            p.func_70634_a(origin.func_177958_n()+.5,227,origin.func_177952_p()+.5);
            test("PLACE_BEHAVIOR",()->exercise(w,p));
            if(decor())test("PLACE_DECOR",()->details(w,p));
            if(System.getProperty("jurassic.scenario","").contains("placeui4"))test("PLACE_DRINKS",()->drinks(w,p));
            if(!System.getProperty("jurassic.scenario","").equals("placeui1")){
                test("PLACE_SERVINGS",()->servings(w,p));test("PLACE_ATTRACT",()->attract(w,p));
            }
        }
        if(time==254){
            p.func_70634_a(origin.func_177958_n()-18.5,160,origin.func_177952_p()-15.5);
            for(int dx=-8;dx<=8;dx++)for(int z=-1;z<=8;z++)for(int y=4;y>=0;y--)w.func_217377_a(origin.func_177982_a(dx,y,z),false);
            return;
        }
        int i=time==45?0:time==90?1:time==143?2:3;
        if(decor()){
            SHOW[0]=SWORDS;
            SHOW[1]=new String[]{"snowball","writable_book","magma_cream","writable_book","diamond_sword"};
        }
        for(int j=0;j<5;j++){
            BlockPos target=origin.func_177982_a(j-2,2,4);
            for(int dy=-1;dy<=1;dy++)w.func_217377_a(target.func_177979_c(dy),false);
            w.func_217377_a(target.func_177982_a(0,0,1),false);
            Direction side=i==3?Direction.DOWN:(i==2&&j==2||decor()&&i==0)?Direction.NORTH:Direction.UP;
            BlockState s=place(w,p,target,side,SHOW[i][j]);
            if(decor()&&i==0){for(int k=0;k<new int[]{0,1,4,10,21}[j];k++)use(w,p,target);}
            if(decor()&&i==1&&j==4)use(w,p,target);
            if(i==3)ok(s.toString().contains("hanging=true"),"倒挂摆件 "+s);
            if(i==2&&j==2)ok(s.toString().contains("pose=11"),"墙面时钟 "+s);
            if(!decor()&&i==1&&j==4){
                ItemStack old=p.func_184614_ca();
                try{p.func_184201_a(EquipmentSlotType.MAINHAND,stack("minecraft:flint_and_steel"));use(w,p,target);}
                finally{p.func_184201_a(EquipmentSlotType.MAINHAND,old);}
            }
        }
    }
    static void inspect(Minecraft m,int time)throws Exception{
        m.field_71474_y.field_74319_N=true;
        if(time==64)test("PLACE_MODELS",()->{
            int count=0;
            IBakedModel missing=m.func_209506_al().func_174951_a();
            for(String key:keys())for(BlockState s:block(MOD+":"+key).func_176194_O().func_177619_a()){
                IBakedModel model=m.func_175602_ab().func_184389_a(s);
                ok(model!=missing&&!model.func_200117_a(s,null,new Random(19)).isEmpty(),"缺少摆件模型 "+s);
                count++;
            }
            System.out.println("JC_QA PLACE_MODELS "+count);
        });
        if(time==82||time==133||time==192||time==243){
            int i=time==82?0:time==133?1:time==192?2:3;
            for(int j=0;j<5;j++){
                BlockPos at=origin.func_177982_a(j-2,2,4);
                ok(m.field_71441_e.func_180495_p(at).func_177230_c()==block(MOD+":"+SHOW[i][j]),"同步摆件 "+SHOW[i][j]);
            }
        }
        net.minecraft.util.ScreenShotHelper.func_148259_a(m.field_71412_D,"QA-place-"+time+".png",m.func_228018_at_().func_198109_k(),m.func_228018_at_().func_198091_l(),m.func_147110_a(),msg->System.out.println("JC_QA PLACE shot "+msg.getString()));
        if(time==243)m.field_71474_y.field_74319_N=false;
    }
}

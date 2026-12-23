package local.heritage;
import java.util.*;
import net.minecraft.advancements.criterion.*;
import net.minecraft.loot.*;
import net.minecraft.loot.conditions.*;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.block.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.network.*;
import net.minecraftforge.fml.network.simple.SimpleChannel;
import static local.heritage.ImmersiveCraft.*;

final class ImmersiveCraftWorld {
    static final SimpleChannel WIRE=NetworkRegistry.newSimpleChannel(new ResourceLocation("immcraft","action"),()->"1","1"::equals,"1"::equals);
    static final class Key{
        final int action;
        Key(int n){action=n;}
    }
    static void init(){
        WIRE.registerMessage(0,Key.class,(msg,buf)->buf.writeByte(msg.action),buf->new Key(buf.readByte()),(msg,s)->{
            NetworkEvent.Context c=s.get();PlayerEntity pl=c.getSender();
            if(pl!=null)c.enqueueWork(()->key(pl,msg.action));c.setPacketHandled(true);
        },Optional.of(NetworkDirection.PLAY_TO_SERVER));
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(ImmersiveCraftWorld::place);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(ImmersiveCraftWorld::fill);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(ImmersiveCraftWorld::leaves);
    }
    static void leaves(net.minecraftforge.event.LootTableLoadEvent event){
        if(!event.getName().toString().matches("minecraft:blocks/(oak|birch|dark_oak|spruce|acacia|jungle)_leaves"))return;
        float chance=ImmersiveCraftSettings.STICK_CHANCE.get().floatValue();
        if(chance<=0)return;
        event.getTable().addPool(LootPool.func_216096_a().name("immcraft_sticks").func_216046_a(ConstantRange.func_215835_a(1))
            .func_212840_b_(RandomChance.func_216004_a(chance))
            .func_212840_b_(MatchTool.func_216012_a(ItemPredicate.Builder.func_200309_a().func_218003_a(
                new EnchantmentPredicate(Enchantments.field_185306_r,MinMaxBounds.IntBound.func_211340_b(1)))).func_216298_a())
            .func_216045_a(ItemLootEntry.func_216168_a(Items.field_151055_y)).func_216044_b());
    }
    // 只传按键值。服务端重算命中坐标、距离和权限。
    static void key(PlayerEntity p,int action){
        if(action<0||action>2||p.func_175149_v()||!p.func_175142_cm())return;
        RayTraceResult trace=p.func_213324_a(5,1,false);
        if(trace.func_216346_c()!=RayTraceResult.Type.BLOCK)return;
        BlockRayTraceResult hit=(BlockRayTraceResult)trace;BlockPos pos=hit.func_216350_a();World w=p.field_70170_p;
        if(!w.func_175660_a(p,pos))return;
        if(action==0){display(p,pos,hit.func_216354_b(),true);return;}
        BlockState st=w.func_180495_p(pos);
        if(st.func_177230_c()==benches.get(0).get()&&st.func_177229_b(PAIR))pos=pos.func_177972_a(st.func_177229_b(FACE).func_176735_f());
        Surface te=surface(w,pos);
        if(te!=null&&te.kind()==9&&w.func_175660_a(p,pos)){
            ImmersiveCraftRecipe.change(te,action==1?1:-1);
            info(p,ImmersiveCraftRecipe.current(te).ingredients(te,p,false));
        }
    }
    static boolean empty(World w,PlayerEntity p,BlockPos q,Direction face){
        return q.func_177956_o()>=0&&q.func_177956_o()<256&&w.func_175667_e(q)&&w.func_175623_d(q)&&w.func_175660_a(p,q)&&w.func_175723_af().func_177746_a(q)&&p.func_175151_a(q,face,p.func_184614_ca());
    }
    static boolean display(PlayerEntity p,BlockPos pos,Direction face,boolean forced){
        if(!forced&&!ImmersiveCraftSettings.PLACE.get())return false;
        World w=p.field_70170_p;ItemStack stack=p.func_184614_ca();
        if(stack.func_190926_b()||face==null||face==Direction.DOWN)return false;
        BlockState support=w.func_180495_p(pos);BlockPos q=pos.func_177972_a(face);
        if(!support.func_224755_d(w,pos,face)||!empty(w,p,q,face))return false;
        if(!forced&&(!(stack.func_77973_b() instanceof ToolItem)||support.hasTileEntity()||support.func_177230_c() instanceof Station))return false;
        if(!forced&&stack.func_77973_b() instanceof ShovelItem&&support.func_177230_c()==Blocks.field_196658_i)return false;
        if(!forced&&stack.func_77973_b() instanceof AxeItem&&support.func_235714_a_(BlockTags.field_200031_h))return false;
        if(!forced&&stack.func_77973_b() instanceof HoeItem)return false;
        Direction f=face==Direction.UP?p.func_174811_aO().func_176734_d():face;
        if(w.field_72995_K)return true;
        BlockState target=benches.get(face==Direction.UP?5:6).get().func_176223_P().func_206870_a(FACE,f);
        if(!w.func_175656_a(q,target))return false;
        Surface te=surface(w,q);
        if(te==null){w.func_217377_a(q,false);return false;}
        te.slots.set(0,stack.func_77946_l());
        if(!p.field_71075_bZ.field_75098_d)stack.func_190920_e(0);
        te.sync();return true;
    }
    static boolean join(PlayerEntity p,BlockPos pos){
        World w=p.field_70170_p;
        if(!w.func_180495_p(pos).func_235714_a_(BlockTags.field_200031_h)||w.func_180495_p(pos).hasTileEntity())return false;
        for(Direction side:Direction.Plane.HORIZONTAL){
            BlockPos q=pos.func_177972_a(side);BlockState other=w.func_180495_p(q);
            if(!other.func_235714_a_(BlockTags.field_200031_h)||other.hasTileEntity()||!w.func_175660_a(p,q)||!p.func_175151_a(q,side,p.func_184614_ca()))continue;
            if(!w.field_72995_K){
                Direction f=side.func_176746_e();BlockState before=w.func_180495_p(pos);
                if(!w.func_175656_a(pos,benches.get(0).get().func_176223_P().func_206870_a(FACE,f).func_206870_a(PAIR,true)))return false;
                if(!w.func_175656_a(q,secondary.get().func_176223_P().func_206870_a(FACE,f))){
                    w.func_175656_a(pos,before);return false;
                }
                info(p,"左台放材料，右台装工具和制作。按 [ 或 ] 轮换配方");
            }
            return true;
        }
        return false;
    }
    static void place(PlayerInteractEvent.RightClickBlock e){
        PlayerEntity p=e.getPlayer();World w=e.getWorld();BlockPos pos=e.getPos();Direction face=e.getFace();
        if(e.getHand()!=Hand.MAIN_HAND||e.isCanceled()||face==null||p.func_175149_v()||!p.func_175142_cm()||!w.func_175660_a(p,pos))return;
        ItemStack st=p.func_184614_ca();Item item=st.func_77973_b();BlockState b=w.func_180495_p(pos);
        boolean done=false;
        if(b.func_177230_c() instanceof Station){
            if(p.func_225608_bj_()&&!st.func_190926_b()&&((Station)b.func_177230_c()).kind!=7)
                e.setUseBlock(net.minecraftforge.eventbus.api.Event.Result.ALLOW);
            return;
        }
        if(item==Items.field_151049_t&&join(p,pos))done=true;
        else if(item==Items.field_151055_y&&face==Direction.UP&&b.func_224755_d(w,pos,Direction.UP)&&!b.hasTileEntity()&&empty(w,p,pos.func_177984_a(),Direction.UP)){
            int count=p.func_225608_bj_()?Math.min(64,st.func_190916_E()):1;
            done=w.field_72995_K||w.func_175656_a(pos.func_177984_a(),sticks.get().func_176223_P().func_206870_a(Pile.COUNT,count).func_206870_a(FACE,p.func_174811_aO().func_176734_d()));
            if(done&&!w.field_72995_K&&!p.field_71075_bZ.field_75098_d)st.func_190918_g(count);
        }else if(!p.func_225608_bj_())done=display(p,pos,face,false);
        if(done){e.setCancellationResult(ActionResultType.SUCCESS);e.setCanceled(true);}
    }
    static void fill(PlayerInteractEvent.LeftClickBlock e){
        PlayerEntity p=e.getPlayer();World w=e.getWorld();BlockPos pos=e.getPos();
        if(e.isCanceled()||p.func_175149_v()||!p.func_175142_cm()||!w.func_175660_a(p,pos)||p.func_184614_ca().func_190926_b()||p.func_225608_bj_())return;
        Surface te=surface(w,pos);if(te==null||te.kind()==9||!te.canOpen())return;
        RayTraceResult hit=p.func_213324_a(5,1,false);
        if(hit.func_216346_c()!=RayTraceResult.Type.BLOCK||!((BlockRayTraceResult)hit).func_216350_a().equals(pos))return;
        int index=te.slot((BlockRayTraceResult)hit);
        if(index<0)return;
        ItemStack held=p.func_184614_ca();
        if(held.func_77973_b() instanceof ToolItem)return;
        int size=te.func_70302_i_();
        for(int k=0;k<size;k++){
            int n=(index+k)%size;
            if(te.canStore(n,held)){
                if(!w.field_72995_K)te.store(n,held,held.func_190916_E(),p);
                e.setCanceled(true);return;
            }
        }
    }
    // 原柴堆引燃的普通火从 10 或 11 开始衰减。灵魂火没有 AGE 属性。
    static BlockState fireState(ServerWorld w,BlockPos q,Random random){
        BlockState fire=AbstractFireBlock.func_235326_a_(w,q);
        return fire.func_177230_c() instanceof FireBlock?fire.func_206870_a(FireBlock.field_176543_a,10+random.nextInt(5)/4):fire;
    }
    static boolean nearRain(ServerWorld w,BlockPos q){
        if(w.func_175727_C(q))return true;
        for(Direction d:Direction.Plane.HORIZONTAL)if(w.func_175727_C(q.func_177972_a(d)))return true;
        return false;
    }
    static void spread(ServerWorld w,BlockPos p,Random random){
        if(!w.func_82736_K().func_223586_b(GameRules.field_223598_a)||!w.isAreaLoaded(p,2))return;
        boolean humid=w.func_180502_D(p);
        for(Direction d:Direction.values()){
            BlockPos q=p.func_177972_a(d);BlockState state=w.func_180495_p(q);
            int chance=(d.func_176740_k()==Direction.Axis.Y?250:300)-(humid?50:0);
            if(random.nextInt(chance)<state.getFlammability(w,q,d.func_176734_d())){
                state.catchFire(w,q,d.func_176734_d(),null);
                if(random.nextInt(20)<5&&!w.func_175727_C(q))w.func_175656_a(q,fireState(w,q,random));
                else w.func_217377_a(q,false);
            }
        }
        for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)for(int y=-1;y<=4;y++){
            BlockPos q=p.func_177982_a(x,y,z);
            if(!w.func_175623_d(q))continue;
            int burn=0;
            for(Direction d:Direction.values()){
                BlockPos at=q.func_177972_a(d);
                burn=Math.max(burn,w.func_180495_p(at).getFlammability(w,at,d.func_176734_d()));
            }
            int chance=(burn+40+w.func_175659_aa().func_151525_a()*7)/(humid?80:40);
            if(burn>0&&chance>0&&random.nextInt(100*Math.max(1,y))<=chance&&!nearRain(w,q))w.func_175656_a(q,fireState(w,q,random));
        }
    }
}

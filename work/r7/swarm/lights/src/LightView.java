package jurassic.lights;

import java.lang.reflect.Method;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.client.util.InputMappings;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.*;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.LightType;
import net.minecraft.world.lighting.*;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.settings.IKeyConflictContext;
import net.minecraftforge.client.settings.KeyModifier;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid=ClassicLights.ID,value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
public final class LightView {
    static final IKeyConflictContext GAME=new IKeyConflictContext(){
        @Override public boolean isActive(){
            Minecraft mc=Minecraft.func_71410_x();
            return mc.field_71462_r==null&&mc.field_71439_g!=null&&!driving(mc.field_71439_g);
        }
        @Override public boolean conflicts(IKeyConflictContext other){return other==this;}
    };
    static final KeyBinding KEY=new KeyBinding("key.jurassiclights.toggle",GAME,KeyModifier.ALT,
        InputMappings.Type.KEYSYM,76,"key.categories.gameplay");
    static LightRules rules;
    static boolean enabled=true,suspended;
    static long cooldown,scan;
    private static ClientWorld lastWorld;
    private static Method optifine,controller;
    private static final Set<Entity> watched=Collections.newSetFromMap(new IdentityHashMap<Entity,Boolean>());
    private static final Map<BlockPos,Integer> previous=new HashMap<>(),current=new HashMap<>();

    static Method optional(String className,String method){
        try{
            Method m=Class.forName(className,false,LightView.class.getClassLoader()).getDeclaredMethod(method);
            m.setAccessible(true);return m;
        }catch(ReflectiveOperationException|LinkageError ignored){return null;}
    }
    static boolean driving(PlayerEntity p){
        Entity ride=p.func_184187_bx();
        if(ride==null||!ride.getClass().getName().equals("mcinterface1165.BuilderEntityLinkedSeat"))return false;
        if(controller!=null)try{return controller.invoke(null)!=null;}catch(ReflectiveOperationException ignored){}
        return true;
    }
    static boolean alternate(){
        if(!rules.yieldToOptifine||optifine==null)return false;
        try{return (boolean)optifine.invoke(null);}catch(ReflectiveOperationException ignored){return false;}
    }
    @SubscribeEvent public static void setup(FMLClientSetupEvent e){
        e.enqueueWork(()->{
            rules=LightRules.load();
            optifine=optional("net.optifine.Config","isDynamicLights");
            controller=optional("jurassic.mfs.CockpitKeys","profile");
            ClientRegistry.registerKeyBinding(KEY);
            MinecraftForge.EVENT_BUS.addListener(LightView::tick);
            MinecraftForge.EVENT_BUS.addListener(LightView::join);
        });
    }
    static void join(EntityJoinWorldEvent event){
        if(event.getWorld()==lastWorld&&event.getWorld() instanceof ClientWorld)watched.add(event.getEntity());
    }
    static void collect(BlockPos pos,int amount){
        if(amount>0&&pos.func_177956_o()>=0&&pos.func_177956_o()<256)current.merge(pos,amount,Math::max);
    }
    // 投光角度单独计算，不改玩家镜头朝向。
    static void beam(PlayerEntity player,int level,float yaw,float pitch){
        Vector3d eye=player.func_174824_e(1);
        Vector3d look=Vector3d.func_189986_a(player.field_70125_A+pitch,player.field_70177_z+yaw);
        BlockRayTraceResult hit=player.field_70170_p.func_217299_a(new RayTraceContext(eye,
            eye.func_178787_e(look.func_186678_a(16)),RayTraceContext.BlockMode.COLLIDER,RayTraceContext.FluidMode.NONE,player));
        if(hit.func_216346_c()!=RayTraceResult.Type.BLOCK)return;
        BlockPos pos=hit.func_216350_a();
        int distance=(int)Math.round(Math.sqrt(player.func_70092_e(pos.func_177958_n()+.5,pos.func_177956_o()+.5,pos.func_177952_p()+.5)));
        collect(pos,level-distance);
    }
    static void find(ClientWorld w,PlayerEntity p,long now){
        if(now>=scan){
            watched.clear();
            for(Entity entity:w.func_217416_b())watched.add(entity);
            scan=now+Math.max(50,rules.scanMillis);
        }
        watched.add(p);
        for(Iterator<Entity> it=watched.iterator();it.hasNext();){
            Entity e=it.next();
            if(e.field_70170_p!=w||!e.func_70089_S()){it.remove();continue;}
            int strength=rules.level(e,p);
            if(strength>0)collect(e.func_233580_cy_(),strength);
        }
        int flood=Math.max(LightRules.strength(rules.beam,null,p.func_184614_ca(),false),
                LightRules.strength(rules.beam,null,p.func_184592_cb(),false));
        if(flood>0){
            beam(p,flood,0,0);
            if(!rules.simpleMode)for(int a:new int[]{-15,15})for(int b:new int[]{-15,15})beam(p,flood,a,b);
        }
    }
    // 只提交客户端方块光照。撤销时让引擎按玩家周围现有方块重算，保留火把等静态光源。
    static void apply(ClientWorld w){
        WorldLightManager engine=w.func_72863_F().func_212863_j_();
        IWorldLightListener block=engine.func_215569_a(LightType.BLOCK);
        for(Map.Entry<BlockPos,Integer> light:previous.entrySet()){
            BlockPos pos=light.getKey();
            if(current.getOrDefault(pos,0)<light.getValue()&&w.func_175667_e(pos))engine.func_215568_a(pos);
        }
        for(Map.Entry<BlockPos,Integer> light:current.entrySet()){
            BlockPos pos=light.getKey();int value=light.getValue();
            if(w.func_175667_e(pos))BlockEmission.submit(engine,block,pos,value);
        }
        previous.clear();previous.putAll(current);
    }
    static void tick(TickEvent.ClientTickEvent event){
        if(event.phase!=TickEvent.Phase.END)return;
        Minecraft mc=Minecraft.func_71410_x();
        ClientWorld w=mc.field_71441_e;
        if(w!=lastWorld){
            lastWorld=w;watched.clear();previous.clear();current.clear();scan=0;
        }
        PlayerEntity player=mc.field_71439_g;
        if(w==null||player==null)return;
        long now=System.currentTimeMillis();suspended=alternate();
        while(KEY.func_151468_f())if(now>=cooldown&&GAME.isActive()){
            cooldown=now+1000;
            if(!suspended)enabled=!enabled;
            player.func_146105_b(new TranslationTextComponent("jurassiclights."+(suspended?"optifine":enabled?"on":"off")),false);
        }
        current.clear();
        if(enabled&&!suspended)find(w,player,now);
        if(!previous.isEmpty()||!current.isEmpty())apply(w);
    }
}

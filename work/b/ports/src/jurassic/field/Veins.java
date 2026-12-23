package jurassic.field;

import net.minecraft.block.*;
import net.minecraft.entity.player.*;
import net.minecraft.item.*;
import net.minecraft.entity.item.ItemEntity;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import static jurassic.field.VeinRules.*;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.network.*;
import net.minecraftforge.fml.network.simple.SimpleChannel;
import java.util.*;
import net.minecraft.command.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.text.StringTextComponent;
import com.mojang.brigadier.arguments.*;
import java.nio.file.*;

/** 保留原配置中的按住启用、26 邻域、101 格总量、20 格半径和每刻 10 格。 */
public final class Veins {
    static final SimpleChannel WIRE=NetworkRegistry.newSimpleChannel(new ResourceLocation(FieldTools.ID,"vein"),()->"1","1"::equals,"1"::equals);
    private static final Map<ServerPlayerEntity,Integer> enabled=new WeakHashMap<>();
    private static final Map<ServerPlayerEntity,Job> jobs=new WeakHashMap<>();
    private static final ThreadLocal<Boolean> breaking=ThreadLocal.withInitial(()->false);
    static final class Press {
        final boolean down;
        Press(boolean v){down=v;}
    }
    static final String[] MODES={"disabled","pressed","released","sneak","no_sneak"};
    static final Properties cfg=new Properties();
    static final Path file=net.minecraftforge.fml.loading.FMLPaths.CONFIGDIR.get().resolve("veinminer.properties");
    private static final ThreadLocal<Job> mining=new ThreadLocal<>();
    static void read(){
        VeinSync.cache.clear();
        cfg.clear();if(!Files.isRegularFile(file))return;
        try(java.io.InputStream in=Files.newInputStream(file)){cfg.load(in);}catch(Exception e){System.err.println("无法载入连锁设置 "+e);}
    }
    static void save(){
        VeinSync.cache.clear();
        try(java.io.OutputStream out=Files.newOutputStream(file)){cfg.store(out,"VeinMiner");}catch(Exception e){System.err.println("无法保存连锁设置 "+e);}
    }
    static int reply(CommandSource s,String m){s.func_197030_a(new StringTextComponent(m),false);return 1;}
    static int mode(CommandSource s,String choice)throws com.mojang.brigadier.exceptions.CommandSyntaxException{
        ServerPlayerEntity p=s.func_197035_h();
        CompoundNBT data=p.getPersistentData(),tag=data.func_74775_l("PlayerPersisted");tag.func_74778_a("VeinMode",choice);data.func_218657_a("PlayerPersisted",tag);jobs.remove(p);
        return reply(s,"连锁模式 · "+choice);
    }
    static String help(){
        return "/veinminer mode pressed | released | sneak | no_sneak | disabled  ·  方块上限 "+number(0)+"  半径 "+number(1)+"  每刻 "+number(2)+
            "\n/veinminer blocklist | toollist <类别> add | remove | reset <注册名>    ·    Ctrl + 重音键打开配置";
    }
    static boolean change(String list,String tool,String action,String id){
        if(!id.matches("[a-z0-9_.-]+:[a-z0-9_./-]+")||!Arrays.asList(TOOLS).contains(tool))return false;
        ResourceLocation key=new ResourceLocation(id);
        if(!(list.equals("blocklist")?net.minecraftforge.registries.ForgeRegistries.BLOCKS.containsKey(key):list.equals("toollist")&&net.minecraftforge.registries.ForgeRegistries.ITEMS.containsKey(key)))return false;
        String path=list+"."+tool+"."+id;
        if(action.equals("reset"))cfg.remove(path);
        else if(action.equals("add")||action.equals("remove"))cfg.setProperty(path,action);
        else return false;
        save();return true;
    }
    static int membersPage(CommandSource source,String tool,boolean blocks,int page){
        List<String> ids=members(tool,blocks);
        int max=Math.max(1,(ids.size()+9)/10),start=(Math.min(max,page)-1)*10;
        return reply(source,tool+" · "+ids.size()+" 项 （"+Math.min(max,page)+"/"+max+"）\n"+String.join("、",ids.subList(start,Math.min(start+10,ids.size()))));
    }
    @SubscribeEvent public void commands(net.minecraftforge.event.RegisterCommandsEvent e){
        com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSource> root=Commands.func_197057_a("veinminer").executes(c->reply(c.getSource(),help()));
        root.then(Commands.func_197057_a("help").executes(c->reply(c.getSource(),help())));
        com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSource> mode=Commands.func_197057_a("mode");
        for(String k:MODES)mode.then(Commands.func_197057_a(k).executes(c->mode(c.getSource(),k)));
        mode.then(Commands.func_197057_a("auto").executes(c->mode(c.getSource(),"pressed")));root.then(mode);
        com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSource> client=Commands.func_197057_a("veinminerc");
        for(String k:MODES)client.then(Commands.func_197057_a(k).executes(c->mode(c.getSource(),k)));
        e.getDispatcher().register(client);
        for(int i=0;i<LIMITS.length;i++){
            final int index=i;String str=LIMITS[i];
            root.then(Commands.func_197057_a(str).requires(s->s.func_197034_c(2)).executes(c->reply(c.getSource(),str+" = "+number(index)))
                .then(Commands.func_197056_a("n",IntegerArgumentType.integer(i<2?-1:i==2?1:0,MAX[i])).executes(c->{
                    int n=IntegerArgumentType.getInteger(c,"n");
                    if(n==0&&index<2)return reply(c.getSource(),"请输入正整数或 -1 取消限制");
                    cfg.setProperty(str,""+n);save();return reply(c.getSource(),str+" = "+number(index));
                })));
        }
        for(String k:SWITCHES){
            root.then(Commands.func_197057_a(k).requires(s->s.func_197034_c(2)).then(Commands.func_197056_a("on",BoolArgumentType.bool()).executes(c->{
                cfg.setProperty(k,""+BoolArgumentType.getBool(c,"on"));save();return reply(c.getSource(),k+" = "+toggle(k));
            })));
        }
        for(String list:new String[]{"blocklist","toollist"}){
            com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSource> change=Commands.func_197057_a(list).requires(s->s.func_197034_c(2));
            for(String tool:TOOLS){
                com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSource> cat=Commands.func_197057_a(tool);
                cat.executes(c->membersPage(c.getSource(),tool,list.equals("blocklist"),1));
                cat.then(Commands.func_197057_a("list").executes(c->membersPage(c.getSource(),tool,list.equals("blocklist"),1))
                    .then(Commands.func_197056_a("page",IntegerArgumentType.integer(1)).executes(c->membersPage(c.getSource(),tool,list.equals("blocklist"),IntegerArgumentType.getInteger(c,"page")))));
                for(String action:new String[]{"add","remove","reset"})cat.then(Commands.func_197057_a(action).then(Commands.func_197056_a("id",StringArgumentType.greedyString()).executes(c->{
                    String id=StringArgumentType.getString(c,"id").trim();
                    return reply(c.getSource(),change(list,tool,action,id)?tool+" · "+action+" · "+id:"请输入有效的完整注册名");
                })));
                change.then(cat);
            }
            root.then(change);
        }
        root.then(Commands.func_197057_a("saveconfig").requires(s->s.func_197034_c(2)).executes(c->{save();return reply(c.getSource(),help());}));
        root.then(Commands.func_197057_a("reloadconfig").requires(s->s.func_197034_c(2)).executes(c->{read();return reply(c.getSource(),help());}));
        e.getDispatcher().register(root);
    }
    static void init(){
        read();
        WIRE.registerMessage(0,Press.class,(msg,buf)->buf.writeBoolean(msg.down),buf->new Press(buf.readBoolean()),(msg,context)->{
            NetworkEvent.Context ctx=context.get();
            ServerPlayerEntity p=ctx.getSender();
            if(p!=null) ctx.enqueueWork(()->{
                if(msg.down)enabled.put(p,p.field_70173_aa+60);
                else enabled.remove(p);
            });
            ctx.setPacketHandled(true);
        },Optional.of(NetworkDirection.PLAY_TO_SERVER));
        VeinSync.init();
        MinecraftForge.EVENT_BUS.register(new Veins());
    }
    @SubscribeEvent public void reload(net.minecraftforge.event.TagsUpdatedEvent e){
        VeinSync.cache.clear();
    }

    static boolean allow(ItemStack stack,Block b){return allowed(stack,b);}
    static String choice(ServerPlayerEntity p){
        String mode=p.getPersistentData().func_74775_l("PlayerPersisted").func_74779_i("VeinMode");
        return Arrays.asList(MODES).contains(mode)?mode:cfg.getProperty("preferredMode","pressed");
    }
    static boolean active(ServerPlayerEntity p){
        String mode=choice(p);
        boolean down=enabled.getOrDefault(p,-1)>=p.field_70173_aa;
        return "released".equals(mode)?!down:"sneak".equals(mode)?p.func_225608_bj_():"no_sneak".equals(mode)?!p.func_225608_bj_():"pressed".equals(mode)&&down;
    }
    // 只聚合本次实际采掘在目标格直接生成的无标签普通物品。经验球、带标签物品与特殊实体交还原逻辑。
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public void drops(EntityJoinWorldEvent event){
        Job current=mining.get();
        if(current==null||current.target==null||current.world!=event.getWorld()||event.getEntity().getClass()!=ItemEntity.class)return;
        ItemEntity dropped=(ItemEntity)event.getEntity();
        ItemStack s=dropped.func_92059_d();
        if(!current.target.equals(dropped.func_233580_cy_())||dropped.func_200215_l()!=null||dropped.func_200214_m()!=null||
            s.func_190926_b()||s.func_77942_o()||!s.func_77985_e())return;
        current.collect(s);
        event.setCanceled(true);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public void start(BlockEvent.BreakEvent event){
        if(breaking.get()||!(event.getPlayer() instanceof ServerPlayerEntity))return;
        ServerPlayerEntity p=(ServerPlayerEntity)event.getPlayer();
        if(p.func_175149_v()||p.func_184812_l_())return;
        if(!active(p))return;
        ItemStack tool=p.func_184614_ca();
        BlockState state=event.getState();
        if(!allow(tool,state.func_177230_c())||!state.canHarvestBlock(p.field_70170_p,event.getPos(),p))return;
        jobs.put(p,new Job(p,event.getPos().func_185334_h(),state.func_177230_c(),tool));
    }

    @SubscribeEvent public void logout(PlayerEvent.PlayerLoggedOutEvent event){
        enabled.remove(event.getPlayer()); jobs.remove(event.getPlayer());
    }
    @SubscribeEvent public void tick(TickEvent.PlayerTickEvent event){
        if(event.phase!=TickEvent.Phase.END||!(event.player instanceof ServerPlayerEntity))return;
        ServerPlayerEntity p=(ServerPlayerEntity)event.player;
        Job job=jobs.get(p);
        if(job==null)return;
        try{
            breaking.set(true);
            if(!job.step(p))jobs.remove(p);
        }finally{mining.remove();breaking.remove();job.flush();}
    }
    private static final class Job {
        final World world;
        final BlockPos origin;
        final Block block;
        final ItemStack tool;
        final Deque<BlockPos> queue=new ArrayDeque<>();
        final Set<BlockPos> seen=new HashSet<>();
        int count=1;
        BlockPos target;
        final List<ItemStack> loot=new ArrayList<>();
        final int radius=number(1),limit=number(0),speed=number(2),hunger=number(3),exp=number(4);
        void collect(ItemStack source){
            ItemStack s=source.func_77946_l();
            for(ItemStack old:loot)if(ItemStack.func_179545_c(s,old)&&ItemStack.func_77970_a(s,old)&&old.areCapsCompatible(s)){
                int n=Math.min(s.func_190916_E(),old.func_77976_d()-old.func_190916_E());
                if(n>0){old.func_190917_f(n);s.func_190918_g(n);}
                if(s.func_190926_b())return;
            }
            loot.add(s);
        }
        void flush(){
            for(ItemStack s:loot){
                ItemEntity entity=new ItemEntity(world,origin.func_177958_n()+.5,origin.func_177956_o()+.25,origin.func_177952_p()+.5,s);
                entity.func_174869_p();world.func_217376_c(entity);
            }
            loot.clear();
        }
        boolean resources(ServerPlayerEntity p){
            if(p.func_71024_bL().func_75116_a()<1){p.func_146105_b(new StringTextComponent("连锁采矿停止，饥饿值不足。"),true);return false;}
            if(exp>0&&experience(p)<exp){p.func_146105_b(new StringTextComponent("连锁采矿停止，经验不足。"),true);return false;}
            return true;
        }
        Job(ServerPlayerEntity p,BlockPos pos,Block b,ItemStack stack){
            world=p.field_70170_p; origin=pos;block=b;tool=stack;seen.add(pos);expand(pos);
        }
        void expand(BlockPos p){
            for(int x=-1;x<=1;x++)for(int y=-1;y<=1;y++)for(int z=-1;z<=1;z++){
                BlockPos n=p.func_177982_a(x,y,z);
                if((radius<0||n.func_177951_i(origin)<=radius*radius)&&seen.add(n))queue.addLast(n);
            }
        }
        boolean step(ServerPlayerEntity p){
            if(!active(p)||world!=p.field_70170_p||!p.func_70089_S()||p.func_175149_v()||p.func_184812_l_()||
                origin.func_177951_i(p.func_233580_cy_())>400||!world.func_175667_e(origin)||
                world.func_180495_p(origin).func_177230_c()==block)return false;
            int processed=0,scanned=0;
            while(!queue.isEmpty()&&processed<speed&&(limit<0||count<limit)&&scanned++<Math.max(256,speed*32)){
                if(p.func_184614_ca()!=tool||tool.func_190926_b()&&!toggle("allTools"))return false;
                BlockPos target=queue.removeFirst();
                if(!world.func_175667_e(target)||!world.func_175660_a(p,target))continue;
                BlockState state=world.func_180495_p(target);
                if(!same(block,state.func_177230_c())||!allow(tool,state.func_177230_c())||!state.canHarvestBlock(world,target,p))continue;
                if(!resources(p))return false;
                // 让 Forge 原生采掘流程执行保护事件、掉落、附魔、经验与耐久结算。
                boolean success;
                try{this.target=target;mining.set(this);success=p.field_71134_c.func_180237_b(target);}
                finally{this.target=null;mining.remove();}
                if(success&&world.func_180495_p(target).func_177230_c()!=state.func_177230_c()){
                    if(hunger>0)p.func_71020_j(hunger*.025f);
                    if(exp>0)p.func_195068_e(-exp);
                    processed++;count++;expand(target);
                }
            }
            return !queue.isEmpty()&&(limit<0||count<limit);
        }
    }
}

from pathlib import Path
w=Path(__file__).parent
def patch(f,*pairs):
 p=w/'b/ports'/f;t=(w/'baseline05/b/ports'/f).read_text('utf-8-sig')
 for a,b in pairs:
  assert a in t,a
  t=t.replace(a,b)
 p.write_text(t,encoding='utf8')
patch('src/jurassic/flight/Flight.java',('        int keys,validUntil,steps;', '''        final net.minecraft.inventory.Inventory hold=new net.minecraft.inventory.Inventory(9){
            @Override public boolean func_70300_a(PlayerEntity p){return Ship.this.func_70089_S()&&p.func_70068_e(Ship.this)<=64;}
        };
        int keys,validUntil,steps;'''),('damage=n.func_74760_g("Damage");','damage=n.func_74760_g("Damage");hold.func_70486_a(n.func_150295_c("Cargo",10));'),('n.func_74776_a("Damage",damage);','n.func_74776_a("Damage",damage);n.func_218657_a("Cargo",hold.func_70487_g());'),('return !func_184207_aI();','return func_184188_bt().size()<2 &&(p instanceof PlayerEntity?pilot()==null:p instanceof net.minecraft.entity.passive.AnimalEntity&&p.func_213311_cf()<1&&!animal());'),('Entity pilot(){return func_184188_bt().isEmpty()?null:func_184188_bt().get(0);}', '''Entity pilot(){for(Entity e:func_184188_bt())if(e instanceof PlayerEntity)return e;return null;}
        boolean animal(){for(Entity e:func_184188_bt())if(e instanceof net.minecraft.entity.passive.AnimalEntity)return true;return false;}
        @Override public void func_184232_k(Entity e){
            if(!func_184196_w(e))return;
            double off=e instanceof PlayerEntity?.1:-.55;
            double a=Math.toRadians(field_70177_z);e.func_70107_b(func_226277_ct_()-off*Math.sin(a),func_226278_cu_()+func_70042_X()+e.func_70033_W(),func_226281_cx_()+off*Math.cos(a));
        }
        void spill(){if(drops())net.minecraft.inventory.InventoryHelper.func_180175_a(field_70170_p,func_233580_cy_(),hold);hold.func_174888_l();}'''),('if(p.func_225608_bj_()||func_184207_aI()||p.func_175149_v())return ActionResultType.PASS;', '''if(p.func_175149_v())return ActionResultType.PASS;
            if(p.func_225608_bj_()){
                if(!field_70170_p.field_72995_K){
                    for(Entity e:func_184188_bt())if(e instanceof net.minecraft.entity.passive.AnimalEntity){e.func_184210_p();return ActionResultType.CONSUME;}
                    for(net.minecraft.entity.passive.AnimalEntity pet:field_70170_p.func_175647_a(net.minecraft.entity.passive.AnimalEntity.class,func_174813_aQ().func_186662_g(4),a->a.func_110166_bE()==p&&a.func_213311_cf()<1&&!a.func_184218_aH())){
                        if(pet.func_184220_m(this)){pet.func_110160_i(true,true);return ActionResultType.CONSUME;}
                    }
                    p.func_213829_a(new net.minecraft.inventory.container.SimpleNamedContainerProvider((id,inv,owner)->new net.minecraft.inventory.container.ChestContainer(net.minecraft.inventory.container.ContainerType.field_221507_a,id,inv,hold,1),new StringTextComponent("飞艇货舱")));
                }
                return ActionResultType.SUCCESS;
            }
            if(pilot()!=null)return ActionResultType.PASS;'''),('if(!creative&&drops())','spill();if(!creative&&drops())'),('award(pilot(),lava?', 'spill();award(pilot(),lava?'))
patch('src/jurassic/field/Veins.java',('import java.util.*;', '''import java.util.*;
import net.minecraft.command.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.text.StringTextComponent;
import com.mojang.brigadier.arguments.*;
import java.nio.file.*;'''),('    static void init(){', '''    static final String[] MODES={"disabled","pressed","released","sneak","no_sneak"};
    static final Properties cfg=new Properties();
    static final Path file=net.minecraftforge.fml.loading.FMLPaths.CONFIGDIR.get().resolve("veinminer.properties");
    static int value(String k,int def,int max){
        try{return Math.max(1,Math.min(max,Integer.parseInt(cfg.getProperty(k,""+def))));}catch(Exception e){return def;}
    }
    static void read(){
        cfg.clear();if(!Files.isRegularFile(file))return;
        try(java.io.InputStream in=Files.newInputStream(file)){cfg.load(in);}catch(Exception e){System.err.println("无法载入连锁设置 "+e);}
    }
    static void save(){
        try(java.io.OutputStream out=Files.newOutputStream(file)){cfg.store(out,"VeinMiner");}catch(Exception e){System.err.println("无法保存连锁设置 "+e);}
    }
    static int reply(CommandSource s,String m){s.func_197030_a(new StringTextComponent(m),false);return 1;}
    static int mode(CommandSource s,String choice)throws com.mojang.brigadier.exceptions.CommandSyntaxException{
        ServerPlayerEntity p=s.func_197035_h();
        p.getPersistentData().func_190925_c("PlayerPersisted").func_74778_a("VeinMode",choice);jobs.remove(p);
        return reply(s,"连锁模式 · "+choice);
    }
    static String help(){return "/veinminer mode pressed | released | sneak | no_sneak | disabled  ·  方块上限 "+value("blocklimit",101,4096)+"  半径 "+value("radius",20,64)+"  每刻 "+value("per_tick",10,100);}
    @SubscribeEvent public void commands(net.minecraftforge.event.RegisterCommandsEvent e){
        com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSource> root=Commands.func_197057_a("veinminer").executes(c->reply(c.getSource(),help()));
        root.then(Commands.func_197057_a("help").executes(c->reply(c.getSource(),help())));
        com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSource> mode=Commands.func_197057_a("mode");
        for(String k:MODES)mode.then(Commands.func_197057_a(k).executes(c->mode(c.getSource(),k)));
        mode.then(Commands.func_197057_a("auto").executes(c->mode(c.getSource(),"pressed")));root.then(mode);
        for(String str:new String[]{"radius","blocklimit","per_tick"}){
            final int max=str.equals("radius")?64:str.equals("per_tick")?100:4096;
            root.then(Commands.func_197057_a(str).requires(s->s.func_197034_c(2)).then(Commands.func_197056_a("n",IntegerArgumentType.integer(1,max)).executes(c->{
                cfg.setProperty(str,""+IntegerArgumentType.getInteger(c,"n"));save();return reply(c.getSource(),help());
            })));
        }
        for(String list:new String[]{"blocklist","toollist"}){
            com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSource> change=Commands.func_197057_a(list).requires(s->s.func_197034_c(2));
            for(String tool:new String[]{"pickaxe","axe","shovel","hoe","shears"}){
                com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSource> cat=Commands.func_197057_a(tool);
                for(String action:new String[]{"add","remove"})cat.then(Commands.func_197057_a(action).then(Commands.func_197056_a("id",StringArgumentType.greedyString()).executes(c->{
                    String id=StringArgumentType.getString(c,"id").trim();if(!id.matches("[a-z0-9_.-]+:[a-z0-9_./-]+"))return reply(c.getSource(),"请输入完整注册名");
                    ResourceLocation key=new ResourceLocation(id);
                    if(!(list.equals("blocklist")?net.minecraftforge.registries.ForgeRegistries.BLOCKS.containsKey(key):net.minecraftforge.registries.ForgeRegistries.ITEMS.containsKey(key)))return reply(c.getSource(),"注册名不存在");
                    cfg.setProperty(list+"."+tool+"."+id,action);save();return reply(c.getSource(),tool+" · "+action+" · "+id);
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
        read();'''),('    static boolean allow(ItemStack stack,Block b){','''    static boolean allow(ItemStack stack,Block b){
        if(stack.func_190926_b())return false;
        Item it=stack.func_77973_b();Set<ToolType> set=stack.getToolTypes();
        String cat=it instanceof PickaxeItem||set.contains(ToolType.PICKAXE)?"pickaxe":it instanceof AxeItem||set.contains(ToolType.AXE)?"axe":it instanceof ShovelItem||set.contains(ToolType.SHOVEL)?"shovel":it instanceof HoeItem||set.contains(ToolType.HOE)?"hoe":it instanceof ShearsItem?"shears":"";
        for(String k:new String[]{"pickaxe","axe","shovel","hoe","shears"}){
            String choice=cfg.getProperty("toollist."+k+"."+it.getRegistryName());
            if("add".equals(choice)){cat=k;break;}
            if("remove".equals(choice)&&cat.equals(k))return false;
        }
        if(cat.isEmpty())return false;
        String change=cfg.getProperty("blocklist."+cat+"."+b.getRegistryName());
        if(change!=null)return "add".equals(change);
        if("add".equals(cfg.getProperty("toollist."+cat+"."+it.getRegistryName()))){
            if(cat.equals("pickaxe"))return Tags.Blocks.ORES.func_230235_a_(b);
            if(cat.equals("axe"))return BlockTags.field_200031_h.func_230235_a_(b);
        }
        return standard(stack,b);
    }
    static boolean standard(ItemStack stack,Block b){'''),('if(p.func_175149_v()||p.func_184812_l_()||enabled.getOrDefault(p,-1)<p.field_70173_aa)return;', '''if(p.func_175149_v()||p.func_184812_l_())return;
        String mode=p.getPersistentData().func_74775_l("PlayerPersisted").func_74779_i("VeinMode");
        boolean down=enabled.getOrDefault(p,-1)>=p.field_70173_aa;
        boolean active="released".equals(mode)?!down:"sneak".equals(mode)?p.func_225608_bj_():"no_sneak".equals(mode)?!p.func_225608_bj_():"disabled".equals(mode)?false:down;
        if(!active)return;'''),('int count=1;','int count=1;\n        final int radius=value("radius",20,64),limit=value("blocklimit",101,4096),speed=value("per_tick",10,100);'),('func_177951_i(origin)<=400','func_177951_i(origin)<=radius*radius'),('processed<10&&count<101','processed<speed&&count<limit'),('!queue.isEmpty()&&count<101','!queue.isEmpty()&&count<limit'),('p.getPersistentData().func_190925_c("PlayerPersisted").func_74778_a("VeinMode",choice);','CompoundNBT data=p.getPersistentData(),tag=data.func_74775_l("PlayerPersisted");tag.func_74778_a("VeinMode",choice);data.func_218657_a("PlayerPersisted",tag);'))
patch('src/jurassic/field/VeinKey.java',('    static void tick(TickEvent.ClientTickEvent e){','''    static final class Menu extends net.minecraft.client.gui.screen.Screen {
        Menu(){super(new net.minecraft.util.text.StringTextComponent("连锁采矿模式"));}
        @Override protected void func_231160_c_(){
            int i=0;for(String title:new String[]{"关闭","按住启用","松开启用","潜行启用","非潜行启用"}){
                final String mode=Veins.MODES[i];
                func_230480_a_(new net.minecraft.client.gui.widget.button.Button(field_230708_k_/2-76,field_230709_l_/2-56+23*i++,152,20,new net.minecraft.util.text.StringTextComponent(title),b->{
                    field_230706_i_.field_71439_g.func_71165_d("/veinminer mode "+mode);field_230706_i_.func_147108_a(null);
                }));
            }
        }
        @Override public void func_230430_a_(com.mojang.blaze3d.matrix.MatrixStack m,int x,int y,float t){func_230446_a_(m);super.func_230430_a_(m,x,y,t);}
    }
    static void tick(TickEvent.ClientTickEvent e){'''),('        if(now!=last','''        if(now&&!last&&net.minecraft.client.gui.screen.Screen.func_231172_r_()){minecraft.func_147108_a(new Menu());now=false;}
        if(now!=last'''))



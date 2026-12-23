from upgrade6 import patch
patch('a/ports/Binoculars.java',('import java.util.*;','''import java.util.*;
import net.minecraftforge.fml.network.*;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.button.Button;
import com.mojang.blaze3d.matrix.MatrixStack;'''),('    public Binoculars(){','''    static final net.minecraftforge.fml.network.simple.SimpleChannel WIRE=NetworkRegistry.newSimpleChannel(new ResourceLocation("binocular","book"),()->"1","1"::equals,"1"::equals);
    static final class Request{
        int action;
        Request(int a){action=a;}
    }
    static ItemStack lens(PlayerEntity p){
        return p.func_184614_ca().func_77973_b() instanceof Lens?p.func_184614_ca():p.func_184592_cb();
    }
    static String dimension(PlayerEntity p){return p.field_70170_p.func_234923_W_().func_240901_a_().toString();}
    static List<Long> list(PlayerEntity p){
        ArrayList<Long> rows=new ArrayList<>();ItemStack s=lens(p);
        if(s.func_77973_b() instanceof Lens &&s.func_77978_p()!=null){
            for(long v:s.func_77978_p().func_74775_l("Markers").func_197645_o(dimension(p)))if(rows.size()<6)rows.add(v);
        }
        return rows;
    }
    static void handle(ServerPlayerEntity p,int action){
        ItemStack tool=lens(p);
        if(!(tool.func_77973_b() instanceof Lens)||!p.func_70089_S()||p.func_175149_v())return;
        List<Long> data=list(p);World w=p.field_70170_p;
        if(action==0){
            RayTraceResult hit=p.func_213324_a(256,1,false);
            if(!(hit instanceof BlockRayTraceResult)||hit.func_216346_c()!=RayTraceResult.Type.BLOCK)return;
            Long point=((BlockRayTraceResult)hit).func_216350_a().func_218275_a();
            if(!data.remove(point)){data.add(0,point);if(data.size()>6)data.remove(6);}
        }else if(action>=1&&action<=data.size()){
            BlockPos point=BlockPos.func_218283_e(data.get(action-1));
            // 传送目的地只能来自服务端已记录的当前维度标记。
            if(p.func_184187_bx()!=null||!w.func_175667_e(point)||!w.func_175723_af().func_177746_a(point)
                ||!w.func_175660_a(p,point)||!net.minecraft.block.Block.func_220064_c(w,point)
                ||!w.func_175623_d(point.func_177984_a())||!w.func_175623_d(point.func_177981_b(2))){
                p.func_146105_b(new StringTextComponent("标记位置未加载、不可到达或没有安全落脚点"),true);return;
            }
            p.func_70634_a(point.func_177958_n()+.5,point.func_177956_o()+1.01,point.func_177952_p()+.5);p.field_70143_R=0;return;
        }else if(action>=11&&action<=10+data.size())data.remove(action-11);else return;
        tool.func_190925_c("Markers").func_202168_c(dimension(p),data);
        p.field_71071_by.func_70296_d();
    }
    public Binoculars(){
        WIRE.registerMessage(0,Request.class,(msg,buf)->buf.writeByte(msg.action),buf->new Request(buf.readUnsignedByte()),(msg,s)->{
            NetworkEvent.Context ctx=s.get();ServerPlayerEntity p=ctx.getSender();
            if(p!=null)ctx.enqueueWork(()->handle(p,msg.action));ctx.setPacketHandled(true);
        },Optional.of(NetworkDirection.PLAY_TO_SERVER));'''),('key("mark",80)','key("mark",80),key("book",79)'),('        static void zoom(double delta)', '''        static final class Book extends Screen {
            Book(){super(new StringTextComponent("望远镜标记"));}
            @Override protected void func_231160_c_(){
                int x=field_230708_k_/2,y=Math.max(23,(field_230709_l_-140)/2);
                int i=0;
                for(Long value:list(field_230706_i_.field_71439_g)){
                    final int row=++i;
                    func_230480_a_(new Button(x-118,y,174,20,new StringTextComponent("前往 "+position(BlockPos.func_218283_e(value))),b->send(row)));
                    func_230480_a_(new Button(x+60,y,58,20,new StringTextComponent("移除"),b->send(row+10)));
                    y+=22;
                }
            }
            void send(int row){WIRE.sendToServer(new Request(row));field_230706_i_.func_147108_a(null);}
            @Override public void func_230430_a_(MatrixStack m,int x,int y,float partial){
                func_230446_a_(m);func_238471_a_(m,field_230712_o_,"P 标记目标 · 当前维度最多 6 个 · Esc 返回",field_230708_k_/2,9,0xffe7a2);super.func_230430_a_(m,x,y,partial);
            }
        }
        static void zoom(double delta)'''),('            boolean active=active(p);','''            if(p!=null&&lens(p).func_77973_b() instanceof Lens){
                marks.clear();for(Long v:list(p))marks.addLast(BlockPos.func_218283_e(v));
            }
            boolean active=active(p);'''),('if(!active || mc.field_71462_r!=null)continue;', '''if(i==7&&mc.field_71462_r==null&&p!=null&&lens(p).func_77973_b() instanceof Lens){mc.func_147108_a(new Book());continue;}
                if(!active || mc.field_71462_r!=null)continue;'''),('if(!marks.remove(pos)){if(marks.size()>=6)marks.removeLast();marks.addFirst(pos);}', 'WIRE.sendToServer(new Request(0));'))
patch('a/ports/Durability.java',('ClientRegistry.registerKeyBinding(Display.toggle)','{ClientRegistry.registerKeyBinding(Display.toggle);Display.load();}'),('        static boolean visible=true;', '''        static boolean visible=true;
        static int corner=0,color=7,fade=10;
        static final java.nio.file.Path file=net.minecraftforge.fml.loading.FMLPaths.CONFIGDIR.get().resolve("durabilityshow.properties");
        static void load(){
            if(!java.nio.file.Files.isRegularFile(file))return;
            Properties p=new Properties();
            try(java.io.InputStream in=java.nio.file.Files.newInputStream(file)){
                p.load(in);corner=Integer.parseInt(p.getProperty("position","0"))&3;color=Integer.parseInt(p.getProperty("tooltip","7"))&15;
                visible=Boolean.parseBoolean(p.getProperty("visible","true"));
            }catch(Exception e){System.err.println("耐久设置读取失败 "+e);}
        }
        static void store(){
            Properties p=new Properties();p.setProperty("position",""+corner);p.setProperty("tooltip",""+color);p.setProperty("visible",""+visible);
            try(java.io.OutputStream out=java.nio.file.Files.newOutputStream(file)){p.store(out,"Durability Show");}catch(Exception e){System.err.println("耐久设置保存失败 "+e);}
        }
        static final class Panel extends net.minecraft.client.gui.screen.Screen{
            Panel(){super(new StringTextComponent("耐久显示设置"));}
            @Override protected void func_231160_c_(){
                int x=field_230708_k_/2-92,y=field_230709_l_/2-30;
                func_230480_a_(new net.minecraft.client.gui.widget.button.Button(x,y,184,20,new StringTextComponent("显示位置 · "+new String[]{"右下","左下","右上","左上"}[corner]),b->{corner=(corner+1)%4;store();field_230706_i_.func_147108_a(new Panel());}));
                func_230480_a_(new net.minecraft.client.gui.widget.button.Button(x,y+23,184,20,new StringTextComponent("§"+Integer.toHexString(color)+"提示颜色 · "+color),b->{color=(color+1)%16;store();field_230706_i_.func_147108_a(new Panel());}));
                func_230480_a_(new net.minecraft.client.gui.widget.button.Button(x,y+46,184,20,new StringTextComponent("完成"),b->field_230706_i_.func_147108_a(null)));
            }
            @Override public void func_230430_a_(com.mojang.blaze3d.matrix.MatrixStack m,int x,int y,float t){func_230446_a_(m);super.func_230430_a_(m,x,y,t);}
        }'''),('if(event.phase==TickEvent.Phase.END) while(toggle.func_151468_f()) visible=!visible;', '''if(event.phase!=TickEvent.Phase.END)return;
            while(toggle.func_151468_f()){
                if(net.minecraft.client.gui.screen.Screen.func_231173_s_())Minecraft.func_71410_x().func_147108_a(new Panel());
                else {visible=!visible;store();}
            }
            fade=Math.max(0,Math.min(10,fade+(visible?1:-1)));'''),('new TranslationTextComponent("durabilityshow.info",remaining(s),s.func_77958_k())','new StringTextComponent("§"+Integer.toHexString(color)+new TranslationTextComponent("durabilityshow.info",remaining(s),s.func_77958_k()).getString().replace("§7",""))'),('if (!visible ||','if (fade==0 ||'),('int x=e.getWindow().func_198107_o()-19,y=e.getWindow().func_198087_p()-20;', '''boolean left=(corner&1)!=0,top=(corner&2)!=0;
            int x=left?4:e.getWindow().func_198107_o()-19,y=top?6:e.getWindow().func_198087_p()-20;
            x+=(left?-1:1)*6*(10-fade);'''),('text,x-3-mc.field_71466_p.func_78256_a(text),y+4,color','text,left?x+19:x-3-mc.field_71466_p.func_78256_a(text),y+4,color|((fade*25)<<24)'),('y-=18;','y+=top?18:-18;'))
patch('a/ports/build.py',("('mark','标记或取消目标','Toggle marker')","('mark','标记或取消目标','Toggle marker'),('book','望远镜标记列表','Waypoints')"),("按住右键观察，滚轮调整倍率","右键观察，滚轮变焦，P 标记，O 打开列表"),("显隐装备耐久度","显隐耐久度，Shift 组合打开设置"),("'-J-Dfile.encoding=UTF-8'","'-J-Duser.language=en','-J-Dfile.encoding=UTF-8'"))


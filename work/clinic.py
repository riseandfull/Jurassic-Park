from pathlib import Path
f=Path('work/a/ports/Cyberware.java')
s=f.read_text("utf-8-sig")
a=s.index("    static void network()")
s=s[:a]+'''    static final class PanelData {
        final BlockPos pos;final CompoundNBT parts;
        PanelData(BlockPos pos,CompoundNBT parts){this.pos=pos;this.parts=parts;}
    }
    static final class Uninstall {
        final BlockPos pos;final int index;final String key;
        Uninstall(BlockPos pos,int index,String key){this.pos=pos;this.index=index;this.key=key;}
    }
    static void uninstall(PlayerEntity p,CompoundNBT d,int index,String key){
        int n=d.func_74762_e("count");
        if(index<0||index>=n||!key.equals(d.func_74779_i("slot"+index))||!PARTS.containsKey(key)||!has(d,key))return;
        if(key.equals("cybereyes"))for(String other:PARTS.keySet())if(eyeUpgrade(other)&&has(d,other)){
            p.func_146105_b(new StringTextComponent("请先卸下机械眼的附属部件"),true);return;
        }
        d.func_82580_o("part_"+key);
        for(int i=index;i<n-1;i++)d.func_74778_a("slot"+i,d.func_74779_i("slot"+(i+1)));
        d.func_82580_o("slot"+(n-1));d.func_74768_a("count",n-1);change(d,0);
        ItemStack part=new ItemStack(PARTS.get(key).get());
        if(!p.func_191521_c(part))p.func_71019_a(part,false);
    }
    static void operate(ServerPlayerEntity p,Uninstall r){
        if(p==null||!p.func_70089_S()||p.func_175149_v()||p.field_71070_bA!=p.field_71069_bz)return;
        BlockPos pos=r.pos;World w=p.field_70170_p;
        if(p.func_70092_e(pos.func_177958_n()+.5,pos.func_177956_o()+.5,pos.func_177952_p()+.5)>36||!w.func_175667_e(pos)||!w.func_175660_a(p,pos))return;
        Block block=w.func_180495_p(pos).func_177230_c();
        if(block!=ROBOT.get()&&block!=CHAMBER.get())return;
        Block needed=block==ROBOT.get()?CHAMBER.get():ROBOT.get();
        for(Direction side:Direction.values())if(w.func_180495_p(pos.func_177972_a(side)).func_177230_c()==needed){
            CompoundNBT d=data(p,true);
            uninstall(p,d,r.index,r.key);sync(p,d);show(p,d);return;
        }
    }
    static final class Panel extends net.minecraft.client.gui.screen.Screen {
        final PanelData info;int page=0;
        Panel(PanelData m){super(new StringTextComponent("义体手术台"));info=m;}
        static void open(PanelData m){net.minecraft.client.Minecraft.func_71410_x().func_147108_a(new Panel(m));}
        @Override protected void func_231160_c_(){
            int x=field_230708_k_/2,y=field_230709_l_/2-54;
            int n=info.parts.func_74762_e("count");
            for(int i=0;i<10&&page*10+i<n;i++){
                final int index=page*10+i;String key=info.parts.func_74779_i("slot"+index);
                if(!PARTS.containsKey(key))continue;
                ITextComponent label=new StringTextComponent("卸下 · ").func_230529_a_(new ItemStack(PARTS.get(key).get()).func_200301_q());
                func_230480_a_(new net.minecraft.client.gui.widget.button.Button(x-150+i%2*152,y+i/2*22,148,20,label,b->{
                    CHANNEL.sendToServer(new Uninstall(info.pos,index,key));field_230706_i_.func_147108_a(null);
                }));
            }
            if(page>0)func_230480_a_(new net.minecraft.client.gui.widget.button.Button(x-108,y+116,68,20,new StringTextComponent("上一页"),b->flip(-1)));
            if((page+1)*10<n)func_230480_a_(new net.minecraft.client.gui.widget.button.Button(x+40,y+116,68,20,new StringTextComponent("下一页"),b->flip(1)));
            func_230480_a_(new net.minecraft.client.gui.widget.button.Button(x-34,y+116,68,20,new StringTextComponent("关闭"),b->field_230706_i_.func_147108_a(null)));
        }
        void flip(int dir){Panel panel=new Panel(info);panel.page=page+dir;field_230706_i_.func_147108_a(panel);}
        @Override public void func_230430_a_(com.mojang.blaze3d.matrix.MatrixStack m,int x,int y,float partial){
            func_230446_a_(m);CompoundNBT d=info.parts;
            func_238471_a_(m,field_230712_o_,"义体手术台   精华 "+essence(d)+"   电量 "+power(d)+"/"+capacity(d),field_230708_k_/2,field_230709_l_/2-88,0xffe7a2);
            func_238471_a_(m,field_230712_o_,d.func_74762_e("count")==0?"尚未安装义体，请手持部件右键手术台":"选择部件即可卸下并回收",field_230708_k_/2,field_230709_l_/2-71,0xffffff);
            super.func_230430_a_(m,x,y,partial);
        }
    }
    static void network(){
        CHANNEL.registerMessage(2,PanelData.class,(m,b)->{b.func_179255_a(m.pos);b.func_150786_a(m.parts);},b->new PanelData(b.func_179259_c(),b.func_150793_b()),(m,src)->{
            net.minecraftforge.fml.network.NetworkEvent.Context ctx=src.get();
            ctx.enqueueWork(()->Panel.open(m));ctx.setPacketHandled(true);
        },Optional.of(net.minecraftforge.fml.network.NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(3,Uninstall.class,(m,b)->{b.func_179255_a(m.pos);b.writeInt(m.index);b.func_180714_a(m.key);},b->new Uninstall(b.func_179259_c(),b.readInt(),b.func_150789_c(64)),(m,src)->{
            net.minecraftforge.fml.network.NetworkEvent.Context ctx=src.get();
            ctx.enqueueWork(()->operate(ctx.getSender(),m));ctx.setPacketHandled(true);
        },Optional.of(net.minecraftforge.fml.network.NetworkDirection.PLAY_TO_SERVER));
''' + s[s.index('        CHANNEL.registerMessage(0',a):]
a=s.index("                if(PARTS.containsKey(key)){",s.index('String key=d.func_74779_i("slot"+(n-1))'))
b=s.index("            sync(p,d);show(p,d);",a)
s=s[:a]+'''                uninstall(p,d,n-1,key);
            }else if(held.func_190926_b()&&p instanceof ServerPlayerEntity){
                CHANNEL.send(net.minecraftforge.fml.network.PacketDistributor.PLAYER.with(()->(ServerPlayerEntity)p),new PanelData(pos,d.func_74737_b()));return ActionResultType.SUCCESS;
            }
'''+s[b:]
f.write_text(s,encoding='utf8')
f=Path('work/a/ports/build.py')
f.write_text(f.read_text('utf-8-sig').replace('重写操作、供电及效果，未恢复旧版器官移除、人体模型、独立手术界面及跨模组 API。','手术面板可指定卸载义体。重写供电及效果，未恢复原生器官移除、人体模型及跨模组 API。'),encoding='utf8')
f=Path('work/b/ports/src/jurassic/flight/Flight.java')
s=f.read_text('utf-8-sig').replace('hold.func_70486_a(n.func_150295_c("Cargo",10));','''hold.func_174888_l();
            if(n.func_74764_b("Cargo"))hold.func_70486_a(n.func_150295_c("Cargo",10));
            else for(int i=0;i<9;i++)if(n.func_74764_b("Cargo"+i))hold.func_70299_a(i,ItemStack.func_199557_a(n.func_74775_l("Cargo"+i)));''').replace('n.func_218657_a("Cargo",hold.func_70487_g());','''for(int i=0;i<9;i++)if(!hold.func_70301_a(i).func_190926_b())n.func_218657_a("Cargo"+i,hold.func_70301_a(i).func_77955_b(new CompoundNBT()));''')
f.write_text(s,encoding="utf8")

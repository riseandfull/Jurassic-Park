from pathlib import Path
p=Path("work/a/ports/Drones.java")
s=p.read_text("utf-8-sig")
def patch(a,b):
 global s
 assert a in s,a
 s=s.replace(a,b,1)
patch("if(p.func_225608_bj_())d.mode=4;",'''if(p.func_184592_cb().func_77973_b()==Items.field_151121_aF){
                        d.route(p,null);return new ActionResult<>(ActionResultType.SUCCESS,s);
                    }
                    d.cursor=-1;
                    if(p.func_225608_bj_())d.mode=4;''')
patch("if(p.func_225608_bj_()){\n                        d.base=",'''if(p.func_184592_cb().func_77973_b()==Items.field_151121_aF){
                        d.route(p,c.func_195995_a());return ActionResultType.SUCCESS;
                    }
                    d.cursor=-1;
                    if(p.func_225608_bj_()){
                        d.base=''')
patch("        int paint(){",'''        final ArrayList<BlockPos> path=new ArrayList<>();
        int cursor=-1;
        void route(PlayerEntity p,BlockPos point){
            if(!has("path")){
                p.func_146105_b(new StringTextComponent("请先装上路径或移动模块"),true);return;
            }
            mode=0;cursor=-1;
            if(point==null){
                if(p.func_225608_bj_())path.clear();
                else if(!path.isEmpty()){cursor=0;target=path.get(0);mode=3;}
            }else if(p.func_225608_bj_()){
                if(!path.isEmpty())path.remove(path.size()-1);
            }else if(path.size()<32)path.add(point);
            p.func_146105_b(new StringTextComponent((cursor<0?"已记录 ":"开始巡航 ")+path.size()+" / 32 个航点"),true);
        }
        void next(){
            if(++cursor>=path.size()){cursor=-1;mode=0;target=null;}
            else target=path.get(cursor);
        }
        int paint(){''')
patch('Math.floorMod(value,6)','(value&0x1000000)!=0?value&0x1ffffff:Math.floorMod(value,6)')
patch('if(target!=null)tag.func_74772_a', '''tag.func_197644_a("route",path.stream().mapToLong(BlockPos::func_218275_a).toArray());
            tag.func_74768_a("cursor",cursor);
            if(target!=null)tag.func_74772_a''')
patch('if(tag.func_74764_b("target"))target=', '''path.clear();
            for(long point:tag.func_197645_o("route"))if(path.size()<32)path.add(BlockPos.func_218283_e(point));
            cursor=tag.func_74762_e("cursor");
            if(cursor<0||cursor>=path.size()||mode!=3)cursor=-1;
            if(tag.func_74764_b("target"))target=''')
patch('if(!available())mode=0;', '''if(!available()||cursor>=0&&!has("path")){mode=0;cursor=-1;}''')
patch('if(it==PAINT.get())color(paint()+1);','''if(it==PAINT.get()){
                Item dye=p.func_184592_cb().func_77973_b();
                String label=s.func_200301_q().getString().trim();
                if(label.matches("#[a-fA-F0-9]{6}"))color(0x1000000|Integer.parseInt(label.substring(1),16));
                else if(dye instanceof DyeItem)color(0x1000000|((DyeItem)dye).func_195962_g().func_196060_f());
                else color(paint()>=6?0:paint()+1);
            }''')
patch('if(has("return") && battery<CAPACITY[level]/10)mode=4;', 'if(has("return") && battery<CAPACITY[level]/10){cursor=-1;mode=4;}')
patch('if(rank("mine")>0 && tick%', 'if(cursor>=0)next();\n                        else if(rank("mine")>0 && tick%')
patch('        View(EntityRendererManager mgr)', '''        final net.minecraft.client.renderer.model.ModelRenderer shell=new net.minecraft.client.renderer.model.ModelRenderer(64,64,0,0).func_228300_a_(-8,-8,-8,16,16,16);
        final ResourceLocation white=new ResourceLocation("minecraft:textures/block/white_concrete.png");
        void tint(MatrixStack m,IRenderTypeBuffer b,int light,int rgb,float x,float y,float z,float sx,float sy,float sz){
            if(rgb<6){cube(m,b,light,PAINTS[rgb],x,y,z,sx,sy,sz);return;}
            m.func_227860_a_();m.func_227861_a_(x,y,z);m.func_227862_a_(sx,sy,sz);
            shell.func_228309_a_(m,b.getBuffer(RenderType.func_228634_a_(white)),light,655360,((rgb>>16)&255)/255f,((rgb>>8)&255)/255f,(rgb&255)/255f,1);
            m.func_227865_b_();
        }
        View(EntityRendererManager mgr)''')
patch('Block paint=PAINTS[e.paint()],black=', 'int paint=e.paint();Block black=')
s=s.replace('cube(m,b,light,paint,','tint(m,b,light,paint,')
p.write_text(s,encoding="utf8")
p=Path('work/a/ports/build.py')
s=p.read_text('utf-8-sig').replace('简化工作台、路径、涂装及界面','支持 32 个巡航点和 RGB 喷漆，简化工作台和界面')
p.write_text(s,encoding='utf8')

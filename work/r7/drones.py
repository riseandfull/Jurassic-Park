from pathlib import Path
f=Path('work/a/ports/Drones.java')
s=f.read_text(encoding='utf-8-sig')
def swap(a,b):
 global s
 assert a in s,a[:55]
 s=s.replace(a,b)
def clip(a,b,c):
 global s
 i=s.index(a);j=s.index(b,i);s=s[:i]+c+s[j:]
swap('TYPES.register(bus);','TYPES.register(bus);DronesMenu.init(bus);')
clip('            if(!w.field_72995_K)p.func_213829_a(', '            return ActionResultType.SUCCESS;','''            if(!w.field_72995_K&&!p.func_175149_v()&&w.func_175660_a(p,pos))DronesMenu.table(p,pos);
''')
swap('        Aircraft(int level){super("drone");this.level=level;}','''        Aircraft(int level){super("drone");this.level=level;}
        @Override public void func_77624_a(ItemStack s,World w,List<ITextComponent> t,ITooltipFlag f){
            super.func_77624_a(s,w,t,f);
            CompoundNBT tag=s.func_77942_o()?s.func_77978_p().func_74775_l("machine"):new CompoundNBT();
            String line="芯片 "+level+"  核心 "+(tag.func_74764_b("core")?tag.func_74762_e("core"):level)+"  外壳 "+(tag.func_74764_b("casing")?tag.func_74762_e("casing"):level)+"  引擎 "+(tag.func_74764_b("engine")?tag.func_74762_e("engine"):level);
            t.add(new StringTextComponent(line));
        }''')
swap('if(!w.func_175623_d(at))return','if(!w.func_175623_d(at)||!w.func_175660_a(p,at)||!w.func_175723_af().func_177746_a(at)||p.func_175149_v())return')
swap('drone.level=level;drone.hp=HP[level];drone.battery=CAPACITY[level];drone.base=at;','drone.frame.parts(level,level,level,level);drone.base=at;')
swap('drone.base=at;drone.owner=p.func_110124_au();drone.mode=0;', '''else if(item.func_77942_o()&&item.func_77978_p().func_74764_b("Drone Info"))drone.func_70037_a(item.func_77978_p());
                if(item.func_82837_s())drone.frame.title(item.func_200301_q().getString());
                drone.base=at;drone.owner=p.func_110124_au();drone.mode=0;drone.cursor=-1;drone.frame.area=false;drone.frame.sync();''')
swap('                    d.cursor=-1;\n                    if(p.func_225608_bj_())d.mode=4;', '''                    if(p.func_184592_cb().func_77973_b()==Items.field_151148_bJ){DronesMenu.show(p,d,3);return new ActionResult<>(ActionResultType.SUCCESS,s);}
                    d.frame.area=false;d.cursor=-1;
                    if(p.func_225608_bj_())d.mode=4;''')
swap('                    d.cursor=-1;\n                    if(p.func_225608_bj_()){','''                    if(p.func_184592_cb().func_77973_b()==Items.field_151137_ax&&d.rank("mine")>0){
                        d.systems.mark(p,c.func_195995_a(),p.func_225608_bj_());return ActionResultType.SUCCESS;
                    }
                    d.frame.area=false;d.cursor=-1;
                    if(p.func_225608_bj_()){''')
swap('        int level=1,battery=400,mode,viewers;', '''        static final DataParameter<CompoundNBT> STYLE=EntityDataManager.func_187226_a(Copter.class,DataSerializers.field_192734_n);
        final DronesFrame frame=new DronesFrame(this);
        final DronesSystems systems=new DronesSystems(this);
        int level=1,battery=400,mode,viewers;''')
swap('field_70180_af.func_187214_a(CAM,false);','field_70180_af.func_187214_a(CAM,false);field_70180_af.func_187214_a(STYLE,new CompoundNBT());')
swap('mode=0;cursor=-1;\n            if(point==null)','frame.area=false;mode=0;cursor=-1;\n            if(point==null)')
swap('if(++cursor>=path.size()){cursor=-1;mode=0;target=null;}','if(++cursor>=path.size()){if(frame.loop&&!path.isEmpty()){cursor=0;target=path.get(0);}else{cursor=-1;mode=0;target=null;}}')
swap('Math.floorMod(value,6));}', 'Math.floorMod(value,6));frame.mono(paint());}')
swap('if(owner!=null)tag.func_186854_a("owner",owner);','frame.save(tag);if(owner!=null)tag.func_186854_a("owner",owner);')
clip('            level=Math.max(1,Math.min(4,tag.func_74762_e("level")));','            base=BlockPos.func_218283_e', '''            slots.func_174888_l();path.clear();target=null;
            if(tag.func_74764_b("Drone Info")){frame.legacy(tag);return;}
            color(tag.func_74762_e("color"));frame.read(tag);
            battery=Math.max(0,Math.min(frame.capacity(),tag.func_74762_e("charge")));mode=Math.floorMod(tag.func_74762_e("mode"),5);
            hp=Math.max(1,Math.min(frame.health(),tag.func_74760_g("hp")));
''')
swap('if(it instanceof Module && ((Module)it).grade<=level)installed.add(((Module)it).key);','''if(it instanceof Module&&((Module)it).grade<=level){
                    if((frame.off&(1<<i))==0)installed.add(((Module)it).key);
                }else frame.off&=~(1<<i);''')
swap('        }\n        boolean has(String name)', '''            if(rank("mine")==0)frame.area=false;
            frame.sync();
        }
        boolean has(String name)''')
swap('battery,CAPACITY[level],(int)Math.ceil(hp),HP[level]', 'battery,frame.capacity(),(int)Math.ceil(hp),frame.health()')
swap('hp-=amount*(1f-.16f*rank("armor"));','hp-=amount*(1f-.1f*rank("armor"));')
swap('if(!func_70089_S())return;\n            CompoundNBT data=', 'if(!func_70089_S()||viewers!=0)return;\n            CompoundNBT data=')
swap('if(hp<=0){hp=1;pack();}', 'if(hp<=0){hp=1;battery=0;if(viewers==0)pack();}')
swap('s.func_196082_o().func_186854_a("drone",func_110124_au());report(p);','''s.func_196082_o().func_186854_a("drone",func_110124_au());report(p);
                if(p.func_225608_bj_())DronesMenu.show(p,this,3);''')
swap('}else if(it==TOOL.get() && viewers==0)pack();', '''}else if(it==TOOL.get()&&viewers==0){if(p.func_225608_bj_())DronesMenu.show(p,this,1);else pack();}''')
swap('else color(paint()>=6?0:paint()+1);','else if(p.func_225608_bj_())color(paint()>=6?0:paint()+1);else DronesMenu.show(p,this,2);')
clip('            else if(it==Items.field_151137_ax && battery<','            }else if(p.func_225608_bj_() && has("player")', '''            else if(frame.apply(s,p)){frame.sync();report(p);
            }else if(it==Items.field_151160_bD&&s.func_82837_s()){
                frame.title(s.func_200301_q().getString());if(!p.func_184812_l_())s.func_190918_g(1);
''')
clip('            }else p.func_213829_a(new SimpleNamedContainerProvider', '            return ActionResultType.SUCCESS;', '''            }else DronesMenu.show(p,this,1);
''')
clip('                Block under=w.func_180495_p(', '            Vector3d v=Vector3d.field_186680_a;', '''                systems.charge(w);frame.sync();
            }
            if(frame.area&&tick%10==0)systems.seek(w,p);
''')
swap('if(battery<=0)v=', 'if(battery<=0||frame.power==0)v=')
swap('goal=func_213303_ch().func_178787_e(p.func_70040_Z().func_186678_a(2));','goal=func_213303_ch().func_178787_e(systems.steer(p));')
swap('new double[]{0,.25,.5,1,1.5}[level]', 'frame.speed()')
swap('else if(rank("mine")>0 && tick%Math.max(5,25-rank("mine")*5)==0)mine(w,p);','''else if(rank("mine")>0&&tick%Math.max(5,25-rank("mine")*5)==0)mine(w,p);
                        else if(rank("mine")==0)mode=0;''')
swap('if(tick%(20+rank("save")*10)==0)battery=Math.max(0,battery-(mode==0?1:2));','frame.spend(frame.cost(v.func_72433_c()<.005)/20);')
swap('if(tick%20==0)operate(w,p);','''if(tick%20==0)operate(w,p);
                if(frame.autoFight&&has("shooting")&&tick%Math.max(10,40/level)==0)systems.fire(w,p);
                if(frame.area&&tick%10==0)systems.extract(w,p);''')
swap('if(!w.func_175667_e(new BlockPos(func_213303_ch().func_178787_e(v))))','if(!w.func_175667_e(new BlockPos(func_213303_ch().func_178787_e(v)))||!w.func_175723_af().func_177746_a(new BlockPos(func_213303_ch().func_178787_e(v))))')
swap('            BlockState state=w.func_180495_p(target);','''            if(target==null||!w.func_175667_e(target))return;
            BlockState state=w.func_180495_p(target);
            if(frame.area&&!systems.mineable(w,target))return;''')
swap('p.func_195068_e(xp.func_70526_d());xp.func_70106_y();','frame.storedXp=(int)Math.min(Integer.MAX_VALUE,(long)frame.storedXp+xp.func_70526_d());xp.func_70106_y();')
swap('int end=9+level*9;', 'int end=frame.end();')
swap('if(has("deposit") && func_70092_e','if(has("inventory")&&has("deposit") && func_70092_e')
clip('            if(rank("weapon")>0 || has("scan")', '    @Mod.EventBusSubscriber(modid="drones"', '''            systems.scan(w,p);
        }
    }
''')
swap('e.enqueueWork(()->{net.minecraftforge.fml.client.registry.ClientRegistry.registerKeyBinding(Camera.toggle);});', '''e.enqueueWork(()->{net.minecraftforge.fml.client.registry.ClientRegistry.registerKeyBinding(Camera.toggle);DronesScreen.setup();});''')
f.write_text(s,encoding='utf8')

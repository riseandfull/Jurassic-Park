from pathlib import Path
w=Path(__file__).parent
def patch(f,*pairs):
 p=w/f;t=(w/'baseline05'/f).read_text('utf-8-sig')
 for a,b in pairs:
  assert a in t,a
  t=t.replace(a,b)
 p.write_text(t,encoding='utf8')
def jc(f,*pairs):patch('jc/src/'+f+'.java',*pairs)
jc('Genetics',('d.func_70873_a(Math.min(0,d.func_70874_b()+6000));','d.boost=Math.min(960,d.boost+240);'))
jc('Feeding',('int energy,digesting','int water,energy,digesting'),('energy=maximum;','energy=maximum;water=maximum;'),('energy=n.func_74764_b','water=n.func_74764_b("Water")?Math.max(0,Math.min(maximum,n.func_74762_e("Water"))):maximum;\n            energy=n.func_74764_b'),('n.func_74768_a("Energy",energy);','n.func_74768_a("Water",water);n.func_74768_a("Energy",energy);'),('+" · 消化 "+digesting','+" · 水分 "+water+"/"+maximum'),('if(cooldown>0)cooldown--;','''if(!Park.active(d.field_70170_p))return;
            if(d.func_70026_G())water=maximum;else if(water>0)water--;
            if(water<50&&d.field_70173_aa%10==0)d.func_70097_a(DamageSource.field_76366_f,5);
            if(cooldown>0)cooldown--;'''),('boolean hungry(){return (','boolean hungry(){return Park.active(d.field_70170_p)&&('))
jc('Jurassic',('Figures.init();','Jeep.init();Figures.init();'),('e.enqueueWork(()->{','e.enqueueWork(()->{\n            Park.METABOLISM.toString();'),('final Feeding.Appetite appetite;', '''String genes;int boost;
        final Feeding.Appetite appetite;'''),('super.func_70071_h_();appetite.tick();','''int before=func_70874_b();super.func_70071_h_();appetite.tick();
            if(!field_70170_p.field_72995_K&&before<0){
                if(!field_70170_p.func_82736_K().func_223586_b(Park.GROWTH))func_70873_a(before);
                else if(boost>0&&field_70173_aa%8==0){
                    func_70873_a(Math.min(0,func_70874_b()+boost));
                    if(Park.active(field_70170_p))appetite.energy=Math.max(0,appetite.energy-boost/10);
                    boost=Math.max(0,boost-10);
                }
            }'''),('appetite.write(n);','appetite.write(n);n.func_74778_a("Genetics",genes);n.func_74768_a("GrowthSpeedOffset",boost);'),('appetite.read(n);','appetite.read(n);genes=Park.read(n,field_70146_Z);boost=Math.max(0,Math.min(960,n.func_74762_e("GrowthSpeedOffset")));'),('this.k=k; appetite','this.k=k;genes=Park.random(field_70146_Z); field_70714_bg.func_75776_a(2,new Park.Drink(this)); appetite'),('return k.type.get().func_200721_a(w);','''Dino young=k.type.get().func_200721_a(w);
            if(other instanceof Dino){String b=((Dino)other).genes;StringBuilder c=new StringBuilder();for(int i=0;i<10;i++)c.append((field_70146_Z.nextBoolean()?genes:b).charAt(i));young.genes=c.toString();}
            return young;'''),('if(!adult)d.func_70873_a(-24000);','if(!adult)d.func_70873_a(-24000);\n            d.genes=Park.read(c.func_195996_i().func_77978_p(),w.field_73012_v);'))
jc('Client',('for(Kind k:Kind.values())RenderingRegistry','RenderingRegistry.registerEntityRenderingHandler(Jeep.TYPE.get(),Jeep.Render::new);\n        for(Kind k:Kind.values())RenderingRegistry'))
jc('Lab',('Device extends TileEntity','Device extends Bench'),('Device(){super(DEVICE.get());}', '''Device(){super();}
        void reset(){sample=ItemStack.field_190927_a;other=ItemStack.field_190927_a;finish=0;auto=false;}
        ItemStack result(int step){
            Item result=process(sample.func_77973_b(),step,field_145850_b.field_73012_v);
            ItemStack output=result==null?sample:new ItemStack(result);
            if(step==7)Genetics.mark(output,Math.min(100,Genetics.quality(sample)+Genetics.quality(other)));
            if(step==8)output.func_190920_e(2);
            Park.transfer(sample,output,field_145850_b.field_73012_v,step);
            return output;
        }'''),('if(t instanceof Device&&!((Device)t).sample','if(t instanceof Device)net.minecraft.inventory.InventoryHelper.func_180175_a(w,pos,(Device)t);\n                if(t instanceof Device&&!((Device)t).sample'),('if(Genetics.prepare','''if(p.func_225608_bj_()&&input.func_190926_b()){d.open(p);return ActionResultType.CONSUME;}
            if(d.auto){Genetics.tip(p,"自动处理 · 剩余 "+Math.max(0,(d.finish-w.func_82737_E()+19)/20)+" 秒，潜行空手打开容器");return ActionResultType.CONSUME;}
            if(Genetics.prepare'''),('''Item result=process(d.sample.func_77973_b(),step,w.field_73012_v);
                ItemStack output=result==null?d.sample:new ItemStack(result);
                if(step==2)Genetics.mark(output,(1+w.field_73012_v.nextInt(20))*5);
                if(step==7)Genetics.mark(output,Math.min(100,Genetics.quality(d.sample)+Genetics.quality(d.other)));
                if(step==8)output.func_190920_e(2);''','ItemStack output=d.result(step);'),('d.sample=ItemStack.field_190927_a;d.other=ItemStack.field_190927_a;d.finish=0;d.sync();','d.reset();d.sync();'),('+" · 生命 "+Math.round','+" · "+d.genes+" · 生命 "+Math.round'),('恐龙会饥饿，能量过低会受伤。手册右键查看能量，喂食机请布置在附近。','恐龙需要食物和饮水，请预留水池。潜行空手右键实验设备可打开自动加工容器。'),('Paleo(String id){super(AbstractBlock.Properties.func_200945_a(Material.field_151585_k)','Paleo(String id){super(AbstractBlock.Properties.func_200945_a(Material.field_151585_k).func_200944_c()'),('        @Override public boolean func_176473_a','''        @Override public void func_225542_b_(BlockState s,ServerWorld w,BlockPos pos,Random r){
            if(!w.func_82736_K().func_223586_b(Park.SPREAD)||r.nextInt(8)!=0||!w.isAreaLoaded(pos,4))return;
            if(id.endsWith("_sapling")){func_225535_a_(w,r,pos,s);return;}
            int count=0;
            for(int x=-3;x<=3;x++)for(int z=-3;z<=3;z++)if(w.func_180495_p(pos.func_177982_a(x,0,z)).func_177230_c()==this&&++count>=4)return;
            BlockPos to=pos.func_177982_a(r.nextInt(5)-2,0,r.nextInt(5)-2);
            Block ground=w.func_180495_p(to.func_177977_b()).func_177230_c();
            if(w.func_175623_d(to)&&(ground==Blocks.field_150346_d||ground==Blocks.field_196658_i||ground==blocks.get("peat").get()))w.func_175656_a(to,s);
        }
        @Override public boolean func_176473_a'''))
patch('jc/build.py',('0.5.0','0.6.0'),("for k,v in [('en_us',en)",'''name('entity','jeep_wrangler','园区吉普车')
for key,cn in [('car_chassis','汽车底盘'),('car_seats','汽车座椅'),('car_tire','汽车轮胎'),('car_windscreen','挡风玻璃'),('car_engine_system','发动机系统'),('unfinished_car','未完工汽车'),('jeep_wrangler','园区吉普车')]:item(key,cn)
recipe('car_chassis','III/I I/III',{'I':'iron_ingot'})
recipe('car_seats','LWL/LSL/III',{'L':'leather','W':'white_wool','S':'saddle','I':'iron_ingot'})
recipe('car_tire','ISI/SPS/ISI',{'I':'black_dye','S':'slime_ball','P':'piston'},2)
recipe('car_windscreen',' I /IPI/ I ',{'I':'iron_ingot','P':'glass_pane'})
recipe('car_engine_system','BIL/cRC/BpP',{'B':'iron_bars','I':'iron_ingot','L':'lever','c':'clock','C':'compass','R':'repeater','p':'stone_pressure_plate','P':'piston'})
recipe('unfinished_car','SCW/TEI/TTT',{'S':'@car_seats','C':'@car_chassis','W':'@car_windscreen','T':'@car_tire','E':'@car_engine_system','I':'iron_ingot'})
recipe('jeep_wrangler','LRL/TCR/LRL',{'L':'gray_dye','R':'red_dye','T':'@car_tire','C':'@unfinished_car'})
data=pose(A+'models/entities/jeep_wrangler/jeep_wrangler.tbl');data['steps']=1
for bone in data['bones']:bone['frames']*=3
put(A+'poses/jeep_wrangler.json',data)
put(A+'textures/entity/jeep_wrangler.png',z.read(A+'textures/entities/jeep_wrangler/jeep_wrangler.png'))
for key,label in [('dinoMetabolism','恐龙代谢'),('dinoGrowth','恐龙生长'),('plantSpreading','古植物扩散')]:zh['gamerule.'+key]=label
for k,v in [('en_us',en)'''),("'-proc:none'","'-J-Duser.language=en','-proc:none'"))



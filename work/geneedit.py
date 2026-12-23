from pathlib import Path
w=Path(__file__).parent/'jc'
def edit(path,pairs):
 f=w/path;s=f.read_text('utf-8-sig')
 for a,b in pairs:
  assert a in s,a
  s=s.replace(a,b)
 f.write_text(s,encoding='utf8')
edit('src/Genetics.java',[('ItemStack input,int step,World w)','ItemStack input,int step,World w,Hand hand)'),('p.func_184611_a(Hand.MAIN_HAND,d.sample)','p.func_184611_a(hand,d.sample)')])
edit('src/Jurassic.java',[('"incubator"}','"incubator","dna_combinator_hybridizer","cleaning_station"}'),('Lab.init(bus);','Genetics.init();Lab.init(bus);')])
edit('src/LabRenderer.java',[('i<Jurassic.MACHINES.length','i<8'),('if(step>0){','if(step>0&&step<8){')])
edit('src/Lab.java',[
('200,8000};','200,8000,1000,200};'),('"clear_glass"}','"clear_glass","encased_fossil","encased_nest_fossil"}'),
('"头骨 → 化石研磨机', '''"石膏绷带右键包裹矿或巢穴，挖下后放入已注水的清洗站。每桶水可洗 8 次。",
              "头骨 → 化石研磨机'''),
('DNA 测序仪 → DNA 合成仪。','DNA 测序仪（消耗背包中的空白存储光盘）。'),
('"合成 DNA → 胚胎机', '''"用 DNA 组合机合并同种光盘，品质达到 100% 后放入 DNA 合成仪。",
              "合成需在背包中备好空试管和 DNA 基础材料。完成后返还满品质光盘。",
              "合成 DNA → 胚胎机'''),
('int facing;','int facing,water;\n        ItemStack other=ItemStack.field_190927_a;'),
('super.func_189515_b(n);','''super.func_189515_b(n);n.func_74768_a("Water",water);
            if(!other.func_190926_b())n.func_218657_a("Second",other.func_77955_b(new CompoundNBT()));'''),
('super.func_230337_a_(s,n);','''super.func_230337_a_(s,n);water=n.func_74762_e("Water");
            other=ItemStack.func_199557_a(n.func_74775_l("Second"));'''),
('if(step==0&&input','''if(step==8){
            if(input==item("encased_fossil")||input==item("encased_nest_fossil"))return item(Kind.values()[random.nextInt(Kind.values().length)].id+"_skull");
            return null;
        }
        if(step==7){
            for(Kind k:Kind.values())if(input==item(k.id+"_genome"))return input;
            return null;
        }
        if(step==0&&input'''),
('return step==0?','return step==0||step==8?'),
('Block.func_180635_a(w,pos,((Device)t).sample);','''Block.func_180635_a(w,pos,((Device)t).sample);
                if(t instanceof Device&&!((Device)t).other.func_190926_b())Block.func_180635_a(w,pos,((Device)t).other);'''),
('if(d.sample.func_190926_b()){','''if(Genetics.prepare(d,p,input,step,w,hand))return ActionResultType.CONSUME;
            if(d.sample.func_190926_b()){'''),
('d.sample=input.func_77946_l();','''if(!Genetics.cost(p,step))return ActionResultType.CONSUME;
                d.sample=input.func_77946_l();'''),
('d.finish=w.func_82737_E()+TICKS[step];','''if(step==7){
                    d.finish=0;d.sync();Genetics.tip(p,"请放入同种的第二张光盘，空手可取回");return ActionResultType.CONSUME;
                }
                if(step==8)d.water--;
                d.finish=w.func_82737_E()+TICKS[step];'''),
('d.sample=ItemStack.field_190927_a;d.finish=0;d.sync();','''if(step==2)Genetics.mark(output,(1+w.field_73012_v.nextInt(20))*5);
                if(step==7)Genetics.mark(output,Math.min(100,Genetics.quality(d.sample)+Genetics.quality(d.other)));
                if(step==8)output.func_190920_e(2);
                ItemStack original=d.sample;
                d.sample=ItemStack.field_190927_a;d.other=ItemStack.field_190927_a;d.finish=0;d.sync();'''),
('p.func_71019_a(output,false);','''p.func_71019_a(output,false);
                if(step==3&&!p.field_71075_bZ.field_75098_d)Genetics.give(p,original);''')])
edit('build.py',[('0.4.0','0.5.0'),("for k,v in [('en_us',en)",'''block('encased_fossil','包裹的化石','encased_fossil')
block('encased_nest_fossil','包裹的巢穴化石','encased_fossil')
for n,c in [('plaster_and_bandage','石膏绷带'),('gypsum_powder','石膏粉'),('growth_serum','生长血清'),('dna_base_material','DNA 基础材料')]:item(n,c)
recipe('gypsum_powder','G',{'G':'@gypsum_stone'},9)
recipe('plaster_and_bandage','PGP/GWG/PGP',{'G':'@gypsum_powder','W':'white_wool','P':'paper'},9)
recipe('growth_serum','RSM',{'R':'rabbit_foot','S':'@empty_syringe','M':'beef'})
put(D+'recipes/dna_base_material.json',{'type':'minecraft:smelting','ingredient':{'item':'minecraft:ink_sac'},'result':N+'dna_base_material','experience':1,'cookingtime':200})
n='dna_combinator_hybridizer'
block(n,'DNA 组合机',machine=True)
zh['tip.jurassicraft.'+n]='依次放入两张同种的基因组光盘以合并品质'
data=pose(A+'models/block/'+n+'.tbl');data['steps']=1
for bone in data['bones']:bone['frames']*=3
put(A+'poses/'+n+'.json',data)
put(A+'textures/lab/'+n+'.png',z.read(A+'textures/blocks/dna_combinator.png'))
recipe(n,'SCS/IDI/ K ',{'S':'@computer_screen','C':'@basic_circuit','I':'iron_ingot','D':'@hard_drive','K':'@keyboard'})
n='cleaning_station'
name('block',n,'化石清洗站')
put(A+'blockstates/'+n+'.json',{'variants':{'':{'model':N+'block/'+n}}})
put(A+'models/block/'+n+'.json',{'parent':'minecraft:block/cube_bottom_top','textures':{'top':'minecraft:block/cauldron_inner','side':'minecraft:block/cauldron_side','bottom':'minecraft:block/iron_block'}})
put(A+'models/item/'+n+'.json',{'parent':N+'block/'+n});loot(n,[n])
recipe(n,'iii/RGR/IBI',{'i':'iron_ingot','R':'redstone','G':'glass_pane','I':'iron_block','B':'bucket'})
zh['tip.jurassicraft.'+n]='用水桶注水后放入包裹的化石'
for k,v in [('en_us',en)''')])


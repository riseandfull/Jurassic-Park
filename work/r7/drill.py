from pathlib import Path
r=Path('work/a/ports')
p=r/'Drill.java'
t=p.read_text(encoding='utf-8-sig')
def swap(a,b):
 global t
 assert a in t,a
 t=t.replace(a,b)
def replace(a,b,repl):
 global t
 i=t.index(a);j=t.index(b,i+1);t=t[:i]+repl+t[j:]
swap('    public Drill() {','''    static final RegistryObject<DrillBlades> BLADE=BLOCKS.register("drillblades",DrillBlades::new);
    public Drill() {''')
swap('BLOCKS.register(bus);ITEMS.register(bus);TILES.register(bus);','BLOCKS.register(bus);ITEMS.register(bus);TILES.register(bus);DrillPlan.init();DrillMenu.init(bus);')
swap('if(current instanceof Engine && !((Engine)current).moved)InventoryHelper.func_180175_a(w,pos,((Engine)current).box);','''if(current instanceof Engine && !((Engine)current).moved){
                    DrillBlades.move(w,pos,state.func_177229_b(FACING),true,null);
                    InventoryHelper.func_180175_a(w,pos,((Engine)current).box);
                }''')
swap('            if(!HEAD.equals(id))return ActionResultType.PASS;\n','')
swap('                TileEntity tile=w.func_175625_s(pos);','''                Direction forward=state.func_177229_b(FACING);
                BlockPos serverPos=pos;
                if(!HEAD.equals(id))for(int j=0;j<16;j++){
                    serverPos=serverPos.func_177972_a(forward);
                    if(!w.func_175667_e(serverPos)||!(w.func_180495_p(serverPos).func_177230_c() instanceof Segment))return ActionResultType.PASS;
                    if(w.func_180495_p(serverPos).func_177230_c()==HEAD_BLOCK.get())break;
                }
                TileEntity tile=w.func_175625_s(serverPos);''')
swap('if(tile instanceof Engine)((Engine)tile).interact(player);','if(tile instanceof Engine&&((Engine)tile).box.func_70300_a(player)&&w.func_175660_a(player,serverPos))((Engine)tile).interact(player);')
swap('        int fuel,steps,viewers;','''        int fuel,steps,viewers;
        int pages=1;
        DrillPlan plan=new DrillPlan();
        static final int SIZE=1+24*17;''')
swap('new Inventory(54)','new Inventory(SIZE)')
swap('            for(int i=0;i<54;i++){','''            tag.func_218657_a("Plan",plan.save());tag.func_74768_a("Banks",pages);
            for(int i=0;i<SIZE;i++){''')
swap('            for(int i=0;i<54;i++)box.func_70299_a(i,tag.func_74764_b("s"+i)?ItemStack.func_199557_a(tag.func_74775_l("s"+i)):ItemStack.field_190927_a);','''            pages=Math.max(1,Math.min(17,tag.func_74762_e("Banks")));
            plan=new DrillPlan();box.func_174888_l();
            if(tag.func_74764_b("Plan")){
                plan.read(tag.func_74775_l("Plan"));
                for(int i=0;i<SIZE;i++)if(tag.func_74764_b("s"+i))box.func_70299_a(i,ItemStack.func_199557_a(tag.func_74775_l("s"+i)));
            }else{
                // 兼容上一版本的 54 格库存。旧成品分配到多页的成品区，拆掉储物仓后仍可取回溢出物品。
                plan.legacy=true;
                for(int i=0;i<54;i++)if(tag.func_74764_b("s"+i)){
                    int j=i<9?i:13+(i-9)/12*24+(i-9)%12;
                    box.func_70299_a(j,ItemStack.func_199557_a(tag.func_74775_l("s"+i)));
                }
            }''')
swap('                p.func_213829_a(new SimpleNamedContainerProvider((n,inv,user)->ChestContainer.func_216984_b(n,inv,box),new TranslationTextComponent("drill.panel",fuel,steps)));','''                scan();DrillMenu.show(p,this);''')
swap('        void message(PlayerEntity p,String id)', '''        int segments,cost,types;
        void scan(){
            if(field_145850_b==null||func_195044_w().func_177230_c()!=HEAD_BLOCK.get())return;
            Direction direction=func_195044_w().func_177229_b(FACING);
            pages=1;segments=0;types=0;cost=50;
            for(int i=1;i<=16;i++){
                BlockPos q=field_174879_c.func_177967_a(direction,-i);
                if(!field_145850_b.func_175667_e(q))break;
                Block b=field_145850_b.func_180495_p(q).func_177230_c();
                if(!(b instanceof Segment)||b==HEAD_BLOCK.get())break;
                String id=((Segment)b).id;
                if(id.equals("storage"))pages++;
                types|=id.equals("reinforcements")?1:id.equals("decoration")?2:id.equals("incinerator")?4:id.equals("collector")?8:0;
                segments++;cost+=DrillPlan.drag(id);
            }
        }
        int visible(){
            for(int i=SIZE-1;i>24*pages;i--)if(!box.func_70301_a(i).func_190926_b())return 1+(i-1)/24;
            return pages;
        }
        void message(PlayerEntity p,String id)''')
swap('            int cost=50+train.size()*10;','''            scan();
            if(!w.func_175660_a(owner,pos)||!w.func_175723_af().func_177746_a(pos)){stop(owner,"blocked");return;}
            if(train.size()==16){
                BlockPos tail=pos.func_177967_a(dir,-17);
                if(!w.func_175667_e(tail)||w.func_180495_p(tail).func_177230_c() instanceof Segment){stop(owner,"limit");return;}
            }''')
swap('            List<BlockPos> cut=new ArrayList<>();','''            List<BlockPos> cut=new ArrayList<>();''')
swap('b.func_177230_c() instanceof Segment || b.func_185887_b(w,target)<0','b.func_177230_c() instanceof Segment || !canMine(b,w,target)')
swap('                if(b.isAir(w,target))continue;', '''                if(b.isAir(w,target))continue;
                if(b.func_177230_c()==BLADE.get()&&b.func_177229_b(FACING)!=dir){stop(owner,"blocked");return;}''')
swap('if(b.hasTileEntity() || b.func_185887_b(w,target)<0)', 'if(b.hasTileEntity() || !canMine(b,w,target))')
swap('if(b.func_177230_c()==Blocks.field_150355_j || b.func_177230_c()==Blocks.field_150353_l)', 'if(b.func_177230_c()==Blocks.field_150355_j || b.func_177230_c()==Blocks.field_150353_l||b.func_177230_c()==BLADE.get()||b.func_177230_c()==Blocks.field_150357_h)')
swap('            for(int i=0;i<54;i++)after.box.func_70299_a(i,box.func_70301_a(i).func_77946_l());','''            after.plan=plan;after.pages=pages;
            for(int i=0;i<SIZE;i++)if(!box.func_70301_a(i).func_190926_b())after.box.func_70299_a(i,box.func_70301_a(i).func_77946_l());''')
swap('            if(modules.contains("collector"))after.gather(w,next,modules.contains("storage"),modules.contains("incinerator"));','''            DrillBlades.move(w,next,dir,false,owner);
            if(modules.contains("collector"))after.gather(w,next,modules.contains("incinerator"));
            if(modules.contains("incinerator"))after.filter();
            if(!plan.legacy){
                for(int i=0;i<train.size();i++){
                    String part=((Segment)train.get(i).func_177230_c()).id;
                    plan.build(after,w,owner,next.func_177967_a(dir,-i-1),dir,part,pages);
                }
            }else{''')
swap('            w.func_184133_a(null,next,SoundEvents.field_187715_dR,SoundCategory.BLOCKS,.45F,.7F);','''            }
            if(DrillPlan.SOUND.get())w.func_184133_a(null,next,SoundEvents.field_187715_dR,SoundCategory.BLOCKS,.5f,.6f+w.field_73012_v.nextFloat()*.25f);
            if(DrillPlan.SPARK.get())w.func_195598_a(net.minecraft.particles.ParticleTypes.field_197631_x,next.func_177958_n()+.5,next.func_177956_o()+.9,next.func_177952_p()+.5,8,.4,.4,.4,.03);''')
swap('        void gather(ServerWorld w,BlockPos center,boolean extra,boolean filter){','''        boolean canMine(BlockState b,ServerWorld w,BlockPos target){
            return b.func_185887_b(w,target)>=0||b.func_177230_c()==Blocks.field_150357_h&&DrillPlan.BEDROCK.get();
        }
        boolean discard(ItemStack s){
            if(!plan.legacy)return plan.burn(s);
            for(int i=6;i<9;i++){
                ItemStack sample=box.func_70301_a(i);
                if(!sample.func_190926_b()&&sample.func_77969_a(s)&&ItemStack.func_77970_a(sample,s))return true;
            }
            return false;
        }
        void filter(){
            for(int bank=0;bank<pages;bank++)for(int i=13;i<=24;i++){
                int slot=bank*24+i;
                if(discard(box.func_70301_a(slot)))box.func_70304_b(slot);
            }
        }
        void gather(ServerWorld w,BlockPos center,boolean filter){''')
replace('                if(filter)for(int i=6;', '                    ItemStack slot=box.func_70301_a(i);','''                if(filter&&discard(stack)){e.func_70106_y();continue;}
                for(int bank=0;bank<pages&&!stack.func_190926_b();bank++)for(int i=bank*24+13;i<=bank*24+24&&!stack.func_190926_b();i++){
''')
p.write_text(t,encoding='utf8')
p=r/'build.py';t=p.read_text(encoding='utf-8-sig')
swap("            label('drill.chain',","""            label('block.simplycaterpillar.drillblades','运转中的钻片','Drill blades')
            d[assets+'blockstates/drillblades.json']=dump({'variants':{'':{'model':'simplycaterpillar:block/drillblades'}}})
            d[assets+'models/block/drillblades.json']=dump({'parent':'minecraft:block/block','textures':{'particle':'minecraft:block/iron_block'},'elements':[]})
            label('drill.chain',""")
swap('第 2 至 5 格放置顶、左、右、底部的补洞材料。','在机头的加固页配置 16 个位置及每面的替换条件。')
swap('用第 6 格材料每 10 步在尾部铺设一次。','配置十组 3×3 图案，施工材料放在仓库上半区。')
swap('收集机头附近的掉落物，默认填入第 2、3 行。','将机头附近的物品送入每个仓的成品区。')
swap('收集器可额外使用后 3 行。','每段新增 12 格供料和 12 格成品。')
swap('自动销毁收集器拾取的与第 7 至 9 格样品相同的掉落物。','在焚烧页指定 12 种要销毁的成品，带特殊数据的物品保留。')
swap('改用箱式容器，未移植旧教程界面、任意图案编辑器、存档格式及独立钻片占位方块。','提供 16 格加固图、10 组装饰、12 项焚烧筛选、分页储物、教程与钻片占位。')
p.write_text(t,encoding='utf8')


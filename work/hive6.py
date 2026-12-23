from pathlib import Path
import shutil
w=Path("work")
d=w/"sh/ports"
if not (w/'beforeHive').exists():
 shutil.copytree(d,w/'beforeHive')
 shutil.copyfile(w/'sh/mods-report.json',w/'beforeHive/mods-report.json')
p=d/'Gendustry.java'
s=(w/'beforeHive/Gendustry.java').read_text('utf-8-sig').replace("import java.util.*;",'''import java.util.*;
import forestry.api.apiculture.*;
import net.minecraft.inventory.container.*;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.Biomes;''')
s=s.replace('    public Gendustry(){', (w/'apiary6.txt').read_text('utf-8-sig')+'''    public Gendustry(){
        for(int i=0;i<MODULES.length;i++){final int k=i;ITEMS.register("upgrade_"+MODULES[i],()->new Upgrade(k));}''')
s=s.replace('        Machine(String id)', '''        @Override public void func_196243_a(BlockState s,World w,BlockPos pos,BlockState next,boolean moving){
            if(!w.field_72995_K&&next.func_177230_c()!=this){
                TileEntity te=w.func_175625_s(pos);
                if(te instanceof Unit&&((Unit)te).hive!=null)net.minecraft.inventory.InventoryHelper.func_180175_a(w,pos,((Unit)te).hive);
            }
            super.func_196243_a(s,w,pos,next,moving);
        }
        Machine(String id)''')
s=s.replace('        int previous;', '''        Apiary hive;
        Apiary apiary(){if(hive==null)hive=new Apiary(this);return hive;}
        final EnumMap<Direction,LazyOptional<net.minecraftforge.items.IItemHandler>> handles=new EnumMap<>(Direction.class);
        int previous;''').replace('            if(cap==CapabilityEnergy.ENERGY)', '''            if(cap==net.minecraftforge.items.CapabilityItemHandler.ITEM_HANDLER_CAPABILITY&&side!=null&&func_145831_w()!=null&&func_195044_w().func_177230_c()==STATIONS.get("industrial_apiary").get())
                return handles.computeIfAbsent(side,k->LazyOptional.of(()->new net.minecraftforge.items.wrapper.SidedInvWrapper(apiary(),k))).cast();
            if(cap==CapabilityEnergy.ENERGY)''').replace('energy.invalidate();','energy.invalidate();handles.values().forEach(LazyOptional::invalidate);handles.clear();')
s=s.replace('super.func_189515_b(nbt);nbt.', 'super.func_189515_b(nbt);if(hive!=null){CompoundNBT v=new CompoundNBT();hive.save(v);nbt.func_218657_a("apiary",v);}nbt.').replace('super.func_230337_a_(state,nbt);power.', 'super.func_230337_a_(state,nbt);if(nbt.func_74764_b("apiary")){hive=new Apiary(this);hive.read(nbt.func_74775_l("apiary"));}power.')
s=s.replace('            TileEntity hive=w.', '''            if(this.hive!=null&&!this.hive.func_191420_l()){this.hive.tick();return;}
            TileEntity hive=w.''')
s=s.replace('            if(main.func_190926_b()||id.equals("industrial_apiary"))','''            if(id.equals("industrial_apiary")&&main.func_190926_b()&&!p.func_225608_bj_()){
                Apiary a=apiary();if(a.owner==null)a.owner=p.func_146103_bH();func_70296_d();
                p.func_213829_a(new SimpleNamedContainerProvider((i,inv,user)->new HiveMenu(i,inv,a),
                    new StringTextComponent("蜂王 雄蜂 升级卡 ×7   "+power.getEnergyStored()+" FE")));return;
            }
            if(main.func_190926_b()||id.equals("industrial_apiary"))''')
p.write_text(s,encoding='utf8')
p=d/'gendustry_assets.py'
s=(w/'beforeHive/gendustry_assets.py').read_text('utf-8-sig')
names="prod life flowering territory humidifier dryer heater cooler sealing light sky hell auto sieve desert plains jungle stabilizer winter ocean scrubber".split()
cn="增产 短寿 开花 领地 加湿 除湿 升温 降温 密封 照明 模拟日照 下界 自动补蜂 花粉筛 沙漠 平原 丛林 稳定 针叶林 海洋 抑花".split()
mats='honeycomb clock dandelion compass water_bucket sponge blaze_powder snowball slime_ball glowstone daylight_detector netherrack hopper string sand grass_block jungle_leaves emerald spruce_log kelp shears'.split()
s=s.replace('    for name,(texture,title) in items.items():','    upgrades='+repr(list(zip(names,cn,mats)))+'''
    for key,zh,material in upgrades:items['upgrade_'+key]=('upgrades/'+key,'工业蜂箱升级卡 · '+zh)
    for name,(texture,title) in items.items():''').replace('放在林业蜂箱下方，每个额外工作刻消耗 8 FE，红石信号暂停','空手开启，首排蜂王、雄蜂和七个升级槽，下两排产出。潜行查看余电，红石信号暂停')
s+="""
    for key,zh,material in upgrades:
        craft('upgrade_'+key,[' G ','RMR',' I '],{'G':'gold_ingot','R':'redstone','M':material,'I':'iron_ingot'})
"""
p.write_text(s,encoding="utf8")
p=d/'rebuild.py'
s=(w/'beforeHive/rebuild.py').read_text('utf-8-sig').replace('以及加速下方模块上方蜂箱的工业模块','以及可独立工作的 27 格工业蜂箱和 21 种升级卡').replace('工业模块依赖实际林业蜂箱。未重制全套升级卡、其他物种、液体处理线、配方参数、物流接口及旧世界转换。','空蜂箱可为上方林业蜂箱加速。升级配方和界面有差异，其他物种、液体处理线、全机物流和旧档转换仍有缺口。')
p.write_text(s,encoding='utf8')

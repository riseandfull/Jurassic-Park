from pathlib import Path
p=Path('work/a/ports/Cyberware.java')
s=p.read_text(encoding='utf8')
def swap(a,b):
 global s
 assert a in s,a[:70]
 s=s.replace(a,b)
def clip(a,b,c):
 global s
 i=s.index(a);j=s.index(b,i);s=s[:i]+c+s[j:]
swap('import java.util.*;','''import java.util.*;
import flaxbeard.cyberware.api.*;
import static jurassic.local.CyberwareAnatomy.*;''')
swap('()->new Implant(p[0],cost)','()->p[0].equals("dense_battery")||p[0].equals("creative_battery")?new Battery(p[0],cost):new Implant(p[0],cost)')
swap('        BLOCKS.register(bus);','''        CyberwareAnatomy.init();CyberwareBridge.init(bus);CyberwareClinic.init(bus);
        BLOCKS.register(bus);''')
swap('        network();bus.addListener', '        CyberwareLife.init();network();bus.addListener')
swap('e.enqueueWork(()->{net.minecraftforge.fml.client.registry.ClientRegistry.registerKeyBinding(Keys.CRAFT);','e.enqueueWork(()->{CyberwareDisplay.setup();net.minecraftforge.fml.client.registry.ClientRegistry.registerKeyBinding(Keys.CRAFT);')
swap('key.cyberware.craft",326','key.cyberware.craft",331')
swap('        if(!(event.getWorld() instanceof ServerWorld)', '''        if(e instanceof CyberZombie&&!e.field_70170_p.field_72995_K)CyberwareLife.equip((CyberZombie)e);
        if(!(event.getWorld() instanceof ServerWorld)''')
swap('ItemStack prize=new ItemStack(DROPS.get(z.func_70681_au().nextInt(DROPS.size())).get());','ItemStack prize=CyberwareLife.loot((CyberZombie)z);')
clip('    static final class PanelData','        CHANNEL.registerMessage(0,Action.class', '''    static void uninstall(PlayerEntity p,CompoundNBT d,int index,String key){
        if(index<0||index>=d.func_74762_e("count")||!key.equals(d.func_74779_i("slot"+index))||!PARTS.containsKey(key))return;
        CyberwareAnatomy.remove(p,d,key,true);
    }
    static void network(){
        CyberwareLife.network();
''')
swap('CHANNEL.send(net.minecraftforge.fml.network.PacketDistributor.PLAYER.with(()->(ServerPlayerEntity)p),new State(flags));','''CHANNEL.send(net.minecraftforge.fml.network.PacketDistributor.PLAYER.with(()->(ServerPlayerEntity)p),new State(flags));
        CyberwareLife.sync(p,d);''')
swap('    static class Implant extends Item {','    static class Implant extends Item implements ICyberware,ICyberware.ISidedLimb,ICyberwareTabItem {')
swap('        Implant(String key,int cost){super(new Properties().func_200917_a(1).func_200916_a(ItemGroup.field_78040_i));this.key=key;this.cost=cost;}','''        Implant(String key,int cost){super(new Properties().func_200917_a(maximum(key)).func_200916_a(ItemGroup.field_78040_i));this.key=key;this.cost=cost;}
        public int getEssenceCost(ItemStack s){return cost;}
        public int getCapacity(ItemStack s){return capacityOf(key,s.func_190916_E());}
        public int installedStackSize(ItemStack s){return maximum(key);}
        public boolean isEssential(ItemStack s){return index(key)>=0;}
        public EnumSlot getSlot(ItemStack s){return EnumSlot.values()[section(key)];}
        public EnumCategory getCategory(ItemStack s){return EnumCategory.valueOf(getSlot(s).name());}
        public EnumSide getSide(ItemStack s){return key.startsWith("left_")?EnumSide.LEFT:EnumSide.RIGHT;}
        public ItemStack[][] required(ItemStack s){return CyberwareAnatomy.required(key);}
        public List<String> getInfo(ItemStack s){return Arrays.asList(new TranslationTextComponent("cyberware.effect."+key).getString());}
        public boolean isIncompatible(ItemStack s,ItemStack other){
            return other.func_77973_b() instanceof Implant?conflict(key,((Implant)other.func_77973_b()).key):
                other.func_77973_b() instanceof Native&&((Native)other.func_77973_b()).part==index(key);
        }''')
swap('            if(eyeUpgrade(key))lines.add(new TranslationTextComponent("cyberware.eye"));','''            if(eyeUpgrade(key))lines.add(new TranslationTextComponent("cyberware.eye"));
            if(key.equals("targeting"))lines.add(new StringTextComponent("另需辅助信息板"));
            if(section(key)==9)lines.add(new StringTextComponent("至少一条机械手臂，同类工具互斥"));
            if(key.equals("jump"))lines.add(new StringTextComponent("至少一条机械腿"));
            if(maximum(key)>1)lines.add(new StringTextComponent("叠加上限 "+maximum(key)));
            if(this instanceof Battery)lines.add(new StringTextComponent("储能 "+((Battery)this).getStoredEnergy(s)+" / "+getCapacity(s)));''')
swap('int sum=100;','int sum=100+d.func_74762_e("adjust")-d.func_74762_e("addonCost");')
swap('return 200+(has(d,"battery")?1200:0)+(has(d,"dense_battery")?5000:0);','''if(d==null)return 0;
        int n=200+d.func_74762_e("addonPower");
        for(String k:new String[]{"battery","dense_battery","defibrillator","metabolic","creative_battery"})if(has(d,k))n+=capacityOf(k,rank(d,k));
        return Math.min(1000000,Math.max(200,n));''')
swap('            if(p.func_184586_b(hand).func_77973_b() instanceof BlockItem)return ActionResultType.PASS;', '''            if(p.func_184586_b(hand).func_77973_b() instanceof BlockItem)return ActionResultType.PASS;
            if(!w.field_72995_K&&!w.func_175660_a(p,pos))return ActionResultType.FAIL;''')
swap('                    change(d,c.power.extractEnergy(capacity(d)-power(d),false));','''                    if(held.func_77973_b() instanceof Battery){
                        Battery cap=(Battery)held.func_77973_b();
                        int n=cap.add(held,null,c.power.getEnergyStored(),false);c.power.extractEnergy(n,false);
                    }else change(d,c.power.extractEnergy(capacity(d)-power(d),false));''')
clip('            int n=d.func_74762_e("count");\n            if(held.func_77973_b() instanceof Implant)', '            sync(p,d);show(p,d);return ActionResultType.SUCCESS;\n        }\n    }\n    public static final class Charger', '''            int n=d.func_74762_e("count");
            if(held.func_77973_b() instanceof Implant||held.func_77973_b() instanceof Native){
                if(!CyberwareAnatomy.install(p,d,held))return ActionResultType.FAIL;
            }else if(p.func_225608_bj_()&&held.func_190926_b()&&n>0){
                String key=d.func_74779_i("slot"+(n-1));uninstall(p,d,n-1,key);
            }else if(held.func_190926_b()&&p instanceof ServerPlayerEntity){
                CyberwareClinic.open((ServerPlayerEntity)p,pos);return ActionResultType.SUCCESS;
            }
''')
swap('if(d==null || d.func_74762_e("count")==0)return;','''if(d==null)return;
        CyberwareLife.essentials(p,d);
        if(d.func_74762_e("count")==0&&lost(d)==0)return;''')
swap('if(use(d,"hyperoxygenation",1))boost(p,Effects.field_76422_e,50,0);','if(use(d,"hyperoxygenation",1))boost(p,Effects.field_76422_e,50,rank(d,"hyperoxygenation")-1);')
swap('if(use(d,"reflexes",1))boost(p,Effects.field_76424_c,60,0);','if(use(d,"reflexes",1))boost(p,Effects.field_76424_c,60,rank(d,"reflexes")-1);')
swap('if(has(d,"bone_lacing"))e.setAmount(e.getAmount()*.85F);','''if(has(d,"bone_lacing"))e.setAmount(e.getAmount()*(1-.08F*rank(d,"bone_lacing")));
            if(d!=null&&!present(d,5)&&!e.getSource().func_76363_c())e.setAmount(e.getAmount()*1.5f);''')
swap('if(use(d,"matrix",6) && p.func_70681_au().nextFloat()<.20F)', 'if(has(d,"matrix")&&p.func_70681_au().nextFloat()<.20F&&use(d,"matrix",6))')
swap('        if(!e.isWasDeath() || p.field_70170_p.field_72995_K || p.field_70170_p.func_82736_K().func_223586_b(GameRules.field_223600_c))return;', '''        if(!e.isWasDeath() || p.field_70170_p.field_72995_K)return;
        CyberwareLife.revive(e.getPlayer(),d);
        if(p.field_70170_p.func_82736_K().func_223586_b(GameRules.field_223600_c))return;''')
p.write_text(s,encoding='utf8')

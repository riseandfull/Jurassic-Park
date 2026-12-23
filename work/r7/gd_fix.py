from pathlib import Path
p=Path("work/sh/ports/GendustryGenes.java")
s=p.read_text(encoding='utf-8')
s=s[:s.index('    // 部分林业')]+'''    // Forestry 6.0.14 中 SPEED 和 TOLERATES_RAIN 的 getName() 同为 speed，CAVE_DWELLING 也被误命名。
    static String field(IChromosomeType t){
        if(t==BeeChromosomes.TOLERATES_RAIN)return "tolerates_rain";
        if(t==BeeChromosomes.CAVE_DWELLING)return "cave_dwelling";
        return t.getName();
    }
    static CompoundNBT normalize(ItemStack stack,CompoundNBT old){
        if(old.isEmpty()||stack.func_77978_p().func_74762_e("GendustrySchema")>=2)return old;
        CompoundNBT n=old.func_74737_b();
        if(n.func_74764_b("tolerates_rain")){
            n.func_74778_a("cave_dwelling",n.func_74779_i("tolerates_rain"));n.func_82580_o("tolerates_rain");
        }
        if(n.func_74779_i("speed").matches("forestry:bool_(true|false)")){
            n.func_74778_a("tolerates_rain",n.func_74779_i("speed"));n.func_82580_o("speed");
        }
        return n;
    }
''' +s[s.index('    static Map<IChromosomeType,IAllele> readCard'):]
s=s.replace('!n.func_74764_b(t.getName())','!n.func_74764_b(field(t))').replace('n.func_74779_i(t.getName())','n.func_74779_i(field(t))')
s=s[:s.index('            if(a==null||!key.equals')]+'''            if(a==null||!key.equals(a.getRegistryName())||!t.isValid(a))throw new IllegalArgumentException("性状与模板不符 "+field(t)+" "+key);
''' +s[s.index('            result.put(t,a);'):]
s=s.replace('        s.func_196082_o().func_74778_a("GendustryRoot",kind(r));','''        if(!s.func_77942_o()||s.func_77978_p().func_74762_e("GendustrySchema")<2){
            CompoundNBT migrated=entries(s).func_74737_b();
            s.func_196082_o().func_218657_a("GendustryBee",migrated);s.func_196082_o().func_74768_a("GendustrySchema",2);
        }
        s.func_196082_o().func_74778_a("GendustryRoot",kind(r));''').replace('.func_74778_a(t.getName(),a.getRegistryName()', '.func_74778_a(field(t),a.getRegistryName()')
p.write_text(s,encoding='utf-8')
p=Path("work/sh/ports/Gendustry.java")
s=p.read_text(encoding='utf-8').replace('return t==null?new CompoundNBT():t;','return t==null?new CompoundNBT():GendustryGenes.normalize(item,t);')
p.write_text(s,encoding='utf-8')
p=Path('work/qa/GendustryChecks.java')
s=p.read_text(encoding='utf-8').replace('stack("forestry:bee_drone_ge"),new Random(7)','root("bee").createStack(root("bee").getDefaultMember(),EnumBeeType.DRONE),new Random(7)')
s=s.replace('                ItemStack queen=(ItemStack)call(gene(),"imprint",clone,added);','''                ItemStack legacy=stack(ID+"gene_template");
                CompoundNBT old=legacy.func_190925_c("GendustryBee");
                old.func_74778_a("speed","forestry:bool_true");old.func_74778_a("tolerates_rain","forestry:bool_false");
                Map restored=(Map)call(gene(),"readCard",r,legacy);
                ok(restored.size()==2&&restored.containsKey(BeeChromosomes.TOLERATES_RAIN)&&restored.containsKey(BeeChromosomes.CAVE_DWELLING),"旧重名键");
                ItemStack queen=(ItemStack)call(gene(),"imprint",clone,added);''')
p.write_text(s,encoding='utf-8')

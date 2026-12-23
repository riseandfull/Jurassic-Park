from cf import *
src=Path('localsrc/1/com/shirtandtieler/frankenitems/items/ModItems.java').read_text()
lines=re.findall(r'addToolMaterial\(\(String\)"mat_([a-z]+)", \(int\)(\d+), \(int\)(\d+), \(float\)([\d.]+)f, \(float\)([\d.]+)f, \(int\)(\d+)\)',src)
assert len(lines)==140
f=Path('ports/src/jurassic/tools/Materials.java')
f.write_text("""package jurassic.tools;

/** 来自原 ModItems 工具数据。字段依次为配方、采掘等级、耐久、效率、基础伤害和附魔能力。 */
final class Materials {
    static final Tools.Tier[] ALL={
""" + ''.join('        new Tools.Tier("%s",%s,%s,%sf,%sf,%s),\n'%vals for vals in lines)+'    };\n}\n',encoding='utf8')

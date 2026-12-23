from pathlib import Path
j=Path("work/jc/src")
p=j/'Life.java'
s=p.read_text('utf-8-sig')
a=s.index('    static final DataParameter<Integer> FLAGS=')
b=s.index('    static void define(',a)
fields=s[a:b]
s=s[:a]+s[b:]
s=s.replace('import static local.jurassic.Jurassic.*;','import static local.jurassic.Jurassic.*;\nimport static local.jurassic.Jurassic.Dino.*;')
p.write_text(s,encoding='utf8')
p=j/'Jurassic.java'
s=p.read_text('utf-8-sig').replace('import java.util.*;', 'import java.util.*;\nimport net.minecraft.network.datasync.*;').replace('        final Life life;','        // 在实体父类完成字段注册后再为子类分配同步编号。\n'+fields+'        final Life life;')
p.write_text(s,encoding='utf8')
for p in [j/'Jurassic.java',j/'Behaviour.java',j/'Client.java']:
 s=p.read_text('utf-8-sig')
 for k in ['GROWN','ACTION','START','FLAGS']:s=s.replace('Life.'+k,'Dino.'+k)
 p.write_text(s,encoding='utf8')

from cf import *
m=Path('../oldsrc/com/viesis/viescraft/client/model/ModelAirshipVC.java').read_text()
rows=[]
for name,u,v in re.findall(r'this\.(\w+) = new ModelRenderer\(\(ModelBase\)this, (\d+), (\d+)\);',m):
 def params(regex):
  s=re.search(regex,m)[1]
  return ','.join(x.strip() for x in s.split(','))
 size=params(r'this\.'+name+r'\.func_78789_a\(([^)]+)\)')
 pos=params(r'this\.'+name+r'\.func_78793_a\(([^)]+)\)')
 rot=params(r'this\.setRotation\(this\.'+name+r', ([^)]+)\)')
 rows.append('        {'+','.join((u,v,size,pos,rot))+'}, // '+name)
print(len(rows),rows[-3:])
Path('ports/src/jurassic/flight/ShipParts.java').write_text("""package jurassic.flight;

/** 用户原版飞艇的 UV、长方体、枢轴和角度。最后三段构成螺旋桨。 */
final class ShipParts {
    static final float[][] PARTS={
"""+'\n'.join(rows)+'\n    };\n}\n',encoding='utf8')

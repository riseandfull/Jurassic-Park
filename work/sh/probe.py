from gpu import *
from build import *
for f in [*up.glob('Cont*'),*p.glob('Air*Beta*'),*p.glob('Edi*LOW*'),*p.glob('An115*')]:
 d,edits=official(f) if f.parent==up else patch_old(read_original(f))
 result=check(d,f.name)
 print(f.name,result['programs'],str(result['errors'])[:1300])

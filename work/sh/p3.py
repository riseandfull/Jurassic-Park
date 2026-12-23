from pathlib import Path
s=Path('build.py').read_text(encoding='utf8')
s=s.replace("  d[n]=s.encode('latin1')",'''  if n.endswith('gbuffers_water.vsh') and b'varying vec4 position;' in d.get(n[:-3]+'fsh',b'') and 'vec4 position = gl_ModelViewMatrix * gl_Vertex;' in s and 'varying vec4 position;' not in s:
   s=s.replace('void main() {','varying vec4 position;\\nvoid main() {').replace('vec4 position = gl_ModelViewMatrix * gl_Vertex;','position = gl_ModelViewMatrix * gl_Vertex;')
   s=s.replace('mc_Entity.x ==2.0 || mc_Entity.x == 9.0','mc_Entity.x == 9.0')
   stats['补齐水体视角坐标']+=1
  if n.endswith('/composite.fsh') and 'varying vec3 upVec;' in s and 'uniform vec3 upPosition;' in s and 'dot(normal,upVec)' in s and b'varying vec3 upVec;' not in d.get(n[:-3]+'vsh',b''):
   s=s.replace('dot(normal,upVec)','dot(normal,normalize(upPosition))')
   stats['改用实际的上方向向量']+=1
  d[n]=s.encode('latin1')''')
Path('build.py').write_text(s,encoding='utf8')

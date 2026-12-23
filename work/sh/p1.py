from pathlib import Path
src=Path('build.py').read_text(encoding='utf8')
src=src.replace("  d[n]=s.encode('latin1')",'''  if 'float common' in s:
   s=re.sub(r'\\bcommon\\b','heightFactor',s)
   stats['修正 GLSL 保留字']+=1
  if n.endswith('gbuffers_textured_lit.vsh') and b'varying float distance;' in d.get(n[:-3]+'fsh',b'') and not 'varying float distance;' in s:
   s=s.replace('void main() {','varying float distance;\\nvoid main() {\\n    distance = length((gl_ModelViewMatrix * gl_Vertex).xyz);',1)
   stats['补齐纹理照明顶点距离']+=1
  if n.endswith('gbuffers_water.fsh') and b'varying vec2 lmcoord;' in d.get(n[:-3]+'vsh',b'') and 'varying vec4 lmcoord;' in s:
   s=s.replace('varying vec4 lmcoord;','varying vec2 lmcoord;')
   stats['对齐水体光照坐标宽度']+=1
  d[n]=s.encode('latin1')''')
src=src.replace("  if f.name.startswith('BSL')",'''  if f.name.startswith('Continuum') and n.endswith(('.vsh','.fsh')):s=s.replace(b'#version 120',b'#version 430 compatibility')
  if f.name.startswith('BSL')''')
Path('build.py').write_text(src,encoding='utf8')

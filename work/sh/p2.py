from pathlib import Path
src=Path('build.py').read_text(encoding='utf8')
src=src.replace("  d[n]=s.encode('latin1')",'''   s=s.replace('varying vec4 texcoord;','varying vec2 texcoord;')
  if n.endswith('gbuffers_terrain.vsh') and 'varying vec4 texcoord;' in s and 'vec2 texcoord = (gl_TextureMatrix[0] * gl_MultiTexCoord0).st;' in s and b'varying vec2 texcoord;' in d.get(n[:-3]+'fsh',b''):
   s=s.replace('varying vec4 texcoord;','varying vec2 texcoord;').replace('vec2 texcoord = (gl_TextureMatrix[0] * gl_MultiTexCoord0).st;','texcoord = (gl_TextureMatrix[0] * gl_MultiTexCoord0).st;')
   stats['修正地形坐标局部变量遮蔽']+=1
  if n.endswith('composite1.vsh') and 'varying vec3 sunlight;' in s and b'fogclr2 += (moonlight' in d.get(n[:-3]+'fsh',b''):
   s=s.replace('varying vec3 sunlight;', 'varying vec3 sunlight;\\nvarying vec3 moonlight;').replace('void main() {','void main() {\\n    moonlight = vec3(ToD[0].yzw) / 255.0;')
   stats['根据午夜色表补齐月光参数']+=1
  s=s.replace('if (hour > 24.0) hour = hour - 24.0;', 'if (hour >= 24.0) hour = hour - 24.0;')
  d[n]=s.encode('latin1')''')
Path('build.py').write_text(src,encoding='utf8')

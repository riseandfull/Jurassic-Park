"""用本机 OpenGL 兼容配置逐个编译、链接光影程序，检查默认选项。"""
from scan import *
import sys,posixpath
sys.path.insert(0,'deps')
import glfw
from OpenGL.GL import *
assert glfw.init()
glfw.window_hint(glfw.VISIBLE,glfw.FALSE)
w=glfw.create_window(64,64,'Jurassic GLSL',None,None)
assert w
glfw.make_context_current(w)
device={k:glGetString(n).decode() for k,n in zip(('GPU','OpenGL','GLSL'),[GL_RENDERER,GL_VERSION,GL_SHADING_LANGUAGE_VERSION])}
print(device,flush=True)
stages=re.findall(r'#define (MC_RENDER_STAGE_\w+) ',zipfile.ZipFile(pathlib.Path(r'D:\Minecraft\Hello Minecraft Launcher\Jurassic-1.16.5\.minecraft\versions\Jurassic-1.16.5\mods\OptiFine_1.16.5_HD_U_G8.jar')).read('doc/shaders.txt').decode('latin1'))
defs='#define MC_VERSION 11605\n#define MC_GL_VERSION 460\n#define MC_GLSL_VERSION 460\n#define MC_OS_WINDOWS\n#define MC_GL_VENDOR_INTEL\n#define MC_GL_RENDERER_INTEL\n#define MC_NORMAL_MAP\n#define MC_SPECULAR_MAP\n#define MC_RENDER_QUALITY 1.0\n#define MC_SHADOW_QUALITY 1.0\n#define MC_HAND_DEPTH 0.125\n'+''.join(f'#define {s} {i}\n' for i,s in enumerate(stages))
def preprocess(d,n,depth=0):
 if depth>15: raise ValueError('光影 include 嵌套过深')
 def rep(m):
  dest=m[1]
  key=posixpath.normpath('shaders'+dest if dest.startswith('/') else posixpath.join(posixpath.dirname(n),dest))
  return preprocess(d,key,depth+1)
 src=d[n].decode('latin1').replace('\r\n','\n').replace('\r','\n')
 src=re.sub(r'^\s*#include\s+"([^"]+)".*$',rep,src,flags=re.M)
 if depth==0: src=re.sub(r'(^\s*#version[^\n]*\n)',lambda m:m[0]+defs,src,count=1,flags=re.M)
 return src if depth else src.encode('latin1')
def check(d,pack):
 bases=set(n[:-4] for n in d if '/dh_' not in n and re.search(br'(?m)^[ \t]*#version',d[n]) and re.fullmatch(r'shaders/(?:world[-0-9]+/)?[^/]+\.[fgv]sh',n))
 result={'programs':len(bases),'errors':{},'stages':0}
 for name in sorted(bases):
  prog=glCreateProgram()
  ok=True
  for stage,enum in [('vsh',GL_VERTEX_SHADER),('gsh',GL_GEOMETRY_SHADER),('fsh',GL_FRAGMENT_SHADER)]:
   n=name+'.'+stage
   if n not in d: continue
   try:
    src=preprocess(d,n)
   except Exception as e:
    result['errors'][n]=str(e);ok=False;continue
   sh=glCreateShader(enum)
   glShaderSource(sh,src)
   glCompileShader(sh)
   result['stages']+=1
   if not glGetShaderiv(sh,GL_COMPILE_STATUS):
    result['errors'][n]=glGetShaderInfoLog(sh).decode('latin1')[-1700:]
    ok=False
    err=pathlib.Path('failed')/pack/n;err.parent.mkdir(parents=True,exist_ok=True);err.write_bytes(src)
   else: glAttachShader(prog,sh)
   glDeleteShader(sh)
  if ok:
   for i,attr in [(10,'mc_Entity'),(11,'mc_midTexCoord'),(12,'at_tangent'),(13,'at_velocity'),(14,'at_midBlock')]:
    glBindAttribLocation(prog,i,attr)
   glLinkProgram(prog)
   if not glGetProgramiv(prog,GL_LINK_STATUS):
    result['errors'][name]=glGetProgramInfoLog(prog).decode('latin1')[-1700:]
  glDeleteProgram(prog)
 return result
if __name__=='__main__':
 report={'设备':device,'包':{}}
 for f in sorted(pathlib.Path('shaderpacks').glob('*.zip')):
  if len(sys.argv)>1 and not re.search(sys.argv[1],f.name):continue
  r=check(read_original(f),f.name)
  r['SHA256']=hashlib.sha256(f.read_bytes()).hexdigest()
  report['包'][f.name]=r
  pathlib.Path("gl-test.json").write_text(json.dumps(report,ensure_ascii=False,indent=2),encoding='utf8')
  print(f.name,r['programs'],len(r['errors']),str(r['errors'])[:155],flush=True)
 glfw.destroy_window(w)
 glfw.terminate()



"""根据整合包原文件和下载的原版光影，制作本地 1.16.5 OptiFine G8 副本。"""
from scan import *
import io
up=pathlib.Path(os.environ.get('JURASSIC_UPSTREAM','upstream'))
game=pathlib.Path(r'D:\Minecraft\Hello Minecraft Launcher\Jurassic-1.16.5\.minecraft\versions\Jurassic-1.16.5')
out=pathlib.Path('shaderpacks')
client=game/'Jurassic-1.16.5.jar'
alt=pathlib.Path(r'D:\Minecraft\Hello Minecraft Launcher\冰与火冒险科技\shaderpacks')
def ids(jar,prefix):
 with zipfile.ZipFile(jar) as z:
  return sorted(n[len(prefix):-5] for n in z.namelist() if n.startswith(prefix) and n.endswith('.json'))
blocks=ids(client,'assets/minecraft/blockstates/')
items=ids(client,'assets/minecraft/models/item/')
pams=ids(next((game/'mods').glob('pamhc2crops*.jar')),'assets/pamhc2crops/blockstates/')
crops=['pamhc2crops:'+n for n in pams if n.endswith('crop')]
gardens=['pamhc2crops:'+n for n in pams if n.endswith('garden')]
assert 'oak_leaves' in blocks and 'lava_bucket' in items and crops
# 只给旧程序能识别的语义分组。181 以上的硬编码值常被旧包用作其他模组的方块，避免误把栅栏等当作藤蔓。
maps={
 1:'stone granite polished_granite diorite polished_diorite andesite polished_andesite',2:'grass_block',3:'dirt coarse_dirt podzol',4:'cobblestone',
 6:'oak_sapling spruce_sapling birch_sapling jungle_sapling acacia_sapling dark_oak_sapling bamboo_sapling',
 9:'water',11:'lava',12:'sand red_sand',13:'gravel',18:'oak_leaves birch_leaves spruce_leaves jungle_leaves',20:'glass',24:'sandstone chiseled_sandstone cut_sandstone',
 27:'powered_rail',28:'detector_rail',30:'cobweb',31:'grass fern seagrass crimson_roots warped_roots nether_sprouts',32:'dead_bush',37:'dandelion',
 38:'poppy blue_orchid allium azure_bluet red_tulip orange_tulip white_tulip pink_tulip oxeye_daisy cornflower lily_of_the_valley wither_rose',
 39:'brown_mushroom',40:'red_mushroom',41:'gold_block',42:'iron_block',50:'torch wall_torch soul_torch soul_wall_torch lantern soul_lantern',
 51:'fire soul_fire',52:'spawner',55:'redstone_wire',57:'diamond_block',59:'wheat beetroots sweet_berry_bush',
 62:'furnace:lit=true smoker:lit=true blast_furnace:lit=true',65:'ladder',66:'rail',
 75:'redstone_torch:lit=false redstone_wall_torch:lit=false',76:'redstone_torch:lit=true redstone_wall_torch:lit=true',78:'snow',79:'ice frosted_ice',83:'sugar_cane',
 89:'glowstone shroomlight',90:'nether_portal',91:'jack_o_lantern',93:'repeater:powered=false',94:'repeater:powered=true',
 101:'iron_bars',102:'glass_pane',104:'pumpkin_stem attached_pumpkin_stem',105:'melon_stem attached_melon_stem',
 106:'vine weeping_vines weeping_vines_plant twisting_vines twisting_vines_plant',111:'lily_pad',115:'nether_wart',117:'brewing_stand',124:'redstone_lamp:lit=true',
 127:'cocoa',132:'tripwire',138:'beacon',141:'carrots',142:'potatoes',161:'dark_oak_leaves acacia_leaves',165:'slime_block',169:'sea_lantern',
 174:'packed_ice blue_ice',175:'tall_grass large_fern sunflower lilac rose_bush peony tall_seagrass'
}
for bid,suffix in {26:'_bed',35:'_wool',63:'_sign',68:'_wall_sign',95:'_stained_glass',97:'infested_',160:'_stained_glass_pane'}.items():
 maps[bid]=' '.join(n for n in blocks if (n.endswith(suffix) and not (bid==63 and n.endswith('_wall_sign'))) or (bid==97 and n.startswith(suffix)))
imap={50:'torch soul_torch lantern soul_lantern',76:'redstone_torch',89:'glowstone shroomlight',91:'jack_o_lantern',94:'repeater',138:'beacon',169:'sea_lantern',326:'water_bucket',327:'lava_bucket',385:'fire_charge'}
def props(k,raw):
 names=blocks if k=='block' else items
 lines=[]
 for bid,val in sorted(raw.items()):
  vals=val.split() if isinstance(val,str) else val
  assert vals
  for n in vals:assert n.split(':')[0] in names or n.startswith('pamhc2crops:'),n
  lines.append(f'{k}.{bid}='+' '.join(n if n.startswith('pamhc2crops:') else 'minecraft:'+n for n in vals))
 return ('\n'.join(lines)+'\n').encode('ascii')
def patch_old(d):
 stats=collections.Counter()
 d={n:v for n,v in d.items() if not n.startswith('__MACOSX/') and not n.endswith(('.DS_Store','.zip','new 1.txt'))}
 text=b'\n'.join(v for n,v in d.items() if n.endswith(('.vsh','.fsh','.glsl'))).decode('latin1')
 m=maps.copy()
 # 旧程序有的只识别流动 ID，有的只识别静态 ID。
 for flow,still in [(8,9),(10,11)]:
  if re.search(r'mc_Entity.x\s*==\s*'+str(flow)+r'\b',text) and not re.search(r'mc_Entity.x\s*==\s*'+str(still)+r'\b',text):m[flow]=m.pop(still)
 if '161.' not in text and '== 161' not in text: m[18]+=' '+m.pop(161)
 m[59]=m[59].split()+crops
 m[31]=m[31].split()+gardens
 d['shaders/block.properties']=props('block',m)
 d['shaders/item.properties']=props('item',imap)
 stats['方块条目']=sum(len(l.split()) for l in d['shaders/block.properties'].splitlines())
 stats['手持物品条目']=sum(len(l.split()) for l in d['shaders/item.properties'].splitlines())
 for n,b in d.items():
  if not n.endswith(('.vsh','.fsh','.glsl')): continue
  s=b.decode('latin1').replace('\r\n','\n').replace('\r','\n')
  # Edi V3 三档均将未用的 POM 步长写为除零再乘零。用同样关闭的常量，避免编译器常量折叠除零。
  if n.endswith('gbuffers_terrain.fsh') and '#define POM_MAP_RES 0.0' in s and 'vec3(1.0, 1.0, 1.0/POM_DEPTH)/POM_MAP_RES * 0.0' in s:
   s=s.replace('vec3(1.0, 1.0, 1.0/POM_DEPTH)/POM_MAP_RES * 0.0','vec3(0.0)')
   stats['修正闲置 POM 参数除零']+=1
  if 'gl_MultiTexCoord3.t' in s:
   if not re.search('(?m)^\\s*attribute vec[24] mc_midTexCoord',s):
    s=re.sub(r'(?m)^(\s*void\s+main\s*\()',r'attribute vec2 mc_midTexCoord;\n\1',s,count=1)
   s=s.replace('gl_MultiTexCoord3.t','mc_midTexCoord.t')
   stats['修正纹理中心坐标的文件']+=1
  s,count=re.subn(r'(?m)^([ \t]*attribute\s+)vec4(\s+mc_Entity\s*;)',r'\1vec3\2',s)
  stats['修正三分量方块属性的文件']+=count
  if 'float common' in s:
   s=re.sub(r'\bcommon\b','heightFactor',s)
   stats['修正 GLSL 保留字']+=1
  if n.endswith('gbuffers_textured_lit.vsh') and b'varying float distance;' in d.get(n[:-3]+'fsh',b'') and not 'varying float distance;' in s:
   s=s.replace('void main() {','varying float distance;\nvoid main() {\n    distance = length((gl_ModelViewMatrix * gl_Vertex).xyz);',1)
   stats['补齐纹理照明顶点距离']+=1
  if n.endswith('gbuffers_water.fsh') and b'varying vec2 lmcoord;' in d.get(n[:-3]+'vsh',b'') and 'varying vec4 lmcoord;' in s:
   s=s.replace('varying vec4 lmcoord;','varying vec2 lmcoord;')
   stats['对齐水体光照坐标宽度']+=1
   s=s.replace('varying vec4 texcoord;','varying vec2 texcoord;')
  if n.endswith('gbuffers_terrain.vsh') and 'varying vec4 texcoord;' in s and 'vec2 texcoord = (gl_TextureMatrix[0] * gl_MultiTexCoord0).st;' in s and b'varying vec2 texcoord;' in d.get(n[:-3]+'fsh',b''):
   s=s.replace('varying vec4 texcoord;','varying vec2 texcoord;').replace('vec2 texcoord = (gl_TextureMatrix[0] * gl_MultiTexCoord0).st;','texcoord = (gl_TextureMatrix[0] * gl_MultiTexCoord0).st;')
   stats['修正地形坐标局部变量遮蔽']+=1
  if n.endswith('composite1.vsh') and 'varying vec3 sunlight;' in s and b'fogclr2 += (moonlight' in d.get(n[:-3]+'fsh',b''):
   s=s.replace('varying vec3 sunlight;', 'varying vec3 sunlight;\nvarying vec3 moonlight;').replace('void main() {','void main() {\n    moonlight = vec3(ToD[0].yzw) / 255.0;')
   stats['根据午夜色表补齐月光参数']+=1
  s=s.replace('if (hour > 24.0) hour = hour - 24.0;', 'if (hour >= 24.0) hour = hour - 24.0;')
  if n.endswith('gbuffers_water.vsh') and b'varying vec4 position;' in d.get(n[:-3]+'fsh',b'') and 'vec4 position = gl_ModelViewMatrix * gl_Vertex;' in s and 'varying vec4 position;' not in s:
   s=s.replace('void main() {','varying vec4 position;\nvoid main() {').replace('vec4 position = gl_ModelViewMatrix * gl_Vertex;','position = gl_ModelViewMatrix * gl_Vertex;')
   s=s.replace('mc_Entity.x ==2.0 || mc_Entity.x == 9.0','mc_Entity.x == 9.0')
   stats['补齐水体视角坐标']+=1
  if n.endswith('/composite.fsh') and 'varying vec3 upVec;' in s and 'uniform vec3 upPosition;' in s and 'dot(normal,upVec)' in s and b'varying vec3 upVec;' not in d.get(n[:-3]+'vsh',b''):
   s=s.replace('dot(normal,upVec)','dot(normal,normalize(upPosition))')
   stats['改用实际的上方向向量']+=1
  d[n]=s.encode('latin1')
 return d,dict(stats)
def official(f):
 d=read_original(f)
 edits=[]
 for n,b in d.items():
  s=b
  # V9 的第六层光晕在半幅纹理上另加 10.5 像素偏移。低分辨率下双三次采样会
  # 读到上帧的颜色。只扩展两次模糊写入的边缘，保留所有层、半径、亮度和质量选项。
  if f.name.startswith('Chocapic13_V9_') and n.endswith(('composite11.vsh','composite12.vsh')):
   x=b'(gl_Position.x*0.5+0.5)*0.5/clampedRes.x*1920.0*2.0-1.0;'
   y=b'(gl_Position.y*0.5+0.5)*0.25/clampedRes.y*1080.0*2.0-1.0;'
   assert s.count(x)==s.count(y)==1,(f,n)
   s=s.replace(x,b'(gl_Position.x*0.5+0.5)*(0.5/clampedRes.x*1920.0+14.0/viewWidth)*2.0-1.0;')
   s=s.replace(y,b'(gl_Position.y*0.5+0.5)*(0.25/clampedRes.y*1080.0+4.0/viewHeight)*2.0-1.0;')
  if f.name.startswith('Continuum') and n.endswith(('.vsh','.fsh')):s=s.replace(b'#version 120',b'#version 430 compatibility')
  if f.name.startswith('Continuum') and n=='shaders/composite1.fsh':
   # colortex5Clear=false。跨维度或换包重建 FBO 时，未初始化的半精度亮度会把 NaN 逐帧传回曝光。
   # 用当前帧初始化，仅在失效时替换。正常曝光仍沿用作者的时间权重和高动态范围。
   source=b'float previousLum = texture2D(colortex5, vec2(0.5)).a;'
   assert s.count(source)==1
   s=s.replace(source,source+b'\n\tif (isnan(currentLum) || isinf(currentLum) || currentLum < 0.0) currentLum = 0.018;\n\tif (isnan(previousLum) || isinf(previousLum) || previousLum <= 0.0 || previousLum > 65504.0 || frameCounter <= 1) previousLum = currentLum;')
  if f.name.startswith('Continuum') and n=='shaders/shaders.properties':
   # G8 需要显式的 profile. 前缀，直接写档名会被当作未知选项。
   s,count=re.subn(rb'(?m)^(profile\.[A-Z]+=)(MINIMUM|LOW|MEDIUM|HIGH|ULTRA)(?= )',rb'\1profile.\2',s)
   assert count==5,count
  if f.name.startswith('BSL') and n.endswith(('gbuffers_basic.vsh','gbuffers_basic.fsh')):s=s.replace(b'#version 120',b'#version 130')
  if f.name.startswith('Trilitons') and n.endswith('gbuffers_terrain.fsh'):s=s.replace(b'varying vec2 texcoord;',b'varying vec4 texcoord;')
  if f.name.startswith('Sildur') and n=='shaders/shaders.properties':
   # G8 不提供 VOXY 变量。只去掉依赖该渲染器的分支，保留金属、抛光和雨水反射。
   assert s.count(b' || (VOXY && waterRefl)')==1
   s=s.replace(b' || (VOXY && waterRefl)',b'')
  if f.name.startswith('Sildur') and n=='shaders/world1/deferred.fsh':s=s.replace(b'mix(fogColor * 0.5,',b'mix(fogFallback * 0.5,')
  if f.name.startswith('RRe36') and n=='shaders/block.properties':
   m={i:maps[i] for i in [2,6,11,18,31,41,42,50,51,57,59,83,89,95,106,124,141,142,169]}
   m[18]+=' '+maps[161]
   m[95]+=' '+maps[160]
   m[31]='grass fern dead_bush crimson_roots warped_roots'
   m[59]='wheat';m[207]='beetroots'
   m[240]=' '.join(t+':half=lower' for t in maps[175].split())
   m[241]=m[240].replace('=lower','=upper')
   m[301]='beacon';m[302]='snow snow_block';m[133]='emerald_block'
   m[600]=crops;m[601]=gardens;m[999]='water'
   s=props('block',m)
  if s!=b:edits.append(n);d[n]=s
 if f.name.startswith('RRe36') and not any(k.startswith('shaders/world1/') for k in d):
  # v10.1 提供 lib/end 的末地环境光和参数，但没有 world1 程序入口。
  # 共用无日照管线，使用末地的紫色天光和当下维度的天空、雾色，不改变原下界。
  assert all('shaders/lib/end/'+k in d for k in ('nvars.glsl','opt.glsl'))
  group={k.replace('shaders/world-1/','shaders/world1/'):b.replace(b'/lib/nether/',b'/lib/end/')
         for k,b in d.items() if k.startswith('shaders/world-1/') and k.endswith(('.vsh','.fsh'))}
  assert len(group)==40 and any(b'/lib/end/nvars.glsl' in b for b in group.values())
  d.update(group)
  edits+=sorted(group)
 return d,edits
def emit(n,d):
 with zipfile.ZipFile(out/n,'w') as z:
  # G8 的 ShaderPackZip.hasDirectory 调用 ZipFile.getEntry，只有子文件时不会自动识别目录。
  # 按原有维度生成显式目录条目，防止配置项和各维度专用程序被忽略。
  for folder in sorted({m[1]for key in d if (m:=re.match(r'^(shaders/world-?\d+/)',key))}):
   z.writestr(zipfile.ZipInfo(folder),b'')
  for key,v in d.items():
   zi=zipfile.ZipInfo(key);zi.compress_type=zipfile.ZIP_DEFLATED;z.writestr(zi,v)
 with zipfile.ZipFile(out/n) as z:assert not z.testzip()
def pack(f):
 n=f.name; keys=[]
 if n.startswith(('Chocapic','Octacapic')):
  x=next((x for x in ['Extreme','Ultra','High'] if x in n),'Medium')
  return 'Chocapic13_V9_'+x+('_NoWaving' if 'no waving' in n else '')+'.zip'
 if n.startswith('BSL'):return 'BSL_v10.1.9.zip'
 if n.startswith('Sildurs'):return "Sildur's Vibrant Shaders v2.03 "+n.split('v1.08 ')[1].replace('High - MotionBlur','High-MB')
 if n.startswith('Trilitons'):return 'Trilitons V8.zip'
 if n.startswith('Continuum'):return 'Continuum-2.0.5.zip'
 if n.startswith('RRe36'):return 'RRe36-shader_v10.1.zip'
 if n in ['SEUS v10.1 Ultra.zip','SEUS v10.2 Preview1 Ultra.zip','SEUS v10.1 Standard.zip']:return 'SEUS-v11.0 - MC1.16.5.zip'
def build():
 records={};versions=json.loads(pathlib.Path('sources.json').read_bytes())
 out.mkdir(exist_ok=True)
 for name,info in versions.items():
  f=up/name
  if not f.is_file() or hashlib.sha256(f.read_bytes()).hexdigest()!=info['sha256']:raise SystemExit('上游文件缺失或已变化 '+str(f))
 for name in list(versions):
  f=up/name
  d,edits=official(f)
  if edits:emit(f.name,d)
  else:(out/f.name).write_bytes(f.read_bytes())
  versions[f.name]['修补文件']=edits
  if f.name=='Chocapic13_V9_High.zip':
   n='Chocapic13_V9_High_NoWaving.zip'
   d={k:v.replace(b'#define WAVY_PLANTS',b'//#define WAVY_PLANTS') if k.endswith(('.glsl','.vsh','.fsh')) else v for k,v in d.items()}
   emit(n,d)
   versions[n]={**versions[f.name],'修补文件':edits+['按原版 High no waving 关闭 WAVY_PLANTS']}
 for f in sorted(p.iterdir()):
  dest=pack(f)
  row={'原文件':f.name,'原包内容指纹':fingerprint(read_original(f))}
  if not dest or dest.startswith('SEUS-v11'):
   a=f if not dest else alt/'SEUS-v11.0.zip'
   dest=dest or (f.stem if f.is_file() else f.name)+' - MC1.16.5.zip'
   if dest not in versions:
    d,stats=patch_old(read_original(a));emit(dest,d)
    versions[dest]={'本机源':str(a),'原包内容指纹':fingerprint(read_original(a)),'适配统计':stats}
  row['升级文件']=dest
  assert (out/dest).exists(),dest
  records[f.name]=row
 for n,r in versions.items():
  if 'sha256' in r:r['上游SHA256']=r.pop('sha256')
  with zipfile.ZipFile(out/n)as z:
   dims=sorted({m[1]for key in z.namelist()if (m:=re.match(r'^(shaders/world-?\d+/)',key))})
   assert set(dims).issubset(z.namelist()),(n,dims)
   r['独立维度目录']=dims
  r['部署SHA256']=hashlib.sha256((out/n).read_bytes()).hexdigest()
 pathlib.Path('manifest.json').write_text(json.dumps({'原包':list(records.values()),'部署包':versions},ensure_ascii=False,indent=2),encoding='utf8')
 print('原包',len(records),'部署', len(versions),'农作物',len(crops),'花园',len(gardens))
if __name__=='__main__':build()


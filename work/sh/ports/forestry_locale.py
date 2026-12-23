"""从当前 Forestry 包附带的简中词库与手册提取译文，再补齐 1.16 新增语言键。"""
from pathlib import Path
import collections,json,re,zipfile

def generate_locale(path,data,serial):
 with zipfile.ZipFile(path) as z:
  def load(lang):
   return dict(line.split('=',1) for line in z.read('assets/forestry/lang/'+lang+'.lang').decode('utf-8-sig').splitlines() if '=' in line and line[0]!='#')
  en,cn=load('en_us'),load('zh_cn')
  source=json.loads(z.read('assets/forestry/lang/en_us.json'))
  def norm(t):return re.sub(r'[^a-z0-9%]','',re.sub(r'\$\([^)]*\)','',t.lower()))
  vocab={}
  for k,v in en.items():
   if k in cn:vocab.setdefault(norm(v),cn[k])
  def extend(x,y):
   if isinstance(x,str) and isinstance(y,str):
    if x!=y and re.search('[\u3400-\u9fff]',y):vocab[norm(x)]=y
   elif isinstance(x,list) and isinstance(y,list):
    if len(x)==len(y):
     for u,v in zip(x,y):extend(u,v)
   elif isinstance(x,dict) and isinstance(y,dict):
    for k in x:
     if k in y:extend(x[k],y[k])
  for path in z.namelist():
   if '/manual/en_us/' not in path or not path.endswith('.json'):continue
   try:extend(json.loads(z.read(path)),json.loads(z.read(path.replace('/en_us/','/zh_cn/'))))
   except (KeyError,ValueError):continue
  
  extra=json.loads(Path(__file__).with_name('forestry_zh.json').read_text(encoding='utf8'))
  loc={}
  arguments=lambda t: sorted(re.findall(r'%(?:[0-9]+\$)?[sdif]',t))
  for k,v in source.items():
   if k=='_comment': continue
   s=extra.get(k,cn.get(k,vocab.get(norm(v),'')))
   for a,b in {'%TYPE':'%1$s','%PRIMARY':'%1$s','%SECONDARY':'%2$s','%USED':'%1$s','%SIZE':'%2$s'}.items():
    if a not in v:s=s.replace(a,b)
   if '%s' in s and '%1$s' in v and '%s' not in v:
    indices=iter(re.findall(r'%[0-9]+\$s',v))
    s=re.sub(r'%s',lambda m:next(indices),s)
   assert s and arguments(v)==arguments(s),(k,v,s)
   assert k in extra or re.search('[\u3400-\u9fff]',s),(k,s)
   assert sorted(re.findall(r'%[A-Z]+',v))==sorted(re.findall(r'%[A-Z]+',s)),(k,s)
   # 旧版位图字体把全角空格画成特殊占位方块，统一使用普通空格。
   loc[k]=s.replace('\u3000',' ')
  data['assets/forestry/lang/zh_cn.json']=serial(loc)
  # 该手册已启用 i18n。保持原有配方与跳页链接，按客户端语言提供翻译入口。
  root='data/forestry/patchouli_books/foresters_manual/'
  assert json.loads(z.read(root+'book.json'))['i18n']
  for name in z.namelist():
   if name.startswith(root+'en_us/') and name.endswith('.json'):
    # 原包有两处单行注释，转换为标准 JSON 才能交给离线验证器。
    content=re.sub(rb'(?m)^[ \t]*//[^\n]*',b'',z.read(name))
    # 原包有三个直接写在章节里的英文名称，语言文件无法覆盖。
    for old,new in [('Trade Station','交易站'),('Circuit Boards','电路板'),('Electron Tubes','电子管')]:
     content=content.replace(json.dumps(old).encode('utf8'),json.dumps(new,ensure_ascii=False).encode('utf8'))
    json.loads(content)
    for nameKey in re.findall(r'"((?:for\.gui\.book\.patchouli|item\.forestry|block\.forestry)\.[a-zA-Z0-9_.]+)"',content.decode('utf8')):
     assert nameKey in loc,nameKey
    data[name.replace('/en_us/','/zh_cn/')]=content
  return loc


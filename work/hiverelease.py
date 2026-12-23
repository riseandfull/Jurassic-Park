from base import *
w=W
v=load(W/'round6.json')
v=[r for r in v if not r['本轮文件'].startswith('Gendustry-')]
assert len(v)==9
name='Gendustry-1.16.5-local-1.0.jar'
def fp(p):return hashlib.sha256(p.read_bytes()).hexdigest()
def digest(f):return fp(f)
new=W/'trial/mods'/name
old=W/'baseline05/mods'/name
assert fp(new)==fp(w/'sh/mods'/name) and fp(g/'mods'/name)==fp(old)
assert all(fp(g/'mods'/i['本轮文件'])==i['SHA256'] for i in v)
v.append(dict(本轮文件=name,旧文件=name,SHA256=fp(new),原SHA256=fp(old)))
dump(w/'round6.json',v)
target=out/'升级记录/回退包-0.5.0-十项.zip'
with zipfile.ZipFile(target,'w',compression=zipfile.ZIP_DEFLATED) as z:
 for item in v:z.write(w/'baseline05/mods'/item["旧文件"],'mods/'+item["旧文件"])
 z.write(w/'round6.json','十项变更.json')
 for path in (w/'baseline05/outputs').iterdir():
  if path.suffix in ('.md','.json','.zip'):z.write(path,'第一轮说明/'+path.name)
 z.writestr('回退说明.txt','退出游戏并备份存档。按十项变更.json 移出新版本的十项，在原模组目录放回本压缩包 mods 中的对应十项，禁止两个 JurassiCraft 共存。仅建议恢复升级前的存档。此包仅限本机恢复。'.encode('utf-8-sig'))
with zipfile.ZipFile(target) as z:
 assert not z.testzip()
 for i in v:assert hashlib.sha256(z.read('mods/'+i['旧文件'])).hexdigest()==i['原SHA256']
print('已验证十项回退文件',target.stat().st_size)


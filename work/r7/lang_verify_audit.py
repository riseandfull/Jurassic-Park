"""对照英文 JSON 校验实装后的缺项和格式。仅在正式交付前读取用户目录。"""
from lang_merge_audit import *
import argparse
ap=argparse.ArgumentParser(description=__doc__)
ap.add_argument('--candidate',action='store_true',help='检查新构建的材质包')
ap.add_argument('--strict',action='store_true')
args=ap.parse_args()
en,zh=scans()
if args.candidate:
 with zipfile.ZipFile(W/'b/resourcepacks/Jurassic-Fixes-1.16.5.zip')as z:
  for k in z.namelist():
   if re.fullmatch(r'assets/[^/]+/lang/zh_cn\.json',k):
    zh[k.split('/')[1]].update(read(z.read(k)))
result={};err=[];missing=[]
for n,d in sorted(en.items()):
 labels=[k for k in d if not k.startswith('_comment')]
 missing.extend([n,k]for k in labels if k not in zh[n])
 for k in labels:
  if k not in zh[n]:continue
  a,b=d[k],zh[n][k]
  if not isinstance(a,str)or not isinstance(b,str):continue
  if checkformat(a)!=checkformat(b) or a.count('%%')!=b.count('%%'):err.append([n,k,a,b])
 result[n]=dict(英语键数=len(labels),中文键数=sum(k in zh[n]for k in labels))
print('英文键数',sum(r['英语键数']for r in result.values()),'命名空间',len(en),'缺项',len(missing),'格式不一致',len(err))
for row in missing[:6]+err[:10]:print(str(row)[:139])
(R/('lang_verify_audit-'+('candidate'if args.candidate else 'rig')+'.json')).write_text(json.dumps({'覆盖':result,'缺项':missing,'格式不一致':err},ensure_ascii=False,indent=1),'utf8')
if args.strict and (missing or err):sys.exit(1)


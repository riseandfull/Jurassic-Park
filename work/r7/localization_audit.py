"""从匠魂手册已固定的同一提交列出可复用的 1.16 译文，只查询已安装模组。"""
from cfpa_audit import *
rev=json.loads((R/'cfpa-lang.json').read_text('utf8'))['commit']
if __name__=='__main__':
 index=R/'cfpa-available.json'
 if not index.is_file():
  a=gh('git/trees/'+rev)
  for level in ('projects','assets'):
   entry=next(o for o in a['tree']if o['path']==level)
   a=gh('git/trees/'+entry['sha'])
  assert not a['truncated']
  index.write_text(json.dumps([x['path']for x in a['tree']]),'utf8')
 entries=json.loads(index.read_text('utf8'))
 print(rev,len(entries))
 print([e for e in entries if any(s in e for s in ('harvestcraft','bdlib','codechicken','cyclops','colossal-chest','tough-as','ambience','pam-s','water-strainer','mantle','patchouli','vehicle','cooking-for','mine-menu'))])

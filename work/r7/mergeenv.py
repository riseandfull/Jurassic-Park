"""只更新本次更改的开发命令备忘，避免重写未更改的内容。"""
from pathlib import Path
import json
base=Path(__file__).resolve().parent
p=base/'env.txt'
new=json.loads(p.read_text(encoding='utf-8-sig'))
new.update(json.loads((base/'helpers.json').read_text(encoding='utf-8-sig')))
tmp=p.with_suffix('.tmp')
tmp.write_text(json.dumps(new,ensure_ascii=False,indent=1),encoding='utf-8')
assert json.loads(tmp.read_text(encoding='utf-8'))==new
tmp.replace(p)

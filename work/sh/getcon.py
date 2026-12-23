from continuum import *
from download import record, source
import json
raw[0]['value']='2.0.5'; raw[1]['value']='1'
desc=s.post(srv+'GetDownloadDescription',json=raw,timeout=15); print(desc.status_code,desc.text[:650])
r=s.post(srv+'GetDownload',data={**{i['name']:i['value'] for i in raw},**{t['name']:t['value'] for t in soup.select('form#Continuum-form input[name]')}},headers={'Referer':'https://checkout.continuum.graphics/downloads','Origin':'https://checkout.continuum.graphics'},timeout=30)
print([t.status_code for t in r.history],r.url.split("?")[0][:130],r.status_code,r.headers.get('Content-Disposition'),len(r.content))
if r.content[:2]==b'PK':
 name='Continuum-2.0.5.zip'
 record(name,r.content,'https://continuum.graphics/downloads/','https://checkout.continuum.graphics/downloads','官方站获取、ZIP CRC 通过，2.1 正式版需 Focal Engine')
 Path('upstream',name).write_bytes(r.content)
 a=Path('sources.json');a.write_text(json.dumps({**json.loads(a.read_bytes()),**source},indent=2,ensure_ascii=False),encoding='utf8')
else:print(r.text[:120])


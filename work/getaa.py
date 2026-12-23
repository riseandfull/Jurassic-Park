from pathlib import Path
import requests,zipfile,concurrent.futures as c
p=Path('work/aa');p.mkdir(exist_ok=True)
urls={'branches':'https://api.github.com/repos/Ellpeck/ActuallyAdditions/branches?per_page=100','aa.zip':'https://codeload.github.com/Ellpeck/ActuallyAdditions/zip/refs/heads/1.16','aa2.zip':'https://codeload.github.com/Ellpeck/ActuallyAdditions/zip/refs/heads/1.16.5','build':'https://raw.githubusercontent.com/Ellpeck/ActuallyAdditions/1.16/build.gradle','ss.jar':'https://repo.maven.apache.org/maven2/net/md-5/SpecialSource/1.11.4/SpecialSource-1.11.4-shaded.jar','maven':'https://maven.ellpeck.de/de/ellpeck/actuallyadditions/ActuallyAdditions/maven-metadata.xml','archive':'https://api.github.com/repos/Ellpeck/ActuallyAdditions/commits?until=2023-09-30T00:00:00Z&per_page=1'}
def f(k):
 try:
  r=requests.get(urls[k],timeout=25);print(k,r.status_code,len(r.content),flush=True)
  if r.ok:
   (p/k).write_bytes(r.content)
   if k=='branches':print([x['name'] for x in r.json()])
   if k=='archive':print(r.json()[0]['sha'])
   if k=='maven':print(r.text[-300:])
 except Exception as e:print(str(e)[:120])
with c.ThreadPoolExecutor(8) as pool:list(pool.map(f,urls))

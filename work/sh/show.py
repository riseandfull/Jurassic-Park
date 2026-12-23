from net import *
from bs4 import BeautifulSoup
for k in ['bsl','sildur']:
 for v in json.loads((P/k).read_bytes())[:12]: print(k,v['name'],'1.16.5' in v['game_versions'],v['loaders'],[f['filename'] for f in v['files']])
for k in ['seus','kuda','bslo']:
 print(k)
 soup=BeautifulSoup((P/k).read_bytes(),'html.parser');print([(l.get_text(strip=True)[:30],l['href']) for l in soup.select('a[href]') if any(t in str(l).lower() for t in ['zip','down','curseforge','seus-','modrinth'])][:20])

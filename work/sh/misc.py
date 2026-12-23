from scan import *
for f in pathlib.Path("shaderpacks").glob('*.zip'):
 if not f.name.startswith(('BSL','Sildur')):continue
 d=read_original(f)
 print(f.name)
 for n,b in d.items():
  if 'basic.' in n or 'deferred.' in n:
   lines=[l for l in b.decode('latin1').splitlines() if l.strip().startswith(('#version','flat ','varying flat')) or 'fogColor' in l]
   if lines:print(n,lines[:6])
 if f.name.startswith('Sildur'):break
from bs4 import BeautifulSoup
t=pathlib.Path('net/contnew').read_bytes(); print(str(BeautifulSoup(t,'html.parser').find('iframe'))[:700])
from net import *
get(('legacy','https://rre36.com/legacy-projects'));soup=BeautifulSoup((P/'legacy').read_bytes(),'html.parser');print(soup.get_text(' ',strip=True)[:1400]);print([(l.get_text(strip=True)[:30],l['href']) for l in soup.select('a[href]') if any(t in str(l).lower() for t in ['zip','down','curseforge','seus-','modrinth','legacy'])][:22])

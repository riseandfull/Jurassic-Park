from net import *
from bs4 import BeautifulSoup
with pool.ThreadPoolExecutor(8) as e: list(e.map(get,{'renewed':'https://sonicether.com/shaders/download/renewed-v1-0-1/','cfch':'https://api.cfwidget.com/367167','contnew':'https://continuum.graphics/downloads/','robobo':'https://robobo1221.net/','rr36new':'https://rre36.com/','kudac':'https://api.cfwidget.com/minecraft/shaders/kuda-shaders','seusold':'https://sonicether.com/shaders/download/v11-0/','kudap':'https://dedelner.net/downloads/kuda-shaders/'}.items()))
for k in ['renewed','contnew','rr36new','seusold','kudap']:
 if not (P/k).exists():continue
 soup=BeautifulSoup((P/k).read_bytes(),'html.parser');print(k,[(l.get_text(strip=True)[:30],l['href']) for l in soup.select('a[href]') if any(t in str(l).lower() for t in ['zip','down','curseforge','seus-','modrinth','legacy'])][:22])

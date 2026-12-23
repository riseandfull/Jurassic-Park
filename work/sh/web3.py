from net import *
from bs4 import BeautifulSoup
with pool.ThreadPoolExecutor(2) as e: list(e.map(get,{'rr10':'https://rre36.com/legacy/rre36s-shader/rre36s-shader-v10','con2':'https://checkout.continuum.graphics/downloads'}.items()))
for k in ['rr10','con2']:
 if not (P/k).exists():continue
 soup=BeautifulSoup((P/k).read_bytes(),'html.parser');print(k,soup.get_text(' ',strip=True)[370:1750],[(l.get_text(strip=True)[:22],l['href']) for l in soup.select('a[href]') if any(t in str(l['href']).lower() for t in ['zip','down','legacy','mediafire'])][:10]);print([l.get('src') for l in soup.select('script[src]')][-10:])
from scan import *
for n in ['BSL_v10.1.9.zip',"Sildur's Vibrant Shaders v2.03 Lite.zip"]:
 d=read_original(pathlib.Path('shaderpacks')/n)
 for k,b in d.items():
  if k in ['shaders/world1/deferred.fsh','shaders/program/gbuffers_basic.glsl']:
   lines=b.decode('latin1').splitlines()
   for i,l in enumerate(lines):
    if 'fogColor;' in l or 'flat varying vec4' in l:print(k,'\n'.join(lines[i-5:i+5]))

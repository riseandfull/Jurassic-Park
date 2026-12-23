import requests
from bs4 import BeautifulSoup
from pathlib import Path
srv='https://checkout.continuum.graphics/Downloads/'
s=requests.Session();r=s.get('https://checkout.continuum.graphics/downloads',timeout=15)
soup=BeautifulSoup(r.content,'html.parser')
form=soup.select('[form="Continuum-form"]')
raw=[{'name':e['name'],'value':e.get('value')} for e in form];print(raw)
def opts(options):
 r=s.post(srv+'GetDownloadOptions',json=options,timeout=10)
 print(r.status_code,r.text[:1200])
 return r.json()
if __name__=='__main__':opts(raw)

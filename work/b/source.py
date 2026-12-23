from cf import *
sources={'forestry':'ForestryMC/ForestryMC','gendustry':'bdew/gendustry','graves':'FireBall1725/Graves','harvester-scythe':'jorvacoding/HarvestScythe','immersive-craft':'McJty/ImmersiveCraft','inventory-tweaks':'Inventory-Tweaks/inventory-tweaks','malisiscore':'Ordinastie/MalisisCore','sonar-core':'SonarSonic/Sonar-Core','the-spice-of-life':'squeek502/SpiceOfLife','torch-arrows':'ToroCraft/TorchArrows','totemic':'TotemicMC/Totemic','twintails':'hea3ven/TwinTails','veinminer':'portablejim/VeinMiner','inventory-tweaks-renewed':'Landmaster/InvTweaksReborn','inventory-tweaks-renewed2':'Yuitakaa/Inventory-Tweaks-Renewed'}
def check(k):
 try:
  r=requests.get('https://api.github.com/repos/'+sources[k],timeout=12)
  j=r.json()
  print(k,r.status_code,j.get('html_url'),j.get('description'),j.get('fork'),flush=True)
  return (k,j.get('html_url'))
 except Exception as e:print(k,e);return (k,None)
with cf.ThreadPoolExecutor(6) as pool:Path('src.json').write_text(json.dumps(dict(pool.map(check,sources))))

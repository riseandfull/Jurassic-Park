import requests,pathlib,re,concurrent.futures,json
slugs=['MoreShearables','NoMoreRecipeConflict','DurabilityShow','AppleShields','ExperienceRings','CustomDrones minecraft','ActuallyAdditions 1.16.5','Bullseye Forstride','Binocular minecraft mod']
def get(s):
 try:
  r=requests.get('https://api.github.com/search/repositories',params={'q':s,'per_page':8},timeout=18);print(s,r.status_code,[e['full_name'] for e in r.json().get('items',[])])
 except Exception as e:print(s,repr(e))
with concurrent.futures.ThreadPoolExecutor(3) as e:list(e.map(get,slugs))

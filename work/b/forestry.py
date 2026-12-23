from grab import *
url='https://modmaven.dev/net/sengir/forestry/forestry-1.16.5/6.0.14/'
name='forestry-1.16.5-6.0.14.jar'
print(requests.get(url).text)
print(requests.get('https://raw.githubusercontent.com/ForestryMC/ForestryMC/dev-1.16.5/gradle.properties').text)
sha=requests.get(url+name+'.sha512').text.strip()
print(sha)
data=requests.get(url+name).content
print(hashlib.sha512(data).hexdigest(),len(data))
assert sha==hashlib.sha512(data).hexdigest()
(Path('mods')/name).write_bytes(data)
fetch(dict(id='12345',name=name,filesize=len(data),sha512=sha,url=url+name,type='alpha',uploaded_at='2022-07-06'))

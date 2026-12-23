from cf import *
import subprocess,io
r=requests.get('https://maven.minecraftforge.net/de/oceanlabs/mcp/mcp_snapshot/20210309-1.16.5/mcp_snapshot-20210309-1.16.5.zip')
print(r.status_code)
if r.status_code==200:
 z=zipfile.ZipFile(io.BytesIO(r.content))
 for n in ('methods.csv','fields.csv'):Path(n).write_bytes(z.read(n))

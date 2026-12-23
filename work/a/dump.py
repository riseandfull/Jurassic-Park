import pathlib, csv, subprocess, re, sys
md={r[0]:r[1] for file in ['fields','methods'] for r in csv.reader(pathlib.Path('ref',file+'.csv').open(encoding='utf-8'))}
cp=pathlib.Path('../compilecp.txt').read_text(encoding='utf-8-sig').strip()+';mods/*'
if __name__=='__main__':
 args=sys.argv[1:]
 for i,name in enumerate(args):
  if name.startswith('forge.'):args[i]='net.minecraft'+name
  elif not name.startswith(('net.','lazy.','com.')):args[i]='net.minecraft.'+name
 p=subprocess.run(['javap','-classpath',cp]+args,capture_output=True)
 output=re.sub(r'\b(?:func|field)_[\w_]+',lambda m:md.get(m[0],'')+'@'+m[0],p.stdout.decode('utf8',errors='ignore'))
 print(re.sub(r'net\.minecraft(?:forge)?\.[a-z.]+\.','',output),p.stderr.decode(errors='ignore'))

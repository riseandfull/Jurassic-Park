from base import *
s=W/'jc/src/Jurassic.java'
txt=s.read_text('utf8')
if 'func_230254_b_' not in txt:
 txt=txt.replace('        final Feeding.Appetite appetite;', (W/'feed/manual.txt').read_text('utf-8-sig')+'\n        final Feeding.Appetite appetite;')
 s.write_text(txt,encoding='utf8')
assert 'func_230254_b_' in txt
if 'decor' in sys.argv:
 parts=W/'decor'
 if (parts/'decor.py.txt').stat().st_size<1000:raise Exception("尚未完成")
 shutil.copy2(parts/'Decor.java',W/'jc/src/Decor.java')
 if 'Decor.init' not in txt:
  txt=txt.replace('Lab.init(bus);','Decor.init(bus);Lab.init(bus);')
  s.write_text(txt,encoding='utf8')
 f=W/'jc/build.py'
 t=f.read_text('utf8')
 if '# 园区扩展' in t:t=t.split('# 园区扩展')[0]+t.split('# 扩展结束\n')[1]
 i=t.index("for k,v in [('en_us',en)")
 f.write_text(t[:i]+'# 园区扩展\n'+(parts/'decor.py.txt').read_text('utf-8-sig')+'\n# 扩展结束\n'+t[i:],encoding='utf8')


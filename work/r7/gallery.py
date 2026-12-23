# 十一幅壁画沿用原像素比例，使用 1.16 的挂画图集。
for key in 'creation_lab fossils hunt_left hunt_middle hunt_right mosasaurus park_entrance riding sketch triceratops valley'.split():
 put(A+'textures/painting/mural_'+key+'.png',z.read(A+'textures/murals/'+key+'.png'))
name('entity','mural','侏罗纪壁画')
item('mural','侏罗纪壁画')
recipe('mural','IWI/WPW/IWI',{'I':'iron_ingot','W':'white_wool','P':'painting'})
music='jurassicraft_theme dont_move_a_muscle troodons_and_raptors'.split()
for song,cn in zip(music,['侏罗纪工艺主题曲','别动','伤齿龙与迅猛龙']):
 disc='disc_'+song
 item(disc,'音乐唱片',song)
 zh['item.jurassicraft.'+disc+'.desc']=cn
 en['item.jurassicraft.'+disc+'.desc']=song.replace('_',' ').title()
 sounds['music_disc.'+song]={'sounds':[{'name':N+'music/'+song,'stream':True}]}
 path=A+'sounds/music/'+song+'.ogg'
 put(path,z.read(path))
put('data/minecraft/tags/items/music_discs.json',{'replace':False,'values':[N+'disc_'+k for k in music]})
def chest_entry(key,w=1,many=False):
 obj={'type':'minecraft:item','name':N+key,'weight':w}
 if many:obj['functions']=[{'function':'minecraft:set_count','count':{'type':'minecraft:uniform','min':1,'max':3}}]
 return obj
put(D+'loot_tables/chests/relics.json',{'type':'minecraft:chest','pools':[
 {'rolls':{'min':1,'max':2},'entries':[chest_entry('action_figure_'+k) for k in species]},
 {'rolls':{'min':1,'max':2},'entries':[chest_entry('plant_fossil',40,True),chest_entry('twig_fossil',40,True),chest_entry('amber',15),chest_entry('amber_aphid',15)]+[chest_entry(k+'_skull',20) for k in species]},
 {'rolls':{'min':0,'max':2},'entries':[chest_entry('disc_'+k) for k in music]}]})


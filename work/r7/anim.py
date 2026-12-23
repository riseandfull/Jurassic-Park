from pathlib import Path
w=Path(__file__).resolve().parents[1]
root=w/'jc';j=root/'src'
def path(name):return j/(name+'.java')
def edit(name,old,new):
 p=path(name);s=p.read_text('utf-8-sig')
 if old in s:p.write_text(s.replace(old,new),encoding='utf8')
p=root/'build.py'
s=p.read_text('utf-8-sig').replace('import io,os,sys,','import re,io,os,sys,') if 'import re,io,os,sys,' not in p.read_text('utf-8-sig') else p.read_text('utf-8-sig')
a=s.index(" base=pose(prefix+'idle.tbl')")
e=s.index("def name(k,n,cn)",a)
s=s[:a]+""" base=pose(prefix+'idle.tbl')
 groups={'walk':'walk','run':'run','swim':'swim','sleep':'sleep','rest':'rest','death':'death','eat':'eat','drink':'drink','spit':'spit','prepare':'prepare','leap':'leap','land':'land','roar':'roar','call':'calling|talk|speak','peck':'peck','look':'look','head':'head','hurt':'injured','attack':'attack'}
 base['clips']={};files=[]
 for group,pattern in groups.items():
  frames=sorted([i for i in z.namelist() if i.startswith(prefix) and i.endswith('.tbl') and re.match(pattern,i[len(prefix):])],key=lambda x:re.sub(r'[0-9]+',lambda m:m[0].zfill(3),x))
  if frames:base['clips'][group]=[1+len(files),len(frames)]
  files.extend(frames)
 base['steps']=base['clips']['walk'][1]
 for path in files:
  other=pose(path)['bones']
  byname={b['name']:b for b in other}
  for i,b in enumerate(base['bones']):
   cur=other[i] if len(other)>i and other[i]['name']==b['name'] else byname.get(b['name'],b)
   frame=list(cur['frames'][0])
   for j in range(3,6):
    orig=b['frames'][0][j]
    frame[j]=round(orig+(frame[j]-orig+math.pi)%(math.pi*2)-math.pi,6)
   b['frames'].append(frame)
 print(n,len(base['bones']),len(files),'帧')
 put(A+'poses/'+n+'.json',base)
 for sex in ['male','female']:
  for layer in ['adult','eyelid']:
   t=n+'_'+sex+'_'+layer+'.png'
   put(A+'textures/entity/'+t,z.read(A+'textures/entities/'+n+'/'+t))
 for event in ['living','hurt','death','attack','spit','roar','call','breath','bark']:
  key=n+'_'+event
  snds=[i for i in z.namelist() if i.startswith(A+'sounds/dinosaurs/'+n+'/'+key) and i.endswith('.ogg')]
  if not snds:continue
  sounds[key]={'sounds':[N+i[len(A+'sounds/'):-4] for i in snds]}
  for i in snds:put(i,z.read(i))
""" +s[e:]
p.write_text(s,encoding='utf8')
p=path("Client")
s=p.read_text('utf-8-sig')
if 'class Eyelids' not in s:
 s=s.replace('                @Override public ResourceLocation func_110775_a(Dino d){','''                {func_177094_a(new Eyelids(this));}
                @Override public ResourceLocation func_110775_a(Dino d){''')
 a=s.index('    // 转换后的每个关节')
 e=s.index('    static final class Body',a)
 s=s[:a]+'''    static final class Eyelids extends net.minecraft.client.renderer.entity.layers.LayerRenderer<Dino,Body>{
        Eyelids(MobRenderer<Dino,Body> parent){super(parent);}
        @Override public void func_225628_a_(MatrixStack m,net.minecraft.client.renderer.IRenderTypeBuffer buf,int light,Dino d,float a,float b,float c,float e,float f,float g){
            if(d.func_82150_aj()||!d.life.has(Life.SLEEP)&&!d.life.dead()&&d.field_70173_aa%100>=4)return;
            ResourceLocation tex=new ResourceLocation(Jurassic.ID,"textures/entity/"+d.k.id+(d.life.has(Life.MALE)?"_male":"_female")+"_eyelid.png");
            func_229141_a_(func_215332_c(),tex,m,buf,light,d,1,1,1);
        }
    }
    // 旧模型每个关节的局部坐标、欧拉角插值；旋转取短弧，防止越过正负 π 时整圈翻转。
    static final class Part {
        ModelRenderer bone;
        float[][] frames;
        String name;
        Part(ModelRenderer bone,float[][] frames,String name){this.bone=bone;this.frames=frames;this.name=name;}
        float value(int a,int b,float mix,float weight,int i){
            float idle=frames[0][i],delta=frames[b][i]-frames[a][i];
            if(i>2)delta=(float)Math.IEEEremainder(delta,2*Math.PI);
            return idle+(frames[a][i]-idle+delta*mix)*weight;
        }
    }
''' +s[e:]
 s=s.replace('        int steps;', '''        int steps;
        final Map<String,int[]> clips=new HashMap<>();''').replace('                Gson gson=new Gson();','''                Gson gson=new Gson();
                if(data.has("clips"))for(Map.Entry<String,JsonElement> entry:data.getAsJsonObject("clips").entrySet())
                    clips.put(entry.getKey(),gson.fromJson(entry.getValue(),int[].class));''')
 a=s.index('            float frame=')
 e=s.index('            for(Part part:parts)',a)
 s=s[:a]+'''            Life l=d.life;int act=l.get(Life.ACTION);
            float since=Math.max(0,(int)d.field_70170_p.func_82737_E()-l.get(Life.START)+age-d.field_70173_aa);
            boolean fixed=l.dead()||l.resting()||l.has(Life.SITTING);
            String name=l.dead()?"death":l.has(Life.SLEEP)?"sleep":l.has(Life.REST)||l.has(Life.SITTING)?"rest":act>0&&act<Life.CLIPS.length?Life.CLIPS[act]:"";
            if(!clips.containsKey(name)){
                if(name.equals("roar")||name.equals("head"))name="call";
                if(!clips.containsKey(name))name="";
            }
            boolean loop=name.isEmpty();
            if(loop)name=d.func_70090_H()&&clips.containsKey("swim")?"swim":weight>.68f&&clips.containsKey("run")?"run":"walk";
            int[] range=clips.get(name);if(range==null)range=clips.get("walk");
            int first=range[0],count=range[1];float frame;
            if(loop){frame=Math.abs((swing*.10f*count)%count);weight=Math.min(1,weight*1.5f);}
            else if(fixed){frame=l.dead()?Math.min(count-1,since/5):count-1;weight=1;}
            else {
                float progress=Math.min(1,since/Life.DURATION[act]);
                frame=(count-1)*progress;
                weight=Math.min(1,Math.min(progress,1-progress)*5);
            }
            int a=first+(int)frame,b=first+(loop?((int)frame+1)%count:Math.min(count-1,(int)frame+1));
            float mix=frame-(int)frame;
            if(fixed){yaw=0;pitch=0;}
''' +s[e:]
 s=s.replace(',bite);',');').replace('if(part.name.startsWith("tail"))','if(!fixed&&part.name.startsWith("tail"))').replace('pitch*.01f+.018f*(float)Math.sin(age*.1)','pitch*.01f+(fixed?0:.018f*(float)Math.sin(age*.1))')
 p.write_text(s,encoding='utf8')
p=path('Life')
s=p.read_text('utf8')
if 'SITTING=16' not in s:
 s=s.replace('DEAD=4,REST=8','DEAD=4,REST=8,SITTING=16').replace('order=n;wake();','order=n;flag(SITTING,n==SIT);wake();').replace('order=owner==null?0:Math.floorMod(n.func_74762_e("Order"),3);','order=owner==null?0:Math.floorMod(n.func_74762_e("Order"),3);flag(SITTING,order==SIT);')
 s=s.replace('    static final String[] ORDERS=', '''    static final Map<String,net.minecraftforge.fml.RegistryObject<SoundEvent>> EXTRA=new HashMap<>();
    static void noise(Dino d,String key,float volume){
        net.minecraftforge.fml.RegistryObject<SoundEvent> event=EXTRA.get(d.k.id+"_"+key);
        if(event!=null)d.func_184185_a(event.get(),volume,1f);
    }
    static final String[] ORDERS=''')
 s=s.replace('        set(ACTION,n);set(START,','''        if(n==SPIT||n==ATTACK||n==ROAR||n==CALL)noise(d,n==CALL&&d.k==Kind.VELOCIRAPTOR?"bark":CLIPS[n],.88f);
        set(ACTION,n);set(START,''').replace('        if(attackDelay>0)attackDelay--;','''        if(!locked()&&d.field_70173_aa%62==0)noise(d,"breath",.36f);
        if(attackDelay>0)attackDelay--;''')
 s=s.replace('        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener', '''        for(String id:new String[]{"dilophosaurus_spit","parasaurolophus_call","tyrannosaurus_breath","tyrannosaurus_roar","velociraptor_attack","velociraptor_bark","velociraptor_breath"})EXTRA.put(id,sound(id));
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener''')
 p.write_text(s,encoding='utf8')


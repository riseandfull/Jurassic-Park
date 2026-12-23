"""将 r59 生成器中的果酱屋和四种特色作物田写成 1.16 拼图结构。"""
import gzip
import random
import struct

def _kind(value):
    return {int:3,str:8,list:9,dict:10}[type(value)]

def _encode(value):
    # 这里只需整型、ASCII 字符串、列表和复合标签，复建不依赖额外 NBT 库。
    kind=_kind(value)
    if kind==3:return struct.pack(">i",value)
    if kind==8:
        data=value.encode("ascii")
        return struct.pack(">H",len(data))+data
    if kind==9:
        t=_kind(value[0]) if value else 10
        if any(_kind(v)!=t for v in value):raise ValueError("结构列表类型不一致")
        return struct.pack(">Bi",t,len(value))+b"".join(_encode(v) for v in value)
    return b"".join(bytes([_kind(v)])+_encode(k)+_encode(v) for k,v in value.items())+b"\x00"

class Blueprint:
    def __init__(self,x,y,z):
        self.size=[x,y,z]
        self.blocks={}
        self.states=[]
        self.fill(0,0,0,x-1,y-1,z-1,"air")
    def set(self,x,y,z,name,nbt=None,**props):
        if not all(0<=i<limit for i,limit in zip((x,y,z),self.size)):raise ValueError((x,y,z))
        state={"Name":name if ":" in name else "minecraft:"+name}
        if props:state["Properties"]={k:str(v) for k,v in props.items()}
        if state not in self.states:self.states.append(state)
        item={"pos":[x,y,z],"state":self.states.index(state)}
        if nbt:item["nbt"]=nbt
        self.blocks[(x,y,z)]=item
    def fill(self,x,y,z,a,b,c,name,**props):
        for j in range(y,b+1):
            for k in range(z,c+1):
                for i in range(x,a+1):self.set(i,j,k,name,**props)
    def connection(self,x,y,z,orientation,goal,pool,final):
        self.set(x,y,z,"jigsaw",orientation=orientation,nbt={
            "id":"minecraft:jigsaw","name":"minecraft:"+goal,"target":"minecraft:"+goal,
            "pool":"minecraft:"+pool,"joint":"rollable","final_state":"minecraft:"+final})
    def write(self,r,name):
        record={"DataVersion":2586,"size":self.size,"palette":self.states,"blocks":list(self.blocks.values()),"entities":[]}
        raw=b"\x0a\x00\x00"+_encode(record)
        r.extra[r.data+"structures/village/"+name+".nbt"]=gzip.compress(raw,mtime=0)

def farm(r):
    f=Blueprint(13,4,9)
    # 保持旧尺寸、沟渠位置、56 株作物，播种布局由构建种子固定。
    rng=random.Random(59)
    for x in range(13):
        for z in range(9):
            if x in (0,6,12) or z in (0,8):f.set(x,0,z,"oak_log",axis="y")
            elif x in (3,9):f.set(x,0,z,"water",level=0)
            else:
                f.set(x,0,z,"farmland",moisture=7)
                crop=rng.choice(("flax","coffee","rice","canola"))
                f.set(x,1,z,"actuallyadditions:"+crop,age=rng.randint(1,7))
    f.connection(6,0,0,"north_up","building_entrance","empty","oak_log")
    f.write(r,"mixed_farm")

def house(r):
    h=Blueprint(11,8,12)
    h.fill(0,0,0,10,0,11,"cobblestone")
    h.fill(1,0,8,9,0,10,"grass_block")
    h.fill(2,0,2,8,0,6,"spruce_planks")
    h.set(5,0,1,"spruce_planks");h.set(4,0,7,"spruce_planks")
    h.connection(5,0,0,"north_up","building_entrance","empty","cobblestone_stairs[facing=south]")
    h.connection(3,0,3,"up_north","bottom","village/plains/villagers","spruce_planks")
    for x in (0,10):
        h.fill(x,1,8,x,1,11,"spruce_fence")
        for z in (0,8):h.fill(x,1,z,x,3,z,"spruce_fence")
    h.fill(1,1,11,9,1,11,"spruce_fence")
    for x in (1,9):
        h.fill(x,1,1,x,4,7,"cobblestone")
        h.fill(x,5,2,x,5,6,"cobblestone")
        h.fill(x,2,2,x,3,6,"oak_planks")
        h.fill(x,2,3,x,2,5,"glass_pane")
    for z in (1,7):h.fill(2,1,z,8,4,z,"cobblestone")
    h.fill(4,1,1,6,3,1,"oak_planks")
    h.fill(3,1,7,5,3,7,"oak_planks")
    h.fill(6,3,7,8,3,7,"oak_planks");h.fill(6,2,7,7,2,7,"glass_pane")
    h.set(8,2,7,"oak_planks")
    for x,z,direction in ((5,1,"north"),(4,7,"south")):
        for y,part in ((1,"lower"),(2,"upper")):h.set(x,y,z,"spruce_door",half=part,facing=direction)
    for row in range(3):
        h.fill(0,4+row,row,10,4+row,row,"oak_stairs",facing="south")
        h.fill(0,4+row,8-row,10,4+row,8-row,"oak_stairs",facing="north")
    h.fill(0,6,3,10,6,5,"oak_planks");h.fill(0,7,3,10,7,5,"oak_slab",type="bottom")
    for x in (0,10):
        for z,y in ((1,4),(2,5),(7,4),(6,5)):h.set(x,y,z,"oak_planks")
    h.fill(6,3,2,6,3,4,"oak_slab",type="top");h.fill(5,3,4,5,3,6,"oak_slab",type="top")
    h.fill(6,1,2,6,1,4,"oak_planks");h.fill(5,1,4,5,1,5,"oak_planks")
    for x,z in ((6,2),(5,4),(5,6)):h.fill(x,4,z,x,5,z,"spruce_fence")
    for x,z in ((2,2),(8,2),(2,6)):
        h.set(x,1,z,"spruce_fence");h.set(x,2,z,"oak_leaves",persistent="true")
    h.fill(2,1,3,2,1,5,"oak_stairs",facing="west")
    for x in (3,4,5):
        for z in range(2,7 if x!=5 else 4):
            if (x,z)!=(3,3):h.set(x,1,z,"purple_carpet")
    h.set(8,1,6,"chest",facing="west")
    # 1.16 的村民需要床与职业方块，用手册讲台标注本店的果酱。
    h.set(8,1,3,"pink_bed",facing="north",part="head")
    h.set(8,1,4,"pink_bed",facing="north",part="foot")
    h.set(6,2,3,"actuallyadditions:booklet_stand",facing="east",nbt={
        "id":"actuallyadditions:decoration","Text":"jam_cu_ba_ra","Recipe":0})
    for x,z,d in ((6,0,"north"),(4,0,"north"),(5,8,"south"),(3,8,"south")):h.set(x,2,z,"wall_torch",facing=d)
    for x,d in ((2,"east"),(8,"west")):
        for z in (2,6):h.set(x,3,z,"wall_torch",facing=d)
    h.write(r,"jam_house")

def install(r):
    r.name("entity.minecraft.villager.actuallyadditions.jam_vendor","果酱商人","Jam Vendor")
    for kind,src in (("villager","jam_villager"),("zombie_villager","jam_villager_zombie")):
        data=(r.src/"main/resources"/r.assets/"textures/entity/villager"/(src+".png")).read_bytes()
        r.extra[r.assets+"textures/entity/"+kind+"/profession/jam_vendor.png"]=data
    farm(r);house(r)

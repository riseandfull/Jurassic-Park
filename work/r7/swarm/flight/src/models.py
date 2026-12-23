"""用旧包部件坐标及原贴图生成 MTS 读取的 Wavefront 网格。"""
from pathlib import Path
from math import cos, sin, pi, sqrt
import json


def rotate(v, angles):
    x, y, z = v
    a, b, c = angles
    y, z = y*cos(a)-z*sin(a), y*sin(a)+z*cos(a)
    z, x = z*cos(b)-x*sin(b), z*sin(b)+x*cos(b)
    return x*cos(c)-y*sin(c), x*sin(c)+y*cos(c), z


class Mesh:
    def __init__(self, name, tex):
        self.rows = ["o "+name]
        self.tex = tex
        self.count = self.normals = 0

    def face(self, xyz, uv):
        a, b, c = xyz[:3]
        dx, dy, dz = (b[i]-a[i] for i in range(3))
        ex, ey, ez = (c[i]-a[i] for i in range(3))
        normal = (dy*ez-dz*ey, dz*ex-dx*ez, dx*ey-dy*ex)
        size = sqrt(sum(t*t for t in normal))
        # 旧版 ModelRenderer 用厚度为零的一对四边形表现薄板。
        if size < 1e-9:
            return
        self.rows.append("vn %.7f %.7f %.7f" % tuple(t/size for t in normal))
        self.normals += 1
        u, v, w, h = uv
        s, t = self.tex
        indices = []
        for pos, (xx, yy) in zip(xyz, [(u,v+h),(u+w,v+h),(u+w,v),(u,v)]):
            self.rows.append("v %.7f %.7f %.7f" % tuple(pos))
            self.rows.append("vt %.7f %.7f" % (xx/s, 1.0-yy/t))
            self.count += 1
            indices.append(f"{self.count}/{self.count}/{self.normals}")
        self.rows.append("f "+" ".join(indices))

    def box(self, start, extent, uv, transform=None):
        corners = []
        for i in range(8):
            v = tuple(start[d]+(extent[d] if i & (1<<d) else 0.0) for d in range(3))
            corners.append(transform(v) if transform else v)
        sides = [(0,4,6,2), (5,1,3,7), (4,0,1,5), (2,6,7,3), (1,0,2,3), (4,5,7,6)]
        for index, points in enumerate(sides):
            self.face([corners[i] for i in points], uv[index] if isinstance(uv,list) else uv)

    def output(self):
        assert self.count > 0 and self.count == self.normals*4
        return ("\n".join(self.rows)+"\n").encode("ascii")


def seat():
    # 原 Seat 的木制扶手、框架和前后两片软垫。缩窄外框以适配官方 MC-172 并排座位。
    obj = Mesh("seat", (32,32))
    frame = (24.25,8.25,3.35,11.5)
    pad = (8.25,17.75,8.1,3.3)
    def transform(v):
        x, y, z = v
        return (x*.045, (y+5)*.051, z*.05)
    for x,y,z,w,h,d in [
        (-6,-10,-6,12,3,12),(-8,-10,-6,2,6,12),(6,-10,-6,2,6,12),
        (-8,-10,-8,16,16,2),(-8,-4,-6,2,10,2),(6,-4,-6,2,10,2)
    ]:
        obj.box((x,y,z),(w,h,d),frame,transform)
    obj.box((-6,-7,-6),(12,2,12),pad,transform)
    obj.box((-6,-5,-6),(12,11,2),pad,transform)
    return obj.output()


def propeller(code):
    n, diameter = code//10%10, 70 + code//1000*5
    # 螺旋桨直径以英寸为单位，MTS 模型采用米。
    radius = diameter*.0127
    obj = Mesh("propeller", (16,16))
    mat = (8.35,3.2,.25,8.5)
    obj.box((-.115,-.115,-.15),(.23,.23,.27),mat)
    obj.box((-.075,-.075,.12),(.15,.15,.12),mat)
    width = .135 if diameter < 90 else .185
    for i in range(n):
        def orient(v):
            return rotate(v, (.175,0,2*pi*i/n))
        obj.box((.065,-width/2,-.035),(radius-.065,width,.07),mat,orient)
        obj.box((.23,width/2,-.032),(radius-.37,width*.35,.064),mat,orient)
        if diameter > 90:
            obj.box((radius,-width/3,-.03),(.035,width*.5,.06),mat,orient)
    return obj.output()


def engine(kind):
    small = kind == "small"
    obj = Mesh(kind, (64,33) if small else (16,64))
    # 资料行依次是原 ModelRenderer 的纹理偏移、方块起点、尺寸、转轴位置和三轴旋转。
    records = json.loads(Path(__file__).with_name("engine_"+kind+".json").read_text(encoding="utf8"))
    assert len(records) == (14 if small else 84)
    for u,v,x,y,z,w,h,d,px,py,pz,rx,ry,rz in records:
        def orient(vec):
            xx,yy,zz = rotate(vec,(rx,ry,rz))
            return ((xx+px)/16,-(yy+py)/16,-(zz+pz)/16-(.55 if small else .18))
        faces = [(u,v+d,d,h), (u+d+w,v+d,d,h), (u+d,v,w,d), (u+d+w,v,w,d),
                 (u+d,v+d,w,h), (u+2*d+w,v+d,w,h)]
        obj.box((x,y,z),(w,h,d),faces,orient)
    return obj.output()


def chest():
    # 沿用原机载箱的箱体、箱盖和锁扣，使用原实例已有的箱子贴图。
    obj = Mesh("plane_chest",(64,64))
    boxes = [(-7,0,-7,14,10,14,0,19),(-7,10,-7,14,5,14,0,0),(-1,8,7,2,4,1,0,0)]
    elements = []
    for x,y,z,w,h,d,u,v in boxes:
        faces = [(u,v+d,d,h), (u+d+w,v+d,d,h), (u+d+w,v,w,d), (u+d,v,w,d),
                 (u+2*d+w,v+d,w,h), (u+d,v+d,w,h)]
        obj.box((x,y,z),(w,h,d),faces,lambda p:(p[0]/16,p[1]/16-.1,p[2]/16))
        uv = {}
        for direction,(a,b,c,e) in zip(("west","east","down","up","north","south"),faces):
            uv[direction]={"uv":[a/4,b/4,(a+c)/4,(b+e)/4],"texture":"#box"}
        elements.append({"from":[x+8,y,z+8],"to":[x+8+w,y+h,z+8+d],"faces":uv})
    return obj.output(), {"parent":"minecraft:block/block","elements":elements,
                          "textures":{"box":"jurassicmfs:item/plane_chest","particle":"#box"}}


def skid():
    obj = Mesh("skid", (32,32))
    tex = (16.25,15.25,4.35,6.5)
    obj.box((-.035,-.13,-.05),(.07,.38,.07),tex)
    obj.box((-.035,-.14,-.18),(.07,.46,.07),tex,lambda v:rotate(v,(.61,0,0)))
    obj.box((-.07,-.17,-.31),(.14,.055,.52),tex)
    return obj.output()


def pontoon():
    obj = Mesh("pontoon",(32,32))
    # 图标为斜视图。左右侧板取同一片金属色，避开图标上的斜向高光和透明边缘。
    metal = (15.15,12.12,.65,1.55)
    top = (14.65,11.24,1.05,.48)
    obj.box((-.225,-.29,-2.55),(.45,.54,3.35),metal)
    obj.box((-.25,-.12,-2.49),(.5,.20,3.28),top)
    obj.box((-.18,.25,-2.47),(.36,.085,3.22),top)
    obj.box((-.18,-.22,.74),(.36,.46,.29),metal)
    obj.box((-.15,-.10,1.03),(.30,.34,.22),metal)
    obj.box((-.11,.03,1.25),(.22,.21,.2),metal)
    return obj.output()


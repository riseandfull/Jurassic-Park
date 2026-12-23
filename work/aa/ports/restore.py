"""为作者 1.16 开发分支在独立构建目录应用 r59 补充内容。"""
from pathlib import Path
import json
from . import production,machines,crates,language,coffee,equipment,workshop,gear,discovery,inputter,decoration,village,oil,progress,player,book,banners,phantom,laser,tiles,power,controls,filters,bags,garden,automation,routing,panels,hints,fieldtools,excavation,farming,compat,crops,handtools,disruption,processing,jei

MOD="actuallyadditions"
PORT=Path(__file__).parent
ROOT=Path("de/ellpeck/actuallyadditions/mod")

def registry(s):
    if s.startswith("."): return "minecraft:"+s[1:]
    if ":" in s: return s
    return MOD+":"+s

def ingredient(s):
    if isinstance(s,list):return [ingredient(x) for x in s]
    if s.startswith("#"):return {"tag":s[1:] if ":" in s else "forge:"+s[1:]}
    return {"item":registry(s)}

class Resources:
    def __init__(self,src,tmp):
        self.src,self.tmp,self.extra=src,tmp,{}
        self.assets="assets/actuallyadditions/"
        self.data="data/actuallyadditions/"
        self.language={"zh_cn":{},"en_us":{}}
        self.sources={}

    def patch(self,path,*changes):
        rel=ROOT.parent/(path[3:]+".java") if path.startswith("../api/") else ROOT/(path+".java")
        target=self.tmp/"java"/rel
        original=self.src/"main/java"/rel
        text=self.sources.get(original,original).read_text("utf8")
        for before,after in changes:
            if before not in text: raise ValueError(f"未找到补丁位置 {path}: {before[:90]}")
            text=text.replace(before,after)
        target.parent.mkdir(parents=True,exist_ok=True)
        target.write_text(text,encoding="utf8")
        self.sources[original]=target

    def json(self,key,value):
        self.extra[key+".json"]=json.dumps(value,ensure_ascii=False,sort_keys=True,indent=2).encode("utf8")

    def read(self,key):
        if key+".json" in self.extra:return json.loads(self.extra[key+".json"])
        for root in ("main","generated"):
            f=self.src/root/"resources"/(key+".json")
            if f.exists():return json.loads(f.read_text("utf8"))
        return {}

    def tag(self,path,*values):
        key="data/"+path
        obj=self.read(key) or {"replace":False,"values":[]}
        for x in values:
            if registry(x) not in obj["values"]:obj["values"].append(registry(x))
        self.json(key,obj)

    def name(self,id,zh,en=None):
        self.language["zh_cn"][id]=zh
        self.language["en_us"][id]=en or id.split(".")[-1].replace("_"," ").title()

    def item(self,id,zh,texture=None,en=None):
        self.name("item.actuallyadditions."+id,zh,en)
        tex=texture or "item/"+id
        if not any((self.src/k/"resources"/self.assets/"textures"/(tex+".png")).is_file() for k in ("main","generated")):
            raise ValueError("缺少材质 "+tex)
        self.json(self.assets+"models/item/"+id,{"parent":"minecraft:item/generated","textures":{"layer0":registry(tex)}})

    def block(self,id,zh,model,drop=True,item=True):
        self.name("block.actuallyadditions."+id,zh)
        parent=registry("block/"+id)
        self.json(self.assets+"models/block/"+id,model)
        self.json(self.assets+"blockstates/"+id,{"variants":{"":{"model":parent}}})
        if item:self.json(self.assets+"models/item/"+id,{"parent":parent})
        if drop:self.loot(id,[(id,1)])

    def loot(self,id,drops):
        pools=[]
        for name,n in drops:
            entry={"type":"minecraft:item","name":registry(name)}
            if n!=1:entry["functions"]=[{"function":"minecraft:set_count","count":n}]
            pools.append({"rolls":1,"entries":[entry],"conditions":[{"condition":"minecraft:survives_explosion"}]})
        self.json(self.data+"loot_tables/blocks/"+id,{"type":"minecraft:block","pools":pools})

    def recipe(self,id,info):
        self.json(self.data+"recipes/"+id,info)

    def shaped(self,item,pattern,n=1,key=None,**ingredients):
        rows=pattern.split("/")
        if len(rows)>3 or any(len(r)!=len(rows[0]) or len(r)>3 for r in rows) or set(pattern.replace("/","").replace(" ",""))!=set(ingredients):
            raise ValueError(f"合成表错误 {item} {pattern}")
        self.recipe(key or item,{"type":"minecraft:crafting_shaped","pattern":rows,"key":{k:ingredient(v) for k,v in ingredients.items()},"result":{"item":registry(item),"count":n}})

    def mixed(self,item,*ingredients,n=1,key=None):
        self.recipe(key or item,{"type":"minecraft:crafting_shapeless","ingredients":[ingredient(x) for x in ingredients],"result":{"item":registry(item),"count":n}})

    def furnace(self,src,dst,xp=1.0,blast=False):
        for method,t in ([("smelting",200),("blasting",100)] if blast else [("smelting",200)]):
            self.recipe(method+"/"+src,{"type":"minecraft:"+method,"ingredient":ingredient(src),"result":registry(dst),"experience":xp,"cookingtime":t})

    def crush(self,name,dst,n=1,second=None,chance=1.0):
        out=[{"item":registry(dst),"count":n,"chance":1.0}]
        if second:out.append({"item":registry(second),"count":1,"chance":chance})
        self.recipe("crushing/"+name.lstrip(".").replace("#","tag_").replace("/","_"),{"type":"actuallyadditions:crushing","ingredient":ingredient(name),"result":out})

    def finalize(self):
        for lang,overlay in self.language.items():
            name=self.assets+"lang/"+lang
            self.json(name,{**self.read(name),**overlay})
        files=[self.sources.get(f,f) for f in self.src.glob("main/java/**/*.java") if f.name!="package-info.java"]
        files.extend((PORT/"java").rglob("*.java"))
        files.extend((self.tmp/"generated").rglob("*.java"))
        print("AA 补丁",len(self.sources),"资源",len(self.extra),"配方",sum("/recipes/" in f for f in self.extra))
        return sorted(files),self.extra

def prepare(src,tmp):
    r=Resources(src,tmp)
    r.patch("ActuallyAdditions",("ActuallyItems.init(eventBus);","ActuallyItems.init(eventBus);\n        de.ellpeck.actuallyadditions.mod.jurassic.Frontier.init(eventBus);"))
    r.patch("blocks/ActuallyBlocks",('"crusher_double", () -> new BlockCrusher(false)','"crusher_double", () -> new BlockCrusher(true)'))
    r.patch("items/ActuallyItems",('ITEMS.register("rice", ItemBase::new)','ITEMS.register("rice", () -> new de.ellpeck.actuallyadditions.mod.jurassic.Frontier.Meal(2,.05F,10,false,null,net.minecraft.item.Rarity.UNCOMMON))'))
    production.install(r)
    machines.install(r)
    crates.install(r)
    coffee.install(r)
    equipment.install(r)
    workshop.install(r)
    gear.install(r)
    discovery.install(r)
    inputter.install(r)
    decoration.install(r)
    village.install(r)
    oil.install(r)
    progress.install(r)
    player.install(r)
    book.install(r)
    banners.install(r)
    phantom.install(r)
    laser.install(r)
    tiles.install(r)
    power.install(r)
    controls.install(r)
    filters.install(r)
    bags.install(r)
    garden.install(r)
    automation.install(r)
    routing.install(r)
    language.install(r)
    panels.install(r)
    hints.install(r)
    fieldtools.install(r)
    excavation.install(r)
    farming.install(r)
    compat.install(r)
    crops.install(r)
    handtools.install(r)
    disruption.install(r)
    processing.install(r)
    jei.install(r)
    book.index(r)
    return r.finalize()

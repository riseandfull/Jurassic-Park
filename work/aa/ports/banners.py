"""四种旧图案使用 Forge 的可扩展 BannerPattern，在工作台给旗帜添加一层。"""
def install(r):
    r.recipe("banner",{"type":"actuallyadditions:banner"})
    r.patch("ActuallyAdditions",("BannerHelper.init();","event.enqueueWork(de.ellpeck.actuallyadditions.mod.jurassic.Banners::patterns);"))
    names="white orange magenta light_blue yellow lime pink gray light_gray cyan purple blue brown green red black".split()
    zh="白 橙 品红 淡蓝 黄 黄绿 粉红 灰 淡灰 青 紫 蓝 棕 绿 红 黑".split()
    for id,title,en in [("drill","手钻","Drill"),("leaf_blo","吹叶机","Leaf Blower"),("phan_con","幻灵连接器","Phantom Connector"),("book","手册","Booklet")]:
        for obj in ("banner","shield"):
            file=r.src/"main/resources/assets/minecraft/textures/entity"/obj/("actuallyadditions_"+id+".png")
            if not file.is_file():raise ValueError(file)
        for name,t in zip(names,zh):
            r.name("block.minecraft.banner.actuallyadditions_"+id+"."+name,t+"色"+title,name.replace("_"," ").title()+" "+en)

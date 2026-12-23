"""转换讲台、粉色与白色微笑云的旧模型和水平方向。"""
def install(r):
    r.patch("network/PacketHandler",("DATA_HANDLERS.add(PLAYER_DATA_TO_SERVER);",
        "DATA_HANDLERS.add(PLAYER_DATA_TO_SERVER);\n        DATA_HANDLERS.add(de.ellpeck.actuallyadditions.mod.jurassic.Decoration.OPEN);\n        DATA_HANDLERS.add(de.ellpeck.actuallyadditions.mod.jurassic.Decoration.EDIT);"))
    for id,zh,texture in [("booklet_stand","手册讲台","booklet_stand"),("smiley_cloud","微笑云","smiley_cloud"),("smiley_cloud_fluffy","","pink_fluffy_unicloud")]:
        model=r.read(r.assets+"models_old/block/block_"+id)
        path="blocks_old/models/model_"+texture
        if not (r.src/"main/resources"/r.assets/"textures"/(path+".png")).is_file():raise ValueError(path)
        model["textures"]={k:"actuallyadditions:"+path for k in model["textures"]}
        if zh:r.block(id,zh,model)
        else:r.json(r.assets+"models/block/"+id,model)
    for id in ("booklet_stand","smiley_cloud"):
        variants={}
        for i,side in enumerate(("north","east","south","west")):
            if id=="booklet_stand":
                variants["facing="+side]={"model":"actuallyadditions:block/"+id,"y":(270+90*i)%360}
            else:
                for pink in (False,True):
                    variants["facing="+side+",fluffy="+str(pink).lower()]={"model":"actuallyadditions:block/"+id+("_fluffy" if pink else ""),"y":90*i}
        r.json(r.assets+"blockstates/"+id,{"variants":variants})
    # 旧版讲台仅在创造标签页供建图使用，未登记工作台配方。
    r.shaped("smiley_cloud"," W /WXW/ W ",W="#minecraft:wool",X="solidified_experience")

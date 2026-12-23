"""恢复 r59 小火把五向放置、彩灯光照与受光计时的温室玻璃。"""
def install(r):
    def part(name,start,stop=None):
        text=(r.src/"main/java/de/ellpeck/actuallyadditions/mod/blocks"/(name+".java")).read_text("utf8")
        i=text.index(start)
        return text[i:text.index(stop,i) if stop else len(text)]
    r.patch("blocks/BlockTinyTorch",
        (part("BlockTinyTorch","public class BlockTinyTorch"),'''public class BlockTinyTorch extends de.ellpeck.actuallyadditions.mod.jurassic.Garden.SmallTorch {}
'''))
    shape=r.read(r.assets+"models_old/block/block_tiny_torch_wall")
    assert "elements" in shape
    shape["textures"]={"particle":"actuallyadditions:block/tiny_torch","torch":"actuallyadditions:block/tiny_torch"}
    r.json(r.assets+"models/block/tiny_torch_wall",shape)
    variants={"facing=up":{"model":"actuallyadditions:block/tiny_torch"}}
    for i,side in enumerate(["east","south","west","north"]):
        variants["facing="+side]={"model":"actuallyadditions:block/tiny_torch_wall","y":90*i}
    r.json(r.assets+"blockstates/tiny_torch",{"variants":variants})
    # 旧模型仍可被自定义资源引用，改用分支内存在的两张贴图。
    for color in ["green","white"]:
        r.json(r.assets+"models/block/"+color+"_block",{"parent":"minecraft:block/cube_all","textures":{"all":"actuallyadditions:block/ethetic_"+color+"_block"}})
    r.patch("blocks/BlockGreenhouseGlass",
        (part("BlockGreenhouseGlass","public class BlockGreenhouseGlass"),'''public class BlockGreenhouseGlass extends de.ellpeck.actuallyadditions.mod.jurassic.Garden.Glass {}
'''))
    r.patch("blocks/BlockColoredLamp",
        ('.strength(0.5F, 3.0F)', '.strength(0.5F, 3.0F).lightLevel(s->s.getValue(LIT)?15:0)'),
        (part("BlockColoredLamp","        //Turning On","    @Override\n    public int getLightValue"),'''        if(player.isShiftKeyDown()||(hand==Hand.MAIN_HAND&&stack.isEmpty()&&player.getOffhandItem().isEmpty())){
            if(!world.isClientSide)world.setBlock(pos,state.setValue(LIT,!state.getValue(LIT)),2);
            return ActionResultType.sidedSuccess(world.isClientSide);
        }
        if(!stack.isEmpty()){
            DyeColor color=DyeColor.getColor(stack);
            if(color!=null){
                Block colored=COLOR_TO_LAMP.get(color).get();
                if(colored!=this&&!world.isClientSide&&world.setBlock(pos,colored.defaultBlockState().setValue(LIT,state.getValue(LIT)),2)&&!player.isCreative())
                    stack.shrink(1);
                return ActionResultType.sidedSuccess(world.isClientSide);
            }
        }
        return ActionResultType.PASS;
    }

'''))
    # r59 只控制朝向上的一盏灯，邻接的灯可由不同控制器独立设置。
    r.patch("blocks/BlockLampController",
        (part("BlockLampController","    private void updateLamp(World","    @Override\n    public VoxelShape getShape"),'''    private void updateLamp(World world,BlockPos pos){
        if(world.isClientSide)return;
        BlockState source=world.getBlockState(pos);
        if(source.getBlock()!=this)return;
        BlockPos lamp=pos.relative(source.getValue(FACING));
        if(!world.hasChunkAt(lamp))return;
        BlockState state=world.getBlockState(lamp);
        if(!(state.getBlock() instanceof BlockColoredLamp))return;
        boolean on=world.getBestNeighborSignal(pos)>0;
        if(on!=state.getValue(BlockStateProperties.LIT))world.setBlock(lamp,state.setValue(BlockStateProperties.LIT,on),2);
    }

'''))
    for dye in "white orange magenta light_blue yellow lime pink gray light_gray cyan purple blue brown green red black".split():
        name="lamp_"+dye
        ref="actuallyadditions:block/"+name
        r.json(r.assets+"blockstates/"+name,{"variants":{"lit=false":{"model":ref},"lit=true":{"model":ref+"_on"}}})
        for suffix in ["","_on"]:
            r.json(r.assets+"models/block/"+name+suffix,{"parent":"minecraft:block/cube_all","textures":{"all":ref+suffix}})

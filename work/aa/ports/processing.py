"""双炉和粉碎机按完整物品状态合并，完成时通知存档。"""
def install(r):
    def part(file,start,end):
        source=(r.src/"main/java/de/ellpeck/actuallyadditions/mod/tile"/(file+".java")).read_text("utf8")
        i=source.index(start)
        return source[i:source.index(end,i)]

    # 均分前不修改输入栈的引用。否则双槽总量会短暂超过上限，观察者也可能读到错误总数。
    r.patch("tile/TileEntityPoweredFurnace",
        (part("TileEntityPoweredFurnace","        if (!first.isEmpty() || !second.isEmpty()) {","    @Override\n    public void writeSyncableNBT"),'''        if(Math.abs(first.getCount()-second.getCount())<=1)return;
        if(!first.isEmpty()&&!second.isEmpty()&&!net.minecraftforge.items.ItemHandlerHelper.canItemStacksStack(first,second))return;
        int sum=first.getCount()+second.getCount();
        ItemStack a=(first.isEmpty()?second:first).copy();
        if((sum+1)/2>Math.min(a.getMaxStackSize(),inv.getSlotLimit(slot1))||sum/2>inv.getSlotLimit(slot2))return;
        ItemStack b=a.copy();
        a.setCount((sum+1)/2);b.setCount(sum/2);
        inv.setStackInSlot(slot1,a);inv.setStackInSlot(slot2,b);
    }

    public static boolean acceptsOutput(ItemStack present,ItemStack result,int limit){
        if(result.isEmpty())return false;
        if(!present.isEmpty()&&!net.minecraftforge.items.ItemHandlerHelper.canItemStacksStack(present,result))return false;
        return present.getCount()+result.getCount()<=Math.min(limit,result.getMaxStackSize());
    }
    public static void mergeOutput(ItemStackHandlerAA items,int slot,ItemStack result){
        ItemStack merged=result.copy();
        merged.grow(items.getStackInSlot(slot).getCount());
        items.setStackInSlot(slot,merged);
    }
    public static void useOne(ItemStackHandlerAA items,int slot){
        ItemStack last=items.getStackInSlot(slot).copy();
        last.shrink(1);
        items.setStackInSlot(slot,last.isEmpty()?ItemStack.EMPTY:last);
    }

'''),
        ("                    this.storage.extractEnergyInternal(ENERGY_USE, false);\n                }\n                smelted = true;",
         "                    this.storage.extractEnergyInternal(ENERGY_USE, false);\n                    smelted = true;\n                }"),
        ("return level.getRecipeManager().getRecipeFor(IRecipeType.SMELTING, new SingleItem(stack), level).map(AbstractCookingRecipe::getResultItem);",
         "return getRecipeForInput(stack).map(recipe->recipe.assemble(new SingleItem(stack)));"),
        (part("TileEntityPoweredFurnace","    public boolean canSmeltOn(","    public int getFirstTimeToScale("),'''    public boolean canSmeltOn(int input,int slot){
        ItemStack source=inv.getStackInSlot(input);
        if(source.isEmpty())return false;
        return getOutputForInput(source).map(out->acceptsOutput(inv.getStackInSlot(slot),out,inv.getSlotLimit(slot))).orElse(false);
    }
    public void finishBurning(int input,int slot){
        ItemStack source=inv.getStackInSlot(input);
        if(source.isEmpty())return;
        ItemStack result=getOutputForInput(source).orElse(ItemStack.EMPTY);
        if(!acceptsOutput(inv.getStackInSlot(slot),result,inv.getSlotLimit(slot)))return;
        mergeOutput(inv,slot,result);
        useOne(inv,input);
    }

'''))
    r.patch("tile/TileEntityCrusher",
        (part("TileEntityCrusher","            ItemStack outputOne = recipe.getOutputOne();","    private int getMaxCrushTime()"),'''            return TileEntityPoweredFurnace.acceptsOutput(inv.getStackInSlot(theFirstOutput),recipe.getOutputOne(),inv.getSlotLimit(theFirstOutput))
                &&(recipe.getOutputTwo().isEmpty()||TileEntityPoweredFurnace.acceptsOutput(inv.getStackInSlot(theSecondOutput),recipe.getOutputTwo(),inv.getSlotLimit(theSecondOutput)));
        }
        return false;
    }

'''),
        (part("TileEntityCrusher","    public void finishCrushing(","    public int getEnergyScaled("),'''    public void finishCrushing(int input,int main,int extra){
        if(!canCrushOn(input,main,extra))return;
        CrushingRecipe recipe=getRecipeForInput(inv.getStackInSlot(input)).get();
        if(recipe.getFirstChance()>=1F||level.random.nextFloat()<recipe.getFirstChance())
            TileEntityPoweredFurnace.mergeOutput(inv,main,recipe.getOutputOne());
        if(!recipe.getOutputTwo().isEmpty()&&level.random.nextFloat()<recipe.getSecondChance())
            TileEntityPoweredFurnace.mergeOutput(inv,extra,recipe.getOutputTwo());
        TileEntityPoweredFurnace.useOne(inv,input);
    }

'''))

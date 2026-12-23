"""恢复旧版充能与原子再构路线，修复能量账目及颜色透镜吞叠。"""
def install(r):
    for material in "restonia enori palis diamatine void emeradic".split():
        for suffix,energy,ticks in (("",50000,200),("_block",500000,2000)):
            name=material+suffix
            old=r.read(r.data+"recipes/empowering/"+name)
            old.update(energy=energy,time=ticks,modifiers=[{"item":"actuallyadditions:black_quartz"}]*4)
            r.recipe("empowering/r59_"+name,old)
    leather=r.read(r.data+"recipes/laser/leather")
    leather["energy"]=8000
    r.recipe("laser/leather",leather)
    r.recipe("mininglens/stone_black_quartz",{"type":"actuallyadditions:mining_lens","ingredient":{"tag":"forge:stone"},
              "weight":3000,"result":{"item":"actuallyadditions:black_quartz_ore"}})
    # 四个配料与四个台座是一一对应。存在重叠标签时不能贪心抢占首个可用材料。
    r.patch("crafting/EmpowererRecipe",
        ('''        List<Ingredient> matches = new ArrayList<>();
        ItemStack[] stacks = {stand1, stand2, stand3, stand4};
        boolean[] unused = {true, true, true, true};
        for (ItemStack s : stacks) {
            if (unused[0] && this.modifier1.test(s)) {
                matches.add(this.modifier1);
                unused[0] = false;
            } else if (unused[1] && this.modifier2.test(s)) {
                matches.add(this.modifier2);
                unused[1] = false;
            } else if (unused[2] && this.modifier3.test(s)) {
                matches.add(this.modifier3);
                unused[2] = false;
            } else if (unused[3] && this.modifier4.test(s)) {
                matches.add(this.modifier4);
                unused[3] = false;
            }
        }

        return matches.size() == 4;''','''        return assign(new Ingredient[]{modifier1,modifier2,modifier3,modifier4},new ItemStack[]{stand1,stand2,stand3,stand4},0,0);
    }
    private static boolean assign(Ingredient[] recipe,ItemStack[] stacks,int step,int used){
        if(step==4)return true;
        for(int i=0;i<4;i++)if((used&(1<<i))==0&&recipe[step].test(stacks[i])&&assign(recipe,stacks,step+1,used|(1<<i)))return true;
        return false;'''),
        ('int time = JSONUtils.getAsInt(pJson, "time");','int time = JSONUtils.getAsInt(pJson, "time");\n            if(time<=0||energy<0)throw new IllegalArgumentException("充能配方能耗或时长无效 "+pRecipeId);'))
    r.patch("tile/TileEntityEmpowerer",
        ("private EmpowererRecipe lastRecipe = null;","private EmpowererRecipe lastRecipe = null;\n    private String activeId=\"\";"),
        ("for (EmpowererRecipe r : ServerLifecycleHooks.getCurrentServer().getRecipeManager().getAllRecipesFor(ActuallyRecipes.Types.EMPOWERING)) {",
         "for (EmpowererRecipe r : ServerLifecycleHooks.getCurrentServer()==null?ActuallyAdditionsAPI.EMPOWERER_RECIPES:ServerLifecycleHooks.getCurrentServer().getRecipeManager().getAllRecipesFor(ActuallyRecipes.Types.EMPOWERING)) {"),
        ("TileEntityDisplayStand[] stands = this.getNearbyStands();","TileEntityDisplayStand[] stands = this.inv.getStackInSlot(0).isEmpty()?null:this.getNearbyStands();"),
        ('''                if (recipe != null) {
                    currentRecipe = recipe;

                    boolean hasPower = true;''','''                if (recipe != null&&recipe.getTime()>0) {
                    String key=recipe.getId().toString();
                    if(!activeId.equals(key)||processTime<0||processTime>=recipe.getTime())processTime=0;
                    activeId=key;
                    currentRecipe=recipe;
                    // 按累计差值结算，确保例如 1000 CF 分 30 刻恰好全部使用。
                    long total=recipe.getEnergyPerStand();
                    int charge=(int)((processTime+1)*total/recipe.getTime()-processTime*total/recipe.getTime());
                    boolean hasPower = true;'''),
        ('recipe.getEnergyPerStand() / recipe.getTime()', 'charge'),
        ('                        this.processTime++;','                        this.processTime++;\n                        this.setChanged();'),
        ('                            stand.storage.extractEnergyInternal(charge, false);','                            stand.storage.extractEnergyInternal(charge, false);\n                            stand.setChanged();'),
        ('''                if (this.lastRecipe != this.currentRecipe) {
                    this.lastRecipe = this.currentRecipe;
                    this.sendUpdate();
                }
            }''','''            }else{
                processTime=0;currentRecipe=null;
            }
            if(currentRecipe==null&&!activeId.isEmpty()){activeId="";setChanged();}
            if(lastRecipe!=currentRecipe){lastRecipe=currentRecipe;sendUpdate();}'''),
        ("TileEntity tile = this.level.getBlockEntity(offset);","if(!this.level.hasChunkAt(offset))return null;\n            TileEntity tile = this.level.getBlockEntity(offset);"),
        ('compound.putInt("ProcessTime", this.processTime);','compound.putInt("ProcessTime", this.processTime);\n            compound.putString("ActiveRecipe",activeId);'),
        ('this.processTime = compound.getInt("ProcessTime");','this.processTime = compound.getInt("ProcessTime");\n            activeId=compound.getString("ActiveRecipe");'),
        ('for (EmpowererRecipe empowererRecipe : ActuallyAdditionsAPI.EMPOWERER_RECIPES) {',
         'currentRecipe=null;\n                for (EmpowererRecipe empowererRecipe : level==null?ActuallyAdditionsAPI.EMPOWERER_RECIPES:level.getRecipeManager().getAllRecipesFor(ActuallyRecipes.Types.EMPOWERING)) {'))
    r.patch("items/lens/LensColor",
        ('''                        item.remove();

                        ItemEntity newItem = new ItemEntity(tile.getWorldObject(), item.getX(), item.getY(), item.getZ(), newStack);
                        tile.getWorldObject().addFreshEntity(newItem);''','''                        ItemStack original=item.getItem();
                        newStack.setCount(original.getCount());
                        if(original.hasTag())newStack.setTag(original.getTag().copy());
                        item.setItem(newStack);'''))
    r.patch("tile/TileEntityPhantomRedstoneface",('''            if (this.isBoundThingInRange()) {''','''            if(!this.isBoundThingInRange()){
                Arrays.fill(providesWeak,0);Arrays.fill(providesStrong,0);
            }else{'''))
    r.patch("misc/apiimpl/MethodHandler",
        ('int itemsPossible = Math.min(tile.getEnergy() / recipe.get().getEnergy(), stack.getCount());',
         'int itemsPossible = recipe.get().getEnergy()<=0?stack.getCount():Math.min(tile.getEnergy() / recipe.get().getEnergy(), stack.getCount());'))
    r.patch("crafting/LaserRecipe",('int energy = JSONUtils.getAsInt(pJson, "energy");','int energy = JSONUtils.getAsInt(pJson, "energy");\n            if(energy<0)throw new IllegalArgumentException("激光配方能耗不能为负 "+pRecipeId);'))

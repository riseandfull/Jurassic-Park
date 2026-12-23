"""恢复原整合包使用的 JEI 机器查询与手册联动。"""
def install(r):
    r.patch("jei/JEIActuallyAdditionsPlugin",
        ("import mezz.jei.api.IModPlugin;","import mezz.jei.api.IModPlugin;\nimport de.ellpeck.actuallyadditions.mod.jurassic.JeiPages;"),
        ("    public void registerCategories(IRecipeCategoryRegistration registry) {",'''    public void onRuntimeAvailable(mezz.jei.api.runtime.IJeiRuntime runtime){
        JeiPages.runtime=runtime;
    }

    @Override
    public void registerGuiHandlers(mezz.jei.api.registration.IGuiHandlerRegistration handlers){
        JeiPages.screens(handlers);
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registry) {
        JeiPages.categories(registry);'''),
        ("    public void registerRecipeCatalysts(IRecipeCatalystRegistration registry) {","    public void registerRecipeCatalysts(IRecipeCatalystRegistration registry) {\n        JeiPages.machines(registry);"),
        ("        World level = Minecraft.getInstance().level;","        World level = Minecraft.getInstance().level;\n        if(level==null)return;\n        JeiPages.recipes(registry,level);"))
    # 继续复用上游三个分类的配方槽和底图，同时在外层增加手册跳转及真实能耗。
    for category in ("LaserRecipeCategory","EmpowererRecipeCategory","FermentingCategory"):
        r.patch("jei/JEIActuallyAdditionsPlugin",("        registry.addRecipeCategories(new "+category+"(helpers.getGuiHelper()));",""))
    r.patch("crafting/PressingRecipe",("    public FluidStack getOutput() {","    public Ingredient getInput(){return input;}\n\n    public FluidStack getOutput() {"))
    r.patch("jei/FermentingCategory",('return "Fermenting Recipe";',
        'return net.minecraft.client.resources.I18n.get("container.actuallyadditions.fermenting_barrel");'))
    # 发酵桶使用 JEI 的真实流体槽，支持对着油液查配方和用途，不改世界中的配方对象。
    ferment=(r.src/"main/java/de/ellpeck/actuallyadditions/mod/jei/FermentingCategory.java").read_text("utf8")
    r.patch("jei/FermentingCategory",
        ("    public FermentingCategory(IGuiHelper guiHelper) {",'''    private final IDrawableStatic progress;
    public FermentingCategory(IGuiHelper guiHelper) {
        progress=guiHelper.createDrawable(new ResourceLocation(ActuallyAdditions.MODID,"textures/gui/gui_fermenting_barrel.png"),176,0,12,29);'''),
        (ferment[ferment.index("        fermentingRecipe.setInputDisplay("):].rstrip(),'''        recipeLayout.getFluidStacks().init(0,true,20,2,16,83,maxFluid,false,null);
        recipeLayout.getFluidStacks().init(1,false,58,2,16,83,maxFluid,false,null);
        recipeLayout.getFluidStacks().set(ingredients);
    }

    @Override
    public void draw(FermentingRecipe recipe,MatrixStack matrices,double x,double y){
        for(int left:new int[]{19,57}){
            net.minecraft.client.gui.AbstractGui.fill(matrices,left,1,left+18,86,0xff555555);
            net.minecraft.client.gui.AbstractGui.fill(matrices,left+1,2,left+17,85,0xff8b8b8b);
        }
        net.minecraft.world.World world=net.minecraft.client.Minecraft.getInstance().level;
        int ticks=Math.max(1,recipe.getTime());
        int h=world==null?29:(int)(world.getGameTime()%ticks*29/ticks);
        if(h>0)progress.draw(matrices,41,30,0,29-h,0,0);
    }
}'''))
    r.patch("jei/LaserRecipeCategory",
        ("ingredients.setInputs(VanillaTypes.ITEM, Arrays.asList(laserRecipe.getInput().getItems()));","ingredients.setInputIngredients(java.util.Collections.singletonList(laserRecipe.getInput()));"))
    # 同一个标签的多种匹配材料属于同一个槽位，避免 JEI 将所有替代材料同时列作必需品。
    source=(r.src/"main/java/de/ellpeck/actuallyadditions/mod/jei/EmpowererRecipeCategory.java").read_text("utf8")
    before=source[source.index("        ArrayList<ItemStack> input = "):source.index("        ingredients.setOutput(")]
    r.patch("jei/EmpowererRecipeCategory",(before,'''        ingredients.setInputIngredients(Arrays.asList(empowererRecipe.getInput(),empowererRecipe.getStandOne(),
            empowererRecipe.getStandTwo(),empowererRecipe.getStandThree(),empowererRecipe.getStandFour()));
'''))

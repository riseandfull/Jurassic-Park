"""基于作者的多种液态燃料和发酵配方恢复 r59 精制油循环。"""

def install(r):
    recipe="liquid_fuel/refined_canola_oil"
    refined=r.read(r.data+"recipes/"+recipe)
    assert refined["ingredient"]=={"fluid":"actuallyadditions:refined_canola_oil","amount":50}
    refined["result"]={"total_energy":7600,"burn_time":100}
    r.recipe(recipe,refined)

    r.patch("tile/TileEntityOilGenerator",
        ("return this.currentBurnTime * i / this.maxBurnTime;", "return this.maxBurnTime<=0 ? 0 : this.currentBurnTime * i / this.maxBurnTime;"),
        ("this.storage.getEnergyStored() < this.storage.getMaxEnergyStored() && this.tank.getFluidAmount() >= recipe.getFuelAmount()",
         "recipe.getBurnTime()>0 && recipe.getFuelAmount()>0 && recipe.getTotalEnergy()>0 && this.storage.getMaxEnergyStored()-this.storage.getEnergyStored()>=Math.min(recipe.getTotalEnergy(),this.storage.getMaxEnergyStored()) && this.tank.getFluidAmount() >= recipe.getFuelAmount()"),
        ("this.tank.getFluid().shrink(fuelUsage);", "this.tank.getFluid().shrink(fuelUsage);\n                    this.setChanged();"),
        ("        @Nonnull\n        @Override\n        public FluidStack drain(int maxDrain, FluidAction action) {",
         "        @Override protected void onContentsChanged(){TileEntityOilGenerator.this.setChanged();}\n        @Nonnull\n        @Override\n        public FluidStack drain(int maxDrain, FluidAction action) {"))

    path="tile/TileEntityFermentingBarrel"
    from .restore import ROOT
    source=(r.src/"main/java"/ROOT/(path+".java")).read_text("utf8")
    def region(start,stop):
        at=source.index(start)
        return source[at:source.index(stop,at)]
    r.patch(path,
        ("new FermentingBarrelMultiTank();","new FermentingBarrelMultiTank(this::setChanged);"),
        ("        if (compound.contains(\"currentRecipe\")) {","        this.currentRecipe=null;\n        if (compound.contains(\"currentRecipe\")) {"),
        (region("        if (currentRecipe == null) {","        int compare ="),'''        if (currentRecipe==null && !tanks.inputTank.isEmpty()) {
            currentRecipe=getRecipeForInput(tanks.inputTank.getFluid()).orElse(null);
        }
        if (currentRecipe!=null) {
            FluidStack input=currentRecipe.getInput(), output=currentRecipe.getOutput();
            if (!input.isEmpty() && !output.isEmpty() && currentRecipe.matches(tanks.inputTank.getFluid())
                && tanks.inputTank.getFluidAmount()>=input.getAmount()
                && tanks.outputTank.fill(output.copy(),IFluidHandler.FluidAction.SIMULATE)==output.getAmount()) {
                if (++currentProcessTime>=Math.max(1,currentRecipe.getTime())) {
                    currentProcessTime=0;
                    tanks.inputTank.drain(input.getAmount(),IFluidHandler.FluidAction.EXECUTE);
                    tanks.outputTank.fill(output.copy(),IFluidHandler.FluidAction.EXECUTE);
                    setChanged();
                }
            } else {
                currentProcessTime=0;
                currentRecipe=null;
            }
        }
'''),
        ("        public FluidTank inputTank = new FluidTank(capacity);\n        public FluidTank outputTank = new FluidTank(capacity);",'''        public final FluidTank inputTank,outputTank;
        public FermentingBarrelMultiTank(){this(()->{});}
        FermentingBarrelMultiTank(Runnable changed){
            inputTank=new FluidTank(capacity){
                @Override protected void onContentsChanged(){changed.run();}
            };
            outputTank=new FluidTank(capacity){
                @Override protected void onContentsChanged(){changed.run();}
            };
        }'''),
        (region("            if (resource.isEmpty() || !validInput(resource))","        public CompoundNBT writeNBT()"),'''            if (resource.isEmpty() || !validInput(resource))return 0;
            return inputTank.fill(resource,action);
        }

'''),
        (region("            int drained = maxDrain;","            return stack;") + "            return stack;",
         "            return maxDrain<=0 ? FluidStack.EMPTY : outputTank.drain(maxDrain,action);"),
        ("if (resource.isEmpty() || resource.getFluid() != outputTank.getFluid().getFluid())",
         "if (resource.isEmpty() || !resource.isFluidEqual(outputTank.getFluid()))"))

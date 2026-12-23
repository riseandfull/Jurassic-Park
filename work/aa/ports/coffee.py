def install(r):
    r.patch("items/ActuallyItems",('ITEMS.register("coffee_cup", ItemBase::new)','ITEMS.register("coffee_cup", de.ellpeck.actuallyadditions.mod.jurassic.CoffeeCup::new)'))
    r.patch("ActuallyAdditions",("ItemCoffee.initIngredients();","de.ellpeck.actuallyadditions.mod.jurassic.CoffeeCup.init();"))
    r.patch("inventory/ContainerCoffeeMachine",("ActuallyItems.COFFEE_CUP.get()","ActuallyItems.EMPTY_CUP.get()"))
    r.patch("tile/TileEntityCoffeeMachine",
        ("this.tank.drain(WATER_USE, IFluidHandler.FluidAction.EXECUTE);","this.tank.getFluid().shrink(WATER_USE);\n                    this.setChanged();"),
        ("int CACHE_USE = 35;","int CACHE_USE = 15;"),
        ("ActuallyItems.COFFEE_CUP.get()","ActuallyItems.EMPTY_CUP.get()"),
        ("ItemStack output = new ItemStack(ActuallyItems.COFFEE_BEANS.get());","ItemStack output = new ItemStack(ActuallyItems.COFFEE_CUP.get());"))
    r.patch("blocks/BlockCoffeeMachine",("""            return ActionResultType.PASS;
        }
        return super.use(state, world, pos, player, hand, hit);""","""        }
        return ActionResultType.SUCCESS;"""))
    r.patch("misc/apiimpl/MethodHandler",
        ('//compound.putInt("ID", Potion.getIdFromPotion(effect.getEffect())); //TODO ?!', 'compound.putInt("ID", Effect.getId(effect.getEffect()));'),
        ('''        CompoundNBT tag = stack.getOrCreateTag();
        int counter = tag.getInt("Counter");
        while (counter > 0) {
            CompoundNBT compound = (CompoundNBT) tag.get(counter + "");
            EffectInstance effect = new EffectInstance(Effect.byId(compound.getInt("ID")), compound.getInt("Duration"), compound.getByte("Amplifier"));
            effects.add(effect);
            counter--;
        }''','''        if (!stack.hasTag()) return null;
        CompoundNBT tag = stack.getTag();
        int counter = Math.min(tag.getInt("Counter"),64);
        while (counter > 0) {
            CompoundNBT compound = tag.getCompound(String.valueOf(counter--));
            Effect type = Effect.byId(compound.getInt("ID"));
            if (type != null) effects.add(new EffectInstance(type, compound.getInt("Duration"), compound.getInt("Amplifier")));
        }'''))

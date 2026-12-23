// 1.16.5 的工作台刷新与取走时的剩余物查询都走同一个配方入口。
// 只覆盖服务端已为该合成格选择过、并且当前材料仍匹配的配方。
function initializeCoreMod() {
    var Op=Java.type('org.objectweb.asm.Opcodes');
    var Insn=Java.type('org.objectweb.asm.tree.InsnNode');
    var Var=Java.type('org.objectweb.asm.tree.VarInsnNode');
    var Call=Java.type('org.objectweb.asm.tree.MethodInsnNode');
    var Jump=Java.type('org.objectweb.asm.tree.JumpInsnNode');
    var Label=Java.type('org.objectweb.asm.tree.LabelNode');
    var List=Java.type('org.objectweb.asm.tree.InsnList');
    var desc='(Lnet/minecraft/item/crafting/IRecipeType;Lnet/minecraft/inventory/IInventory;Lnet/minecraft/world/World;)Ljava/util/Optional;';
    return {
        'selected_crafting_recipe': {
            'target': {'type':'METHOD','class':'net.minecraft.item.crafting.RecipeManager','methodName':'func_215371_a','methodDesc':desc},
            'transformer':function(method){
                var early=new List(),original=new Label();
                for(var i=1;i<=3;i++)early.add(new Var(Op.ALOAD,i));
                early.add(new Call(Op.INVOKESTATIC,'jurassic/ports/RecipeConflictChoice','chosen',desc,false));
                early.add(new Insn(Op.DUP));
                early.add(new Jump(Op.IFNULL,original));
                early.add(new Insn(Op.ARETURN));
                early.add(original);
                early.add(new Insn(Op.POP));
                method.instructions.insert(early);
                return method;
            }
        }
    };
}

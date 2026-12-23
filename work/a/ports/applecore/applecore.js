// 接入统计、蛋糕、和平回复、施肥和调速后进食时长。
// 保留原方法的权限、方块消耗、统计、游戏规则和 Forge 事件处理。
function initializeCoreMod() {
    var Op=Java.type('org.objectweb.asm.Opcodes');
    var Var=Java.type('org.objectweb.asm.tree.VarInsnNode');
    var Call=Java.type('org.objectweb.asm.tree.MethodInsnNode');
    var stats='net/minecraft/util/FoodStats';
    var player='net/minecraft/entity/player/PlayerEntity';
    var hook='squeek/applecore/FoodHooks';
    var replacement='squeek/applecore/PlayerFoodStats';
    function redirect(method, insn, name, desc) {
        method.instructions.set(insn,new Call(Op.INVOKESTATIC,hook,name,desc,false));
    }
    function change(method) {
        var code=method.instructions.toArray();
        for(var i=0;i<code.length;i++) {
            var n=code[i], op=n.getOpcode();
            if(method.name=='<init>' && op==Op.NEW && n.desc==stats) {
                for(var j=i+1;j<code.length;j++) {
                    var c=code[j];
                    if(c.getOpcode()==Op.INVOKESPECIAL && c.owner==stats && c.name=='<init>' && c.desc=='()V'){
                        n.desc=replacement;
                        method.instructions.insertBefore(c,new Var(Op.ALOAD,0));
                        c.owner=replacement;
                        c.desc='(L'+player+';)V';
                        break;
                    }
                }
            }else if(op==Op.INVOKESTATIC && n.name=='onItemUseStart' && method.name=='func_184598_c'){
                var call=new Call(Op.INVOKESTATIC,hook,'starting','(ILnet/minecraft/entity/LivingEntity;)I',false);
                method.instructions.insert(n,call);
                method.instructions.insertBefore(call,new Var(Op.ALOAD,0));
            }else if(op==Op.INVOKEVIRTUAL && n.owner=='net/minecraft/item/ItemStack' && n.name=='func_77988_m'){
                if(method.name=='func_184612_cw' || method.name=='func_226299_p_'){
                    method.instructions.insertBefore(n,new Var(Op.ALOAD,0));
                    redirect(method,n,'duration','(Lnet/minecraft/item/ItemStack;Lnet/minecraft/entity/LivingEntity;)I');
                }else if(method.name=='func_228398_a_'){
                    method.instructions.set(n,new Call(Op.INVOKESTATIC,'squeek/applecore/AppleDisplay','duration','(Lnet/minecraft/item/ItemStack;)I',false));
                }
            }else if(op==Op.INVOKEVIRTUAL && method.name=='func_70636_d') {
                if(n.name=='func_70691_i' && n.desc=='(F)V')redirect(method,n,'peacefulHealth','(L'+player+';F)V');
                if(n.owner==stats && n.name=='func_75114_a')redirect(method,n,'peacefulHunger','(L'+stats+';I)V');
            }else if(op==Op.INVOKEVIRTUAL && n.owner==stats && n.name=='func_75122_a' && method.name=='func_226911_a_'){
                redirect(method,n,'cake','(L'+stats+';IF)V');
            }else if(op==Op.INVOKEINTERFACE && n.owner=='net/minecraft/block/IGrowable' && n.name=='func_225535_a_'){
                redirect(method,n,'fertilize','(Lnet/minecraft/block/IGrowable;'+n.desc.substring(1));
            }
        }
        return method;
    }
    function target(name, methods) {
        return {target:{type:'CLASS',name:name},transformer:function(cls){
            for(var i=0;i<cls.methods.size();i++){
                var m=cls.methods.get(i);
                if(methods.indexOf(String(m.name))>=0)change(m);
            }
            return cls;
        }};
    }
    return {
        'applecore_use':target('net.minecraft.entity.LivingEntity',['func_184598_c','func_184612_cw','func_226299_p_']),
        'applecore_hand':target('net.minecraft.client.renderer.FirstPersonRenderer',['func_228398_a_']),
        'applecore_player':target('net.minecraft.entity.player.PlayerEntity',['<init>','func_70636_d']),
        'applecore_cake':target('net.minecraft.block.CakeBlock',['func_226911_a_']),
        'applecore_bonemeal':target('net.minecraft.item.BoneMealItem',['applyBonemeal','func_203173_b'])
    };
}

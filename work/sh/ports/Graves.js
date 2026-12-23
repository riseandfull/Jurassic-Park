// 仅在守墓者击败自己墓碑的主人时尝试合并。原墓失效就继续走 GraveStone 的原有流程。
function initializeCoreMod(){
    var Op=Java.type('org.objectweb.asm.Opcodes');
    var Insn=Java.type('org.objectweb.asm.tree.InsnNode');
    var Var=Java.type('org.objectweb.asm.tree.VarInsnNode');
    var Call=Java.type('org.objectweb.asm.tree.MethodInsnNode');
    var Jump=Java.type('org.objectweb.asm.tree.JumpInsnNode');
    var Label=Java.type('org.objectweb.asm.tree.LabelNode');
    var List=Java.type('org.objectweb.asm.tree.InsnList');
    var argument='(Lde/maxhenkel/gravestone/corelib/death/PlayerDeathEvent;)';
    return {'graves_same_owner':{
        'target':{'type':'METHOD','class':'de.maxhenkel.gravestone.events.DeathEvents','methodName':'playerDeath','methodDesc':argument+'V'},
        'transformer':function(method){
            var check=new List(),pass=new Label();
            check.add(new Var(Op.ALOAD,1));
            check.add(new Call(Op.INVOKESTATIC,'jurassic/ports/Graves','reclaimDeath',argument+'Z',false));
            check.add(new Jump(Op.IFEQ,pass));
            check.add(new Insn(Op.RETURN));check.add(pass);method.instructions.insert(check);
            return method;
        }
    }};
}

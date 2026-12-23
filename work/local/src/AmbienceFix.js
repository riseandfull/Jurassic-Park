// Ambience 1.0.0 在 enabled=false 时没有创建 PlayerThread，战斗事件依然会触发瞬时播放。
// 只在播放线程缺失时跳过播放操作，保留陶笛热键及正常的音乐加载分支。
function initializeCoreMod() {
    var Op=Java.type('org.objectweb.asm.Opcodes');
    var Insn=Java.type('org.objectweb.asm.tree.InsnNode');
    var Jump=Java.type('org.objectweb.asm.tree.JumpInsnNode');
    var Label=Java.type('org.objectweb.asm.tree.LabelNode');
    var Field=Java.type('org.objectweb.asm.tree.FieldInsnNode');
    var List=Java.type('org.objectweb.asm.tree.InsnList');
    function thread() {
        return new Field(Op.GETSTATIC,'vazkii/ambience/Ambience','thread','Lvazkii/ambience/PlayerThread;');
    }
    return {
        'jurassic_ambience_thread_check': {
            'target': {'type':'CLASS','name':'vazkii.ambience.Util.Handlers.EventHandlers'},
            'transformer': function(cls) {
                for(var i=0;i<cls.methods.size();i++){
                    var m=cls.methods.get(i);
                    if(m.name=='playInstant'&&m.desc=='()V'){
                        var check=new List(), ok=new Label();
                        check.add(thread());
                        check.add(new Jump(Op.IFNONNULL,ok));
                        check.add(new Insn(Op.RETURN));
                        check.add(ok);
                        m.instructions.insert(check);
                    }
                    if(m.name=='keyEvent'){
                        for(var p=m.instructions.getFirst();p!=null;p=p.getNext()){
                            if(p.getOpcode()!=Op.INVOKEVIRTUAL||p.name!='forceKill'||p.owner!='vazkii/ambience/PlayerThread')continue;
                            var condition=p.getPrevious();
                            while(condition!=null&&condition.getOpcode()!=Op.IFEQ)condition=condition.getPrevious();
                            if(condition!=null){
                                var force=new List();
                                force.add(thread());
                                force.add(new Jump(Op.IFNULL,condition.label));
                                m.instructions.insert(condition,force);
                            }
                            break;
                        }
                    }
                }
                return cls;
            }
        }
    };
}

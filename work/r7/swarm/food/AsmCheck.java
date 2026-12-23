import java.nio.file.*;
import java.util.*;
import javax.script.*;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import org.objectweb.asm.tree.analysis.*;

public class AsmCheck {
    public static void main(String[] args)throws Exception{
        ScriptEngine e=new ScriptEngineManager().getEngineByName("nashorn");
        e.eval(Files.newBufferedReader(Paths.get(args[0])));
        e.eval("var mods=initializeCoreMod();");
        int count=0;
        for(String key:String.valueOf(e.eval("Object.keys(mods).join(',')")).split(",")){
            e.put("key",key);
            String name=String.valueOf(e.eval("mods[key].target.name"));
            ClassNode cls=new ClassNode();new ClassReader(name).accept(cls,0);
            e.put("cls",cls);e.eval("mods[key].transformer(cls)");
            ClassWriter writer=new ClassWriter(ClassWriter.COMPUTE_MAXS);cls.accept(writer);
            ClassNode done=new ClassNode();new ClassReader(writer.toByteArray()).accept(done,0);
            for(MethodNode m:done.methods){
                for(AbstractInsnNode n:m.instructions.toArray())if(n instanceof MethodInsnNode){
                    MethodInsnNode call=(MethodInsnNode)n;
                    if(!call.owner.startsWith("squeek/"))continue;
                    new Analyzer<BasicValue>(new BasicVerifier()).analyze(done.name,m);
                    System.out.println(name+"."+m.name+" -> "+call.owner+"."+call.name+call.desc);
                    ClassNode target=new ClassNode();new ClassReader(call.owner).accept(target,0);
                    if(!target.methods.stream().anyMatch(x->x.name.equals(call.name)&&x.desc.equals(call.desc)))throw new AssertionError(call.name);
                    count++;
                }
            }
        }
        System.out.println("FOODPORT_ASM "+count);
        if(count<10)throw new AssertionError("Hook missing");
    }
}

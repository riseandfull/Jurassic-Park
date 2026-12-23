import java.util.*;
import java.util.zip.*;
import java.io.*;
import java.nio.file.*;
import org.objectweb.asm.*;
import org.objectweb.asm.commons.*;
public class Mapper extends Remapper {
    static Map<String,String> toMoj=new HashMap<>(),reverse=new HashMap<>();
    static Map<String,List<String>> supers=new HashMap<>();
    static Map<String,byte[]> input=new TreeMap<>();
    static Map<String,String> named=new HashMap<>();
    static boolean back;
    static String find(String owner,String name,String desc) {
        String r=reverse.get(owner+"/"+name+desc);
        if(r!=null)return r;
        for(String par:supers.getOrDefault(owner,Collections.emptyList())){
            r=find(par,name,desc);if(r!=null)return r;
        }
        return null;
    }
    String rename(String owner,String name,String desc){
        if(name.startsWith("<"))return name;
        if(!back)return toMoj.getOrDefault(name,name);
        String s=find(owner,name,desc);
        return s==null?name:s;
    }
    public String mapFieldName(String owner,String name,String desc){return rename(owner,name,"");}
    public String mapMethodName(String owner,String name,String desc){return rename(owner,name,desc);}
    public String mapInvokeDynamicMethodName(String name,String desc){
        if(!back)return toMoj.getOrDefault(name,name);
        String owner=Type.getReturnType(desc).getInternalName();
        return named.getOrDefault(owner+"/"+name,name);
    }
    public static void main(String[] args) throws Exception {
        back=args[0].equals("back");
        for(String line:Files.readAllLines(Paths.get("map.tsv"))){
            String[] v=line.split("\t",-1);
            toMoj.put(v[1],v[2]);reverse.put(v[0]+"/"+v[2]+v[3],v[1]);named.put(v[0]+"/"+v[2],v[1]);
        }
        for(int i=2;i<args.length;i++){
            try(ZipFile z=new ZipFile(args[i])){
                Enumeration<? extends ZipEntry> e=z.entries();
                while(e.hasMoreElements()){
                    ZipEntry it=e.nextElement();
                    if(!it.getName().endsWith(".class")||it.getName().startsWith("META-INF/"))continue;
                    byte[] data=z.getInputStream(it).readAllBytes();
                    ClassReader cr=new ClassReader(data);
                    List<String> parents=new ArrayList<>();if(cr.getSuperName()!=null)parents.add(cr.getSuperName());
                    parents.addAll(Arrays.asList(cr.getInterfaces()));
                    supers.putIfAbsent(cr.getClassName(),parents);
                    if(!back||i==2)input.putIfAbsent(it.getName(),data);
                }
            }
        }
        try(ZipOutputStream z=new ZipOutputStream(new FileOutputStream(args[1]))){
            for(Map.Entry<String,byte[]> it:input.entrySet()){
                ClassReader r=new ClassReader(it.getValue()); ClassWriter w=new ClassWriter(0);
                ClassVisitor target=back?w:new ClassVisitor(Opcodes.ASM9,w){
                    @Override public MethodVisitor visitMethod(int access,String n,String d,String sig,String[] exceptions){
                        if((r.getClassName().equals("net/minecraft/item/ItemUseContext")&&n.equals("<init>"))||(r.getClassName().equals("net/minecraft/item/ItemModelsProperties")&&n.equals("register")))access=(access&~6)|1;
                        MethodVisitor v=super.visitMethod(access,n,d,sig,exceptions);
                        return new MethodVisitor(Opcodes.ASM9,v){
                            public void visitAnnotableParameterCount(int count,boolean visible){}
                            public AnnotationVisitor visitParameterAnnotation(int p,String t,boolean v){return null;}
                        };
                    }
                };
                r.accept(new ClassRemapper(target,new Mapper()),0);
                z.putNextEntry(new ZipEntry(it.getKey()));z.write(w.toByteArray());z.closeEntry();
            }
        }
    }
}


import java.io.*;
import java.util.*;
import java.util.jar.*;
public final class Verify {
    public static void main(String[] args) throws Exception {
        int count=0;
        for(String file:args) try(JarFile jar=new JarFile(file)){
            for(Enumeration<JarEntry> e=jar.entries();e.hasMoreElements();){
                String n=e.nextElement().getName();
                if(!n.endsWith(".class"))continue;
                Class<?> c=Class.forName(n.substring(0,n.length()-6).replace('/','.'),false,Verify.class.getClassLoader());
                c.getDeclaredFields();c.getDeclaredConstructors();c.getDeclaredMethods();count++;
            }
        }
        System.out.println("Classes checked: "+count);
    }
}

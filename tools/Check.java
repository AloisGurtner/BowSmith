import java.io.*;
import java.util.*;
import java.util.jar.*;
import java.lang.classfile.*;
import java.lang.classfile.constantpool.*;
import java.lang.invoke.*;
class Check {
 public static void main(String[] args) throws Exception {
    var checked=new HashSet<String>();
    var bad=new TreeSet<String>();
    var jar=new JarFile(args[0]);
    var loader=Check.class.getClassLoader();
    for(var file:Collections.list(jar.entries())){
       if(!file.getName().endsWith(".class"))continue;
       for(var e:ClassFile.of().parse(jar.getInputStream(file).readAllBytes()).constantPool()){
          if(!(e instanceof MemberRefEntry r))continue;
          String owner=r.owner().asInternalName().replace('/','.');
          if(!owner.matches("(org.bukkit|io.papermc|com.destroystokyo|net.kyori)\\..*"))continue;
          String name=r.name().stringValue(),desc=r.type().stringValue(),key=owner+"."+name+desc;
          if(!checked.add(key))continue;
          try{
              var cls=Class.forName(owner,false,loader);
              var lookup=MethodHandles.publicLookup();
              if(r instanceof FieldRefEntry){
                 var type=MethodType.fromMethodDescriptorString("()"+desc,loader).returnType();
                 try{lookup.findStaticGetter(cls,name,type);}catch(IllegalAccessException ex){lookup.findGetter(cls,name,type);}
              }else{
                 var type=MethodType.fromMethodDescriptorString(desc,loader);
                 if(name.equals("<init>"))lookup.findConstructor(cls,type);
                 else try{lookup.findVirtual(cls,name,type);}catch(IllegalAccessException ex){lookup.findStatic(cls,name,type);}
              }
          }catch(Throwable ex){bad.add(key+" "+ex);}
       }
    }
    System.out.println("checked="+checked.size()+" unresolved="+bad.size());
    bad.forEach(System.out::println);
 }
}

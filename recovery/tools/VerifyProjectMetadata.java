import java.util.*;
import java.util.jar.*;
import java.nio.charset.StandardCharsets;
import com.google.gson.*;

/** Validate actual Fabric entrypoint, nested-library and mixin resources in the final JAR. */
public final class VerifyProjectMetadata {
    static JsonObject json(JarFile jar,String path)throws Exception {
        var entry=jar.getJarEntry(path);if(entry==null)throw new IllegalStateException("Missing metadata "+path);
        return JsonParser.parseString(new String(jar.getInputStream(entry).readAllBytes(),StandardCharsets.UTF_8)).getAsJsonObject();
    }
    static void require(JarFile jar,String path){if(jar.getJarEntry(path)==null)throw new IllegalStateException("Unresolved metadata reference: "+path);}
    public static void main(String[] args)throws Exception {
        int entrypoints=0,mixins=0,libraries=0;
        try(var jar=new JarFile(args[0])) {
            var fabric=json(jar,"fabric.mod.json");
            for(var group:fabric.getAsJsonObject("entrypoints").entrySet())for(var item:group.getValue().getAsJsonArray()) {
                String name=item.isJsonPrimitive()?item.getAsString():item.getAsJsonObject().get("value").getAsString();
                require(jar,name.split("::")[0].replace('.','/')+".class");entrypoints++;
            }
            for(var nested:fabric.getAsJsonArray("jars")){require(jar,nested.getAsJsonObject().get("file").getAsString());libraries++;}
            for(var config:fabric.getAsJsonArray("mixins")) {
                var metadata=json(jar,config.getAsString());String prefix=metadata.get("package").getAsString().replace('.','/')+"/";
                Set<String> seen=new HashSet<>();
                for(String group:List.of("mixins","client","server"))if(metadata.has(group))for(var item:metadata.getAsJsonArray(group)) {
                    if(!seen.add(item.getAsString()))throw new IllegalStateException("Duplicate mixin "+item);
                    require(jar,prefix+item.getAsString()+".class");mixins++;
                }
            }
            require(jar,fabric.get("accessWidener").getAsString());
            if(entrypoints!=2||mixins!=197||libraries!=14)throw new IllegalStateException("Unexpected metadata coverage "+entrypoints+"/"+mixins+"/"+libraries);
            for(var entry:jar.stream().toList())if(entry.getName().contains(".before-"))throw new IllegalStateException("Backup resource packaged: "+entry.getName());
        }
        System.out.println("verified_entrypoints="+entrypoints+"; mixins="+mixins+"; nested_libraries="+libraries+"; unresolved_references=0");
    }
}

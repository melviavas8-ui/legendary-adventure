import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.jar.*;
import org.objectweb.asm.*;

/** Inspect actual client bytecode, not merely source declaration text. */
public final class VerifyJavaOnlyRecovery {
    public static void main(String[] args) throws Exception {
        List<String> failures=new ArrayList<>();int classes=0,methods=0;
        try (var jar=new JarFile(args[0])) {
            for (var entry:jar.stream().toList()) {
                String name=entry.getName();
                if (name.startsWith("native/") || name.contains("nativo4ka") || name.contains("NativeLoader")) failures.add("Obsolete protection entry: "+name);
                if (!name.endsWith(".class")) continue;
                byte[] bytes=jar.getInputStream(entry).readAllBytes();
                String pool=new String(bytes,StandardCharsets.ISO_8859_1);
                for (String symbol:List.of("com/adl/nativeprotect/NativeLoader", "com/adl/nativeprotect/Native;", "nativo4ka", "__adl_guard_", "__adl_io_", "adl_e0_951baace608f3cc015f1fcf3")) {
                    if (pool.contains(symbol)) failures.add(name+": obsolete symbol "+symbol);
                }
                final int[] count={0};
                new ClassReader(bytes).accept(new ClassVisitor(Opcodes.ASM9) {
                    @Override public MethodVisitor visitMethod(int access,String method,String descriptor,String signature,String[] exceptions) {
                        count[0]++;
                        if ((access & Opcodes.ACC_NATIVE)!=0) failures.add(name+": native method "+method+descriptor);
                        return null;
                    }
                },ClassReader.SKIP_CODE|ClassReader.SKIP_DEBUG|ClassReader.SKIP_FRAMES);
                classes++;methods+=count[0];
            }
        }
        if (!failures.isEmpty()) throw new IllegalStateException(String.join("\n",failures));
        if (classes<1600) throw new IllegalStateException("Unexpectedly incomplete client class set: "+classes);
        System.out.println("verified_java_only_classes="+classes+"; methods="+methods+"; native_methods=0; protection_references=0");
    }
}

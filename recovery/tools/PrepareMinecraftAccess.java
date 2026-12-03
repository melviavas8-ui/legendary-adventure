import java.nio.file.*;
import java.util.jar.*;
import net.fabricmc.loader.impl.lib.classtweaker.api.ClassTweaker;
import net.fabricmc.loader.impl.lib.classtweaker.api.ClassTweakerReader;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

/** Build the compiler's game view with exactly the same access rules as Fabric at runtime. */
public final class PrepareMinecraftAccess {
    public static void main(String[] args) throws Exception {
        var tweaker = ClassTweaker.newInstance();
        ClassTweakerReader.create(tweaker).read(Files.readAllBytes(Path.of(args[2])), "official");
        int changed = 0;
        var missing = new java.util.HashSet<>(tweaker.getTargets());
        try (var input = new JarFile(args[0]);
             var output = new JarOutputStream(Files.newOutputStream(Path.of(args[1])))) {
            var entries = input.entries();
            while (entries.hasMoreElements()) {
                var entry = entries.nextElement();
                String upper = entry.getName().toUpperCase(java.util.Locale.ROOT);
                if (upper.startsWith("META-INF/") && (upper.endsWith(".SF") || upper.endsWith(".RSA") || upper.endsWith(".DSA") || upper.endsWith(".EC"))) continue;
                byte[] bytes = input.getInputStream(entry).readAllBytes();
                if (entry.getName().endsWith(".class")) {
                    var reader = new ClassReader(bytes);
                    if (tweaker.getTargets().contains(reader.getClassName())) {
                        var writer = new ClassWriter(0);
                        reader.accept(tweaker.createClassVisitor(Opcodes.ASM9, writer, (name, data) -> {
                            throw new IllegalStateException("Unexpected injected class: " + name);
                        }), 0);
                        bytes = writer.toByteArray();
                        missing.remove(reader.getClassName());
                        changed++;
                    }
                }
                output.putNextEntry(new JarEntry(entry.getName()));
                output.write(bytes);
                output.closeEntry();
            }
        }
        if (!missing.isEmpty()) throw new IllegalStateException("Minecraft 26.3 access target classes missing: " + missing);
        System.out.println("runtime_and_compile_access_classes=" + changed + "; original game JAR unchanged");
    }
}

import java.nio.file.*;
import java.util.*;
import java.util.jar.*;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

/** Check every declared runtime access rule against the actual transformed game classes. */
public final class VerifyMinecraftAccess {
    public static void main(String[] args) throws Exception {
        int checked = 0;
        try (var jar = new JarFile(args[0])) {
            for (String line : Files.readAllLines(Path.of(args[1]))) {
                if (!line.startsWith("accessible ")) continue;
                String[] rule = line.split("\\s+");
                var entry = jar.getJarEntry(rule[2] + ".class");
                if (entry == null) throw new IllegalStateException("Missing access owner: " + rule[2]);
                var owner = new ClassNode();
                new ClassReader(jar.getInputStream(entry).readAllBytes()).accept(owner, 0);
                int flags = switch (rule[1]) {
                    case "class" -> owner.access;
                    case "field" -> owner.fields.stream().filter(f -> f.name.equals(rule[3]) && f.desc.equals(rule[4])).findFirst().orElseThrow().access;
                    case "method" -> owner.methods.stream().filter(m -> m.name.equals(rule[3]) && m.desc.equals(rule[4])).findFirst().orElseThrow().access;
                    default -> throw new IllegalStateException("Unknown access rule: " + line);
                };
                if ((flags & Opcodes.ACC_PUBLIC) == 0) throw new IllegalStateException("Rule did not open target: " + line);
                if (rule[1].equals("class")) {
                    for (var inner : owner.innerClasses) if (inner.name.equals(rule[2]) && (inner.access & Opcodes.ACC_PUBLIC) == 0) throw new IllegalStateException("Inner-class access mismatch: " + inner.name);
                }
                checked++;
            }
        }
        if (checked == 0) throw new IllegalStateException("No access rules checked");
        System.out.println("verified_access_rules=" + checked);
    }
}

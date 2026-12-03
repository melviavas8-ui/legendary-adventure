import java.nio.file.*;
import java.util.*;
import java.util.jar.*;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

/** Check measured relative first-write order of all surviving original static fields. */
public final class VerifyStaticInitialization {
    public static void main(String[] args) throws Exception {
        Map<String,Map<String,Integer>> expected = new TreeMap<>();
        for (String row : Files.readAllLines(Path.of(args[1]))) {
            String[] parts = row.split("\t");
            expected.computeIfAbsent(parts[0], k -> new HashMap<>()).put(parts[1], Integer.parseInt(parts[2]));
        }
        int owners = 0, fields = 0;
        List<String> failures = new ArrayList<>();
        try (var jar = new JarFile(args[0])) {
            for (var entry : jar.stream().filter(e -> e.getName().endsWith(".class")).toList()) {
                var type = new ClassNode();
                new ClassReader(jar.getInputStream(entry).readAllBytes()).accept(type, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
                var order = expected.get(type.name);
                if (order == null) continue;
                Set<String> seen = new HashSet<>();
                int previous = -1;
                for (var method : type.methods) if (method.name.equals("<clinit>")) {
                    for (var instruction : method.instructions) if (instruction instanceof FieldInsnNode field && field.getOpcode() == Opcodes.PUTSTATIC && field.owner.equals(type.name) && order.containsKey(field.name) && seen.add(field.name)) {
                        int rank = order.get(field.name);
                        if (rank < previous) failures.add(type.name + ": " + field.name + " initialized out of original order");
                        previous = rank;
                        fields++;
                    }
                }
                owners++;
            }
        }
        if (!failures.isEmpty()) throw new IllegalStateException(String.join("\n", failures));
        if (owners < 300 || fields < 1000) throw new IllegalStateException("Incomplete static initialization coverage: " + owners + "/" + fields);
        System.out.println("verified_static_owners=" + owners + "; measured_static_fields=" + fields + "; order_errors=0");
    }
}

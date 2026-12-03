import java.util.*;
import java.util.jar.*;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import org.objectweb.asm.tree.analysis.*;

/** Read measured enum constructor name/ordinal pairs without initializing game classes. */
public final class EnumOrderInventory implements Opcodes {
    static Object constant(SourceValue value) {
        if (value.insns.size() != 1) return null;
        var instruction = value.insns.iterator().next();
        if (instruction instanceof LdcInsnNode ldc) return ldc.cst;
        if (instruction instanceof IntInsnNode integer) return integer.operand;
        int opcode = instruction.getOpcode();
        if (opcode >= ICONST_M1 && opcode <= ICONST_5) return opcode - ICONST_0;
        return null;
    }
    public static void main(String[] args) throws Exception {
        var output = args.length > 1 ? new java.io.PrintStream(args[1], java.nio.charset.StandardCharsets.UTF_8) : System.out;
        try (var jar = new JarFile(args[0])) {
            for (var entry : jar.stream().filter(e -> e.getName().endsWith(".class")).sorted(Comparator.comparing(JarEntry::getName)).toList()) {
                var owner = new ClassNode();
                new ClassReader(jar.getInputStream(entry).readAllBytes()).accept(owner, ClassReader.SKIP_DEBUG);
                if ((owner.access & ACC_ENUM) == 0 || !"java/lang/Enum".equals(owner.superName)) continue;
                var initializer = owner.methods.stream().filter(m -> m.name.equals("<clinit>")).findFirst();
                if (initializer.isEmpty()) continue;
                var method = initializer.get();
                var frames = new Analyzer<>(new SourceInterpreter()).analyze(owner.name, method);
                for (int i = 0; i < method.instructions.size(); i++) {
                    if (!(method.instructions.get(i) instanceof MethodInsnNode call) || !call.name.equals("<init>") || !(call.owner.equals(owner.name) || call.owner.startsWith(owner.name + "$"))) continue;
                    Type[] parameters = Type.getArgumentTypes(call.desc);
                    if (parameters.length < 2 || !parameters[0].equals(Type.getType(String.class)) || !parameters[1].equals(Type.INT_TYPE)) continue;
                    var frame = frames[i];
                    int first = frame.getStackSize() - parameters.length;
                    Object name = constant(frame.getStack(first)), ordinal = constant(frame.getStack(first + 1));
                    if (name instanceof String && ordinal instanceof Integer) output.println(owner.name + "\t" + name + "\t" + ordinal);
                    else output.println(owner.name + "\t<unresolved>\t" + i);
                }
            }
        }
        if (output != System.out) output.close();
        if (args.length > 2) {
            Map<String, String> expected = rows(args[2]), actual = rows(args[1]);
            if (!expected.equals(actual)) {
                var owners = new TreeSet<String>();
                expected.forEach((key, value) -> {if (!value.equals(actual.get(key))) owners.add(key.split("\\t")[0]);});
                throw new IllegalStateException("Recovered enum order differs: " + owners);
            }
            System.out.println("verified_enum_constants=" + actual.size() + "; enums=" + actual.keySet().stream().map(key -> key.split("\\t")[0]).distinct().count());
        }
    }
    static Map<String, String> rows(String path) throws Exception {
        Map<String, String> rows = new TreeMap<>();
        for (String line : java.nio.file.Files.readAllLines(java.nio.file.Path.of(path))) {
            String[] columns = line.replace("\uFEFF", "").split("\\t");
            if (columns.length != 3 || columns[1].equals("<unresolved>")) throw new IllegalStateException("Unresolved enum entry: " + line);
            if (rows.put(columns[0] + "\t" + columns[1], columns[2]) != null) throw new IllegalStateException("Duplicate enum entry: " + line);
        }
        return rows;
    }
}

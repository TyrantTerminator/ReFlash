import java.nio.file.Path;
import java.util.*;
import java.util.zip.ZipFile;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.*;

class AuditMixins {
    static final String MIXIN = "Lorg/spongepowered/asm/mixin/Mixin;";
    static final Map<String, ClassNode> game = new HashMap<>();
    static final Set<String> problems = new LinkedHashSet<>();

    static ClassNode load(ZipFile jar, String entry) throws Exception {
        var node = new ClassNode();
        try (var input = jar.getInputStream(jar.getEntry(entry))) {
            new ClassReader(input).accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        }
        return node;
    }

    static List<AnnotationNode> annotations(List<AnnotationNode> a, List<AnnotationNode> b) {
        var out = new ArrayList<AnnotationNode>();
        if (a != null) out.addAll(a);
        if (b != null) out.addAll(b);
        return out;
    }

    static Object arg(AnnotationNode node, String name) {
        if (node.values == null) return null;
        for (int i = 0; i < node.values.size(); i += 2)
            if (name.equals(node.values.get(i))) return node.values.get(i + 1);
        return null;
    }

    static List<?> many(Object value) {
        if (value == null) return List.of();
        return value instanceof List<?> list ? list : List.of(value);
    }

    static boolean member(String owner, String name, String desc, boolean method, Set<String> visited) {
        if (owner == null || !visited.add(owner)) return false;
        var c = game.get(owner);
        if (c == null) return false;
        if (method && c.methods.stream().anyMatch(m -> m.name.equals(name) && (desc.isEmpty() || m.desc.equals(desc)))) return true;
        if (!method && c.fields.stream().anyMatch(f -> f.name.equals(name) && (desc.isEmpty() || f.desc.equals(desc)))) return true;
        if (member(c.superName, name, desc, method, visited)) return true;
        return c.interfaces.stream().anyMatch(i -> member(i, name, desc, method, visited));
    }

    static void check(String location, String fallback, String selector) {
        String owner = fallback;
        if (selector.startsWith("L") && selector.contains(";")) {
            int semicolon = selector.indexOf(';');
            owner = selector.substring(1, semicolon);
            selector = selector.substring(semicolon + 1);
        }
        boolean method = !selector.contains(":");
        int split = method ? selector.indexOf('(') : selector.indexOf(':');
        String name = split == -1 ? selector : selector.substring(0, split);
        String desc = split == -1 ? "" : selector.substring(split + (method ? 0 : 1));
        if (!game.containsKey(owner) || name.isBlank() || name.contains("*") || name.contains("{")) return;
        if (!member(owner, name, desc, method, new HashSet<>()))
            problems.add(location + " -> " + owner + "." + selector);
    }

    static void checkCallSite(String label, String owner, List<?> selectors, AnnotationNode at, String target) {
        if (!Set.of("INVOKE", "FIELD").contains(String.valueOf(arg(at, "value")))) return;
        var node = game.get(owner);
        if (node == null || selectors.isEmpty()) return;
        Map<String, Integer> matches = new TreeMap<>();
        for (var method : node.methods) {
            int seen = 0;
            for (var instruction : method.instructions) {
                String actual = switch (instruction) {
                    case MethodInsnNode call -> "L" + call.owner + ";" + call.name + call.desc;
                    case FieldInsnNode field -> "L" + field.owner + ";" + field.name + ":" + field.desc;
                    default -> "";
                };
                if (actual.equals(target) && (!(arg(at, "opcode") instanceof Integer opcode)
                        || opcode == instruction.getOpcode())) seen++;
            }
            if (seen > 0) matches.put(method.name + method.desc, seen);
        }
        if (matches.entrySet().stream().noneMatch(entry -> selectors.stream()
            .anyMatch(selector -> selector instanceof String value && (value.contains("(")
                ? entry.getKey().equals(value) : entry.getKey().startsWith(value + "("))))) {
            problems.add(label + " call site " + selectors + " -> " + target + " actual " + matches);
        }
    }

    static void inspect(String owner, ClassNode mixin) {
        for (var f : mixin.fields)
            for (var a : annotations(f.visibleAnnotations, f.invisibleAnnotations))
                if (a.desc.endsWith("/Shadow;") && many(arg(a, "aliases")).isEmpty())
                    check(mixin.name + " shadow", owner, f.name.replaceFirst("^shadow\\$", "") + ":" + f.desc);
        for (var m : mixin.methods)
            for (var a : annotations(m.visibleAnnotations, m.invisibleAnnotations)) {
                String label = mixin.name + "." + m.name;
                if (a.desc.endsWith("/Shadow;") && many(arg(a, "aliases")).isEmpty())
                    check(label + " shadow", owner, m.name.replaceFirst("^shadow\\$", "") + m.desc);
                if (a.desc.endsWith("/Accessor;") && arg(a, "value") instanceof String value && !value.isEmpty()) {
                    var type = Type.getMethodType(m.desc);
                    var field = type.getReturnType();
                    if (field.equals(Type.VOID_TYPE) && type.getArgumentTypes().length == 1)
                        field = type.getArgumentTypes()[0];
                    if (!field.equals(Type.VOID_TYPE)) check(label + " accessor", owner, value + ":" + field.getDescriptor());
                }
                if (a.desc.endsWith("/Invoker;") && arg(a, "value") instanceof String value && !value.isEmpty())
                    check(label + " invoker", owner, value + m.desc);
                for (var selector : many(arg(a, "method")))
                    if (selector instanceof String s) check(label + " method", owner, s);
                for (var node : many(arg(a, "at")))
                    if (node instanceof AnnotationNode at && arg(at, "target") instanceof String target) {
                        check(label + " injection point", owner, target);
                        checkCallSite(label, owner, many(arg(a, "method")), at, target);
                    }
            }
    }

    public static void main(String[] args) throws Exception {
        try (var jar = new ZipFile(Path.of(args[0]).toFile())) {
            for (var entry : jar.stream().filter(e -> e.getName().endsWith(".class")).toList()) {
                var node = load(jar, entry.getName());
                game.put(node.name, node);
            }
        }
        try (var jar = new ZipFile(Path.of(args[1]).toFile())) {
            for (var entry : jar.stream().filter(e -> e.getName().endsWith(".class")).toList()) {
                var node = load(jar, entry.getName());
                for (var a : annotations(node.visibleAnnotations, node.invisibleAnnotations))
                    if (a.desc.equals(MIXIN)) {
                        for (var value : many(arg(a, "value")))
                            if (value instanceof Type type) inspect(type.getInternalName(), node);
                        for (var value : many(arg(a, "targets")))
                            if (value instanceof String target) inspect(target.replace('.', '/'), node);
                    }
            }
        }
        System.out.println("Mixin selectors needing review: " + problems.size());
        problems.forEach(System.out::println);
    }
}

package top.vmct.i18npatches.theoneprobe;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.zip.ZipFile;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.BasicVerifier;

final class VerifyTargets {
    public static void main(String[] args) throws Exception {
        Set<String> available = Arrays.stream(Texts.class.getDeclaredMethods())
                .map(method -> method.getName() + Type.getMethodDescriptor(method))
                .collect(Collectors.toSet());
        int transformed = 0;
        try (ZipFile original = new ZipFile(args[0])) {
            for (String target : Arrays.copyOfRange(args, 1, args.length)) {
                ClassNode node = new ClassNode();
                try (var entry = original.getInputStream(original.getEntry(target.replace('.', '/') + ".class"))) {
                    new ClassReader(entry).accept(node, 0);
                }
                ProbeMixinPlugin.apply(target, node);
                for (var method : node.methods) {
                    boolean changed = false;
                    for (var instruction : method.instructions) {
                        if (instruction instanceof MethodInsnNode call
                                && call.owner.equals(Type.getInternalName(Texts.class))) {
                            if (!available.contains(call.name + call.desc)) {
                                throw new IllegalStateException("Missing helper for " + target + '#' + method.name);
                            }
                            transformed++;
                            changed = true;
                        }
                    }
                    if (changed) {
                        new Analyzer<>(new BasicVerifier()).analyze(node.name, method);
                    }
                }
            }
        }
        System.out.println("Verified " + transformed + " instruction sites in " + (args.length - 1) + " target classes.");
    }
}

package top.vmct.i18npatches.theoneprobe;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import com.google.gson.Gson;
import com.google.gson.annotations.SerializedName;
import com.google.gson.reflect.TypeToken;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

public final class ProbeMixinPlugin implements IMixinConfigPlugin {
    private static final String TEXTS = Type.getInternalName(Texts.class);
    private static final String STRING = "Ljava/lang/String;";
    private static final String CONCAT_FACTORY = "java/lang/invoke/StringConcatFactory";
    private static final Map<String, List<Site>> SITES = readSites();

    private record Site(String method, String key, String literal, String recipe, int count, Integer ordinal,
                        boolean deferred, @SerializedName("configured_label") boolean configuredLabel) {
        boolean matches(AbstractInsnNode instruction) {
            if (instruction instanceof LdcInsnNode constant) {
                return literal != null && literal.equals(constant.cst);
            }
            if (instruction instanceof InvokeDynamicInsnNode concat) {
                return recipe != null && CONCAT_FACTORY.equals(concat.bsm.getOwner())
                        && concat.bsmArgs.length == 1 && recipe.equals(concat.bsmArgs[0]);
            }
            return false;
        }

        InsnList replacement(AbstractInsnNode original) {
            InsnList result = new InsnList();
            result.add(new LdcInsnNode(key));
            if (original instanceof InvokeDynamicInsnNode concat) {
                String fallback = recipe.replace("%", "%%").replace("\u0001", "%s");
                result.add(new LdcInsnNode(fallback));
                String params = concat.desc.substring(0, concat.desc.indexOf(')'));
                result.add(new MethodInsnNode(Opcodes.INVOKESTATIC, TEXTS, "format",
                        params + STRING + STRING + ')' + STRING, false));
            } else {
                result.add(new LdcInsnNode(literal));
                result.add(new MethodInsnNode(Opcodes.INVOKESTATIC, TEXTS, "literal",
                        "(" + STRING + STRING + ")" + STRING, false));
            }
            return result;
        }
    }

    private record Change(MethodNode method, AbstractInsnNode instruction, Site site) {}

    private static Map<String, List<Site>> readSites() {
        var stream = Objects.requireNonNull(ProbeMixinPlugin.class.getResourceAsStream(
                "/vmct_i18n_theoneprobe.origins.json"));
        try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return new Gson().fromJson(reader, new TypeToken<Map<String, List<Site>>>() {}.getType());
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Cannot read The One Probe text locations", e);
        }
    }

    // Keep every edit at its audited upstream instruction so names, configured labels,
    // item contents and provider strings supplied by other mods retain their original data.
    static void apply(String className, ClassNode target) {
        List<Change> changes = new ArrayList<>();
        for (Site site : SITES.get(className)) {
            List<Change> found = new ArrayList<>();
            for (MethodNode method : target.methods) {
                if (!site.method.equals(method.name) && !site.method.equals(method.name + method.desc)) {
                    continue;
                }
                for (AbstractInsnNode instruction : method.instructions) {
                    if (site.matches(instruction)) {
                        found.add(new Change(method, instruction, site));
                    }
                }
            }
            if (found.size() != site.count) {
                throw new IllegalStateException(className + '#' + site.method + " / " + site.key
                        + ": expected " + site.count + " instructions, found " + found.size());
            }
            // Preset and configured labels are looked up when they are shown.
            if (site.deferred || site.configuredLabel) {
                continue;
            }
            if (site.ordinal == null) {
                changes.addAll(found);
            } else {
                changes.add(found.get(site.ordinal));
            }
        }
        Set<AbstractInsnNode> seen = new HashSet<>();
        Set<MethodNode> affected = new HashSet<>();
        for (Change change : changes) {
            if (!seen.add(change.instruction)) {
                throw new IllegalStateException("Overlapping The One Probe text locations in " + className);
            }
            change.method.instructions.insertBefore(change.instruction, change.site.replacement(change.instruction));
            change.method.instructions.remove(change.instruction);
            affected.add(change.method);
        }
        for (MethodNode method : affected) {
            method.maxStack += 2;
        }
    }

    @Override
    public void onLoad(String mixinPackage) {}

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return SITES.containsKey(targetClassName);
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        apply(targetClassName, targetClass);
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
}

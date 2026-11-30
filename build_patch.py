"""Build the VM Translation Group's The One Probe patch for Forge 1.20.1."""

import argparse
from hashlib import sha256
import json
import os
from pathlib import Path
import re
import subprocess
import tempfile
from zipfile import ZIP_DEFLATED, ZipFile

HERE = Path(__file__).resolve().parent
MOD = "vmct_i18n_theoneprobe"
PACKAGE = "top.vmct.i18npatches.theoneprobe"
MIXINS = MOD + ".mixins.json"
MC = "1.20.1-20230612.114412"
TARGET_HASH = "acba70da4e61b4df44e2a04885d879d91127fb387635c8938bd7747b4af69247"
FORMAT = re.compile(r"%%|%(?:(\d+)\$)?s")


def read_json(path):
    def unique_keys(pairs):
        data = dict(pairs)
        if len(pairs) != len(data):
            raise ValueError(f"Duplicate key in {path}")
        return data

    return json.loads(path.read_text(encoding="utf-8"), object_pairs_hook=unique_keys)


def arguments(text):
    automatic = 1
    result = []
    for match in FORMAT.finditer(text):
        if match.group() == "%%":
            continue
        result.append(int(match[1]) if match[1] else automatic)
        if not match[1]:
            automatic += 1
    return sorted(result)


def validate_catalogs(origins, en, zh):
    sites = [site for group in origins.values() for site in group]
    keys = {site["key"] for site in sites}
    if keys != en.keys() or keys != zh.keys():
        raise ValueError("Source sites and both language catalogs must have the same keys.")
    for site in sites:
        key = site["key"]
        english = en[key]
        chinese = zh[key]
        if not key.startswith(MOD + ".") or not isinstance(english, str) or not isinstance(chinese, str):
            raise ValueError(f"Invalid language entry {key}")
        if "literal" in site:
            expected = site["literal"].split("=", 1)[1] if site.get("configured_label") else site["literal"]
        else:
            expected = site["recipe"].replace("%", "%%").replace("\u0001", "%s")
            if "%" in FORMAT.sub("", chinese):
                raise ValueError(f"Invalid format string {key}")
        if english != expected or arguments(english) != arguments(chinese):
            raise ValueError(f"Language or placeholders differ from the audited source for {key}")


def generate_mixins(origins, output, handwritten):
    names = []
    for target, sites in origins.items():
        if all(site.get("configured_label") for site in sites):
            continue
        name = target.rsplit(".", 1)[-1] + "Mixin"
        names.append(name)
        if name in handwritten:
            continue
        deferred = [site for site in sites if site.get("deferred")]
        imports = ""
        body = ""
        if deferred:
            imports = """import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import top.vmct.i18npatches.theoneprobe.Texts;
"""
            cases = "\n".join(
                f'            case {json.dumps(site["literal"])} -> Texts.literal({json.dumps(site["key"])}, original);'
                for site in deferred
            )
            body = f"""
    @ModifyArg(method = "addPreset", at = @At(value = "INVOKE",
            target = "Lmcjty/theoneprobe/rendering/RenderHelper;renderText(Lnet/minecraft/client/Minecraft;Lnet/minecraft/client/gui/GuiGraphics;IILjava/lang/String;)I"),
            index = 4, require = 1, allow = 1)
    private String vmct\u0024presetLabel(String original) {{
        return switch (original) {{
{cases}
            default -> original;
        }};
    }}
"""
        (output / (name + ".java")).write_text(
            f"""package {PACKAGE}.mixin;

import org.spongepowered.asm.mixin.Mixin;
{imports}
@Mixin(targets = "{target}", remap = false)
abstract class {name} {{{body}}}
""",
            encoding="utf-8",
        )
    return {
        "required": True,
        "minVersion": "0.8.5",
        "package": PACKAGE + ".mixin",
        "compatibilityLevel": "JAVA_17",
        "plugin": PACKAGE + ".ProbeMixinPlugin",
        "client": names,
    }


def generate_configured_labels(origins, output):
    labels = [
        (*site["literal"].split("=", 1), site["key"])
        for sites in origins.values() for site in sites if site.get("configured_label")
    ]
    if len({tag for tag, _, _ in labels}) != len(labels):
        raise ValueError("Duplicate harvest tag in configured labels.")
    rows = ",\n".join(
        f"        Map.entry({json.dumps(tag)}, new Label({json.dumps(original)}, {json.dumps(key)}))"
        for tag, original, key in labels
    )
    (output / "HarvestLabels.java").write_text(
        f"""package {PACKAGE};

import java.util.Map;

public final class HarvestLabels {{
    private record Label(String original, String key) {{}}

    private static final Map<String, Label> LABELS = Map.ofEntries(
{rows}
    );

    private HarvestLabels() {{}}

    public static String translate(String tag, String configured) {{
        Label label = LABELS.get(tag);
        return label != null && label.original.equals(configured)
                ? Texts.literal(label.key, configured) : configured;
    }}
}}
""",
        encoding="utf-8",
    )


def build(args):
    target = args.theoneprobe.resolve()
    if sha256(target.read_bytes()).hexdigest() != TARGET_HASH:
        raise ValueError("Expected the audited The One Probe 1.20.1-10.0.5 release JAR.")

    origins_file = HERE / "origins.json"
    origins = read_json(origins_file)
    catalogs = [HERE / "src/main/resources/assets" / MOD / "lang" / name
                for name in ("en_us.json", "zh_cn.json")]
    english, chinese = map(read_json, catalogs)
    validate_catalogs(origins, english, chinese)

    libs = args.libraries.resolve()
    forge = "1.20.1-" + args.forge
    classpath = [
        libs / f"net/minecraft/client/{MC}/client-{MC}-srg.jar",
        libs / f"net/minecraftforge/javafmllanguage/{forge}/javafmllanguage-{forge}.jar",
        libs / "org/spongepowered/mixin/0.8.5/mixin-0.8.5.jar",
        libs / "org/ow2/asm/asm/9.8/asm-9.8.jar",
        libs / "org/ow2/asm/asm-tree/9.8/asm-tree-9.8.jar",
        libs / "org/ow2/asm/asm-analysis/9.8/asm-analysis-9.8.jar",
        libs / "com/google/code/gson/gson/2.10/gson-2.10.jar",
    ]
    bin_dir = args.java_home.resolve() / "bin"
    exe = ".exe" if os.name == "nt" else ""
    javac, java = (bin_dir / (name + exe) for name in ("javac", "java"))
    for path in [*classpath, javac, java]:
        if not path.is_file():
            raise FileNotFoundError(path)

    src = HERE / "src/main"
    resources = src / "resources"
    version = (HERE / "VERSION").read_text(encoding="ascii").strip()
    compatibility = (HERE / "compatibility.json").read_bytes()
    definition = json.loads(compatibility)
    author = definition["author"].replace("\\", "\\\\")
    destination = Path("build/vmct-i18n").resolve()
    destination.mkdir(parents=True, exist_ok=True)
    output = destination / f"vmct-i18n-{definition['target']}-{version}.zip"

    with tempfile.TemporaryDirectory(dir=destination) as temporary:
        work = Path(temporary)
        classes = work / "classes"
        validation = work / "validation"
        generated = work / "generated"
        generated.mkdir()
        handwritten = {path.stem for path in (src / "java").rglob("*Mixin.java")}
        mixins = generate_mixins(origins, generated, handwritten)
        generate_configured_labels(origins, generated)
        sources = sorted((src / "java").rglob("*.java")) + sorted(generated.glob("*.java"))
        compiler = [javac, "--release", "17", "-proc:none", "-encoding", "UTF-8", "-cp"]
        cp = os.pathsep.join(map(str, classpath))
        subprocess.run([*compiler, cp, "-d", classes, *sources], check=True)
        (classes / (MOD + ".origins.json")).write_bytes(origins_file.read_bytes())
        validation_sources = sorted((HERE / "src/verify").glob("*.java"))
        validation_cp = os.pathsep.join((str(classes), cp))
        subprocess.run([*compiler, validation_cp, "-d", validation, *validation_sources], check=True)
        subprocess.run([java, "-cp", os.pathsep.join((str(validation), validation_cp)),
                        PACKAGE + ".VerifyTargets", target, *origins], check=True)

        staging = work / output.name
        with ZipFile(staging, "w", compression=ZIP_DEFLATED) as jar:
            jar.writestr("compatibility.json", compatibility)
            jar.writestr(f"licenses/{definition['target']}.txt", (HERE / "LICENSE").read_bytes())
            jar.writestr("patch.properties",
                         f"format=1\ntarget={definition['target']}\nid={definition['patchId']}\n"
                         f"patchVersion={version}\nauthor={author}\nmixins={MIXINS}\n")
            jar.writestr(MIXINS, json.dumps(mixins, indent=2) + "\n")
            for folder in (classes, resources):
                for path in sorted(folder.rglob("*")):
                    if path.is_file():
                        jar.writestr(path.relative_to(folder).as_posix(), path.read_bytes())
        staging.replace(output)
    print(f"Built {output} ({len(english)} translation keys)")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--theoneprobe", type=Path, required=True)
    parser.add_argument("--libraries", type=Path, required=True)
    parser.add_argument("--java-home", type=Path, required=True)
    parser.add_argument("--forge", default="47.4.10")
    build(parser.parse_args())

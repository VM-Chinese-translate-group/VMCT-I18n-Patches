"""Build the VM Translation Group's Forge 1.20.1 localization patches."""

import argparse
from collections import Counter, defaultdict
from hashlib import sha256
import json
import os
from pathlib import Path
import re
import subprocess
import tempfile
from zipfile import ZIP_DEFLATED, ZipFile

HERE = Path(__file__).resolve().parent
MOD = "vmct_i18n_patches"
MTS_PREFIX = f"{MOD}.mts."
MTS_PACKAGE = "top.vmct.i18npatches.mts"
PACKAGE = f"{MTS_PACKAGE}.mixin"
MIXINS = f"{MOD}.mts.mixins.json"
MC_VERSION = "1.20.1-20230612.114412"
PLACEHOLDER = re.compile(r"%(?:(\d+)\$)?s|%%")


def require_unique(pairs):
    result = dict(pairs)
    if len(result) != len(pairs):
        raise ValueError("Duplicate JSON key.")
    return result


def load_json(path):
    return json.loads(path.read_text(encoding="utf-8"), object_pairs_hook=require_unique)


def placeholders(value):
    next_index = 1
    indices = []
    for match in PLACEHOLDER.finditer(value):
        if match.group() == "%%":
            continue
        indices.append(int(match[1]) if match[1] else next_index)
        if match[1] is None:
            next_index += 1
    return sorted(indices)


def java_string(value):
    return json.dumps(value, ensure_ascii=False)


def ldc_strings(listing):
    by_method = defaultdict(Counter)
    name = ""
    for line in listing.splitlines():
        declaration = re.match(r"^  \S.*?\b([\w$]+)\([^)]*\)", line)
        if declaration:
            name = declaration[1]
        constant = re.match(r"^ +\d+: ldc(?:_w)? +#\d+ +// String (.*)$", line)
        if constant:
            # javap uses Java string escapes, including backslash-apostrophe.
            value = json.loads('"' + constant[1].replace("\\'", "'") + '"')
            by_method[name][value] += 1
    return by_method


def generate_literal_mixins(sites, english, mts, javap, output):
    grouped = defaultdict(list)
    for key, site in sites.items():
        target, method = site["at"].split("#")
        grouped[target].append((key, method, site))

    result = []
    for target, entries in grouped.items():
        listing = subprocess.check_output(
            [javap, "-J-Dfile.encoding=UTF-8", "-p", "-c", "-classpath", mts, target],
            encoding="utf-8",
        )
        literals = ldc_strings(listing)
        name = "Literal" + target.rsplit(".", 1)[-1].replace("$", "_") + "Mixin"
        result.append(name)
        lines = [
            f"package {PACKAGE};",
            "",
            "import org.spongepowered.asm.mixin.Mixin;",
            "import org.spongepowered.asm.mixin.injection.Constant;",
            "import org.spongepowered.asm.mixin.injection.ModifyConstant;",
            f"import {MTS_PACKAGE}.Texts;",
            "",
            f"@Mixin(value = {target}.class, remap = false)",
            f"abstract class {name} {{",
        ]
        for index, (key, method, site) in enumerate(entries):
            value = site.get("match", english[key])
            count = site.get("count", 1)
            actual = literals[method][value]
            if actual != count:
                raise ValueError(f"{target}#{method}: {key} expected {count} literals, found {actual}.")
            short_key = key.removeprefix(MTS_PREFIX)
            modifier = "static " if site.get("static") else ""
            lines.extend([
                f"    @ModifyConstant(method = {java_string(method)},",
                f"            constant = @Constant(stringValue = {java_string(value)}),",
                f"            require = {count}, allow = {count})",
                f"    private {modifier}String mtsi18n${index}(String original) {{",
                f"        return Texts.literal({java_string(short_key)}, original);",
                "    }",
                "",
            ])
        (output / f"{name}.java").write_text("\n".join(lines + ["}", ""]), encoding="utf-8")
    return result


def generate_message_templates(groups, english, output):
    lines = [
        f"package {MTS_PACKAGE};",
        "",
        "import java.util.List;",
        "",
        "public final class KnownMessages {",
        "    private KnownMessages() {}",
    ]
    for group, keys in groups.items():
        lines.extend(["", f"    public static final List<MessageTemplate> {group.upper()} = List.of("])
        templates = []
        for key in keys:
            short_key = key.removeprefix(MTS_PREFIX)
            templates.append(f"        new MessageTemplate({java_string(short_key)}, {java_string(english[key])})")
        lines.extend([",\n".join(templates), "    );"])
    output.write_text("\n".join(lines + ["}", ""]), encoding="utf-8")


def generate_mts_module(version, common, client, output):
    common_entries = ", ".join(map(java_string, common))
    client_entries = ", ".join(map(java_string, client))
    output.write_text(
        f"""package {MTS_PACKAGE};

import java.util.List;

final class MtsModule {{
    static final List<String> VERSIONS = List.of({", ".join(map(java_string, version))});
    static final List<String> COMMON = List.of({common_entries});
    static final List<String> CLIENT = List.of({client_entries});

    private MtsModule() {{}}
}}
""",
        encoding="utf-8",
    )


def generate_pack_sources(origins, english, archives, output):
    def write_class(name, contents):
        (output / (name + ".java")).write_text(
            f"package {MTS_PACKAGE};\n\nimport java.util.List;\nimport java.util.Map;\n\n"
            f"final class {name} {{\n{contents}\n}}\n", encoding="utf-8",
        )

    def verify(path, check):
        for archive in archives:
            with ZipFile(archive) as source:
                if path in source.namelist():
                    check(source.read(path))
                    return

    readouts = []
    for path, records in origins["readout_resources"].items():
        def check_formats(content):
            actual = Counter(re.findall(r'"variableFormat"\s*:\s*"([^"]*)"', content.decode()))
            for _, original, _, expected in records:
                if actual[original] != expected:
                    raise ValueError(f"Unexpected format count for {original} in {path}.")

        verify(path, check_formats)
        pack = path.split("/")[1]
        definition = Path(path).stem
        for key, original, number, _ in records:
            selector = java_string(f"{pack}:{definition}:{original}")
            fields = ", ".join(map(java_string, (key.removeprefix(MTS_PREFIX), number, english[key])))
            readouts.append(f"        Map.entry({selector}, new PackReadouts.Readout({fields}))")

    mapping = ",\n".join(readouts)
    write_class("ReadoutSources", f"""    private static final Map<String, PackReadouts.Readout> VALUES = Map.ofEntries(
{mapping}
    );

    static PackReadouts.Readout find(String pack, String item, String format) {{
        return VALUES.get(pack + ":" + item + ":" + format);
    }}""")

    textures = []
    for path, layout in origins["texture_resources"].items():
        digest = layout["sha256"]

        def check_texture(content):
            if sha256(content).hexdigest() != digest:
                raise ValueError(f"Instrument texture changed in {path}.")

        verify(path, check_texture)
        labels = []
        for key, x, y, width, height, background, color in layout["labels"]:
            labels.append(
                f"            new InstrumentTextures.Label({java_string(key)}, {java_string(english[key])}, "
                f"{x}, {y}, {width}, {height}, 0x{background}, 0x{color})"
            )
        _, pack, texture = path.split("/", 2)
        rows = ",\n".join(labels)
        textures.append(f"        Map.entry(\"{pack}:{texture}\", new InstrumentTextures.Layout(\"{digest}\", List.of(\n{rows}\n        )))")
    mapping = ",\n".join(textures)
    write_class("TextureSources", f"""    static final Map<String, InstrumentTextures.Layout> LAYOUTS = Map.ofEntries(
{mapping}
    );""")


def build(args):
    args.mts = args.mts.resolve()
    args.libraries = args.libraries.resolve()
    args.java_home = args.java_home.resolve()
    src = HERE / "src/main"
    resources = src / "resources"
    version = (HERE / "VERSION").read_text(encoding="ascii").strip()
    compatibility = (HERE / "compatibility.json").read_bytes()
    definition = json.loads(compatibility)
    author = definition["author"].replace("\\", "\\\\")
    origins = load_json(HERE / "origins.json")
    supported_mts = sorted({row["targetVersion"] for row in definition["compatibility"]})
    hashes = {row["targetSha256"] for row in definition["compatibility"]
              if row["targetVersion"] == args.target_version}
    if sha256(args.mts.read_bytes()).hexdigest() not in hashes:
        raise ValueError(f"Unexpected MTS input for {args.target_version}")
    with ZipFile(args.mts) as original:
        manifest = original.read("META-INF/MANIFEST.MF").decode()
        if f"Implementation-Version: {args.target_version}" not in manifest.splitlines():
            raise ValueError(f"Expected an MTS JAR with version {supported_mts}.")

    catalogs = [HERE / "src/main/resources/assets" / MOD / "lang" / name
                for name in ("en_us.json", "zh_cn.json")]
    english, chinese = map(load_json, catalogs)
    if english.keys() != chinese.keys():
        raise ValueError(f"Catalog keys differ: {sorted(english.keys() ^ chinese.keys())}")
    for key, value in english.items():
        if not key.startswith(MTS_PREFIX) or not isinstance(value, str) or not isinstance(chinese[key], str):
            raise ValueError(f"Invalid catalog entry: {key}")
        if placeholders(value) != placeholders(chinese[key]):
            raise ValueError(f"Placeholders differ: {key}")

    mixins = load_json(resources / MIXINS)
    panel_resources = origins.get("panel_resources", {})
    panel_keys = {key for labels in panel_resources.values() for key in labels}
    readout_keys = {row[0] for records in origins["readout_resources"].values() for row in records}
    texture_keys = {row[0] for layout in origins["texture_resources"].values() for row in layout["labels"]}
    if set(origins["literals"]) | set(origins["dynamic"]) | panel_keys | readout_keys | texture_keys != english.keys():
        raise ValueError("Record source locations for every catalog key in origins.json.")
    hashes = {row["targetSha256"] for row in definition["compatibility"]
              if row["targetVersion"] == args.target_version}
    if sha256(args.mts.read_bytes()).hexdigest() not in hashes:
        raise ValueError(f"Unexpected MTS input for {args.target_version}")
    with ZipFile(args.mts) as original:
        for path, labels in panel_resources.items():
            expected = Counter({english[key]: count for key, count in labels.items()})
            raw = original.read(path).decode("utf-8")
            actual = Counter(re.findall(r'"text"\s*:\s*"([^"]*)"', raw))
            if actual != expected:
                raise ValueError(f"Default panel labels changed in {path}: {dict(actual)}.")

    bin_dir = args.java_home / "bin"
    javac = bin_dir / ("javac.exe" if os.name == "nt" else "javac")
    javap = bin_dir / ("javap.exe" if os.name == "nt" else "javap")
    forge = args.forge
    classpath = [
        args.mts,
        args.libraries / f"net/minecraft/client/{MC_VERSION}/client-{MC_VERSION}-srg.jar",
        args.libraries / f"net/minecraftforge/javafmllanguage/1.20.1-{forge}/javafmllanguage-1.20.1-{forge}.jar",
        args.libraries / f"net/minecraftforge/fmlloader/1.20.1-{forge}/fmlloader-1.20.1-{forge}.jar",
        args.libraries / "net/minecraftforge/forgespi/7.0.1/forgespi-7.0.1.jar",
        args.libraries / "net/minecraftforge/mergetool/1.1.5/mergetool-1.1.5-api.jar",
        args.libraries / "org/spongepowered/mixin/0.8.5/mixin-0.8.5.jar",
        args.libraries / "org/ow2/asm/asm/9.8/asm-9.8.jar",
        args.libraries / "org/ow2/asm/asm-tree/9.8/asm-tree-9.8.jar",
        args.libraries / "org/apache/maven/maven-artifact/3.8.5/maven-artifact-3.8.5.jar",
        args.libraries / "com/mojang/brigadier/1.1.8/brigadier-1.1.8.jar",
    ]
    for path in [*classpath, javac, javap]:
        if not path.is_file():
            raise FileNotFoundError(path)

    destination = Path("build/vmct-i18n").resolve()
    destination.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(dir=destination) as temporary:
        scratch = Path(temporary)
        classes = scratch / "classes"
        generated = scratch / "generated"
        classes.mkdir()
        generated.mkdir()
        common = mixins.pop("mixins")
        client = mixins.pop("client")
        client.extend(generate_literal_mixins(origins["literals"], english, args.mts, javap, generated))
        generate_mts_module(supported_mts, common, client, generated / "MtsModule.java")
        generate_message_templates(origins["patterns"], english, generated / "KnownMessages.java")
        generate_pack_sources(origins, english, [args.mts, *args.content_pack], generated)
        sources = sorted((src / "java").rglob("*.java")) + sorted(generated.glob("*.java"))
        subprocess.run(
            [javac, "--release", "17", "-encoding", "UTF-8", "-proc:none",
             "-cp", os.pathsep.join(map(str, classpath)), "-d", classes, *sources],
            check=True,
            cwd=scratch,
        )
        for name in common + client:
            path = Path(*PACKAGE.split(".")) / f"{name}.class"
            if not (classes / path).is_file():
                raise ValueError(f"Missing Mixin class: {name}")

        output = destination / f"vmct-i18n-{definition['target']}-{version}.zip"
        staging = scratch / output.name
        with ZipFile(staging, "w", compression=ZIP_DEFLATED) as jar:
            jar.writestr("compatibility.json", compatibility)
            jar.writestr(f"licenses/{definition['target']}.txt", (HERE / "LICENSE").read_bytes())
            jar.writestr("patch.properties",
                         f"format=1\ntarget={definition['target']}\nid={definition['patchId']}\n"
                         f"patchVersion={version}\nauthor={author}\nmixins={MIXINS}\n")
            jar.writestr(MIXINS, json.dumps(mixins, indent=2) + "\n")
            for path in sorted(resources.rglob("*")):
                if path.is_file() and path.name != MIXINS:
                    jar.writestr(path.relative_to(resources).as_posix(), path.read_bytes())
            for path in sorted(classes.rglob("*.class")):
                jar.writestr(path.relative_to(classes).as_posix(), path.read_bytes())
        staging.replace(output)
    print(f"Built {output} ({len(english)} English/Chinese entries)")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--target-version", required=True)
    parser.add_argument("--mts", type=Path, required=True)
    parser.add_argument("--content-pack", action="append", type=Path, default=[],
                        help="Optionally verify a content pack's published texture and text sources.")
    parser.add_argument("--libraries", type=Path, required=True)
    parser.add_argument("--java-home", type=Path, required=True)
    parser.add_argument("--forge", default="47.4.10")
    build(parser.parse_args())

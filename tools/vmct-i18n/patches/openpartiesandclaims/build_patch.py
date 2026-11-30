"""Build the VM Translation Group patch against Open Parties and Claims Forge 0.33.0."""

import argparse
from hashlib import sha256
import json
import os
from pathlib import Path
import re
import subprocess
import tempfile
import tomllib
from zipfile import ZIP_DEFLATED, ZipFile

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[3]
MOD = "vmct_i18n_openpartiesandclaims"
PACKAGE = "top.vmct.i18npatches.openpartiesandclaims"
MIXINS = MOD + ".mixins.json"
LITERAL = "net/minecraft/network/chat/Component.m_237113_:(Ljava/lang/String;)Lnet/minecraft/network/chat/MutableComponent;"
INVOKE_TARGET = "L" + LITERAL.replace(".", ";", 1).replace(":", "", 1)


def read_json(path):
    def unique_object(pairs):
        result = dict(pairs)
        if len(result) != len(pairs):
            raise ValueError(f"Duplicate key in {path}")
        return result

    return json.loads(path.read_text(encoding="utf-8"), object_pairs_hook=unique_object)


def validate_catalogs(origins, english, chinese):
    expected = {
        MOD + "." + site["key"]: site["literal"]
        for sites in origins["sites"].values() for site in sites if "key" in site
    }
    expected.update({MOD + ".rank." + key: label for key, label in origins["ranks"].items()})
    translations = origins["upstreamTranslations"]
    expected.update({key: entry["english"] for key, entry in translations.items()})
    if english != expected or chinese.keys() != expected.keys():
        raise ValueError("Audited source and both language catalogs must agree.")
    for key, value in chinese.items():
        if not isinstance(value, str) or not value.strip():
            raise ValueError(f"{key}: Chinese translation is empty.")
        placeholders = r"%[1-9]\d*\$s"
        if "%" in re.sub(placeholders, "", value) or sorted(re.findall(placeholders, value)) != sorted(
                re.findall(placeholders, english[key])):
            raise ValueError(f"{key}: Chinese translation must preserve the original placeholders.")


def verify_sites(javap, target, class_name, sites):
    output = subprocess.check_output(
        [javap, "-J-Dfile.encoding=UTF-8", "-p", "-c", "-s", "-classpath", target, class_name],
        encoding="utf-8",
    )
    methods = {}
    lines = output.splitlines()
    for index, line in enumerate(lines):
        if not line.startswith("    descriptor:") or lines[index + 1].strip() != "Code:":
            continue
        header = lines[index - 1].strip()
        if header == "static {};":
            name = "<clinit>"
        else:
            name = header.split("(", 1)[0].split()[-1]
            if name == class_name:
                name = "<init>"
        end = next((i for i in range(index + 2, len(lines)) if not lines[i].strip()), len(lines))
        methods[name, line.split(": ", 1)[1]] = [
            (int(match[1]), match[2])
            for instruction in lines[index + 2:end]
            if (match := re.match(r"^\s*(\d+): (.+)$", instruction))
        ]
    for site in sites:
        point = f"{class_name}#{site['method']} at bytecode offset {site['offset']}"
        code = methods[site["method"], site["descriptor"]]
        literal = site.get("literal", "").replace("'", "\\'")
        if site["kind"] in ("string", "category"):
            matches = [offset for offset, line in code if line.endswith("// String " + literal)]
            if matches != [site["offset"]]:
                raise ValueError(f"{point}: literal moved")
            continue
        invoke = site.get("invoke", LITERAL)
        calls = [(index, offset) for index, (offset, line) in enumerate(code) if invoke in line]
        ordinal = site["ordinal"]
        index, offset = calls[ordinal]
        if offset != site["offset"]:
            raise ValueError(f"{point}: component call moved")
        preceding = code[index - 1][1]
        evidence = site.get("evidence", "// String " + literal if literal else None)
        if evidence and evidence not in preceding:
            raise ValueError(f"{point}: operand moved")
    print(f"Verified {len(sites)} hooks in {class_name}")


def generate_mixin(class_name, sites, work):
    short_name = class_name.rsplit(".", 1)[1] + "Mixin"
    handlers = []
    for index, site in enumerate(sites):
        method = json.dumps(site["method"] + site["descriptor"])
        kind = site["kind"]
        modifier = "" if class_name.endswith(".MainMenu") else "static "
        if kind in ("string", "category"):
            literal = json.dumps(site["literal"])
            key = json.dumps(MOD + "." + site["key"])
            result = key if kind == "category" else f"Component.m_264568_({key}, original).getString()"
            handlers.append(f"""
    @ModifyConstant(method = {method}, constant = @Constant(stringValue = {literal}),
            require = 1, allow = 1)
    private String vmct$translate{index}(String original) {{
        return {result};
    }}""")
            continue
        body = "Texts.rank(original)"
        if kind == "component":
            key = json.dumps(MOD + "." + site["key"])
            body = f"Component.m_264568_({key}, original)"
        handlers.append(f"""
    @Redirect(method = {method}, at = @At(value = "INVOKE",
            target = "{INVOKE_TARGET}", ordinal = {site['ordinal']}), require = 1, allow = 1)
    private {modifier}MutableComponent vmct$translate{index}(String original) {{
        return {body};
    }}""")
    contents = f"""package {PACKAGE}.mixin;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;
import {PACKAGE}.Texts;

@Mixin(targets = "{class_name}", remap = false)
abstract class {short_name} {{
{"".join(handlers)}
}}
"""
    (work / (short_name + ".java")).write_text(contents, encoding="utf-8")
    return short_name


def build(args):
    target = args.openpartiesandclaims.resolve()
    origins = read_json(HERE / "origins.json")
    if sha256(target.read_bytes()).hexdigest() != origins["targetSha256"]:
        raise ValueError("Expected the audited Open Parties and Claims Forge 1.20.1-0.33.0 release JAR.")
    assets = Path("kubejs/assets") / MOD / "lang"
    catalogs = {
        "en_us": ROOT / "Source" / assets / "en_us.json",
        "zh_cn": ROOT / "CNPack" / assets / "zh_cn.json",
    }
    english, chinese = map(read_json, catalogs.values())
    validate_catalogs(origins, english, chinese)
    with ZipFile(target) as upstream:
        default_language = json.loads(upstream.read("assets/openpartiesandclaims/lang/en_us.json"))
    for key, entry in origins["upstreamTranslations"].items():
        if default_language.get(key) != entry["english"]:
            raise ValueError(f"{key}: upstream English differs from the audited default.")

    libs = args.libraries.resolve()
    mc = "1.20.1-20230612.114412"
    forge = "1.20.1-" + args.forge
    classpath = [
        target,
        libs / f"net/minecraft/client/{mc}/client-{mc}-srg.jar",
        libs / f"net/minecraftforge/javafmllanguage/{forge}/javafmllanguage-{forge}.jar",
        libs / "org/spongepowered/mixin/0.8.5/mixin-0.8.5.jar",
        libs / "com/mojang/brigadier/1.1.8/brigadier-1.1.8.jar",
    ]
    bin_dir = args.java_home.resolve() / "bin"
    suffix = ".exe" if os.name == "nt" else ""
    javac, javap = [bin_dir / (tool + suffix) for tool in ("javac", "javap")]
    for path in [*classpath, javac, javap]:
        if not path.is_file():
            raise FileNotFoundError(path)

    src = HERE / "src/main"
    resources = src / "resources"
    logo = HERE.parents[1] / "src/main/resources/vmct-i18n-logo.png"
    metadata = tomllib.loads((resources / "META-INF/mods.toml").read_text(encoding="utf-8"))
    version = metadata["mods"][0]["version"]
    destination = ROOT / "build/vmct-i18n"
    destination.mkdir(parents=True, exist_ok=True)
    output = destination / f"vmct-i18n-openpartiesandclaims-{version}.jar"
    with tempfile.TemporaryDirectory(dir=destination) as temporary:
        work = Path(temporary)
        classes = work / "classes"
        config = {
            "required": True,
            "minVersion": "0.8.5",
            "package": PACKAGE + ".mixin",
            "compatibilityLevel": "JAVA_17",
            "mixins": [],
            "client": [],
        }
        for class_name, sites in origins["sites"].items():
            verify_sites(javap, target, class_name, sites)
            if all(site["kind"] == "manual" for site in sites):
                mixin = class_name.rsplit(".", 1)[1] + "Mixin"
                java_path = src / "java" / (PACKAGE + ".mixin").replace(".", "/") / (mixin + ".java")
                if not java_path.is_file():
                    raise FileNotFoundError(java_path)
            else:
                mixin = generate_mixin(class_name, sites, work)
            config["client" if class_name.startswith("xaero.pac.client.") else "mixins"].append(mixin)
        sources = sorted((src / "java").rglob("*.java")) + sorted(work.glob("*.java"))
        subprocess.run(
            [javac, "--release", "17", "-proc:none", "-encoding", "UTF-8",
             "-cp", os.pathsep.join(map(str, classpath)), "-d", classes, *sources],
            check=True,
        )

        staging = work / output.name
        with ZipFile(staging, "w", compression=ZIP_DEFLATED) as jar:
            jar.writestr("META-INF/vmct-i18n-compatibility.json", (HERE / "compatibility.json").read_bytes())
            jar.writestr("META-INF/MANIFEST.MF", f"Manifest-Version: 1.0\r\nMixinConfigs: {MIXINS}\r\n\r\n")
            jar.writestr(MIXINS, json.dumps(config, indent=2) + "\n")
            for folder in (classes, resources):
                for path in sorted(folder.rglob("*")):
                    if path.is_file():
                        jar.writestr(path.relative_to(folder).as_posix(), path.read_bytes())
            jar.writestr(logo.name, logo.read_bytes())
            for language, path in catalogs.items():
                jar.writestr(f"assets/{MOD}/lang/{language}.json", path.read_bytes())
        staging.replace(output)
    print(f"Built {output} ({len(english)} translation keys)")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--openpartiesandclaims", type=Path, required=True)
    parser.add_argument("--libraries", type=Path, required=True)
    parser.add_argument("--java-home", type=Path, required=True)
    parser.add_argument("--forge", default="47.4.10")
    build(parser.parse_args())

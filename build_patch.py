"""Build a VMCT-I18n patch for the audited Custom NPCs 1.20.1 Forge release."""

import argparse
from hashlib import sha256
import json
import os
from pathlib import Path
import subprocess
import tempfile
from zipfile import ZIP_DEFLATED, ZipFile

HERE = Path(__file__).resolve().parent
PATCH_ID = "vmct_i18n_customnpcs"


def build(args):
    compatibility = (HERE / "compatibility.json").read_bytes()
    definition = json.loads(compatibility)
    [supported] = definition["compatibility"]
    target = args.customnpcs.resolve()
    if sha256(target.read_bytes()).hexdigest() != supported["targetSha256"]:
        raise ValueError("Expected the audited Custom NPCs GBPort 1.20.1.20260711 JAR.")

    main = HERE / "src/main"
    resources = main / "resources"
    language = resources / "assets/customnpcs/lang"
    english = json.loads((language / "en_us.json").read_text(encoding="utf-8"))
    chinese = json.loads((language / "zh_cn.json").read_text(encoding="utf-8"))
    if (
        not english
        or english.keys() != chinese.keys()
        or any(name != original for name, original in english.items())
        or any(not isinstance(text, str) or not text.strip() for text in chinese.values())
    ):
        raise ValueError("Each faction name must be an English lookup key with a Chinese translation.")

    libraries = args.libraries.resolve()
    minecraft = "1.20.1-20230612.114412"
    classpath = [
        libraries / f"net/minecraft/client/{minecraft}/client-{minecraft}-srg.jar",
        libraries / "org/spongepowered/mixin/0.8.5/mixin-0.8.5.jar",
        libraries / "com/mojang/brigadier/1.1.8/brigadier-1.1.8.jar",
    ]
    javac = args.java_home.resolve() / "bin" / ("javac.exe" if os.name == "nt" else "javac")
    for path in [javac, *classpath]:
        if not path.is_file():
            raise FileNotFoundError(path)

    version = (HERE / "VERSION").read_text(encoding="ascii").strip()
    out = Path("build/vmct-i18n").resolve()
    out.mkdir(parents=True, exist_ok=True)
    target_id = definition["target"]
    package = out / f"vmct-i18n-{target_id}-{version}.zip"
    with tempfile.TemporaryDirectory(dir=out) as temp:
        work = Path(temp)
        classes = work / "classes"
        subprocess.run(
            [javac, "--release", "17", "-proc:none", "-encoding", "UTF-8",
             "-cp", os.pathsep.join(map(str, classpath)), "-d", classes,
             *sorted((main / "java").rglob("*.java"))],
            check=True,
        )
        staging = work / package.name
        with ZipFile(staging, "w", compression=ZIP_DEFLATED) as archive:
            archive.writestr("compatibility.json", compatibility)
            archive.writestr(f"licenses/{target_id}.txt", (HERE / "LICENSE").read_bytes())
            archive.writestr("patch.properties",
                             f"format=1\ntarget={target_id}\nid={PATCH_ID}\npatchVersion={version}\n"
                             f"author={definition['author']}\nmixins={PATCH_ID}.mixins.json\n")
            for folder in (classes, resources):
                for path in sorted(folder.rglob("*")):
                    if path.is_file():
                        archive.writestr(path.relative_to(folder).as_posix(), path.read_bytes())
        staging.replace(package)
    print(f"Built {package}")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--customnpcs", type=Path, required=True)
    parser.add_argument("--libraries", type=Path, required=True)
    parser.add_argument("--java-home", type=Path, required=True)
    build(parser.parse_args())

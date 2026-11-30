"""Stage and validate the patch artifact and its version compatibility declaration."""
import argparse
from hashlib import sha256
import json
from pathlib import Path
import re
import shutil
import tomllib
from zipfile import ZipFile

if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("manifest", type=Path)
    parser.add_argument("jar", type=Path)
    parser.add_argument("output", type=Path)
    parser.add_argument("commit")
    args = parser.parse_args()
    definition = json.loads(args.manifest.read_text(encoding="utf-8"))
    target = definition["target"]
    if not re.fullmatch(r"[a-z][a-z0-9_]+", target) or not re.fullmatch(r"[0-9a-f]{40}", args.commit):
        raise ValueError("Invalid patch release identity.")
    with ZipFile(args.jar) as jar:
        if jar.testzip() is not None:
            raise ValueError("Invalid patch JAR.")
        if json.loads(jar.read("META-INF/vmct-i18n-compatibility.json")) != definition:
            raise ValueError("The JAR declares different compatibility.")
        metadata = tomllib.loads(jar.read("META-INF/mods.toml").decode())
        mod, = metadata["mods"]
        patch_id = mod["modId"]
        if patch_id != definition["patchId"]:
            raise ValueError("Patch ID differs from the JAR.")
        dependencies = [item for item in metadata["dependencies"][patch_id] if item["modId"] == target]
        if not dependencies:
            raise ValueError("JAR is missing its target dependency declaration.")
        jar_versions = {value for dep in dependencies for value in re.findall(r"\[([^,\[\]]+)\]", dep["versionRange"])}
        if jar_versions != {item["targetVersion"] for item in definition["compatibility"]}:
            raise ValueError("Target version declarations differ between compatibility list and JAR.")
    digest = sha256(args.jar.read_bytes()).hexdigest()
    tag = f"{target}-{args.commit}"
    patch_version = mod["version"]
    if not re.fullmatch(r"[A-Za-z0-9][A-Za-z0-9_.+-]{0,127}", patch_version):
        raise ValueError("Invalid patch version.")
    asset = f"vmct-i18n-{target}-{patch_version}-{digest[:12]}.jar"
    rows = [
        dict(item, target=target, id=patch_id, patchVersion=patch_version, tag=tag,
             sha256=digest, bytes=args.jar.stat().st_size)
        for item in definition["compatibility"]
    ]
    args.output.mkdir(parents=True, exist_ok=True)
    shutil.copy2(args.jar, args.output / asset)
    (args.output / f"{target}.json").write_text(json.dumps(rows, indent=2) + "\n", encoding="utf-8")

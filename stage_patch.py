"""Stage and validate the patch artifact and its version compatibility declaration."""
import argparse
from hashlib import sha256
import json
from pathlib import Path
import re
import shutil
from zipfile import ZipFile

if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("manifest", type=Path)
    parser.add_argument("package", type=Path)
    parser.add_argument("output", type=Path)
    parser.add_argument("commit")
    args = parser.parse_args()
    definition = json.loads(args.manifest.read_text(encoding="utf-8"))
    target = definition["target"]
    if not re.fullmatch(r"[a-z][a-z0-9_]+", target) or not re.fullmatch(r"[0-9a-f]{40}", args.commit):
        raise ValueError("Invalid patch release identity.")
    with ZipFile(args.package) as package:
        entries = package.namelist()
        if len(set(entries)) != len(entries) or package.testzip() is not None:
            raise ValueError("Invalid patch ZIP.")
        if any(name.startswith("META-INF/") or name in {"LICENSE", "pack.mcmeta", "vmct-i18n-logo.png"}
               for name in entries):
            raise ValueError("A VMCT ZIP cannot contain Forge metadata.")
        if json.loads(package.read("compatibility.json")) != definition:
            raise ValueError("The ZIP declares different compatibility.")
        if package.read(f"licenses/{target}.txt") != args.manifest.with_name("LICENSE").read_bytes():
            raise ValueError("The ZIP is missing the source repository's license text.")
        fields = package.read("patch.properties").decode("utf-8").splitlines()
        descriptor = dict(line.split("=", 1) for line in fields)
        patch_id = definition["patchId"]
        if (len(fields) != len(descriptor) or descriptor.get("format") != "1"
                or descriptor.get("target") != target or descriptor.get("id") != patch_id):
            raise ValueError("Patch descriptor differs from the compatibility list.")
        author = definition.get("author")
        if (not isinstance(author, str) or not author.isprintable() or not author or author != author.strip()
                or descriptor.get("author") != author.replace("\\", "\\\\")):
            raise ValueError("The ZIP must declare the same nonempty, single-line author as compatibility.json.")
        mixins = descriptor.get("mixins", "")
        if mixins and any(not name.endswith(".json") or name not in entries for name in mixins.split(",")):
            raise ValueError("The ZIP is missing a declared Mixin configuration.")
    digest = sha256(args.package.read_bytes()).hexdigest()
    tag = f"{target}-{args.commit}"
    patch_version = descriptor["patchVersion"]
    if not re.fullmatch(r"[A-Za-z0-9][A-Za-z0-9_.+-]{0,127}", patch_version):
        raise ValueError("Invalid patch version.")
    asset = f"vmct-i18n-{target}-{patch_version}-{digest[:12]}.zip"
    rows = [
        dict(item, target=target, id=patch_id, patchVersion=patch_version, tag=tag,
             packageFormat=1, sha256=digest, bytes=args.package.stat().st_size)
        for item in definition["compatibility"]
    ]
    args.output.mkdir(parents=True, exist_ok=True)
    shutil.copy2(args.package, args.output / asset)
    (args.output / f"{target}.json").write_text(json.dumps(rows, indent=2) + "\n", encoding="utf-8")

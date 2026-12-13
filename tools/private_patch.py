"""Export a locally checked patch without publishing the private upstream input."""
import argparse
import json
from pathlib import Path
import shutil
import subprocess
import sys
import tempfile

from build import digest, unpack
from pipeline import fingerprint
from registry import ROOT, registry


def verify(key, stamp, package, record):
    if record != {"sourceHash": stamp, "sha256": digest(package)}:
        raise ValueError(f"Stale or corrupt local build for {key}")
    for name in unpack(package):
        if name.endswith(".class") and not name.startswith("top/vmct/"):
            raise ValueError(f"Unexpected upstream class: {name}")
        if name.endswith((".jar", ".zip")):
            raise ValueError(f"Unexpected nested archive: {name}")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("mode", choices=["export", "stage"])
    parser.add_argument("key")
    parser.add_argument("--libraries", type=Path, default=Path(".forge/libraries"))
    args = parser.parse_args()
    key = args.key
    definition, cfg = registry()[key]
    if definition["type"] != "runtime" or not any(t["source"].startswith("oss://") for t in cfg["targets"]):
        raise ValueError("Expected a runtime implementation requiring a private JAR")
    folder = ROOT/"verified"/key
    stamp = fingerprint(key)
    package = folder/"patch.zip"
    record = folder/"verification.json"
    with tempfile.TemporaryDirectory() as tmp:
        work = Path(tmp)
        if args.mode == "export":
            # Always rebuild against all audited inputs. Never bless an existing dist/ file.
            subprocess.run([sys.executable, ROOT/"tools/build.py", key, "--libraries", args.libraries,
                            "--output", work], check=True)
            [built] = (work/key).glob("*.zip")
            meta = dict(sourceHash=stamp, sha256=digest(built))
            verify(key, stamp, built, meta)
            folder.mkdir(parents=True, exist_ok=True)
            shutil.copyfile(built, package)
            record.write_text(json.dumps(meta, indent=2)+"\n")
        else:
            verify(key, stamp, package, json.loads(record.read_text()))
            original = work/"compatibility.json"
            original.write_text(json.dumps(definition))
            shutil.copy(ROOT/"LICENSE", work)
            commit = subprocess.check_output(["git","rev-parse","HEAD"],text=True).strip()
            subprocess.run([sys.executable, ROOT/"tools/stage_patch.py", original, package,
                            ROOT/"dist"/key, commit], check=True)


if __name__ == "__main__":
    main()

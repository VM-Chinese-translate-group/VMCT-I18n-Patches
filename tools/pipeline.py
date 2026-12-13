"""Plan by source digest and combine checked outputs into one update per mod."""
import argparse
from hashlib import sha256
import json
import tempfile
from pathlib import Path
import shutil
import subprocess
from registry import ROOT, registry, read, check
from build import digest


def fingerprint(key, root=ROOT):
    impl = root/"patches"/key
    inputs = [root/"tools", root/"LICENSE", root/".github/workflows/build.yml",
              impl.parents[1]/"patch.json", impl.parents[1]/"shared", impl.parent/"shared", impl]
    h = sha256()
    for item in inputs:
        for p in sorted(item.rglob("*") if item.is_dir() else [item]):
            if not p.is_file() or "__pycache__" in p.parts or p.suffix == ".md":
                continue
            h.update(p.relative_to(root).as_posix().encode()+b"\0")
            h.update(sha256(p.read_bytes()).digest())
    return h.hexdigest()


def existing(folder):
    return {p.stem: read(p) for p in sorted(folder.glob("*.json"))}


def plan(items, old, full=False):
    jobs = []
    for key, (meta, cfg) in items.items():
        rows = [r for r in old.get(meta["target"], []) if r.get("implementation") == key]
        stamp = fingerprint(key)
        if not full and len(rows) == len(meta["compatibility"]) and all(r.get("sourceHash") == stamp for r in rows):
            continue
        private = any(t.get("source","").startswith("oss://") for t in cfg["targets"])
        record = ROOT/"verified"/key/"verification.json"
        verified = private and record.is_file() and read(record).get("sourceHash") == stamp
        jobs.append(dict(key=key, artifact=key.replace("/", "--"), early=meta["type"]=="early",
                         oss=private and not verified, verified=verified))
    return jobs


def assemble(items, old, artifacts, release, commit):
    """Retain untouched implementations, remove retired rows, and fail on missing builds."""
    check(commit, "[a-f0-9]{40}")
    result = {}
    for key, (meta, cfg) in items.items():
        target = meta["target"]
        stamp = fingerprint(key)
        folder = artifacts/key.replace("/", "--")
        if folder.is_dir():
            rows = read(folder/(target+".json"))
            if len(rows) != len(meta["compatibility"]) or len({r["sha256"] for r in rows}) != 1:
                raise ValueError(f"Expected a single ZIP covering all targets for {key}")
            for row, spec in zip(rows, meta["compatibility"]):
                expected = dict(spec, target=target, id=meta["patchId"], patchVersion=cfg["patchVersion"],
                                tag=f"{target}-{commit}", packageFormat=1)
                if any(row.get(k) != v for k,v in expected.items()):
                    raise ValueError(f"Unexpected metadata for {key}")
                check(row["sha256"], "[a-f0-9]{64}")
                name = f"vmct-i18n-{target}-{cfg['patchVersion']}-{row['sha256'][:12]}.zip"
                z = folder/name
                if digest(z) != row["sha256"] or not 0 < z.stat().st_size == row["bytes"] <= 16*1024*1024:
                    raise ValueError(f"Invalid artifact {z}")
                row.update(sourceHash=stamp, implementation=key, distribution=meta["type"])
            dest = release/target
            dest.mkdir(parents=True, exist_ok=True)
            for path in [z, *folder.glob("*-installer.jar")]:
                if (dest/path.name).exists() and digest(dest/path.name)!=digest(path):
                    raise ValueError(f"Asset collision: {path.name}")
                shutil.copy(path, dest)
        else:
            rows = [r for r in old.get(target, []) if r.get("implementation")==key and r.get("sourceHash")==stamp]
            if len(rows) != len(meta["compatibility"]):
                raise ValueError(f"Missing build: {key}")
        result.setdefault(target, []).extend(rows)
    # Only retire targets previously managed by this pipeline.
    for target, rows in old.items():
        if target not in result and rows and all(r.get("implementation") for r in rows):
            result[target] = []
    return result


def release_assets(folder, commit):
    for group in sorted(folder.iterdir()):
        tag = f"{group.name}-{commit}"
        files = sorted(group.iterdir())
        if subprocess.run(["gh","release","view",tag], stdout=subprocess.DEVNULL).returncode:
            subprocess.run(["gh","release","create",tag,"--target",commit,"--latest=false",
                            "--title",f"{group.name} localization patches", *files],check=True)
        else:
            # A retried job must not overwrite an existing tag with different bytes.
            with tempfile.TemporaryDirectory() as dest:
                subprocess.run(["gh","release","download",tag,"--dir",dest],check=True)
                for f in files:
                    if digest(f) != digest(Path(dest)/f.name):
                        raise ValueError(f"Published asset mismatch: {f.name}")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("command",choices=["plan","publish","stage"])
    parser.add_argument("--metadata",type=Path,default=Path("metadata/mods"))
    parser.add_argument("--artifacts",type=Path,default=Path("artifacts"))
    parser.add_argument("--full",action="store_true")
    args = parser.parse_args()
    items = registry()
    old = existing(args.metadata)
    if args.command == "plan":
        print(json.dumps(plan(items,old,args.full), separators=(",",":")))
    else:
        commit = subprocess.check_output(["git","rev-parse","HEAD"],text=True).strip()
        base = Path("build/releases")
        base.mkdir(parents=True, exist_ok=True)
        release = Path(tempfile.mkdtemp(prefix=commit+"-", dir=base))
        print(f"Staging releases in {release}")
        rows = assemble(items,old,args.artifacts,release,commit)
        if args.command == "publish":
            release_assets(release,commit)
        dest = args.metadata if args.command=="publish" else release/"metadata"
        dest.mkdir(parents=True,exist_ok=True)
        for target, data in rows.items():
            path = dest/(target+".json")
            if data:
                path.write_text(json.dumps(data,indent=2)+"\n")
            else:
                path.unlink(missing_ok=True)

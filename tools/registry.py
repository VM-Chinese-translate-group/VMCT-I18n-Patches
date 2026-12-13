"""Validate implementation boundaries and expand them into catalog format 2."""
import json
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
TOKEN = r"[A-Za-z0-9][A-Za-z0-9_.+-]{0,127}"
ID = r"[a-z][a-z0-9_]{1,63}"


def read(path):
    def unique(pairs):
        obj = dict(pairs)
        if len(obj) != len(pairs):
            raise ValueError(f"Duplicate key in {path}")
        return obj
    return json.loads(path.read_text(encoding="utf-8"), object_pairs_hook=unique)


def check(value, pattern=TOKEN):
    if not isinstance(value, str) or not re.fullmatch(pattern, value):
        raise ValueError(f"Invalid field: {value!r}")
    return value


def expand(meta, config):
    versions = config["loaderVersions"]
    targets = config["targets"]
    if not all(isinstance(x, list) and x for x in [versions, targets]):
        raise ValueError("Missing targets or loader versions")
    side = check(config["side"], "CLIENT|SERVER|BOTH")
    check(config["patchVersion"])
    rows = []
    for t in targets:
        check(t["sha256"], "[a-f0-9]{64}")
        if meta["type"] == "early":
            check(config["rendererSha256"], "[a-f0-9]{64}")
            if side != "CLIENT" or meta["target"] != "super_early" or len(targets) != 1:
                raise ValueError("Early renderer requires one audited Super Early client input per implementation")
        else:
            check(t["source"], r"(?:https://|oss://vmct-i18n-build-inputs/)[^\s]+")
        for v in versions:
            rows.append(dict(targetVersion=check(t["version"]), targetSha256=t["sha256"],
                             minecraft=check(config["minecraft"]), loader=check(config["loader"]),
                             forge=check(v), side=side))
    definition = dict(meta, compatibility=rows)
    if "contentPacks" in config:
        definition["contentPacks"] = config["contentPacks"]
    return definition


def combinations(target, row):
    sides = ["CLIENT", "SERVER"] if row["side"] == "BOTH" else [row["side"]]
    return [(target, row["targetVersion"], row["minecraft"], row["loader"], row["forge"], s, row["targetSha256"])
            for s in sides]


def registry(root=ROOT):
    result, seen, ids = {}, {}, set()
    for path in sorted((root/"patches").glob("*/patch.json")):
        meta = read(path)
        target = check(meta["target"], ID)
        pid = check(meta["patchId"], ID)
        if target != path.parent.name or pid in ids or pid == target:
            raise ValueError(f"Invalid patch identity: {path}")
        ids.add(pid)
        check(meta["type"], "runtime|early|resource")
        check(meta.get("languageNamespace", pid), ID)
        if not meta["author"].strip() or not meta["author"].isprintable():
            raise ValueError(f"Invalid author in {path}")
        manifests = sorted(path.parent.glob("*/*/compatibility.json"))
        if not manifests:
            raise ValueError(f"No implementations for {target}")
        for manifest in manifests:
            impl = manifest.parent
            key = impl.relative_to(root/"patches").as_posix()
            cfg = read(manifest)
            check(impl.name)
            if impl.parent.name != f'{cfg["loader"]}-{cfg["minecraft"]}':
                raise ValueError(f"Platform mismatch: {key}")
            definition = expand(meta, cfg)
            for row in definition["compatibility"]:
                for combo in combinations(target, row):
                    if combo in seen:
                        raise ValueError(f"Overlap {combo}: {seen[combo]} and {key}")
                    seen[combo] = key
            result[key] = (definition, cfg)
    if not result or sum(len(d["compatibility"]) for d, _ in result.values()) > 256:
        raise ValueError("Invalid catalog size")
    for manifest in (root/"patches").glob("*/*/*/compatibility.json"):
        if manifest.parent.relative_to(root/"patches").as_posix() not in result:
            raise ValueError(f"Orphan implementation {manifest}")
    return result


def languages(impl):
    merged = {}
    for folder in (impl.parents[1]/"shared/lang", impl.parent/"shared/lang", impl/"lang"):
        for src in sorted(folder.glob("*.json")):
            data = read(src)
            if not isinstance(data, dict) or not all(isinstance(v, str) for v in data.values()):
                raise ValueError(f"Expected string translations in {src}")
            merged.setdefault(src.name, {}).update(data)
    return merged

"""Build every declared input in isolation and publish only equivalent outputs."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import shutil
import subprocess
import sys
import tempfile
from zipfile import ZipFile, ZipInfo, ZIP_DEFLATED

from registry import ROOT, registry, languages, check


def digest(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


def unpack(path):
    with ZipFile(path) as z:
        if len(set(z.namelist())) != len(z.namelist()) or z.testzip():
            raise ValueError(f"Corrupt or duplicated ZIP entries: {path}")
        return {n: z.read(n) for n in z.namelist()}


def normalize(entries, dest):
    with ZipFile(dest, "w", ZIP_DEFLATED) as z:
        # EarlyInstaller consumes the renderer checksum as the first entry.
        for name in sorted(entries, key=lambda n: (n != "renderer.sha256", n)):
            z.writestr(ZipInfo(name), entries[name], compress_type=ZIP_DEFLATED)


def fetch(t, inputs, online):
    file = inputs / (t["sha256"] + ".jar")
    if not file.is_file() and online:
        inputs.mkdir(parents=True, exist_ok=True)
        with tempfile.TemporaryDirectory(dir=inputs) as work:
            tmp = Path(work)/"target.jar"
            if t["source"].startswith("oss://"):
                subprocess.run(["aliyun", "oss", "cp", t["source"], tmp, "--region", "cn-beijing",
                                "--endpoint", "oss-cn-beijing.aliyuncs.com"], check=True)
            else:
                subprocess.run(["curl", "--proto", "=https", "-fsSL", "--retry", "3", t["source"], "-o", tmp], check=True)
            if digest(tmp) != t["sha256"]:
                raise ValueError(f"Incorrect target digest: {t['version']}")
            tmp.replace(file)
    if digest(file) != t["sha256"]:
        raise ValueError(f"Wrong target JAR: {file}")
    return file.resolve()


def prepare(impl, work, definition, cfg):
    # Materialize the common platform sources before copying variant-only mixins.
    base = impl.parent/"shared/base"
    ignore = shutil.ignore_patterns("__pycache__")
    if base.is_dir():
        shutil.copytree(base, work, ignore=ignore)
    shutil.copytree(impl, work, dirs_exist_ok=True, ignore=ignore)
    shutil.copy(ROOT/"LICENSE", work)
    (work/"VERSION").write_text(cfg["patchVersion"])
    (work/"compatibility.json").write_text(json.dumps(definition, ensure_ascii=False, indent=2)+"\n", encoding="utf8")
    namespace = definition.get("languageNamespace", definition["patchId"])
    lang = work/"src/main/resources/assets"/namespace/"lang"
    for name, data in languages(impl).items():
        lang.mkdir(parents=True, exist_ok=True)
        (lang/name).write_text(json.dumps(data, ensure_ascii=False, indent=2)+"\n", encoding="utf8")
    if definition["type"] == "early":
        shutil.copy(impl.parents[1]/"shared/lang/zh_cn.properties", work)
        if digest(work/"input/StartupScreenRenderer.class") != cfg["rendererSha256"]:
            raise ValueError("Unexpected renderer input")


def compile_one(work, definition, cfg, t, loader, args):
    target = definition["target"]
    if definition["type"] == "resource":
        with ZipFile(fetch(t, args.inputs, args.fetch)) as upstream:
            if upstream.testzip():
                raise ValueError("Broken resource target")
        resources = work/"src/main/resources"
        data = {p.relative_to(resources).as_posix(): p.read_bytes() for p in resources.rglob("*") if p.is_file()}
        if not data or any(not name.startswith("assets/") or name.endswith(".class") for name in data):
            raise ValueError("Resource packages only accept assets")
        author = definition["author"].replace("\\", "\\\\")
        data["patch.properties"] = (f"format=1\ntarget={target}\nid={definition['patchId']}\n"
                                    f"patchVersion={cfg['patchVersion']}\nauthor={author}\n").encode()
        data["compatibility.json"] = (work/"compatibility.json").read_bytes()
        data[f"licenses/{target}.txt"] = (work/"LICENSE").read_bytes()
        return data
    cmd = [sys.executable, "build_patch.py", "--libraries", args.libraries.resolve(),
           "--java-home", args.java_home.resolve()]
    if definition["type"] != "early":
        cmd += ["--"+target, fetch(t, args.inputs, args.fetch)]
        if target == "mts":
            for pack in args.content_pack:
                cmd += ["--content-pack", pack.resolve()]
            cmd += ["--target-version", t["version"]]
        if target != "customnpcs":
            cmd += ["--forge", loader]
    subprocess.run(cmd, cwd=work, check=True)
    [archive] = list(work.glob("build/vmct-i18n/*.zip" if definition["type"] != "early" else "dist/*.zip"))
    return unpack(archive)


def build(key, definition, cfg, args):
    impl = ROOT/"patches"/key
    out = args.output/key
    out.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory() as tmp:
        base = Path(tmp)
        reference = None
        for i, t in enumerate(cfg["targets"]):
            for j, loader in enumerate(cfg["loaderVersions"]):
                work = base/f"v{i}-{j}"
                prepare(impl, work, definition, cfg)
                data = compile_one(work, definition, cfg, t, loader, args)
                if reference is not None and data != reference:
                    raise ValueError(f"{key}: outputs differ for {t['version']} / {loader}; split implementations")
                reference = data
        archive = base/"checked.zip"
        normalize(reference, archive)
        target = definition["target"]
        stage = base/"stage"
        stage.mkdir()
        if definition["type"] == "early":
            sha = digest(archive)
            name = f"vmct-i18n-{target}-{cfg['patchVersion']}-{sha[:12]}"
            shutil.copy(archive, stage/(name+".zip"))
            [installer] = (work/"dist").glob("*installer.jar")
            content = unpack(installer)
            content["super-early.zip"] = archive.read_bytes()
            normalize(content, stage/(name+"-installer.jar"))
            subprocess.run([args.java_home / "bin" / ("java.exe" if os.name == "nt" else "java"), "-jar", stage/(name+"-installer.jar"),
                            work/"build/fixture.jar", base/"verified.jar"], check=True)
            rows = [dict(row, target=target, id=definition["patchId"], patchVersion=cfg["patchVersion"],
                         tag=target+"-"+args.commit, packageFormat=1, sha256=sha, bytes=archive.stat().st_size,
                         rendererSha256=cfg["rendererSha256"], distribution="early") for row in definition["compatibility"]]
            (stage/(target+".json")).write_text(json.dumps(rows, indent=2)+"\n")
        else:
            subprocess.run([sys.executable, ROOT/"tools/stage_patch.py", work/"compatibility.json",
                            archive, stage, args.commit], check=True)
        for old in out.iterdir():
            if old.is_file() and old.suffix in (".zip", ".json", ".jar"):
                old.unlink()
        shutil.copytree(stage, out, dirs_exist_ok=True)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("keys", nargs="*")
    parser.add_argument("--libraries", type=Path, default=Path(".forge/libraries"))
    parser.add_argument("--java-home", type=Path, default=Path(os.getenv("JAVA_HOME", "/usr")))
    parser.add_argument("--content-pack", type=Path, action="append", default=[])
    parser.add_argument("--inputs", type=Path, default=Path(".input"))
    parser.add_argument("--output", type=Path, default=Path("dist"))
    parser.add_argument("--fetch", action="store_true")
    parser.add_argument("--commit", default=subprocess.check_output(["git","rev-parse","HEAD"], text=True).strip())
    args = parser.parse_args()
    args.java_home = args.java_home.resolve()
    args.output = args.output.resolve()
    args.inputs = args.inputs.resolve()
    check(args.commit, "[0-9a-f]{40}")
    items = registry()
    for key in args.keys or items:
        build(key, *items[key], args)

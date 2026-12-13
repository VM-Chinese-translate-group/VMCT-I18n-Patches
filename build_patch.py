import argparse
from pathlib import Path
import shutil
import subprocess
import sys
from zipfile import ZipFile

parser = argparse.ArgumentParser()
parser.add_argument("--java-home", type=Path, required=True)
parser.add_argument("--libraries", type=Path, required=True)
parser.add_argument("--entry", type=Path, required=True)
args = parser.parse_args()
args.font = Path("/usr/share/fonts/opentype/noto/NotoSansCJK-Regular.ttc")
work = Path("build")
work.mkdir(exist_ok=True)
dist = Path("dist")
dist.mkdir(exist_ok=True)
source = work / "source"
shutil.copytree(args.entry / "patches/super_early", source / "patches/super_early", dirs_exist_ok=True)
shutil.copytree(args.entry / "src/main/java", source / "src/main/java", dirs_exist_ok=True)
shutil.copy("zh_cn.properties", source / "patches/super_early")
sys.path.insert(0, str(source.resolve()))
from patches.super_early import build_patch

args.super_early = work / "fixture.jar"
with ZipFile(args.super_early, "w") as jar:
    jar.write("input/StartupScreenRenderer.class", build_patch.RENDERER)
    jar.writestr("fixture.txt", "unchanged")
patch = build_patch.build(args, work)
with ZipFile(patch, "a") as jar:
    jar.write("NOTICE")
name = "vmct-i18n-super_early-1.0.1"
# Keep the renderer outside the runtime mod. Only EarlyInstaller consumes this archive.
import hashlib, json
config = json.loads(Path("compatibility.json").read_text())
digest = hashlib.sha256(patch.read_bytes()).hexdigest()
commit = subprocess.check_output(["git", "rev-parse", "HEAD"], text=True).strip()
row = dict(config["compatibility"][0], target=config["target"], id=config["patchId"],
           patchVersion="1.0.1", tag="super_early-" + commit, packageFormat=1,
           sha256=digest, bytes=patch.stat().st_size, distribution="early")
(dist / "super_early.json").write_text(json.dumps([row], indent=2) + "\n")
shutil.copy(patch, dist / (name + "-" + digest[:12] + ".zip"))
java = args.java_home / "bin"
installer = dist / (name + "-installer.jar")
subprocess.run([java / "javac", "--release", "17", "-d", work,
                source / "src/main/java/top/vmct/i18n/EarlyInstaller.java"], check=True)
subprocess.run([java / "jar", "--create", "--file", installer, "--main-class",
                "top.vmct.i18n.EarlyInstaller", "-C", work, "top", "-C", work,
                patch.name, "LICENSE", "NOTICE"], check=True)
output = work / "patched.jar"
output.unlink(missing_ok=True)
cmd = [java / "java", "-jar", installer]
subprocess.run([*cmd, args.super_early, output], check=True)
with ZipFile(output) as jar, ZipFile(patch) as data:
    assert jar.read(build_patch.RENDERER) == data.read(build_patch.RENDERER)
    assert jar.read("fixture.txt") == b"unchanged"
    assert jar.read(build_patch.PKG+"zh_cn.properties") == Path("zh_cn.properties").read_bytes()
retry = subprocess.run([*cmd, output, work / "duplicate.jar"], capture_output=True)
assert retry.returncode and b"already patched" in retry.stderr

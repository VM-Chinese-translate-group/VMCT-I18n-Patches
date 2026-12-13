import argparse
from pathlib import Path
import shutil
import subprocess
import renderer
from zipfile import ZipFile

parser = argparse.ArgumentParser()
parser.add_argument("--java-home", type=Path, required=True)
parser.add_argument("--libraries", type=Path, required=True)
args = parser.parse_args()
args.font = Path("/usr/share/fonts/opentype/noto/NotoSansCJK-Regular.ttc")
work = Path("build")
work.mkdir(exist_ok=True)
dist = Path("dist")
dist.mkdir(exist_ok=True)
args.super_early = work / "fixture.jar"
with ZipFile(args.super_early, "w") as jar:
    jar.write("input/StartupScreenRenderer.class", renderer.RENDERER)
    jar.writestr("fixture.txt", "unchanged")
patch = renderer.build(args, work)
with ZipFile(patch, "a") as jar:
    jar.write("NOTICE")
name = "vmct-i18n-super_early-" + Path("VERSION").read_text().strip()
shutil.copy(patch, dist / (name + ".zip"))
java = args.java_home / "bin"
installer = dist / (name + "-installer.jar")
subprocess.run([java / "javac", "--release", "17", "-d", work,
                Path("src/main/java/top/vmct/i18n/EarlyInstaller.java")], check=True)
subprocess.run([java / "jar", "--create", "--file", installer, "--main-class",
                "top.vmct.i18n.EarlyInstaller", "-C", work, "top", "-C", work,
                patch.name, "LICENSE", "NOTICE"], check=True)
output = work / "patched.jar"
output.unlink(missing_ok=True)
cmd = [java / "java", "-jar", installer]
subprocess.run([*cmd, args.super_early, output], check=True)
with ZipFile(output) as jar, ZipFile(patch) as data:
    assert jar.read(renderer.RENDERER) == data.read(renderer.RENDERER)
    assert jar.read("fixture.txt") == b"unchanged"
    assert jar.read(renderer.PKG+"zh_cn.properties") == Path("zh_cn.properties").read_bytes()
retry = subprocess.run([*cmd, output, work / "duplicate.jar"], capture_output=True)
assert retry.returncode and b"already patched" in retry.stderr

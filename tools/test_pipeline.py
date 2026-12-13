import json
from pathlib import Path
import tempfile
import unittest
from types import SimpleNamespace
from unittest.mock import patch
from zipfile import ZipFile
import build
import pipeline
import registry

SHA = "1"*40


class CompatibilityTest(unittest.TestCase):
    def setUp(self):
        tmp = tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        self.root = Path(tmp.name)
        self.key = "sample/forge-1.20.1/2.x"
        self.impl = self.root/"patches"/self.key
        self.impl.mkdir(parents=True)
        self.meta = {"target":"sample", "patchId":"vmct_sample", "type":"resource", "author":"VM汉化组"}
        self.config = dict(loader="forge", minecraft="1.20.1", loaderVersions=["47.4.10"],
                           side="BOTH", patchVersion="1.0.0", targets=[])
        self.args = SimpleNamespace(inputs=self.root, output=self.root/"out", commit=SHA, fetch=False)
        for v in ["2.0", "2.1"]:
            jar = self.root/"fixture.jar"
            with ZipFile(jar,"w") as z:
                z.writestr("version.txt",v)
            sha = build.digest(jar)
            jar.rename(self.root/(sha+".jar"))
            self.config["targets"].append(dict(version=v,sha256=sha,source="https://example.org/test.jar"))
        self.write("patches/sample/patch.json",self.meta)
        self.write("patches/"+self.key+"/compatibility.json",self.config)
        self.write("patches/sample/shared/lang/zh_cn.json", {"a":"共享","b":"默认"})
        self.write("patches/sample/forge-1.20.1/shared/lang/zh_cn.json", {"b":"平台","c":"平台"})
        self.write("patches/"+self.key+"/lang/zh_cn.json", {"b":"实现"})
        for f in ["LICENSE","tools/stage_patch.py"]:
            p=self.root/f
            p.parent.mkdir(exist_ok=True)
            p.write_bytes((registry.ROOT/f).read_bytes())
        self.items=registry.registry(self.root)

    def write(self, name, value):
        p=self.root/name
        p.parent.mkdir(parents=True,exist_ok=True)
        p.write_text(json.dumps(value))

    def build(self):
        with patch.object(build,"ROOT",self.root):
            build.build(self.key,*self.items[self.key],self.args)
        return self.args.output/self.key

    def test_two_jars_one_zip_then_incremental(self):
        folder=self.build()
        [z]=folder.glob("*.zip")
        with ZipFile(z) as package:
            self.assertEqual(json.loads(package.read("assets/vmct_sample/lang/zh_cn.json")),
                             {"a":"共享","b":"实现","c":"平台"})
        jobs=pipeline.plan(self.items,{})
        self.assertEqual(len(jobs),1)
        folder.rename(self.root/jobs[0]["artifact"])
        rows=pipeline.assemble(self.items,{},self.root,self.root/"release",SHA)
        self.assertEqual([r["targetVersion"] for r in rows["sample"]],["2.0","2.1"])
        self.assertEqual({r["sha256"] for r in rows["sample"]},{build.digest(self.root/jobs[0]["artifact"]/z.name)})
        self.assertEqual(pipeline.plan(self.items,rows),[])
        self.assertEqual(pipeline.assemble(self.items,rows,self.root/"absent",self.root/"empty",SHA),rows)

    def test_loader_versions_and_disjoint_sides(self):
        cfg = dict(self.config, loaderVersions=["47.4.10","47.4.11"])
        self.write("patches/"+self.key+"/compatibility.json",dict(cfg,side="CLIENT"))
        self.write("patches/sample/forge-1.20.1/server/compatibility.json",dict(cfg,side="SERVER"))
        items = registry.registry(self.root)
        self.assertEqual([len(d["compatibility"]) for d, _ in items.values()], [4,4])

    def test_same_version_different_digest(self):
        # The files report the same version but have different SHA-256 values.
        first, second = self.config["targets"]
        first["version"] = second["version"]
        self.write("patches/"+self.key+"/compatibility.json",dict(self.config, targets=[first]))
        self.write("patches/sample/forge-1.20.1/other/compatibility.json",
                   dict(self.config, targets=[second], patchVersion="1.0.1"))
        items = registry.registry(self.root)
        self.assertEqual(len(items), 2)
        self.write("patches/sample/forge-1.20.1/other/compatibility.json",dict(self.config, targets=[first]))
        with self.assertRaisesRegex(ValueError, "Overlap"):
            registry.registry(self.root)

    def test_overlap_client_and_both(self):
        other=dict(self.config,side="CLIENT")
        self.write("patches/sample/forge-1.20.1/other/compatibility.json",other)
        with self.assertRaisesRegex(ValueError,"Overlap"):
            registry.registry(self.root)

    def test_bad_second_input_is_not_published(self):
        (self.root/(self.config["targets"][1]["sha256"]+".jar")).write_bytes(b"bad")
        with self.assertRaisesRegex(ValueError,"Wrong target"):
            self.build()
        self.assertFalse(list(self.args.output.rglob("*.zip")))

    def test_different_outputs_must_split(self):
        with patch.object(build,"compile_one",side_effect=[{"x":b"a"},{"x":b"b"}]):
            with self.assertRaisesRegex(ValueError,"split implementations"):
                self.build()

    def test_change_scope(self):
        before=pipeline.fingerprint(self.key,self.root)
        self.write("patches/sample/forge-1.20.1/other/lang/zh_cn.json",{})
        self.assertEqual(before,pipeline.fingerprint(self.key,self.root))
        self.write("patches/sample/shared/lang/zh_cn.json",{"a":"汉化"})
        self.assertNotEqual(before,pipeline.fingerprint(self.key,self.root))

    def test_verified_export_rejects_drift(self):
        from private_patch import verify
        archive = next(self.build().glob("*.zip"))
        record = dict(sourceHash=SHA, sha256=build.digest(archive))
        verify(self.key, SHA, archive, record)
        with self.assertRaisesRegex(ValueError, "Stale"):
            verify(self.key, SHA+"x", archive, record)
        archive.write_bytes(b"changed")
        with self.assertRaisesRegex(ValueError, "corrupt"):
            verify(self.key, SHA, archive, record)

    def test_missing_implementation_and_retirement(self):
        with self.assertRaisesRegex(ValueError,"Missing build"):
            pipeline.assemble(self.items,{},self.root,self.root/"out",SHA)
        self.assertEqual(pipeline.assemble({},{"a":[{"implementation":"a/f/1"}],"unmanaged":[{}]},
                                          self.root,self.root/"out",SHA),{"a":[]})

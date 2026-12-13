# VMCT-I18n Patches

所有补丁在 main 维护。每个模组一个目录，每套需要单独编译的实现一个子目录。一个实现可以覆盖多个已验证的目标版本。新增版本先尝试复用实现，只有注入点、译文或编译产物确实不兼容时才拆分。

| 模组 | 当前目标版本 | 类型 | 运行端 |
| --- | --- | --- | --- |
| [Immersive Vehicles 原构建](patches/mts/forge-1.20.1/25.x/) | 25.0.0（bad08b8d…） | runtime | 双端 |
| [Immersive Vehicles CurseForge 10155457](patches/mts/forge-1.20.1/25.x-curseforge/) | 25.0.0（8205be49…） | runtime | 双端 |
| [Custom NPCs](patches/customnpcs/forge-1.20.1/20260711/) | 1.20.1.20260711 | runtime | 双端 |
| [The One Probe](patches/theoneprobe/forge-1.20.1/10.x/) | 1.20.1-10.0.5 | runtime | 客户端 |
| [Open Parties and Claims](patches/openpartiesandclaims/forge-1.20.1/0.33.x/) | 0.33.0 | runtime | 双端 |
| [Super Early](patches/super_early/forge-1.20.1/1.x/) | 1.1.0 | early | 客户端 |

## 新增兼容版本

1. 在 `patches/<模组 ID>/patch.json` 维护作者、补丁 ID、类型和可选的语言命名空间。
2. 在 `<加载器>-<Minecraft 版本>/<实现>/compatibility.json` 的 `targets` 追加精确版本号、SHA-256 和下载地址。参考 [MTS 清单](patches/mts/forge-1.20.1/25.x/compatibility.json)。同一实现的目标和 `loaderVersions` 取笛卡尔积。目录名只用于组织文件，入口不会用它做范围匹配。
3. 检查来源索引和注入点，运行构建。构建会对每个目标单独校验、编译并比较所有 ZIP 条目。只要一项失败，整套实现停止发布。若需拆分，复制实现目录并将不兼容版本移到新目录。相同目标、原包 SHA-256、游戏版本、加载器版本和运行端只能匹配一次。同一版本号的不同构建使用不同摘要，未知原包不加载。
4. 修改补丁内容时更新实现的 `patchVersion`。在 PR 中记录验证的版本、界面和运行端。

`shared/lang/*.json` 在模组内共享。平台的 `shared/lang` 依次覆盖同名键，实现目录的 `lang` 优先级最高。构建在临时目录合并，原始语言文件不变。

- `runtime` 通过实例入口加载 Mixin、类和资源。每个实现的 build_patch.py 负责上游专属检查。
- `resource` 只打包 assets 下的资源，可只提供语言文件，无需 Java 构建脚本。
- `early` 当前仅适用于 Super Early。渲染类样本和原包分别校验，单个实现绑定一个已审计原包。另一个版本需单独建目录。退出后更新，安装器和 ZIP 均不直接放入 mods。其点阵译文位于 [zh_cn.properties](patches/super_early/shared/lang/zh_cn.properties)。

MTS 的两个构建共用平台目录 shared/base 下的编译脚本、来源索引和公共源码。各自目录只存差异文件及兼容清单。入口 1.0.2-dev.8 起同时识别两种 25.0.0 构建，按 JAR 内容自动选择 1.0.3（原构建）或 1.0.4（CurseForge 正式版）。

## 本地验证

需要 Python 3.11+、JDK 17 和 Forge 47.4.10 客户端库。可使用已有 libraries 或运行 `python3 tools/install_forge.py .forge`。原包可手动置于 `.input/<sha256>.jar`，也可添加 `--fetch` 从声明来源下载。MTS 的 OSS 来源需要读取权限。Super Early 另需 Pillow、NotoSansCJK-Regular.ttc、ASM 9.7.1 和 fmlearlydisplay 47.4.10，具体路径见工作流。

```sh
python3 -m unittest discover -s tools
python3 tools/pipeline.py plan --metadata ../VMCT-I18n-Metadata/mods
python3 tools/build.py mts/forge-1.20.1/25.x --java-home "$JAVA_HOME" --libraries "$HOME/.minecraft/libraries"
```

省略实现名称可构建全部。产物位于 `dist/<模组>/<平台>/<实现>/`。MTS 可多次传入 `--content-pack` 校验内容包。构建脚本从仓库根目录执行，单独运行实现内部脚本会缺少合并资源和校验步骤。

## 增量发布

工作流比较元数据中的 sourceHash 和当前文件内容。修改实现只重建对应实现，修改共享译文会重建使用它的实现，修改公共工具会重建全部。文档改动不影响摘要。首次切换会全量构建一次。PR 不发布，也不读取私有 OSS 输入。

main 的构建全部通过后，同一模组本次生成的 ZIP 汇总到一个 `<模组>-<提交 SHA>` Release。未变实现继续引用旧制品。确认发布成功后统一提交 [Metadata](https://github.com/VM-Chinese-translate-group/VMCT-I18n-Metadata)，由其签名并同步 ESA。删除已管理实现会撤下相应行，仍被清单引用的历史制品受到保护。发布中断可重跑，检测到同标签文件内容不一致时会停止。

迁移顺序为入口预览版、元数据校验、补丁主分支。切换后停止向旧模组分支推送，保留旧分支作为历史记录。新实现所用的原包和密钥均不应提交到仓库。

### 私有原包的本地验证

若 main 没有 MTS 输入桶的读取权限，将已授权的原包按摘要放进 .input，设置 JAVA_HOME 后运行以下命令。

```sh
python3 tools/private_patch.py export mts/forge-1.20.1/25.x --libraries "$HOME/.minecraft/libraries"
```

把 verified 下的补丁 ZIP 和验证记录一并提交。导出会重新核对全部目标并编译，禁止内嵌上游 JAR。CI 核对源码、制品摘要、清单和许可证后重新生成发布元数据。记录仅用于一致性检查，不代替代码审查或目录签名。实现、共享资源、公共工具或构建工作流改变后需要重新导出，否则回到 OSS 构建流程。

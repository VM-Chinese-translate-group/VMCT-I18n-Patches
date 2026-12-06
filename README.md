# Custom NPCs 阵营名本地化

适配 DeceasedCraft Dev 使用的 Custom NPCs GBPort 1.20.1.20260711、Minecraft 1.20.1 和 Forge 47.4.10。[兼容清单](compatibility.json)记录了上游 JAR 的摘要。

阵营名来自实例目录的 `customnpcs/factions.dat`，位于压缩 NBT 的 `NPCFactions[].Name`。阵营 0、1、2 由 Custom NPCs 初始化，阵营 4、5 由整合包提供。

补丁内置 [英文](src/main/resources/assets/customnpcs/lang/en_us.json)和[简体中文](src/main/resources/assets/customnpcs/lang/zh_cn.json)语言文件。原生玩家阵营页直接查询这些条目。Dochi's RPG Maker 0.3.5 的阵营总览和对话悬浮提示通过补丁查询相同的条目。服务端加载补丁后，原生声望变化消息也会将阵营名作为可翻译参数发给客户端。

在补丁源码目录下构建，需要 Python 3.11 或更新版本、JDK 17 和已安装的 Forge 客户端依赖。

```sh
python3 build_patch.py --customnpcs "$customNpcsJar" --libraries "$minecraftLibraries" --java-home "$jdk17"
```

产物为 `build/vmct-i18n/vmct-i18n-customnpcs-1.0.0.zip`。VMCT-I18n 入口通过签名目录匹配并加载补丁。

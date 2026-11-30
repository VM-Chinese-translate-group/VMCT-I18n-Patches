# The One Probe 本地化补丁

使配置界面、预览提示和探针部分提示能够随 Minecraft 语言切换。

## 兼容版本

| Minecraft | Forge | The One Probe | 运行端 |
| --- | --- | --- | --- |
| 1.20.1 | 47.4.10 | 10.0.5 | 客户端 |

Forge 中目标版本标识为 `1.20.1-10.0.5`。入口根据[兼容清单](compatibility.json)匹配。补丁可处理客户端和单人游戏的对应提示。已由远程服务端拼接成普通英文的探针数据仍按原样显示。

## 构建和维护

从仓库根目录执行，需要 Python 3.11 或更新版本、JDK 17 和已安装的 Forge 客户端依赖。

```powershell
python tools/vmct-i18n/patches/theoneprobe/build_patch.py --theoneprobe $probeJar --libraries $minecraftLibraries --java-home $jdk17
```

[英文](src/main/resources/assets/vmct_i18n_theoneprobe/lang/en_us.json)和[简体中文](src/main/resources/assets/vmct_i18n_theoneprobe/lang/zh_cn.json)使用标准 Minecraft 语言文件。[来源索引](origins.json)记录各注入点的上游字面量。

构建产物为 VMCT 入口专用 ZIP。入口按兼容清单启用相应的本地化补丁。

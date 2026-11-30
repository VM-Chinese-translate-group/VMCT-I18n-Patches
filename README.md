# Open Parties and Claims 本地化补丁

为部分设置界面、领地提示和命令反馈补充语言支持。默认的领地边界提示 `Wilderness` 在简体中文下显示为「荒野」，玩家自定义领地名、样式和颜色按原样显示。

## 兼容版本

| Minecraft | Forge | Open Parties and Claims | 运行端 |
| --- | --- | --- | --- |
| 1.20.1 | 47.4.10 | 0.33.0 | 客户端和服务端 |

入口根据[兼容清单](compatibility.json)匹配。服务端补丁会让对应消息保留语言键和英文回退。客户端收到仍带有原版荒野语言键的提示时，可以单独完成翻译。

## 构建和维护

从仓库根目录执行，需要 Python 3.11 或更新版本、JDK 17 和已安装的 Forge 客户端依赖。

```powershell
python tools/vmct-i18n/patches/openpartiesandclaims/build_patch.py --openpartiesandclaims $claimsJar --libraries $minecraftLibraries --java-home $jdk17
```

英文和简体中文使用标准 Minecraft 语言文件，键位于 `assets/vmct_i18n_openpartiesandclaims/lang/`。[来源索引](tools/vmct-i18n/patches/openpartiesandclaims/origins.json)记录各注入点和上游文本。

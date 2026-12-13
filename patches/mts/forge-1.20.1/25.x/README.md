# 沉浸载具本地化补丁

为 Immersive Vehicles 的硬编码界面、提示和仪表文字补充 Minecraft 语言支持。切换游戏语言即可切换补丁译文，资源包也可以覆盖语言条目。

## 兼容版本

| Minecraft | Forge | 沉浸载具 | 运行端 |
| --- | --- | --- | --- |
| 1.20.1 | 47.4.10 | 25.0.0 | 客户端和服务端 |

[兼容清单](compatibility.json)按 SHA-256 匹配原构建（bad08b8d…），正式版见 [CurseForge 实现](../25.x-curseforge/)。载具文字和仪表修复在客户端生效。多人游戏的内置死亡消息由服务端发送，服务端安装补丁后，客户端可按自己的语言显示消息。

已适配 Official V29、OCoP Beta1、Belroft Mk-17-5 和 OAmP V3 的部分硬编码内容。包含 Official 的夜视、倍率、偏航和俯仰读数，OCoP 的弹药、武器和装填提示，以及仪表与瞄具上的静态标注。

[英文](../../shared/lang/en_us.json)和[简体中文](../../shared/lang/zh_cn.json)使用标准 Minecraft 语言文件。[来源索引](../shared/base/origins.json)记录字面量、含变量的格式、内容包定义和仪表贴图。更新内容包时可用 `--content-pack` 传入对应 JAR，构建会校验原始读数字串和贴图摘要。

`../shared/base/audit_delta.py` 可对比两版 MTS 的字节码字面量。新增兼容版本前，应确认对应注入点、读数精度和实际界面，再同步更新兼容清单。

构建产物为 VMCT 入口专用 ZIP。入口按兼容清单启用相应的本地化补丁。

[统一构建说明](../../../../README.md)

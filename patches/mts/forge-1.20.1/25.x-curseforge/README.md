# 沉浸载具本地化补丁

为 Immersive Vehicles 的硬编码界面、提示和仪表文字补充 Minecraft 语言支持。切换游戏语言即可切换补丁译文，资源包也可以覆盖语言条目。

## 兼容版本

| Minecraft | Forge | 沉浸载具 | 运行端 |
| --- | --- | --- | --- |
| 1.20.1 | 47.4.10 | 25.0.0 | 客户端和服务端 |

[兼容清单](compatibility.json)按 JAR 的 SHA-256 匹配 [CurseForge 正式版 25.0.0（文件 10155457）](https://www.curseforge.com/minecraft/mc-mods/minecraft-transport-simulator/files/10155457)，不匹配此前使用的同版本号构建。载具文字和仪表修复在客户端生效。多人游戏的内置死亡消息由服务端发送，服务端安装补丁后，客户端可按自己的语言显示消息。

已适配 Official V29/V30、OCoP Beta1、Belroft Mk-17-5 和 OAmP V3 的部分硬编码内容。V30 的仪表贴图与 V29 相同，相关动态读数格式也通过校验。包含 Official 的夜视、倍率、偏航和俯仰读数，OCoP 的弹药、武器和装填提示，以及仪表与瞄具上的静态标注。

[共享译文](../../shared/lang) · [统一构建说明](../../../../README.md)

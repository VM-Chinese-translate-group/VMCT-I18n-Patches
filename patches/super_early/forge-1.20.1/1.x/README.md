# Super Early 1.1.0 启动页中文补丁

适用于 DeceasedCraft 的 Minecraft 1.20.1、Forge 47.4.10 客户端。仅适配 compatibility.json 指定的渲染器。启动窗口早于常规补丁加载，VMCT-I18n 1.0.2-dev.6 起可从签名目录安装。首次下载后退出游戏，下次启动生效。只对匹配原始文件摘要的客户端生效。

如需单独离线安装，从对应的 GitHub Release 下载文件名以 -installer.jar 结尾的安装器，使用 Java 17 或更高版本，在游戏关闭时执行以下命令。将 original.jar 换成原版 Super Early 路径，输出文件须尚不存在。

```sh
java -jar installer.jar original.jar localized.jar
```

将原件备份到 mods 之外，再把 localized.jar 放入 mods。安装器和 ZIP 不要放入 mods。启动时读取工作目录的 options.txt，简体中文使用内嵌点阵字形，其余语言及未匹配消息使用原渲染器。还原时换回备份。

译文见 [简体中文](../../shared/lang/zh_cn.properties)。input 中仅含 Super Early 1.1.0 的渲染类，版权声明见 [NOTICE](NOTICE)。安装器会校验渲染类并拒绝重复安装。

[统一构建说明](../../../../README.md)

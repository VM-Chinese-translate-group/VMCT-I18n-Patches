# Super Early 1.1.0 启动页中文补丁

适用于 DeceasedCraft 的 Minecraft 1.20.1、Forge 47.4.10 客户端。仅适配 compatibility.json 指定的渲染器。启动窗口早于常规补丁加载，需离线安装一次。已有 VMCT 入口无需更换。

从本分支对应的 GitHub Release 下载 installer.jar，使用 Java 17 或更高版本，在游戏关闭时执行以下命令。将 original.jar 换成原版 Super Early 路径，输出文件须尚不存在。

```sh
java -jar vmct-i18n-super_early-1.0.0-installer.jar original.jar localized.jar
```

将原件备份到 mods 之外，再把 localized.jar 放入 mods。安装器和 ZIP 不要放入 mods。启动时读取工作目录的 options.txt，简体中文使用内嵌点阵字形，其余语言及未匹配消息使用原渲染器。还原时换回备份。

工作流从固定的 VMCT-I18n 提交构建，译文以本分支 zh_cn.properties 为准。input 仅含 Super Early 的启动页渲染类（作者 Bawnorton，模组声明 MIT，见 NOTICE），不含整合包背景或其他资源。构建检查安装结果并拒绝重复打补丁。ZIP 是安装器内嵌的离线数据。

# VMCT-I18n Patches

此仓库维护 [VM汉化组本地化补丁](https://github.com/VM-Chinese-translate-group/VMCT-I18n) 的独立补丁。每个目标模组有一个分支和入口专用 ZIP。分支中的 `compatibility.json` 声明作者 `author`，并列出目标模组版本、Minecraft 和加载器版本及运行端。入口从 ZIP 的包描述读取作者并显示署名。

| 分支 | 目标模组 | 目标版本 | 运行端 |
| --- | --- | --- | --- |
| [mts](https://github.com/VM-Chinese-translate-group/VMCT-I18n-Patches/tree/mts) | 沉浸载具（Immersive Vehicles） | 25.0.0 | 客户端和服务端 |
| [theoneprobe](https://github.com/VM-Chinese-translate-group/VMCT-I18n-Patches/tree/theoneprobe) | The One Probe | 10.0.5 | 客户端 |
| [openpartiesandclaims](https://github.com/VM-Chinese-translate-group/VMCT-I18n-Patches/tree/openpartiesandclaims) | Open Parties and Claims | 0.33.0 | 客户端和服务端 |

## 维护补丁

到对应分支查看构建说明和英文来源索引。语言文件放在 `src/main/resources/assets/<补丁 ID>/lang/`。新增上游版本时，请核对注入点，记录文本或贴图出处，并说明实际验证的界面。推荐复用已有语言键，方便资源包更新译文。

分支更新后，GitHub Actions 构建并发布补丁 ZIP，再更新 [元数据仓库](https://github.com/VM-Chinese-translate-group/VMCT-I18n-Metadata) 的兼容数据。一般安装只需入口模组，由入口自动选择补丁。也可以在本仓库的 Releases 下载入口专用 ZIP。

补丁发布成功并更新元数据后，清理工作流按发布时间为对应目标模组保留最近三个 Release。仍被元数据引用的 Release 会额外保留。手动运行用于预览待清理项。

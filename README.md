# Jurassic · Minecraft 1.16.5 移植工程

本仓库用于接续 Jurassic 1.10.2 整合包的升级开发。目标为 Minecraft 1.16.5、Forge 36.2.42，先补模组，再核对资源包和光影，保留下一次升级所需的复建和验收记录。

**给 Claude Code**　从 [CLAUDE.md](CLAUDE.md) 开始。另有 [可直接粘贴的提示词](docs/给Claude的提示词.md)、[交接文档](docs/交接文档.md)、[动态记忆入口](续接入口.md) 和 [62 项清单](work/r7/记忆/03%20原包62项对照.md)。

## 接手第一步

在仓库根目录用 Python 3.12 运行以下只读检查。无需启动 Minecraft。

```powershell
python -B -X utf8 handoff/verify.py
```

若当前目录是原工作站完整工程 `F:\zzzProject\jurassic`，再运行 `python -B -X utf8 handoff/verify.py --local`。**请保留本机目录**。Git 中有移植源码、构建和测试脚本、清单、记忆、历史源码快照和测试摘要。游戏实例、外部依赖、原始日志和双盘恢复材料仅在原工作站。单独克隆可以继续写代码，联测需完整环境。

交接时正式版为 0.6，隔离候选为 0.7。第十四批 35 次进入世界都触发了同一个 `AA_PHANTOM` 断言，优先修复。更新进展请参照 [下一步](work/r7/记忆/02%20未完成和下一步.md) 和 [同版专项](work/r7/记忆/06%20同版模组专项.md)。

仓库含本机路径、模组适配与语言材料，建议使用私有远程。请勿提交账号、个人存档、整套游戏或外部 JAR。

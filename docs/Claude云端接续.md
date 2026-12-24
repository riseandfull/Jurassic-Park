# Claude 云端接续

适用于只拿到 Git 的开发者。当前基线为第十四批 `851a2c80f1bbb2a7c641`。请将本工程保存在私有仓库，附件含依据旧包移植的代码和资源，仅用于该项目开发。用户自行决定推送。先读仓库根目录的 CLAUDE.md 和交接文档。以下命令从仓库根目录执行，用 Python 3.11+。不要执行本机的 `work/fix.py`，它会调用旧部署逻辑。

## 按实际需要选一条路径

**已收到 mods74 附件**　解压到空目录，根下应有 mods 和 resourcepacks。运行 `python -B -X utf8 handoff/cloud.py check 解压目录`。文件一致就不用再下载和修补。这个大包只保存在用户电脑，不进 Git。

**只拿到 Git**　请先取出随仓库提供的 35 个本地移植模组与修复资源包。无需重新下载这 35 项。以下目标目录均应为空或尚未创建。

```sh
python -B -X utf8 -m zipfile -e handoff/Jurassic-851a2c80f1bbb2a7c641-ports35.zip cloud-work/game
python -B -X utf8 handoff/cloud.py check cloud-work/game --ports
```

再按需处理其余 39 项。若云端工作目录已有下载件，先复用匹配的文件。

1. `handoff/cloud-mods.json` 中分类为“上游”的 32 项，使用官方来源和已有文件编号，按文件名和 sha256 核验后放到 `cloud-work/game/mods`。无法合法取得的文件列出缺口，不要换成近似版本。
2. 分类为“修补”的 7 项，原件的文件名、SHA-256 与来源见 `handoff/inputs.json` 的 patches。原件放在 `cloud-work/raw`。不要拿修补后的哈希去找原件。已拿到成品时直接跳过重做步骤。
3. 如需重做，下面的命令从已核验的第十四批源码包中取出隔离版 fix.py，复用已提交的修复资源包。无需另外准备三个材质来源模组、JDK、旧实例或 Windows 盘符。只把修补后的 JAR 添加到游戏目录。若目标已有同名文件，先核对，避免覆盖更新版本。

```sh
python -B -X utf8 handoff/cloud.py patch cloud-work/raw cloud-work/fixed
python -B -X utf8 -c "from pathlib import Path; import shutil; target=Path('cloud-work/game/mods'); [shutil.copy2(p,target/p.name) for p in Path('cloud-work/fixed/mods').glob('*.jar') if not (target/p.name).exists()]"
python -B -X utf8 handoff/cloud.py check cloud-work/game
```

## 如何判定

- 全套是 35 个移植版、32 个上游版、7 个修补版和 1 个资源包。最终检查共 75 个文件。原件必须整体 SHA-256 一致。复建产物压缩时间等元数据可能不同，允许按原项目规则比对包内文件名及逐项内容哈希。仅内容一致时不能声称已复现同一游戏候选摘要。
- 第十四批包含 AA v59，开发树已到 v60 及后续改动。切勿用旧 JAR 覆盖新候选。这里备齐的是模组依赖，尚缺 Java 游戏环境、Forge 库、测试插件、实例配置及世界。请继续处理源码和针对性核对，标明待运行的验证。勿把文件校验算作游戏实测。
- 本机压缩包在 `outputs/Claude云端`，两份 SHA-256 均记录在 `handoff/cloud-mods.json`。大包约 176 MB，未包含账号、存档、日志、JC-QA、启动器、客户端、光影或个人选项。无需公开上传。

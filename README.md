# Warframe_Weapon

以《Warframe》的灵化托里德为主题的 TaCZ 同人枪包，适用于 Minecraft 1.20.1 Forge。武器使用 Bedrock Cube 模型，玩法由枪包与托里德配套模组共同实现。

## 安装

1. 安装 [TaCZ 1.2.0-hotfix（Forge 1.20.1）](https://github.com/MCModderAnchor/TACZ/releases/tag/1.2.0-hotfix-forge-mc1.20.1)。
2. 从 [GitHub Releases](https://github.com/YZJEDG/Warframe_Weapon/releases) 下载正式安装包并解压。
3. 将解压后的 `tacz/` 和 `mods/` 内容放到对应的游戏实例目录。在联机环境中，客户端和服务端使用同版文件。
4. 已安装旧版本时，移出旧托里德枪包和配套 JAR。把枪包 ZIP 保持为 ZIP 放入 `tacz/`。

## 玩法

- 普通形态发射毒云榴弹，使用**异化孢子**换弹。榴弹直击积攒灵化充能，按 TaCZ 快慢机键切换形态。
- 灵化主束射程 **60 格**。装备撕裂后可依次直击最多三个实体，直击目标分别发起连锁，同一次开火的连锁目标去重。
- 枪械、异化孢子与六件强化配件使用对应的 TaCZ 工作台制作。异化孢子每次合成 **256 发**，分为四组。
- 托里德支持所有注册为 TaCZ `scope` 类型的瞄具。致命一击占用同一槽位，并使用 1.0× 机瞄。瞄具安装点绑定到机匣骨骼。

## 源码与资产

| 目录 | 内容 |
| --- | --- |
| `ToridPack/` | 武器基础定义、模型、贴图和枪包元数据 |
| `prototype/src/` | 托里德配套模组的 Java 源码 |
| `prototype/pack/` | 玩法枪包的动画、Lua、工作台配方、弹药、配件、弹体模型和贴图 |
| `prototype/assets/`、`prototype/data/` | 配套模组的音效、本地化和伤害类型数据 |
| `models/` | 枪身灵化外壳和榴弹的可编辑 Blockbench 工程 |

构建实际使用 Bedrock JSON 与 `prototype/shell_geometry.json`。构建脚本会合并当前的动画和瞄具挂点。

## 从源码构建

使用 Windows、Python 3、JDK 17，以及已安装 Forge 47.4.28 的 Minecraft 1.20.1 客户端库。准备 TaCZ 1.2.0-hotfix JAR，在仓库根目录执行以下命令。

```powershell
python prototype/build.py --jdk "<JDK 17 目录>" --libraries "<游戏 libraries 目录>" --tacz "<TaCZ JAR 路径>" --output build
```

输出为枪包 ZIP 和配套模组 JAR。只构建枪包时执行 `python prototype/build.py --pack-only --output build`。

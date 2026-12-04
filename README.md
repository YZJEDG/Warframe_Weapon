# Warframe_Weapon

以《Warframe》武器为主题的 TaCZ 同人枪包与配套模组合集（`Warframe_Gunpack`），适用于 **Minecraft 1.20.1 / Forge 47.4.28 / TaCZ 1.2.0-hotfix**。武器均采用 Bedrock Cube 模型，玩法、自定义特效与动画状态机由枪包与配套模组共同实现。

当前收录武器（`v0.7.1`）：
- **托里德（Torid）** — 灵化毒云榴弹 / 60 格连锁能量束步枪
- **野猪 Prime（Boar Prime）** — 全自动弹鼓霰弹枪 / 三叉自动索敌高温光束
- **灭杀者 Prime（Trumna Prime）** — 重型火焰微爆突击机枪 / 击杀充能分裂弹跳核弹

## 安装

1. 安装 [TaCZ 1.2.0-hotfix（Forge 1.20.1）](https://github.com/MCModderAnchor/TACZ/releases/tag/1.2.0-hotfix-forge-mc1.20.1)。
2. 从 [GitHub Releases](https://github.com/YZJEDG/Warframe_Weapon/releases) 下载对应版本的 `Warframe_Gunpack-<version>.zip` 与 `Warframe_Gunpack-<version>.jar`。
3. 将 `Warframe_Gunpack-<version>.zip` 保持为 ZIP 放入游戏实例的 `tacz/` 目录；将 `Warframe_Gunpack-<version>.jar` 放入 `mods/` 目录。
4. 如已安装旧版枪包或旧版 `torid-prototype-*.jar`，请先移除。联机环境下客户端与服务端需保持同版本。

## 武器与玩法

所有武器统一使用 **主要武器弹药（Primary Ammo）**，并可在 TaCZ 枪械工作台与配件工作台合成对应武器、弹药与 Warframe 风格配件。三把武器均配有独立的切出（`draw`）与收起（`put_away`）动画及音效。

### 1. 托里德（Torid）
- **普通形态**：发射毒云榴弹，命中实体或方块后留下持续毒云；榴弹直击敌人积攒灵化充能（上限 5 格），满充能时播放提示音。
- **灵化形态**：按 TaCZ 快慢机键切换。每格充能转换 34 发灵化能量（满充能 170 发），发射射程 **60 格** 的连锁能量束（基础伤害 35），命中后向周围最多 6 名目标跳跃连锁。
- **专属强化配件（6 件）**：膛线、分裂膛室（+90% 多重射击）、卑劣加速（+90% 射速 / -15% 伤害）、撕裂（+30% 射速 / 穿透）、弱点感应（致命一击）、弹匣增幅。

### 2. 野猪 Prime（Boar Prime）
- **普通形态**：20 发全自动弹鼓霰弹枪（每次射击 8 颗弹丸，35% 护甲穿透），附带射击鼓匣旋转、鼓匣换弹与普通检视动画。
- **灵化充能**：单发弹丸命中 +1 充能、爆头 +2 充能（多重射击均计入），满 50 点充能触发提示音，最高转换 150 发灵化弹药。
- **灵化形态**：无后坐力三叉自动索敌高温光束（准星 10° 内自动锁定最多 3 名目标，55° 内保持锁定；每条主光束可向 9 格内最多 2 名目标连锁，伤害依次为 80% / 64%；基础射程 24 格），可对包括监守者在内的火焰免疫生物造成全额伤害。
- **专属霰弹配件（6 件）**：抵近射击、地狱弹膛（+120% 多重射击）、霰弹弹幕、致死加速（+40% 弹速与射线射程）、破灭、霰弹扩充。

### 3. 灭杀者 Prime（Trumna Prime）
- **主要射击**：200 发大弹匣、300 RPM（5 发/s）全自动重型突击机枪（装弹匣增幅后为 300 发）。命中实体或方块触发 1.8 格青蓝火焰溅射微爆（不破坏方块、不自伤），射击时前端外护套同步抽动；换弹仅更换左侧独立弹药舱，检视采用重机枪动作。
- **击杀充能**：主射击（含主射击溅射）每击杀 1 名敌人 +1 充能，5 杀充满（热栏上方显示充能计数，满充能时无提示音）；副射击击杀不充能。
- **次要射击（分裂弹跳核弹）**：满充能后按 TaCZ 快慢机键触发，播放枪口外护套大幅滑退与右侧能量舱外翻动画。
  - 受多重射击影响（装备分裂膛室时按 1.9× 期望发射 1~2 颗初始核弹）。
  - **首次撞击分裂**：每颗初始核弹独立计算分裂，默认分裂 1 颗、每命中 1 名敌人额外分裂 1 颗（单颗上限 5 颗，多颗初始核弹各自独立计算上限，仅首次撞击分裂）。
  - **5 次随机抛物线弹跳**：算上首次分裂弹跳，每颗核弹共弹跳 5 次，每次撞击触发 5.5 格高伤青蓝电弧能量球爆炸（不破坏方块、不自伤）与专属变调爆炸音效。
- **兼容配件**：复用托里德同款 6 件步枪强化配件。

## 源码与资产

| 目录 | 内容 |
| --- | --- |
| `ToridPack/` | 托里德与野猪 Prime 的基础模型、贴图和枪包元数据 |
| `prototype/src/` | 配套模组 Java 源码与 Mixin（含托里德、野猪 Prime、灭杀者 Prime 玩法与自定义 Shader 特效渲染） |
| `prototype/pack/` | 枪包数据、动画、Lua 状态机、工作台配方、弹药、配件、灭杀者 Prime 模型与贴图 |
| `prototype/assets/`、`prototype/data/` | 配套模组音效、本地化文本与自定义伤害类型 |
| `models/` | 四份可编辑 Blockbench 成品工程（托里德外壳、托里德榴弹、野猪 Prime、灭杀者 Prime） |

## 从源码构建

需要 Windows、Python 3、JDK 17+（推荐 JDK 21，编译目标 `--release 17`），以及已安装 Forge 47.4.28 的 Minecraft 1.20.1 客户端 `libraries/` 目录与 TaCZ 1.2.0-hotfix JAR。在仓库根目录执行：

```powershell
python prototype/build.py --jdk "<JDK 目录>" --libraries "<游戏 libraries 目录>" --tacz "<TaCZ JAR 路径>" --output build
```

构建产物位于 `build/` 目录，包含 `Warframe_Gunpack-<version>.jar` 与 `Warframe_Gunpack-<version>.zip`。仅构建枪包可执行：

```powershell
python prototype/build.py --pack-only --output build
```

# 灵化野猪合并架构方案

在同一套 TaCZ 枪包与 Forge 配套 JAR 中加入「灵化野猪（Boar Prime Incarnon）」。武器 ID 使用 `torid:boar_incarnon`，普通弹药使用 `torid:boar_shell`。现有 `torid:torid_incarnon`、`torid:infested_spore`、配件、模组 ID `torid_prototype` 和旧存档字段保持兼容。以下数值与接口标为建议或待验证的部分属于实施设计。

## 1. 托里德现状

| 路径 | 当前行为 |
| --- | --- |
| 普通开火与充能 | `ToridPrototype.bindShot` 在服务端新生成 `EntityKineticBullet` 时按枪 ID 记录弹体与原始枪栈。命中方块通过 `AmmoHitBlockEvent` 生成毒雾，命中活体通过伤害 Post 与击杀回调进入同一处理。两条路径均消费弹体绑定，防止重复生成毒雾。普通形态活体命中积 1 格，上限 5，爆头没有独立充能权重。毒雾持续 60 tick，半径 2.4 格，每 20 tick 结算一次，自身伤害不回流充能。 |
| 形态与 Lua | `GunFireSelectEvent` 在无充能或换弹期间拦截。服务端接受切换时取消 TaCZ 默认处理，保存 `ToridStoredAmmo`、可选的 `ToridStoredReserve`，清理临时备弹，将当前弹量写成充能格数 × 34，设为 `AUTO` 并移除 `ToridCharge`。已有任意正充能即可进入。Java 依据整型 `ToridStoredAmmo` 是否存在判断灵化。枪包 `torid_forms.lua` 扩展默认状态机，在独立静态轨上根据 `getFireMode() == AUTO` 播放初始姿态或进出形态动作。`ToridExternalDisplay` 通过两个重定向为普通形态选择外部模型，覆盖第三人称及物品显示入口。 |
| 光束伤害 | 服务端 `GunShootEvent` 接管灵化射击，按枪栈节流，从 TaCZ 的 `AUTO` 射击间隔换算 tick，每次合法脉冲减 1 能量。先检测眼睛到枪口的方块遮挡，再沿视线做最长 60 格射线与实体穿透检测。读取伤害、爆头与穿透配件修正。基础伤害 12，护甲正常结算与穿甲伤害各半。方块撞击有 1 格溅射，按命中盒距离判定，现实现允许溅射越过遮挡。分裂弹膛有 90% 概率增加一条伤害射线。 |
| 连锁 | 直接命中目标入队，向 7 格内最近且未访问的合法目标扩展，每个起点至多选一个后继，总共最多 6 条连锁段，伤害为基础修正后数值的 70%。连锁有队友和 PvP 过滤，现实现没有逐段方块视线检查。普通态另有 `torid_multishot.lua` 修改弹丸数和本次射击倍率，其缓存范围是单次脚本射击。 |
| 网络与渲染 | `ToridBeamPacket` 在 `torid_prototype:beam` 通道以协议 4、消息 0 向同维度 96 格内广播射手、主段、穿透、射线数、连锁段，同时驱动特效与声音。`ToridBeamRenderer` 在 `AFTER_PARTICLES` 绘制带深度测试的绿色交叉带状光束，关闭深度写入并在绘制后恢复状态。本机第一人称用当前相机方向重算主束端点，远端使用服务端端点。`ToridMuzzleMixin` 捕获常规与加速渲染的第一人称枪口并校正投影，`ToridThirdPersonMuzzleMixin` 捕获第三人称枪口矩阵。`ToridGrenadeMixin` 仅替换托里德弹体模型，前三 tick 将视觉起点从枪口过渡回弹道。 |
| 声音 | `ToridSounds` 用现有 DeferredRegister 注册固定 32 格的榴弹、进入、退出、开火起音、循环声音，资源由 `sounds.json` 对应。普通开火由服务端 `GunFirePostEvent` 播放，进出在形态事务处播放。`ToridBeamAudio` 收到首个脉冲播放一次起音，约 585 ms 后接循环，625 ms 无脉冲停止循环。本机监听松键、切槽和形态等，远端按脉冲超时及持枪等条件清理。 |
| HUD 与补弹 | 充能和形态提示走 Action Bar，当前弹量由 TaCZ 显示，`ToridAmmoHudMixin` 将灵化备弹查询 `get/getCached` 置零。`ToridBeamRecoilMixin` 仅跳过本机灵化托里德的普通后坐力。灵化禁止换弹。手动退出或能量用完时恢复 `SEMI`、原弹匣和虚拟备弹，刷新配件属性，随后用 `ModernKineticGunScriptAPI` 按真实补弹规则尽量装满。`ToridMagazineRefitMixin` 将灵化期间改装触发的退弹转给代理普通栈处理，防止能量变成实体弹药。 |
| 配件与构建 | `ToridScopeCompatibilityMixin` 为托里德允许已注册的 `SCOPE`，其他配件通过 allow-list 和槽位约束。`build.py` 基于 `ToridPack/`，叠加 `prototype/pack/` 和构建期生成的托里德数据、外观、骨骼及语言，输出 `ToridPack-Gameplay-0.4.4.zip`。当前生成后的弹匣为 5，普通 150 RPM，灵化 330 RPM。完整构建用本机 Java 17、Minecraft 1.20.1 SRG、Forge 47.4.28 和传入的 TaCZ JAR 编译全部 `prototype/src/**/*.java`，封装 manifest、Mixin 配置、`mods.toml`、数据和资产。`--pack-only` 只构建 ZIP。当前 `mods.toml` 声明 Minecraft 1.20.1 和 TaCZ `[1.2.0-hotfix,1.3)`，并且两端均需安装。 |

## 2. 火控与弹药状态

| 武器与形态 | 枪包 fire_mode | 服务端业务状态 | 客户端表现 |
| --- | --- | --- | --- |
| 托里德普通 / 灵化 | 维持 `semi / auto` | 维持原有字段 | 原 Lua、原显示路径 |
| 野猪普通 | `["auto"]` | 无整型 `BoarStoredAmmo` | 按住连续发射霰弹，正常后坐、逐发鼓匣动作 |
| 野猪灵化 | 同为 `AUTO` | 整型 `BoarStoredAmmo` 存在，当前弹量为能量 | 按住连续发射光束，Lua 按同步形态切换 |

野猪复用快慢机按键的用户操作。实施时先核对目标 TaCZ JAR 的输入入口和单 `AUTO` 枪的短路位置。对野猪在短路之前接管按键，按下沿发送专用 C2S 切换请求，以避免单模式枪可能不触发 `GunFireSelectEvent`。请求只携带所选槽与预期形态，用于拒绝迟到或重复请求。服务端从发送者读取主手，校验槽位、枪 ID、形态、存活与换弹状态，只执行一次切换。客户端不预写 NBT 或修改火控。若验证发现已有快慢机回调在单模式下完整到达且可取消，直接复用该回调，省去输入 Mixin 与 C2S 消息。

野猪字段使用 `BoarCharge`、`BoarStoredAmmo`、`BoarStoredReserve`。缺字段的栈按普通态零充能处理，普通形态满格才能进入。进入时保存当前鼓匣与适用的虚拟备弹，设临时弹量为满格能量，并清零充能。切出或耗尽后丢弃剩余能量、还原弹匣和备弹，再按当前配件容量用 `torid:boar_shell` 补缺，遵守 TaCZ 的实际消耗规则。弹不足时保留实际装填量，禁用主动卸弹，并将灵化改装退弹交给去掉野猪形态标记的普通代理栈处理。玩家换枪、丢枪、跨维度和重登时保留栈内形态及剩余能量，清除射击临时会话。

通过正常装备与菜单同步传递持久状态。野猪 Lua 引入只读形态访问，来源是当前动画上下文持有的同步枪栈。先核对 TaCZ 实际暴露的 Lua 接口，若无法读取该状态，再在真实动画上下文上补一个野猪专用访问器并验证脚本绑定与武器切换时的上下文归属。Lua 在初始化直接落到当前形态姿态，只在同步状态发生变化时播进出动作。灵化射速由 Java 根据该形态的基准和配件计算，并实测 TaCZ 客户端开火请求节奏。只有固定 `AUTO` 请求节奏会钳制目标射速时，才在 TaCZ 射击间隔查询补按枪 ID 和形态分流的注入，保持服务端最终节流。

## 3. 普通形态和充能记账

- 用 TaCZ 原生多弹丸、散布、自动射击和鼓匣换弹。每次实际发射消耗一发霰弹，发射数量由枪数据及配件决定。模型给弹鼓独立旋转轴 `drum`，射击轨每次有效开火前进一格，动作结束保留角度。换弹轨独占弹鼓和手骨，按参考分镜编排取下、装入和复位，供弹时点与 `reload.feed` 对齐，结束与 cooldown 对齐。换枪、取消换弹与空仓换弹均验证鼓匣姿态。用 `references/boar/frames/fire_drum_sheet.jpg`、`reload_sheet.jpg` 做动作验收参考。
- 服务端建议按一发霰弹内的有效命中累计，身体与爆头分别加 1、2 点，每个弹丸只记一次，单发贡献建议封顶 6 点，满格阈值和满能量在平衡数据中定义。同一发多个弹丸命中同一目标可累计到单发上限。穿透多目标、重复 Post/击杀事件不重复奖励同一个弹丸。只奖励有效伤害，方块、免疫和自伤均不计。
- 关联数据记录射手、原枪栈、本次发射分组及弹丸是否已结算，奖励落到实际发射的枪。优先从 TaCZ 一次实际发射的边界建立分组，并确认弹体生成相对 `GunFirePostEvent` 的顺序。若没有能包住生成过程的公开事件，使用窄范围弹体生成 Mixin 标注一次发射的上下文。每组生命周期随弹体清理而结束。离手后只在原栈仍归射手、属于同一普通形态周期时接受迟到命中。拿到 Post 或 Kill 的时候先保留现有爆头与伤害结果，以弹丸键合并同一次事件；核实目标版本事件可读字段，必要时从 TaCZ 已判定的命中数据传递爆头标志。
- 满格音效仅在未满跨到满格时播放一次，复用现有玩家/服务端同步方式。`BoarHud` 在持野猪时显示充能进度或剩余能量；普通形态继续显示鼓匣与备弹，灵化复用备弹隐藏逻辑。客户端 HUD 只读同步值。

## 4. 三叉光束、声音与同步

1. 服务端在野猪灵化的 `GunShootEvent` 取消 TaCZ 弹丸生成，每次合法脉冲消耗 1 能量，即使没有锁到目标。按枪栈和射手维度维护节流，接受真正的新普通开火前截断切出时残留的灵化连发请求。由于两态均为 `AUTO`，不能照抄托里德用 `AUTO` 拒绝普通开火的保护。优先验证当前 TaCZ 输入会话能否标识松键/再次按下；若原请求无会话标志，退出后让客户端等待松键，再恢复野猪普通射击，并在服务端设置过渡冷却。若延迟测试仍可使旧请求越过冷却，野猪需在发射请求上携带服务端已同步的形态代次，服务端拒绝旧代次请求。
2. 以眼位和视线为准，在有限 AABB 内筛选前方圆锥中的活体，按夹角、距离及实体 ID 稳定排序。按目标 AABB 内的瞄点计算夹角和距离，并检测眼位至枪口、枪口至目标的方块遮挡。过滤射手、不可攻击目标、队友及服务器禁止的 PvP。每脉冲选最多 3 个不同目标，各自从同一枪口分束，死亡或出锥立即丢锁。无目标时显示遇墙截断的居中束，少于 3 个目标时仅绘制已有目标束。
3. 每个锁定目标每脉冲结算一次 `torid_prototype:boar_heat_beam`，记录射手归属。伤害类型加入 Minecraft `is_fire`，遵守火免和抗火。若受伤冷却压低高频结算，按预期 DPS 实测后决定是否仅对野猪伤害类型增补 `bypasses_cooldown`，保留原条目。伤害被接受后可施加短时点燃，优先设为不短于现有燃烧时间，避免每脉冲制造额外的即时伤害或缩短原燃烧。野猪采用标准护甲结算，穿透配件首版只影响普通霰弹。
4. 用独立 `BoarBeamPacket` 发送已结算脉冲，携带射手、起点、只含 0–3 个锁定端点及未锁定时的备用中心端点，另标记枪口遮挡时应保留服务端短束起点。客户端限制段数、裁掉过期脉冲，以服务器端点为准，只修正枪口起点与进行视觉插值。沿用现有世界渲染阶段、投影与深度策略。青蓝外层配白热核心，端点过渡到橙红，材质与托里德绿色路径分别绘制。枪口被遮挡时使用服务端裁剪的短束且不造成穿墙伤害；无模型锚点时退回到服务端起点。
5. 每个射手每次连续射击只起一组声音，与锁定数无关。本机声音采用相对位置，远端随射手移动。起音转循环的时间按野猪音源长度、循环编辑点和实际脉冲间隔设定。松键、开 GUI、换槽、耗尽、退形态、死亡和离开世界清理声音及特效，远端用换枪/形态同步与脉冲超时兜底。可复用托里德的监听方式，野猪使用独立缓存和音源。
6. 保持托里德通道协议 4、消息 0 和包结构。野猪使用独立版本化通道 `torid_prototype:boar`。两端按同版合并 JAR 部署；旧存档兼容与旧客户端网络互通分别验收，首版联机矩阵只承诺同版。普通开火与换弹各选一个权威播放入口，普通开火可用服务端 `GunFirePostEvent`，换弹优先绑定实际动画/换弹事件，避免客户端预播与服务端广播叠加。

| 参考音频 | 建议事件路径 |
| --- | --- |
| `references/boar/audio/通用灵化充满音效.ogg` | `torid_prototype:incarnon_ready` |
| `野猪主模式开火音效.ogg` | `torid_prototype:boar_fire` |
| `野猪换弹音效.ogg` | `torid_prototype:boar_reload` |
| `野猪灵化开火瞬间.ogg` | `torid_prototype:boar_beam_start` |
| `野猪灵化持续射击音效.ogg` | `torid_prototype:boar_beam_loop` |

JAR 资产使用事件对应的 ASCII 文件名，补两种语言的字幕，进入及退出继续使用已有 `incarnon_enter` 与 `incarnon_exit`。

## 5. 枪包数据与霰弹配件

| 路径（相对枪包） | 新增或扩展 |
| --- | --- |
| `data/torid/index/guns/boar_incarnon.json` | 枪索引指向 `torid:boar_incarnon_data` 与 `torid:boar_incarnon_display`，类型按目标 TaCZ 的霰弹枪索引确认。 |
| `data/torid/data/guns/boar_incarnon_data.json` | `ammo=torid:boar_shell`、`fire_mode=["auto"]`、`ammo_amount`、`rpm`、TaCZ 的弹丸数量与散布字段、伤害、后坐、`reload`、配件槽位和禁止卸弹。定值存源 JSON，以目标 JAR 验证字段名与单位。 |
| `data/torid/index/ammo/`、`recipes/ammo/`、`assets/torid/display/ammo/` | 独立 `boar_shell` 索引、制造配方及展示，配置库存图标。新增枪配方 `recipes/gun/boar_incarnon.json`。 |
| `assets/torid/display/guns/`、`geo_models/gun/`、`textures/gun/` | 新增野猪第一人称组合模型、枪口与双手锚点、鼓匣轴、形态骨骼、改装相机锚点、外部普通/灵化展示、UV 和图标。枪体比例及形态参考 `references/boar/` 四张外观图。 |
| `assets/torid/animations/boar_forms.animation.json`、`scripts/boar_forms.lua` | 常规射击、战术/空仓换弹、举枪、检视与进出形态。形态轨只控制形态组件，射击/换弹轨负责各自的鼓匣动作。 |
| `data/torid/tacz_tags/attachments/allow_attachments/boar_incarnon.json` | 只列野猪专属配件。每张卡配齐 `index/attachments`、`data/attachments`、`recipes/attachments`、`assets/torid/display/attachments` 和图标。 |
| `assets/torid/lang/{zh_cn,en_us}.json` | 合并武器、霰弹、配件和说明键，现有语言条目按原值输出。 |

野猪灵化参数与 TaCZ 枪数据采用两个明确的加载入口。建议首版将充能阈值、单发上限、能量、锥角、射程、基础热伤与灵化 RPM 放在 `BoarPrototype` 常量，TaCZ 原生枪包 JSON 负责普通形态。需要数据包可调时，增加 Forge 数据 `data/torid_prototype/incarnon/boar.json`，由 `BoarPrototype` 通过服务端重载监听读取。建议字段为 `charge.required`、`charge.body`、`charge.headshot`、`charge.per_shot_cap`、`energy`、`beam.range`、`beam.half_angle_degrees`、`beam.rpm`、`beam.damage`。校验非负、上限及正值约束，目标上限由实现固定为 3。若采用该扩展，HUD 阈值随登录和重载同步，已有灵化弹量保持原值，普通充能按新阈值封顶。

| 配件与建议 ID | 普通形态 | 灵化形态 |
| --- | --- | --- |
| 抵近射击 `torid:boar_point_blank` | TaCZ `damage` 百分比 | 按光束基础伤害计算同一百分比 |
| 地狱弹膛 `torid:boar_hells_chamber` | 增加弹丸，仍消耗一发霰弹；先核对 TaCZ 原生多重射击修正，必要时新增独立 Lua 脚本 | 锁定数仍为 3 |
| 霰弹弹幕 `torid:boar_shotgun_barrage` | `rpm` 增益 | 影响合法脉冲频率 |
| 加速/穿透 `torid:boar_accelerated_blast` | `rpm` 百分比和 `pierce` 加值 | 仅取 `rpm`，仍检测方块遮挡 |

建议用 TaCZ 已支持的四个不同槽位建立初版装配，候选映射为 stock、muzzle、grip、laser，索引类型、模型插槽与 allow-list 对齐。光束仅从允许装配的野猪卡读取对应修正，普通霰弹同一属性只由 TaCZ 计算一次。禁止用托里德的分裂弹膛脚本直接处理野猪，避免把其射击倍率逻辑叠加到多弹丸伤害。

## 6. Java 与 Mixin 改造清单

| 操作 | 类或注入点 | 责任 |
| --- | --- | --- |
| 新增 | `BoarPrototype` | 独立事件订阅，枪 ID、NBT、切换、备弹事务、充能和伤害入口；必要时按实际职责拆出 `BoarBeam` 负责锥形索敌及结算。 |
| 新增 | `BoarBeamPacket`，必要时同通道注册 `BoarSelectFormPacket` | 野猪网络注册和编解码，服务端校验切换请求，客户端线程接收脉冲。新增客户端处理入口应隔离在客户端类中，验收专用服务器加载。 |
| 新增 | `BoarBeamRenderer`、`BoarBeamAudio`、`BoarHud` | 特效、音效会话与 HUD。 |
| 修改 | `ToridPrototype`、`ToridSounds` | 在现有模组初始化注册野猪网络；沿用 DeferredRegister 加事件。托里德射击、充能、形态函数保持原语义。 |
| 修改 | `ToridMuzzleMixin`、`ToridThirdPersonMuzzleMixin` | 在现有注入点按枪 ID 分发给野猪枪口缓存，两条渲染入口都覆盖。 |
| 修改 | `ToridExternalDisplay` | 添加野猪普通/灵化外观选择，按同步栈状态返回。既有 `ToridExternalGunAppearanceMixin` 和 `ToridGunItemDisplayMixin` 继续走同一个 resolver。 |
| 修改 | `ToridAmmoHudMixin`、`ToridMagazineRefitMixin` | 添加野猪灵化分支，保持普通形态与其他枪的 TaCZ 路径。 |
| 按验证结果新增 | `BoarFireSelectInputMixin`、`BoarAnimationContextMixin`，必要时补弹丸分组和射击间隔注入 | 分别解决单 AUTO 输入短路、Lua 状态访问、实际发射分组和模式内射速；注入目标和描述符以本机目标 JAR 确认。 |
| 保持 | `ToridGrenadeMixin`、`ToridScopeCompatibilityMixin`、`ToridBeamRecoilMixin` | 榴弹模型、托里德瞄具兼容和后坐力特例仍限定托里德。野猪首版保留普通后坐力，若独立光束后坐需要分流，才复用现有相机注入。 |
| 修改资源 | `torid_prototype.mixins.json`、`mods.toml`、`sounds.json`、JAR 的本地化及 damage type JSON | 新增注入按物理侧分组，保留现有 Mixin 名称。同步构建版本和模组元数据，延用现有 ID。 |

## 7. build.py 升级与验收顺序

1. 先记录同一工作树生成的旧 ZIP/JAR 条目及托里德关键 JSON 基线。保留 `ToridPack/` 作为基础及目前的托里德覆盖生成，野猪新增玩法数据与资源放入 `prototype/pack/`。已在 `ToridPack/` 中落盘的野猪几何及纹理直接引用，避免在增量目录写入同名副本，Forge 数据与声音放入 `prototype/data/`、`prototype/assets/`。仍输出单个 ZIP 与单个 JAR；保留 `--pack-only` 与既有 CLI。
2. 枪包输出先建立按 ZIP 条目路径索引的文件表，再明确应用基础包、增量资产及指定生成覆盖。现实现有增量循环会过滤生成覆盖，但对基础包同名的普通增量文件没有通用去重；迁移后对非预期碰撞报错，语言文件按键合并。验证每个条目只写一次、每条 index/data/display/model/animation/script/ammo/attachment 引用可解析。新增声音资源从独立可发布路径入包，参考图、分镜和原始素材目录不入包。
3. 完整构建沿用 Java 17 与本地依赖，保证新增源码递归编译，JAR 包含声音、本地化、伤害类型与所需的 Mixin 配置。同步 `MOD_VERSION`、`PACK_VERSION` 和 `mods.toml`；输出文件名可维持既有前缀。以 ZIP 条目级和 JSON 内容级对照验证托里德条目，其中共享语言和伤害标签允许只增野猪条目。确认生成品不存在重复声源或重复枪索引。
4. 先验收单机普通野猪和 TaCZ 接入。检查持续发射每发消耗一发霰弹、多个弹丸与爆头计分、致死回调、穿透去重、切枪迟到命中、满格提示一次、鼓匣旋转与两套换弹动作、配件白名单与同发属性修正。
5. 再验收形态与联机。测试空/未满/满充能、换弹中按键、已有野猪栈重进、手动和耗尽退出、真实与虚拟备弹、改装退弹、持续扣扳机退出、多人同时射击。用三个以上目标、障碍、同队、关闭 PvP、火免和空场验证三束上限及伤害。双客户端分别检查第一/第三人称枪口、光束配色、声音起止、动画与 HUD。专用服务器检查无客户端类加载异常。
6. 对旧存档托里德回归，核对旧 ID、旧托里德枪栈的普通/灵化状态、榴弹和毒云、直射和连锁、虚拟备弹、改装退弹、瞄具、原有音效和两套渲染入口。归档编译、包内容、单机视觉和专服联机各自的实际验收结果。

源码基线以本工作区的 `prototype/build.py`、`prototype/mods.toml`、`prototype/torid_prototype.mixins.json`、`prototype/assets/torid_prototype/sounds.json`、`prototype/src/` 及 `prototype/pack/` 为准。目标 TaCZ 的输入、动画脚本绑定、命中事件字段和有效射速仍需在实施时核实。

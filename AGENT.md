# DreamWorld 开发与迁移规范

本仓库使用 `common + targets/<loader>-<minecraft-version>` 结构维护多个 Minecraft 加载器和版本。任何开发者或自动化代理在修改前都必须遵守本文件；更完整的协作、评审和 CI 规则见 [docs/MAINTENANCE_WORKFLOW.md](docs/MAINTENANCE_WORKFLOW.md)。验证方式与编译边界以本文件「验证策略」一节为准。

## 架构边界

```text
common/                         无确证版本差异的共享源码树与共享资源
targets/<loader>-<mc-version>/  一个独立的加载器 + Minecraft 版本工程
gradle/target-conventions/      所有 target 共用的构建约定
```

- `common` 放所有没有确证版本差异的代码，包括引用 Minecraft 类型的那部分；依赖平台类型不是拆分理由，Java 版本也不是。
- `common` 的独立编译基线是 `neoforge-1.21.1`（`common/build.gradle`、`common/gradle.properties`）。所有 target 都已移植主版本内容；1.21.1 系直接共享整棵树，其他版本在自己的 `prepareCommonSources` 中逐文件 `exclude` 并放入同名实现。
- `targets/*` 只放该 target 的入口、注册、事件、Minecraft API、Mixin、网络、渲染和 metadata。
- loader 差异通过 `common` 中的 `cc.sighs.dreamworld.spi` 暴露：`DreamPlatform`、`DreamNetwork`、`DreamConfig`、`DreamPersistentData`、`DreamHolder`。target 在入口安装实现，并把注册表对象绑定到 `DWObjects`；共通逻辑不得直接 import `net.neoforged.*` 或 `net.fabricmc.*`。
- 版本差异（Minecraft API 变化）仍按文件登记：在 target 的 `prepareCommonSources` 中 `exclude` 对应 common 路径，并放入该版本自己的实现。
- 每个 target 通过 `includeBuild('../../common')` 把 `common` 作为 composite build 导入 IDE（仅让 IDE 把 `common` 当作独立可编辑模块，不产生 Gradle 项目依赖）；再用 source-set sharing 把共享源码编译进自己：`prepareCommonSources` 这个 `Sync` 任务把 `../../common/src/main/java` 同步到 `$buildDir/generated/common-main` 并加入 main 源码集，test 源码集加入 `../../common/src/test/java` 与 `../../common/src/test/resources`。target 不依赖 `project(':common')`。
- 版本差异的登记点是各 target `prepareCommonSources` 里的 `exclude` 块：某个 common 文件在该 target 上有确证差异时，在那里 `exclude '<路径>'`，并把该 target 自己的实现放进 target。
- 唯一能把代码从 `common` 拆到 `targets/<loader>-<mc-version>/` 的理由是：经阅读实际源码/API 确证该内容在不同 loader 或不同 Minecraft 版本之间存在差异。不得凭猜测拆分，也不得为了“代码好看”而拆分。
- `common` 现在不是独立的 Gradle 子项目，而是共享源码树：`common/build.gradle` 用 `java-library` + `net.neoforged.moddev 2.0.141`、toolchain 21，对着 `targets/neoforge-1.21.1` 的 NeoForge 1.21.1 类路径独立编译与测试（`gradlew -p common build` / `gradlew -p common test`）。
- 不要用运行时版本判断、反射或同名 class 覆盖来兼容不同 target；不同 API 应由各 target 的适配器实现。
- 一个发布 jar 只对应一个 loader 与一个 Minecraft 版本，禁止 universal jar。

## 文件与配置约定

| 内容 | 位置 | 规则 |
| --- | --- | --- |
| 共享 Java 代码 | `common/src/main/java/` | 放所有没有确证版本差异的代码，可引用 Minecraft 类型；loader 能力经 `cc.sighs.dreamworld.spi` 注入。确证有版本差异的文件在该 target 的 `prepareCommonSources` 中 `exclude`。 |
| 共享资源 | `common/src/main/resources/` | 会自动合并到所有 target 的最终 jar。 |
| 静态验证脚本 | `tools/` | `tools/verify.py` 是唯一入口；检查按类别放在 `tools/dwverify/checks/` 并注册。只许用 Python/Node.js 标准库，不许联网安装依赖，不许生成构建产物。 |
| 目标专属资源 | `targets/<name>/src/main/resources/` | 仅放该版本/loader 专属资源。 |
| Loader metadata | target 的 `src/main/resources/` | 保留在 target；Fabric、Forge、NeoForge 格式不可共用。 |
| 版本/loader 参数 | `targets/<name>/gradle.properties` | 不放在仓库根 `gradle.properties`。 |
| 共享模组信息 | 根 `gradle.properties` | 仅 `mod_*` 和 Gradle 运行参数。 |
| 本地 jar 依赖 | `targets/<name>/libs/` | 自动作为 `implementation` 依赖读取；不需要逐条声明。 |
| 发布配置 | `gradle/target-conventions/publish.gradle` | 统一管理，target 不复制发布逻辑。 |

`libs/` 中的普通 jar 不会自动带来传递依赖；依赖的其他 jar 也必须放入同一个 `libs/`，或改用正常的 Maven 依赖声明。不要把 `*-sources.jar`、`*-javadoc.jar` 或构建产物误放入此目录。

共享资源与 target 资源若有同路径文件，必须明确选择唯一归属；不要依赖覆盖顺序。加载器 metadata、Mixin 配置、access widener/access transformer 和版本专属语言文件一律归 target。现存的历史覆盖会由 `python tools\verify.py` 的 `resources/ownership` 以 WARNING 报出，需逐个确认；新增改动不得再引入新的同路径覆盖。

## 验证策略：静态验证优先

本仓库默认且日常唯一的验证方式是**静态验证**：只读取、解析和比对工作区内的文件，不启动 Gradle、不调用 javac、不启动客户端或服务端、不联网。这样可以让任意一个 target 的改动都低成本、可重复地被检查，也不会因为缺少某个 JDK 或依赖而卡住。

### 默认流程

1. 改完代码后，在仓库根执行：

   ```powershell
   python tools\verify.py
   ```

2. 只关心某一类问题时用 `python tools\verify.py --only <类别>`，类别为 `structure`、`java`、`resources`、`policy`；`--quiet` 只显示问题；`--json` 输出机器可读报告；`--strict` 把警告也视为失败。
3. `ERROR` 必须修复后才能提交或结束任务；`WARNING` 必须逐条确认，并在回复或提交说明中写明保留原因；`INFO` 只作提示。
4. 静态验证未通过时，不得用“编译能过”“以前能跑”之类说法替代；也不得跳过检查直接提交。
5. 验证脚本一律放在 `tools/`：入口 `tools/verify.py`，检查实现按类别放在 `tools/dwverify/checks/` 并在 `tools/dwverify/checks/__init__.py` 注册。禁止把一次性检查命令留在对话里，禁止引入需要联网安装的依赖。验证脚本用 Python 3 或 Node.js 编写，只用标准库。

### 覆盖范围

| 类别 | 检查内容 |
| --- | --- |
| `structure` | target 目录与必需文件、loader metadata、`ci.properties` 与 toolchain/`options.release` 一致、根聚合映射、source-set sharing、common 独立编译基线、`prepareCommonSources` 的 exclude 登记、common/target 重复 FQCN |
| `java` | 不依赖编译器的词法检查（字符串、注释、括号配对）、package 与路径一致、common 禁止 import 或判断 loader、Mixin 配置与类清单、入口与 `DreamPlatform.install` |
| `resources` | 所有 JSON 可解析、语言键对齐与注册项翻译、模型/贴图/blockstate 引用、`sounds.json`、配方与标签引用、common 与 target 的资源归属、metadata 占位符 |
| `policy` | 密钥与 token、误提交的 jar/class、README/AGENT 支持矩阵与 `ci.properties` 一致、根 properties、CI 接线 |

静态验证覆盖本仓库大多数真实缺陷来源，但它不是编译器，不能证明 Java 语义正确，也不能替代实际运行；不要把“静态验证通过”表述成“编译通过”或“功能已验证”。

### 升级为编译验证（必须先询问用户）

默认不执行任何编译。出现以下任一情况时，**停止自行处理，先向用户说明原因并询问**，在提问中给出两个选项：

- **无头简易编译验证**：不启动 GUI、不跑客户端/服务端；用该 target 要求的 JDK 执行 `gradlew compileJava --offline --no-daemon --console plain`（common 用 `gradlew -p common compileJava`），只确认受影响源码能编过。
- **完整编译验证**：按受影响范围执行 `clean build`（含单测；必要时多个 target 或根 `-PallTargets=true build`），并检查最终 jar 内容。

触发条件：

1. **本次改动很大**：同时修改 `common` 与 `targets/`；或涉及 2 个以上 target；或改动根构建、CI、发布脚本；或新增/删除文件超过 20 个；或净改动超过约 400 行。纯文档或纯 `tools/` 脚本改动不计入，因为它们不参与编译。
2. **当前问题反复出现**：同一处问题经过 2 轮“修改 + 静态验证”仍未定位或仍未修好，或修复引入新的连锁失败。
3. **静态验证无法判定且影响面大**：Mixin 注入点、网络 payload 编解码、注册顺序、Minecraft API 版本差异等语义问题。

提问时写清：改动范围、已运行的静态检查及结果、为什么需要编译、建议选简易还是完整。用户未明确同意前，不得运行任何 Gradle 命令。

### 环境边界

- 只读写用户指定的工作区；工作区以外的文件与验证无关，不要浏览或改动。
- 经用户批准做编译验证时：JDK 位于 `E:\java\*`（按 target 选 17 / 21 / 25），Gradle 用户目录为 `E:\.gradle`（设置 `GRADLE_USER_HOME`）。不要新建 Gradle 缓存目录，也不要改动这两个目录之外的内容。
- 编译验证需要联网解析依赖；无网络或依赖无法解析时先说明并记录，不得把依赖失败当成代码失败，也不得反复重试掩盖问题。

### NeoForge 构建的本地代理与 SSL（环境特定）

当前机器访问 Maven/Gradle 仓库必须经过本机代理 `127.0.0.1:8080`，并且代理证书需要通过 JDK 17 的 `cacerts` 显式信任（口令 `changeit`）。这是**当前机器的网络环境限制**，不是 DreamWorld 的构建要求，也不应复制到 `common` 或其他 target。

已写入：

- `targets/neoforge-1.21.1/gradle.properties`
- `targets/neoforge-26.1/gradle.properties`

```properties
systemProp.http.proxyHost=127.0.0.1
systemProp.http.proxyPort=8080
systemProp.https.proxyHost=127.0.0.1
systemProp.https.proxyPort=8080
systemProp.javax.net.ssl.trustStore=E:/java/jdk-17/lib/security/cacerts
systemProp.javax.net.ssl.trustStorePassword=changeit
```

根 `build.gradle` 的 NeoForge target 构建任务也会带同样的 `-D` 参数（`neoforgeProxyArguments`）。等价的手动命令：

```powershell
cd targets\neoforge-1.21.1
.\gradlew.bat `
  -Dhttp.proxyHost=127.0.0.1 -Dhttp.proxyPort=8080 `
  -Dhttps.proxyHost=127.0.0.1 -Dhttps.proxyPort=8080 `
  -Djavax.net.ssl.trustStore=E:\java\jdk-17\lib\security\cacerts `
  -Djavax.net.ssl.trustStorePassword=changeit `
  build --no-daemon --console plain
```

**其他环境/CI 需要编译时，建议注释掉：**

1. 两个 NeoForge `gradle.properties` 里的六行 `systemProp.*`（四行代理 + 两行 trustStore）。
2. 根 `build.gradle` 里的 `neoforgeProxyArguments` 定义，以及 `targetBuilds.each` 中的 `if (targetName.startsWith('neoforge-')) { arguments.addAll(...) }`。
3. 代理地址不同则只改 host/port；证书由系统 trustStore 管理则只注释两行 `javax.net.ssl.*`。
4. 不要把这些设置写进 `common` 或其他 target。`--offline` 构建和纯静态验证（`python tools\verify.py`）不联网，不需要代理。

**如果 NeoForge 的 `PostChain` 适配暂时编不过，只想先得到可编译环境：**

- 注释 `NeoForgeClientEvents.onRegisterReloadListeners` 中的 `DreamFilter.install();`、`DreamTransitionSound.install();`、`event.registerReloadListener(DreamFilter.reloadListener());`。
- 注释 `NeoForgeClientEvents.onRenderLevelStage` 里 `AFTER_LEVEL` 分支的 `DreamFilter.prewarm();` 和 `DreamFilter.render(...);`。
- 从 `targets/neoforge-1.21.1/src/main/resources/dreamworld.client.mixins.json` 的 `client` 数组移除 `"PostChainAccessor"`，并暂时把 `targets/neoforge-1.21.1/src/main/java/cc/sighs/dreamworld/client/DreamFilter.java` 排除出该 target 的源码集。
- 这样 NeoForge 会回到黑屏淡入淡出，其余逻辑不受影响；API 修好后再恢复上述四步。

## 日常开发

1. 先判断改动是 `common`、单个 target、多个 target，还是构建/发布配置。
2. 单 target 改动只修改对应 `targets/<name>/`；不因方便而改动其他版本。
3. 改动默认放入 `common`；只有经源码确证某段内容存在版本差异时，才把它移入对应 target，并在该 target 的 `prepareCommonSources` 里 `exclude` 对应 common 路径。
4. 改动资源、metadata、Mixin、注册、事件、网络或渲染时，运行对应的静态检查（`python tools\verify.py --only resources`、`--only java` 或 `--only structure`），不要启动游戏或 Gradle。
5. 完成后运行完整静态验证，并在回复中报告检查结果；未做编译验证时明确说明。
6. 不提交 token、账号、密码、私有仓库凭据、IDE 运行缓存或 `build/` 输出。

### 编译验证命令（仅在用户批准后使用）

默认验证是静态验证；以下命令只在按上一节「升级为编译验证」得到用户明确同意后执行。每个 target 是独立 Gradle 根工程，应在它自己的目录中运行：

```powershell
cd targets\forge-1.20.1
.\gradlew.bat compileJava --offline --no-daemon --console plain   # 无头简易：只确认能编过
.\gradlew.bat clean build --console plain --no-daemon             # 完整：编译 + 单测 + jar
```

JDK 位于 `E:\java\*`；Gradle 用户目录为 `E:\.gradle`，执行前按需设置 `$env:GRADLE_USER_HOME = 'E:\.gradle'`。不要自行创建新的 Gradle 缓存，也不要在工作区外生成构建产物。

NeoForge 的两个 target 在本机会自动读取各自 `gradle.properties` 中的代理与 trustStore 设置；换到没有 `127.0.0.1:8080` 代理的环境时，先按上一节注释掉六行 `systemProp.*`，否则依赖解析会失败（这不是代码错误）。

| Target | Gradle JVM |
| --- | --- |
| `forge-1.20.1` | JDK 17 |
| `forge-1.19.2` | JDK 17 |
| `forge-1.18.2` | JDK 17 |
| `fabric-1.20.1` | JDK 17 |
| `fabric-1.21.1` | JDK 21 |
| `fabric-26.1` | JDK 25 |
| `neoforge-1.21.1` | JDK 21 |
| `neoforge-26.1` | JDK 25 |

根项目的 `-PallTargets=true build` 属于完整编译验证，只能在一个能覆盖所有目标 JDK 的 Gradle JVM 下使用；实际验证时按 target 单独构建。`forge-1.18.2`/`forge-1.19.2`/`forge-1.20.1` 使用 SRG refmap，`forge-1.18.2` 还要求运行环境提供 Mixin bootstrap。

### 发布

在对应 target 内运行 `publishMods` 可手动发布该 target 的 jar 到 CurseForge 和/或 Modrinth；只有配置了项目 ID 且提供了 token 的平台会上传，未配置的平台会跳过。根 `gradle.properties` 中配置非敏感项目 ID；token 只通过环境变量提供：

```powershell
$env:CURSEFORGE_TOKEN = '...'
# $env:MODRINTH_TOKEN = '...'
.\gradlew.bat publishMods
```

发布前必须先运行 `python tools\verify.py`，再按「升级为编译验证」流程征得用户同意后执行该 target 的完整 `clean build`，检查 jar 内的 metadata、共享 class、共享资源和版本范围。不要从根项目或错误 target 发布。

## 将既有项目迁入本框架

迁移应以“先建立可构建的目录结构、再抽取共享代码、最后按验证策略验证”为顺序，禁止先删除旧工程再尝试恢复。

1. **盘点原项目**：记录 Minecraft 版本、loader、JDK、Gradle、mappings、入口、Mixin、资源、数据生成、依赖与运行配置。
2. **建立 target**：为每个 `(loader, Minecraft 版本)` 建立 `targets/<loader>-<mc-version>/` 独立工程，包含 wrapper、`settings.gradle` 与本地 `gradle.properties`。用 `includeBuild('../../common')` 让 IDE 把 `common` 作为 composite build 的独立可编辑模块导入，并把 `../../common/src/main/java` 加入 main 源码集、把 `../../common/src/test/` 加入 test 源码集（source-set sharing）；不要使用 `project(':common')` 依赖。
3. **复制专属层**：将入口、注册、事件、Mixin、渲染、网络、metadata 和版本专属资源放入对应 target；不要在一个 target 放多版本分支。
4. **抽取 common**：把没有确证版本差异的代码（包括引用 Minecraft 与 loader 类型的那部分）迁到 `common`；只有经源码确证存在版本差异的部分才留在 target，并在该 target 的 `prepareCommonSources` 里 `exclude` 对应路径。
5. **迁移资源**：所有 target 共用的 assets/data/lang 放到 `common/src/main/resources/`；将 Fabric/Forge/NeoForge metadata 与版本专属 Mixin 配置保留在 target。
6. **迁移依赖**：可从公开仓库解析的依赖写入对应 target 的 `build.gradle`；仅本地提供的 jar 放入该 target 的 `libs/`。`common` 只用一份固定的 loader 类路径（见 `common/build.gradle`）独立编译，某个 target 专属的加载器依赖仍写在对应 target。
7. **迁移配置**：模组名称、ID、许可证、作者、描述等共享值放根 `gradle.properties`；Minecraft、loader、mappings、版本范围和 JDK 相关值放 target 本地属性。
8. **逐 target 验证**：迁移属于“改动很大”，先运行完整静态验证，再按「升级为编译验证」流程询问用户。获批后用要求的 JDK 执行 `clean build`，检查 jar 内容；有图形或服务端条件时再做最小 client 与 dedicated server 启动验证，涉及数据或资源时额外运行 data generation/reload 验证。未获批时明确记录“仅静态验证”。
9. **记录差异**：不能立即统一的 API 或行为差异写入 `docs/version-differences/`，由 target 适配实现，不能以 common 中的版本判断掩盖。
10. **清理旧结构**：只有所有迁入 target 均通过静态验证（以及获批后的编译/运行验证）后，才删除旧代码、旧资源与旧构建入口。

## 提交前检查

- `python tools\verify.py` 通过（0 ERROR）；所有 WARNING 已逐条确认并记录原因。
- `common` 只放没有确证版本差异的代码；有确证差异的文件已在对应 target 的 `prepareCommonSources` 中 `exclude` 并改为 target 自己的实现。
- 若执行过编译验证，记录 target、JDK、命令和结果；未执行时明确写“未做编译验证”，不得暗示已编译或已运行。
- 最终 jar 含正确 metadata、目标专属资源与共享 class/resources（仅完整编译验证时才检查 jar）。
- 本地 `libs/` 内容明确且没有误提交的旧 jar。
- 发布相关改动不包含 token；项目 ID、版本类型、依赖关系和 changelog 已确认。
- README、版本差异文档和支持矩阵与实际 target 一致。

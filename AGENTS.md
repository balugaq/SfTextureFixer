# AGENTS.md — SfTextureFixer

给在本仓库工作的 AI / 协作者的实操指南，动手前先读完。

## 1. 项目概况

通过 ByteBuddy 运行时子类化，为所有已注册的 SlimefunItem 实现 `DistinctiveItem` 接口：把 `canStack` 改为按 `ItemMeta` 的 PersistentDataContainer 与 `customModelData` 判断可堆叠性，使贴图/模型数据不同的物品不再错误堆叠。

- Bukkit 插件名：`SfTextureFixer`（见 `src/main/resources/plugin.yml`）
- 主类：`com.balugaq.stf.SfTextureFixer`
- 依赖（plugin.yml）：`Slimefun（强依赖）`
- Issue 跟踪：<https://github.com/balugaq/SfTextureFixer/issues>

## 2. 技术栈与构建

- **构建系统**：Gradle（Kotlin DSL，`build.gradle.kts` + `gradle/libs.versions.toml`），由 Maven 迁移而来（`pom.xml` 已删除）。
- **Java 版本**：`options.release = 21`（编译 Java 21 字节码），运行环境建议 Java 21+。
- **构建命令**：`./gradlew clean build`（本地可用系统 `gradle clean build --console=plain`）。
- **产物**：`build/libs/SfTextureFixer-<version>.jar`（shadowJar 产物，已注入版本号），`build/libs/` 之外的 `original`/旧 `target/` 文件不可部署。
- **版本号唯一来源**：`gradle.properties` 的 `version=`，`release.yml` 据此打 `v<version>` 标签发版。
- **plugin.yml 占位符**：为 `${version}`，由 `processResources` 的 `expand(...)` 注入，不要手填固定版本号。

## 3. 代码结构

```
├── src/main/java/com/balugaq/stf/
│   ├── ConfigManager.java
│   ├── injectors/  (3 类) — ItemInjector, PluginInjector, Rollback
│   ├── interfaces/  (1 类) — TextureFixed
│   ├── SfTextureFixer.java
```

资源文件：`config.yml`、`plugin.yml`

### 核心模块

- 主类在 `onLoad` 注册 `PluginInjector` 并延迟 1 tick 执行 `injectAll()`（等 Slimefun 注册完成）。
- `injectors/ItemInjector`：用 `new ByteBuddy().subclass(...)` 包装物品并塞回 `Slimefun` 注册表。
- `injectors/PluginInjector`：Slimefun 附属加载后触发注入；附属卸载时调用 `Rollback.rollback(...)` 回滚。
- `ConfigManager`：保留 key 合并的配置加载；配置含 `injects` 列表解析逻辑（当前默认 `config.yml` 只有 `debug`）。
- **风险点**：直接改 Slimefun 全局注册表并在运行时生成子类，升级 Slimefun4 后必须实测 `canStack` 行为与回滚逻辑。

## 4. 依赖与红线

- Slimefun 相关 API 一律通过 `SlimefunAddon` 规范注册；硬依赖写 `depend`，可选联动写 `softdepend`。
- 当前 Gradle 编译依赖：spigot-api 1.17、Slimefun4 2025.1、GuizhanLibPlugin 1.7.6（compileOnly）、ByteBuddy/byte-buddy-agent（implementation）、bstats、Lombok。修改依赖请先更新 `gradle/libs.versions.toml`，不要在 `build.gradle.kts` 里硬写坐标。
- `compileJava.options.release` 与 Lombok 版本（当前 1.18.48）需与构建 JDK 匹配；旧 Lombok（<1.18.36）在高版本 JDK 上会注解处理失效。
- 提交前本地验收至少跑通 `gradle clean build`；不要把 `build/`、`.gradle/`、`run/`、`server/` 等产物提交进 git。
- 本仓库的 CI 包含 `build.yml`、`release.yml`、`test-compatibility.yml`，修改 workflow 后确保 `./gradlew` 前有 `chmod +x gradlew`。

# yj-forum-android

论坛（yjlt）安卓客户端 —— **源码与发布合一仓库**，当前处于重构起步阶段。

## 现状

旧版客户端（Capacitor + Kotlin 原生桥，v2.1.0）已停止维护，源码与发布产物已从主项目中剥离。
本仓库正在搭建**基于 Kotlin + Jetpack Compose + MVI 的新客户端**，已具备可构建的工程骨架与 CI。

> 旧版源码仍可通过主仓库（`yoyo-ouo/yj-forum-ouo`）的 `Android-V2.1.0` 等 tag 找回，仅供查阅。

## 技术栈

| 层 | 选型 |
| --- | --- |
| 语言 / UI | Kotlin 2.5、Jetpack Compose **Foundation + 自研设计系统**（不依赖 material/material3） |
| 架构 | MVI（`UiState` / `UiIntent` / `UiEffect` + `MviViewModel` 基类） |
| 依赖注入 | 手写 `AppContainer`（无 DI 框架，避免注解处理器与 Kotlin 2.5 的兼容问题） |
| 网络 | Retrofit 3 + OkHttp 5 + kotlinx.serialization |
| 构建 | AGP 9.5.3、Gradle 9.9.3、Kotlin 2.5.0、JDK 21，版本目录 `gradle/libs.versions.toml` |
| 最低版本 | minSdk 24 / targetSdk 37 / compileSdk 37.2 |

## 目录规划

```
.
├─ app/                       单模块 Android 工程
│  ├─ build.gradle.kts       签名、版本、构建类型（debug / release）
│  └─ src/main/java/top/crazying/forum/
│     ├─ core/mvi/            MVI 契约与 ViewModel 基类
│     ├─ core/ui/theme/       自研设计系统（颜色 / 排版 / 形状）
│     ├─ core/ui/components/  自研 Compose 组件（Text / Button / Card / TopBar / Spinner / Toast）
│     ├─ data/                Retrofit API、DTO、Repository
│     ├─ di/                  AppContainer（手写依赖注入）
│     ├─ domain/model/        领域模型
│     └─ feature/home/        首页示例（会馆列表）
├─ gradle/libs.versions.toml  依赖版本目录
├─ gradle/wrapper/            Gradle Wrapper（9.9.3）
├─ .github/workflows/         CI 与 tag 发布
└─ docs/                      架构说明
```

后续按功能拆模块（`:core:designsystem`、`:feature:*` 等），当前保持单模块以降低起步成本。

## 约定

- **包名**：沿用 `top.crazying.forum`，保证老用户可覆盖升级。
- **签名**：由维护者本地 keystore 管理，仓库内**不含**任何密钥或证书。
- **发布**：一个版本一个 GitHub Release，tag 只用版本号；安装包作为该 Release 的附件（`.apk`）。
- **版本起点**：从 **v3.0.0**（versionCode 30000）开始——旧版 2.1.0 的 versionCode 是 21000，从 v1.0.0 起会导致 Android 拒绝降级安装。
- **数据源**：论坛站点的下载页与客户端更新检查都由**服务端**读取本仓库的 Releases（客户端只调站点接口，不直连 GitHub）。

## 构建

```bash
# 环境：JDK 21 + Android SDK（platforms;android-37.2 / build-tools;37.0.0）
export JAVA_HOME=/path/to/jdk-21
export ANDROID_HOME=/path/to/Android/Sdk

./gradlew assembleDebug          # 调试包：app/build/outputs/apk/debug/
./gradlew testDebugUnitTest      # 单元测试
./gradlew lintDebug lintRelease  # Lint
./gradlew assembleRelease        # 发布包（需签名环境变量，见下）
./gradlew connectedDebugAndroidTest  # Compose UI 测试（需模拟器/真机）
```

- 调试包默认使用 `http://10.0.2.2:8090/ov2/api/`（模拟器访问宿主机后端），可用 `-PapiBaseUrl=http://127.0.0.1:8091/ov2/api/` 覆盖（配合 `adb reverse tcp:8091 tcp:8090`）；release 固定 `https://www.yjlt.top/ov2/api/`。
- `local.properties` 写 `sdk.dir`（已 gitignore）。
- 发布签名从环境变量读取：`ANDROID_KEYSTORE_PATH` / `ANDROID_KEYSTORE_PASSWORD` / `ANDROID_KEY_ALIAS` / `ANDROID_KEY_PASSWORD`；未配置时生成未签名包。
- 版本号唯一真相源是 `gradle.properties` 的 `appVersionName`，`versionCode` 自动按 `major*10000+minor*100+patch` 派生，CI 用 `-PappVersionName` 覆盖。

## 持续集成

| 工作流 | 触发 | 内容 |
| --- | --- | --- |
| `ci.yml` | push main / PR / 手动 | 单元测试 → Lint → 构建 debug APK，上传产物与报告 |
| `release.yml` | push `v*` tag / 手动 | 校验 tag 与 versionCode ≥ 21001 → 单测 + lintRelease → 签名构建 → `apksigner` 验签 + `aapt2` 校验版本 → 创建 GitHub Release |

发布流程：打附注 tag（`v3.0.0`）并推送；Release 正文优先取 tag 注解。仓库 Secrets 需配置 `ANDROID_KEYSTORE_BASE64`、`ANDROID_KEYSTORE_PASSWORD`、`ANDROID_KEY_ALIAS`、`ANDROID_KEY_PASSWORD`。预发布 tag（`-beta`/`-rc`）的 versionCode 会比同名正式版小 1，保证正式版能覆盖升级。

## 许可

本项目是《罗小黑战记》的非官方同人创作，仅供学习、交流与非商业用途；基于 [CC BY-NC 4.0](LICENSE) 许可证发布。

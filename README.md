# yj-forum-android

论坛（yjlt）安卓客户端 —— **源码与发布合一仓库**，基于 Kotlin + Jetpack Compose 的新客户端。

## 现状

旧版客户端（Capacitor + Kotlin 原生桥，v2.1.0）已停止维护，源码与发布产物已从主项目中剥离。
当前新客户端已覆盖站点的全部核心功能：

- **帖子**：首页（公告/每日一句/热帖榜）、论坛分类流、帖子详情（正文富文本、点赞/收藏/分享/举报/删除、评论与回复、游标翻页）、发帖编辑器（标题/分类/空间/图片/定时发布/自动草稿）、草稿箱。
- **会馆**：列表、详情（公告/分类筛选/帖子流）、简介、馆长、成员、入馆申请/进度/撤回、会馆内发帖。
- **期刊**：列表、详情（目录/原生富文本）、投稿（新建/编辑/撤回）、我的投稿。
- **社区**：搜索（帖子/用户/文章/角色 + 热词/联想）、用户主页（资料/统计/关注/帖子/评论/收藏/角色）、关注/粉丝/共同关注、消息中心（点赞/评论/提及/系统/私信）、世界频道（全屏聊天）。
- **角色设定**：我的角色、角色卡详情、完整编辑器（草稿/发布/图片/能力/语录/会馆）、批量创建与格式规则。
- **站点**：反馈中心/提交反馈、指南、更新日志、文章列表/详情、服务条款/隐私政策、账号安全（邮箱验证/换绑/注销）、关于与更新检查。

移动端本地化取舍（下载页、年份换算、RSS/OAuth 等站点专属页省略）见 [docs/feature-parity.md](docs/feature-parity.md)。

> 旧版源码仍可通过主仓库（`yoyo-ouo/yj-forum-ouo`）的 `Android-V2.1.0` 等 tag 找回，仅供查阅。

## 技术栈

| 层 | 选型 |
| --- | --- |
| 语言 / UI | Kotlin 2.5、Jetpack Compose **Foundation + 自研设计系统**（不依赖 material/material3） |
| 架构 | 页面级 Compose 状态持有 + 现有 MVI 基类；手写 `AppContainer` 注入仓库 |
| 依赖注入 | 手写 `AppContainer`（无 DI 框架，避免注解处理器与 Kotlin 2.5 的兼容问题） |
| 网络 | Retrofit 3 + OkHttp 5 + kotlinx.serialization；持久化 CookieJar + CSRF Origin 拦截器 |
| 导航 / 图片 / 存储 | Navigation Compose 2.10、Coil 3.6、DataStore Preferences |
| 富文本 | jsoup 解析 HTML，原生 Compose 渲染；引用卡使用 `/embeds` 静态卡片 |
| 构建 | AGP 9.5.3、Gradle 9.9.3、Kotlin 2.5.0、JDK 21，版本目录 `gradle/libs.versions.toml` |
| 最低版本 | minSdk 24 / targetSdk 37 / compileSdk 37.2 |

## 目录规划

```
.
├─ app/                       单模块 Android 工程
│  ├─ build.gradle.kts       签名、版本、构建类型（debug / release）
│  └─ src/main/java/top/crazying/forum/
│     ├─ core/mvi/            MVI 契约与 ViewModel 基类
│     ├─ core/net/            ApiClient / CookieJar / Origin / 零 PoW / 错误映射
│     ├─ core/prefs/          DataStore 偏好（主题、条款版本）
│     ├─ core/ui/theme/       自研设计系统（颜色 / 排版 / 形状 / 期刊宋体）
│     ├─ core/ui/components/  自研组件（按钮 / 输入框 / 头像 / 底栏 / Toast / 弹窗 / 下拉刷新 / 图标）
│     ├─ core/util/           颜色、时间、数字、媒体 URL 工具
│     ├─ data/                ForumApi、DTO、Repository（帖子 / 社交 / 信息流 / 站点 / 消息 / 世界 / 角色 / 认证 / 用户 / 更新）
│     ├─ di/                  AppContainer（手写依赖注入）
│     ├─ ui/                  AppRoot（条款门 → 登录门 → 主壳）
│     └─ feature/             帖子(首页/论坛/详情/发帖) / 会馆 / 期刊 / 文章 / 搜索 / 用户 / 消息 / 世界 / 角色 / 站点 / 个人 / 设置 / 更新
├─ gradle/libs.versions.toml  依赖版本目录
├─ gradle/wrapper/            Gradle Wrapper（9.9.3）
├─ .github/workflows/         CI 与 tag 发布
└─ docs/                      架构说明、页面契约、Web→App 功能对照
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

- 调试包默认使用 `http://10.0.2.2:8090/ov2/api/`（模拟器访问宿主机后端），可用 `-PapiBaseUrl=http://127.0.0.1:8090/ov2/api/` 覆盖（配合 `adb reverse tcp:8090 tcp:8090`）；release 固定 `https://www.yjlt.top/ov2/api/`。
- **零 PoW**：构建时用 `-PaltchaAppSecret=<与服务端 ALTCHA_APP_SECRET 一致的值>` 注入 `BuildConfig.ALTCHA_APP_SECRET`；未注入时登录/注册会提示人机验证不可用。本地服务端需同时设置 `ALTCHA_ENABLED=true`、`ALTCHA_HMAC_KEY` 与 `ALTCHA_APP_SECRET`。
- 本地联调示例：

```bash
adb reverse tcp:8090 tcp:8090
./gradlew installDebug -PapiBaseUrl=http://127.0.0.1:8090/ov2/api/ -PaltchaAppSecret="$ALTCHA_APP_SECRET"
```
- `local.properties` 写 `sdk.dir`（已 gitignore）。
- 发布签名从环境变量读取：`ANDROID_KEYSTORE_PATH` / `ANDROID_KEYSTORE_PASSWORD` / `ANDROID_KEY_ALIAS` / `ANDROID_KEY_PASSWORD`；未配置时生成未签名包。
- 版本号唯一真相源是 `gradle.properties` 的 `appVersionName`，`versionCode` 自动按 `major*10000+minor*100+patch` 派生，CI 用 `-PappVersionName` 覆盖。

## 验证

- `./gradlew testDebugUnitTest lintDebug lintRelease assembleDebug assembleRelease` 全量通过；
- Lint **0 error / 0 warning**；单元测试覆盖 MVI 基类、关键 DTO 解析与格式工具；
- `assembleRelease` 通过 R8 与 lintVital（本地未配置签名时产出未签名包，CI 发版会签名）；
- 已启用 core library desugaring（minSdk 24 可用 `java.time`），并保留 `yjlt://posts/<id>` 深链。

## 持续集成

| 工作流 | 触发 | 内容 |
| --- | --- | --- |
| `ci.yml` | push main / PR / 手动 | 单元测试 → Lint → 构建 debug APK，上传产物与报告 |
| `release.yml` | push `v*` tag / 手动 | 校验 tag 与 versionCode ≥ 21001 → 单测 + lintRelease → 签名构建 → `apksigner` 验签 + `aapt2` 校验版本 → 创建 GitHub Release |

发布流程：打附注 tag（`v3.0.0`）并推送；Release 正文优先取 tag 注解。仓库 Secrets 需配置 `ANDROID_KEYSTORE_BASE64`、`ANDROID_KEYSTORE_PASSWORD`、`ANDROID_KEY_ALIAS`、`ANDROID_KEY_PASSWORD`。预发布 tag（`-beta`/`-rc`）的 versionCode 会比同名正式版小 1，保证正式版能覆盖升级。

## 许可

本项目是《罗小黑战记》的非官方同人创作，仅供学习、交流与非商业用途；基于 [CC BY-NC 4.0](LICENSE) 许可证发布。

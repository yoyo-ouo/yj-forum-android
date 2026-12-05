# 架构说明

## 选型

| 层 | 选型 | 说明 |
| --- | --- | --- |
| UI | Jetpack Compose **Foundation + UI**，**自研设计系统** | 不依赖 material / material3；主题、排版、组件均在 `core/ui` 自建 |
| 架构 | 页面级 Compose 状态持有 + MVI 基类 | 复杂页面用 `remember`/状态持有者；`core/mvi` 保留给需要 ViewModel 的页面 |
| DI | 手写 `AppContainer` | 无注解处理器依赖；Application 持有，`CompositionLocal` 下发 |
| 网络 | Retrofit 3 + OkHttp 5 + kotlinx.serialization | 基址 `BuildConfig.API_BASE_URL`；持久化 CookieJar + CSRF Origin 拦截器 |
| 导航 / 图片 / 存储 | Navigation Compose / Coil 3 / DataStore | 根门用状态切换，主壳内用 `NavHost` |
| 富文本 | jsoup + 原生 Compose | 期刊正文 HTML 渲染；`/embeds` 引用卡静态展示 |
| 异步 | Coroutines + Flow | `StateFlow` 驱动 UI，`Channel` 驱动副作用 |
| 构建 | AGP 9.5.3 / Gradle 9.9.3 / Kotlin 2.5 / JDK 21 | compileSdk 37.2、targetSdk 37、minSdk 24 |

## 设计系统

自研设计系统位于 `core/ui`，不引入 Material 依赖：

- `theme/Theme.kt`：`YjColors`（亮/暗）、`YjTypography`、`YjJournalTypography`（期刊宋体）、`YjShapes`、`YjSpacing`、`YjSizes`、`YjMotion`，通过 `CompositionLocal` 下发，`YjTheme(mode)` 包裹应用。
- `components/`：`YjText`、`YjButton`（按压/加载）、`YjTextField`、`YjAvatar`/`YjGuildLogo`（Coil）、`YjBottomBar`（56dp + 44dp 齐平加号）、`YjToastHost`、`YjConfirmDialog`、`YjBottomSheet`、`YjPullRefresh`、自绘 `YjIcon`。
- 视觉：扁平、克制、无渐变/无高光；卡片无描边/阴影，只用页面底色 / 卡片 / 输入与浮层三档色差分层。
- 交互反馈自实现：`MutableInteractionSource` + `collectIsPressedAsState`，不使用 ripple。
- 色板对齐 Web `tokens.css`：日间 `#D8E6E4` 底、`#6A8C89` 主色；夜间 `#325A64` 底、`#84A8B9` 主色。

## 分层与数据流

```
AppRoot（条款门 / 登录门）
   └─ MainShell（NavHost + 底栏）
        └─ Feature Screen ──▶ Repository ──▶ Retrofit ──▶ /ov2/api
                              ▲
                         CookieJar / OriginInterceptor / ZeroPowCaptcha
```

- `AppRoot` 监听 `AppPreferences.termsVersion` 与 `AuthRepository.state`，未接受条款走授权门，未登录走认证页，已登录进主壳。
- 页面通过 `AppContainer` 暴露的仓库发请求；错误统一由 `apiCall` 转成 `ApiException`，UI 用服务端 `message` 或本地兜底文案展示。
- 帖子/期刊/文章列表用 `YjPullRefresh` + `LazyColumn`，分页/去重/自动加载在页面状态持有者内完成。

## 目录

```
core/mvi/          UiState / UiIntent / UiEffect / MviViewModel（保留）
core/net/          ApiClient / PersistentCookieJar / OriginInterceptor / ZeroPowCaptcha / ApiException
core/prefs/        AppPreferences（DataStore：主题、条款版本）
core/ui/theme/     自研设计系统
core/ui/components/ 自研 Compose 组件
core/util/         颜色 / 时间 / 数字 / 媒体 URL
ui/                AppRoot（条款门 → 登录门 → 主壳）
di/                AppContainer（手写依赖容器）
data/remote/       ForumApi + dto/
data/repository/   Auth / Content / User / Release
feature/           gate / auth / shell / posts / guilds / newspaper / articles / profile / update
```

## 关键决策

1. **自研 UI**：不引入 material / material3，避免设计语言绑定；组件全部基于 Compose Foundation。
2. **手写 DI**：Hilt 2.61 的处理器尚不支持 Kotlin 2.5 元数据（最大 2.4）；用 `AppContainer` + ViewModel 工厂替代，保持最新 Kotlin。
3. **单模块起步**：先保证构建与 CI 稳定，后续再按 feature 拆模块。
4. **错误码优先**：仓库层把 HTTP 错误与 `success=false` 统一转为 `ApiException`（带 `httpStatus` / `code` / `message`），UI 按 `code` 分支、按 `message` 提示。
5. **零 PoW 通道**：移动端不自算 ALTCHA，走 `/captcha/app/challenge` + HMAC 换 grant；`ALTCHA_APP_SECRET` 由 `-PaltchaAppSecret` 注入，服务端与 APK 必须一致。
6. **会话与 CSRF**：HttpOnly `forum_session` 由持久化 CookieJar 保存；所有非 GET 请求由拦截器补同源 `Origin`/`Referer`，否则服务端 403。
7. **更新链路**：更新检查走站点 `/ov2/api/downloads/check`，下载走 `/downloads/mirror/android/<filename>`，不直连 GitHub。
8. **包名与签名**：沿用 `top.crazying.forum` 与现有 keystore；debug 变体后缀 `.debug`。
9. **版本号**：`appVersionName` 唯一真相源，`versionCode = major*10000+minor*100+patch`；发布 tag 不得低于旧版 2.1.0。
7. **包名与签名**：沿用 `top.crazying.forum` 与现有 keystore；debug 变体后缀 `.debug`。
8. **版本号**：`appVersionName` 唯一真相源，`versionCode = major*10000+minor*100+patch`；发布 tag 不得低于旧版 2.1.0。

## 待完善

- 离线缓存（Room）与弱网缓存策略。
- Compose UI 测试（androidTest）与真机冒烟纳入 CI。
- 帖子/文章详情、搜索、消息中心、世界频道等后续页面。
- 按功能拆 Gradle 模块（`:core:designsystem`、`:feature:*`）。

## 构建与发布

见根 `README.md` 的「构建」「持续集成」两节。

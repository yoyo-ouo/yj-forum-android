# 架构说明

## 选型

| 层 | 选型 | 说明 |
| --- | --- | --- |
| UI | Jetpack Compose **Foundation + UI**，**自研设计系统** | 不依赖 material / material3；主题、排版、组件均在 `core/ui` 自建 |
| 架构 | MVI | `UiState`（状态）/ `UiIntent`（意图）/ `UiEffect`（一次性副作用） |
| DI | 手写 `AppContainer` | 无注解处理器依赖；Application 持有，ViewModel 工厂注入 |
| 网络 | Retrofit 3 + OkHttp 5 + kotlinx.serialization | 基址 `BuildConfig.API_BASE_URL` |
| 异步 | Coroutines + Flow | `StateFlow` 驱动 UI，`Channel` 驱动副作用 |
| 构建 | AGP 9.5.3 / Gradle 9.9.3 / Kotlin 2.5 / JDK 21 | compileSdk 37.2、targetSdk 37、minSdk 24 |

## 设计系统

自研设计系统位于 `core/ui`，不引入 Material 依赖：

- `theme/Theme.kt`：`YjColors`（亮/暗）、`YjTypography`、`YjShapes`，通过 `CompositionLocal` 下发，`YjDesign` 统一访问，`YjTheme` 包裹应用。
- `components/YjComponents.kt`：`YjText`（BasicText 封装）、`YjButton`、`YjTextButton`、`YjCard`、`YjTopBar`、`YjSpinner`（Canvas 自绘）、`YjToast`。
- 交互反馈自实现：`MutableInteractionSource` + `collectIsPressedAsState`，不使用 ripple。
- 色板基线（实测 WCAG）：日间 `textSecondary=#4E6B68`（≥4.5）、`primary=#3F5F5C`（对背景 ≥6.5）；夜间 `textSecondary=#B4CCD3`、`primary=#9FC9C5`（≥9）。

## 分层与数据流

```
Compose UI ──onIntent──▶ ViewModel(MVI) ──▶ Repository ──▶ Retrofit ──▶ /ov2/api
     ▲                        │
     └──── StateFlow ────────┘   + Channel<Effect>（Toast / 导航）
```

- UI 只读 `StateFlow`，不直接发请求；所有交互抽象为 `HomeIntent`。
- `MviViewModel` 统一提供 `setState` / `emitEffect` / `onIntent`，后续页面直接复用。
- 仓库返回 `Result<T>`，错误在 ViewModel 转成 `errorMessage` 与提示副作用。

## 目录

```
core/mvi/          UiState / UiIntent / UiEffect / MviViewModel
core/ui/theme/     自研设计系统（颜色/排版/形状）
core/ui/components/ 自研 Compose 组件
data/remote/       ForumApi（Retrofit）+ dto/
data/repository/   GuildRepository 接口与实现
domain/model/      Guild 等领域模型
di/                AppContainer（手写依赖容器）
feature/home/      HomeContract + HomeViewModel + HomeScreen
```

## 关键决策

1. **自研 UI**：不引入 material / material3，避免设计语言绑定；组件全部基于 Compose Foundation。
2. **手写 DI**：Hilt 2.61 的处理器尚不支持 Kotlin 2.5 元数据（最大 2.4）；用 `AppContainer` + ViewModel 工厂替代，保持最新 Kotlin。
3. **单模块起步**：先保证构建与 CI 稳定，后续再按 feature 拆模块。
4. **错误码优先**：`/downloads/*` 与 `/guilds` 均返回稳定 `code`/`message`；仓库层把 `success=false` 转为 `GuildLoadException`，UI 映射为 `HomeError` 枚举并用本地文案展示，不暴露异常原文。
5. **零 PoW 通道**：移动端不自算 ALTCHA；后续接入 `/captcha/app/*`，失败回退由服务端下发开关决定。
6. **更新链路**：更新检查走站点 `/ov2/api/downloads/check`，不直连 GitHub。
7. **包名与签名**：沿用 `top.crazying.forum` 与现有 keystore；debug 变体后缀 `.debug`。
8. **版本号**：`appVersionName` 唯一真相源，`versionCode = major*10000+minor*100+patch`；发布 tag 不得低于旧版 2.1.0。

## 待完善

- 导航（多页面）与 Tab 壳层；分页加载与下拉刷新。
- 登录态（HttpOnly Cookie）在原生 HTTP 客户端的持久化（已关闭备份与换机迁移，避免会话被带走）。
- 写接口的同源 `Origin`/`Referer` 与 CSRF 约定。
- 离线缓存（Room）与图片加载（Coil）。
- Compose UI 测试（androidTest）与模拟器冒烟纳入 CI。

## 构建与发布

见根 `README.md` 的「构建」「持续集成」两节。

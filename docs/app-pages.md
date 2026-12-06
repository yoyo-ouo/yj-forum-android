# App 页面架构与开发契约

> 本文件是「把 Web 全部功能移植到安卓客户端」的页面层级设计 + 共享层契约。
> 并行开发时，**共享层已冻结**，各 feature 只在自己的目录内新增文件。

## 1. 页面层级（最终导航）

底部导航保持既有「4 tab + 中间发布」：`帖子 / 会馆 / + / 期刊 / 个人`。

```
AppRoot
├─ TermsScreen（首次启动协议门）
├─ AuthScreen（未登录门）
└─ MainShell（已登录）
   ├─ main/posts            首页 = 推荐（随机帖 + 榜单）+ 论坛（分类 + 帖子流）
   │    顶栏：头像 / 搜索入口 / 世界频道 / 消息铃铛
   ├─ main/guilds           会馆列表（已有）
   ├─ main/journal          期刊列表（已有）
   ├─ main/profile          我的（个人主页 + 我的内容 + 设置入口）
   │
   ├─ search                搜索（帖子/用户/文章/角色 + 热词 + 历史）
   ├─ post/{id}             帖子详情（正文 + 评论 + 点赞/收藏/分享/举报/删除）
   ├─ compose?draft={id}    发帖 / 继续草稿
   ├─ drafts                 草稿箱
   ├─ article/{id}          文章详情
   ├─ articles              文章列表
   ├─ user/{id}             用户主页（他人 / 自己）
   ├─ relations/{id}?tab=   following / followers / mutual 列表
   ├─ messages              消息中心（全部/点赞/评论/提及/系统/私信）
   ├─ messages/chat         管理团队私信
   ├─ world                 世界频道（全屏聊天）
   ├─ guild/{slug}/intro    会馆简介
   ├─ guild/{slug}/leader   会馆长
   ├─ guild/{slug}/members  会馆成员
   ├─ journal/{id}          期刊详情（已有）
   ├─ journal/submit?id=    论坛报投稿（新建 / 编辑 / 撤回）
   ├─ journal/mine          我的投稿
   ├─ characters            我的角色设定
   ├─ character/{id}        角色卡详情
   ├─ character/{id}/edit   角色卡编辑（草稿 / 发布）
   ├─ character/batch       批量创建（粘贴 → 预览 → 创建）
   ├─ character/batch/rules 批量格式说明
   ├─ feedback              反馈列表
   ├─ feedback/submit       提交反馈
   ├─ guides                指南目录
   ├─ guide/{id}            指南详情
   ├─ changelogs            更新日志
   ├─ settings              设置（已有）
   ├─ settings/account      编辑资料（已有）
   ├─ settings/theme        主题（已有）
   ├─ settings/update       更新（已有）
   ├─ settings/about        关于（已有）
   └─ settings/security     账号安全（邮箱验证/换绑/注销）
```

移动端取舍：下载页、年份转换器、RSS / OAuth / GoTo / QQ 跳转等站点专属页不做；
保留「关于」里的更新检查。

## 2. 共享层（已冻结，禁止修改）

### 2.1 DTO（`data/remote/dto/`）

- `PostDetailDtos.kt`：`PostDto` / `CommentDto` / `ReplyItemDto` / `PostDetailResponse` /
  `CommentsResponse` / `CreateCommentRequest` / `CommentMutationResponse` / `LikeResponse` / `FavoriteResponse`
- `PostWriteDtos.kt`：`CreatePostRequest` / `CreatePostResponse` / `PostDraftItemDto` / `PostDraftDto` /
  `DraftListResponse` / `DraftResponse` / `SaveDraftRequest` / `DraftSaveResponse` / `DraftCreateResponse` / `PublishDraftResponse`
- `UserExtraDtos.kt`：`UserBriefDto` / `UserPostsResponse` / `UserCommentsResponse` / `UserFavoritesResponse` /
  `FollowListResponse` / `RepliesResponse` / `ToggleFollowResponse` / `EmailCodeConfirmRequest` /
  `EmailChangeNewRequest` / `DeleteAccountRequest`
- `GuildFeedDtos.kt`：`GuildMemberDto` / `GuildMembersResponse` / `GuildIntroSummaryDto` / `GuildIntroResponse` /
  `GuildSummaryDto` / `GuildLeaderResponse` / `GuildLeaderInfoDto` / `GuildFeedResponse` /
  `GlobalFeedResponse` / `ArticleDto` / `ArticleDetailResponse` / `ArticleSearchItemDto` / `ArticleSearchResponse`
- `SearchDtos.kt`：`SearchKeywordDto` / `SearchResponse` / `SearchHotResponse` / `SearchSuggestResponse`
- `MessageDtos.kt`：`MessageActorDto` / `LikeMessageDto` / `CommentMessageDto` / `MentionMessageDto` /
  `SystemMessageDto` / `MessageSummaryResponse` / `MessagesPageResponse` / `CommentsMessagesResponse` /
  `MentionsMessagesResponse` / `SystemMessagesResponse` / `AllMessagesResponse` / `ChatMessageDto` /
  `ChatListResponse` / `SendChatRequest` / `SendChatResponse` / `MarkReadRequest`
- `WorldDtos.kt`：`WorldParentDto` / `WorldMessageDto` / `WorldListResponse` / `WorldSendRequest` / `WorldSendResponse`
- `CharacterDtos.kt`：`CharacterAbilityDto` / `CharacterGuildRefDto` / `CharacterQuoteInputDto` /
  `CharacterPayloadDto` / `CharacterQuoteDto` / `CharacterSheetDto` / `CharacterListResponse` /
  `CharacterDetailResponse` / `CharacterQuotaDto` / `CharacterQuotaResponse` / `CharacterDraftResponse` /
  `CharacterLikeResponse` / `CharacterBatchItemDto` / `CharacterBatchErrorDto` /
  `CharacterBatchPreviewResponse` / `CharacterBatchCreatedDto` / `CharacterBatchCreateResponse` / `CharacterBatchRequest`
- `SiteDtos.kt`：榜单、指南、更新日志、反馈、站点配置、每日一句全部 DTO
- `NewspaperExtraDtos.kt`：`NewspaperSubmissionDto` / `NewspaperSubmissionListResponse` /
  `NewspaperSubmissionDetailResponse` / `CreateSubmissionRequest` / `CreateSubmissionResponse` / `MediaUploadResponse`

已有 DTO（不要重复定义）：`PostItemDto` / `FeedItemDto` / `ArticleListResponse` / `GuildItemDto` /
`GuildDetailResponse` / `GuildPostsResponse` / `NewspaperIssueDto` / `UserDto` / `UserProfileResponse` /
`SignInResponse` / `BasicResponse` / `GuildBriefDto` / `GuildMembershipDto`。

### 2.2 Repository（`data/repository/`，全部已挂到 `AppContainer`）

```kotlin
container.postRepository        // 帖子列表/详情/评论/点赞/收藏/发帖/草稿
container.socialRepository      // 用户帖子/评论/收藏/关注/粉丝/共同/我的回复/点赞/搜索
container.feedRepository        // 全局 feed / 会馆 feed / 会馆成员/简介/馆长 / 文章 / 榜单
container.siteRepository        // 站点配置/每日一句/指南/更新日志/反馈/投稿/图片上传
container.messageRepository     // 消息中心 + 私信
container.worldRepository       // 世界频道
container.characterRepository   // 角色设定卡
container.userRepository        // me / profile / 签到 / 改资料 / 头像
container.authRepository        // 登录态 SessionState / 登录/注册/退出
container.contentRepository     // 旧：随机帖 / 会馆 / 期刊 / 文章列表 / embeds
container.releaseRepository     // 更新检查
container.toast / container.prefs / container.captcha
```

常用方法（完整签名可直接读文件）：

```kotlin
postRepository.list(page, pageSize = 20, category?): PostsPageResponse
postRepository.detail(id): PostDetailResponse
postRepository.comments(id, limit = 50, beforeId?): CommentsResponse
postRepository.createComment(postId, contentHtml, parentId?): CommentDto   // 自动带 grant
postRepository.likePost(id): Pair<Boolean, Int>
postRepository.favoritePost(id): Boolean
postRepository.deletePost(id)
postRepository.likeComment(id): Pair<Boolean, Int>
postRepository.deleteComment(id)
postRepository.createPost(title, contentHtml, category, guildUuid?, publishedAt?): CreatePostResponse
postRepository.drafts() / createDraft() / draft(id) / saveDraft(id, req) / publishDraft(id, req) / deleteDraft(id)

socialRepository.userPosts(id, page) / userComments(id, page) / userFavorites(id, page)
socialRepository.following(id, page) / followers(id, page) / mutual(id, page)
socialRepository.toggleFollow(id): Boolean
socialRepository.myReplies(page) / myLikes(cursor?)
socialRepository.search(keyword, type = "both", page) / hotSearches() / suggest(keyword)

feedRepository.globalFeed(space, guildId?, category?, page)
feedRepository.guildFeed(slug, page, category?) / guildMembers(slug, page) / guildIntro(slug) / guildLeader(slug)
feedRepository.articleDetail(id) / randomArticles(limit) / searchArticles(k, page) / rankings(limit)

siteRepository.siteConfig() / dailyQuote() / guides() / guideDetail(id)
siteRepository.changelogs(page) / changelogDetail(id)
siteRepository.bugReports(status?, page) / bugReportStats() / bugReportDetail(id) / reportBug(req)
siteRepository.mySubmissions(page) / mySubmission(id) / createSubmission(req) / updateSubmission(id, req) / withdrawSubmission(id)
siteRepository.uploadMedia(file, mimeType, scene = "post_image"): MediaUploadResponse

messageRepository.summary() / all(...) / likes(cursor?) / comments(cursor?) / mentions(cursor?) / system(cursor?)
messageRepository.chat(cursor?) / sendChat(contentHtml) / markChatRead() / markRead(category, lastReadAt)

worldRepository.messages(beforeId?, afterId?, limit = 50) / send(contentHtml, parentId?)

characterRepository.mine() / byUser(userId) / search(k, page) / quota() / create() / detail(id)
characterRepository.saveDraft(id, payload) / discardDraft(id) / publish(id, payload) / like(id) / delete(id)
characterRepository.batchPreview(content) / batchCreate(content, token) / promptSeen()
```

### 2.3 写接口的人机验证

评论、反馈、投稿需要 ALTCHA。`PostRepository.createComment` 已自动取 grant；
反馈/投稿请 `container.captcha.grantOrNull()` 后把 `grant` 放进请求或 `ReportBugRequest`。
发帖**不需要**验证码。

## 3. UI 规范（自研设计系统，无 material）

### 3.1 主题

```kotlin
YjDesign.colors.{background, surface, surfaceAlt, surfaceInput, primary, primaryPressed, primarySoft,
  onPrimary, textPrimary, textSecondary, textTertiary, danger, success, warning, divider, overlay, guildFallback}
YjDesign.typography.{display, title, headline, subtitle, body, bodyStrong, caption, label, button}
YjDesign.journal.{masthead, issueNo, articleTitle, tocTitle, byline}
YjDesign.shapes.{card, cardSmall, input, button, sheet, pill}
YjSpacing.{xs, sm, md, lg, xl, xxl, xxxl}   // 4/8/12/16/20/24/32 dp
YjSizes.{topBarHeight, bottomBarHeight, plusButton, touchTarget, cardRadius, avatarSm, avatarMd, avatarLg}
```

硬规则：**禁止 material / material3 / material-icons**；不要白边/白 ring 高亮；
层级用背景色差、圆角、低透明度品牌色表达。

### 3.2 组件（`core/ui/components/`）

```kotlin
YjText(text, modifier, style, color, maxLines, overflow, textAlign)
YjCard(modifier, background) { ColumnScope }
YjChip(text, modifier, background, contentColor)
YjDivider(modifier)
YjSectionTitle(text, modifier, trailing: (@Composable RowScope.() -> Unit)?)
YjButton(text, onClick, modifier, enabled, loading, variant: YjButtonVariant = Primary|Secondary|Ghost|Danger)
YjTextButton(text, onClick, modifier, enabled, color)
YjIconButton(type, onClick, modifier, contentDescription, tint, background, enabled)
YjAvatar(url, name, modifier, size, background)
YjGuildLogo(url, name, colorHex, modifier, size)
YjTopBar(title, modifier, leading: (@Composable () -> Unit)?, actions: (@Composable RowScope.() -> Unit)?, action: (@Composable () -> Unit)?, showDivider)
YjEmpty(text, modifier, action: (@Composable () -> Unit)?)
YjSkeleton(modifier, height)
YjSpinner(modifier, contentDescription, size, strokeWidth)
YjPullRefresh(refreshing, onRefresh, modifier) { BoxScope }
YjConfirmDialog(visible, title, message, confirmText, cancelText, onConfirm, onDismiss, confirmDanger, dismissible)
YjBottomSheet(visible, onDismiss) { ColumnScope }
YjSheetAction(title, subtitle, danger, onClick)
YjTextField(value, onValueChange, modifier, label, placeholder, leadingIcon, trailing, singleLine, minLines, maxLines, enabled, password, keyboardType, imeAction, error, counter)
YjIcon(type, modifier, size, color, strokeWidth)
```

可用图标：`Search, Mail, Back, Menu, Plus, Post, Guild, Journal, Profile, Dots, Eye, Like, Comment, Flag,
Check, Close, ChevronRight, ChevronDown, Sun, Moon, System, Download, External, Calendar, Clock, Edit,
Logout, Lock, Bookmark, Share, World, Send, Image`。

### 3.3 正文渲染

`feature/newspaper/RichText.kt` 的 `RichText(html, contentRepository = container.contentRepository, modifier)` 支持 HTML；
帖子/评论/文章/指南/期刊正文统一用它，**不要自写 HTML 解析器**。

### 3.4 工具

```kotlin
resolveMediaUrl(raw) / guildLogoUrl(id, hasLogo)   // 头像/图片 URL
timeAgo(raw) / formatDate(raw) / formatDateCn(raw) / formatCount(n) / formatSize(bytes) / formatRelativeDay(raw)
parseHexColor(raw, fallback)
```

## 4. 页面范式

1. 根容器：`Box(Modifier.fillMaxSize().background(YjDesign.colors.background).statusBarsPadding())`。
2. 二级页顶部用 `YjTopBar(title, leading = { YjIconButton(YjIconType.Back, onBack, contentDescription = "返回") })`。
3. 列表用 `LazyColumn`，底部加 `navigationBars` padding；分页用「接近末尾触发 loadMore」。
4. 登录态：`container.authRepository.state.collectAsState()` → `SessionState.LoggedIn.user`；
   未登录时写操作提示「请先登录」并返回（本 App 的登录门保证进主壳已登录）。
5. 状态管理二选一：
   - 简单页：`remember { XxxState(container, scope) }` + `mutableStateOf`（参考 `PostsState`）；
   - 复杂页：`androidx.lifecycle.viewmodel.compose.viewModel` + `MviViewModel`（参考 `core/mvi`）。
   两种都必须处理：loading / empty / error / retry。
6. 所有网络异常取 `error.userMessage()`（`feature/posts/PostsModels.kt` 或同款扩展），toast 统一 `container.toast.error(...)`。
7. 可点击元素必须有 `contentDescription`（Lint 0 warning 要求）。
8. 不写 `@OptIn(ExperimentalMaterial3Api::class)` 之类——没有 material。

## 5. 并行开发的目录边界

| 负责域 | 目录/文件 |
|---|---|
| 帖子详情 | `feature/postdetail/**` |
| 发帖/草稿 | `feature/compose/**` |
| 搜索/用户 | `feature/search/**`、`feature/users/**` |
| 消息/世界 | `feature/messages/**`、`feature/world/**` |
| 角色卡 | `feature/characters/**` |
| 会馆子页/文章/投稿/站点页 | `feature/guilds/GuildIntroScreen.kt`、`GuildLeaderScreen.kt`、`GuildMembersScreen.kt`、`feature/articles/ArticleDetailScreen.kt`、`ArticleListScreen.kt`、`feature/newspaper/JournalSubmitScreen.kt`、`MySubmissionsScreen.kt`、`feature/site/**` |

**禁止修改**：`data/**`、`core/**`、`di/**`、`feature/shell/**`、`ui/**`、`AndroidManifest.xml`、`build.gradle.kts`、
`gradle/**`、其他域的目录。

## 6. 构建与验证

```bash
export JAVA_HOME=/home/yoyo/.jdks/jbr-21.0.11
cd yj-forum-android
./gradlew compileDebugKotlin
./gradlew lintDebug testDebugUnitTest
```

主仓库（合并后）会用同一命令验收。

## 7. 设计意图（用户视角）

主要用户：在手机上刷论坛的成员。进入 App 后 3 秒内要能：
1）看到值得读的帖子/公告；2）一步进会馆或期刊；3）随时发帖/评论；4）看到谁赞了我、谁回复了我。
因此所有首屏都要先出骨架再出内容，错误态必须可重试，任何写操作都要有即时反馈。

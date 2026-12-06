# Web → Android 功能对照

> 功能源：`yj-forum-ouo/web`；接口源：`yj-forum-ouo/server`（`/ov2/api`）。
> 目标不是像素级复刻，而是把每个用户任务映射到符合手机操作习惯的页面。

## 1. 导航结构

```
底部：帖子 / 会馆 / ＋发布 / 期刊 / 个人
帖子页顶栏：我的主页 / 搜索 / 消息（未读红点）
帖子页子页：推荐（门户+热榜）/ 论坛（分类流）/ 会馆（分馆流）/ 期刊 / 文章
帖子页右侧「三条杠」→ 功能导航（世界频道、消息、会馆、论坛报、文章、投稿、我的角色、指南、反馈、更新日志、关于）
```

## 2. 功能对照

| Web 页面 / 能力 | Android 实现 | 状态 |
|---|---|---|
| `/` 首页（公告/每日一句/推荐/榜单） | 帖子 → 推荐：公告条、每日一句、热帖榜、随机帖子流 | 已实现 |
| `/forum` 论坛（空间+分类+混合流） | 帖子 → 论坛：公共分类筛选 + 帖子流 | 已实现（会馆流在「会馆」子页） |
| `/posts` 全部帖子 | 帖子 → 论坛（全部分类） | 已实现 |
| `/post/[id]` 帖子详情 | `post/{id}`：正文/点赞/收藏/分享/举报/删除 + 评论（回复、点赞、删除、游标翻页） | 已实现 |
| `/post/create` 发帖 | `compose`：标题/分类/空间/正文/图片/定时发布/自动草稿/发布 | 已实现 |
| 草稿箱（个人页草稿 Tab） | `drafts`：列表/继续编辑/删除 | 已实现 |
| `/articles`、`/article/[id]` | `articles`、`article/{id}` | 已实现 |
| `/huiguan/[slug]` 会馆详情 | `guild/{slug}`：信息/加入/馆长/公告/分类/帖子流 | 已实现 |
| `/huiguan/[slug]/intro|leader|members` | `guild/{slug}/intro|leader|members` | 已实现 |
| 入馆申请/进度/撤回 | `guild/{slug}/join`、`guild/{slug}/progress` | 已实现 |
| `/newspaper`、`/newspaper/[id]` | 期刊 Tab、`journal/{id}` | 已实现 |
| `/newspaper/submit` 投稿 | `journal/submit`（新建/编辑/撤回） | 已实现 |
| 我的投稿（个人页） | `journal/mine` | 已实现 |
| `/messages` 消息中心（六类+私信） | `messages`、`messages/chat` | 已实现 |
| 世界频道（Web 浮窗） | `world` 全屏聊天（轮询增量） | 已实现 |
| `/search` 搜索 | `search`：帖子/用户/文章/角色 + 热词/联想/历史 | 已实现 |
| `/users/[id]` 用户主页 | `user/{id}`：资料/统计/关注/帖子/评论/收藏/角色 | 已实现 |
| 关注/粉丝/共同关注 | `relations/{id}?tab=` | 已实现 |
| `/character/[id]` 角色卡 | `character/{id}` | 已实现 |
| 角色编辑器（个人页弹层） | `character/{id}/edit`（草稿/发布/图片/能力/语录） | 已实现 |
| `/character/batch`、规则 | `character/batch`、`character/batch/rules` | 已实现 |
| `/feedback`、`/feedback/submit` | `feedback`、`feedback/submit` | 已实现 |
| `/guide`、`/changelog` | `guides`、`guide/{id}`、`changelogs` | 已实现 |
| `/auth` 登录注册 / 找回密码邮件 | 根级登录门 + 忘记密码发送重置邮件 | 已实现（重置在 Web 完成） |
| 邮箱验证/换绑/注销 | `settings/security` | 已实现 |
| 签到/灵力 | 个人 Tab 签到卡片 | 已实现 |
| 服务条款/隐私政策 | 关于页外链 Web 页面 | 已实现 |
| `/download` 下载页 | 仅保留 App 内更新检查 | 省略（站点页） |
| `/tools/year-converter` | — | 省略（玩具工具） |
| `/oauth`、`/GoTo`、`/rss`、`/QQ/redirect` | — | 省略（SEO/桌面专属） |

## 3. 本地化决策

- **编辑器**：Web 用 TipTap；App 用「纯文本 + 轻量 HTML 工具」保证内容仍以 HTML 存储，评论/帖子互通。
- **世界频道**：Web 是可拖拽浮窗；App 改为全屏聊天页，入口收进「三条杠」功能导航。
- **消息实时**：Web 用 SSE；App 用短轮询（世界 5s、私信 15s），减少长连接在移动网络下的耗电与断线重连复杂度。
- **列表分页**：统一「接近底部自动加载 + 手动重试」，不照搬桌面「加载更多」按钮。
- **图片**：统一 `POST /media/images`（scene 按业务区分），头像用 `clip-path` 保证圆角。
- **人机验证**：只走 APP 零 PoW 通道 `/captcha/app/*` 换 `grant`，移动端不跑 PBKDF2。
- **登录门**：未登录不能进入主壳；因此页面内不重复做「去登录」跳转。

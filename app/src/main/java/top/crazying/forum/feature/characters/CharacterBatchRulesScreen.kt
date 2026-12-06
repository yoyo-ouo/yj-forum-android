package top.crazying.forum.feature.characters

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import top.crazying.forum.core.ui.components.YjCard
import top.crazying.forum.core.ui.components.YjIconButton
import top.crazying.forum.core.ui.components.YjIconType
import top.crazying.forum.core.ui.components.YjText
import top.crazying.forum.core.ui.components.YjTopBar
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjSpacing

/** 批量格式说明：静态文档，字段与限制必须与服务端解析器保持一致。 */
@Composable
fun CharacterBatchRulesScreen(onBack: () -> Unit) {
    val colors = YjDesign.colors
    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        YjTopBar(
            title = "批量格式说明",
            leading = { YjIconButton(YjIconType.Back, onBack, contentDescription = "返回") },
            showDivider = true,
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = YjSpacing.lg, vertical = YjSpacing.md),
            verticalArrangement = Arrangement.spacedBy(YjSpacing.md),
        ) {
            YjCard {
                YjText(
                    text = "这份说明与服务端实际解析逻辑保持一致；若与页面提示冲突，以服务端返回的错误信息为准。",
                    style = YjDesign.typography.body,
                    color = colors.textSecondary,
                )
                YjText(
                    text = "所有批量创建的角色都是草稿，不会自动发布，也不会自动加入会馆。",
                    style = YjDesign.typography.caption,
                    color = colors.textTertiary,
                )
            }

            RuleSection(title = "1. 基本格式") {
                RuleLine("每一行代表一个角色（OC）；角色之间可以留空行，空行会被忽略：")
                CharacterCodeBlock(text = "角色标识符：属性标识符-属性值|属性标识符-属性值")
                RuleLine("角色标识符与属性之间支持中文冒号「：」或英文冒号「:」。")
                RuleLine("属性之间用「|」分隔；属性名与属性值按第一个「-」分割，值里其余的连字符会原样保留。")
                RuleLine("一行就是一个角色，不支持跨行续写同一个角色。")
                CharacterCodeBlock(text = "A：name-白夜\nB：name-黑夜|age-20\nC：name-幽悠|age-17|species-人类")
            }

            RuleSection(title = "2. 角色标识符") {
                RuleLine("必须是单个英文字母（A–Z / a–z），例如 A、B、C。")
                RuleLine("同一批次内不能重复。")
                RuleLine("它只用于报错定位，不会写进角色名字或其他角色数据。")
            }

            RuleSection(title = "3. 属性标识符") {
                RuleLine("属性必须使用完整英文标识符，不接受中文缩写或单字母：")
                RuleFieldRow(key = "name", field = "name", type = "string", limit = "24 字，必填")
                RuleFieldRow(key = "alias", field = "alias", type = "string", limit = "24 字")
                RuleFieldRow(key = "title", field = "title", type = "string", limit = "24 字")
                RuleFieldRow(key = "gender", field = "gender", type = "integer", limit = "0 = 无 / 1 = 男 / 2 = 女")
                RuleFieldRow(key = "age", field = "age", type = "string", limit = "32 字")
                RuleFieldRow(key = "build", field = "build", type = "string", limit = "32 字")
                RuleFieldRow(key = "species", field = "species", type = "string", limit = "32 字")
                RuleFieldRow(key = "identity", field = "identity", type = "string", limit = "32 字")
                RuleFieldRow(key = "description", field = "description_html", type = "纯文本", limit = "2000 字，服务端自动转义")
                RuleFieldRow(key = "ability", field = "abilities", type = "可重复", limit = "分类:内容；最多 10 项")
                RuleFieldRow(key = "quote", field = "quotes", type = "可重复", limit = "120 字；最多 20 条")
                RuleFieldRow(key = "quotes_visible", field = "quotes_visible", type = "boolean", limit = "true / false")
                YjText(
                    text = "没有 high 属性；也不支持通过批量文本设置会馆（guild）。头像与角色图片暂不支持批量设置。这些属性会被当作未知/不允许的属性直接报错，不会静默忽略。",
                    style = YjDesign.typography.caption,
                    color = colors.danger,
                )
            }

            RuleSection(title = "4. 字段规则") {
                RuleLine("name 必填且不能为空；其他单值字段可以省略，省略即使用默认值（空串 / 性别「无」/ 不参与彩蛋）。")
                RuleLine("除 ability 与 quote 外，其余属性每个角色最多写一次；重复会被报错。")
                RuleLine("gender 只接受 0、1、2 三个数字，不接受「男 / 女」等文字。")
                RuleLine("quotes_visible 只接受小写的 true 或 false。")
                RuleLine("所有字段值会去掉首尾空白；空属性值会被报错。")
            }

            RuleSection(title = "5. ability（能力，可重复）") {
                RuleLine("格式：ability-能力分类:能力内容，分类与内容之间支持中文或英文冒号。")
                RuleLine("能力分类必须是六大系之一：御灵系、生灵系、锁御系、造物系、心灵系、空间系。")
                RuleLine("单项内容最多 60 字，每个角色最多 10 项。")
                CharacterCodeBlock(text = "A：name-白夜|ability-御灵系:灯影|ability-空间系:空间折叠")
            }

            RuleSection(title = "6. quote 与 quotes_visible") {
                RuleLine("quote 可以重复，每条最多 120 字，最多 20 条。")
                RuleLine("语录里可以正常使用冒号，不会与角色行或能力的分隔符混淆。")
                RuleLine("quotes_visible-true 表示该角色的语录参与站点彩蛋池；默认 false。")
                CharacterCodeBlock(text = "A：name-白夜|quote-灯不必亮，路自会让人看见。|quote-我一直在这里。")
            }

            RuleSection(title = "7. description（角色描述）") {
                YjText(
                    text = "批量文本只接收普通文本，不会执行任何 HTML。服务端会先做 HTML 转义再写入角色描述，因此写 <script> 也只会当成普通文字展示；描述单行最多 2000 字。需要富文本、图片或引用卡片时，请在创建后进入角色编辑器完善。",
                    style = YjDesign.typography.body,
                    color = colors.textSecondary,
                )
            }

            RuleSection(title = "8. 转义规则") {
                RuleLine("属性值里需要写字面量特殊字符时使用反斜杠转义：")
                RuleFieldRow(key = "\\|", field = "字面量竖线 |", type = "", limit = "")
                RuleFieldRow(key = "\\\\", field = "字面量反斜杠 \\", type = "", limit = "")
                RuleLine("先处理转义，再按「|」分割属性。")
                RuleLine("反斜杠后面只能跟「|」或「\\」；其他写法（如 \\a、末尾单个反斜杠）会报「转义格式错误」。")
                RuleLine("普通连字符「-」不需要转义：属性只按第一个「-」分割，值里的连字符会保留。")
            }

            RuleSection(title = "9. 错误处理") {
                RuleLine("服务端逐行解析并返回结构化错误（行号、角色标识符、属性标识符、错误码、说明）。")
                YjText(
                    text = "只要存在任意一个错误，整个批次都会被拒绝：不会只创建成功的那部分，也不会自动跳过无效角色。",
                    style = YjDesign.typography.body,
                    color = colors.danger,
                )
                RuleErrorRow(code = "INVALID_LINE", reason = "缺角色标识符或冒号")
                RuleErrorRow(code = "INVALID_IDENTIFIER / DUPLICATE_IDENTIFIER", reason = "标识符不是单个字母 / 同批次重复")
                RuleErrorRow(code = "MISSING_NAME / EMPTY_NAME", reason = "角色缺少 name / name 为空")
                RuleErrorRow(code = "UNKNOWN_FIELD", reason = "未知属性（包括 guild、high）")
                RuleErrorRow(code = "DUPLICATE_FIELD", reason = "单值字段重复")
                RuleErrorRow(code = "INVALID_GENDER / INVALID_BOOLEAN", reason = "枚举值不合法")
                RuleErrorRow(code = "INVALID_ABILITY / UNKNOWN_ABILITY_CATEGORY", reason = "能力格式或分类不合法")
                RuleErrorRow(code = "FIELD_TOO_LONG / TOO_MANY_ABILITIES / TOO_MANY_QUOTES", reason = "长度或数量超限")
                RuleErrorRow(code = "INVALID_ESCAPE", reason = "转义写法不合法")
                RuleErrorRow(code = "BATCH_TOO_LARGE", reason = "单次超过 20 个角色或原文超过 64 KB")
            }

            RuleSection(title = "10. 配额与草稿") {
                RuleLine("每位用户最多拥有 60 个角色设定（草稿、已公开、已下架都计入）。")
                RuleLine("剩余配额 = 60 − 当前角色数量；本次准备创建的数量必须小于或等于剩余配额，否则整个批次无法继续。")
                RuleLine("预览阶段会检查一次配额；正式提交时会在数据库事务内再次检查，并发请求也不会突破上限。")
                RuleLine("确认按钮需等待 3 秒后开放；服务端也会校验预览凭证的生成时间，防止绕过前端倒计时。")
                RuleLine("预览凭证有效期 10 分钟，且绑定当前用户与原文内容；修改原文后必须重新解析预览。")
            }

            RuleSection(title = "11. 完整示例") {
                CharacterCodeBlock(
                    text = "A：name-白夜|alias-夜|title-守灯人|gender-1|age-20|build-修长|species-人类|identity-旅人|description-总在灯下等到最后一个路人。|ability-御灵系:灯影|quote-灯不必亮，路自会让人看见。|quotes_visible-true\n" +
                        "B：name-黑夜|gender-2|age-21|ability-空间系:空间折叠|quote-我一直在这里。",
                )
                YjText(
                    text = "上面两行会创建两个角色草稿：A 白夜（含一条能力、一条彩蛋语录）与 B 黑夜（含一项空间系能力）。创建后可在角色编辑器里继续补头像、图片、会馆等信息，确认无误后再发布。",
                    style = YjDesign.typography.body,
                    color = colors.textSecondary,
                )
            }
        }
    }
}

@Composable
private fun RuleSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    YjCard {
        YjText(
            text = title,
            style = YjDesign.typography.subtitle,
            color = YjDesign.colors.textPrimary,
        )
        content()
    }
}

@Composable
private fun RuleLine(text: String) {
    YjText(
        text = "· $text",
        style = YjDesign.typography.body,
        color = YjDesign.colors.textSecondary,
    )
}

@Composable
private fun RuleFieldRow(key: String, field: String, type: String, limit: String) {
    val colors = YjDesign.colors
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 1.dp),
        verticalArrangement = Arrangement.spacedBy(1.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
        ) {
            Box(modifier = Modifier.width(152.dp)) {
                CharacterCodeBlock(text = key)
            }
            YjText(
                text = "→ $field",
                modifier = Modifier.weight(1f),
                style = YjDesign.typography.label,
                color = colors.textSecondary,
                maxLines = 1,
            )
        }
        if (type.isNotBlank() || limit.isNotBlank()) {
            YjText(
                text = listOf(type, limit).filter { it.isNotBlank() }.joinToString(" · "),
                modifier = Modifier.padding(start = 2.dp),
                style = YjDesign.typography.label,
                color = colors.textTertiary,
            )
        }
    }
}

@Composable
private fun RuleErrorRow(code: String, reason: String) {
    val colors = YjDesign.colors
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 1.dp),
        verticalArrangement = Arrangement.spacedBy(1.dp),
    ) {
        YjText(
            text = code,
            style = YjDesign.typography.label.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace),
            color = colors.primary,
        )
        YjText(
            text = reason,
            style = YjDesign.typography.caption,
            color = colors.textTertiary,
        )
    }
}

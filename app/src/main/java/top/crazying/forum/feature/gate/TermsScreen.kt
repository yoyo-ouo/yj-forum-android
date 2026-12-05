package top.crazying.forum.feature.gate

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import top.crazying.forum.core.ui.components.YjButton
import top.crazying.forum.core.ui.components.YjButtonVariant
import top.crazying.forum.core.ui.components.YjCard
import top.crazying.forum.core.ui.components.YjText
import top.crazying.forum.core.ui.components.YjTextButton
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjSpacing

@Composable
fun TermsScreen(
    onAgree: () -> Unit,
    onExit: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(YjDesign.colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(YjSpacing.md),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            YjText("妖", style = YjDesign.typography.display, color = YjDesign.colors.primary)
            YjText("YJLT · 妖精论坛", style = YjDesign.typography.label, color = YjDesign.colors.textTertiary)
            YjText("在使用之前", style = YjDesign.typography.title, color = YjDesign.colors.textPrimary)
            YjText(
                text = "请先阅读并同意《服务条款》与《隐私政策》。",
                style = YjDesign.typography.caption,
                color = YjDesign.colors.textTertiary,
                textAlign = TextAlign.Center,
            )
        }

        YjCard(modifier = Modifier.fillMaxWidth()) {
            YjText(
                text = if (expanded) "服务条款 · 全文" else "服务条款 · 摘要",
                style = YjDesign.typography.subtitle,
                color = YjDesign.colors.textPrimary,
            )
            val body = if (expanded) FULL_TERMS else SUMMARY_TERMS
            body.forEach { paragraph ->
                YjText(
                    text = paragraph,
                    style = YjDesign.typography.caption,
                    color = YjDesign.colors.textSecondary,
                )
            }
            YjTextButton(
                text = if (expanded) "收起全文" else "查看完整《服务条款》与《隐私政策》",
                onClick = { expanded = !expanded },
            )
        }

        YjButton(text = "同意并继续", onClick = onAgree, modifier = Modifier.fillMaxWidth())
        YjButton(
            text = "不同意，退出 App",
            onClick = onExit,
            modifier = Modifier.fillMaxWidth(),
            variant = YjButtonVariant.Secondary,
        )
        YjText(
            text = "不同意将无法使用妖精论坛 App。",
            style = YjDesign.typography.label,
            color = YjDesign.colors.textTertiary,
            textAlign = TextAlign.Center,
        )
    }
}

private val SUMMARY_TERMS = listOf(
    "妖精论坛是《罗小黑战记》的非官方同人社区，由爱好者自发搭建与维护，与寒木春华动画工作室无任何关联，也未获得官方授权。",
    "注册需使用有效邮箱并通过验证码验证；请妥善保管账号与密码，不得将账号出借、共享或转让给他人。",
    "您对发布在本站的帖子、评论、文章、图片等内容保留著作权；为了展示、存储与分发站内内容，您授予本站一项非独占、免费、仅限本站服务范围内使用的许可。",
    "不得发布违法违规、暴力、色情、赌博、诈骗或宣扬仇恨的内容；不得骚扰、辱骂、人身攻击或披露他人隐私。",
)

private val FULL_TERMS = listOf(
    "服务说明：本站仅供学习、交流与非商业用途，不提供付费服务，也不以盈利为目的；本站可能根据运营情况调整、暂停或终止部分功能。",
    "账号与安全：登录状态通过 Cookie 保持，有效期最长 14 天；在公共设备上使用后请及时退出登录；账号下的一切行为视为账号持有人所为。",
    "用户内容与授权：您应确保发布的内容不侵犯他人的著作权、肖像权、名誉权等合法权益；您可以删除自己发布的内容。",
    "设定记录：角色、能力、描述与语录由您自行创作并提交，属于用户生成内容；著作权仍归您所有；因内容引起的纠纷由发布者承担。",
    "设定、会馆与引用：角色可以归属于某一个会馆；引用会把设定卡带出它原来待着的地方；引用本身不改变角色与设定的归属。",
    "社区规范：禁止刷屏、恶意灌水、批量注册、刷赞刷评论；禁止使用脚本、爬虫或其它自动化工具批量请求接口、绕过限流与人机验证。",
    "会馆规则：会馆由用户申请创建并管理，须遵守本站社区规范；入馆申请由会馆管理员审核，审批结果会通过站内通知告知。",
    "知识产权：本站站点代码与站务原创内容基于 CC BY-NC 4.0 许可发布；用户创作内容的权利归各自作者所有。",
    "免责声明：本站按「现状」提供服务，不对可用性、连续性或内容准确性作出保证；因网络故障、服务维护、不可抗力或第三方服务异常导致的服务中断或数据损失，本站不承担责任。",
    "隐私政策：我们仅收集提供服务所必需的信息；登录会话通过 HttpOnly Cookie 保存；人机验证使用 ALTCHA；具体收集、使用、存储与保护方式以《隐私政策》全文为准。",
)

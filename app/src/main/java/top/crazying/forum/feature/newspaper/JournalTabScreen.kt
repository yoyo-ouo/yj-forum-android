package top.crazying.forum.feature.newspaper

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.crazying.forum.core.ui.components.YjButton
import top.crazying.forum.core.ui.components.YjButtonVariant
import top.crazying.forum.core.ui.components.YjText
import top.crazying.forum.core.ui.components.YjTextButton
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.di.AppContainer

/** 期刊一级页：报头 + 期刊列表（底栏由 MainShell 提供，列表自带底部留白）。 */
@Composable
fun JournalTabScreen(
    container: AppContainer,
    onOpenIssue: (Long) -> Unit,
    onOpenSubmit: () -> Unit = {},
    onOpenMine: () -> Unit = {},
) {
    val palette = YjDesign.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 10.dp),
        ) {
            YjText(
                text = "YJLT FORUM JOURNAL",
                style = YjDesign.journal.issueNo.copy(letterSpacing = 3.sp),
                color = palette.textTertiary,
                maxLines = 1,
            )
            Spacer(Modifier.height(6.dp))
            YjText(
                text = "妖精论坛报",
                style = YjDesign.journal.masthead,
                color = palette.textPrimary,
                maxLines = 1,
            )
            Spacer(Modifier.height(4.dp))
            YjText(
                text = "记录论坛里的故事、考据与回声 · 由论坛成员共同书写",
                style = YjDesign.typography.caption,
                color = palette.textSecondary,
                maxLines = 2,
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                YjButton(
                    text = "写稿投稿",
                    onClick = onOpenSubmit,
                    variant = YjButtonVariant.Secondary,
                )
                YjTextButton(text = "我的投稿", onClick = onOpenMine)
            }
        }
        NewspaperListContent(
            container = container,
            onOpenIssue = onOpenIssue,
            modifier = Modifier.fillMaxWidth().weight(1f),
        )
    }
}

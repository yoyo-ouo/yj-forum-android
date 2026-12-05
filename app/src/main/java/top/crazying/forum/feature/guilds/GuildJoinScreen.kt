package top.crazying.forum.feature.guilds

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import kotlinx.coroutines.launch
import top.crazying.forum.core.net.ApiException
import top.crazying.forum.core.ui.components.YjButton
import top.crazying.forum.core.ui.components.YjTextField
import top.crazying.forum.core.ui.components.YjTopBar
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjSpacing
import top.crazying.forum.data.remote.dto.GuildDetailResponse
import top.crazying.forum.data.repository.ContentRepository
import top.crazying.forum.di.AppContainer

private const val REASON_MAX = 500

private suspend fun loadJoinGuild(
    repository: ContentRepository,
    slug: String,
): Result<GuildDetailResponse> = try {
    Result.success(repository.guildDetail(slug))
} catch (error: Exception) {
    Result.failure(error)
}

/** 会馆三级：提交入馆申请（理由必填，≤500 码点）。 */
@Composable
fun GuildJoinScreen(
    container: AppContainer,
    slug: String,
    onBack: () -> Unit,
    onSubmitted: () -> Unit,
) {
    val colors = YjDesign.colors
    val repository = container.contentRepository
    val scope = rememberCoroutineScope()
    var detail by remember(slug) { mutableStateOf<GuildDetailResponse?>(null) }
    var loading by remember(slug) { mutableStateOf(true) }
    var loadError by remember(slug) { mutableStateOf<String?>(null) }
    var reloadKey by remember(slug) { mutableIntStateOf(0) }
    var reason by remember(slug) { mutableStateOf("") }
    var reasonError by remember(slug) { mutableStateOf(false) }
    var submitting by remember(slug) { mutableStateOf(false) }

    LaunchedEffect(slug, reloadKey) {
        loading = true
        loadError = null
        loadJoinGuild(repository, slug)
            .onSuccess { detail = it }
            .onFailure { loadError = guildErrorMessage(it) }
        loading = false
    }

    val submit: () -> Unit = {
        if (!submitting) {
            val trimmed = reason.trim()
            if (trimmed.isEmpty()) {
                reasonError = true
            } else {
                reasonError = false
                submitting = true
                scope.launch {
                    try {
                        val response = repository.joinGuild(slug, trimmed)
                        if (response.success) {
                            container.toast.success("申请已提交，等待馆长审核")
                            onSubmitted()
                        } else {
                            container.toast.error(response.message.ifBlank { "申请提交失败，请稍后再试" })
                        }
                    } catch (error: ApiException) {
                        when (error.code) {
                            "GUILD_JOIN_PENDING_THIS" -> container.toast.warning(
                                error.message.ifBlank { "你已提交申请，请等待馆长审核" },
                            )

                            "GUILD_JOIN_PENDING_OTHER" -> container.toast.warning(
                                error.message.ifBlank { "你正在申请其他会馆，请等待审核或先撤回" },
                            )

                            else -> container.toast.error(error.message.ifBlank { "申请提交失败，请稍后再试" })
                        }
                    } catch (error: Exception) {
                        container.toast.error(guildErrorMessage(error))
                    } finally {
                        submitting = false
                    }
                }
            }
        }
    }

    val guild = detail?.guild

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        YjTopBar(
            title = "申请加入",
            leading = { GuildBackButton(onBack) },
            showDivider = true,
        )
        when {
            guild == null && loading -> GuildLoading(modifier = Modifier.weight(1f))
            guild == null && loadError != null -> GuildError(
                message = loadError ?: "加载失败",
                onRetry = { reloadKey += 1 },
                modifier = Modifier.weight(1f),
            )
            guild == null -> GuildError(
                message = "会馆不存在或已关闭",
                onRetry = { reloadKey += 1 },
                modifier = Modifier.weight(1f),
            )
            else -> Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = YjSpacing.xl, vertical = YjSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(YjSpacing.lg),
            ) {
                GuildSummaryBanner(guild = guild)
                YjTextField(
                    value = reason,
                    onValueChange = { value ->
                        if (value.codePointCount(0, value.length) <= REASON_MAX) {
                            reason = value
                            if (value.isNotBlank()) reasonError = false
                        }
                    },
                    label = "申请理由（必填）",
                    placeholder = "说说你想加入会馆的原因",
                    singleLine = false,
                    minLines = 5,
                    maxLines = 8,
                    error = if (reasonError) "请填写申请理由" else null,
                    counter = "${reason.codePointCount(0, reason.length)}/$REASON_MAX",
                )
                YjButton(
                    text = "提交申请",
                    onClick = submit,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !submitting,
                    loading = submitting,
                )
                Spacer(Modifier.height(YjSpacing.sm))
            }
        }
    }
}

package top.crazying.forum.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import top.crazying.forum.R
import top.crazying.forum.core.ui.LocalAppContainer
import top.crazying.forum.core.ui.components.YjButton
import top.crazying.forum.core.ui.components.YjCard
import top.crazying.forum.core.ui.components.YjSpinner
import top.crazying.forum.core.ui.components.YjText
import top.crazying.forum.core.ui.components.YjTextButton
import top.crazying.forum.core.ui.components.YjToast
import top.crazying.forum.core.ui.components.YjToastMessage
import top.crazying.forum.core.ui.components.YjTopBar
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjTheme
import top.crazying.forum.domain.model.Guild

@Composable
fun HomeRoute() {
    val container = LocalAppContainer.current
    val viewModel: HomeViewModel = viewModel(
        factory = remember(container) { HomeViewModelFactory(container.guildRepository) },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()

    var toast by remember { mutableStateOf<YjToastMessage?>(null) }
    var toastId by remember { mutableStateOf(0L) }
    val loadFailedText = stringResource(R.string.home_toast_load_failed)

    LaunchedEffect(viewModel) {
        viewModel.effect.collect { effect ->
            when (effect) {
                is HomeEffect.ShowMessage -> {
                    toastId += 1
                    val text = when (effect.message) {
                        HomeMessage.LoadFailed -> loadFailedText
                    }
                    toast = YjToastMessage(id = toastId, text = text)
                }
            }
        }
    }

    val onRefresh = remember(viewModel) { { viewModel.onIntent(HomeIntent.Refresh) } }
    val onRetry = remember(viewModel) { { viewModel.onIntent(HomeIntent.Load) } }

    Box(modifier = Modifier.fillMaxSize()) {
        HomeScreen(state = state, onRefresh = onRefresh, onRetry = onRetry)
        YjToast(
            message = toast,
            onDismiss = { toast = null },
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
fun HomeScreen(
    state: HomeUiState,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
) {
    val colors = YjDesign.colors

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
        ) {
            YjTopBar(
                title = stringResource(R.string.home_title),
                action = {
                    YjTextButton(
                        text = stringResource(R.string.home_refresh),
                        onClick = onRefresh,
                        enabled = !state.isLoading,
                    )
                },
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                val error = state.error
                when {
                    state.isLoading && state.guilds.isEmpty() -> {
                        YjSpinner(
                            contentDescription = stringResource(R.string.home_loading),
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }

                    error != null && state.guilds.isEmpty() -> {
                        ErrorContent(error = error, onRetry = onRetry)
                    }

                    state.guilds.isEmpty() -> {
                        YjText(
                            text = stringResource(R.string.home_empty),
                            color = colors.textSecondary,
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }

                    else -> GuildList(guilds = state.guilds)
                }
            }
        }
    }
}

@Composable
private fun ErrorContent(error: HomeError, onRetry: () -> Unit) {
    val message = when (error) {
        HomeError.Network -> stringResource(R.string.home_error_network)
        HomeError.Server -> stringResource(R.string.home_error_server)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        YjText(text = message, color = YjDesign.colors.danger)
        Spacer(Modifier.height(12.dp))
        YjButton(text = stringResource(R.string.home_retry), onClick = onRetry)
    }
}

@Composable
private fun GuildList(guilds: List<Guild>) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(guilds, key = { it.slug }) { guild ->
            GuildCard(guild = guild)
        }
    }
}

@Composable
private fun GuildCard(guild: Guild) {
    val colors = YjDesign.colors
    val accent = remember(guild.themeColor) {
        runCatching { Color(guild.themeColor.toColorInt()) }.getOrNull()
    } ?: colors.primary

    YjCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(accent),
            )
            Spacer(Modifier.width(8.dp))
            YjText(
                text = guild.name,
                style = YjDesign.typography.subtitle,
                maxLines = 1,
            )
        }

        if (guild.intro.isNotBlank()) {
            YjText(
                text = guild.intro,
                color = colors.textSecondary,
                maxLines = 2,
            )
        }

        YjText(
            text = stringResource(R.string.home_members, guild.memberCount),
            style = YjDesign.typography.caption,
            color = colors.textSecondary,
            maxLines = 1,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun HomePreview() {
    YjTheme {
        HomeScreen(
            state = HomeUiState(
                guilds = listOf(
                    Guild(
                        id = 1,
                        slug = "hehai",
                        name = "河海会馆",
                        intro = "海纳百川，河湖融融",
                        themeColor = "#1677ff",
                        memberCount = 3,
                    ),
                ),
            ),
            onRefresh = {},
            onRetry = {},
        )
    }
}

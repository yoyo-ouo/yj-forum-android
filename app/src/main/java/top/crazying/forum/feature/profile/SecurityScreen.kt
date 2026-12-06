package top.crazying.forum.feature.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.crazying.forum.core.net.ApiException
import top.crazying.forum.core.ui.components.YjButton
import top.crazying.forum.core.ui.components.YjButtonVariant
import top.crazying.forum.core.ui.components.YjCard
import top.crazying.forum.core.ui.components.YjChip
import top.crazying.forum.core.ui.components.YjConfirmDialog
import top.crazying.forum.core.ui.components.YjEmpty
import top.crazying.forum.core.ui.components.YjIconType
import top.crazying.forum.core.ui.components.YjText
import top.crazying.forum.core.ui.components.YjTextButton
import top.crazying.forum.core.ui.components.YjTextField
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjSpacing
import top.crazying.forum.data.remote.dto.UserDto
import top.crazying.forum.data.repository.SessionState
import top.crazying.forum.di.AppContainer

private const val SECURITY_CODE_LENGTH = 6

private val EmailPattern = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")

/**
 * 账号安全：邮箱验证状态 / 换绑邮箱（三步）/ 注销账号（purge 或 anonymize）/ 退出登录。
 * 所有密码输入统一使用 YjTextField(password = true)。
 */
@Composable
fun SecurityScreen(
    container: AppContainer,
    onBack: () -> Unit,
    onLoggedOut: () -> Unit,
) {
    val session by container.authRepository.state.collectAsState()
    val user = (session as? SessionState.LoggedIn)?.user

    // 进入页面刷新一次账号信息，确保 email / emailVerified 是最新值。
    LaunchedEffect(Unit) {
        refreshSessionQuietly(container)
    }

    ProfilePage(title = "账号安全", onBack = onBack) {
        if (user == null) {
            YjEmpty(text = "登录后可管理账号安全", modifier = Modifier.fillMaxSize())
            return@ProfilePage
        }
        ProfileContent(modifier = Modifier.imePadding()) {
            EmailVerifyCard(container = container, user = user)
            EmailChangeCard(container = container, user = user)
            DeleteAccountCard(container = container, user = user, onLoggedOut = onLoggedOut)
            LogoutCard(container = container, onLoggedOut = onLoggedOut)
            Spacer(Modifier.height(YjSpacing.xxl))
        }
    }
}

private fun securityErrorMessage(error: Exception): String =
    if (error is top.crazying.forum.core.net.ApiException && error.isRateLimited) {
        "发送太频繁，请稍后再试（验证码每小时最多 10 次）"
    } else {
        error.message?.takeIf { it.isNotBlank() } ?: "发送失败，请稍后再试"
    }

// ---------- 邮箱验证 ----------

@Composable
private fun EmailVerifyCard(container: AppContainer, user: UserDto) {
    val scope = rememberCoroutineScope()
    var sending by remember(user.id) { mutableStateOf(false) }
    var confirming by remember(user.id) { mutableStateOf(false) }
    var sent by rememberSaveable(user.id) { mutableStateOf(false) }
    var code by rememberSaveable(user.id) { mutableStateOf("") }
    var countdown by rememberSaveable(user.id) { mutableIntStateOf(0) }
    val verified = user.emailVerified == 1

    LaunchedEffect(countdown) {
        if (countdown > 0) {
            delay(1000)
            countdown -= 1
        }
    }

    fun sendCode() {
        if (sending || countdown > 0) return
        sending = true
        scope.launch {
            try {
                container.userRepository.sendVerifyEmail()
                sent = true
                countdown = 60
                container.toast.success("验证码已发送至你的邮箱")
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                container.toast.error(securityErrorMessage(error))
            } finally {
                sending = false
            }
        }
    }

    fun confirm() {
        if (confirming || code.length != SECURITY_CODE_LENGTH) return
        confirming = true
        scope.launch {
            try {
                container.userRepository.confirmVerifyEmail(code)
                container.toast.success("邮箱验证成功")
                code = ""
                sent = false
                refreshSessionQuietly(container)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                container.toast.error(error.message?.takeIf { it.isNotBlank() } ?: "验证失败，请稍后再试")
            } finally {
                confirming = false
            }
        }
    }

    YjCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            YjText(
                text = "邮箱验证",
                modifier = Modifier.weight(1f),
                style = YjDesign.typography.subtitle,
                color = YjDesign.colors.textPrimary,
                maxLines = 1,
            )
            YjChip(
                text = if (verified) "已验证" else "未验证",
                background = if (verified) {
                    YjDesign.colors.success.copy(alpha = 0.14f)
                } else {
                    YjDesign.colors.warning.copy(alpha = 0.14f)
                },
                contentColor = if (verified) YjDesign.colors.success else YjDesign.colors.warning,
            )
        }
        YjText(
            text = user.email.ifBlank { "尚未绑定邮箱" },
            style = YjDesign.typography.body,
            color = YjDesign.colors.textSecondary,
            maxLines = 1,
        )
        if (!verified) {
            YjText(
                text = "验证邮箱后可接收验证码、找回密码等安全操作。",
                style = YjDesign.typography.caption,
                color = YjDesign.colors.textTertiary,
            )
            YjButton(
                text = if (countdown > 0) "${countdown}s 后可重发" else if (sent) "重新发送验证码" else "发送验证码",
                onClick = { sendCode() },
                enabled = !sending && countdown == 0,
                loading = sending,
                variant = YjButtonVariant.Secondary,
                modifier = Modifier.fillMaxWidth(),
            )
            if (sent) {
                YjTextField(
                    value = code,
                    onValueChange = { value -> code = value.filter { it.isDigit() }.take(SECURITY_CODE_LENGTH) },
                    label = "邮箱验证码",
                    placeholder = "输入 6 位验证码",
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done,
                    counter = "${code.length}/$SECURITY_CODE_LENGTH",
                )
                YjButton(
                    text = "确认验证",
                    onClick = { confirm() },
                    enabled = code.length == SECURITY_CODE_LENGTH && !confirming,
                    loading = confirming,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

// ---------- 换绑邮箱（三步） ----------

@Composable
private fun EmailChangeCard(container: AppContainer, user: UserDto) {
    val scope = rememberCoroutineScope()
    // 1 = 验证当前邮箱；2 = 填写新邮箱并发送验证码；3 = 输入新邮箱验证码并确认。
    var step by rememberSaveable(user.id) { mutableIntStateOf(1) }
    var oldCode by rememberSaveable(user.id) { mutableStateOf("") }
    var newEmail by rememberSaveable(user.id) { mutableStateOf("") }
    var newCode by rememberSaveable(user.id) { mutableStateOf("") }
    var oldSending by remember(user.id) { mutableStateOf(false) }
    var oldVerifying by remember(user.id) { mutableStateOf(false) }
    var newSending by remember(user.id) { mutableStateOf(false) }
    var confirming by remember(user.id) { mutableStateOf(false) }
    var oldCountdown by rememberSaveable(user.id) { mutableIntStateOf(0) }
    var newCountdown by rememberSaveable(user.id) { mutableIntStateOf(0) }

    LaunchedEffect(oldCountdown) {
        if (oldCountdown > 0) {
            delay(1000)
            oldCountdown -= 1
        }
    }
    LaunchedEffect(newCountdown) {
        if (newCountdown > 0) {
            delay(1000)
            newCountdown -= 1
        }
    }

    fun reset() {
        step = 1
        oldCode = ""
        newEmail = ""
        newCode = ""
        oldCountdown = 0
        newCountdown = 0
    }

    fun sendOldCode() {
        if (oldSending || oldCountdown > 0) return
        oldSending = true
        scope.launch {
            try {
                container.userRepository.sendEmailChangeOldCode()
                oldCountdown = 60
                container.toast.success("验证码已发送至当前邮箱")
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                container.toast.error(securityErrorMessage(error))
            } finally {
                oldSending = false
            }
        }
    }

    fun verifyOld() {
        if (oldVerifying || oldCode.length != SECURITY_CODE_LENGTH) return
        oldVerifying = true
        scope.launch {
            try {
                container.userRepository.verifyEmailChangeOld(oldCode)
                step = 2
                oldCode = ""
                container.toast.success("当前邮箱验证成功")
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                container.toast.error(error.message?.takeIf { it.isNotBlank() } ?: "验证失败，请稍后再试")
            } finally {
                oldVerifying = false
            }
        }
    }

    fun sendNewCode() {
        if (newSending || newCountdown > 0) return
        val email = newEmail.trim()
        if (!EmailPattern.matches(email)) {
            container.toast.warning("请输入有效的新邮箱")
            return
        }
        newSending = true
        scope.launch {
            try {
                container.userRepository.sendEmailChangeNewCode(email)
                newCountdown = 60
                step = 3
                container.toast.success("验证码已发送至新邮箱")
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                container.toast.error(securityErrorMessage(error))
            } finally {
                newSending = false
            }
        }
    }

    fun confirmChange() {
        if (confirming || newCode.length != SECURITY_CODE_LENGTH) return
        confirming = true
        scope.launch {
            try {
                container.userRepository.confirmEmailChange(newCode)
                container.toast.success("邮箱换绑成功")
                reset()
                refreshSessionQuietly(container)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                container.toast.error(error.message?.takeIf { it.isNotBlank() } ?: "换绑失败，请稍后再试")
            } finally {
                confirming = false
            }
        }
    }

    YjCard(modifier = Modifier.fillMaxWidth()) {
        YjText(
            text = "更换邮箱",
            style = YjDesign.typography.subtitle,
            color = YjDesign.colors.textPrimary,
        )
        YjText(
            text = when (step) {
                1 -> "第 1 步 · 验证当前邮箱"
                2 -> "第 2 步 · 绑定新邮箱"
                else -> "第 3 步 · 完成换绑"
            },
            style = YjDesign.typography.caption,
            color = YjDesign.colors.primary,
        )
        when (step) {
            1 -> {
                YjText(
                    text = "当前邮箱：${maskEmail(user.email)}",
                    style = YjDesign.typography.body,
                    color = YjDesign.colors.textSecondary,
                    maxLines = 1,
                )
                YjText(
                    text = "请向当前邮箱发送验证码，确认你是账号本人。",
                    style = YjDesign.typography.caption,
                    color = YjDesign.colors.textTertiary,
                )
                YjButton(
                    text = if (oldCountdown > 0) "${oldCountdown}s 后可重发" else "发送验证码到当前邮箱",
                    onClick = { sendOldCode() },
                    enabled = !oldSending && oldCountdown == 0,
                    loading = oldSending,
                    variant = YjButtonVariant.Secondary,
                    modifier = Modifier.fillMaxWidth(),
                )
                YjTextField(
                    value = oldCode,
                    onValueChange = { value -> oldCode = value.filter { it.isDigit() }.take(SECURITY_CODE_LENGTH) },
                    label = "当前邮箱验证码",
                    placeholder = "输入 6 位验证码",
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done,
                    counter = "${oldCode.length}/$SECURITY_CODE_LENGTH",
                )
                YjButton(
                    text = "验证并进入下一步",
                    onClick = { verifyOld() },
                    enabled = oldCode.length == SECURITY_CODE_LENGTH && !oldVerifying,
                    loading = oldVerifying,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            2 -> {
                YjText(
                    text = "当前邮箱已验证，请输入要绑定的新邮箱。",
                    style = YjDesign.typography.caption,
                    color = YjDesign.colors.textTertiary,
                )
                YjTextField(
                    value = newEmail,
                    onValueChange = { newEmail = it.trimStart() },
                    label = "新邮箱",
                    placeholder = "name@example.com",
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Done,
                    enabled = !newSending,
                )
                YjButton(
                    text = if (newCountdown > 0) "${newCountdown}s 后可重发" else "发送验证码到新邮箱",
                    onClick = { sendNewCode() },
                    enabled = newEmail.isNotBlank() && !newSending && newCountdown == 0,
                    loading = newSending,
                    modifier = Modifier.fillMaxWidth(),
                )
                YjTextButton(text = "上一步", onClick = { step = 1 })
            }

            else -> {
                YjText(
                    text = "验证码已发送至 ${newEmail.trim()}",
                    style = YjDesign.typography.body,
                    color = YjDesign.colors.textSecondary,
                    maxLines = 1,
                )
                YjTextField(
                    value = newCode,
                    onValueChange = { value -> newCode = value.filter { it.isDigit() }.take(SECURITY_CODE_LENGTH) },
                    label = "新邮箱验证码",
                    placeholder = "输入 6 位验证码",
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done,
                    counter = "${newCode.length}/$SECURITY_CODE_LENGTH",
                )
                YjButton(
                    text = "完成换绑",
                    onClick = { confirmChange() },
                    enabled = newCode.length == SECURITY_CODE_LENGTH && !confirming,
                    loading = confirming,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    YjTextButton(text = "上一步", onClick = { step = 2 })
                    YjTextButton(
                        text = if (newCountdown > 0) "${newCountdown}s 后可重发" else "重新发送",
                        onClick = { sendNewCode() },
                        enabled = newCountdown == 0 && !newSending,
                    )
                }
            }
        }
    }
}

// ---------- 注销账号 ----------

@Composable
private fun DeleteAccountCard(
    container: AppContainer,
    user: UserDto,
    onLoggedOut: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var mode by rememberSaveable(user.id) { mutableStateOf<String?>(null) }
    var password by rememberSaveable(user.id) { mutableStateOf("") }
    var confirmName by rememberSaveable(user.id) { mutableStateOf("") }
    var busy by remember(user.id) { mutableStateOf(false) }
    var showConfirm by rememberSaveable(user.id) { mutableStateOf(false) }
    val nameMatched = confirmName == user.name
    val canSubmit = mode != null && password.isNotBlank() && nameMatched && !busy

    fun doDelete() {
        val selected = mode ?: return
        if (!canSubmit) return
        busy = true
        scope.launch {
            try {
                container.userRepository.deleteAccount(selected, password, confirmName)
                container.toast.success("账号已注销")
                container.authRepository.logout()
                showConfirm = false
                onLoggedOut()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: ApiException) {
                container.toast.error(error.message)
            } catch (error: Exception) {
                container.toast.error(error.message?.takeIf { it.isNotBlank() } ?: "注销失败，请稍后再试")
            } finally {
                busy = false
            }
        }
    }

    YjCard(modifier = Modifier.fillMaxWidth()) {
        YjText(
            text = "注销账号",
            style = YjDesign.typography.subtitle,
            color = YjDesign.colors.danger,
        )
        YjText(
            text = "注销后无法恢复，请选择处理方式。",
            style = YjDesign.typography.caption,
            color = YjDesign.colors.textTertiary,
        )
        ProfileRadioRow(
            title = "彻底删除",
            subtitle = "永久删除账号与全部个人数据，不保留任何内容",
            selected = mode == "purge",
            onClick = { if (!busy) mode = "purge" },
            icon = YjIconType.Flag,
        )
        ProfileRadioRow(
            title = "匿名化保留",
            subtitle = "账号将无法登录，公开内容以匿名形式保留",
            selected = mode == "anonymize",
            onClick = { if (!busy) mode = "anonymize" },
            icon = YjIconType.Profile,
        )
        if (mode != null) {
            YjTextField(
                value = password,
                onValueChange = { password = it },
                label = "登录密码",
                placeholder = "请输入当前密码",
                password = true,
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Next,
                enabled = !busy,
            )
            YjTextField(
                value = confirmName,
                onValueChange = { confirmName = it },
                label = "输入「${user.name}」以确认",
                placeholder = "与当前用户名完全一致",
                imeAction = ImeAction.Done,
                enabled = !busy,
            )
            if (confirmName.isNotBlank() && !nameMatched) {
                YjText(
                    text = "用户名不一致，请与当前用户名完全一致",
                    style = YjDesign.typography.label,
                    color = YjDesign.colors.danger,
                )
            }
            YjButton(
                text = "确认注销",
                onClick = { showConfirm = true },
                enabled = canSubmit,
                loading = busy,
                variant = YjButtonVariant.Danger,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    YjConfirmDialog(
        visible = showConfirm,
        title = "确认注销账号？",
        message = if (mode == "purge") {
            "此操作不可恢复：你的账号与全部个人数据将被永久删除。"
        } else {
            "注销后账号将无法登录：公开内容（含会馆文章）将以匿名形式保留。"
        },
        confirmText = "确认注销",
        onConfirm = { doDelete() },
        onDismiss = { if (!busy) showConfirm = false },
        confirmDanger = true,
        dismissible = !busy,
    )
}

// ---------- 退出登录 ----------

@Composable
private fun LogoutCard(container: AppContainer, onLoggedOut: () -> Unit) {
    val scope = rememberCoroutineScope()
    var showConfirm by remember { mutableStateOf(false) }
    var loggingOut by remember { mutableStateOf(false) }

    YjCard(modifier = Modifier.fillMaxWidth()) {
        YjText(
            text = "退出登录",
            style = YjDesign.typography.subtitle,
            color = YjDesign.colors.textPrimary,
        )
        YjText(
            text = "退出后需要重新登录才能继续使用。",
            style = YjDesign.typography.caption,
            color = YjDesign.colors.textTertiary,
        )
        YjButton(
            text = "退出登录",
            onClick = { showConfirm = true },
            enabled = !loggingOut,
            loading = loggingOut,
            variant = YjButtonVariant.Danger,
            modifier = Modifier.fillMaxWidth(),
        )
    }

    YjConfirmDialog(
        visible = showConfirm,
        title = "退出登录？",
        message = "退出后需要重新登录才能继续使用。",
        confirmText = "退出",
        confirmDanger = true,
        onConfirm = {
            if (!loggingOut) {
                loggingOut = true
                scope.launch {
                    try {
                        container.authRepository.logout()
                        container.toast.success("已退出登录")
                        showConfirm = false
                        onLoggedOut()
                    } finally {
                        loggingOut = false
                    }
                }
            }
        },
        onDismiss = { if (!loggingOut) showConfirm = false },
        dismissible = !loggingOut,
    )
}

/** 会话刷新失败不打断当前操作（页面展示值已本地更新）。 */
private suspend fun refreshSessionQuietly(container: AppContainer) {
    try {
        container.authRepository.refreshMe()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        // 忽略：网络抖动时保留旧会话，下次进入页面会再刷新。
    }
}

/** 邮箱掩码：保留本地部分前 1-2 位，其余用 * 代替（a**@example.com）。 */
private fun maskEmail(raw: String): String {
    val email = raw.trim()
    val at = email.indexOf('@')
    if (at <= 0) return email.ifBlank { "—" }
    val local = email.substring(0, at)
    val keep = local.take(2)
    val masked = keep + "*".repeat(maxOf(local.length - keep.length, 2))
    return masked + email.substring(at)
}

package top.crazying.forum.feature.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.crazying.forum.core.ui.components.YjButton
import top.crazying.forum.core.ui.components.YjCard
import top.crazying.forum.core.ui.components.YjIconType
import top.crazying.forum.core.ui.components.YjText
import top.crazying.forum.core.ui.components.YjTextButton
import top.crazying.forum.core.ui.components.YjTextField
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjSpacing
import top.crazying.forum.data.repository.AuthRepository

private enum class AuthMode { Login, Register, Reset }

@Composable
fun AuthScreen(
    repository: AuthRepository,
    onToast: (String, Boolean) -> Unit,
) {
    var mode by remember { mutableStateOf(AuthMode.Login) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var countdown by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(countdown) {
        if (countdown > 0) {
            delay(1000)
            countdown -= 1
        }
    }

    fun fail(message: String?) = onToast(message?.takeIf { it.isNotBlank() } ?: "操作失败，请稍后再试", false)

    fun doLogin() {
        if (busy) return
        if (name.isBlank() || password.isBlank()) return onToast("请输入账号和密码", false)
        busy = true
        scope.launch {
            repository.login(name.trim(), password)
                .onFailure { fail(it.message) }
            busy = false
        }
    }

    fun sendCode() {
        if (busy || countdown > 0) return
        if (email.isBlank()) return onToast("请输入邮箱", false)
        busy = true
        scope.launch {
            repository.sendRegisterCode(email.trim())
                .onSuccess {
                    onToast("验证码已发送，请查收邮箱", true)
                    countdown = 60
                }
                .onFailure { fail(it.message) }
            busy = false
        }
    }

    fun doRegister() {
        if (busy) return
        if (name.isBlank() || email.isBlank() || password.isBlank() || code.isBlank()) {
            return onToast("请填写完整信息", false)
        }
        if (password.length < 8) return onToast("密码至少 8 位", false)
        if (password != confirm) return onToast("两次密码不一致", false)
        busy = true
        scope.launch {
            repository.register(name.trim(), email.trim(), password, code.trim())
                .onFailure { fail(it.message) }
            busy = false
        }
    }

    fun doReset() {
        if (busy) return
        if (email.isBlank()) return onToast("请输入邮箱", false)
        busy = true
        scope.launch {
            repository.sendResetLink(email.trim())
                .onSuccess { onToast("重置链接已发送至邮箱，请前往邮箱打开", true) }
                .onFailure { fail(it.message) }
            busy = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(YjDesign.colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(YjSpacing.lg),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            YjText("YJLT · FORUM", style = YjDesign.typography.label, color = YjDesign.colors.textTertiary)
            YjText("妖精论坛", style = YjDesign.typography.display, color = YjDesign.colors.textPrimary)
            YjText(
                text = "罗小黑战记 · 非官方同人社区",
                style = YjDesign.typography.caption,
                color = YjDesign.colors.textTertiary,
            )
        }

        YjCard(modifier = Modifier.fillMaxWidth()) {
            when (mode) {
                AuthMode.Login -> {
                    YjText("欢迎回来", style = YjDesign.typography.title, color = YjDesign.colors.textPrimary)
                    YjTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = "账号",
                        placeholder = "用户名或邮箱",
                        leadingIcon = YjIconType.Profile,
                    )
                    YjTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = "密码",
                        placeholder = "输入密码",
                        leadingIcon = YjIconType.Lock,
                        password = true,
                        imeAction = ImeAction.Done,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        YjText(
                            text = "登录状态可保持 14 天",
                            style = YjDesign.typography.label,
                            color = YjDesign.colors.textTertiary,
                            modifier = Modifier.weight(1f),
                        )
                        YjTextButton(text = "忘记密码？", onClick = { mode = AuthMode.Reset })
                    }
                    YjButton(
                        text = "登录",
                        onClick = { doLogin() },
                        modifier = Modifier.fillMaxWidth(),
                        loading = busy,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        YjText("还没有账号？", style = YjDesign.typography.caption, color = YjDesign.colors.textTertiary)
                        YjTextButton(text = "注册", onClick = { mode = AuthMode.Register })
                    }
                }

                AuthMode.Register -> {
                    YjText("加入我们", style = YjDesign.typography.title, color = YjDesign.colors.textPrimary)
                    YjTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = "用户名",
                        placeholder = "2-20 个字符",
                        leadingIcon = YjIconType.Profile,
                    )
                    YjTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = "邮箱",
                        placeholder = "用于接收验证码",
                        leadingIcon = YjIconType.Mail,
                        keyboardType = KeyboardType.Email,
                    )
                    YjTextField(
                        value = code,
                        onValueChange = { code = it.filter(Char::isDigit).take(6) },
                        label = "验证码",
                        placeholder = "6 位数字",
                        leadingIcon = YjIconType.Check,
                        keyboardType = KeyboardType.Number,
                        trailing = {
                            YjTextButton(
                                text = if (countdown > 0) "${countdown}s" else "获取验证码",
                                enabled = countdown == 0 && !busy,
                                onClick = { sendCode() },
                            )
                        },
                    )
                    YjTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = "密码",
                        placeholder = "至少 8 位，含字母和数字",
                        leadingIcon = YjIconType.Lock,
                        password = true,
                    )
                    YjTextField(
                        value = confirm,
                        onValueChange = { confirm = it },
                        label = "确认密码",
                        placeholder = "再次输入密码",
                        leadingIcon = YjIconType.Lock,
                        password = true,
                        imeAction = ImeAction.Done,
                        error = if (confirm.isNotBlank() && confirm != password) "两次密码不一致" else null,
                    )
                    YjButton(
                        text = "注册",
                        onClick = { doRegister() },
                        modifier = Modifier.fillMaxWidth(),
                        loading = busy,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        YjText("已有账号？", style = YjDesign.typography.caption, color = YjDesign.colors.textTertiary)
                        YjTextButton(text = "返回登录", onClick = { mode = AuthMode.Login })
                    }
                }

                AuthMode.Reset -> {
                    YjText("重置密码", style = YjDesign.typography.title, color = YjDesign.colors.textPrimary)
                    YjText(
                        text = "输入注册邮箱，我们会发送重置链接。打开邮件中的链接即可设置新密码。",
                        style = YjDesign.typography.caption,
                        color = YjDesign.colors.textTertiary,
                    )
                    YjTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = "注册邮箱",
                        placeholder = "example@mail.com",
                        leadingIcon = YjIconType.Mail,
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Done,
                    )
                    YjButton(
                        text = "发送重置链接",
                        onClick = { doReset() },
                        modifier = Modifier.fillMaxWidth(),
                        loading = busy,
                    )
                    YjButton(
                        text = "返回登录",
                        onClick = { mode = AuthMode.Login },
                        modifier = Modifier.fillMaxWidth(),
                        variant = top.crazying.forum.core.ui.components.YjButtonVariant.Secondary,
                    )
                }
            }
        }

        Spacer(Modifier.height(4.dp))
        YjText(
            text = "请妥善保管账号与密码，不要与他人共享。\n继续即表示你已阅读并同意《服务条款》与《隐私政策》。",
            style = YjDesign.typography.label,
            color = YjDesign.colors.textTertiary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

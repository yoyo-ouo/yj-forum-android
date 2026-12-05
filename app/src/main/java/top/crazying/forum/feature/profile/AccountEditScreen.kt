package top.crazying.forum.feature.profile

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import top.crazying.forum.core.net.ApiException
import top.crazying.forum.core.ui.components.YjAvatar
import top.crazying.forum.core.ui.components.YjButton
import top.crazying.forum.core.ui.components.YjButtonVariant
import top.crazying.forum.core.ui.components.YjCard
import top.crazying.forum.core.ui.components.YjEmpty
import top.crazying.forum.core.ui.components.YjText
import top.crazying.forum.core.ui.components.YjTextField
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjSpacing
import top.crazying.forum.core.util.resolveMediaUrl
import top.crazying.forum.data.remote.dto.UpdateProfileRequest
import top.crazying.forum.data.remote.dto.UserDto
import top.crazying.forum.data.repository.SessionState
import top.crazying.forum.di.AppContainer
import java.time.DateTimeException
import java.time.LocalDate
import java.util.Locale

/** 账户资料：头像（URL / 相册上传）、用户名、简介、地区、性别、出生日期。 */
@Composable
fun AccountEditScreen(container: AppContainer, onBack: () -> Unit) {
    val session by container.authRepository.state.collectAsState()
    val user = (session as? SessionState.LoggedIn)?.user

    ProfilePage(title = "账户资料", onBack = onBack) {
        if (user == null) {
            YjEmpty(text = "登录后可编辑账户资料", modifier = Modifier.fillMaxSize())
            return@ProfilePage
        }
        AccountEditForm(container = container, user = user, onBack = onBack)
    }
}

@Composable
private fun AccountEditForm(container: AppContainer, user: UserDto, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var avatarUrl by remember(user.id) { mutableStateOf(user.avatar) }
    var name by remember(user.id) { mutableStateOf(user.name) }
    var intro by remember(user.id) { mutableStateOf(user.intro) }
    var region by remember(user.id) { mutableStateOf(user.region) }
    var gender by remember(user.id) { mutableIntStateOf(user.gender.coerceIn(0, 2)) }
    val initialBirth = remember(user.id) { parseBirthDate(user.age) }
    var birthYear by remember(user.id) { mutableStateOf(initialBirth?.year?.toString().orEmpty()) }
    var birthMonth by remember(user.id) { mutableStateOf(initialBirth?.monthValue?.toString().orEmpty()) }
    var birthDay by remember(user.id) { mutableStateOf(initialBirth?.dayOfMonth?.toString().orEmpty()) }

    var saving by remember(user.id) { mutableStateOf(false) }
    var uploading by remember(user.id) { mutableStateOf(false) }
    var nameError by remember(user.id) { mutableStateOf<String?>(null) }
    var introError by remember(user.id) { mutableStateOf<String?>(null) }
    var regionError by remember(user.id) { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null && !uploading && !saving) {
            uploading = true
            scope.launch {
                try {
                    val file = AvatarImageProcessor.prepare(context, uri)
                    val uploaded = try {
                        container.userRepository.uploadAvatar(file)
                    } finally {
                        file.delete()
                    }
                    if (uploaded.isBlank()) {
                        container.toast.error("头像上传失败，请稍后再试")
                    } else {
                        avatarUrl = uploaded
                        container.toast.success("头像已上传")
                    }
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    container.toast.error(
                        error.message?.takeIf { it.isNotBlank() } ?: "头像上传失败，请稍后再试",
                    )
                } finally {
                    uploading = false
                }
            }
        }
    }

    fun pickAvatar() {
        if (uploading || saving) return
        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    fun save() {
        if (saving || uploading) return
        val trimmedName = name.trim()
        val trimmedIntro = intro.trim()
        val trimmedRegion = region.trim()
        nameError = if (codePointLength(trimmedName) !in 2..20) "用户名需 2-20 个字符" else null
        introError = if (codePointLength(trimmedIntro) > 200) "简介最多 200 字" else null
        regionError = if (codePointLength(trimmedRegion) > 50) "地区最多 50 字" else null
        if (nameError != null || introError != null || regionError != null) {
            container.toast.error(nameError ?: introError ?: regionError ?: "请检查输入")
            return
        }

        val hasAnyBirth = birthYear.isNotBlank() || birthMonth.isNotBlank() || birthDay.isNotBlank()
        var birthDate: LocalDate? = null
        if (hasAnyBirth) {
            val year = birthYear.toIntOrNull()
            val month = birthMonth.toIntOrNull()
            val day = birthDay.toIntOrNull()
            val parsed = if (year != null && month != null && day != null) {
                try {
                    LocalDate.of(year, month, day)
                } catch (_: DateTimeException) {
                    null
                }
            } else {
                null
            }
            if (parsed == null || parsed.isAfter(LocalDate.now())) {
                container.toast.error("请检查出生日期")
                return
            }
            birthDate = parsed
        }
        val ageText = birthDate?.let {
            String.format(Locale.ROOT, "%04d-%02d-%02d", it.year, it.monthValue, it.dayOfMonth)
        }

        val trimmedAvatar = avatarUrl.trim()
        val request = UpdateProfileRequest(
            name = if (trimmedName != user.name) trimmedName else null,
            gender = gender,
            age = ageText,
            intro = trimmedIntro,
            region = trimmedRegion,
            // 头像未改动时不回传，避免历史遗留的非 URL 旧值被服务端校验拦下；上传/手改后才有差异。
            avatar = trimmedAvatar.takeIf { it.isNotBlank() && it != user.avatar },
        )
        saving = true
        scope.launch {
            try {
                container.userRepository.updateProfile(request)
                container.authRepository.refreshMe()
                container.toast.success("保存成功")
                onBack()
            } catch (error: ApiException) {
                container.toast.error(error.message)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                container.toast.error(error.message?.takeIf { it.isNotBlank() } ?: "保存失败，请稍后再试")
            } finally {
                saving = false
            }
        }
    }

    ProfileContent(
        modifier = Modifier.imePadding(),
        verticalArrangement = Arrangement.spacedBy(YjSpacing.md),
    ) {
        YjCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(YjSpacing.md),
            ) {
                YjAvatar(
                    url = resolveMediaUrl(avatarUrl),
                    name = name.ifBlank { user.name },
                    size = 72.dp,
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    YjText(
                        text = "头像",
                        style = YjDesign.typography.bodyStrong,
                        color = YjDesign.colors.textPrimary,
                    )
                    YjText(
                        text = "从相册选择，自动居中裁剪为 400×400",
                        style = YjDesign.typography.caption,
                        color = YjDesign.colors.textTertiary,
                    )
                }
                YjButton(
                    text = "选择图片",
                    onClick = { pickAvatar() },
                    enabled = !uploading && !saving,
                    loading = uploading,
                    variant = YjButtonVariant.Secondary,
                )
            }
            YjTextField(
                value = avatarUrl,
                onValueChange = { avatarUrl = it },
                label = "头像地址",
                placeholder = "https://…",
                singleLine = true,
                enabled = !uploading && !saving,
            )
        }

        YjCard(modifier = Modifier.fillMaxWidth()) {
            YjTextField(
                value = name,
                onValueChange = {
                    name = it.take(60)
                    nameError = null
                },
                label = "用户名",
                placeholder = "2-20 个字符",
                singleLine = true,
                enabled = !saving,
                error = nameError,
                counter = "${codePointLength(name.trim())}/20",
            )
            YjTextField(
                value = intro,
                onValueChange = {
                    intro = it.take(400)
                    introError = null
                },
                label = "简介",
                placeholder = "用一句话介绍自己",
                singleLine = false,
                minLines = 3,
                maxLines = 6,
                enabled = !saving,
                error = introError,
                counter = "${codePointLength(intro.trim())}/200",
            )
            YjTextField(
                value = region,
                onValueChange = {
                    region = it.take(100)
                    regionError = null
                },
                label = "地区",
                placeholder = "例如：上海",
                singleLine = true,
                enabled = !saving,
                error = regionError,
                counter = "${codePointLength(region.trim())}/50",
            )

            ProfileFieldLabel("性别")
            Row(horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm)) {
                GenderOption(label = "男", selected = gender == 1, enabled = !saving) { gender = 1 }
                GenderOption(label = "女", selected = gender == 2, enabled = !saving) { gender = 2 }
                GenderOption(label = "保密", selected = gender == 0, enabled = !saving) { gender = 0 }
            }

            ProfileFieldLabel("出生日期")
            Row(horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm)) {
                YjTextField(
                    value = birthYear,
                    onValueChange = { birthYear = it.filter(Char::isDigit).take(4) },
                    modifier = Modifier.weight(1.3f),
                    placeholder = "年",
                    singleLine = true,
                    enabled = !saving,
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next,
                )
                YjTextField(
                    value = birthMonth,
                    onValueChange = { birthMonth = it.filter(Char::isDigit).take(2) },
                    modifier = Modifier.weight(1f),
                    placeholder = "月",
                    singleLine = true,
                    enabled = !saving,
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next,
                )
                YjTextField(
                    value = birthDay,
                    onValueChange = { birthDay = it.filter(Char::isDigit).take(2) },
                    modifier = Modifier.weight(1f),
                    placeholder = "日",
                    singleLine = true,
                    enabled = !saving,
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done,
                )
            }
        }

        YjButton(
            text = "保存",
            onClick = { save() },
            modifier = Modifier.fillMaxWidth(),
            enabled = !saving && !uploading,
            loading = saving,
        )
        Spacer(Modifier.height(YjSpacing.xxl))
    }
}

/** 性别三选一：扁平色块，选中所用主色底。 */
@Composable
private fun RowScope.GenderOption(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = YjDesign.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val background = when {
        !enabled -> colors.surfaceAlt
        selected -> if (pressed) colors.primaryPressed else colors.primary
        pressed -> colors.primarySoft
        else -> colors.surfaceAlt
    }
    Box(
        modifier = Modifier
            .weight(1f)
            .heightIn(min = 44.dp)
            .clip(YjDesign.shapes.button)
            .background(background)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        YjText(
            text = label,
            style = YjDesign.typography.bodyStrong,
            color = if (selected) colors.onPrimary else colors.textSecondary,
            maxLines = 1,
        )
    }
}

/** age 多为 yyyy-MM-dd；兼容带时间的旧值，取前 10 位。 */
private fun parseBirthDate(raw: String): LocalDate? {
    val value = raw.trim()
    if (value.length < 10) return null
    return try {
        LocalDate.parse(value.take(10))
    } catch (_: DateTimeException) {
        null
    }
}

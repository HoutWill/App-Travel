package com.example.travelapp.feature.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.travelapp.R
import com.example.travelapp.core.designsystem.component.AppButton
import com.example.travelapp.core.designsystem.component.AppOutlinedButton
import com.example.travelapp.core.designsystem.component.AppTopBar
import com.example.travelapp.core.designsystem.component.SegmentedToggle
import com.example.travelapp.core.designsystem.theme.TravelAppTheme
import com.example.travelapp.core.i18n.tr
import com.example.travelapp.domain.model.UserAccount
import com.example.travelapp.domain.model.UserRole

@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    onOpenTrips: () -> Unit,
    onOpenRoutes: () -> Unit,
    onOpenSaved: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AppTopBar(
                title = if (state.currentUser != null) {
                    tr("Profile", "ប្រវត្តិរូប", "个人主页")
                } else {
                    tr("Account", "គណនី", "账号")
                },
                onBack = onBack,
            )
        },
    ) { innerPadding ->
        when {
            state.isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }

            state.currentUser != null -> {
                SignedInProfileContent(
                    user = state.currentUser!!,
                    userRole = state.userRole,
                    onOpenTrips = onOpenTrips,
                    onOpenRoutes = onOpenRoutes,
                    onOpenSaved = onOpenSaved,
                    onSignOut = viewModel::onSignOut,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                )
            }

            else -> {
                AuthFormContent(
                    mode = state.authMode,
                    isSubmitting = state.isSubmitting,
                    errorMessage = state.errorMessage,
                    onModeChange = viewModel::onModeChange,
                    onClearError = viewModel::onClearError,
                    onSignIn = viewModel::onSignIn,
                    onSignUp = viewModel::onSignUp,
                    onContinueAsGuest = onBack,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding)
                        .imePadding()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                )
            }
        }
    }
}

@Composable
private fun AuthFormContent(
    mode: AuthMode,
    isSubmitting: Boolean,
    errorMessage: String?,
    onModeChange: (AuthMode) -> Unit,
    onClearError: () -> Unit,
    onSignIn: (String, String) -> Unit,
    onSignUp: (String, String, String) -> Unit,
    onContinueAsGuest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = TravelAppTheme.colors
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Spacer(Modifier.height(8.dp))
        Image(
            painter = painterResource(id = R.drawable.ic_brand_logo),
            contentDescription = stringResource(R.string.app_name),
            modifier = Modifier
                .size(68.dp)
                .clip(RoundedCornerShape(18.dp)),
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = if (mode == AuthMode.SIGN_IN) {
                    tr("Welcome back", "សូមស្វាគមន៍ត្រឡប់មកវិញ", "欢迎回来")
                } else {
                    tr("Create account", "បង្កើតគណនី", "创建账号")
                },
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = tr(
                    "Saved offline on this device. No internet needed.",
                    "រក្សាទុកក្នុងឧបករណ៍នេះ។ មិនត្រូវការអ៊ីនធឺណិតទេ។",
                    "离线保存在本机，无需联网即可使用。",
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }

        val signInLabel = tr("Sign in", "ចូលគណនី", "登录")
        val signUpLabel = tr("Create account", "បង្កើតគណនី", "注册")
        SegmentedToggle(
            options = AuthMode.entries,
            selected = mode,
            labelOf = { if (it == AuthMode.SIGN_IN) signInLabel else signUpLabel },
            onSelect = onModeChange,
            expandOptions = true,
            modifier = Modifier.fillMaxWidth(),
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = colors.mutedSurface,
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (mode == AuthMode.SIGN_UP) {
                    AuthInputField(
                        value = name,
                        onValueChange = {
                            name = it
                            onClearError()
                        },
                        label = tr("Full name", "ឈ្មោះពេញ", "姓名"),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Next,
                        ),
                    )
                }

                AuthInputField(
                    value = email,
                    onValueChange = {
                        email = it
                        onClearError()
                    },
                    label = tr("Email", "អ៊ីមែល", "邮箱"),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next,
                    ),
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        onClearError()
                    },
                    label = { Text(tr("Password", "ពាក្យសម្ងាត់", "密码")) },
                    singleLine = true,
                    visualTransformation = if (passwordVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) {
                                    Icons.Rounded.VisibilityOff
                                } else {
                                    Icons.Rounded.Visibility
                                },
                                contentDescription = if (passwordVisible) "Hide password" else "Show password",
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = colors.border,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                Spacer(Modifier.height(4.dp))
                AppButton(
                    text = if (isSubmitting) {
                        tr("Please wait...", "សូមរង់ចាំ...", "请稍候...")
                    } else if (mode == AuthMode.SIGN_IN) {
                        signInLabel
                    } else {
                        signUpLabel
                    },
                    enabled = !isSubmitting,
                    onClick = {
                        if (mode == AuthMode.SIGN_IN) {
                            onSignIn(email, password)
                        } else {
                            onSignUp(name, email, password)
                        }
                    },
                )
            }
        }

        TextButton(onClick = onContinueAsGuest) {
            Text(
                text = tr("Continue as guest", "បន្តជាភ្ញៀវ", "以游客身份继续"),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AuthInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    keyboardOptions: KeyboardOptions,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = keyboardOptions,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = TravelAppTheme.colors.border,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun SignedInProfileContent(
    user: UserAccount,
    userRole: UserRole,
    onOpenTrips: () -> Unit,
    onOpenRoutes: () -> Unit,
    onOpenSaved: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = TravelAppTheme.colors
    val initial = user.name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "U"

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .size(86.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = initial,
                style = MaterialTheme.typography.displaySmall.copy(
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = MaterialTheme.colorScheme.onPrimary,
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = user.name,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = user.email,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(colors.mutedSurface)
                    .padding(horizontal = 14.dp, vertical = 5.dp),
            ) {
                Text(
                    text = userRole.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = colors.mutedSurface,
        ) {
            Column(
                modifier = Modifier.padding(vertical = 6.dp),
            ) {
                ProfileShortcutRow(
                    icon = Icons.Rounded.CalendarMonth,
                    title = tr("Trips", "ដំណើរកម្សាន្ត", "行程"),
                    subtitle = tr("View your day plans", "មើលផែនការប្រចាំថ្ងៃរបស់អ្នក", "查看你的每日行程"),
                    onClick = onOpenTrips,
                )
                ProfileShortcutRow(
                    icon = Icons.Rounded.Route,
                    title = tr("Routes", "ផ្លូវធ្វើដំណើរ", "交通路线"),
                    subtitle = tr("Bus and taxi guide", "មគ្គុទ្ទេសក៍ឡានក្រុង និងតាក់ស៊ី", "巴士与包车出行指南"),
                    onClick = onOpenRoutes,
                )
                ProfileShortcutRow(
                    icon = Icons.Rounded.BookmarkBorder,
                    title = stringResource(R.string.nav_saved),
                    subtitle = tr("Saved places", "ទីកន្លែងដែលបានរក្សាទុក", "我收藏的地点"),
                    onClick = onOpenSaved,
                )
            }
        }

        Spacer(Modifier.height(4.dp))
        AppOutlinedButton(
            text = tr("Sign out", "ចាកចេញ", "退出登录"),
            icon = Icons.AutoMirrored.Rounded.Logout,
            onClick = onSignOut,
            isDanger = true,
        )
    }
}

@Composable
private fun ProfileShortcutRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surface),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
    }
}

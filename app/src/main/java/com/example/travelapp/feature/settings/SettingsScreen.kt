package com.example.travelapp.feature.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Traffic
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.travelapp.R
import com.example.travelapp.core.designsystem.component.AppButton
import com.example.travelapp.core.designsystem.component.BrandTopBar
import com.example.travelapp.core.designsystem.component.ConfirmDialog
import com.example.travelapp.core.designsystem.theme.TravelAppTheme
import com.example.travelapp.core.i18n.localizedLabel
import com.example.travelapp.core.i18n.localizedProvince
import com.example.travelapp.core.i18n.tr
import com.example.travelapp.core.util.AppStorageHelper
import com.example.travelapp.data.local.routes.CambodiaRoutesData
import com.example.travelapp.domain.model.AppLanguage
import com.example.travelapp.domain.model.ThemeMode
import kotlinx.coroutines.launch

private enum class SettingsPicker {
    LANGUAGE,
    THEME,
    CURRENCY,
    DISTANCE,
    START_CITY,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    contentPadding: PaddingValues,
    onOpenSaved: () -> Unit,
    onOpenProfile: () -> Unit,
    onReplayIntro: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val colors = TravelAppTheme.colors
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val versionName = remember { AppStorageHelper.getAppVersionName(context) }

    var activePicker by remember { mutableStateOf<SettingsPicker?>(null) }
    var showPrivacySheet by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.refreshStorageStats()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = contentPadding.calculateBottomPadding()),
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = contentPadding.calculateTopPadding() + innerPadding.calculateTopPadding() + 18.dp,
                bottom = contentPadding.calculateBottomPadding() + innerPadding.calculateBottomPadding() + 36.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            item(key = "header", contentType = "header") {
                BrandTopBar(
                    title = stringResource(R.string.nav_settings),
                    profileName = state.currentUserName,
                    onProfileClick = onOpenProfile,
                    onSavedClick = onOpenSaved,
                    savedCount = state.savedCount,
                    horizontalPadding = 0.dp,
                )
            }

            // Profile hero card
            item(key = "profile_card", contentType = "profile_card") {
                val initial = state.currentUserName?.trim()?.firstOrNull()?.uppercaseChar()?.toString()
                Surface(
                    onClick = onOpenProfile,
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(
                                    if (initial != null) MaterialTheme.colorScheme.primary
                                    else colors.localBg,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (initial != null) {
                                Text(
                                    text = initial,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.PersonOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = state.currentUserName ?: tr("Guest traveler", "អ្នកដំណើរភ្ញៀវ", "游客"),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (state.currentUserName != null) {
                                    tr("Account & profile", "គណនី និងប្រវត្តិរូប", "账号与资料")
                                } else {
                                    tr("Sign in to sync your profile", "ចូលគណនីដើម្បីរក្សាប្រវត្តិរូប", "登录以同步资料")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }

            // Section 1: Preferences
            item(key = "preferences", contentType = "group") {
                SettingsGroup(title = tr("PREFERENCES", "ការកំណត់ផ្ទាល់ខ្លួន", "偏好设置")) {
                    SettingsValueRow(
                        icon = Icons.Rounded.Language,
                        title = tr("Language", "ភាសា", "语言"),
                        value = state.appLanguage.nativeLabel,
                        onClick = { activePicker = SettingsPicker.LANGUAGE },
                    )
                    SettingsDivider()
                    SettingsValueRow(
                        icon = Icons.Rounded.DarkMode,
                        title = tr("Appearance", "រូបរាង", "外观"),
                        value = state.themeMode.localizedLabel(),
                        onClick = { activePicker = SettingsPicker.THEME },
                    )
                    SettingsDivider()
                    SettingsValueRow(
                        icon = Icons.Rounded.Payments,
                        title = tr("Currency", "រូបិយប័ណ្ណ", "货币"),
                        value = if (state.showKhrPrimary) "Riel (៛)" else "USD ($)",
                        onClick = { activePicker = SettingsPicker.CURRENCY },
                    )
                    SettingsDivider()
                    SettingsValueRow(
                        icon = Icons.Rounded.Straighten,
                        title = tr("Distance", "ចម្ងាយ", "距离单位"),
                        value = if (state.useMiles) tr("Miles", "ម៉ាយល៍", "英里") else tr("Kilometers", "គីឡូម៉ែត្រ", "公里"),
                        onClick = { activePicker = SettingsPicker.DISTANCE },
                    )
                    SettingsDivider()
                    SettingsValueRow(
                        icon = Icons.Rounded.LocationOn,
                        title = tr("Start city", "ទីក្រុងចាប់ផ្តើម", "出发城市"),
                        value = localizedProvince(state.defaultStartCity),
                        onClick = { activePicker = SettingsPicker.START_CITY },
                    )
                    SettingsDivider()
                    SettingsZoomRow(
                        zoom = state.displayZoom,
                        onZoomOut = { viewModel.onDisplayZoomChange(state.displayZoom - 0.05f) },
                        onZoomReset = { viewModel.onDisplayZoomChange(1.0f) },
                        onZoomIn = { viewModel.onDisplayZoomChange(state.displayZoom + 0.05f) },
                    )
                    SettingsDivider()
                    SettingsToggleRow(
                        icon = Icons.Rounded.FormatSize,
                        title = tr("Large text", "អក្សរធំ", "大号字体"),
                        checked = state.largeTextEnabled,
                        onCheckedChange = viewModel::onLargeTextChange,
                    )
                    SettingsDivider()
                    SettingsToggleRow(
                        icon = Icons.Rounded.Translate,
                        title = tr("Khmer place names", "បង្ហាញឈ្មោះជាភាសាខ្មែរ", "显示高棉语地名"),
                        checked = state.showKhmerNames,
                        onCheckedChange = viewModel::onShowKhmerNamesChange,
                    )
                }
            }

            // Section 2: Map Add-ons
            item(key = "map_addons", contentType = "group") {
                SettingsGroup(title = tr("MAP ADD-ONS", "ផ្នែកបន្ថែមផែនទី", "地图扩展")) {
                    SettingsToggleRow(
                        icon = Icons.Rounded.Traffic,
                        title = tr("Road signs & lights", "ផ្លាក និងភ្លើងសញ្ញា", "路标与信号灯"),
                        checked = state.showDrivingSigns,
                        onCheckedChange = viewModel::onShowDrivingSignsChange,
                    )
                    SettingsDivider()
                    SettingsToggleRow(
                        icon = Icons.Rounded.Directions,
                        title = tr("Street name signs", "ផ្លាកឈ្មោះផ្លូវ", "道路名称标牌"),
                        checked = state.showStreetSigns,
                        onCheckedChange = viewModel::onShowStreetSignsChange,
                    )
                }
            }

            // Section 3: Storage & Data
            item(key = "storage_data", contentType = "group") {
                SettingsGroup(title = tr("STORAGE & DATA", "ទិន្នន័យ និងការផ្ទុក", "存储与数据")) {
                    SettingsValueRow(
                        icon = Icons.Rounded.Bookmark,
                        title = tr("Saved places", "កន្លែងបានរក្សាទុក", "收藏景点"),
                        value = state.savedCount.toString(),
                        onClick = onOpenSaved,
                    )
                    SettingsDivider()
                    SettingsToggleRow(
                        icon = Icons.Rounded.Map,
                        title = tr("Offline map cache", "រក្សាទុកផែនទីក្រៅបណ្តាញ", "离线地图缓存"),
                        checked = state.offlineMapCache,
                        onCheckedChange = viewModel::onOfflineMapCacheChange,
                    )
                    SettingsDivider()
                    SettingsValueRow(
                        icon = Icons.Rounded.CleaningServices,
                        title = tr("Clear cache", "សម្អាតឃ្លាំងសម្ងាត់", "清理缓存"),
                        value = state.cacheSizeLabel,
                        onClick = {
                            viewModel.onClearCache { msg ->
                                scope.launch { snackbarHostState.showSnackbar(msg) }
                            }
                        },
                    )
                    SettingsDivider()
                    SettingsValueRow(
                        icon = Icons.Rounded.FileUpload,
                        title = tr("Export trips", "នាំចេញដំណើរកម្សាន្ត", "导出行程"),
                        value = "${state.tripsCount}",
                        onClick = {
                            viewModel.onExportTripsBackup { backupText ->
                                AppStorageHelper.shareText(
                                    context = context,
                                    subject = "Tov Na Backup",
                                    body = backupText,
                                )
                            }
                        },
                    )
                }
            }

            // Section 3: Support & About
            item(key = "support_about", contentType = "group") {
                SettingsGroup(title = tr("APP", "កម្មវិធី", "应用")) {
                    SettingsValueRow(
                        icon = Icons.AutoMirrored.Rounded.HelpOutline,
                        title = tr("App guide", "របៀបប្រើប្រាស់កម្មវិធី", "使用指南"),
                        value = tr("Replay", "មើលម្តងទៀត", "重新查看"),
                        onClick = {
                            com.example.travelapp.data.local.travel.OnboardingHintsStore.resetAll(context)
                            onReplayIntro()
                        },
                    )
                    SettingsDivider()
                    SettingsValueRow(
                        icon = Icons.Rounded.NotificationsNone,
                        title = tr("Notifications", "ការជូនដំណឹង", "通知"),
                        onClick = { AppStorageHelper.openAppNotificationSettings(context) },
                    )
                    SettingsDivider()
                    SettingsValueRow(
                        icon = Icons.Rounded.Share,
                        title = tr("Share app", "ចែករំលែកកម្មវិធី", "分享应用"),
                        onClick = { AppStorageHelper.shareApp(context) },
                    )
                    SettingsDivider()
                    SettingsValueRow(
                        icon = Icons.Rounded.PrivacyTip,
                        title = tr("Privacy & offline data", "ឯកជនភាព និងទិន្នន័យក្រៅបណ្តាញ", "隐私与离线数据"),
                        onClick = { showPrivacySheet = true },
                    )
                    SettingsDivider()
                    SettingsValueRow(
                        icon = Icons.Rounded.RestartAlt,
                        title = tr("Reset settings", "កំណត់ការកំណត់ឡើងវិញ", "重置设置"),
                        tint = MaterialTheme.colorScheme.error,
                        showChevron = false,
                        onClick = { showResetDialog = true },
                    )
                }
            }

            item(key = "version_footer", contentType = "footer") {
                Text(
                    text = "Tov Na   v$versionName",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                )
            }
        }
    }

    // Option Picker Bottom Sheets
    when (activePicker) {
        SettingsPicker.LANGUAGE -> {
            SettingsChoiceSheet(
                title = tr("Language", "ភាសា", "选择语言"),
                options = AppLanguage.entries.map { it.displayName to it },
                selected = state.appLanguage,
                onSelect = {
                    viewModel.onAppLanguageChange(it)
                    activePicker = null
                },
                onDismiss = { activePicker = null },
            )
        }
        SettingsPicker.THEME -> {
            SettingsChoiceSheet(
                title = tr("Appearance", "រូបរាង", "外观"),
                options = ThemeMode.entries.map { it.localizedLabel() to it },
                selected = state.themeMode,
                onSelect = {
                    viewModel.onThemeModeChange(it)
                    activePicker = null
                },
                onDismiss = { activePicker = null },
            )
        }
        SettingsPicker.CURRENCY -> {
            SettingsChoiceSheet(
                title = tr("Currency", "រូបិយប័ណ្ណ", "货币"),
                options = listOf("USD ($)" to false, "Riel (៛)" to true),
                selected = state.showKhrPrimary,
                onSelect = {
                    viewModel.onCurrencyChange(it)
                    activePicker = null
                },
                onDismiss = { activePicker = null },
            )
        }
        SettingsPicker.DISTANCE -> {
            SettingsChoiceSheet(
                title = tr("Distance unit", "ឯកតាចម្ងាយ", "距离单位"),
                options = listOf(
                    tr("Kilometers (km)", "គីឡូម៉ែត្រ (km)", "公里 (km)") to false,
                    tr("Miles (mi)", "ម៉ាយល៍ (mi)", "英里 (mi)") to true,
                ),
                selected = state.useMiles,
                onSelect = {
                    viewModel.onUseMilesChange(it)
                    activePicker = null
                },
                onDismiss = { activePicker = null },
            )
        }
        SettingsPicker.START_CITY -> {
            SettingsChoiceSheet(
                title = tr("Start city", "ទីក្រុងចាប់ផ្តើម", "出发城市"),
                options = CambodiaRoutesData.cities.map { localizedProvince(it) to it },
                selected = state.defaultStartCity,
                scrollable = true,
                onSelect = {
                    viewModel.onDefaultStartCityChange(it)
                    activePicker = null
                },
                onDismiss = { activePicker = null },
            )
        }
        null -> Unit
    }

    if (showPrivacySheet) {
        ModalBottomSheet(
            onDismissRequest = { showPrivacySheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = tr("Privacy & offline data", "ឯកជនភាព និងទិន្នន័យក្រៅបណ្តាញ", "隐私与离线数据"),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = tr(
                        "Your trips, expenses, saved places, and preferences stay locally on this device.",
                        "ដំណើរកម្សាន្ត ចំណាយ កន្លែងដែលបានរក្សាទុក និងការកំណត់របស់អ្នកត្រូវបានរក្សាទុកតែលើឧបករណ៍នេះប៉ុណ្ណោះ។",
                        "您的行程、开销、收藏地点和偏好设置均仅保存在本设备本地。",
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = tr(
                        "No tracking, no ads, and no personal uploads. Internet is only used for map tiles and external links you open.",
                        "គ្មានការតាមដាន គ្មានពាណិជ្ជកម្ម និងគ្មានការផ្ទុកទិន្នន័យផ្ទាល់ខ្លួនឡើងទេ។ អ៊ីនធឺណិតត្រូវបានប្រើតែសម្រាប់ផែនទី និងតំណខាងក្រៅដែលអ្នកបើកប៉ុណ្ណោះ។",
                        "无追踪、无广告、无个人数据上传。网络仅用于加载地图瓦片及您主动打开的外部链接。",
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(4.dp))
                AppButton(
                    text = tr("Done", "រួចរាល់", "完成"),
                    onClick = { showPrivacySheet = false },
                )
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showResetDialog) {
        val resetDoneMessage = tr("Settings reset", "បានកំណត់ការកំណត់ឡើងវិញ", "设置已重置")
        ConfirmDialog(
            title = tr("Reset settings?", "កំណត់ការកំណត់ឡើងវិញ?", "重置设置？"),
            body = tr(
                "Restore appearance, currency, distance, and toggles to defaults.",
                "ស្តាររូបរាង រូបិយប័ណ្ណ ចម្ងាយ និងកុងតាក់ទាំងអស់ទៅលំនាំដើមវិញ។",
                "将外观、货币、距离单位和各项开关恢复为默认设置。",
            ),
            confirmLabel = stringResource(R.string.action_reset),
            onConfirm = {
                viewModel.onResetSettings()
                showResetDialog = false
                scope.launch { snackbarHostState.showSnackbar(resetDoneMessage) }
            },
            onDismiss = { showResetDialog = false },
            isDanger = true,
        )
    }
}

@Composable
private fun SettingsGroup(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = TravelAppTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 6.dp),
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, colors.border),
        ) {
            Column(content = content)
        }
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        color = TravelAppTheme.colors.border.copy(alpha = 0.7f),
        modifier = Modifier.padding(start = 60.dp, end = 16.dp),
    )
}

@Composable
private fun SettingsValueRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    value: String? = null,
    tint: Color = MaterialTheme.colorScheme.primary,
    showChevron: Boolean = true,
) {
    val colors = TravelAppTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    if (tint == MaterialTheme.colorScheme.error) tint.copy(alpha = 0.12f)
                    else colors.mutedSurface,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(19.dp),
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
            color = if (tint == MaterialTheme.colorScheme.error) tint else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (!value.isNullOrBlank()) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (showChevron) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun SettingsZoomRow(
    zoom: Float,
    onZoomOut: () -> Unit,
    onZoomReset: () -> Unit,
    onZoomIn: () -> Unit,
) {
    val colors = TravelAppTheme.colors
    val percent = kotlin.math.round(zoom * 100f).toInt()
    val canZoomOut = percent > 85
    val canZoomIn = percent < 125

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.mutedSurface),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.ZoomIn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(19.dp),
                )
            }
            Text(
                text = tr("Zoom", "ពង្រីក / បង្រួម", "界面缩放"),
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                onClick = onZoomOut,
                enabled = canZoomOut,
                shape = RoundedCornerShape(14.dp),
                color = if (canZoomOut) colors.mutedSurface else colors.mutedSurface.copy(alpha = 0.45f),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = tr("Zoom out", "បង្រួម", "缩小"),
                        tint = if (canZoomOut) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Surface(
                onClick = onZoomReset,
                shape = RoundedCornerShape(14.dp),
                color = if (percent == 100) colors.mutedSurface else colors.localBg,
                modifier = Modifier
                    .weight(1.2f)
                    .heightIn(min = 48.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = "$percent%",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = if (percent == 100) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
            Surface(
                onClick = onZoomIn,
                enabled = canZoomIn,
                shape = RoundedCornerShape(14.dp),
                color = if (canZoomIn) MaterialTheme.colorScheme.primary else colors.mutedSurface.copy(alpha = 0.45f),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = tr("Zoom in", "ពង្រីក", "放大"),
                        tint = if (canZoomIn) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = TravelAppTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.mutedSurface),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(19.dp),
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
            ),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> SettingsChoiceSheet(
    title: String,
    options: List<Pair<String, T>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
    scrollable: Boolean = false,
) {
    val colors = TravelAppTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (scrollable) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 340.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(
                        items = options,
                        key = { it.first },
                        contentType = { "choice_row" },
                    ) { (label, value) ->
                        ChoiceRow(
                            label = label,
                            selected = value == selected,
                            onClick = { onSelect(value) },
                            colors = colors,
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    options.forEach { (label, value) ->
                        ChoiceRow(
                            label = label,
                            selected = value == selected,
                            onClick = { onSelect(value) },
                            colors = colors,
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
private fun ChoiceRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    colors: com.example.travelapp.core.designsystem.theme.TravelColors,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) colors.localBg else MaterialTheme.colorScheme.background,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else colors.border,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = tr("Selected", "បានជ្រើសរើស", "已选择"),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

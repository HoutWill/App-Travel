package com.example.travelapp.feature.sos

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.LocalPolice
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.travelapp.core.designsystem.component.AppTopBar
import com.example.travelapp.core.designsystem.component.SelectableChip
import com.example.travelapp.core.designsystem.theme.TravelAppTheme
import com.example.travelapp.core.i18n.localizedProvince
import com.example.travelapp.core.i18n.tr
import com.example.travelapp.core.util.PhoneDialHelper
import com.example.travelapp.data.local.travel.CambodiaEssentialsData
import com.example.travelapp.data.local.travel.EmergencyKhmerPhrase
import com.example.travelapp.data.local.travel.PhraseCategory

@Composable
fun SosScreen(
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val colors = TravelAppTheme.colors
    var activePhrase by remember { mutableStateOf<EmergencyKhmerPhrase?>(null) }

    val urgentContacts = remember { CambodiaEssentialsData.emergencyContacts.filter { it.isUrgent } }
    val supportContacts = remember { CambodiaEssentialsData.emergencyContacts.filterNot { it.isUrgent } }
    var selectedContactFilter by rememberSaveable { mutableStateOf("All") }
    val filteredSupportContacts = remember(selectedContactFilter) {
        when (selectedContactFilter) {
            "Police" -> supportContacts.filter { it.category.equals("Police", ignoreCase = true) }
            "Hospital" -> supportContacts.filter { it.category.equals("Hospital", ignoreCase = true) }
            else -> supportContacts
        }
    }
    var selectedPhraseCategoryName by rememberSaveable { mutableStateOf(PhraseCategory.ALL.name) }

    val selectedPhraseCategory = remember(selectedPhraseCategoryName) {
        PhraseCategory.entries.firstOrNull { it.name == selectedPhraseCategoryName } ?: PhraseCategory.ALL
    }

    val filteredPhrases = remember(selectedPhraseCategory) {
        if (selectedPhraseCategory == PhraseCategory.ALL) {
            CambodiaEssentialsData.emergencyPhrases
        } else {
            CambodiaEssentialsData.emergencyPhrases.filter { it.category == selectedPhraseCategory }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { AppTopBar(title = tr("SOS & Safety", "សង្គ្រោះបន្ទាន់ និងសុវត្ថិភាព", "紧急求助与安全"), onBack = onBack) },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = innerPadding.calculateTopPadding() + 8.dp,
                bottom = innerPadding.calculateBottomPadding() + 32.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Calm high-clarity SOS Hero Banner
            item(key = "banner", contentType = "banner") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.30f)),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(15.dp))
                                .background(MaterialTheme.colorScheme.error),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onError,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = tr(
                                    "Official Cambodia Emergency Lines",
                                    "លេខទូរស័ព្ទសង្គ្រោះបន្ទាន់ផ្លូវការនៅកម្ពុជា",
                                    "柬埔寨官方紧急电话",
                                ),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.error,
                            )
                            Text(
                                text = tr("Tap to open dialer", "ចុចដើម្បីហៅចេញ", "点击即可拨打"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            // 3 Main National Emergency Dial Tiles (117 / 119 / 118)
            item(key = "urgent_grid", contentType = "urgent_grid") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    urgentContacts.forEach { contact ->
                        val icon = when (contact.id) {
                            "police" -> Icons.Rounded.LocalPolice
                            "ambulance" -> Icons.Rounded.LocalHospital
                            else -> Icons.Rounded.LocalFireDepartment
                        }
                        val urgentTitle = when (contact.id) {
                            "police" -> tr("Police", "ប៉ូលិស", "警察")
                            "ambulance" -> tr("Ambulance", "រថយន្តពេទ្យ", "救护车")
                            else -> tr("Fire", "អគ្គិភ័យ", "火警")
                        }
                        UrgentDialTile(
                            icon = icon,
                            title = urgentTitle,
                            number = contact.number,
                            onClick = { PhoneDialHelper.dial(context, contact.number) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Tourist Police & Hospitals directory (all 18 verified contacts)
            if (supportContacts.isNotEmpty()) {
                item(key = "support_header", contentType = "header") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = tr(
                                "Tourist Police & Hospitals (${filteredSupportContacts.size})",
                                "នគរបាលទេសចរណ៍ និងមន្ទីរពេទ្យ (${filteredSupportContacts.size})",
                                "旅游警察与医院 (${filteredSupportContacts.size})",
                            ),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(listOf("All", "Police", "Hospital"), key = { "sos_filter_$it" }) { cat ->
                                val catLabel = when (cat) {
                                    "Police" -> tr("Police", "ប៉ូលិស", "警察")
                                    "Hospital" -> tr("Hospital", "មន្ទីរពេទ្យ", "医院")
                                    else -> tr("All", "ទាំងអស់", "全部")
                                }
                                SelectableChip(
                                    label = catLabel,
                                    selected = selectedContactFilter == cat,
                                    onClick = { selectedContactFilter = cat },
                                )
                            }
                        }
                    }
                }

                items(
                    items = filteredSupportContacts,
                    key = { "support_${it.id}" },
                    contentType = { "support_contact" },
                ) { contact ->
                    Surface(
                        onClick = { PhoneDialHelper.dial(context, contact.number) },
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (contact.category.equals("Hospital", ignoreCase = true)) {
                                            MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
                                        } else {
                                            colors.localBg
                                        },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (contact.category.equals("Hospital", ignoreCase = true)) {
                                        Icons.Rounded.LocalHospital
                                    } else {
                                        Icons.Rounded.LocalPolice
                                    },
                                    contentDescription = null,
                                    tint = if (contact.category.equals("Hospital", ignoreCase = true)) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = contact.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${localizedProvince(contact.province)}   ${contact.number}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (contact.note.isNotBlank()) {
                                    Text(
                                        text = contact.note,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Expanded Show a local in Khmer section
            item(key = "phrases_header", contentType = "header") {
                Column(
                    modifier = Modifier.padding(top = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = tr(
                                "Show a local in Khmer (${filteredPhrases.size})",
                                "បង្ហាញអ្នកស្រុកជាភាសាខ្មែរ (${filteredPhrases.size})",
                                "向当地人展示高棉语 (${filteredPhrases.size})",
                            ),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = tr("Tap to show full screen", "ចុចដើម្បីបង្ហាញពេញអេក្រង់", "点击全屏展示"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(
                            items = PhraseCategory.entries,
                            key = { "pcat_${it.name}" },
                            contentType = { "phrase_cat_chip" },
                        ) { category ->
                            val pLabel = when (category) {
                                PhraseCategory.ALL -> tr("All", "ទាំងអស់", "全部")
                                PhraseCategory.EMERGENCY -> tr("Emergency", "បន្ទាន់", "紧急")
                                PhraseCategory.MOTORBIKE -> tr("Motorbike", "ម៉ូតូ", "摩托")
                                PhraseCategory.DIRECTIONS -> tr("Directions", "ផ្លូវទៅ", "问路")
                                PhraseCategory.DAILY -> tr("Daily", "ប្រចាំថ្ងៃ", "日常")
                            }
                            SelectableChip(
                                label = pLabel,
                                selected = selectedPhraseCategory == category,
                                onClick = { selectedPhraseCategoryName = category.name },
                            )
                        }
                    }
                }
            }

            items(
                items = filteredPhrases,
                key = { "phrase_${it.id}" },
                contentType = { "phrase_row" },
            ) { phrase ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .clickable { activePhrase = phrase },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, colors.border),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.localBg),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Translate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = phrase.english,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = phrase.khmer,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = phrase.phonetic,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            item(key = "note", contentType = "note") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = colors.mutedSurface,
                ) {
                    Text(
                        text = tr(
                            "Use Google Maps for nearby hospitals.",
                            "ប្រើ Google Maps ដើម្បីស្វែងរកមន្ទីរពេទ្យក្បែរអ្នក។",
                            "可使用 Google 地图查找附近医院。",
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }
        }
    }

    activePhrase?.let { phrase ->
        AlertDialog(
            onDismissRequest = { activePhrase = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = phrase.category.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = phrase.english,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = phrase.khmer,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 28.sp,
                            lineHeight = 40.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = phrase.phonetic,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { activePhrase = null }) {
                    Text(tr("Close", "បិទ", "关闭"))
                }
            },
        )
    }
}

@Composable
private fun UrgentDialTile(
    icon: ImageVector,
    title: String,
    number: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.error,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 16.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onError,
                modifier = Modifier.size(26.dp),
            )
            Text(
                text = number,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onError,
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onError.copy(alpha = 0.9f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

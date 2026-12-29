package com.example.travelapp.feature.guide

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LocalTaxi
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.travelapp.R
import com.example.travelapp.core.designsystem.component.AppButton
import com.example.travelapp.core.designsystem.component.AppOutlinedButton
import com.example.travelapp.core.designsystem.theme.TravelAppTheme
import com.example.travelapp.core.i18n.tr

private data class EssentialStat(
    val id: String,
    val icon: ImageVector,
    val label: String,
    val headline: String,
    val caption: String,
    val accentColor: Color,
    val bgTint: Color,
    val popupDetails: List<String>,
    val actionLabel: String,
    val onOpenTool: () -> Unit,
)

private data class ExpandableGuideTip(
    val id: String,
    val icon: ImageVector,
    val title: String,
    val quickAnswer: String,
    val details: List<String>,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TipsScreen(
    onBack: () -> Unit,
    onOpenExpense: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenTemples: () -> Unit,
    onOpenSos: () -> Unit,
    onOpenRoutes: () -> Unit,
) {
    val colors = TravelAppTheme.colors
    var expandedId by rememberSaveable { mutableStateOf<String?>("transport") }
    var activeStatId by remember { mutableStateOf<String?>(null) }

    val quickStats = listOf(
        EssentialStat(
            id = "money",
            icon = Icons.Rounded.AccountBalanceWallet,
            label = tr("Money", "លុយកាក់", "货币"),
            headline = "$1 ≈ 4,100៛",
            caption = tr("USD & Riel", "ដុល្លារ និងរៀល", "美元与瑞尔"),
            accentColor = MaterialTheme.colorScheme.primary,
            bgTint = colors.localBg,
            popupDetails = listOf(
                tr(
                    "Both US Dollars and Khmer Riel are accepted everywhere.",
                    "ទាំងប្រាក់ដុល្លារ និងប្រាក់រៀលខ្មែរត្រូវបានទទួលយកគ្រប់ទីកន្លែង។",
                    "美元和柬埔寨瑞尔在各地均可通用。",
                ),
                tr(
                    "Carry clean, untorn USD bills — damaged or written-on notes are often refused.",
                    "គួរប្រើក្រដាសប្រាក់ដុល្លារថ្មីស្អាត ព្រោះក្រដាសរហែក ឬចាស់ច្រើនមិនត្រូវបានទទួលយក។",
                    "请携带平整无破损的美元纸币，破损或涂写的纸币常会被拒收。",
                ),
                tr(
                    "Small change under $1 is usually returned in Riel (4,000៛ to 4,100៛).",
                    "ប្រាក់អាប់ក្រោម 1 ដុល្លារ ជាទូទៅត្រូវបានអាប់ជាប្រាក់រៀល (4,000៛ ទៅ 4,100៛)។",
                    "小于 1 美元的零钱通常会找给瑞尔（约 4,000៛ 至 4,100៛）。",
                ),
                tr(
                    "KHQR / ABA QR works in most cafes, markets, and tuk-tuks.",
                    "KHQR / ABA QR អាចប្រើបានស្ទើរតែគ្រប់ហាងកាហ្វេ ផ្សារ និងតុកតុក។",
                    "绝大多数咖啡馆、市场和突突车都支持 KHQR / ABA 扫码支付。",
                ),
            ),
            actionLabel = tr("Open Expense", "បើកចំណាយ", "打开记账"),
            onOpenTool = onOpenExpense,
        ),
        EssentialStat(
            id = "season",
            icon = Icons.Rounded.CalendarMonth,
            label = tr("Best time", "ពេលវេលាល្អ", "最佳季节"),
            headline = tr("Nov to Apr", "វិច្ឆិកា - មេសា", "11月 - 4月"),
            caption = tr("Dry & sunny", "រដូវប្រាំង", "晴朗旱季"),
            accentColor = colors.coral,
            bgTint = colors.coralBg,
            popupDetails = listOf(
                tr(
                    "Nov – Feb: Coolest, driest skies — ideal for Angkor, islands, and mountain hikes.",
                    "វិច្ឆិកា – កុម្ភៈ៖ ត្រជាក់ និងស្ងួត — ល្អបំផុតសម្រាប់អង្គរ កោះ និងឡើងភ្នំ។",
                    "11月–2月：凉爽干燥，最适合游览吴哥、海岛与山地徒步。",
                ),
                tr(
                    "Mar – May: Hotter days — best for beaches, waterfalls, and cool highlands.",
                    "មីនា – ឧសភា៖ ក្តៅបន្តិច — ល្អសម្រាប់ឆ្នេរសមុទ្រ ទឹកជ្រោះ និងតំបន់ភ្នំ។",
                    "3月–5月：气温较高，适合去海滩、瀑布及凉爽高原避暑。",
                ),
                tr(
                    "Jun – Oct: Green season — lush emerald hills, full waterfalls, and fewer crowds.",
                    "មិថុនា – តុលា៖ រដូវវស្សាខៀវស្រងាត់ — ទឹកជ្រោះពេញទឹក និងមិនសូវមានមនុស្សច្រើន។",
                    "6月–10月：翠绿雨季，瀑布充沛、山野葱郁且游客较少。",
                ),
            ),
            actionLabel = tr("Open Calendar", "បើកប្រតិទិន", "打开日历"),
            onOpenTool = onOpenCalendar,
        ),
        EssentialStat(
            id = "temples",
            icon = Icons.Rounded.Checkroom,
            label = tr("Temples", "ប្រាសាទ", "寺庙礼仪"),
            headline = tr("Cover knees", "ស្លៀកពាក់សមរម្យ", "遮盖肩膝"),
            caption = tr("& shoulders", "គ្របស្មា និងជង្គង់", "着装得体"),
            accentColor = colors.freeText,
            bgTint = colors.freeBg,
            popupDetails = listOf(
                tr(
                    "Cover both shoulders and knees when entering Angkor Wat, Royal Palace, and pagodas.",
                    "សូមគ្របស្មា និងជង្គង់ពេលចូលអង្គរវត្ត ព្រះបរមរាជវាំង និងវត្តអារាម។",
                    "参观吴哥窟、金边皇宫及寺庙时请遮盖肩膀与膝盖。",
                ),
                tr(
                    "Light cotton pants or a scarf are easy to carry and keep you cool.",
                    "ខោក្រណាត់ស្រាល ឬក្រមា ងាយស្រួលយកតាមខ្លួន និងត្រជាក់។",
                    "轻薄棉裤或披肩便于随身携带且透气凉爽。",
                ),
                tr(
                    "Remove hats and shoes before stepping inside active shrines.",
                    "សូមដោះមួក និងស្បែកជើងមុនពេលចូលព្រះវិហារ។",
                    "进入殿堂或佛堂前请脱帽脱鞋。",
                ),
            ),
            actionLabel = tr("Browse Temples", "មើលប្រាសាទ", "浏览寺庙"),
            onOpenTool = onOpenTemples,
        ),
        EssentialStat(
            id = "emergency",
            icon = Icons.Rounded.Shield,
            label = tr("Emergency", "សង្គ្រោះបន្ទាន់", "紧急电话"),
            headline = "117  118  119",
            caption = tr("Police  Fire  Med", "ប៉ូលិស អគ្គិភ័យ ពេទ្យ", "报警 火警 急救"),
            accentColor = MaterialTheme.colorScheme.error,
            bgTint = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
            popupDetails = listOf(
                tr(
                    "117 — Police   |   118 — Fire   |   119 — Ambulance.",
                    "117 — ប៉ូលិស   |   118 — អគ្គិភ័យ   |   119 — រថយន្តសង្គ្រោះ។",
                    "117 — 警察   |   118 — 火警   |   119 — 救护车。",
                ),
                tr(
                    "Tourist Police hotlines are available in Phnom Penh and Siem Reap.",
                    "នគរបាលទេសចរណ៍មានសេវាជំនួយនៅភ្នំពេញ និងសៀមរាប។",
                    "金边和暹粒均设有旅游警察热线。",
                ),
                tr(
                    "Save offline Khmer help cards before heading to remote islands or mountains.",
                    "រក្សាទុកកាតជំនួយភាសាខ្មែរមុនពេលទៅកោះ ឬភ្នំដាច់ស្រយាល។",
                    "前往偏远海岛或山区前，请备好离线高棉语求助卡。",
                ),
            ),
            actionLabel = tr("Open SOS", "បើក SOS", "打开急救"),
            onOpenTool = onOpenSos,
        ),
    )

    val activeStat = quickStats.firstOrNull { it.id == activeStatId }

    val guideTips = listOf(
        ExpandableGuideTip(
            id = "transport",
            icon = Icons.Rounded.LocalTaxi,
            title = tr("Getting around", "ការធ្វើដំណើរ", "出行交通"),
            quickAnswer = tr(
                "PassApp & Grab in cities, buses between provinces",
                "PassApp និង Grab ក្នុងក្រុង ឡានក្រុងឆ្លងខេត្ត",
                "市内用 PassApp / Grab，跨省坐大巴或商务车",
            ),
            details = listOf(
                tr(
                    "Use PassApp or Grab for fixed tuk-tuk fares in Phnom Penh and Siem Reap.",
                    "ប្រើ PassApp ឬ Grab សម្រាប់តម្លៃតុកតុកច្បាស់លាស់នៅភ្នំពេញ និងសៀមរាប។",
                    "在金边和暹粒打突突车建议使用 PassApp 或 Grab 明码标价。",
                ),
                tr(
                    "Book intercity buses or vans ahead on weekends and Khmer holidays.",
                    "កក់សំបុត្រឡានក្រុង ឬឡានវ៉ែនជាមុននៅចុងសប្តាហ៍ និងថ្ងៃបុណ្យជាតិ។",
                    "周末和柬埔寨节假日请提前预订跨省大巴或商务车。",
                ),
                tr(
                    "Always wear a helmet if renting a motorbike.",
                    "ពាក់មួកសុវត្ថិភាពជានិច្ចពេលជិះម៉ូតូ។",
                    "租骑摩托车时请务必佩戴头盔。",
                ),
            ),
            actionLabel = tr("Open Routes", "បើកផ្លូវ", "查看路线"),
            onAction = onOpenRoutes,
        ),
        ExpandableGuideTip(
            id = "cash",
            icon = Icons.Rounded.Payments,
            title = tr("Cash, bills & QR pay", "សាច់ប្រាក់ និងការទូទាត់ QR", "现金与扫码支付"),
            quickAnswer = tr(
                "Clean USD notes, small Riel, and KHQR",
                "ដុល្លារថ្មីស្អាត ប្រាក់រៀលតូចៗ និង KHQR",
                "平整美元纸币、小额瑞尔及 KHQR",
            ),
            details = listOf(
                tr(
                    "Avoid torn or worn USD bills — shops often refuse damaged dollars.",
                    "ជៀសវាងក្រដាសដុល្លាររហែក ឬចាស់ ព្រោះហាងច្រើនមិនទទួល។",
                    "避免携带破损美元纸币，商家通常会拒收。",
                ),
                tr(
                    "Change under $1 is normally given in Khmer Riel (4,000៛ to 4,100៛).",
                    "ប្រាក់អាប់ក្រោម $1 ជាទូទៅអាប់ជាប្រាក់រៀល (4,000៛ ទៅ 4,100៛)។",
                    "不足 1 美元的零钱一般找瑞尔（4,000៛ 至 4,100៛）。",
                ),
                tr(
                    "KHQR / ABA QR works almost everywhere if you have a local bank.",
                    "KHQR / ABA QR ប្រើបានស្ទើរតែគ្រប់ទីកន្លែង។",
                    "如有本地银行账户，KHQR / ABA 扫码几乎随处可用。",
                ),
            ),
            actionLabel = tr("Open Expense", "បើកចំណាយ", "打开记账"),
            onAction = onOpenExpense,
        ),
        ExpandableGuideTip(
            id = "sim",
            icon = Icons.Rounded.SimCard,
            title = tr("SIM cards & 4G", "ស៊ីមកាត និងអ៊ីនធឺណិត 4G", "电话卡与 4G 网络"),
            quickAnswer = tr(
                "Smart, Cellcard, or Metfone ($3 to $8)",
                "Smart, Cellcard ឬ Metfone ($3 ដល់ $8)",
                "Smart、Cellcard 或 Metfone（$3–$8）",
            ),
            details = listOf(
                tr(
                    "Buy a tourist SIM at the airport or any phone shop with your passport.",
                    "ទិញស៊ីមទេសចរណ៍នៅព្រលានយន្តហោះ ឬហាងទូរស័ព្ទដោយប្រើលិខិតឆ្លងដែន។",
                    "可在机场或市区营业厅凭护照购买旅游 SIM 卡。",
                ),
                tr(
                    "Metfone has the widest coverage in remote highlands and islands.",
                    "Metfone មានសេវាល្អជាងគេនៅតំបន់ភ្នំ និងកោះដាច់ស្រយាល។",
                    "Metfone 在偏远高原和海岛信号覆盖最广。",
                ),
                tr(
                    "Smart and Cellcard are fast and reliable across cities and towns.",
                    "Smart និង Cellcard មានល្បឿនលឿនល្អនៅតាមទីក្រុង និងខេត្ត។",
                    "Smart 和 Cellcard 在主要城市和城镇网速快且稳定。",
                ),
            ),
        ),
        ExpandableGuideTip(
            id = "etiquette",
            icon = Icons.Rounded.Checkroom,
            title = tr("Temple & local etiquette", "សុជីវធម៌នៅប្រាសាទ និងមូលដ្ឋាន", "寺庙与当地礼仪"),
            quickAnswer = tr(
                "Modest clothes, gentle voice, remove shoes",
                "ស្លៀកពាក់សមរម្យ និយាយស្រទន់ ដោះស្បែកជើង",
                "得体着装、轻声交谈、入殿脱鞋",
            ),
            details = listOf(
                tr(
                    "Cover shoulders and knees at Angkor Wat, Royal Palace, and pagodas.",
                    "គ្របស្មា និងជង្គង់ពេលចូលអង្គរវត្ត ព្រះបរមរាជវាំង និងវត្ត។",
                    "参观吴哥窟、皇宫及寺庙时需遮盖肩部和膝盖。",
                ),
                tr(
                    "Take off shoes and hats before stepping inside shrines or homes.",
                    "ដោះស្បែកជើង និងមួកមុនពេលចូលព្រះវិហារ ឬផ្ទះអ្នកស្រុក។",
                    "进入佛堂或当地民居前请脱鞋脱帽。",
                ),
                tr(
                    "A small smile and 'Choum Reap Suor' (hello) goes a long way.",
                    "ស្នាមញញឹម និងពាក្យ 'ជម្រាបសួរ' ត្រូវបានស្វាគមន៍យ៉ាងកក់ក្តៅ។",
                    "微笑着说一句“Choum Reap Suor”（你好）会非常受欢迎。",
                ),
            ),
            actionLabel = tr("Browse Temples", "មើលប្រាសាទ", "浏览寺庙"),
            onAction = onOpenTemples,
        ),
        ExpandableGuideTip(
            id = "water",
            icon = Icons.Rounded.WaterDrop,
            title = tr("Weather, water & health", "អាកាសធាតុ ទឹក និងសុខភាព", "天气、饮水与健康"),
            quickAnswer = tr(
                "Bottled water, sunscreen, and light clothes",
                "ទឹកដប ឡេការពារកម្តៅថ្ងៃ និងសម្លៀកបំពាក់ស្រាល",
                "瓶装饮用水、防晒霜与轻便衣物",
            ),
            details = listOf(
                tr(
                    "Drink sealed bottled or filtered water rather than tap water.",
                    "ផឹកទឹកដបបិទជិត ឬទឹកចម្រោះ ជៀសវាងផឹកទឹកម៉ាស៊ីនផ្ទាល់។",
                    "请饮用密封瓶装水或过滤水，勿直接饮用自来水。",
                ),
                tr(
                    "Pack sunscreen, a hat, and mosquito spray for sunrise temples and jungles.",
                    "យកឡេការពារកម្តៅថ្ងៃ មួក និងថ្នាំបាញ់មូសសម្រាប់ប្រាសាទ និងព្រៃ។",
                    "看日出游古寺和进山林建议备好防晒霜、帽子和驱蚊液。",
                ),
                tr(
                    "In green season (Jun–Oct), bring a light poncho for short afternoon showers.",
                    "រដូវវស្សា (មិថុនា–តុលា) គួរយកអាវភ្លៀងស្រាលសម្រាប់ភ្លៀងពេលរសៀល។",
                    "雨季（6–10月）午后偶有阵雨，建议随身带轻便雨衣。",
                ),
            ),
        ),
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(
                bottom = innerPadding.calculateBottomPadding() + 32.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Full-bleed Hero Header
            item(key = "hero", contentType = "hero") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(216.dp),
                ) {
                    AsyncImage(
                        model = R.drawable.temple_angkor_wat,
                        contentDescription = "Cambodia guide",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0f to colors.heroScrim.copy(alpha = 0.45f),
                                    0.45f to Color.Transparent,
                                    1f to colors.heroScrim.copy(alpha = 0.92f),
                                ),
                            ),
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .statusBarsPadding()
                            .padding(start = 16.dp, top = 10.dp)
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(colors.photoButtonBg)
                            .clickable(onClick = onBack),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = colors.onPhoto,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = tr("CAMBODIA ESSENTIALS", "ព័ត៌មានសំខាន់ៗនៅកម្ពុជា", "柬埔寨实用指南"),
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.3.sp),
                            color = colors.coral,
                        )
                        Text(
                            text = tr("Good to know", "អ្វីដែលគួរដឹង", "旅行贴士"),
                            style = MaterialTheme.typography.headlineSmall.copy(fontSize = 27.sp),
                            color = colors.onPhoto,
                        )
                        Text(
                            text = tr(
                                "Tap any card to read quick local tips",
                                "ចុចលើកាតណាមួយដើម្បីអានគន្លឹះក្នុងស្រុក",
                                "点击卡片查看当地实用建议",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onPhoto.copy(alpha = 0.86f),
                        )
                    }
                }
            }

            // 2x2 Visual Quick-Stat Grid (opens info popup)
            item(key = "quick_grid", contentType = "quick_grid") {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    quickStats.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            pair.forEach { stat ->
                                QuickStatTile(
                                    stat = stat,
                                    onClick = { activeStatId = stat.id },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }

            // Section Title
            item(key = "guide_heading") {
                Text(
                    text = tr("On the ground", "គន្លឹះពេលធ្វើដំណើរ", "当地攻略"),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }

            // Expandable Accordion Guide Cards
            items(items = guideTips, key = { it.id }) { tip ->
                val expanded = expandedId == tip.id
                AccordionTipCard(
                    tip = tip,
                    expanded = expanded,
                    onToggle = { expandedId = if (expanded) null else tip.id },
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }
        }
    }

    // Detail popup for the 2x2 quick-stat tiles
    activeStat?.let { stat ->
        ModalBottomSheet(
            onDismissRequest = { activeStatId = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(stat.bgTint),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = stat.icon,
                            contentDescription = null,
                            tint = stat.accentColor,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stat.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = stat.accentColor,
                        )
                        Text(
                            text = stat.headline,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    stat.popupDetails.forEach { line ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = stat.accentColor,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(16.dp),
                            )
                            Text(
                                text = line,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(2.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AppOutlinedButton(
                        text = stat.actionLabel,
                        onClick = {
                            activeStatId = null
                            stat.onOpenTool()
                        },
                        modifier = Modifier.weight(1f),
                    )
                    AppButton(
                        text = tr("Got it", "យល់ព្រម", "知道了"),
                        onClick = { activeStatId = null },
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }
}

@Composable
private fun QuickStatTile(
    stat: EssentialStat,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = TravelAppTheme.colors
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, colors.border),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(stat.bgTint),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = stat.icon,
                        contentDescription = null,
                        tint = stat.accentColor,
                        modifier = Modifier.size(19.dp),
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier.size(18.dp),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stat.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stat.headline,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stat.caption,
                    style = MaterialTheme.typography.labelSmall,
                    color = stat.accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun AccordionTipCard(
    tip: ExpandableGuideTip,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = TravelAppTheme.colors
    Surface(
        onClick = onToggle,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (expanded) 1.5.dp else 1.dp,
            color = if (expanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else colors.border,
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (expanded) colors.localBg else colors.mutedSurface),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = tip.icon,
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
                        text = tip.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = tip.quickAnswer,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = if (expanded) 2 else 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    tip.details.forEach { line ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(15.dp),
                            )
                            Text(
                                text = line,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    if (tip.actionLabel != null && tip.onAction != null) {
                        Spacer(Modifier.height(2.dp))
                        Surface(
                            onClick = tip.onAction,
                            shape = RoundedCornerShape(50),
                            color = colors.localBg,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = tip.actionLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

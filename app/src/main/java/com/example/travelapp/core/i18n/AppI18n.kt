package com.example.travelapp.core.i18n

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.travelapp.domain.model.AppLanguage
import com.example.travelapp.domain.model.PaymentMethod
import com.example.travelapp.domain.model.Place
import com.example.travelapp.domain.model.PlaceCategory
import com.example.travelapp.domain.model.PlaceSortOption
import com.example.travelapp.domain.model.PriceFilter
import com.example.travelapp.domain.model.ThemeMode
import com.example.travelapp.domain.model.TransportMode
import com.example.travelapp.domain.model.TripExpenseCategory
import java.util.Locale

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.ENGLISH }

fun createLocalizedResources(context: Context, language: AppLanguage): Resources {
    val locale = Locale.forLanguageTag(language.code)
    val config = Configuration(context.resources.configuration).apply {
        setLocale(locale)
    }
    return context.createConfigurationContext(config).resources
}

@Composable
fun tr(en: String, km: String, zh: String): String = when (LocalAppLanguage.current) {
    AppLanguage.ENGLISH -> en
    AppLanguage.KHMER -> km
    AppLanguage.CHINESE -> zh
}

private val PROVINCE_KM = mapOf(
    "Siem Reap" to "សៀមរាប",
    "Phnom Penh" to "ភ្នំពេញ",
    "Sihanoukville" to "ព្រះសីហនុ",
    "Kampot" to "កំពត",
    "Kep" to "កែប",
    "Battambang" to "បាត់ដំបង",
    "Mondulkiri" to "មណ្ឌលគិរី",
    "Kratie" to "ក្រចេះ",
    "Ratanakiri" to "រតនគិរី",
    "Banteay Meanchey" to "បន្ទាយមានជ័យ",
    "Kampong Speu" to "កំពង់ស្ពឺ",
    "Koh Kong" to "កោះកុង",
    "Koh Rong" to "កោះរ៉ុង",
)

private val PROVINCE_ZH = mapOf(
    "Siem Reap" to "暹粒",
    "Phnom Penh" to "金边",
    "Sihanoukville" to "西哈努克",
    "Kampot" to "贡布",
    "Kep" to "白马",
    "Battambang" to "马德望",
    "Mondulkiri" to "蒙多基里",
    "Kratie" to "桔井",
    "Ratanakiri" to "拉达那基里",
    "Banteay Meanchey" to "班迭棉吉",
    "Kampong Speu" to "实居",
    "Koh Kong" to "国公",
    "Koh Rong" to "高龙岛",
)

private val PLACE_ZH = mapOf(
    1L to "吴哥窟",
    2L to "巴戎寺",
    3L to "塔布笼寺",
    4L to "女王宫",
    5L to "荔枝山",
    6L to "酒吧街夜市",
    7L to "金边皇宫",
    8L to "国家博物馆",
    9L to "中央市场",
    10L to "吐斯廉屠杀博物馆",
    11L to "高龙岛",
    12L to "高龙撒冷岛",
    13L to "波哥国家公园",
    14L to "贡布胡椒庄园",
    15L to "白马螃蟹市场",
    16L to "白马海滩",
    17L to "马德望竹火车",
    18L to "布斯拉瀑布",
    19L to "甘比江豚观景点",
    20L to "雅克罗姆火山湖",
    21L to "克农萨山",
    22L to "奥拉山",
    23L to "克农维尔草原",
    24L to "奇帕生态步道",
    25L to "达岱瀑布",
    26L to "红树林生态区",
    27L to "渔村海滩 (尼萨海滩)",
    28L to "斯登波波云河",
    29L to "斯雷安贝尔",
    30L to "国公外岛",
)

private val REGION_KM = mapOf(
    "Northwest" to "ពាយ័ព្យ",
    "Central" to "កណ្តាល",
    "Coast" to "ឆ្នេរសមុទ្រ",
    "South" to "ខាងត្បូង",
    "East" to "ខាងកើត",
    "West" to "ខាងលិច",
    "South Coast" to "ឆ្នេរសមុទ្រខាងត្បូង",
    "Coastal" to "ឆ្នេរសមុទ្រ",
    "Northeast" to "ឦសាន",
    "Southwest" to "និរតី",
    "Highlands" to "ខ្ពង់រាប",
    "Mekong" to "ទន្លេមេគង្គ",
)

private val REGION_ZH = mapOf(
    "Northwest" to "西北部",
    "Central" to "中部",
    "Coast" to "沿海",
    "South" to "南部",
    "East" to "东部",
    "West" to "西部",
    "South Coast" to "南部海岸",
    "Coastal" to "沿海",
    "Northeast" to "东北部",
    "Southwest" to "西南部",
    "Highlands" to "高原山区",
    "Mekong" to "湄公河",
)

@Composable
fun localizedProvince(name: String): String = when (LocalAppLanguage.current) {
    AppLanguage.ENGLISH -> name
    AppLanguage.KHMER -> PROVINCE_KM[name] ?: name
    AppLanguage.CHINESE -> PROVINCE_ZH[name] ?: name
}

@Composable
fun localizedRegion(region: String): String = when (LocalAppLanguage.current) {
    AppLanguage.ENGLISH -> region
    AppLanguage.KHMER -> REGION_KM[region] ?: region
    AppLanguage.CHINESE -> REGION_ZH[region] ?: region
}

fun Place.localizedTitle(language: AppLanguage): String = when (language) {
    AppLanguage.ENGLISH -> name
    AppLanguage.KHMER -> nameKm?.takeIf { it.isNotBlank() } ?: name
    AppLanguage.CHINESE -> PLACE_ZH[id] ?: name
}

@Composable
fun Place.localizedTitle(): String = localizedTitle(LocalAppLanguage.current)

@Composable
fun ThemeMode.localizedLabel(): String = when (this) {
    ThemeMode.SYSTEM -> tr("System", "តាមប្រព័ន្ធ", "跟随系统")
    ThemeMode.LIGHT -> tr("Light", "ភ្លឺ", "浅色")
    ThemeMode.DARK -> tr("Dark", "ងងឹត", "深色")
}

@Composable
fun PlaceCategory.localizedLabel(): String = when (this) {
    PlaceCategory.TEMPLE -> tr("Temple", "ប្រាសាទ", "寺庙")
    PlaceCategory.BEACH -> tr("Beach", "ឆ្នេរ", "海滩")
    PlaceCategory.NATURE -> tr("Nature", "ធម្មជាតិ", "自然")
    PlaceCategory.CULTURE -> tr("Culture", "វប្បធម៌", "文化")
    PlaceCategory.FOOD -> tr("Food", "ម្ហូប", "美食")
    PlaceCategory.HIDDEN_GEM -> tr("Hidden gem", "កន្លែងលាក់ខ្លួន", "小众秘境")
}

@Composable
fun PlaceSortOption.localizedLabel(): String = when (this) {
    PlaceSortOption.BEST_MATCH -> tr("Best match", "សមស្របបំផុត", "最佳匹配")
    PlaceSortOption.RATING_HIGH -> tr("Top rated", "ពិន្ទុខ្ពស់បំផុត", "评分最高")
    PlaceSortOption.PRICE_LOW -> tr("Lowest price", "តម្លៃទាបបំផុត", "价格最低")
    PlaceSortOption.PRICE_HIGH -> tr("Highest price", "តម្លៃខ្ពស់បំផុត", "价格最高")
    PlaceSortOption.NAME_AZ -> tr("Name A-Z", "ឈ្មោះ A-Z", "名称 A-Z")
    PlaceSortOption.NEWEST -> tr("Newest", "ថ្មីបំផុត", "最新")
}

@Composable
fun PriceFilter.localizedLabel(): String = when (this) {
    PriceFilter.ALL -> tr("Any", "ទាំងអស់", "不限")
    PriceFilter.FREE_ONLY -> tr("Free", "ឥតគិតថ្លៃ", "免费")
    PriceFilter.UNDER_10 -> tr("Under $10", "ក្រោម $10", "$10 以下")
    PriceFilter.UNDER_25 -> tr("Under $25", "ក្រោម $25", "$25 以下")
}

@Composable
fun TransportMode.localizedLabel(): String = when (this) {
    TransportMode.BUS -> tr("Normal Bus", "ឡានក្រុងធម្មតា", "普通大巴")
    TransportMode.SLEEPER_BUS -> tr("Sleeper Bus", "ឡានក្រុងគេង", "卧铺大巴")
    TransportMode.MINIVAN -> tr("Express Van", "ឡានវ៉ែនលឿន", "快线商务车")
    TransportMode.MOTORBIKE -> tr("Motorbike", "ម៉ូតូ", "摩托车")
    TransportMode.FERRY -> tr("Speed Boat", "ទូកលឿន", "快艇")
    TransportMode.TAXI -> tr("Private Taxi", "តាក់ស៊ីឯកជន", "包车/出租车")
    TransportMode.FLIGHT -> tr("Flight", "ជើងហោះហើរ", "航班")
}

@Composable
fun TripExpenseCategory.localizedLabel(): String = when (this) {
    TripExpenseCategory.FOOD -> tr("Food", "ម្ហូប", "餐饮")
    TripExpenseCategory.HOTEL -> tr("Hotel", "សណ្ឋាគារ", "住宿")
    TripExpenseCategory.TRANSPORT -> tr("Transport", "ការធ្វើដំណើរ", "交通")
    TripExpenseCategory.MOTORBIKE -> tr("Motorbike", "ម៉ូតូ", "摩托")
    TripExpenseCategory.TICKETS -> tr("Tickets", "សំបុត្រ", "门票")
    TripExpenseCategory.SHOPPING -> tr("Shopping", "ទិញទំនិញ", "购物")
    TripExpenseCategory.OTHER -> tr("Other", "ផ្សេងៗ", "其他")
}

@Composable
fun PaymentMethod.localizedLabel(): String = when (this) {
    PaymentMethod.CASH -> tr("Cash", "សាច់ប្រាក់", "现金")
    PaymentMethod.BANK -> tr("Bank / QR", "ធនាគារ / QR", "银行 / 扫码")
}

package com.example.data

import com.example.R
import com.example.model.TouristCategory
import com.example.model.TouristPlace
import com.example.model.TouristRegion

object HalabjaCityTouristData {
    private const val IMG_MONUMENT_1 = "https://commons.wikimedia.org/wiki/Special:FilePath/Halabja_monuments.jpg?width=900"
    private const val IMG_MONUMENT_2 = "https://commons.wikimedia.org/wiki/Special:FilePath/Halabja_monument.jpg?width=900"
    private const val IMG_MONUMENT_3 = "https://commons.wikimedia.org/wiki/Special:FilePath/Halabja_chemical_attack_monument.jpg?width=900"
    private const val IMG_CITY_1 = "https://commons.wikimedia.org/wiki/Special:FilePath/Halabja.jpg?width=900"
    private const val IMG_CITY_2 = "https://commons.wikimedia.org/wiki/Special:FilePath/Halabjah.jpg?width=900"
    private const val IMG_CITY_51 = "https://commons.wikimedia.org/wiki/Special:FilePath/Halabja,_Iraq_-_panoramio_%2851%29.jpg?width=900"
    private const val IMG_CITY_55 = "https://commons.wikimedia.org/wiki/Special:FilePath/Halabja,_Iraq_-_panoramio_%2855%29.jpg?width=900"
    private const val IMG_POM_1 = "https://commons.wikimedia.org/wiki/Special:FilePath/Pomegranates_1.jpg?width=900"
    private const val IMG_POM_2 = "https://commons.wikimedia.org/wiki/Special:FilePath/Pomegranate.jpg?width=900"
    private const val IMG_POM_3 = "https://commons.wikimedia.org/wiki/Special:FilePath/Pomegranate_fruit_-_whole_and_piece_with_arils.jpg?width=900"
    private const val IMG_SIRWAN = "https://commons.wikimedia.org/wiki/Special:FilePath/Sirwan_river.jpg?width=900"
    private const val IMG_HAWRAMAN = "https://commons.wikimedia.org/wiki/Special:FilePath/Hawraman.jpg?width=900"

    val places: List<TouristPlace> = listOf(
        TouristPlace(
            id = "halabja_monument",
            nameKu = "مۆنۆمێنتی هەڵەبجە و مۆزەخانەی ئاشتی",
            subtitleKu = "ناونیشانی نەمری و هێمای ئاشتی هەڵەبجەی شەهید",
            region = TouristRegion.CITY_HERITAGE,
            category = TouristCategory.HERITAGE_MONUMENT,
            bestSeasonKu = "هەموو وەرزەکانی ساڵ",
            distanceFromCenterKu = "٢ کم خۆرئاوای ناوشار",
            latitude = 35.1861,
            longitude = 45.9738,
            isFeatured = true,
            descriptionKu = "مۆنۆمێنتی شەهیدانی هەڵەبجە لە ساڵی ٢٠٠٣ دروست کراوە و گرنگترین شوێنی مێژوویی و کولتووریی شارە. قوبە شێوە چەترەکەی، دیواری ناوی ٥٠٠٠ شەهید و مۆزەخانەی ئاشتی هەموو میوانێکی کوردستان و جیهان ڕادەکێشێت.",
            guideOverviewKu = "هەر کەسێک ڕوو لە هەڵەبجە بکات، یەکەم وێستگەی مۆنۆمێنتی هەڵەبجەیە؛ لێرە چیرۆکی خۆڕاگری و ئاشتیی گەلێک دەبینیت.",
            highlightsKu = listOf(
                "هۆڵی ناوی شەهیدانی ١٦ی ئاداری ١٩٨٨ و تابلۆ ئەرشیفییەکان.",
                "مۆزەخانەی کەلوپەلی مێژوویی و وێنە دۆکیومێنتارییەکان.",
                "باخچەی ئاشتی و گڵکۆی سیمبولی."
            ),
            visitorTipsKu = "سەردانی هەموو بەشەکانی مۆزەخانەی ئاشتی بکە و گوێ لە گێڕانەوە مێژووییەکانی ڕێبەرانی مۆنۆمێنت بگرە.",
            bannerRes = R.drawable.img_halabja_monument,
            customImageUrl = IMG_MONUMENT_1,
            galleryUrls = listOf(IMG_MONUMENT_1, IMG_MONUMENT_2, IMG_MONUMENT_3, IMG_CITY_1)
        ),
        TouristPlace(
            id = "martyrs_cemetery",
            nameKu = "گۆڕستانی شەهیدانی هەڵەبجە",
            subtitleKu = "مەزارگەی بەکۆمەڵی قوربانیانی کیمیاباران",
            region = TouristRegion.CITY_HERITAGE,
            category = TouristCategory.HERITAGE_MONUMENT,
            bestSeasonKu = "هەموو وەرزەکانی ساڵ",
            distanceFromCenterKu = "٢.٥ کم باشووری خۆرئاوای ناوشار",
            latitude = 35.1744,
            longitude = 45.9698,
            descriptionKu = "مەزارگەی بەکۆمەڵی شەهیدانی کارەساتی ١٦ی ئادار کە لە باکووری خۆرئاوای شار و نزیک مۆنۆمێنت هەڵکەوتووە و میوانانی ناوخۆیی و نێودەوڵەتی بۆ ڕێزگرتن سەردانی دەکەن.",
            guideOverviewKu = "لێرە بێدەنگییەکی پڕ لە ڕێز و وەفاداری هەیە؛ هەر گەشتیارێک بێتە هەڵەبجە لێرە فاتحایەک بۆ گیانی پاکان دەنێرێت.",
            highlightsKu = listOf(
                "گۆڕی بەکۆمەڵی شەهیدان و باخچەی دەوروبەری.",
                "سەردانیکردنی ساڵانە لە ١٦ی ئاداردا."
            ),
            visitorTipsKu = "شوێنێکی پیرۆزە و بە هێمنی و ڕێزەوە سەردانی دەکرێت.",
            bannerRes = R.drawable.img_halabja_monument,
            customImageUrl = IMG_MONUMENT_3,
            galleryUrls = listOf(IMG_MONUMENT_3, IMG_MONUMENT_1, IMG_CITY_1)
        ),
        TouristPlace(
            id = "omar_khawar_square",
            nameKu = "مەیدان و پەیکەری عومەری خاوەر",
            subtitleKu = "سیمبولی جیهانیی سۆزی باوکایەتی",
            region = TouristRegion.CITY_HERITAGE,
            category = TouristCategory.HERITAGE_MONUMENT,
            bestSeasonKu = "هەموو وەرزەکانی ساڵ",
            distanceFromCenterKu = "ناوەندی شار",
            latitude = 35.1781,
            longitude = 45.9834,
            descriptionKu = "مەیدانی عومەری خاوەر لە دڵی شاری هەڵەبجەدایە و پەیکەرە مێژووییەکەی باوەشی مام عومەری خاوەر و کۆرپەکەی لەخۆدەگرێت کە بووەتە هێمایەکی جیهانی.",
            guideOverviewKu = "مەیدانی عومەری خاوەر خاڵی کۆبوونەوەی ناوشارە و هێمای سۆز و قوربانیدانی هەڵەبجەیە.",
            highlightsKu = listOf(
                "پەیکەری ناوداری عومەری خاوەر.",
                "نزیکە لە بازاڕ و پارکە سەرەکییەکانی شار."
            ),
            visitorTipsKu = "زۆر نزیکە لە بازاڕی قەیسەری و دەتوانیت بە پێ پیاسە بکەیت.",
            bannerRes = R.drawable.img_halabja_monument,
            customImageUrl = IMG_MONUMENT_2,
            galleryUrls = listOf(IMG_MONUMENT_2, IMG_CITY_1, IMG_CITY_51)
        ),
        TouristPlace(
            id = "old_bazaar_qaysari",
            nameKu = "بازاڕی کۆن و قەیسەری هەڵەبجە",
            subtitleKu = "گەرموگوڕی بازاڕ، جلوبەرگی کوردی و چایخانە دێرینەکان",
            region = TouristRegion.CITY_HERITAGE,
            category = TouristCategory.HISTORIC_QUARTER,
            bestSeasonKu = "هەموو وەرزەکانی ساڵ",
            distanceFromCenterKu = "ناوەندی شار",
            latitude = 35.1786,
            longitude = 45.9869,
            isFeatured = true,
            descriptionKu = "بازاڕە سەرەکی و مێژووییەکەی هەڵەبجە کە تێیدا دەتوانیت بەرهەمە خۆماڵییەکان وەک دۆشاوی هەنار، هەنگوینی هەورامان، گوێز، کڵاش و جلوبەرگی کوردی بکڕیت.",
            guideOverviewKu = "لە بازاڕی هەڵەبجەدا تەنها شتومەک ناکڕیت، بەڵکو گوێبیستی قسە خۆشەکان و ڕووی گەشی هەڵەبجەییەکان دەبیت!",
            highlightsKu = listOf(
                "دووکانی بەرهەمە سروشتی و خۆماڵییەکانی هەڵەبجە و هەورامان.",
                "چایخانە مێژووییەکان و چێشتخانەکانی خواردنی کوردەواری."
            ),
            visitorTipsKu = "باشترین شوێنە بۆ کڕینی دۆشاوی هەنار و هەنگوین و دیاریی گەشتەکەت.",
            bannerRes = R.drawable.img_halabja_bazaar,
            customImageUrl = IMG_CITY_51,
            galleryUrls = listOf(IMG_CITY_51, IMG_CITY_55, IMG_CITY_2)
        ),
        TouristPlace(
            id = "pasha_mosque",
            nameKu = "مزگەوتی گەورە (مزگەوتی پاشا)",
            subtitleKu = "شوێنەواری دێرینی ئایینی و زانستی ناوشار",
            region = TouristRegion.CITY_HERITAGE,
            category = TouristCategory.MOSQUE_CULTURE,
            bestSeasonKu = "هەموو وەرزەکانی ساڵ",
            distanceFromCenterKu = "ناوەندی شار",
            latitude = 35.1796,
            longitude = 45.9885,
            descriptionKu = "مزگەوتی گەورە یەکێکە لە کۆنترین مزگەوتەکانی شاری هەڵەبجە کە چەندین زانا و شاعیری ناسراوی کورد لە حوجرەکانیدا خوێندوویانە.",
            guideOverviewKu = "مزگەوتی پاشا یادەوەریی سەدەیەک لە فێرکردنی زانست و ئەدەب و کۆبوونەوەی خەڵکی هەڵەبجەیە.",
            highlightsKu = listOf(
                "تەلارسازییە کلاسیک و حەوشە سەرنجڕاکێشەکەی.",
                "مێژووی حوجرە و زانایانی هەڵەبجە."
            ),
            visitorTipsKu = "دەکەوێتە تەنیشت بازاڕی کۆن و دەتوانیت بە ئاسانی سەردانی بکەیت.",
            bannerRes = R.drawable.img_halabja_bazaar,
            customImageUrl = IMG_CITY_55,
            galleryUrls = listOf(IMG_CITY_55, IMG_CITY_51, IMG_CITY_1)
        ),
        TouristPlace(
            id = "public_park",
            nameKu = "پارکی گشتیی هەڵەبجە و بەرزایی بامۆک",
            subtitleKu = "باخچە سەوزەکان و دیمەنی پانۆرامای سەر شار",
            region = TouristRegion.CITY_HERITAGE,
            category = TouristCategory.ORCHARD_NATURE,
            bestSeasonKu = "بەهار و ئێوارانی هاوین",
            distanceFromCenterKu = "ناوشار و باکووری شار",
            latitude = 35.1848,
            longitude = 45.9845,
            descriptionKu = "پارکی گشتیی هەڵەبجە لە ناوشار و پارکی بەرزایی بامۆک لە باکووری شار دوو شوێنی سەوز و دڵگیرن بۆ پیاسەی ئێواران و بینینی دیمەنی تەواوی شار و شاخی شنروێ.",
            guideOverviewKu = "لە بەرزایی بامۆکەوە سەیری هەموو شاری هەڵەبجە بکە لە کاتی خۆرئاوابووندا؛ دیمەنێکی بێوێنەیە!",
            highlightsKu = listOf(
                "سەوزایی و نافورە و یاریی منداڵان.",
                "دیمەنی پانۆرامای تەواوی هەڵەبجە لە بامۆکەوە."
            ),
            visitorTipsKu = "ئێواران کاتی گونجاوە بۆ پیاسە و وێنەگرتن لە پارکی بامۆک.",
            bannerRes = R.drawable.img_halabja_monument,
            customImageUrl = IMG_CITY_2,
            galleryUrls = listOf(IMG_CITY_2, IMG_CITY_1, IMG_MONUMENT_1)
        ),
        TouristPlace(
            id = "adila_khanum_sera",
            nameKu = "گەڕەکی سەرا و میراتی عادیلە خانم",
            subtitleKu = "کۆڵانە کۆنەکان و مێژووی خاتوونی ئازای شارەزوور",
            region = TouristRegion.OLD_QUARTERS,
            category = TouristCategory.HISTORIC_QUARTER,
            bestSeasonKu = "بەهار و پاییز",
            distanceFromCenterKu = "ناوەندی کۆنی شار",
            latitude = 35.1766,
            longitude = 45.9904,
            isFeatured = true,
            descriptionKu = "گەڕەکی سەرا کۆنترین ناوەندی کارگێڕی و نیشتەجێبوونی هەڵەبجەیە کە بە ناوی سەرای مێژوویی عادیلە خانم (١٨٥٩–١٩٢٤) دەناسرێتەوە.",
            guideOverviewKu = "گەڕان لە کۆڵانەکانی گەڕەکی سەرادا تۆ دەگەڕێنێتەوە بۆ سەردەمی شکۆمەندیی عادیلە خانم و شاعیرانی وەک تاهیر بەگی جاف.",
            highlightsKu = listOf(
                "کۆڵان و خانووە کۆنەکانی ناوەندی مێژوویی.",
                "گێڕانەوەی مێژووی عادیلە خانم و ئاوەدانکردنەوەی هەڵەبجە."
            ),
            visitorTipsKu = "بە پێ پیاسە بە ناو سەرا و قەیسەری و مزگەوتی پاشادا بکە.",
            bannerRes = R.drawable.img_halabja_bazaar,
            customImageUrl = IMG_CITY_1,
            galleryUrls = listOf(IMG_CITY_1, IMG_CITY_51, IMG_CITY_55)
        ),
        TouristPlace(
            id = "kani_ashqan",
            nameKu = "گەڕەکی کانی عاشقان و پیرمحەمەد",
            subtitleKu = "کانییە مێژووییەکە و بەرزاییەکانی خۆرهەڵاتی شار",
            region = TouristRegion.OLD_QUARTERS,
            category = TouristCategory.HISTORIC_QUARTER,
            bestSeasonKu = "بەهار و پاییز",
            distanceFromCenterKu = "١.٥ کم خۆرهەڵاتی ناوشار",
            latitude = 35.1748,
            longitude = 45.9952,
            descriptionKu = "کانی عاشقان و پیرمحەمەد و کانی قوڵکە گەڕەکە هەرە ڕەسەن و خۆشەویستەکانی هەڵەبجەن کە بە کانییە سەرچاوەییەکانیان و میوانداریی خەڵکەکەیان ناوبانگیان هەیە.",
            guideOverviewKu = "ئەم گەڕەکانە ڕۆحی ڕەسەنی هەڵەبجەیان تێدایە؛ کانی عاشقان وەک شیعرێکی نەمرە لە دڵی شاردا.",
            highlightsKu = listOf(
                "کانی و سەرچاوە مێژووییەکانی گەڕەک.",
                "دیمەنی جوانی دەشتی شارەزوور لە بەرزاییەکانی پیرمحەمەدەوە."
            ),
            visitorTipsKu = "بۆ بینینی تێکەڵەی ژیانی ڕەسەنی شار و سروشتی دامێنی چیا سەردانی بکە.",
            bannerRes = R.drawable.img_halabja_bazaar,
            customImageUrl = IMG_CITY_2,
            galleryUrls = listOf(IMG_CITY_2, IMG_CITY_55, IMG_CITY_1)
        ),
        TouristPlace(
            id = "pomegranate_orchards",
            nameKu = "باخەکانی هەناری هەڵەبجە",
            subtitleKu = "بەهەشتی هەناری یاقووتی و فیستیڤاڵی پاییزی هەڵەبجە",
            region = TouristRegion.ORCHARDS_VILLAGES,
            category = TouristCategory.ORCHARD_NATURE,
            bestSeasonKu = "پاییز (ئۆکتۆبەر و نۆڤەمبەر)",
            distanceFromCenterKu = "٥ کم باشووری خۆرئاوا",
            latitude = 35.1540,
            longitude = 45.9555,
            isFeatured = true,
            descriptionKu = "هەناری هەڵەبجە بەناوبانگترین هەناری کوردستان و عێراقە. باخە گەورەکانی هەنار لە وەرزی پاییزدا پڕ دەبن لە هەناری سوور و گەشتیاران بۆ فیستیڤاڵی هەنار سەردانیان دەکەن.",
            guideOverviewKu = "کاتێک پاییز دێت، هەڵەبجە بە هەنارە یاقووتییەکانی هەموو کوردستان کۆدەکاتەوە؛ تامی هەناری هەڵەبجە هاوتای نییە!",
            highlightsKu = listOf(
                "فیستیڤاڵی ساڵانەی هەنار و بەرهەمە خۆماڵییەکان لە پاییزدا.",
                "تاقیکردنەوەی ئاوی هەناری تازە، ڕوبەهەنار و سرکەی خۆماڵی."
            ),
            visitorTipsKu = "لە کۆتایی مانگی ١٠ و سەرەتای مانگی ١١ باشترین کاتە بۆ سەردانی باخەکان و فیستیڤاڵ.",
            bannerRes = R.drawable.img_halabja_bazaar,
            customImageUrl = IMG_POM_1,
            galleryUrls = listOf(IMG_POM_1, IMG_POM_2, IMG_POM_3)
        ),
        TouristPlace(
            id = "anab_village",
            nameKu = "گوندی عەنەب و باخەکانی",
            subtitleKu = "گوندە دێرینەکەی کەناری هەڵەبجە و باخە سەوزەکانی",
            region = TouristRegion.ORCHARDS_VILLAGES,
            category = TouristCategory.ORCHARD_NATURE,
            bestSeasonKu = "بەهار و پاییز",
            distanceFromCenterKu = "٤ کم باکووری خۆرهەڵاتی ناوشار",
            latitude = 35.2067,
            longitude = 46.0183,
            isFeatured = true,
            descriptionKu = "عەنەب یەکێکە لە گوندە هەرە بەناوبانگ و دێرینەکانی سنووری شاری هەڵەبجە کە بە باخەکانی هەنار، هەنجیر، ترێ و کەشە ئارامەکەی دەناسرێتەوە.",
            guideOverviewKu = "عەنەب بە مێژوو و باخە سەوزەکانی، وێستگەیەکی زۆر خۆشەویستە لە باکووری خۆرهەڵاتی هەڵەبجە.",
            highlightsKu = listOf(
                "باخە سەوزەکانی هەنار و هەنجیر لە عەنەب.",
                "سروشتی هێمن و ڕێگای نزیک لە ناوشاری هەڵەبجەوە."
            ),
            visitorTipsKu = "بۆ بینینی باخەکانی عەنەب و کڕینی بەرهەمی خۆماڵی لە بەهار و پاییزدا سەردانی بکە.",
            bannerRes = R.drawable.img_hawraman_ahmadawa,
            customImageUrl = IMG_POM_2,
            galleryUrls = listOf(IMG_POM_2, IMG_POM_1, IMG_CITY_51)
        ),
        TouristPlace(
            id = "ababeyli_village",
            nameKu = "گوندی عەبابەیلێ",
            subtitleKu = "باخە گوێز و هەنارەکان لە دامێنی شاخی شنروێ",
            region = TouristRegion.ORCHARDS_VILLAGES,
            category = TouristCategory.ORCHARD_NATURE,
            bestSeasonKu = "بەهار، هاوین و پاییز",
            distanceFromCenterKu = "٤.٥ کم باشووری خۆرهەڵات",
            latitude = 35.1592,
            longitude = 46.0175,
            descriptionKu = "عەبابەیلێ گوندێکی مێژوویی و سەوزە لە دامێنی شاخی شنروێ؛ بە باخەکانی گوێز، هەنجیر، هەنار و نزیکی لە سەیرانگای چنارۆکەوە ناوبانگی هەیە.",
            guideOverviewKu = "لە دامێنی شاخی شنروێدا عەبابەیلێ جوانترین تێکەڵەی گوند و باخ و شاخ پیشان دەدات.",
            highlightsKu = listOf(
                "باخی هەنار و هەنجیر و دیمەنی شاخی شنروێ.",
                "نزیکە لە سەیرانگای چنارۆک و چاوگ."
            ),
            visitorTipsKu = "لە وەرزی میوەدا دەتوانیت سەردانی عەبابەیلێ و چنارۆک پێکەوە بکەیت.",
            bannerRes = R.drawable.img_hawraman_ahmadawa,
            customImageUrl = IMG_POM_3,
            galleryUrls = listOf(IMG_POM_3, IMG_HAWRAMAN, IMG_POM_1)
        ),
        TouristPlace(
            id = "sirwan_subdistrict",
            nameKu = "قەزای سیروان و دەشتی شارەزوور",
            subtitleKu = "سەبەتەی کشتوکاڵ و دیمەنی زێڕینی دەشتی شارەزوور",
            region = TouristRegion.SIRWAN_PLAIN,
            category = TouristCategory.ORCHARD_NATURE,
            bestSeasonKu = "بەهار (تەواوی دەشت سەوز دەبێت)",
            distanceFromCenterKu = "٨ کم باکووری خۆرئاوا",
            latitude = 35.2516,
            longitude = 45.9396,
            isFeatured = true,
            descriptionKu = "قەزای سیروان لە باکووری خۆرئاوای هەڵەبجە و دڵی دەشتی بەپیتی شارەزووردا هەڵکەوتووە و بە کێڵگە سەوزەکانی بەهار و گوڵەبەڕۆژەی هاوین و باخەکانی دەناسرێتەوە.",
            guideOverviewKu = "لە بەهاردا دەشتی سیروان و شارەزوور وەک فەرشێکی سەوز و گوڵاڵەسوورە دێتە بەرچاو.",
            highlightsKu = listOf(
                "کێڵگەی بەرفراوانی گوڵەبەڕۆژە، گەنم و سەوزایی بەهار.",
                "ئاڕاستەی ڕاستەوخۆ بەرەو ڕووباری سیروان و شارەزوور."
            ),
            visitorTipsKu = "لە مانگی نیسان و ئایاردا دیمەنی گوڵزارەکانی دەشتەکە زۆر ناوازەیە.",
            bannerRes = R.drawable.img_halabja_monument,
            customImageUrl = IMG_SIRWAN,
            galleryUrls = listOf(IMG_SIRWAN, IMG_CITY_1, IMG_POM_1)
        ),
        TouristPlace(
            id = "sirwan_river",
            nameKu = "ڕووباری سیروان و یەکگرتنی زەڵم",
            subtitleKu = "گەشتیاری سەر ڕووبار و دیمەنی ئاو و دەشت",
            region = TouristRegion.SIRWAN_PLAIN,
            category = TouristCategory.WATERFALL_SPRING,
            bestSeasonKu = "بەهار و پاییز",
            distanceFromCenterKu = "١٤ کم باشووری خۆرئاوا",
            latitude = 35.1460,
            longitude = 45.8490,
            isFeatured = true,
            descriptionKu = "ڕووباری گەورەی سیروان بە سنووری خۆرئاوای پارێزگای هەڵەبجەدا تێدەپەڕێت و لە نزیک باڵامبۆ و دەریاچەی دەربەندیخان لەگەڵ چەمی زەڵمدا تێکەڵ دەبێت.",
            guideOverviewKu = "بڕوانە هێز و جوانی ڕووباری سیروان؛ بە تەنیشت دەشتە زێڕینەکەی هەڵەبجەدا دەڕوات و ژیان دەبەخشێتە ناوچەکە.",
            highlightsKu = listOf(
                "خاڵی بەیەکگەیشتنی ئاوی زەڵم و سیروان.",
                "دیمەنی فراوانی دەشتی شارەزوور و شاخی باڵامبۆ."
            ),
            visitorTipsKu = "بۆ سەلامەتی، لە کاتی وەرزی لافاو و زۆربوونی ئاوی بەهاردا لە کەنارە مەترسیدارەکان دووربکەوەرەوە.",
            bannerRes = R.drawable.img_hawraman_ahmadawa,
            customImageUrl = IMG_SIRWAN,
            galleryUrls = listOf(IMG_SIRWAN, IMG_CITY_55, IMG_CITY_1)
        ),
        TouristPlace(
            id = "nawroli_village",
            nameKu = "ناوچە و گوندی نەوڕۆڵی",
            subtitleKu = "دۆڵە سەوزەکەی نێوان هەڵەبجە و ڕووباری سیروان",
            region = TouristRegion.SIRWAN_PLAIN,
            category = TouristCategory.ORCHARD_NATURE,
            bestSeasonKu = "بەهار، هاوین و پاییز",
            distanceFromCenterKu = "٧ کم باشووری خۆرئاوا",
            latitude = 35.1476,
            longitude = 45.9229,
            isFeatured = true,
            descriptionKu = "نەوڕۆڵی ناوچە و گوندێکی گەشتیاری و سروشتی بەناوبانگی دەوروبەری شاری هەڵەبجەیە کە بەرەو باڵامبۆ و ڕووباری سیروان درێژ دەبێتەوە و بە باخ و سەوزایی و کەشە ئارامەکەی دەناسرێتەوە.",
            guideOverviewKu = "نەوڕۆڵی وێستگەیەکی خۆشەویستی خەڵکی هەڵەبجەیە بۆ سەیران و بینینی تێکەڵبوونی دەشت و باخ بەرەو سیروان و باڵامبۆ.",
            highlightsKu = listOf(
                "باخە سەوزەکان و سەیرانگای کەناری ڕێگای سیروان.",
                "دیمەنی شاخی باڵامبۆ لە نەوڕۆڵییەوە."
            ),
            visitorTipsKu = "بۆ گەشتی ئێواران و پیاسەی ناو سروشتی دەوروبەری هەڵەبجە زۆر گونجاوە.",
            bannerRes = R.drawable.img_hawraman_ahmadawa,
            customImageUrl = IMG_SIRWAN,
            galleryUrls = listOf(IMG_SIRWAN, IMG_POM_1, IMG_CITY_51)
        ),
        TouristPlace(
            id = "sazan_village",
            nameKu = "گوندی سازان و دۆڵی سیروان",
            subtitleKu = "گوندە سەرنجڕاکێشەکەی کەنار ڕووباری سیروان لە بناری باڵامبۆ",
            region = TouristRegion.SIRWAN_PLAIN,
            category = TouristCategory.ORCHARD_NATURE,
            bestSeasonKu = "بەهار و پاییز",
            distanceFromCenterKu = "١٢ کم باشووری خۆرهەڵات",
            latitude = 35.0946,
            longitude = 46.0599,
            descriptionKu = "گوندی سازان لە بناری شاخی باڵامبۆ و لە نزیک ڕێڕەوی ڕووباری سیرواندا هەڵکەوتووە؛ بە باخە گوێز و هەنار و دیمەنە شاخاوییە دڵڕفێنەکانی دەناسرێتەوە.",
            guideOverviewKu = "سازان گوندێکی ڕەسەن و دڵگیرە لە سنووری باشووری هەڵەبجە؛ سروشتێکی بێگەردی کوردستانی هەیە.",
            highlightsKu = listOf(
                "کەنارەکانی سیروان و دیمەنی شاخی باڵامبۆ.",
                "باخە سروشتییەکانی گوند و هەوای خاوێن."
            ),
            visitorTipsKu = "ڕێگاکە شاخاوییە و دیمەنی زۆر جوانی هەیە؛ بۆ گەشتیارانی سروشت بژاردەیەکی نایابە.",
            bannerRes = R.drawable.img_hawraman_ahmadawa,
            customImageUrl = IMG_CITY_55,
            galleryUrls = listOf(IMG_CITY_55, IMG_SIRWAN, IMG_HAWRAMAN)
        ),
        TouristPlace(
            id = "zamaqi_tapakura",
            nameKu = "گوندەکانی زەمەقی و تەپەکوڕە",
            subtitleKu = "سروشت و باخە سەوزەکانی باکووری هەڵەبجە بەرەو خورماڵ",
            region = TouristRegion.ORCHARDS_VILLAGES,
            category = TouristCategory.ORCHARD_NATURE,
            bestSeasonKu = "بەهار و پاییز",
            distanceFromCenterKu = "٥.٥ کم باکوور",
            latitude = 35.2238,
            longitude = 45.9786,
            descriptionKu = "زەمەقی و تەپەکوڕە دوو گوندی دیاری دەوروبەری باکووری شاری هەڵەبجەن لەسەر ڕێگای خورماڵ و سیروان، کە بە دەشتی سەوز و باخەکانی میوە و مێژووی ناوچەکە ناوبانگیان هەیە.",
            guideOverviewKu = "لە نێوان هەڵەبجە، سیروان و خورماڵدا زەمەقی و تەپەکوڕە دیمەنی دەشتی شارەزوور و گوندنشینیی هەڵەبجە پیشان دەدەن.",
            highlightsKu = listOf(
                "دیمەنی کراوەی دەشتی شارەزوور و چیای هەورامان.",
                "باخە میوەکان و نزیکییان لە ناوەندی هەڵەبجەوە."
            ),
            visitorTipsKu = "لە ڕێگای چوون بۆ خورماڵ و زەڵم بە تەنیشتیاندا تێدەپەڕیت.",
            bannerRes = R.drawable.img_halabja_bazaar,
            customImageUrl = IMG_POM_2,
            galleryUrls = listOf(IMG_POM_2, IMG_CITY_1, IMG_CITY_51)
        )
    )
}

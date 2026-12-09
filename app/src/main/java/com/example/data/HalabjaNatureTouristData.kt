package com.example.data

import com.example.R
import com.example.model.TouristCategory
import com.example.model.TouristPlace
import com.example.model.TouristRegion

object HalabjaNatureTouristData {
    private const val IMG_AHMAD_AWA = "https://commons.wikimedia.org/wiki/Special:FilePath/Ahmad_awa_-_panoramio.jpg?width=900"
    private const val IMG_HAWRAMAN = "https://commons.wikimedia.org/wiki/Special:FilePath/Hawraman.jpg?width=900"
    private const val IMG_TAWELA_1 = "https://commons.wikimedia.org/wiki/Special:FilePath/Tawela,_Hawraman,_Halabja.jpg?width=900"
    private const val IMG_TAWELA_2 = "https://commons.wikimedia.org/wiki/Special:FilePath/Tawela_-_Kurdish_Village_in_Hawraman_-_Southern_Kurdistan_-_Iraq_-_2016_-_Diyar_Mohammed_Photography.jpg?width=900"
    private const val IMG_TAWELA_3 = "https://commons.wikimedia.org/wiki/Special:FilePath/Hawraman_-_Tawela_Village_in_Sulaymaniyah,_Kurdistan,_Iraq.jpg?width=900"
    private const val IMG_BIYARA_1 = "https://commons.wikimedia.org/wiki/Special:FilePath/Biyara.jpg?width=900"
    private const val IMG_BIYARA_2 = "https://commons.wikimedia.org/wiki/Special:FilePath/Biyara_city_2017.jpg?width=900"
    private const val IMG_KHURMAL_1 = "https://commons.wikimedia.org/wiki/Special:FilePath/Khurmal,_Halabja.jpg?width=900"
    private const val IMG_KHURMAL_2 = "https://commons.wikimedia.org/wiki/Special:FilePath/Khurmal_Grand_Mosque.jpg?width=900"
    private const val IMG_HALABJA_51 = "https://commons.wikimedia.org/wiki/Special:FilePath/Halabja,_Iraq_-_panoramio_%2851%29.jpg?width=900"
    private const val IMG_HALABJA_55 = "https://commons.wikimedia.org/wiki/Special:FilePath/Halabja,_Iraq_-_panoramio_%2855%29.jpg?width=900"
    private const val IMG_HALABJA_GENERAL = "https://commons.wikimedia.org/wiki/Special:FilePath/Halabja.jpg?width=900"
    private const val IMG_SIRWAN = "https://commons.wikimedia.org/wiki/Special:FilePath/Sirwan_river.jpg?width=900"

    val places: List<TouristPlace> = listOf(
        TouristPlace(
            id = "ahmad_awa_waterfall",
            nameKu = "تاڤگە و سەیرانگای ئەحمەدئاوا",
            subtitleKu = "بەناوبانگترین هاوینەهەوار و تاڤگەی هەڵەبجە و کوردستان",
            region = TouristRegion.AHMADAWA_ZALM,
            category = TouristCategory.WATERFALL_SPRING,
            bestSeasonKu = "بەهار و هاوین",
            distanceFromCenterKu = "٢٠ کم باکووری خۆرهەڵات",
            latitude = 35.3161,
            longitude = 46.0898,
            isFeatured = true,
            descriptionKu = "سەیرانگا و تاڤگەی ئەحمەدئاوا گەوهەری گەشتیاری پارێزگای هەڵەبجەیە. ئاوی تاڤگەکە لە دڵی چیای هەورامانەوە بە نێو تاشەبەردی سپی و درەختی گوێز و چناردا دەڕژێتە خوارەوە و کەشێکی فێنک و سەرنجڕاکێش دەبەخشێت.",
            guideOverviewKu = "ئێرە سەیرانگای ئەحمەدئاوایە؛ کاتێک هاژەی تاڤگەکە و فێنکیی باخە گوێزەکان تێکەڵ دەبن، هەر گەشتیارێک لێرە هەست دەکات لە ناو دڵی بەهەشتی کوردستاندایە.",
            highlightsKu = listOf(
                "تاڤگە سەرەکییەکە و پلیکانەکانی سەرکەوتن بۆ سەر سەرچاوەکە.",
                "کەپری گەشتیاری و چێشتخانە خۆماڵییەکان بە تەنیشت ئاوەکەوە.",
                "بازاڕی گەشتیاری بەرهەمەکانی هەورامان (گوێز، هەنار، هەنجیر، سماق، کەلەپوور)."
            ),
            visitorTipsKu = "بەیانی زوو یان ڕۆژانی ئاسایی هەفتە سەردانی بکە بۆ ئارامی زیاتر؛ پێڵاوی گونجاو لەپێ بکە.",
            bannerRes = R.drawable.img_hawraman_ahmadawa,
            customImageUrl = IMG_AHMAD_AWA,
            galleryUrls = listOf(IMG_AHMAD_AWA, IMG_HAWRAMAN, IMG_KHURMAL_1)
        ),
        TouristPlace(
            id = "zalm_spring",
            nameKu = "سەرچاوە و هاوینەهەواری زەڵم",
            subtitleKu = "ئاوە زوڵاڵ و ساردەکەی داوێنی هەورامان",
            region = TouristRegion.AHMADAWA_ZALM,
            category = TouristCategory.WATERFALL_SPRING,
            bestSeasonKu = "بەهار، هاوین و پاییز",
            distanceFromCenterKu = "١٨ کم باکووری خۆرهەڵات",
            latitude = 35.3147,
            longitude = 46.0853,
            isFeatured = true,
            descriptionKu = "سەرچاوەی ئاوی زەڵم لە نزیک خورماڵ و بناری ئەحمەدئاوا هەڵدەقوڵێت و بە یەکێک لە گەورەترین و پاکترین سەرچاوە ئاوییەکانی کوردستان دادەنرێت.",
            guideOverviewKu = "ئاوی زەڵم تەنها سەرچاوەیەکی سروشتی نییە، بەڵکو شادەماری ژیان و فێنکاییە بۆ هەموو ناوچەی خورماڵ و دەشتی شارەزوور.",
            highlightsKu = listOf(
                "کانی و ئەشکەوتی هەڵقوڵانی ئاوی سارد و زوڵاڵ.",
                "باخە چڕەکانی دەوروبەری چەمی زەڵم و سێبەری دارچنار."
            ),
            visitorTipsKu = "لەسەر ڕێگای خورماڵ بۆ ئەحمەدئاوا دەکەوێتە دۆڵە سەرەکییەکە و گونجاوە بۆ پشووی خێزانی.",
            bannerRes = R.drawable.img_hawraman_ahmadawa,
            customImageUrl = IMG_HAWRAMAN,
            galleryUrls = listOf(IMG_HAWRAMAN, IMG_AHMAD_AWA, IMG_KHURMAL_1)
        ),
        TouristPlace(
            id = "khurmal_town",
            nameKu = "ناحیەی خورماڵ و گەرماوە دێرینەکان",
            subtitleKu = "شارۆچکەی مێژوویی و دەروازەی هەورامان و زەڵم",
            region = TouristRegion.AHMADAWA_ZALM,
            category = TouristCategory.HERITAGE_MONUMENT,
            bestSeasonKu = "بەهار و پاییز",
            distanceFromCenterKu = "١٤ کم باکوور",
            latitude = 35.2986,
            longitude = 46.0359,
            descriptionKu = "خورماڵ شارۆچکەیەکی مێژوویی دێرینە و خاڵی بەیەکگەیشتنی دەشتی شارەزوور و چیاکانی هەورامانە؛ بە کانیاو و گەرماوی سروشتی و شوێنەوارە دێرینەکان دەناسرێتەوە.",
            guideOverviewKu = "لە خورماڵ هەموو شتێک بۆنی مێژوو و ڕەسەنایەتی لێدێت؛ وێستگەی سەرەکییە بەرەو زەڵم، ئەحمەدئاوا و هەورامان.",
            highlightsKu = listOf(
                "منارە و مزگەوتی کۆنی خورماڵ و گەڕەکە دێرینەکان.",
                "گەرماوی کۆن و کانی و باخە میوەکان."
            ),
            visitorTipsKu = "لە ڕێگای خورماڵەوە سەردانی منارەی مێژوویی و سەرچاوەی زەڵم پێکەوە بکە.",
            bannerRes = R.drawable.img_halabja_bazaar,
            customImageUrl = IMG_KHURMAL_1,
            galleryUrls = listOf(IMG_KHURMAL_1, IMG_KHURMAL_2, IMG_AHMAD_AWA)
        ),
        TouristPlace(
            id = "khurmal_minaret",
            nameKu = "مزگەوتی گەورە و منارەی مێژوویی خورماڵ",
            subtitleKu = "شوێنەوارە بەنرخەکەی خشتی سوور لە خورماڵ",
            region = TouristRegion.AHMADAWA_ZALM,
            category = TouristCategory.MOSQUE_CULTURE,
            bestSeasonKu = "هەموو وەرزەکانی ساڵ",
            distanceFromCenterKu = "١٤.٥ کم باکوور",
            latitude = 35.3005,
            longitude = 46.0342,
            descriptionKu = "منارە و مزگەوتی کۆنی خورماڵ بە خشتی سوور و نەخش و نیگاری دێرین دروست کراوە و یەکێکە لە گرنگترین شوێنەوارە مێژووییەکانی پارێزگای هەڵەبجە.",
            guideOverviewKu = "ئەم منارە دێرینە سەدان ساڵە وەک شایەتحاڵی شارستانیەتی خورماڵ و هەڵەبجە بە پێوە وەستاوە.",
            highlightsKu = listOf(
                "تەلارسازیی خشتی سوور و نەخشە هندەسییە دێرینەکان.",
                "نزیکە لە بازاڕ و سەرچاوە ئاوییەکانی خورماڵ."
            ),
            visitorTipsKu = "بۆ حەزکردووانی مێژوو و فۆتۆگرافیی شوێنەواری زۆر سەرنجڕاکێشە.",
            bannerRes = R.drawable.img_halabja_bazaar,
            customImageUrl = IMG_KHURMAL_2,
            galleryUrls = listOf(IMG_KHURMAL_2, IMG_KHURMAL_1, IMG_HALABJA_51)
        ),
        TouristPlace(
            id = "tawela_town",
            nameKu = "شارۆچکەی گەشتیاری تەوێڵە",
            subtitleKu = "شاری پێپلیکەیی و سەربانە جوانەکانی هەورامان",
            region = TouristRegion.HAWRAMAN,
            category = TouristCategory.MOUNTAIN_RESORT,
            bestSeasonKu = "بەهار، هاوین و سەرەتای پاییز",
            distanceFromCenterKu = "٢٦ کم خۆرهەڵات",
            latitude = 35.2014,
            longitude = 46.1841,
            isFeatured = true,
            descriptionKu = "تەوێڵە لە ناو دڵی چیاکانی هەوراماندا هەڵکەوتووە و بە تەلارسازییە بەردینە پێپلیکەییەکەی دەناسرێتەوە کە سەربانی هەر ماڵێک حەوشەی ماڵی سەرەوەیە.",
            guideOverviewKu = "لە تەوێڵەدا مرۆڤ سەرسام دەبێت بە داهێنانی خەڵکی هەورامان؛ خانووە بەردینەکان و دارگوێزە سەدان ساڵەکان تابلۆیەکی جیهانییان دروست کردووە.",
            highlightsKu = listOf(
                "تەلارسازیی پێپلیکەیی بێ بەکارهێنانی چیمەنتۆ لە خانووە کۆنەکاندا.",
                "باخە بەرفراوانەکانی گوێز، توو، ترێ و هەڵوژە.",
                "بازاڕی کڵاشچێتی، شاڵی هەورامی و خواردنی ڕەسەنی وەک کلانە."
            ),
            visitorTipsKu = "کڵاشی دەستچنی تەوێڵە و گوێزی تازەی هەورامان وەک دیاری لەگەڵ خۆت بهێنەرەوە.",
            bannerRes = R.drawable.img_hawraman_ahmadawa,
            customImageUrl = IMG_TAWELA_1,
            galleryUrls = listOf(IMG_TAWELA_1, IMG_TAWELA_2, IMG_TAWELA_3, IMG_HAWRAMAN)
        ),
        TouristPlace(
            id = "biyara_town",
            nameKu = "ناحیەی بیارە و باخەکانی",
            subtitleKu = "ئاوێتەبوونی سروشتی هەورامان، گوێز و فەرهەنگ",
            region = TouristRegion.HAWRAMAN,
            category = TouristCategory.MOUNTAIN_RESORT,
            bestSeasonKu = "بەهار، هاوین و پاییز",
            distanceFromCenterKu = "٢٢ کم باکووری خۆرهەڵات",
            latitude = 35.2306,
            longitude = 46.1208,
            isFeatured = true,
            descriptionKu = "بیارە دڵی هەورامانە لە پارێزگای هەڵەبجە؛ شارۆچکەکە بە دۆڵە سەوزەکانی، کانیاوە زۆرەکانی، دارگوێز، توو و هەنجیرەوە، وێستگەی سەرەکی گەشتیارانە.",
            guideOverviewKu = "هەر کاتێک بە ڕێگای بیارەدا سەر دەکەویت، بۆنی گوێز و گەڵای تەڕ و دەنگی ئاو پێشوازیت لێ دەکەن.",
            highlightsKu = listOf(
                "باخە چڕەکانی گوێز و هەنجیر و توو.",
                "سەیرانگاکانی سەر ڕێگای بیارە – تەوێڵە.",
                "پیشەی دەستی کڵاش و جلوبەرگی ڕەسەنی هەورامی."
            ),
            visitorTipsKu = "ڕێگای نێوان بیارە و تەوێڵە چەندین شوێنی وەستانی تێدایە بۆ وێنەگرتن و چاخواردنەوە.",
            bannerRes = R.drawable.img_hawraman_ahmadawa,
            customImageUrl = IMG_BIYARA_1,
            galleryUrls = listOf(IMG_BIYARA_1, IMG_BIYARA_2, IMG_TAWELA_2)
        ),
        TouristPlace(
            id = "khanqah_biyara",
            nameKu = "خانەقای بیارە",
            subtitleKu = "مەڵبەندی دێرینی عیرفان، زانست و ئەدەبی کوردی",
            region = TouristRegion.HAWRAMAN,
            category = TouristCategory.MOSQUE_CULTURE,
            bestSeasonKu = "هەموو وەرزەکانی ساڵ",
            distanceFromCenterKu = "٢٢.٥ کم باکووری خۆرهەڵات",
            latitude = 35.2288,
            longitude = 46.1230,
            descriptionKu = "خانەقای بیارە یەکێکە لە گرنگترین مەڵبەندە ئایینی و مەعنەوی و مێژووییەکانی کوردستان کە خزمەتێکی گەورەی بە فەرهەنگ و ئەدەبی کوردی کردووە.",
            guideOverviewKu = "سەردانیکردنی خانەقای بیارە گەشتێکە بۆ ناو ئارامی و مێژووی زانست و ئەدەبی کوردی لە هەورامان.",
            highlightsKu = listOf(
                "تەلارسازییە ڕەسەن و حەوشە ئارامەکەی خانەقا.",
                "مێژووی پەیوەندیی لەگەڵ شاعیر و زانایانی کوردستان."
            ),
            visitorTipsKu = "ڕێز لە ئارامی و تایبەتمەندیی ئەم مەڵبەندە بگرە و جلوبەرگی گونجاو بپۆشە.",
            bannerRes = R.drawable.img_hawraman_ahmadawa,
            customImageUrl = IMG_BIYARA_2,
            galleryUrls = listOf(IMG_BIYARA_2, IMG_BIYARA_1, IMG_HAWRAMAN)
        ),
        TouristPlace(
            id = "balkha_village",
            nameKu = "گوندی بەڵخە و سروشتی هەورامان",
            subtitleKu = "دۆڵە سەوزەکەی نێوان بیارە و تەوێڵە",
            region = TouristRegion.HAWRAMAN,
            category = TouristCategory.ORCHARD_NATURE,
            bestSeasonKu = "بەهار، هاوین و پاییز",
            distanceFromCenterKu = "٢٣ کم خۆرهەڵات",
            latitude = 35.2007,
            longitude = 46.1482,
            descriptionKu = "بەڵخە گوندێکی دڵڕفێنی هەورامانە لە نێوان بیارە و تەوێڵەدا؛ بە باخی گوێز، هەنار، هەڵوژە و کانییە ساردەکانی و هەوای پاکەوە بەناوبانگە.",
            guideOverviewKu = "وێستگەیەکی زۆر ئارامە لە نێوان بیارە و تەوێڵە بۆ بینینی ژیانی گوندنشینی هەورامان.",
            highlightsKu = listOf(
                "کانی و جۆگەلە ئاوییەکانی ناو باخەکان.",
                "بەرهەمی گوێز، سماق و مێوژی خۆماڵی."
            ),
            visitorTipsKu = "لە کاتی چوون لە بیارەوە بەرەو تەوێڵە، بۆ پشوو و کڕینی بەرهەمی خۆماڵی لێی بوەستە.",
            bannerRes = R.drawable.img_hawraman_ahmadawa,
            customImageUrl = IMG_TAWELA_3,
            galleryUrls = listOf(IMG_TAWELA_3, IMG_TAWELA_1, IMG_BIYARA_1)
        ),
        TouristPlace(
            id = "gulp_hanay_din",
            nameKu = "گوندەکانی گوڵپ و هانەی دن",
            subtitleKu = "دۆڵە ئارام و باخە سەوزەکانی هەورامان",
            region = TouristRegion.HAWRAMAN,
            category = TouristCategory.ORCHARD_NATURE,
            bestSeasonKu = "بەهار و پاییز",
            distanceFromCenterKu = "١٦ کم باکووری خۆرهەڵات",
            latitude = 35.2598,
            longitude = 46.0631,
            descriptionKu = "گوڵپ و هانەی دن دوو گوندی ڕەسەنی هەورامانن لە نێوان خورماڵ و بیارەدا؛ لە نێو تاشەبەردە سپییەکان و باخە سەوزەکانی هەنار، گوێز و هەنجیردا هەڵکەوتوون.",
            guideOverviewKu = "بۆ ئەوانەی بەدوای بێدەنگی سروشت و دیمەنی ڕەسەنی گوندەکانی هەوراماندا دەگەڕێن، گوڵپ و هانەی دن باشترین بژاردەن.",
            highlightsKu = listOf(
                "دیمەنی تاشەبەرد و دارستانە سروشتییەکانی هەورامان.",
                "بەرهەمی خۆماڵیی وەک ڕوبەهەنار، هەنجیر، سماق و مێوژ."
            ),
            visitorTipsKu = "ڕێگاکان پیچاوپێچن؛ بە هێواشی شۆفێری بکە و چێژ لە دیمەنی دۆڵەکان وەربگرە.",
            bannerRes = R.drawable.img_hawraman_ahmadawa,
            customImageUrl = IMG_TAWELA_2,
            galleryUrls = listOf(IMG_TAWELA_2, IMG_HAWRAMAN, IMG_BIYARA_1)
        ),
        TouristPlace(
            id = "sargat_village",
            nameKu = "گوندی سەرگەت",
            subtitleKu = "گوندە فێنک و جوانەکەی داوێنی چیا",
            region = TouristRegion.HAWRAMAN,
            category = TouristCategory.ORCHARD_NATURE,
            bestSeasonKu = "بەهار و هاوین",
            distanceFromCenterKu = "١٩ کم باکووری خۆرهەڵات",
            latitude = 35.2685,
            longitude = 46.0910,
            descriptionKu = "سەرگەت گوندێکی دڵگیری داوێنی هەورامانە لە نزیک ئەحمەدئاوا و بیارە، کە بە باخی میوە و ئاوی سازگار و هەوای فێنکی شاخاوییەکەی دەناسرێتەوە.",
            guideOverviewKu = "سەرگەت نموونەی جوانی و زیندوویی گوندەکانی پارێزگای هەڵەبجەیە کە هەموو وەرزێک جێگەی سەرنجی میوانانە.",
            highlightsKu = listOf(
                "کانی و ئاوی خاوێنی ناو دۆڵەکە.",
                "ڕوانگەی دڵگیر بەرەو شاخەکانی هەورامان."
            ),
            visitorTipsKu = "گونجاوە بۆ وەستانی کورت و گرتنی وێنەی پانۆرامای دۆڵەکە.",
            bannerRes = R.drawable.img_hawraman_ahmadawa,
            customImageUrl = IMG_HAWRAMAN,
            galleryUrls = listOf(IMG_HAWRAMAN, IMG_TAWELA_1, IMG_AHMAD_AWA)
        ),
        TouristPlace(
            id = "chawg_resort",
            nameKu = "سەیرانگای چاوگ",
            subtitleKu = "نزیکترین هاوینەهەوار و کانی فێنک لە ناوشاری هەڵەبجەوە",
            region = TouristRegion.MOUNTAINS_RESORTS,
            category = TouristCategory.MOUNTAIN_RESORT,
            bestSeasonKu = "بەهار و هاوین",
            distanceFromCenterKu = "٤.٥ کم باشوور",
            latitude = 35.1425,
            longitude = 45.9950,
            isFeatured = true,
            descriptionKu = "سەیرانگای چاوگ لە بناری شاخی شنروێ هەڵکەوتووە و بە کانییە ساردەکەی و سێبەری چنارە بەرزەکان بووەتە خۆشەویستترین سەیرانگای خێزانانی هەڵەبجە.",
            guideOverviewKu = "سەیرانگای چاوگ بە چەند خولەکێک لە ناوشارەوە دوورە و یەکسەر دەتباتە ناو سێبەر و هەوای فێنکی بناری شنروێ.",
            highlightsKu = listOf(
                "ئاوی کانیی سارد و دارچنارە دێرینەکان.",
                "شوێنی دانیشتنی خێزانی و کەپرەکان."
            ),
            visitorTipsKu = "باشترین شوێنە بۆ گەشتی ئێواران و پشووی خێزانی لەگەڵ چای سەر خەڵووز.",
            bannerRes = R.drawable.img_hawraman_ahmadawa,
            customImageUrl = IMG_HALABJA_55,
            galleryUrls = listOf(IMG_HALABJA_55, IMG_HALABJA_51, IMG_AHMAD_AWA)
        ),
        TouristPlace(
            id = "chnarok_spring",
            nameKu = "سەیرانگای چنارۆک",
            subtitleKu = "ئاوی فێنک و سێبەری چنار لە دامێنی شنروێ",
            region = TouristRegion.MOUNTAINS_RESORTS,
            category = TouristCategory.WATERFALL_SPRING,
            bestSeasonKu = "بەهار و هاوین",
            distanceFromCenterKu = "٥ کم باشووری خۆرهەڵات",
            latitude = 35.1468,
            longitude = 46.0048,
            descriptionKu = "سەیرانگای چنارۆک لە دامێنی شاخی شنروێ و تەنیشت عەبابەیلێ هەڵکەوتووە؛ شوێنێکی دڵگیرە بۆ حەوانەوەی خێزانی لە نێو سەوزایی و درەختەکاندا.",
            guideOverviewKu = "لە چنارۆک دەتوانیت بە ئاسانی لە شار بچیتە دەرەوە و لە باوەشی سروشتدا پشوو بدەیت.",
            highlightsKu = listOf(
                "درەختی چنار و کانی و شوێنی سەیران.",
                "نزیکی لە عەبابەیلێ و چاوگەوە."
            ),
            visitorTipsKu = "لە بەهاردا زۆر سەوز و جوانە؛ گونجاوە بۆ پشووی ئێواران.",
            bannerRes = R.drawable.img_hawraman_ahmadawa,
            customImageUrl = IMG_HALABJA_GENERAL,
            galleryUrls = listOf(IMG_HALABJA_GENERAL, IMG_HALABJA_55, IMG_SIRWAN)
        ),
        TouristPlace(
            id = "mount_shnroy",
            nameKu = "شاخی شنروێ",
            subtitleKu = "هێمای سەربەرزی هەڵەبجە و بەهەشتی شاخەوانان",
            region = TouristRegion.MOUNTAINS_RESORTS,
            category = TouristCategory.MOUNTAIN_RESORT,
            bestSeasonKu = "بەهار و پاییز (بۆ شاخەوانی)",
            distanceFromCenterKu = "٧ کم باشووری خۆرهەڵات",
            latitude = 35.1342,
            longitude = 46.0195,
            isFeatured = true,
            descriptionKu = "شاخی شنروێ وەک پاسەوانێکی مەزن بەسەر شاری هەڵەبجەدا دەڕوانێت؛ لە بەهاردا بە گوڵ و ڕێواس دەڕازێتەوە و لە زستانیشدا بەرگی سپی بەفر دەپۆشێت.",
            guideOverviewKu = "لە هەر شوێنێکی هەڵەبجەوە ڕوو بکەیتە ئاسمان، شنروێ دەبینیت؛ سەرکەوتن بۆ لوتکەکانی وێنەیەکی لەبیرنەکراوی تەواوی شارەزوورت پێ دەبەخشێت.",
            highlightsKu = listOf(
                "دیمەنی پانۆرامای تەواوی شاری هەڵەبجە و دەشتی شارەزوور.",
                "گژوگیای بەهاری وەک ڕێواس، کەنگر و گوڵی کێوی."
            ),
            visitorTipsKu = "بۆ شاخەوانی، لەگەڵ ڕێبەر یان گرووپی شاخەوانی سەربکەوە و ئاوی پێویست هەڵبگرە.",
            bannerRes = R.drawable.img_halabja_monument,
            customImageUrl = IMG_HALABJA_51,
            galleryUrls = listOf(IMG_HALABJA_51, IMG_HALABJA_GENERAL, IMG_HAWRAMAN)
        ),
        TouristPlace(
            id = "mount_balambo",
            nameKu = "شاخی باڵامبۆ",
            subtitleKu = "لوتکەی سەرکەشی سەر ڕووباری سیروان و دەربەندیخان",
            region = TouristRegion.MOUNTAINS_RESORTS,
            category = TouristCategory.MOUNTAIN_RESORT,
            bestSeasonKu = "بەهار و پاییز",
            distanceFromCenterKu = "٩ کم باشووری خۆرهەڵات",
            latitude = 35.1014,
            longitude = 46.0122,
            isFeatured = true,
            descriptionKu = "شاخی باڵامبۆ یەکێکە لە چیا بەناوبانگەکانی باشووری پارێزگای هەڵەبجە کە دیمەنێکی بێوێنەی بەسەر ڕووباری سیروان، نەوڕۆڵی و دەریاچەی دەربەندیخاندا هەیە.",
            guideOverviewKu = "دیمەنی تێکەڵبوونی چیا و ئاو لە باڵامبۆوە یەکێکە لە جوانترین گۆشەکانی سروشتی پارێزگای هەڵەبجە.",
            highlightsKu = listOf(
                "ڕوانگەی سروشتی بەسەر ڕووباری سیروان و نەوڕۆڵی و دەشتی شارەزووردا.",
                "سەیران و گەشتی شاخەوانان."
            ),
            visitorTipsKu = "کاتی خۆرئاوابوون دیمەنێکی سەرسوڕهێنەری هەیە بۆ وێنەگرتن.",
            bannerRes = R.drawable.img_halabja_monument,
            customImageUrl = IMG_SIRWAN,
            galleryUrls = listOf(IMG_SIRWAN, IMG_HALABJA_51, IMG_HALABJA_GENERAL)
        ),
        TouristPlace(
            id = "darashish_village",
            nameKu = "گوندەکانی دەرەشیش و کانییەکانی",
            subtitleKu = "ناوچەی سەوز و شاخاوی دەوروبەری هەڵەبجە بەرەو هەورامان",
            region = TouristRegion.MOUNTAINS_RESORTS,
            category = TouristCategory.ORCHARD_NATURE,
            bestSeasonKu = "بەهار و هاوین",
            distanceFromCenterKu = "٦.٥ کم باکووری خۆرهەڵات",
            latitude = 35.2055,
            longitude = 46.0338,
            descriptionKu = "دەرەشیشی سەروو و خواروو دوو گوندی دڵگیری دەوروبەری شاری هەڵەبجەن لە دۆڵە سەوزەکانی دامێنی هەوراماندا کە بە باخی گوێز، هەنجیر و ئاوە ساردەکان دەناسرێنەوە.",
            guideOverviewKu = "دەرەشیش دەروازەی چوونە ناو سروشتی شاخاوی نێوان هەڵەبجە و هەورامانە؛ شوێنێکی ئارامە بۆ گەشتی سروشتدۆستان.",
            highlightsKu = listOf(
                "کانی و باخە سەوزەکانی دەرەشیشی سەروو و خواروو.",
                "ڕێگای سروشتی بەرەو دامێنی هەورامان."
            ),
            visitorTipsKu = "لە وەرزی بەهاردا سروشتەکەی زۆر سەوز و فێنکە.",
            bannerRes = R.drawable.img_hawraman_ahmadawa,
            customImageUrl = IMG_HAWRAMAN,
            galleryUrls = listOf(IMG_HAWRAMAN, IMG_TAWELA_1, IMG_HALABJA_51)
        )
    )
}

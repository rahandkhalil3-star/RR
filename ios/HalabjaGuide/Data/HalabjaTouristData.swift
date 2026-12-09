import Foundation

enum HalabjaTouristData {
    private static let imgAhmadAwa = "https://commons.wikimedia.org/wiki/Special:FilePath/Ahmad_awa_-_panoramio.jpg?width=900"
    private static let imgHawraman = "https://commons.wikimedia.org/wiki/Special:FilePath/Hawraman.jpg?width=900"
    private static let imgTawela1 = "https://commons.wikimedia.org/wiki/Special:FilePath/Tawela,_Hawraman,_Halabja.jpg?width=900"
    private static let imgTawela2 = "https://commons.wikimedia.org/wiki/Special:FilePath/Tawela_-_Kurdish_Village_in_Hawraman_-_Southern_Kurdistan_-_Iraq_-_2016_-_Diyar_Mohammed_Photography.jpg?width=900"
    private static let imgTawela3 = "https://commons.wikimedia.org/wiki/Special:FilePath/Hawraman_-_Tawela_Village_in_Sulaymaniyah,_Kurdistan,_Iraq.jpg?width=900"
    private static let imgBiyara1 = "https://commons.wikimedia.org/wiki/Special:FilePath/Biyara.jpg?width=900"
    private static let imgBiyara2 = "https://commons.wikimedia.org/wiki/Special:FilePath/Biyara_city_2017.jpg?width=900"
    private static let imgKhurmal1 = "https://commons.wikimedia.org/wiki/Special:FilePath/Khurmal,_Halabja.jpg?width=900"
    private static let imgKhurmal2 = "https://commons.wikimedia.org/wiki/Special:FilePath/Khurmal_Grand_Mosque.jpg?width=900"
    private static let imgMonument1 = "https://commons.wikimedia.org/wiki/Special:FilePath/Halabja_monuments.jpg?width=900"
    private static let imgMonument2 = "https://commons.wikimedia.org/wiki/Special:FilePath/Halabja_monument.jpg?width=900"
    private static let imgMonument3 = "https://commons.wikimedia.org/wiki/Special:FilePath/Halabja_chemical_attack_monument.jpg?width=900"
    private static let imgCity1 = "https://commons.wikimedia.org/wiki/Special:FilePath/Halabja.jpg?width=900"
    private static let imgCity2 = "https://commons.wikimedia.org/wiki/Special:FilePath/Halabjah.jpg?width=900"
    private static let imgCity51 = "https://commons.wikimedia.org/wiki/Special:FilePath/Halabja,_Iraq_-_panoramio_%2851%29.jpg?width=900"
    private static let imgCity55 = "https://commons.wikimedia.org/wiki/Special:FilePath/Halabja,_Iraq_-_panoramio_%2855%29.jpg?width=900"
    private static let imgSirwan = "https://commons.wikimedia.org/wiki/Special:FilePath/Sirwan_river.jpg?width=900"
    private static let imgPom1 = "https://commons.wikimedia.org/wiki/Special:FilePath/Pomegranates_1.jpg?width=900"
    private static let imgPom2 = "https://commons.wikimedia.org/wiki/Special:FilePath/Pomegranate.jpg?width=900"
    private static let imgPom3 = "https://commons.wikimedia.org/wiki/Special:FilePath/Pomegranate_fruit_-_whole_and_piece_with_arils.jpg?width=900"

    static let allPlaces: [TouristPlace] = [
        TouristPlace(
            id: "ahmad_awa_waterfall",
            nameKu: "تاڤگە و سەیرانگای ئەحمەدئاوا",
            subtitleKu: "بەناوبانگترین هاوینەهەوار و تاڤگەی هەڵەبجە و کوردستان",
            region: .ahmadawaZalm,
            category: .waterfallSpring,
            bestSeasonKu: "بەهار و هاوین",
            distanceFromCenterKu: "٢٠ کم باکووری خۆرهەڵات",
            latitude: 35.3161,
            longitude: 46.0898,
            isFeatured: true,
            descriptionKu: "سەیرانگا و تاڤگەی ئەحمەدئاوا گەوهەری گەشتیاری پارێزگای هەڵەبجەیە. ئاوی تاڤگەکە لە دڵی چیای هەورامانەوە بە نێو تاشەبەردی سپی و درەختی گوێز و چناردا دەڕژێتە خوارەوە و کەشێکی فێنک و سەرنجڕاکێش دەبەخشێت.",
            guideOverviewKu: "ئێرە سەیرانگای ئەحمەدئاوایە؛ کاتێک هاژەی تاڤگەکە و فێنکیی باخە گوێزەکان تێکەڵ دەبن، هەر گەشتیارێک لێرە هەست دەکات لە ناو دڵی بەهەشتی کوردستاندایە.",
            highlightsKu: [
                "تاڤگە سەرەکییەکە و پلیکانەکانی سەرکەوتن بۆ سەر سەرچاوەکە.",
                "کەپری گەشتیاری و چێشتخانە خۆماڵییەکان بە تەنیشت ئاوەکەوە.",
                "بازاڕی گەشتیاری بەرهەمەکانی هەورامان (گوێز، هەنار، هەنجیر، سماق، کەلەپوور)."
            ],
            visitorTipsKu: "بەیانی زوو یان ڕۆژانی ئاسایی هەفتە سەردانی بکە بۆ ئارامی زیاتر؛ پێڵاوی گونجاو لەپێ بکە.",
            bannerName: "img_hawraman_ahmadawa",
            customImageUrl: imgAhmadAwa,
            galleryUrls: [imgAhmadAwa, imgHawraman, imgKhurmal1]
        ),
        TouristPlace(
            id: "zalm_spring",
            nameKu: "سەرچاوە و هاوینەهەواری زەڵم",
            subtitleKu: "ئاوە زوڵاڵ و ساردەکەی داوێنی هەورامان",
            region: .ahmadawaZalm,
            category: .waterfallSpring,
            bestSeasonKu: "بەهار، هاوین و پاییز",
            distanceFromCenterKu: "١٨ کم باکووری خۆرهەڵات",
            latitude: 35.3147,
            longitude: 46.0853,
            isFeatured: true,
            descriptionKu: "سەرچاوەی ئاوی زەڵم لە نزیک خورماڵ و بناری ئەحمەدئاوا هەڵدەقوڵێت و بە یەکێک لە گەورەترین و پاکترین سەرچاوە ئاوییەکانی کوردستان دادەنرێت.",
            guideOverviewKu: "ئاوی زەڵم تەنها سەرچاوەیەکی سروشتی نییە، بەڵکو شادەماری ژیان و فێنکاییە بۆ هەموو ناوچەی خورماڵ و دەشتی شارەزوور.",
            highlightsKu: [
                "کانی و ئەشکەوتی هەڵقوڵانی ئاوی سارد و زوڵاڵ.",
                "باخە چڕەکانی دەوروبەری چەمی زەڵم و سێبەری دارچنار."
            ],
            visitorTipsKu: "لەسەر ڕێگای خورماڵ بۆ ئەحمەدئاوا دەکەوێتە دۆڵە سەرەکییەکە و گونجاوە بۆ پشووی خێزانی.",
            bannerName: "img_hawraman_ahmadawa",
            customImageUrl: imgHawraman,
            galleryUrls: [imgHawraman, imgAhmadAwa, imgKhurmal1]
        ),
        TouristPlace(
            id: "khurmal_town",
            nameKu: "ناحیەی خورماڵ و گەرماوە دێرینەکان",
            subtitleKu: "شارۆچکەی مێژوویی و دەروازەی هەورامان و زەڵم",
            region: .ahmadawaZalm,
            category: .heritageMonument,
            bestSeasonKu: "بەهار و پاییز",
            distanceFromCenterKu: "١٤ کم باکوور",
            latitude: 35.2986,
            longitude: 46.0359,
            isFeatured: false,
            descriptionKu: "خورماڵ شارۆچکەیەکی مێژوویی دێرینە و خاڵی بەیەکگەیشتنی دەشتی شارەزوور و چیاکانی هەورامانە؛ بە کانیاو و گەرماوی سروشتی و شوێنەوارە دێرینەکان دەناسرێتەوە.",
            guideOverviewKu: "لە خورماڵ هەموو شتێک بۆنی مێژوو و ڕەسەنایەتی لێدێت؛ وێستگەی سەرەکییە بەرەو زەڵم، ئەحمەدئاوا و هەورامان.",
            highlightsKu: [
                "منارە و مزگەوتی کۆنی خورماڵ و گەڕەکە دێرینەکان.",
                "گەرماوی کۆن و کانی و باخە میوەکان."
            ],
            visitorTipsKu: "لە ڕێگای خورماڵەوە سەردانی منارەی مێژوویی و سەرچاوەی زەڵم پێکەوە بکە.",
            bannerName: "img_halabja_bazaar",
            customImageUrl: imgKhurmal1,
            galleryUrls: [imgKhurmal1, imgKhurmal2, imgAhmadAwa]
        ),
        TouristPlace(
            id: "khurmal_minaret",
            nameKu: "مزگەوتی گەورە و منارەی مێژوویی خورماڵ",
            subtitleKu: "شوێنەوارە بەنرخەکەی خشتی سوور لە خورماڵ",
            region: .ahmadawaZalm,
            category: .mosqueCulture,
            bestSeasonKu: "هەموو وەرزەکانی ساڵ",
            distanceFromCenterKu: "١٤.٥ کم باکوور",
            latitude: 35.3005,
            longitude: 46.0342,
            isFeatured: false,
            descriptionKu: "منارە و مزگەوتی کۆنی خورماڵ بە خشتی سوور و نەخش و نیگاری دێرین دروست کراوە و یەکێکە لە گرنگترین شوێنەوارە مێژووییەکانی پارێزگای هەڵەبجە.",
            guideOverviewKu: "ئەم منارە دێرینە سەدان ساڵە وەک شایەتحاڵی شارستانیەتی خورماڵ و هەڵەبجە بە پێوە وەستاوە.",
            highlightsKu: [
                "تەلارسازیی خشتی سوور و نەخشە هندەسییە دێرینەکان.",
                "نزیکە لە بازاڕ و سەرچاوە ئاوییەکانی خورماڵ."
            ],
            visitorTipsKu: "بۆ حەزکردووانی مێژوو و فۆتۆگرافیی شوێنەواری زۆر سەرنجڕاکێشە.",
            bannerName: "img_halabja_bazaar",
            customImageUrl: imgKhurmal2,
            galleryUrls: [imgKhurmal2, imgKhurmal1, imgCity51]
        ),
        TouristPlace(
            id: "tawela_town",
            nameKu: "شارۆچکەی گەشتیاری تەوێڵە",
            subtitleKu: "شاری پێپلیکەیی و سەربانە جوانەکانی هەورامان",
            region: .hawraman,
            category: .mountainResort,
            bestSeasonKu: "بەهار، هاوین و سەرەتای پاییز",
            distanceFromCenterKu: "٢٦ کم خۆرهەڵات",
            latitude: 35.2014,
            longitude: 46.1841,
            isFeatured: true,
            descriptionKu: "تەوێڵە لە ناو دڵی چیاکانی هەوراماندا هەڵکەوتووە و بە تەلارسازییە بەردینە پێپلیکەییەکەی دەناسرێتەوە کە سەربانی هەر ماڵێک حەوشەی ماڵی سەرەوەیە.",
            guideOverviewKu: "لە تەوێڵەدا مرۆڤ سەرسام دەبێت بە داهێنانی خەڵکی هەورامان؛ خانووە بەردینەکان و دارگوێزە سەدان ساڵەکان تابلۆیەکی جیهانییان دروست کردووە.",
            highlightsKu: [
                "تەلارسازیی پێپلیکەیی بێ بەکارهێنانی چیمەنتۆ لە خانووە کۆنەکاندا.",
                "باخە بەرفراوانەکانی گوێز، توو، ترێ و هەڵوژە.",
                "بازاڕی کڵاشچێتی، شاڵی هەورامی و خواردنی ڕەسەنی وەک کلانە."
            ],
            visitorTipsKu: "کڵاشی دەستچنی تەوێڵە و گوێزی تازەی هەورامان وەک دیاری لەگەڵ خۆت بهێنەرەوە.",
            bannerName: "img_hawraman_ahmadawa",
            customImageUrl: imgTawela1,
            galleryUrls: [imgTawela1, imgTawela2, imgTawela3, imgHawraman]
        ),
        TouristPlace(
            id: "biyara_town",
            nameKu: "ناحیەی بیارە و باخەکانی",
            subtitleKu: "ئاوێتەبوونی سروشتی هەورامان، گوێز و فەرهەنگ",
            region: .hawraman,
            category: .mountainResort,
            bestSeasonKu: "بەهار، هاوین و پاییز",
            distanceFromCenterKu: "٢٢ کم باکووری خۆرهەڵات",
            latitude: 35.2306,
            longitude: 46.1208,
            isFeatured: true,
            descriptionKu: "بیارە دڵی هەورامانە لە پارێزگای هەڵەبجە؛ شارۆچکەکە بە دۆڵە سەوزەکانی، کانیاوە زۆرەکانی، دارگوێز، توو و هەنجیرەوە، وێستگەی سەرەکی گەشتیارانە.",
            guideOverviewKu: "هەر کاتێک بە ڕێگای بیارەدا سەر دەکەویت، بۆنی گوێز و گەڵای تەڕ و دەنگی ئاو پێشوازیت لێ دەکەن.",
            highlightsKu: [
                "باخە چڕەکانی گوێز و هەنجیر و توو.",
                "سەیرانگاکانی سەر ڕێگای بیارە – تەوێڵە.",
                "پیشەی دەستی کڵاش و جلوبەرگی ڕەسەنی هەورامی."
            ],
            visitorTipsKu: "ڕێگای نێوان بیارە و تەوێڵە چەندین شوێنی وەستانی تێدایە بۆ وێنەگرتن و چاخواردنەوە.",
            bannerName: "img_hawraman_ahmadawa",
            customImageUrl: imgBiyara1,
            galleryUrls: [imgBiyara1, imgBiyara2, imgTawela2]
        ),
        TouristPlace(
            id: "khanqah_biyara",
            nameKu: "خانەقای بیارە",
            subtitleKu: "مەڵبەندی دێرینی عیرفان، زانست و ئەدەبی کوردی",
            region: .hawraman,
            category: .mosqueCulture,
            bestSeasonKu: "هەموو وەرزەکانی ساڵ",
            distanceFromCenterKu: "٢٢.٥ کم باکووری خۆرهەڵات",
            latitude: 35.2288,
            longitude: 46.1230,
            isFeatured: false,
            descriptionKu: "خانەقای بیارە یەکێکە لە گرنگترین مەڵبەندە ئایینی و مەعنەوی و مێژووییەکانی کوردستان کە خزمەتێکی گەورەی بە فەرهەنگ و ئەدەبی کوردی کردووە.",
            guideOverviewKu: "سەردانیکردنی خانەقای بیارە گەشتێکە بۆ ناو ئارامی و مێژووی زانست و ئەدەبی کوردی لە هەورامان.",
            highlightsKu: [
                "تەلارسازییە ڕەسەن و حەوشە ئارامەکەی خانەقا.",
                "مێژووی پەیوەندیی لەگەڵ شاعیر و زانایانی کوردستان."
            ],
            visitorTipsKu: "ڕێز لە ئارامی و تایبەتمەندیی ئەم مەڵبەندە بگرە و جلوبەرگی گونجاو بپۆشە.",
            bannerName: "img_hawraman_ahmadawa",
            customImageUrl: imgBiyara2,
            galleryUrls: [imgBiyara2, imgBiyara1, imgHawraman]
        ),
        TouristPlace(
            id: "balkha_village",
            nameKu: "گوندی بەڵخە و سروشتی هەورامان",
            subtitleKu: "دۆڵە سەوزەکەی نێوان بیارە و تەوێڵە",
            region: .hawraman,
            category: .orchardNature,
            bestSeasonKu: "بەهار، هاوین و پاییز",
            distanceFromCenterKu: "٢٣ کم خۆرهەڵات",
            latitude: 35.2007,
            longitude: 46.1482,
            isFeatured: false,
            descriptionKu: "بەڵخە گوندێکی دڵڕفێنی هەورامانە لە نێوان بیارە و تەوێڵەدا؛ بە باخی گوێز، هەنار، هەڵوژە و کانییە ساردەکانی و هەوای پاکەوە بەناوبانگە.",
            guideOverviewKu: "وێستگەیەکی زۆر ئارامە لە نێوان بیارە و تەوێڵە بۆ بینینی ژیانی گوندنشینی هەورامان.",
            highlightsKu: [
                "کانی و جۆگەلە ئاوییەکانی ناو باخەکان.",
                "بەرهەمی گوێز، سماق و مێوژی خۆماڵی."
            ],
            visitorTipsKu: "لە کاتی چوون لە بیارەوە بەرەو تەوێڵە، بۆ پشوو و کڕینی بەرهەمی خۆماڵی لێی بوەستە.",
            bannerName: "img_hawraman_ahmadawa",
            customImageUrl: imgTawela3,
            galleryUrls: [imgTawela3, imgTawela1, imgBiyara1]
        ),
        TouristPlace(
            id: "gulp_hanay_din",
            nameKu: "گوندەکانی گوڵپ و هانەی دن",
            subtitleKu: "دۆڵە ئارام و باخە سەوزەکانی هەورامان",
            region: .hawraman,
            category: .orchardNature,
            bestSeasonKu: "بەهار و پاییز",
            distanceFromCenterKu: "١٦ کم باکووری خۆرهەڵات",
            latitude: 35.2598,
            longitude: 46.0631,
            isFeatured: false,
            descriptionKu: "گوڵپ و هانەی دن دوو گوندی ڕەسەنی هەورامانن لە نێوان خورماڵ و بیارەدا؛ لە نێو تاشەبەردە سپییەکان و باخە سەوزەکانی هەنار، گوێز و هەنجیردا هەڵکەوتوون.",
            guideOverviewKu: "بۆ ئەوانەی بەدوای بێدەنگی سروشت و دیمەنی ڕەسەنی گوندەکانی هەوراماندا دەگەڕێن، گوڵپ و هانەی دن باشترین بژاردەن.",
            highlightsKu: [
                "دیمەنی تاشەبەرد و دارستانە سروشتییەکانی هەورامان.",
                "بەرهەمی خۆماڵیی وەک ڕوبەهەنار، هەنجیر، سماق و مێوژ."
            ],
            visitorTipsKu: "ڕێگاکان پیچاوپێچن؛ بە هێواشی شۆفێری بکە و چێژ لە دیمەنی دۆڵەکان وەربگرە.",
            bannerName: "img_hawraman_ahmadawa",
            customImageUrl: imgTawela2,
            galleryUrls: [imgTawela2, imgHawraman, imgBiyara1]
        ),
        TouristPlace(
            id: "sargat_village",
            nameKu: "گوندی سەرگەت",
            subtitleKu: "گوندە فێنک و جوانەکەی داوێنی چیا",
            region: .hawraman,
            category: .orchardNature,
            bestSeasonKu: "بەهار و هاوین",
            distanceFromCenterKu: "١٩ کم باکووری خۆرهەڵات",
            latitude: 35.2685,
            longitude: 46.0910,
            isFeatured: false,
            descriptionKu: "سەرگەت گوندێکی دڵگیری داوێنی هەورامانە لە نزیک ئەحمەدئاوا و بیارە، کە بە باخی میوە و ئاوی سازگار و هەوای فێنکی شاخاوییەکەی دەناسرێتەوە.",
            guideOverviewKu: "سەرگەت نموونەی جوانی و زیندوویی گوندەکانی پارێزگای هەڵەبجەیە کە هەموو وەرزێک جێگەی سەرنجی میوانانە.",
            highlightsKu: [
                "کانی و ئاوی خاوێنی ناو دۆڵەکە.",
                "ڕوانگەی دڵگیر بەرەو شاخەکانی هەورامان."
            ],
            visitorTipsKu: "گونجاوە بۆ وەستانی کورت و گرتنی وێنەی پانۆرامای دۆڵەکە.",
            bannerName: "img_hawraman_ahmadawa",
            customImageUrl: imgHawraman,
            galleryUrls: [imgHawraman, imgTawela1, imgAhmadAwa]
        ),
        TouristPlace(
            id: "chawg_resort",
            nameKu: "سەیرانگای چاوگ",
            subtitleKu: "نزیکترین هاوینەهەوار و کانی فێنک لە ناوشاری هەڵەبجەوە",
            region: .mountainsResorts,
            category: .mountainResort,
            bestSeasonKu: "بەهار و هاوین",
            distanceFromCenterKu: "٤.٥ کم باشوور",
            latitude: 35.1425,
            longitude: 45.9950,
            isFeatured: true,
            descriptionKu: "سەیرانگای چاوگ لە بناری شاخی شنروێ هەڵکەوتووە و بە کانییە ساردەکەی و سێبەری چنارە بەرزەکان بووەتە خۆشەویستترین سەیرانگای خێزانانی هەڵەبجە.",
            guideOverviewKu: "سەیرانگای چاوگ بە چەند خولەکێک لە ناوشارەوە دوورە و یەکسەر دەتباتە ناو سێبەر و هەوای فێنکی بناری شنروێ.",
            highlightsKu: [
                "ئاوی کانیی سارد و دارچنارە دێرینەکان.",
                "شوێنی دانیشتنی خێزانی و کەپرەکان."
            ],
            visitorTipsKu: "باشترین شوێنە بۆ گەشتی ئێواران و پشووی خێزانی لەگەڵ چای سەر خەڵووز.",
            bannerName: "img_hawraman_ahmadawa",
            customImageUrl: imgCity55,
            galleryUrls: [imgCity55, imgCity51, imgAhmadAwa]
        ),
        TouristPlace(
            id: "chnarok_spring",
            nameKu: "سەیرانگای چنارۆک",
            subtitleKu: "ئاوی فێنک و سێبەری چنار لە دامێنی شنروێ",
            region: .mountainsResorts,
            category: .waterfallSpring,
            bestSeasonKu: "بەهار و هاوین",
            distanceFromCenterKu: "٥ کم باشووری خۆرهەڵات",
            latitude: 35.1468,
            longitude: 46.0048,
            isFeatured: false,
            descriptionKu: "سەیرانگای چنارۆک لە دامێنی شاخی شنروێ و تەنیشت عەبابەیلێ هەڵکەوتووە؛ شوێنێکی دڵگیرە بۆ حەوانەوەی خێزانی لە نێو سەوزایی و درەختەکاندا.",
            guideOverviewKu: "لە چنارۆک دەتوانیت بە ئاسانی لە شار بچیتە دەرەوە و لە باوەشی سروشتدا پشوو بدەیت.",
            highlightsKu: [
                "درەختی چنار و کانی و شوێنی سەیران.",
                "نزیکی لە عەبابەیلێ و چاوگەوە."
            ],
            visitorTipsKu: "لە بەهاردا زۆر سەوز و جوانە؛ گونجاوە بۆ پشووی ئێواران.",
            bannerName: "img_hawraman_ahmadawa",
            customImageUrl: imgCity1,
            galleryUrls: [imgCity1, imgCity55, imgSirwan]
        ),
        TouristPlace(
            id: "mount_shnroy",
            nameKu: "شاخی شنروێ",
            subtitleKu: "هێمای سەربەرزی هەڵەبجە و بەهەشتی شاخەوانان",
            region: .mountainsResorts,
            category: .mountainResort,
            bestSeasonKu: "بەهار و پاییز (بۆ شاخەوانی)",
            distanceFromCenterKu: "٧ کم باشووری خۆرهەڵات",
            latitude: 35.1342,
            longitude: 46.0195,
            isFeatured: true,
            descriptionKu: "شاخی شنروێ وەک پاسەوانێکی مەزن بەسەر شاری هەڵەبجەدا دەڕوانێت؛ لە بەهاردا بە گوڵ و ڕێواس دەڕازێتەوە و لە زستانیشدا بەرگی سپی بەفر دەپۆشێت.",
            guideOverviewKu: "لە هەر شوێنێکی هەڵەبجەوە ڕوو بکەیتە ئاسمان، شنروێ دەبینیت؛ سەرکەوتن بۆ لوتکەکانی وێنەیەکی لەبیرنەکراوی تەواوی شارەزوورت پێ دەبەخشێت.",
            highlightsKu: [
                "دیمەنی پانۆرامای تەواوی شاری هەڵەبجە و دەشتی شارەزوور.",
                "گژوگیای بەهاری وەک ڕێواس، کەنگر و گوڵی کێوی."
            ],
            visitorTipsKu: "بۆ شاخەوانی، لەگەڵ ڕێبەر یان گرووپی شاخەوانی سەربکەوە و ئاوی پێویست هەڵبگرە.",
            bannerName: "img_halabja_monument",
            customImageUrl: imgCity51,
            galleryUrls: [imgCity51, imgCity1, imgHawraman]
        ),
        TouristPlace(
            id: "mount_balambo",
            nameKu: "شاخی باڵامبۆ",
            subtitleKu: "لوتکەی سەرکەشی سەر ڕووباری سیروان و دەربەندیخان",
            region: .mountainsResorts,
            category: .mountainResort,
            bestSeasonKu: "بەهار و پاییز",
            distanceFromCenterKu: "٩ کم باشووری خۆرهەڵات",
            latitude: 35.1014,
            longitude: 46.0122,
            isFeatured: true,
            descriptionKu: "شاخی باڵامبۆ یەکێکە لە چیا بەناوبانگەکانی باشووری پارێزگای هەڵەبجە کە دیمەنێکی بێوێنەی بەسەر ڕووباری سیروان، نەوڕۆڵی و دەریاچەی دەربەندیخاندا هەیە.",
            guideOverviewKu: "دیمەنی تێکەڵبوونی چیا و ئاو لە باڵامبۆوە یەکێکە لە جوانترین گۆشەکانی سروشتی پارێزگای هەڵەبجە.",
            highlightsKu: [
                "ڕوانگەی سروشتی بەسەر ڕووباری سیروان و نەوڕۆڵی و دەشتی شارەزووردا.",
                "سەیران و گەشتی شاخەوانان."
            ],
            visitorTipsKu: "کاتی خۆرئاوابوون دیمەنێکی سەرسوڕهێنەری هەیە بۆ وێنەگرتن.",
            bannerName: "img_halabja_monument",
            customImageUrl: imgSirwan,
            galleryUrls: [imgSirwan, imgCity51, imgCity1]
        ),
        TouristPlace(
            id: "darashish_village",
            nameKu: "گوندەکانی دەرەشیش و کانییەکانی",
            subtitleKu: "ناوچەی سەوز و شاخاوی دەوروبەری هەڵەبجە بەرەو هەورامان",
            region: .mountainsResorts,
            category: .orchardNature,
            bestSeasonKu: "بەهار و هاوین",
            distanceFromCenterKu: "٦.٥ کم باکووری خۆرهەڵات",
            latitude: 35.2055,
            longitude: 46.0338,
            isFeatured: false,
            descriptionKu: "دەرەشیشی سەروو و خواروو دوو گوندی دڵگیری دەوروبەری شاری هەڵەبجەن لە دۆڵە سەوزەکانی دامێنی هەوراماندا کە بە باخی گوێز، هەنجیر و ئاوە ساردەکان دەناسرێنەوە.",
            guideOverviewKu: "دەرەشیش دەروازەی چوونە ناو سروشتی شاخاوی نێوان هەڵەبجە و هەورامانە؛ شوێنێکی ئارامە بۆ گەشتی سروشتدۆستان.",
            highlightsKu: [
                "کانی و باخە سەوزەکانی دەرەشیشی سەروو و خواروو.",
                "ڕێگای سروشتی بەرەو دامێنی هەورامان."
            ],
            visitorTipsKu: "لە وەرزی بەهاردا سروشتەکەی زۆر سەوز و فێنکە.",
            bannerName: "img_hawraman_ahmadawa",
            customImageUrl: imgHawraman,
            galleryUrls: [imgHawraman, imgTawela1, imgCity51]
        ),
        TouristPlace(
            id: "halabja_monument",
            nameKu: "مۆنۆمێنتی هەڵەبجە و مۆزەخانەی ئاشتی",
            subtitleKu: "ناونیشانی نەمری و هێمای ئاشتی هەڵەبجەی شەهید",
            region: .cityHeritage,
            category: .heritageMonument,
            bestSeasonKu: "هەموو وەرزەکانی ساڵ",
            distanceFromCenterKu: "٢ کم خۆرئاوای ناوشار",
            latitude: 35.1861,
            longitude: 45.9738,
            isFeatured: true,
            descriptionKu: "مۆنۆمێنتی شەهیدانی هەڵەبجە لە ساڵی ٢٠٠٣ دروست کراوە و گرنگترین شوێنی مێژوویی و کولتووریی شارە. قوبە شێوە چەترەکەی، دیواری ناوی ٥٠٠٠ شەهید و مۆزەخانەی ئاشتی هەموو میوانێکی کوردستان و جیهان ڕادەکێشێت.",
            guideOverviewKu: "هەر کەسێک ڕوو لە هەڵەبجە بکات، یەکەم وێستگەی مۆنۆمێنتی هەڵەبجەیە؛ لێرە چیرۆکی خۆڕاگری و ئاشتیی گەلێک دەبینیت.",
            highlightsKu: [
                "هۆڵی ناوی شەهیدانی ١٦ی ئاداری ١٩٨٨ و تابلۆ ئەرشیفییەکان.",
                "مۆزەخانەی کەلوپەلی مێژوویی و وێنە دۆکیومێنتارییەکان.",
                "باخچەی ئاشتی و گڵکۆی سیمبولی."
            ],
            visitorTipsKu: "سەردانی هەموو بەشەکانی مۆزەخانەی ئاشتی بکە و گوێ لە گێڕانەوە مێژووییەکانی ڕێبەرانی مۆنۆمێنت بگرە.",
            bannerName: "img_halabja_monument",
            customImageUrl: imgMonument1,
            galleryUrls: [imgMonument1, imgMonument2, imgMonument3, imgCity1]
        ),
        TouristPlace(
            id: "martyrs_cemetery",
            nameKu: "گۆڕستانی شەهیدانی هەڵەبجە",
            subtitleKu: "مەزارگەی بەکۆمەڵی قوربانیانی کیمیاباران",
            region: .cityHeritage,
            category: .heritageMonument,
            bestSeasonKu: "هەموو وەرزەکانی ساڵ",
            distanceFromCenterKu: "٢.٥ کم باشووری خۆرئاوای ناوشار",
            latitude: 35.1744,
            longitude: 45.9698,
            isFeatured: false,
            descriptionKu: "مەزارگەی بەکۆمەڵی شەهیدانی کارەساتی ١٦ی ئادار کە لە باکووری خۆرئاوای شار و نزیک مۆنۆمێنت هەڵکەوتووە و میوانانی ناوخۆیی و نێودەوڵەتی بۆ ڕێزگرتن سەردانی دەکەن.",
            guideOverviewKu: "لێرە بێدەنگییەکی پڕ لە ڕێز و وەفاداری هەیە؛ هەر گەشتیارێک بێتە هەڵەبجە لێرە فاتحایەک بۆ گیانی پاکان دەنێرێت.",
            highlightsKu: [
                "گۆڕی بەکۆمەڵی شەهیدان و باخچەی دەوروبەری.",
                "سەردانیکردنی ساڵانە لە ١٦ی ئاداردا."
            ],
            visitorTipsKu: "شوێنێکی پیرۆزە و بە هێمنی و ڕێزەوە سەردانی دەکرێت.",
            bannerName: "img_halabja_monument",
            customImageUrl: imgMonument3,
            galleryUrls: [imgMonument3, imgMonument1, imgCity1]
        ),
        TouristPlace(
            id: "omar_khawar_square",
            nameKu: "مەیدان و پەیکەری عومەری خاوەر",
            subtitleKu: "سیمبولی جیهانیی سۆزی باوکایەتی",
            region: .cityHeritage,
            category: .heritageMonument,
            bestSeasonKu: "هەموو وەرزەکانی ساڵ",
            distanceFromCenterKu: "ناوەندی شار",
            latitude: 35.1781,
            longitude: 45.9834,
            isFeatured: false,
            descriptionKu: "مەیدانی عومەری خاوەر لە دڵی شاری هەڵەبجەدایە و پەیکەرە مێژووییەکەی باوەشی مام عومەری خاوەر و کۆرپەکەی لەخۆدەگرێت کە بووەتە هێمایەکی جیهانی.",
            guideOverviewKu: "مەیدانی عومەری خاوەر خاڵی کۆبوونەوەی ناوشارە و هێمای سۆز و قوربانیدانی هەڵەبجەیە.",
            highlightsKu: [
                "پەیکەری ناوداری عومەری خاوەر.",
                "نزیکە لە بازاڕ و پارکە سەرەکییەکانی شار."
            ],
            visitorTipsKu: "زۆر نزیکە لە بازاڕی قەیسەری و دەتوانیت بە پێ پیاسە بکەیت.",
            bannerName: "img_halabja_monument",
            customImageUrl: imgMonument2,
            galleryUrls: [imgMonument2, imgCity1, imgCity51]
        ),
        TouristPlace(
            id: "old_bazaar_qaysari",
            nameKu: "بازاڕی کۆن و قەیسەری هەڵەبجە",
            subtitleKu: "گەرموگوڕی بازاڕ، جلوبەرگی کوردی و چایخانە دێرینەکان",
            region: .cityHeritage,
            category: .historicQuarter,
            bestSeasonKu: "هەموو وەرزەکانی ساڵ",
            distanceFromCenterKu: "ناوەندی شار",
            latitude: 35.1786,
            longitude: 45.9869,
            isFeatured: true,
            descriptionKu: "بازاڕە سەرەکی و مێژووییەکەی هەڵەبجە کە تێیدا دەتوانیت بەرهەمە خۆماڵییەکان وەک دۆشاوی هەنار، هەنگوینی هەورامان، گوێز، کڵاش و جلوبەرگی کوردی بکڕیت.",
            guideOverviewKu: "لە بازاڕی هەڵەبجەدا تەنها شتومەک ناکڕیت، بەڵکو گوێبیستی قسە خۆشەکان و ڕووی گەشی هەڵەبجەییەکان دەبیت!",
            highlightsKu: [
                "دووکانی بەرهەمە سروشتی و خۆماڵییەکانی هەڵەبجە و هەورامان.",
                "چایخانە مێژووییەکان و چێشتخانەکانی خواردنی کوردەواری."
            ],
            visitorTipsKu: "باشترین شوێنە بۆ کڕینی دۆشاوی هەنار و هەنگوین و دیاریی گەشتەکەت.",
            bannerName: "img_halabja_bazaar",
            customImageUrl: imgCity51,
            galleryUrls: [imgCity51, imgCity55, imgCity2]
        ),
        TouristPlace(
            id: "pasha_mosque",
            nameKu: "مزگەوتی گەورە (مزگەوتی پاشا)",
            subtitleKu: "شوێنەواری دێرینی ئایینی و زانستی ناوشار",
            region: .cityHeritage,
            category: .mosqueCulture,
            bestSeasonKu: "هەموو وەرزەکانی ساڵ",
            distanceFromCenterKu: "ناوەندی شار",
            latitude: 35.1796,
            longitude: 45.9885,
            isFeatured: false,
            descriptionKu: "مزگەوتی گەورە یەکێکە لە کۆنترین مزگەوتەکانی شاری هەڵەبجە کە چەندین زانا و شاعیری ناسراوی کورد لە حوجرەکانیدا خوێندوویانە.",
            guideOverviewKu: "مزگەوتی پاشا یادەوەریی سەدەیەک لە فێرکردنی زانست و ئەدەب و کۆبوونەوەی خەڵکی هەڵەبجەیە.",
            highlightsKu: [
                "تەلارسازییە کلاسیک و حەوشە سەرنجڕاکێشەکەی.",
                "مێژووی حوجرە و زانایانی هەڵەبجە."
            ],
            visitorTipsKu: "دەکەوێتە تەنیشت بازاڕی کۆن و دەتوانیت بە ئاسانی سەردانی بکەیت.",
            bannerName: "img_halabja_bazaar",
            customImageUrl: imgCity55,
            galleryUrls: [imgCity55, imgCity51, imgCity1]
        ),
        TouristPlace(
            id: "public_park",
            nameKu: "پارکی گشتیی هەڵەبجە و بەرزایی بامۆک",
            subtitleKu: "باخچە سەوزەکان و دیمەنی پانۆرامای سەر شار",
            region: .cityHeritage,
            category: .orchardNature,
            bestSeasonKu: "بەهار و ئێوارانی هاوین",
            distanceFromCenterKu: "ناوشار و باکووری شار",
            latitude: 35.1848,
            longitude: 45.9845,
            isFeatured: false,
            descriptionKu: "پارکی گشتیی هەڵەبجە لە ناوشار و پارکی بەرزایی بامۆک لە باکووری شار دوو شوێنی سەوز و دڵگیرن بۆ پیاسەی ئێواران و بینینی دیمەنی تەواوی شار و شاخی شنروێ.",
            guideOverviewKu: "لە بەرزایی بامۆکەوە سەیری هەموو شاری هەڵەبجە بکە لە کاتی خۆرئاوابووندا؛ دیمەنێکی بێوێنەیە!",
            highlightsKu: [
                "سەوزایی و نافورە و یاریی منداڵان.",
                "دیمەنی پانۆرامای تەواوی هەڵەبجە لە بامۆکەوە."
            ],
            visitorTipsKu: "ئێواران کاتی گونجاوە بۆ پیاسە و وێنەگرتن لە پارکی بامۆک.",
            bannerName: "img_halabja_monument",
            customImageUrl: imgCity2,
            galleryUrls: [imgCity2, imgCity1, imgMonument1]
        ),
        TouristPlace(
            id: "adila_khanum_sera",
            nameKu: "گەڕەکی سەرا و میراتی عادیلە خانم",
            subtitleKu: "کۆڵانە کۆنەکان و مێژووی خاتوونی ئازای شارەزوور",
            region: .oldQuarters,
            category: .historicQuarter,
            bestSeasonKu: "بەهار و پاییز",
            distanceFromCenterKu: "ناوەندی کۆنی شار",
            latitude: 35.1766,
            longitude: 45.9904,
            isFeatured: true,
            descriptionKu: "گەڕەکی سەرا کۆنترین ناوەندی کارگێڕی و نیشتەجێبوونی هەڵەبجەیە کە بە ناوی سەرای مێژوویی عادیلە خانم (١٨٥٩–١٩٢٤) دەناسرێتەوە.",
            guideOverviewKu: "گەڕان لە کۆڵانەکانی گەڕەکی سەرادا تۆ دەگەڕێنێتەوە بۆ سەردەمی شکۆمەندیی عادیلە خانم و شاعیرانی وەک تاهیر بەگی جاف.",
            highlightsKu: [
                "کۆڵان و خانووە کۆنەکانی ناوەندی مێژوویی.",
                "گێڕانەوەی مێژووی عادیلە خانم و ئاوەدانکردنەوەی هەڵەبجە."
            ],
            visitorTipsKu: "بە پێ پیاسە بە ناو سەرا و قەیسەری و مزگەوتی پاشادا بکە.",
            bannerName: "img_halabja_bazaar",
            customImageUrl: imgCity1,
            galleryUrls: [imgCity1, imgCity51, imgCity55]
        ),
        TouristPlace(
            id: "kani_ashqan",
            nameKu: "گەڕەکی کانی عاشقان و پیرمحەمەد",
            subtitleKu: "کانییە مێژووییەکە و بەرزاییەکانی خۆرهەڵاتی شار",
            region: .oldQuarters,
            category: .historicQuarter,
            bestSeasonKu: "بەهار و پاییز",
            distanceFromCenterKu: "١.٥ کم خۆرهەڵاتی ناوشار",
            latitude: 35.1748,
            longitude: 45.9952,
            isFeatured: false,
            descriptionKu: "کانی عاشقان و پیرمحەمەد و کانی قوڵکە گەڕەکە هەرە ڕەسەن و خۆشەویستەکانی هەڵەبجەن کە بە کانییە سەرچاوەییەکانیان و میوانداریی خەڵکەکەیان ناوبانگیان هەیە.",
            guideOverviewKu: "ئەم گەڕەکانە ڕۆحی ڕەسەنی هەڵەبجەیان تێدایە؛ کانی عاشقان وەک شیعرێکی نەمرە لە دڵی شاردا.",
            highlightsKu: [
                "کانی و سەرچاوە مێژووییەکانی گەڕەک.",
                "دیمەنی جوانی دەشتی شارەزوور لە بەرزاییەکانی پیرمحەمەدەوە."
            ],
            visitorTipsKu: "بۆ بینینی تێکەڵەی ژیانی ڕەسەنی شار و سروشتی دامێنی چیا سەردانی بکە.",
            bannerName: "img_halabja_bazaar",
            customImageUrl: imgCity2,
            galleryUrls: [imgCity2, imgCity55, imgCity1]
        ),
        TouristPlace(
            id: "pomegranate_orchards",
            nameKu: "باخەکانی هەناری هەڵەبجە",
            subtitleKu: "بەهەشتی هەناری یاقووتی و فیستیڤاڵی پاییزی هەڵەبجە",
            region: .orchardsVillages,
            category: .orchardNature,
            bestSeasonKu: "پاییز (ئۆکتۆبەر و نۆڤەمبەر)",
            distanceFromCenterKu: "٥ کم باشووری خۆرئاوا",
            latitude: 35.1540,
            longitude: 45.9555,
            isFeatured: true,
            descriptionKu: "هەناری هەڵەبجە بەناوبانگترین هەناری کوردستان و عێراقە. باخە گەورەکانی هەنار لە وەرزی پاییزدا پڕ دەبن لە هەناری سوور و گەشتیاران بۆ فیستیڤاڵی هەنار سەردانیان دەکەن.",
            guideOverviewKu: "کاتێک پاییز دێت، هەڵەبجە بە هەنارە یاقووتییەکانی هەموو کوردستان کۆدەکاتەوە؛ تامی هەناری هەڵەبجە هاوتای نییە!",
            highlightsKu: [
                "فیستیڤاڵی ساڵانەی هەنار و بەرهەمە خۆماڵییەکان لە پاییزدا.",
                "تاقیکردنەوەی ئاوی هەناری تازە، ڕوبەهەنار و سرکەی خۆماڵی."
            ],
            visitorTipsKu: "لە کۆتایی مانگی ١٠ و سەرەتای مانگی ١١ باشترین کاتە بۆ سەردانی باخەکان و فیستیڤاڵ.",
            bannerName: "img_halabja_bazaar",
            customImageUrl: imgPom1,
            galleryUrls: [imgPom1, imgPom2, imgPom3]
        ),
        TouristPlace(
            id: "anab_village",
            nameKu: "گوندی عەنەب و باخەکانی",
            subtitleKu: "گوندە دێرینەکەی کەناری هەڵەبجە و باخە سەوزەکانی",
            region: .orchardsVillages,
            category: .orchardNature,
            bestSeasonKu: "بەهار و پاییز",
            distanceFromCenterKu: "٤ کم باکووری خۆرهەڵاتی ناوشار",
            latitude: 35.2067,
            longitude: 46.0183,
            isFeatured: true,
            descriptionKu: "عەنەب یەکێکە لە گوندە هەرە بەناوبانگ و دێرینەکانی سنووری شاری هەڵەبجە کە بە باخەکانی هەنار، هەنجیر، ترێ و کەشە ئارامەکەی دەناسرێتەوە.",
            guideOverviewKu: "عەنەب بە مێژوو و باخە سەوزەکانی، وێستگەیەکی زۆر خۆشەویستە لە باکووری خۆرهەڵاتی هەڵەبجە.",
            highlightsKu: [
                "باخە سەوزەکانی هەنار و هەنجیر لە عەنەب.",
                "سروشتی هێمن و ڕێگای نزیک لە ناوشاری هەڵەبجەوە."
            ],
            visitorTipsKu: "بۆ بینینی باخەکانی عەنەب و کڕینی بەرهەمی خۆماڵی لە بەهار و پاییزدا سەردانی بکە.",
            bannerName: "img_hawraman_ahmadawa",
            customImageUrl: imgPom2,
            galleryUrls: [imgPom2, imgPom1, imgCity51]
        ),
        TouristPlace(
            id: "ababeyli_village",
            nameKu: "گوندی عەبابەیلێ",
            subtitleKu: "باخە گوێز و هەنارەکان لە دامێنی شاخی شنروێ",
            region: .orchardsVillages,
            category: .orchardNature,
            bestSeasonKu: "بەهار، هاوین و پاییز",
            distanceFromCenterKu: "٤.٥ کم باشووری خۆرهەڵات",
            latitude: 35.1592,
            longitude: 46.0175,
            isFeatured: false,
            descriptionKu: "عەبابەیلێ گوندێکی مێژوویی و سەوزە لە دامێنی شاخی شنروێ؛ بە باخەکانی گوێز، هەنجیر، هەنار و نزیکی لە سەیرانگای چنارۆکەوە ناوبانگی هەیە.",
            guideOverviewKu: "لە دامێنی شاخی شنروێدا عەبابەیلێ جوانترین تێکەڵەی گوند و باخ و شاخ پیشان دەدات.",
            highlightsKu: [
                "باخی هەنار و هەنجیر و دیمەنی شاخی شنروێ.",
                "نزیکە لە سەیرانگای چنارۆک و چاوگ."
            ],
            visitorTipsKu: "لە وەرزی میوەدا دەتوانیت سەردانی عەبابەیلێ و چنارۆک پێکەوە بکەیت.",
            bannerName: "img_hawraman_ahmadawa",
            customImageUrl: imgPom3,
            galleryUrls: [imgPom3, imgHawraman, imgPom1]
        ),
        TouristPlace(
            id: "sirwan_subdistrict",
            nameKu: "قەزای سیروان و دەشتی شارەزوور",
            subtitleKu: "سەبەتەی کشتوکاڵ و دیمەنی زێڕینی دەشتی شارەزوور",
            region: .sirwanPlain,
            category: .orchardNature,
            bestSeasonKu: "بەهار (تەواوی دەشت سەوز دەبێت)",
            distanceFromCenterKu: "٨ کم باکووری خۆرئاوا",
            latitude: 35.2516,
            longitude: 45.9396,
            isFeatured: true,
            descriptionKu: "قەزای سیروان لە باکووری خۆرئاوای هەڵەبجە و دڵی دەشتی بەپیتی شارەزووردا هەڵکەوتووە و بە کێڵگە سەوزەکانی بەهار و گوڵەبەڕۆژەی هاوین و باخەکانی دەناسرێتەوە.",
            guideOverviewKu: "لە بەهاردا دەشتی سیروان و شارەزوور وەک فەرشێکی سەوز و گوڵاڵەسوورە دێتە بەرچاو.",
            highlightsKu: [
                "کێڵگەی بەرفراوانی گوڵەبەڕۆژە، گەنم و سەوزایی بەهار.",
                "ئاڕاستەی ڕاستەوخۆ بەرەو ڕووباری سیروان و شارەزوور."
            ],
            visitorTipsKu: "لە مانگی نیسان و ئایاردا دیمەنی گوڵزارەکانی دەشتەکە زۆر ناوازەیە.",
            bannerName: "img_halabja_monument",
            customImageUrl: imgSirwan,
            galleryUrls: [imgSirwan, imgCity1, imgPom1]
        ),
        TouristPlace(
            id: "sirwan_river",
            nameKu: "ڕووباری سیروان و یەکگرتنی زەڵم",
            subtitleKu: "گەشتیاری سەر ڕووبار و دیمەنی ئاو و دەشت",
            region: .sirwanPlain,
            category: .waterfallSpring,
            bestSeasonKu: "بەهار و پاییز",
            distanceFromCenterKu: "١٤ کم باشووری خۆرئاوا",
            latitude: 35.1460,
            longitude: 45.8490,
            isFeatured: true,
            descriptionKu: "ڕووباری گەورەی سیروان بە سنووری خۆرئاوای پارێزگای هەڵەبجەدا تێدەپەڕێت و لە نزیک باڵامبۆ و دەریاچەی دەربەندیخان لەگەڵ چەمی زەڵمدا تێکەڵ دەبێت.",
            guideOverviewKu: "بڕوانە هێز و جوانی ڕووباری سیروان؛ بە تەنیشت دەشتە زێڕینەکەی هەڵەبجەدا دەڕوات و ژیان دەبەخشێتە ناوچەکە.",
            highlightsKu: [
                "خاڵی بەیەکگەیشتنی ئاوی زەڵم و سیروان.",
                "دیمەنی فراوانی دەشتی شارەزوور و شاخی باڵامبۆ."
            ],
            visitorTipsKu: "بۆ سەلامەتی، لە کاتی وەرزی لافاو و زۆربوونی ئاوی بەهاردا لە کەنارە مەترسیدارەکان دووربکەوەرەوە.",
            bannerName: "img_hawraman_ahmadawa",
            customImageUrl: imgSirwan,
            galleryUrls: [imgSirwan, imgCity55, imgCity1]
        ),
        TouristPlace(
            id: "nawroli_village",
            nameKu: "ناوچە و گوندی نەوڕۆڵی",
            subtitleKu: "دۆڵە سەوزەکەی نێوان هەڵەبجە و ڕووباری سیروان",
            region: .sirwanPlain,
            category: .orchardNature,
            bestSeasonKu: "بەهار، هاوین و پاییز",
            distanceFromCenterKu: "٧ کم باشووری خۆرئاوا",
            latitude: 35.1476,
            longitude: 45.9229,
            isFeatured: true,
            descriptionKu: "نەوڕۆڵی ناوچە و گوندێکی گەشتیاری و سروشتی بەناوبانگی دەوروبەری شاری هەڵەبجەیە کە بەرەو باڵامبۆ و ڕووباری سیروان درێژ دەبێتەوە و بە باخ و سەوزایی و کەشە ئارامەکەی دەناسرێتەوە.",
            guideOverviewKu: "نەوڕۆڵی وێستگەیەکی خۆشەویستی خەڵکی هەڵەبجەیە بۆ سەیران و بینینی تێکەڵبوونی دەشت و باخ بەرەو سیروان و باڵامبۆ.",
            highlightsKu: [
                "باخە سەوزەکان و سەیرانگای کەناری ڕێگای سیروان.",
                "دیمەنی شاخی باڵامبۆ لە نەوڕۆڵییەوە."
            ],
            visitorTipsKu: "بۆ گەشتی ئێواران و پیاسەی ناو سروشتی دەوروبەری هەڵەبجە زۆر گونجاوە.",
            bannerName: "img_hawraman_ahmadawa",
            customImageUrl: imgSirwan,
            galleryUrls: [imgSirwan, imgPom1, imgCity51]
        ),
        TouristPlace(
            id: "sazan_village",
            nameKu: "گوندی سازان و دۆڵی سیروان",
            subtitleKu: "گوندە سەرنجڕاکێشەکەی کەنار ڕووباری سیروان لە بناری باڵامبۆ",
            region: .sirwanPlain,
            category: .orchardNature,
            bestSeasonKu: "بەهار و پاییز",
            distanceFromCenterKu: "١٢ کم باشووری خۆرهەڵات",
            latitude: 35.0946,
            longitude: 46.0599,
            isFeatured: false,
            descriptionKu: "گوندی سازان لە بناری شاخی باڵامبۆ و لە نزیک ڕێڕەوی ڕووباری سیرواندا هەڵکەوتووە؛ بە باخە گوێز و هەنار و دیمەنە شاخاوییە دڵڕفێنەکانی دەناسرێتەوە.",
            guideOverviewKu: "سازان گوندێکی ڕەسەن و دڵگیرە لە سنووری باشووری هەڵەبجە؛ سروشتێکی بێگەردی کوردستانی هەیە.",
            highlightsKu: [
                "کەنارەکانی سیروان و دیمەنی شاخی باڵامبۆ.",
                "باخە سروشتییەکانی گوند و هەوای خاوێن."
            ],
            visitorTipsKu: "ڕێگاکە شاخاوییە و دیمەنی زۆر جوانی هەیە؛ بۆ گەشتیارانی سروشت بژاردەیەکی نایابە.",
            bannerName: "img_hawraman_ahmadawa",
            customImageUrl: imgCity55,
            galleryUrls: [imgCity55, imgSirwan, imgHawraman]
        ),
        TouristPlace(
            id: "zamaqi_tapakura",
            nameKu: "گوندەکانی زەمەقی و تەپەکوڕە",
            subtitleKu: "سروشت و باخە سەوزەکانی باکووری هەڵەبجە بەرەو خورماڵ",
            region: .orchardsVillages,
            category: .orchardNature,
            bestSeasonKu: "بەهار و پاییز",
            distanceFromCenterKu: "٥.٥ کم باکوور",
            latitude: 35.2238,
            longitude: 45.9786,
            isFeatured: false,
            descriptionKu: "زەمەقی و تەپەکوڕە دوو گوندی دیاری دەوروبەری باکووری شاری هەڵەبجەن لەسەر ڕێگای خورماڵ و سیروان، کە بە دەشتی سەوز و باخەکانی میوە و مێژووی ناوچەکە ناوبانگیان هەیە.",
            guideOverviewKu: "لە نێوان هەڵەبجە، سیروان و خورماڵدا زەمەقی و تەپەکوڕە دیمەنی دەشتی شارەزوور و گوندنشینیی هەڵەبجە پیشان دەدەن.",
            highlightsKu: [
                "دیمەنی کراوەی دەشتی شارەزوور و چیای هەورامان.",
                "باخە میوەکان و نزیکییان لە ناوەندی هەڵەبجەوە."
            ],
            visitorTipsKu: "لە ڕێگای چوون بۆ خورماڵ و زەڵم بە تەنیشتیاندا تێدەپەڕیت.",
            bannerName: "img_halabja_bazaar",
            customImageUrl: imgPom2,
            galleryUrls: [imgPom2, imgCity1, imgCity51]
        )
    ]

    private static let legacyCoordinates: [String: (Double, Double)] = [
        "ahmad_awa_waterfall": (35.3086, 46.0667),
        "zalm_spring": (35.3033, 46.0211),
        "khurmal_town": (35.2994, 45.9986),
        "khurmal_minaret": (35.3012, 46.0045),
        "tawela_town": (35.2067, 46.1856),
        "biyara_town": (35.2264, 46.1181),
        "gulp_hanay_din": (35.2110, 46.0820),
        "sargat_village": (35.2572, 46.0778),
        "chawg_resort": (35.1492, 45.9958),
        "mount_shnroy": (35.1255, 46.0125),
        "halabja_monument": (35.1825, 45.9694),
        "martyrs_cemetery": (35.1770, 45.9735),
        "mount_balambo": (35.0980, 45.8850),
        "sirwan_subdistrict": (35.1630, 45.8615),
        "sirwan_river": (35.1185, 45.8450)
    ]

    static func enrichWithBundledGallery(_ place: TouristPlace) -> TouristPlace {
        var copy = place
        let defaultMatch = allPlaces.first(where: { $0.id == place.id })
        let customUrl = place.customImageUrl?.trimmingCharacters(in: .whitespacesAndNewlines)
        let validCustomUrl = (customUrl?.hasPrefix("https://") == true) ? customUrl : nil
        var merged: [String] = []
        if let validCustomUrl { merged.append(validCustomUrl) }
        for url in (defaultMatch?.galleryUrls ?? []) where !merged.contains(url) {
            merged.append(url)
        }
        if merged.isEmpty, let fallback = defaultMatch?.customImageUrl {
            merged.append(fallback)
        }
        if let legacy = legacyCoordinates[place.id],
           let defaultMatch,
           abs(place.latitude - legacy.0) < 0.0005,
           abs(place.longitude - legacy.1) < 0.0005 {
            copy.latitude = defaultMatch.latitude
            copy.longitude = defaultMatch.longitude
        }
        copy.customImageUrl = validCustomUrl ?? defaultMatch?.customImageUrl
        copy.galleryUrls = merged
        return copy
    }
}

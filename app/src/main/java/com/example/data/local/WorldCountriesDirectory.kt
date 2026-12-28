package com.example.data.local

import com.example.domain.model.CityOption

data class CountryEntry(
    val code: String,
    val nameArabic: String,
    val regions: List<CityOption>
)

/**
 * دليل شامل لكل دول العالم باللغة العربية مع الإحداثيات والمناطق الزمنية الحقيقية،
 * ومعه جميع محافظات مصر الـ٢٧ كاملة بالأسماء الدقيقة.
 */
object WorldCountriesDirectory {

    val egyptGovernorates: List<CityOption> = listOf(
        CityOption("القاهرة", "مصر", "EG", 30.0444, 31.2357, "Africa/Cairo"),
        CityOption("الجيزة", "مصر", "EG", 30.0131, 31.2089, "Africa/Cairo"),
        CityOption("الإسكندرية", "مصر", "EG", 31.2001, 29.9187, "Africa/Cairo"),
        CityOption("القليوبية", "مصر", "EG", 30.4660, 31.1848, "Africa/Cairo"),
        CityOption("الدقهلية", "مصر", "EG", 31.0409, 31.3785, "Africa/Cairo"),
        CityOption("الشرقية", "مصر", "EG", 30.5877, 31.5020, "Africa/Cairo"),
        CityOption("الغربية", "مصر", "EG", 30.7865, 31.0004, "Africa/Cairo"),
        CityOption("المنوفية", "مصر", "EG", 30.5526, 31.0090, "Africa/Cairo"),
        CityOption("البحيرة", "مصر", "EG", 31.0341, 30.4682, "Africa/Cairo"),
        CityOption("كفر الشيخ", "مصر", "EG", 31.1107, 30.9388, "Africa/Cairo"),
        CityOption("دمياط", "مصر", "EG", 31.4175, 31.8144, "Africa/Cairo"),
        CityOption("بورسعيد", "مصر", "EG", 31.2653, 32.3019, "Africa/Cairo"),
        CityOption("الإسماعيلية", "مصر", "EG", 30.5965, 32.2715, "Africa/Cairo"),
        CityOption("السويس", "مصر", "EG", 29.9668, 32.5498, "Africa/Cairo"),
        CityOption("شمال سيناء", "مصر", "EG", 31.1321, 33.8033, "Africa/Cairo"),
        CityOption("جنوب سيناء", "مصر", "EG", 28.2417, 33.6222, "Africa/Cairo"),
        CityOption("البحر الأحمر", "مصر", "EG", 27.2579, 33.8116, "Africa/Cairo"),
        CityOption("مطروح", "مصر", "EG", 31.3543, 27.2373, "Africa/Cairo"),
        CityOption("الوادي الجديد", "مصر", "EG", 25.4390, 30.5586, "Africa/Cairo"),
        CityOption("الفيوم", "مصر", "EG", 29.3084, 30.8428, "Africa/Cairo"),
        CityOption("بني سويف", "مصر", "EG", 29.0661, 31.0994, "Africa/Cairo"),
        CityOption("المنيا", "مصر", "EG", 28.0871, 30.7618, "Africa/Cairo"),
        CityOption("أسيوط", "مصر", "EG", 27.1809, 31.1837, "Africa/Cairo"),
        CityOption("سوهاج", "مصر", "EG", 26.5569, 31.6948, "Africa/Cairo"),
        CityOption("قنا", "مصر", "EG", 26.1551, 32.7160, "Africa/Cairo"),
        CityOption("الأقصر", "مصر", "EG", 25.6872, 32.6396, "Africa/Cairo"),
        CityOption("أسوان", "مصر", "EG", 24.0889, 32.8998, "Africa/Cairo")
    )

    val countries: List<CountryEntry> = listOf(
        CountryEntry("EG", "مصر", egyptGovernorates),
        CountryEntry("SA", "المملكة العربية السعودية", listOf(
            CityOption("مكة المكرمة", "المملكة العربية السعودية", "SA", 21.4225, 39.8262, "Asia/Riyadh"),
            CityOption("المدينة المنورة", "المملكة العربية السعودية", "SA", 24.4672, 39.6111, "Asia/Riyadh"),
            CityOption("الرياض", "المملكة العربية السعودية", "SA", 24.7136, 46.6753, "Asia/Riyadh"),
            CityOption("جدة", "المملكة العربية السعودية", "SA", 21.4858, 39.1925, "Asia/Riyadh"),
            CityOption("الدمام", "المملكة العربية السعودية", "SA", 26.4207, 50.0888, "Asia/Riyadh"),
            CityOption("القصيم", "المملكة العربية السعودية", "SA", 26.3592, 43.9818, "Asia/Riyadh"),
            CityOption("عسير (أبها)", "المملكة العربية السعودية", "SA", 18.2164, 42.5053, "Asia/Riyadh"),
            CityOption("تبوك", "المملكة العربية السعودية", "SA", 28.3835, 36.5662, "Asia/Riyadh"),
            CityOption("حائل", "المملكة العربية السعودية", "SA", 27.5114, 41.7208, "Asia/Riyadh"),
            CityOption("جازان", "المملكة العربية السعودية", "SA", 16.8894, 42.5706, "Asia/Riyadh"),
            CityOption("نجران", "المملكة العربية السعودية", "SA", 17.5656, 44.2289, "Asia/Riyadh"),
            CityOption("الباحة", "المملكة العربية السعودية", "SA", 20.0129, 41.4677, "Asia/Riyadh"),
            CityOption("الجوف", "المملكة العربية السعودية", "SA", 29.9697, 40.2064, "Asia/Riyadh"),
            CityOption("الحدود الشمالية", "المملكة العربية السعودية", "SA", 30.9843, 41.1183, "Asia/Riyadh")
        )),
        CountryEntry("AE", "الإمارات العربية المتحدة", listOf(
            CityOption("أبو ظبي", "الإمارات العربية المتحدة", "AE", 24.4539, 54.3773, "Asia/Dubai"),
            CityOption("دبي", "الإمارات العربية المتحدة", "AE", 25.2048, 55.2708, "Asia/Dubai"),
            CityOption("الشارقة", "الإمارات العربية المتحدة", "AE", 25.3463, 55.4209, "Asia/Dubai"),
            CityOption("عجمان", "الإمارات العربية المتحدة", "AE", 25.4052, 55.5136, "Asia/Dubai"),
            CityOption("رأس الخيمة", "الإمارات العربية المتحدة", "AE", 25.7895, 55.9432, "Asia/Dubai"),
            CityOption("الفجيرة", "الإمارات العربية المتحدة", "AE", 25.1288, 56.3265, "Asia/Dubai"),
            CityOption("أم القيوين", "الإمارات العربية المتحدة", "AE", 25.5647, 55.5552, "Asia/Dubai")
        )),
        CountryEntry("QA", "قطر", listOf(
            CityOption("الدوحة", "قطر", "QA", 25.2854, 51.5310, "Asia/Qatar"),
            CityOption("الريان", "قطر", "QA", 25.2919, 51.4244, "Asia/Qatar"),
            CityOption("الوكرة", "قطر", "QA", 25.1715, 51.6034, "Asia/Qatar"),
            CityOption("الخور", "قطر", "QA", 25.6804, 51.4969, "Asia/Qatar")
        )),
        CountryEntry("KW", "الكويت", listOf(
            CityOption("العاصمة (الكويت)", "الكويت", "KW", 29.3759, 47.9774, "Asia/Kuwait"),
            CityOption("حولي", "الكويت", "KW", 29.3328, 48.0286, "Asia/Kuwait"),
            CityOption("الفروانية", "الكويت", "KW", 29.2775, 47.9586, "Asia/Kuwait"),
            CityOption("الأحمدي", "الكويت", "KW", 29.0769, 48.0839, "Asia/Kuwait"),
            CityOption("الجهراء", "الكويت", "KW", 29.3375, 47.6581, "Asia/Kuwait"),
            CityOption("مبارك الكبير", "الكويت", "KW", 29.2054, 48.0825, "Asia/Kuwait")
        )),
        CountryEntry("BH", "البحرين", listOf(
            CityOption("المنامة", "البحرين", "BH", 26.2285, 50.5860, "Asia/Bahrain"),
            CityOption("المحرق", "البحرين", "BH", 26.2572, 50.6119, "Asia/Bahrain"),
            CityOption("الرفاع", "البحرين", "BH", 26.1300, 50.5550, "Asia/Bahrain")
        )),
        CountryEntry("OM", "عُمان", listOf(
            CityOption("مسقط", "عُمان", "OM", 23.5880, 58.3829, "Asia/Muscat"),
            CityOption("صلالة", "عُمان", "OM", 17.0151, 54.0924, "Asia/Muscat"),
            CityOption("صحار", "عُمان", "OM", 24.3461, 56.7075, "Asia/Muscat"),
            CityOption("نزوى", "عُمان", "OM", 22.9333, 57.5333, "Asia/Muscat")
        )),
        CountryEntry("JO", "الأردن", listOf(
            CityOption("عمّان", "الأردن", "JO", 31.9454, 35.9284, "Asia/Amman"),
            CityOption("إربد", "الأردن", "JO", 32.5556, 35.8500, "Asia/Amman"),
            CityOption("الزرقاء", "الأردن", "JO", 32.0728, 36.0880, "Asia/Amman"),
            CityOption("العقبة", "الأردن", "JO", 29.5320, 35.0063, "Asia/Amman")
        )),
        CountryEntry("PS", "فلسطين", listOf(
            CityOption("القدس", "فلسطين", "PS", 31.7683, 35.2137, "Asia/Jerusalem"),
            CityOption("غزة", "فلسطين", "PS", 31.5017, 34.4668, "Asia/Gaza"),
            CityOption("رام الله", "فلسطين", "PS", 31.9038, 35.2034, "Asia/Hebron"),
            CityOption("نابلس", "فلسطين", "PS", 32.2211, 35.2544, "Asia/Hebron"),
            CityOption("الخليل", "فلسطين", "PS", 31.5326, 35.0998, "Asia/Hebron")
        )),
        CountryEntry("SY", "سوريا", listOf(
            CityOption("دمشق", "سوريا", "SY", 33.5138, 36.2765, "Asia/Damascus"),
            CityOption("حلب", "سوريا", "SY", 36.2021, 37.1343, "Asia/Damascus"),
            CityOption("حمص", "سوريا", "SY", 34.7324, 36.7137, "Asia/Damascus"),
            CityOption("اللاذقية", "سوريا", "SY", 35.5317, 35.7918, "Asia/Damascus")
        )),
        CountryEntry("LB", "لبنان", listOf(
            CityOption("بيروت", "لبنان", "LB", 33.8938, 35.5018, "Asia/Beirut"),
            CityOption("طرابلس", "لبنان", "LB", 34.4367, 35.8497, "Asia/Beirut"),
            CityOption("صيدا", "لبنان", "LB", 33.5571, 35.3729, "Asia/Beirut")
        )),
        CountryEntry("IQ", "العراق", listOf(
            CityOption("بغداد", "العراق", "IQ", 33.3152, 44.3661, "Asia/Baghdad"),
            CityOption("البصرة", "العراق", "IQ", 30.5085, 47.7804, "Asia/Baghdad"),
            CityOption("الموصل", "العراق", "IQ", 36.3350, 43.1189, "Asia/Baghdad"),
            CityOption("أربيل", "العراق", "IQ", 36.1911, 44.0091, "Asia/Baghdad"),
            CityOption("النجف", "العراق", "IQ", 32.0000, 44.3360, "Asia/Baghdad")
        )),
        CountryEntry("YE", "اليمن", listOf(
            CityOption("صنعاء", "اليمن", "YE", 15.3694, 44.1910, "Asia/Aden"),
            CityOption("عدن", "اليمن", "YE", 12.7855, 45.0187, "Asia/Aden"),
            CityOption("تعز", "اليمن", "YE", 13.5795, 44.0209, "Asia/Aden"),
            CityOption("المكلا", "اليمن", "YE", 14.5425, 49.1242, "Asia/Aden")
        )),
        CountryEntry("SD", "السودان", listOf(
            CityOption("الخرطوم", "السودان", "SD", 15.5007, 32.5599, "Africa/Khartoum"),
            CityOption("أم درمان", "السودان", "SD", 15.6445, 32.4777, "Africa/Khartoum"),
            CityOption("بورتسودان", "السودان", "SD", 19.6158, 37.2164, "Africa/Khartoum")
        )),
        CountryEntry("LY", "ليبيا", listOf(
            CityOption("طرابلس", "ليبيا", "LY", 32.8872, 13.1913, "Africa/Tripoli"),
            CityOption("بنغازي", "ليبيا", "LY", 32.1167, 20.0667, "Africa/Tripoli"),
            CityOption("مصراتة", "ليبيا", "LY", 32.3754, 15.0925, "Africa/Tripoli")
        )),
        CountryEntry("TN", "تونس", listOf(
            CityOption("تونس", "تونس", "TN", 36.8065, 10.1815, "Africa/Tunis"),
            CityOption("صفاقس", "تونس", "TN", 34.7406, 10.7603, "Africa/Tunis"),
            CityOption("سوسة", "تونس", "TN", 35.8256, 10.6369, "Africa/Tunis")
        )),
        CountryEntry("DZ", "الجزائر", listOf(
            CityOption("الجزائر", "الجزائر", "DZ", 36.7538, 3.0588, "Africa/Algiers"),
            CityOption("وهران", "الجزائر", "DZ", 35.6969, -0.6331, "Africa/Algiers"),
            CityOption("قسنطينة", "الجزائر", "DZ", 36.3650, 6.6147, "Africa/Algiers")
        )),
        CountryEntry("MA", "المغرب", listOf(
            CityOption("الرباط", "المغرب", "MA", 34.0209, -6.8416, "Africa/Casablanca"),
            CityOption("الدار البيضاء", "المغرب", "MA", 33.5731, -7.5898, "Africa/Casablanca"),
            CityOption("فاس", "المغرب", "MA", 34.0181, -5.0078, "Africa/Casablanca"),
            CityOption("مراكش", "المغرب", "MA", 31.6295, -7.9811, "Africa/Casablanca"),
            CityOption("طنجة", "المغرب", "MA", 35.7595, -5.8340, "Africa/Casablanca")
        )),
        CountryEntry("MR", "موريتانيا", listOf(CityOption("نواكشوط", "موريتانيا", "MR", 18.0735, -15.9582, "Africa/Nouakchott"))),
        CountryEntry("SO", "الصومال", listOf(CityOption("مقديشو", "الصومال", "SO", 2.0469, 45.3182, "Africa/Mogadishu"))),
        CountryEntry("DJ", "جيبوتي", listOf(CityOption("جيبوتي", "جيبوتي", "DJ", 11.8251, 42.5903, "Africa/Djibouti"))),
        CountryEntry("KM", "جزر القمر", listOf(CityOption("موروني", "جزر القمر", "KM", -11.7172, 43.2473, "Indian/Comoro"))),
        CountryEntry("TR", "تركيا", listOf(
            CityOption("إسطنبول", "تركيا", "TR", 41.0082, 28.9784, "Europe/Istanbul"),
            CityOption("أنقرة", "تركيا", "TR", 39.9334, 32.8597, "Europe/Istanbul"),
            CityOption("إزمير", "تركيا", "TR", 38.4237, 27.1428, "Europe/Istanbul"),
            CityOption("بورصة", "تركيا", "TR", 40.1885, 29.0610, "Europe/Istanbul")
        )),
        // Asia
        simple("AF", "أفغانستان", "كابل", 34.5553, 69.2075, "Asia/Kabul"),
        simple("AM", "أرمينيا", "يريفان", 40.1792, 44.4991, "Asia/Yerevan"),
        simple("AZ", "أذربيجان", "باكو", 40.4093, 49.8671, "Asia/Baku"),
        simple("BD", "بنغلاديش", "دكا", 23.8103, 90.4125, "Asia/Dhaka"),
        simple("BT", "بوتان", "تيمفو", 27.4728, 89.6390, "Asia/Thimphu"),
        simple("BN", "بروناي", "بندر سري بكاوان", 4.9031, 114.9398, "Asia/Brunei"),
        simple("KH", "كمبوديا", "بنوم بنه", 11.5564, 104.9282, "Asia/Phnom_Penh"),
        CountryEntry("CN", "الصين", listOf(
            CityOption("بكين", "الصين", "CN", 39.9042, 116.4074, "Asia/Shanghai"),
            CityOption("شنغهاي", "الصين", "CN", 31.2304, 121.4737, "Asia/Shanghai"),
            CityOption("غوانزو", "الصين", "CN", 23.1291, 113.2644, "Asia/Shanghai")
        )),
        simple("GE", "جورجيا", "تبليسي", 41.7151, 44.8271, "Asia/Tbilisi"),
        CountryEntry("IN", "الهند", listOf(
            CityOption("نيودلهي", "الهند", "IN", 28.6139, 77.2090, "Asia/Kolkata"),
            CityOption("مومباي", "الهند", "IN", 19.0760, 72.8777, "Asia/Kolkata"),
            CityOption("حيدر آباد", "الهند", "IN", 17.3850, 78.4867, "Asia/Kolkata"),
            CityOption("بنغالور", "الهند", "IN", 12.9716, 77.5946, "Asia/Kolkata")
        )),
        CountryEntry("ID", "إندونيسيا", listOf(
            CityOption("جاكرتا", "إندونيسيا", "ID", -6.2088, 106.8456, "Asia/Jakarta"),
            CityOption("سورابايا", "إندونيسيا", "ID", -7.2575, 112.7521, "Asia/Jakarta"),
            CityOption("باندونغ", "إندونيسيا", "ID", -6.9175, 107.6191, "Asia/Jakarta")
        )),
        simple("IR", "إيران", "طهران", 35.6892, 51.3890, "Asia/Tehran"),
        simple("JP", "اليابان", "طوكيو", 35.6762, 139.6503, "Asia/Tokyo"),
        simple("KZ", "كازاخستان", "أستانا", 51.1605, 71.4704, "Asia/Almaty"),
        simple("KG", "قرغيزستان", "بشكيك", 42.8746, 74.5698, "Asia/Bishkek"),
        simple("LA", "لاوس", "فيينتيان", 17.9757, 102.6331, "Asia/Vientiane"),
        CountryEntry("MY", "ماليزيا", listOf(
            CityOption("كوالالمبور", "ماليزيا", "MY", 3.1390, 101.6869, "Asia/Kuala_Lumpur"),
            CityOption("بينانغ", "ماليزيا", "MY", 5.4164, 100.3327, "Asia/Kuala_Lumpur")
        )),
        simple("MV", "المالديف", "ماليه", 4.1755, 73.5093, "Indian/Maldives"),
        simple("MN", "منغوليا", "أولان باتور", 47.8864, 106.9057, "Asia/Ulaanbaatar"),
        simple("MM", "ميانمار", "يانغون", 16.8409, 96.1735, "Asia/Yangon"),
        simple("NP", "نيبال", "كاتماندو", 27.7172, 85.3240, "Asia/Kathmandu"),
        simple("KP", "كوريا الشمالية", "بيونغ يانغ", 39.0392, 125.7625, "Asia/Pyongyang"),
        simple("KR", "كوريا الجنوبية", "سيول", 37.5665, 126.9780, "Asia/Seoul"),
        CountryEntry("PK", "باكستان", listOf(
            CityOption("كراتشي", "باكستان", "PK", 24.8607, 67.0011, "Asia/Karachi"),
            CityOption("لاهور", "باكستان", "PK", 31.5204, 74.3587, "Asia/Karachi"),
            CityOption("إسلام آباد", "باكستان", "PK", 33.6844, 73.0479, "Asia/Karachi")
        )),
        simple("PH", "الفلبين", "مانيلا", 14.5995, 120.9842, "Asia/Manila"),
        simple("SG", "سنغافورة", "سنغافورة", 1.3521, 103.8198, "Asia/Singapore"),
        simple("LK", "سريلانكا", "كولومبو", 6.9271, 79.8612, "Asia/Colombo"),
        simple("TW", "تايوان", "تايبيه", 25.0330, 121.5654, "Asia/Taipei"),
        simple("TJ", "طاجيكستان", "دوشنبه", 38.5598, 68.7870, "Asia/Dushanbe"),
        simple("TH", "تايلاند", "بانكوك", 13.7563, 100.5018, "Asia/Bangkok"),
        simple("TL", "تيمور الشرقية", "ديلي", -8.5569, 125.5603, "Asia/Dili"),
        simple("TM", "تركمانستان", "عشق آباد", 37.9601, 58.3261, "Asia/Ashgabat"),
        simple("UZ", "أوزبكستان", "طشقند", 41.2995, 69.2401, "Asia/Tashkent"),
        simple("VN", "فيتنام", "هانوي", 21.0285, 105.8542, "Asia/Ho_Chi_Minh"),
        simple("CY", "قبرص", "نيقوسيا", 35.1856, 33.3823, "Asia/Nicosia"),
        // Europe
        simple("AL", "ألبانيا", "تيرانا", 41.3275, 19.8187, "Europe/Tirane"),
        simple("AD", "أندورا", "أندورا لا فيلا", 42.5063, 1.5218, "Europe/Andorra"),
        simple("AT", "النمسا", "فيينا", 48.2082, 16.3738, "Europe/Vienna"),
        simple("BY", "بيلاروسيا", "مينسك", 53.9006, 27.5590, "Europe/Minsk"),
        simple("BE", "بلجيكا", "بروكسل", 50.8503, 4.3517, "Europe/Brussels"),
        simple("BA", "البوسنة والهرسك", "سراييفو", 43.8563, 18.4131, "Europe/Sarajevo"),
        simple("BG", "بلغاريا", "صوفيا", 42.6977, 23.3219, "Europe/Sofia"),
        simple("HR", "كرواتيا", "زغرب", 45.8150, 15.9819, "Europe/Zagreb"),
        simple("CZ", "التشيك", "براغ", 50.0755, 14.4378, "Europe/Prague"),
        simple("DK", "الدنمارك", "كوبنهاغن", 55.6761, 12.5683, "Europe/Copenhagen"),
        simple("EE", "إستونيا", "تالين", 59.4370, 24.7536, "Europe/Tallinn"),
        simple("FI", "فنلندا", "هلسنكي", 60.1699, 24.9384, "Europe/Helsinki"),
        CountryEntry("FR", "فرنسا", listOf(
            CityOption("باريس", "فرنسا", "FR", 48.8566, 2.3522, "Europe/Paris"),
            CityOption("مرسيليا", "فرنسا", "FR", 43.2965, 5.3698, "Europe/Paris"),
            CityOption("ليون", "فرنسا", "FR", 45.7640, 4.8357, "Europe/Paris")
        )),
        CountryEntry("DE", "ألمانيا", listOf(
            CityOption("برلين", "ألمانيا", "DE", 52.5200, 13.4050, "Europe/Berlin"),
            CityOption("فرانكفورت", "ألمانيا", "DE", 50.1109, 8.6821, "Europe/Berlin"),
            CityOption("ميونخ", "ألمانيا", "DE", 48.1351, 11.5820, "Europe/Berlin"),
            CityOption("هامبورغ", "ألمانيا", "DE", 53.5511, 9.9937, "Europe/Berlin")
        )),
        simple("GR", "اليونان", "أثينا", 37.9838, 23.7275, "Europe/Athens"),
        simple("HU", "المجر", "بودابست", 47.4979, 19.0402, "Europe/Budapest"),
        simple("IS", "آيسلندا", "ريكيافيك", 64.1466, -21.9426, "Atlantic/Reykjavik"),
        simple("IE", "أيرلندا", "دبلن", 53.3498, -6.2603, "Europe/Dublin"),
        CountryEntry("IT", "إيطاليا", listOf(
            CityOption("روما", "إيطاليا", "IT", 41.9028, 12.4964, "Europe/Rome"),
            CityOption("ميلانو", "إيطاليا", "IT", 45.4642, 9.1900, "Europe/Rome")
        )),
        simple("XK", "كوسوفو", "بريشتينا", 42.6629, 21.1655, "Europe/Belgrade"),
        simple("LV", "لاتفيا", "ريغا", 56.9496, 24.1052, "Europe/Riga"),
        simple("LI", "ليختنشتاين", "فادوز", 47.1410, 9.5209, "Europe/Vaduz"),
        simple("LT", "ليتوانيا", "فيلنيوس", 54.6872, 25.2797, "Europe/Vilnius"),
        simple("LU", "لوكسمبورغ", "لوكسمبورغ", 49.6116, 6.1319, "Europe/Luxembourg"),
        simple("MT", "مالطا", "فاليتا", 35.8989, 14.5146, "Europe/Malta"),
        simple("MD", "مولدوفا", "كيشيناو", 47.0105, 28.8638, "Europe/Chisinau"),
        simple("MC", "موناكو", "موناكو", 43.7384, 7.4246, "Europe/Monaco"),
        simple("ME", "الجبل الأسود", "بودغوريتسا", 42.4304, 19.2594, "Europe/Podgorica"),
        simple("NL", "هولندا", "أمستردام", 52.3676, 4.9041, "Europe/Amsterdam"),
        simple("MK", "مقدونيا الشمالية", "إسكوبية", 41.9981, 21.4254, "Europe/Skopje"),
        CountryEntry("NO", "النرويج", listOf(
            CityOption("أوسلو", "النرويج", "NO", 59.9139, 10.7522, "Europe/Oslo"),
            CityOption("ترومسو", "النرويج", "NO", 69.6492, 18.9553, "Europe/Oslo")
        )),
        simple("PL", "بولندا", "وارسو", 52.2297, 21.0122, "Europe/Warsaw"),
        simple("PT", "البرتغال", "لشبونة", 38.7223, -9.1393, "Europe/Lisbon"),
        simple("RO", "رومانيا", "بوخارست", 44.4268, 26.1025, "Europe/Bucharest"),
        CountryEntry("RU", "روسيا", listOf(
            CityOption("موسكو", "روسيا", "RU", 55.7558, 37.6173, "Europe/Moscow"),
            CityOption("سانت بطرسبرغ", "روسيا", "RU", 59.9343, 30.3351, "Europe/Moscow"),
            CityOption("قازان", "روسيا", "RU", 55.8304, 49.0661, "Europe/Moscow")
        )),
        simple("SM", "سان مارينو", "سان مارينو", 43.9424, 12.4578, "Europe/San_Marino"),
        simple("RS", "صربيا", "بلغراد", 44.7866, 20.4489, "Europe/Belgrade"),
        simple("SK", "سلوفاكيا", "براتيسلافا", 48.1486, 17.1077, "Europe/Bratislava"),
        simple("SI", "سلوفينيا", "ليوبليانا", 46.0569, 14.5058, "Europe/Ljubljana"),
        CountryEntry("ES", "إسبانيا", listOf(
            CityOption("مدريد", "إسبانيا", "ES", 40.4168, -3.7038, "Europe/Madrid"),
            CityOption("برشلونة", "إسبانيا", "ES", 41.3874, 2.1686, "Europe/Madrid")
        )),
        simple("SE", "السويد", "ستوكهولم", 59.3293, 18.0686, "Europe/Stockholm"),
        simple("CH", "سويسرا", "برن", 46.9480, 7.4474, "Europe/Zurich"),
        simple("UA", "أوكرانيا", "كييف", 50.4501, 30.5234, "Europe/Kyiv"),
        CountryEntry("GB", "المملكة المتحدة", listOf(
            CityOption("لندن", "المملكة المتحدة", "GB", 51.5072, -0.1276, "Europe/London"),
            CityOption("برمنغهام", "المملكة المتحدة", "GB", 52.4862, -1.8904, "Europe/London"),
            CityOption("مانشستر", "المملكة المتحدة", "GB", 53.4808, -2.2426, "Europe/London"),
            CityOption("إدنبرة", "المملكة المتحدة", "GB", 55.9533, -3.1883, "Europe/London")
        )),
        simple("VA", "الفاتيكان", "الفاتيكان", 41.9029, 12.4534, "Europe/Vatican"),
        // Africa
        simple("AO", "أنغولا", "لواندا", -8.8390, 13.2894, "Africa/Luanda"),
        simple("BJ", "بنين", "كوتونو", 6.3703, 2.3912, "Africa/Porto-Novo"),
        simple("BW", "بوتسوانا", "غابورون", -24.6282, 25.9231, "Africa/Gaborone"),
        simple("BF", "بوركينا فاسو", "واغادوغو", 12.3714, -1.5197, "Africa/Ouagadougou"),
        simple("BI", "بوروندي", "بوجمبورا", -3.3614, 29.3599, "Africa/Bujumbura"),
        simple("CV", "الرأس الأخضر", "برايا", 14.9330, -23.5133, "Atlantic/Cape_Verde"),
        simple("CM", "الكاميرون", "ياوندي", 3.8480, 11.5021, "Africa/Douala"),
        simple("CF", "جمهورية إفريقيا الوسطى", "بانغي", 4.3947, 18.5582, "Africa/Bangui"),
        simple("TD", "تشاد", "نجامينا", 12.1348, 15.0557, "Africa/Ndjamena"),
        simple("CG", "الكونغو", "برازافيل", -4.2634, 15.2429, "Africa/Brazzaville"),
        simple("CD", "الكونغو الديمقراطية", "كينشاسا", -4.4419, 15.2663, "Africa/Kinshasa"),
        simple("CI", "ساحل العاج", "أبيدجان", 5.3600, -4.0083, "Africa/Abidjan"),
        simple("GQ", "غينيا الاستوائية", "مالابو", 3.7504, 8.7371, "Africa/Malabo"),
        simple("ER", "إريتريا", "أسمرة", 15.3229, 38.9251, "Africa/Asmara"),
        simple("SZ", "إسواتيني", "مباباني", -26.3054, 31.1367, "Africa/Mbabane"),
        simple("ET", "إثيوبيا", "أديس أبابا", 9.0300, 38.7400, "Africa/Addis_Ababa"),
        simple("GA", "الغابون", "ليبرفيل", 0.4162, 9.4673, "Africa/Libreville"),
        simple("GM", "غامبيا", "بانجول", 13.4549, -16.5790, "Africa/Banjul"),
        simple("GH", "غانا", "أكرا", 5.6037, -0.1870, "Africa/Accra"),
        simple("GN", "غينيا", "كوناكري", 9.6412, -13.5784, "Africa/Conakry"),
        simple("GW", "غينيا بيساو", "بيساو", 11.8817, -15.6178, "Africa/Bissau"),
        simple("KE", "كينيا", "نيروبي", -1.2921, 36.8219, "Africa/Nairobi"),
        simple("LS", "ليسوتو", "ماسيرو", -29.3167, 27.4833, "Africa/Maseru"),
        simple("LR", "ليبيريا", "مونروفيا", 6.3156, -10.8074, "Africa/Monrovia"),
        simple("MG", "مدغشقر", "أنتاناناريفو", -18.8792, 47.5079, "Indian/Antananarivo"),
        simple("MW", "مالاوي", "ليلونغوي", -13.9626, 33.7741, "Africa/Blantyre"),
        simple("ML", "مالي", "باماكو", 12.6392, -8.0029, "Africa/Bamako"),
        simple("MU", "موريشيوس", "بورت لويس", -20.1609, 57.5012, "Indian/Mauritius"),
        simple("MZ", "موزمبيق", "مابوتو", -25.9692, 32.5732, "Africa/Maputo"),
        simple("NA", "ناميبيا", "ويندهوك", -22.5609, 17.0658, "Africa/Windhoek"),
        simple("NE", "النيجر", "نيامي", 13.5116, 2.1254, "Africa/Niamey"),
        CountryEntry("NG", "نيجيريا", listOf(
            CityOption("لاغوس", "نيجيريا", "NG", 6.5244, 3.3792, "Africa/Lagos"),
            CityOption("كانو", "نيجيريا", "NG", 12.0022, 8.5920, "Africa/Lagos"),
            CityOption("أبوجا", "نيجيريا", "NG", 9.0765, 7.3986, "Africa/Lagos")
        )),
        simple("RW", "رواندا", "كيغالي", -1.9441, 30.0619, "Africa/Kigali"),
        simple("ST", "ساو تومي وبرينسيبي", "ساو تومي", 0.3365, 6.7273, "Africa/Sao_Tome"),
        simple("SN", "السنغال", "دكار", 14.7167, -17.4677, "Africa/Dakar"),
        simple("SC", "سيشل", "فيكتوريا", -4.6191, 55.4513, "Indian/Mahe"),
        simple("SL", "سيراليون", "فريتاون", 8.4840, -13.2299, "Africa/Freetown"),
        simple("ZA", "جنوب إفريقيا", "جوهانسبرغ", -26.2041, 28.0473, "Africa/Johannesburg"),
        simple("SS", "جنوب السودان", "جوبا", 4.8594, 31.5713, "Africa/Juba"),
        simple("TZ", "تنزانيا", "دار السلام", -6.7924, 39.2083, "Africa/Dar_es_Salaam"),
        simple("TG", "توغو", "لومي", 6.1319, 1.2228, "Africa/Lome"),
        simple("UG", "أوغندا", "كمبالا", 0.3476, 32.5825, "Africa/Kampala"),
        simple("ZM", "زامبيا", "لوساكا", -15.3875, 28.3228, "Africa/Lusaka"),
        simple("ZW", "زيمبابوي", "هراري", -17.8252, 31.0335, "Africa/Harare"),
        // Americas
        simple("AG", "أنتيغوا وباربودا", "سانت جونز", 17.1274, -61.8468, "America/Antigua"),
        simple("AR", "الأرجنتين", "بوينس آيرس", -34.6037, -58.3816, "America/Argentina/Buenos_Aires"),
        simple("BS", "باهاماس", "ناساو", 25.0443, -77.3504, "America/Nassau"),
        simple("BB", "بربادوس", "بريدجتاون", 13.1132, -59.5988, "America/Barbados"),
        simple("BZ", "بليز", "بلموبان", 17.2510, -88.7590, "America/Belize"),
        simple("BO", "بوليفيا", "لاباز", -16.4897, -68.1193, "America/La_Paz"),
        CountryEntry("BR", "البرازيل", listOf(
            CityOption("ساو باولو", "البرازيل", "BR", -23.5505, -46.6333, "America/Sao_Paulo"),
            CityOption("ريو دي جانيرو", "البرازيل", "BR", -22.9068, -43.1729, "America/Sao_Paulo")
        )),
        CountryEntry("CA", "كندا", listOf(
            CityOption("تورونتو", "كندا", "CA", 43.6532, -79.3832, "America/Toronto"),
            CityOption("مونتريال", "كندا", "CA", 45.5017, -73.5673, "America/Toronto"),
            CityOption("فانكوفر", "كندا", "CA", 49.2827, -123.1207, "America/Vancouver")
        )),
        simple("CL", "تشيلي", "سانتياغو", -33.4489, -70.6693, "America/Santiago"),
        simple("CO", "كولومبيا", "بوغوتا", 4.7110, -74.0721, "America/Bogota"),
        simple("CR", "كوستاريكا", "سان خوسيه", 9.9281, -84.0907, "America/Costa_Rica"),
        simple("CU", "كوبا", "هافانا", 23.1136, -82.3666, "America/Havana"),
        simple("DM", "دومينيكا", "روسو", 15.3092, -61.3794, "America/Dominica"),
        simple("DO", "جمهورية الدومينيكان", "سانتو دومينغو", 18.4861, -69.9312, "America/Santo_Domingo"),
        simple("EC", "الإكوادور", "كيتو", -0.1807, -78.4678, "America/Guayaquil"),
        simple("SV", "السلفادور", "سان سلفادور", 13.6929, -89.2182, "America/El_Salvador"),
        simple("GD", "غرينادا", "سانت جورج", 12.0561, -61.7488, "America/Grenada"),
        simple("GT", "غواتيمالا", "غواتيمالا", 14.6349, -90.5069, "America/Guatemala"),
        simple("GY", "غيانا", "جورج تاون", 6.8013, -58.1551, "America/Guyana"),
        simple("HT", "هايتي", "بورت أو برنس", 18.5944, -72.3074, "America/Port-au-Prince"),
        simple("HN", "هندوراس", "تيغوسيغالبا", 14.0723, -87.1921, "America/Tegucigalpa"),
        simple("JM", "جامايكا", "كينغستون", 17.9712, -76.7936, "America/Jamaica"),
        simple("MX", "المكسيك", "مكسيكو سيتي", 19.4326, -99.1332, "America/Mexico_City"),
        simple("NI", "نيكاراغوا", "ماناغوا", 12.1149, -86.2362, "America/Managua"),
        simple("PA", "بنما", "بنما", 8.9824, -79.5199, "America/Panama"),
        simple("PY", "باراغواي", "أسونسيون", -25.2637, -57.5759, "America/Asuncion"),
        simple("PE", "بيرو", "ليما", -12.0464, -77.0428, "America/Lima"),
        simple("KN", "سانت كيتس ونيفيس", "باستير", 17.3026, -62.7177, "America/St_Kitts"),
        simple("LC", "سانت لوسيا", "كاستريس", 14.0101, -60.9875, "America/St_Lucia"),
        simple("VC", "سانت فنسنت وجزر غرينادين", "كينغستاون", 13.1600, -61.2248, "America/St_Vincent"),
        simple("SR", "سورينام", "باراماريبو", 5.8520, -55.2038, "America/Paramaribo"),
        simple("TT", "ترينيداد وتوباغو", "بورت أوف سبين", 10.6549, -61.5019, "America/Port_of_Spain"),
        CountryEntry("US", "الولايات المتحدة", listOf(
            CityOption("نيويورك", "الولايات المتحدة", "US", 40.7128, -74.0060, "America/New_York"),
            CityOption("واشنطن", "الولايات المتحدة", "US", 38.9072, -77.0369, "America/New_York"),
            CityOption("شيكاغو", "الولايات المتحدة", "US", 41.8781, -87.6298, "America/Chicago"),
            CityOption("هيوستن", "الولايات المتحدة", "US", 29.7604, -95.3698, "America/Chicago"),
            CityOption("ديترويت", "الولايات المتحدة", "US", 42.3314, -83.0458, "America/Detroit"),
            CityOption("لوس أنجلوس", "الولايات المتحدة", "US", 34.0522, -118.2437, "America/Los_Angeles"),
            CityOption("ميامي", "الولايات المتحدة", "US", 25.7617, -80.1918, "America/New_York")
        )),
        simple("UY", "أوروغواي", "مونتيفيديو", -34.9011, -56.1645, "America/Montevideo"),
        simple("VE", "فنزويلا", "كاراكاس", 10.4806, -66.9036, "America/Caracas"),
        // Oceania
        CountryEntry("AU", "أستراليا", listOf(
            CityOption("سيدني", "أستراليا", "AU", -33.8688, 151.2093, "Australia/Sydney"),
            CityOption("ملبورن", "أستراليا", "AU", -37.8136, 144.9631, "Australia/Melbourne"),
            CityOption("بيرث", "أستراليا", "AU", -31.9505, 115.8605, "Australia/Perth")
        )),
        simple("FJ", "فيجي", "سوفا", -18.1248, 178.4501, "Pacific/Fiji"),
        simple("KI", "كيريباتي", "تاراوا", 1.3382, 173.0176, "Pacific/Tarawa"),
        simple("MH", "جزر مارشال", "ماجورو", 7.1164, 171.1858, "Pacific/Majuro"),
        simple("FM", "ميكرونيزيا", "باليكير", 6.9248, 158.1610, "Pacific/Pohnpei"),
        simple("NR", "ناورو", "يارين", -0.5477, 166.9209, "Pacific/Nauru"),
        simple("NZ", "نيوزيلندا", "أوكلاند", -36.8485, 174.7633, "Pacific/Auckland"),
        simple("PW", "بالاو", "نغيرولمود", 7.5004, 134.6242, "Pacific/Palau"),
        simple("PG", "بابوا غينيا الجديدة", "بورت مورسبي", -9.4438, 147.1803, "Pacific/Port_Moresby"),
        simple("WS", "ساموا", "أبيا", -13.8333, -171.7667, "Pacific/Apia"),
        simple("SB", "جزر سليمان", "هونيارا", -9.4456, 159.9729, "Pacific/Guadalcanal"),
        simple("TO", "تونغا", "نوكوالوفا", -21.1393, -175.2049, "Pacific/Tongatapu"),
        simple("TV", "توفالو", "فونافوتي", -8.5211, 179.1962, "Pacific/Funafuti"),
        simple("VU", "فانواتو", "بورت فيلا", -17.7333, 168.3273, "Pacific/Efate")
    )

    private fun simple(
        code: String,
        country: String,
        capital: String,
        lat: Double,
        lon: Double,
        tz: String
    ) = CountryEntry(code, country, listOf(CityOption(capital, country, code, lat, lon, tz)))

    fun normalizeArabic(text: String): String = text
        .trim()
        .replace('أ', 'ا')
        .replace('إ', 'ا')
        .replace('آ', 'ا')
        .replace('ة', 'ه')
        .replace('ى', 'ي')

    fun searchCountries(query: String): List<CountryEntry> {
        val q = normalizeArabic(query)
        if (q.isEmpty()) return countries
        return countries.filter {
            normalizeArabic(it.nameArabic).contains(q) ||
                it.code.equals(query.trim(), ignoreCase = true)
        }
    }

    fun searchRegions(country: CountryEntry, query: String): List<CityOption> {
        val q = normalizeArabic(query)
        if (q.isEmpty()) return country.regions
        return country.regions.filter { normalizeArabic(it.cityName).contains(q) }
    }
}

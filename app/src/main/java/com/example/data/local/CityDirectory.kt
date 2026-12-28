package com.example.data.local

import com.example.domain.model.CityOption

/**
 * دليل مدن عالمية يعمل دون إنترنت بأسماء عربية واضحة وإحداثيات ومناطق زمنية دقيقة.
 */
object CityDirectory {
    val cities: List<CityOption> = listOf(
        CityOption("مكة المكرمة", "المملكة العربية السعودية", "SA", 21.4225, 39.8262, "Asia/Riyadh"),
        CityOption("المدينة المنورة", "المملكة العربية السعودية", "SA", 24.4672, 39.6111, "Asia/Riyadh"),
        CityOption("الرياض", "المملكة العربية السعودية", "SA", 24.7136, 46.6753, "Asia/Riyadh"),
        CityOption("جدة", "المملكة العربية السعودية", "SA", 21.4858, 39.1925, "Asia/Riyadh"),
        CityOption("الدمام", "المملكة العربية السعودية", "SA", 26.4207, 50.0888, "Asia/Riyadh"),
        CityOption("القاهرة", "مصر", "EG", 30.0444, 31.2357, "Africa/Cairo"),
        CityOption("الإسكندرية", "مصر", "EG", 31.2001, 29.9187, "Africa/Cairo"),
        CityOption("الأقصر", "مصر", "EG", 25.6872, 32.6396, "Africa/Cairo"),
        CityOption("إسطنبول", "تركيا", "TR", 41.0082, 28.9784, "Europe/Istanbul"),
        CityOption("أنقرة", "تركيا", "TR", 39.9334, 32.8597, "Europe/Istanbul"),
        CityOption("دبي", "الإمارات العربية المتحدة", "AE", 25.2048, 55.2708, "Asia/Dubai"),
        CityOption("أبو ظبي", "الإمارات العربية المتحدة", "AE", 24.4539, 54.3773, "Asia/Dubai"),
        CityOption("الشارقة", "الإمارات العربية المتحدة", "AE", 25.3463, 55.4209, "Asia/Dubai"),
        CityOption("الدوحة", "قطر", "QA", 25.2854, 51.5310, "Asia/Qatar"),
        CityOption("مدينة الكويت", "الكويت", "KW", 29.3759, 47.9774, "Asia/Kuwait"),
        CityOption("المنامة", "البحرين", "BH", 26.2285, 50.5860, "Asia/Bahrain"),
        CityOption("مسقط", "عُمان", "OM", 23.5880, 58.3829, "Asia/Muscat"),
        CityOption("عمّان", "الأردن", "JO", 31.9454, 35.9284, "Asia/Amman"),
        CityOption("القدس", "فلسطين", "PS", 31.7683, 35.2137, "Asia/Jerusalem"),
        CityOption("غزة", "فلسطين", "PS", 31.5017, 34.4668, "Asia/Gaza"),
        CityOption("دمشق", "سوريا", "SY", 33.5138, 36.2765, "Asia/Damascus"),
        CityOption("بيروت", "لبنان", "LB", 33.8938, 35.5018, "Asia/Beirut"),
        CityOption("بغداد", "العراق", "IQ", 33.3152, 44.3661, "Asia/Baghdad"),
        CityOption("صنعاء", "اليمن", "YE", 15.3694, 44.1910, "Asia/Aden"),
        CityOption("الدار البيضاء", "المغرب", "MA", 33.5731, -7.5898, "Africa/Casablanca"),
        CityOption("الرباط", "المغرب", "MA", 34.0209, -6.8416, "Africa/Casablanca"),
        CityOption("الجزائر", "الجزائر", "DZ", 36.7538, 3.0588, "Africa/Algiers"),
        CityOption("تونس", "تونس", "TN", 36.8065, 10.1815, "Africa/Tunis"),
        CityOption("طرابلس", "ليبيا", "LY", 32.8872, 13.1913, "Africa/Tripoli"),
        CityOption("الخرطوم", "السودان", "SD", 15.5007, 32.5599, "Africa/Khartoum"),
        CityOption("نواكشوط", "موريتانيا", "MR", 18.0735, -15.9582, "Africa/Nouakchott"),
        CityOption("مقديشو", "الصومال", "SO", 2.0469, 45.3182, "Africa/Mogadishu"),
        CityOption("لاغوس", "نيجيريا", "NG", 6.5244, 3.3792, "Africa/Lagos"),
        CityOption("كانو", "نيجيريا", "NG", 12.0022, 8.5920, "Africa/Lagos"),
        CityOption("دكار", "السنغال", "SN", 14.7167, -17.4677, "Africa/Dakar"),
        CityOption("نيروبي", "كينيا", "KE", -1.2921, 36.8219, "Africa/Nairobi"),
        CityOption("دار السلام", "تنزانيا", "TZ", -6.7924, 39.2083, "Africa/Dar_es_Salaam"),
        CityOption("جوهانسبرغ", "جنوب إفريقيا", "ZA", -26.2041, 28.0473, "Africa/Johannesburg"),
        CityOption("لندن", "المملكة المتحدة", "GB", 51.5072, -0.1276, "Europe/London"),
        CityOption("برمنغهام", "المملكة المتحدة", "GB", 52.4862, -1.8904, "Europe/London"),
        CityOption("مانشستر", "المملكة المتحدة", "GB", 53.4808, -2.2426, "Europe/London"),
        CityOption("باريس", "فرنسا", "FR", 48.8566, 2.3522, "Europe/Paris"),
        CityOption("مرسيليا", "فرنسا", "FR", 43.2965, 5.3698, "Europe/Paris"),
        CityOption("برلين", "ألمانيا", "DE", 52.5200, 13.4050, "Europe/Berlin"),
        CityOption("فرانكفورت", "ألمانيا", "DE", 50.1109, 8.6821, "Europe/Berlin"),
        CityOption("مدريد", "إسبانيا", "ES", 40.4168, -3.7038, "Europe/Madrid"),
        CityOption("روما", "إيطاليا", "IT", 41.9028, 12.4964, "Europe/Rome"),
        CityOption("لشبونة", "البرتغال", "PT", 38.7223, -9.1393, "Europe/Lisbon"),
        CityOption("أمستردام", "هولندا", "NL", 52.3676, 4.9041, "Europe/Amsterdam"),
        CityOption("ستوكهولم", "السويد", "SE", 59.3293, 18.0686, "Europe/Stockholm"),
        CityOption("أوسلو", "النرويج", "NO", 59.9139, 10.7522, "Europe/Oslo"),
        CityOption("ترومسو", "النرويج", "NO", 69.6492, 18.9553, "Europe/Oslo"),
        CityOption("موسكو", "روسيا", "RU", 55.7558, 37.6173, "Europe/Moscow"),
        CityOption("سراييفو", "البوسنة والهرسك", "BA", 43.8563, 18.4131, "Europe/Sarajevo"),
        CityOption("نيويورك", "الولايات المتحدة", "US", 40.7128, -74.0060, "America/New_York"),
        CityOption("شيكاغو", "الولايات المتحدة", "US", 41.8781, -87.6298, "America/Chicago"),
        CityOption("هيوستن", "الولايات المتحدة", "US", 29.7604, -95.3698, "America/Chicago"),
        CityOption("لوس أنجلوس", "الولايات المتحدة", "US", 34.0522, -118.2437, "America/Los_Angeles"),
        CityOption("ديترويت", "الولايات المتحدة", "US", 42.3314, -83.0458, "America/Detroit"),
        CityOption("تورونتو", "كندا", "CA", 43.6532, -79.3832, "America/Toronto"),
        CityOption("مونتريال", "كندا", "CA", 45.5017, -73.5673, "America/Toronto"),
        CityOption("فانكوفر", "كندا", "CA", 49.2827, -123.1207, "America/Vancouver"),
        CityOption("ساو باولو", "البرازيل", "BR", -23.5505, -46.6333, "America/Sao_Paulo"),
        CityOption("كراتشي", "باكستان", "PK", 24.8607, 67.0011, "Asia/Karachi"),
        CityOption("لاهور", "باكستان", "PK", 31.5204, 74.3587, "Asia/Karachi"),
        CityOption("إسلام آباد", "باكستان", "PK", 33.6844, 73.0479, "Asia/Karachi"),
        CityOption("دكا", "بنغلاديش", "BD", 23.8103, 90.4125, "Asia/Dhaka"),
        CityOption("نيودلهي", "الهند", "IN", 28.6139, 77.2090, "Asia/Kolkata"),
        CityOption("مومباي", "الهند", "IN", 19.0760, 72.8777, "Asia/Kolkata"),
        CityOption("حيدر آباد", "الهند", "IN", 17.3850, 78.4867, "Asia/Kolkata"),
        CityOption("طهران", "إيران", "IR", 35.6892, 51.3890, "Asia/Tehran"),
        CityOption("كابل", "أفغانستان", "AF", 34.5553, 69.2075, "Asia/Kabul"),
        CityOption("طشقند", "أوزبكستان", "UZ", 41.2995, 69.2401, "Asia/Tashkent"),
        CityOption("جاكرتا", "إندونيسيا", "ID", -6.2088, 106.8456, "Asia/Jakarta"),
        CityOption("سورابايا", "إندونيسيا", "ID", -7.2575, 112.7521, "Asia/Jakarta"),
        CityOption("كوالالمبور", "ماليزيا", "MY", 3.1390, 101.6869, "Asia/Kuala_Lumpur"),
        CityOption("سنغافورة", "سنغافورة", "SG", 1.3521, 103.8198, "Asia/Singapore"),
        CityOption("بكين", "الصين", "CN", 39.9042, 116.4074, "Asia/Shanghai"),
        CityOption("طوكيو", "اليابان", "JP", 35.6762, 139.6503, "Asia/Tokyo"),
        CityOption("سيول", "كوريا الجنوبية", "KR", 37.5665, 126.9780, "Asia/Seoul"),
        CityOption("سيدني", "أستراليا", "AU", -33.8688, 151.2093, "Australia/Sydney"),
        CityOption("ملبورن", "أستراليا", "AU", -37.8136, 144.9631, "Australia/Melbourne")
    )

    fun search(query: String): List<CityOption> {
        val q = query.trim()
        if (q.isEmpty()) return cities
        val normalized = q
            .replace('أ', 'ا')
            .replace('إ', 'ا')
            .replace('آ', 'ا')
            .replace('ة', 'ه')
            .replace('ى', 'ي')
        return cities.filter { city ->
            val cityNorm = city.cityName
                .replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا').replace('ة', 'ه').replace('ى', 'ي')
            val countryNorm = city.countryName
                .replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا').replace('ة', 'ه').replace('ى', 'ي')
            cityNorm.contains(normalized) || countryNorm.contains(normalized)
        }
    }
}

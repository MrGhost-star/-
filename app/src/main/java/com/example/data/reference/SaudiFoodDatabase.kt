package com.example.data.reference

data class FoodReferenceItem(
    val id: String,
    val nameAr: String,
    val categoryAr: String,
    val servingLabel: String,
    val carbsGrams: Double,
    val calories: Double,
    val proteinGrams: Double,
    val fatGrams: Double,
    val fiberGrams: Double,
)

object SaudiFoodDatabase {
    val categories = listOf(
        "الكل",
        "سعودية وخليجية",
        "عربية",
        "إفطار",
        "مشروبات",
        "حلويات",
        "عالمية وصحية",
    )

    val items: List<FoodReferenceItem> = listOf(
        // Saudi & Gulf
        FoodReferenceItem("kabsa_chk", "كبسة دجاج", "سعودية وخليجية", "صحن متوسط (300 جم)", 58.0, 520.0, 28.0, 18.0, 2.5),
        FoodReferenceItem("kabsa_meat", "كبسة لحم", "سعودية وخليجية", "صحن متوسط (300 جم)", 56.0, 610.0, 26.0, 29.0, 2.0),
        FoodReferenceItem("jareesh", "جريش", "سعودية وخليجية", "صحن متوسط (250 جم)", 38.0, 310.0, 10.0, 12.0, 4.5),
        FoodReferenceItem("qursan", "قرصان", "سعودية وخليجية", "صحن متوسط (250 جم)", 34.0, 290.0, 11.0, 11.0, 4.0),
        FoodReferenceItem("matazeez", "مطازيز", "سعودية وخليجية", "صحن متوسط (280 جم)", 42.0, 380.0, 16.0, 15.0, 5.0),
        FoodReferenceItem("mandi", "مندي دجاج", "سعودية وخليجية", "صحن متوسط (300 جم)", 54.0, 490.0, 27.0, 16.0, 1.8),
        FoodReferenceItem("bukhari", "رز بخاري", "سعودية وخليجية", "صحن متوسط (280 جم)", 60.0, 540.0, 24.0, 21.0, 2.5),
        FoodReferenceItem("harees", "هريس", "سعودية وخليجية", "طبق متوسط (240 جم)", 36.0, 280.0, 12.0, 8.0, 3.8),
        FoodReferenceItem("tamis", "خبز تميس", "سعودية وخليجية", "ربع رغيف (80 جم)", 44.0, 240.0, 7.0, 3.5, 2.0),
        FoodReferenceItem("sambosa_baked", "سمبوسة بالفرن", "سعودية وخليجية", "حبتان", 24.0, 190.0, 8.0, 6.5, 1.5),
        FoodReferenceItem("sambosa_fried", "سمبوسة مقلية", "سعودية وخليجية", "حبتان", 26.0, 270.0, 8.0, 14.5, 1.5),
        FoodReferenceItem("masoub", "معصوب بالموز", "سعودية وخليجية", "حصة صغيرة (200 جم)", 68.0, 450.0, 7.0, 15.0, 4.0),
        // Arabic
        FoodReferenceItem("foul", "فول مدمس بزيت الزيتون", "عربية", "طبق متوسط (200 جم)", 28.0, 240.0, 12.0, 8.0, 7.5),
        FoodReferenceItem("hummus", "حمص بالطحينة", "عربية", "نصف كوب (120 جم)", 18.0, 220.0, 9.0, 12.0, 5.5),
        FoodReferenceItem("shawarma_chk", "شاورما دجاج بخبز عربي", "عربية", "ساندويتش واحد", 36.0, 390.0, 26.0, 15.0, 2.2),
        FoodReferenceItem("tabbouleh", "تبولة", "عربية", "طبق (150 جم)", 14.0, 130.0, 3.0, 7.0, 3.8),
        FoodReferenceItem("mutabbal", "متبل باذنجان", "عربية", "نصف كوب (120 جم)", 9.0, 160.0, 3.0, 12.0, 3.5),
        FoodReferenceItem("lentil_soup", "شوربة عدس", "عربية", "طبق (240 مل)", 26.0, 190.0, 11.0, 4.0, 6.0),
        // Breakfast
        FoodReferenceItem("shakshuka", "شكشوكة بيض", "إفطار", "طبق (بيضتان)", 9.0, 220.0, 14.0, 14.0, 2.0),
        FoodReferenceItem("brown_bread", "خبز بر (نخالة)", "إفطار", "شريحتان (60 جم)", 28.0, 150.0, 6.0, 1.5, 4.5),
        FoodReferenceItem("labneh", "لبنة كاملة الدسم", "إفطار", "ملعقتان كبيرتان", 3.0, 95.0, 5.0, 7.0, 0.0),
        FoodReferenceItem("greek_yogurt", "زبادي يوناني سادة", "إفطار", "علبة (170 جم)", 6.0, 110.0, 17.0, 1.5, 0.0),
        FoodReferenceItem("oats", "شوفان مطبوخ بالحليب", "إفطار", "كوب (240 جم)", 34.0, 230.0, 9.0, 5.0, 4.8),
        FoodReferenceItem("boiled_egg", "بيض مسلوق", "إفطار", "بيضتان", 1.0, 155.0, 12.6, 10.6, 0.0),
        // Drinks
        FoodReferenceItem("saudi_coffee", "قهوة سعودية بدون سكر", "مشروبات", "3 فناجين", 0.5, 5.0, 0.2, 0.1, 0.0),
        FoodReferenceItem("black_tea_nosugar", "شاي بدون سكر", "مشروبات", "كوب", 0.5, 2.0, 0.0, 0.0, 0.0),
        FoodReferenceItem("karak", "شاي كرك محلى", "مشروبات", "كوب (200 مل)", 24.0, 165.0, 3.5, 6.0, 0.0),
        FoodReferenceItem("laban", "لبن طازج قليل الدسم", "مشروبات", "كوب (240 مل)", 12.0, 110.0, 8.0, 3.0, 0.0),
        FoodReferenceItem("orange_juice", "عصير برتقال طبيعي", "مشروبات", "كوب (240 مل)", 26.0, 112.0, 1.7, 0.5, 0.5),
        // Sweets
        FoodReferenceItem("dates_sukkari", "تمر سكري", "حلويات", "3 حبات متوسطة", 27.0, 115.0, 0.9, 0.1, 2.6),
        FoodReferenceItem("dates_khalas", "تمر خلاص", "حلويات", "3 حبات متوسطة", 24.0, 105.0, 0.8, 0.1, 2.4),
        FoodReferenceItem("luqaimat", "لقيمات بدبس التمر", "حلويات", "5 حبات", 46.0, 310.0, 4.0, 12.0, 1.0),
        FoodReferenceItem("kunafa", "كنافة بالقشطة", "حلويات", "قطعة صغيرة (100 جم)", 42.0, 360.0, 6.0, 19.0, 1.0),
        // International & Healthy
        FoodReferenceItem("grilled_chicken", "صدور دجاج مشوية", "عالمية وصحية", "150 جم", 0.0, 248.0, 46.0, 5.4, 0.0),
        FoodReferenceItem("grilled_fish", "سمك فيليه مشوي", "عالمية وصحية", "150 جم", 0.0, 210.0, 34.0, 7.5, 0.0),
        FoodReferenceItem("green_salad", "سلطة خضراء بزيت زيتون", "عالمية وصحية", "طبق متوسط", 8.0, 115.0, 2.0, 8.0, 3.2),
        FoodReferenceItem("white_rice", "أرز أبيض مطبوخ", "عالمية وصحية", "كوب (158 جم)", 45.0, 205.0, 4.3, 0.4, 0.6),
        FoodReferenceItem("apple", "تفاح متوسط", "عالمية وصحية", "حبة واحدة", 21.0, 80.0, 0.4, 0.2, 3.8),
        FoodReferenceItem("banana", "موز متوسط", "عالمية وصحية", "حبة واحدة", 27.0, 105.0, 1.3, 0.4, 3.1),
        FoodReferenceItem("almonds", "لوز نيء غير مملح", "عالمية وصحية", "حفنة (28 جم)", 6.0, 164.0, 6.0, 14.0, 3.5),
    )
}

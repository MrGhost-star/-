package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// =========================================================================
// SUKKARI — Fresh Health Identity Palette (Exact Spec Colors)
// =========================================================================
val DeepForestGreen = Color(0xFF153F35)      // اللون الرئيسي: أخضر عميق #153F35
val SecondaryGreen = Color(0xFF287A58)       // الأخضر الثانوي #287A58
val BotanicalGreenMid = Color(0xFF1E5C46)    // درجة متوسطة للتدرج الناعم
val FreshMint = Color(0xFFE4F2E9)            // النعناعي #E4F2E9
val WarmIvory = Color(0xFFF5F2E9)            // الخلفية الرئيسية: عاجي دافئ #F5F2E9
val HighlightApricot = Color(0xFFF4B85F)     // لون إبراز مشمشي #F4B85F
val CharcoalGreenText = Color(0xFF253B32)    // لون النص: أخضر داكن مائل للفحمي #253B32
val MutedCharcoalGreen = Color(0xFF566E64)   // نص ثانوي هادئ متناسق مع العاجي

// Layered Calm Card Surfaces (Warm Organic Depth — NO stark #FFFFFF global wash)
val WarmCreamSurface = Color(0xFFFCFBF7)     // سطح بطاقة كريمي دافئ ناعم
val SandSurfaceAlt = Color(0xFFECE7DA)       // سطح رملي خفيف للتباين الهادئ
val SoftApricotSurface = Color(0xFFFDF0DA)   // سطح مشمشي فاتح لبطاقات التغذية والتنبيه
val SoftSageMistSurface = Color(0xFFE8F0EC)  // سطح مريمية هادئ للتقارير والتحليلات
val WarmBorder = Color(0xFFDDD7C7)           // حد دافئ دقيق وغير حاد
val WarmDivider = Color(0xFFE6E1D5)          // فاصل هادئ

// Backward-compatible semantic aliases
val SukkariGreen = SecondaryGreen
val SukkariGreenDark = Color(0xFF5DB88F)
val DeepGreen = DeepForestGreen
val DeepGreenSoft = SecondaryGreen
val CalmWhite = WarmIvory
val PureSurface = WarmCreamSurface
val SoftSageSurface = SandSurfaceAlt
val SoftSageBorder = WarmBorder
val SukkariNavy = CharcoalGreenText
val NavyTextSecondary = MutedCharcoalGreen

// True Forest Dark Mode (Botanical Night — warm & cohesive with Fresh Health)
val DarkForestBackground = Color(0xFF0E1D18)
val DarkForestSurface = Color(0xFF162A24)
val DarkForestSurfaceAlt = Color(0xFF1F3830)
val DarkForestOutline = Color(0xFF2C4D42)
val DarkMintTint = Color(0xFF1D3A30)
val DarkApricotTint = Color(0xFF3A2F1C)
val DarkSandTint = Color(0xFF24332C)
val DarkTextPrimary = Color(0xFFF1F0EA)
val DarkTextSecondary = Color(0xFF9EB5AA)

// Semantic Medical Status Colors (SUKKARI Fresh Health Spec)
val GlucoseUrgentLow = Color(0xFFB31E25)     // أحمر عميق للهبوط الحرج
val GlucoseLow = Color(0xFFE5484D)           // الأحمر القياسي للانخفاض/التنبيه #E5484D
val GlucoseInRange = Color(0xFF22A06B)       // الأخضر الصحي #22A06B
val GlucoseHigh = Color(0xFFB57C00)          // أصفر داكن مقروء للنصوص على الخلفية الفاتحة
val GlucoseWarningBadge = Color(0xFFF2C94C)  // الأصفر التحذيري #F2C94C
val GlucoseUrgentHigh = Color(0xFFE5484D)    // الأحمر للارتفاع الشديد #E5484D
val GlucoseStale = Color(0xFF6B7D75)

// Balanced Dark Mode semantic colors
val GlucoseUrgentLowDark = Color(0xFFEF7A70)
val GlucoseLowDark = Color(0xFFEB8479)
val GlucoseInRangeDark = Color(0xFF66C499)
val GlucoseHighDark = Color(0xFFF5C470)
val GlucoseUrgentHighDark = Color(0xFFEF8B6E)
val GlucoseStaleDark = Color(0xFF98ACA3)

// Harmonized Tinted Containers
val SuccessContainerLight = FreshMint
val WarningContainerLight = SoftApricotSurface
val DangerContainerLight = Color(0xFFF9E6E3)
val PrimaryContainerLight = FreshMint

package com.example.util

import com.example.data.model.MealType
import com.example.data.model.ReadingPeriod

sealed class ParsedVoiceCommand {
    data class AddReading(
        val value: Double,
        val period: ReadingPeriod,
        val rawTranscript: String,
    ) : ParsedVoiceCommand()

    data class AddMeal(
        val name: String,
        val mealType: MealType,
        val rawTranscript: String,
    ) : ParsedVoiceCommand()

    data class AskAssistant(
        val query: String,
    ) : ParsedVoiceCommand()
}

/**
 * Pure local parser for Arabic & Saudi-dialect voice commands.
 * Never persists anything silently — callers MUST show a confirmation dialog first.
 */
object VoiceCommandParser {
    private val numberRegex = Regex("""(\d+(?:\.\d+)?)""")

    fun parse(rawInput: String): ParsedVoiceCommand {
        val normalized = DateTimeHelper.normalizeNumericInput(rawInput)
        val trimmed = rawInput.trim()

        // 1. Check for analytics/assistant questions
        val isQuestion = trimmed.contains("كم") ||
            trimmed.contains("متوسط") ||
            trimmed.contains("لماذا") ||
            trimmed.contains("ليش") ||
            trimmed.contains("كيف") ||
            trimmed.contains("قارن") ||
            trimmed.contains("معنى") ||
            trimmed.contains("وش") ||
            trimmed.contains("؟")
        if (isQuestion) {
            return ParsedVoiceCommand.AskAssistant(trimmed)
        }

        // 2. Check for glucose reading logging command
        val mentionsGlucose = trimmed.contains("سكر") ||
            trimmed.contains("جلوكوز") ||
            trimmed.contains("قياس") ||
            trimmed.contains("قراءة") ||
            trimmed.contains("سجل") ||
            trimmed.contains("سجلت")
        val numberMatch = numberRegex.find(normalized)?.groupValues?.getOrNull(1)?.toDoubleOrNull()
        if (mentionsGlucose && numberMatch != null && numberMatch in 20.0..600.0) {
            val period = detectPeriod(trimmed)
            return ParsedVoiceCommand.AddReading(
                value = numberMatch,
                period = period,
                rawTranscript = trimmed,
            )
        }

        // 3. Check for meal logging command
        val mentionsMeal = trimmed.contains("أكلت") ||
            trimmed.contains("اكلت") ||
            trimmed.contains("تناولت") ||
            trimmed.contains("تغديت") ||
            trimmed.contains("تعشيت") ||
            trimmed.contains("فطرت") ||
            trimmed.contains("وجبة") ||
            trimmed.contains("كبسة") ||
            trimmed.contains("مندي") ||
            trimmed.contains("جريش") ||
            trimmed.contains("تميس")
        if (mentionsMeal) {
            val mealType = when {
                trimmed.contains("فطرت") || trimmed.contains("فطور") || trimmed.contains("إفطار") -> MealType.BREAKFAST
                trimmed.contains("تغديت") || trimmed.contains("غداء") -> MealType.LUNCH
                trimmed.contains("تعشيت") || trimmed.contains("عشاء") -> MealType.DINNER
                else -> MealType.SNACK
            }
            val cleaned = trimmed
                .replace(Regex("""^(أكلت|اكلت|تناولت|تغديت|تعشيت|فطرت|سجل وجبة)\s*"""), "")
                .ifBlank { trimmed }
            return ParsedVoiceCommand.AddMeal(
                name = cleaned.take(40),
                mealType = mealType,
                rawTranscript = trimmed,
            )
        }

        // 4. Default: pass to local assistant for safe contextual answer
        return ParsedVoiceCommand.AskAssistant(trimmed)
    }

    private fun detectPeriod(text: String): ReadingPeriod = when {
        text.contains("صائم") || text.contains("صايم") -> ReadingPeriod.FASTING
        text.contains("قبل الإفطار") || text.contains("قبل الفطور") -> ReadingPeriod.BEFORE_BREAKFAST
        text.contains("بعد الإفطار") || text.contains("بعد الفطور") -> ReadingPeriod.AFTER_BREAKFAST
        text.contains("قبل الغداء") || text.contains("قبل الغدا") -> ReadingPeriod.BEFORE_LUNCH
        text.contains("بعد الغداء") || text.contains("بعد الغدا") -> ReadingPeriod.AFTER_LUNCH
        text.contains("قبل العشاء") || text.contains("قبل العشا") -> ReadingPeriod.BEFORE_DINNER
        text.contains("بعد العشاء") || text.contains("بعد العشا") -> ReadingPeriod.AFTER_DINNER
        text.contains("قبل النوم") || text.contains("النوم") -> ReadingPeriod.BEFORE_SLEEP
        text.contains("فاطر") || text.contains("بعد الأكل") -> ReadingPeriod.POST_MEAL
        else -> ReadingPeriod.RANDOM
    }
}

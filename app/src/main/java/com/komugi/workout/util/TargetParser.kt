package com.komugi.workout.util

/**
 * 從菜單的建議文字中解析數值，例如：
 * - targetSets "3–4"   -> 3
 * - targetReps "8–10"  -> 8
 * - targetReps "30 秒" -> duration 30
 * - equipment  "10kg×2" -> 10
 */
object TargetParser {

    private val startNumber = Regex("^(\\d+(?:\\.\\d+)?)")

    fun firstNumberAtStart(text: String?): Double? =
        text?.trim()?.let { startNumber.find(it)?.groupValues?.get(1)?.toDoubleOrNull() }

    private val weight = Regex("""(\d+(?:\.\d+)?)(?:\s*[–—~～至-]\s*\d+(?:\.\d+)?)?\s*(?:kg|公斤)""", RegexOption.IGNORE_CASE)

    fun kgFromEquipment(text: String?): Double? {
        if (text == null || text.contains("帶")) return null
        return weight.find(text)?.groupValues?.get(1)?.toDoubleOrNull()
    }

    fun seconds(text: String?): Int? {
        if (text == null || text.contains("每點")) return null
        return if (text.contains("秒") || text.contains("sec", true)) firstNumberAtStart(text)?.toInt() else null
    }

    private val restRange = Regex("""(\d+)(?:\s*[-–—~～至]\s*\d+)?\s*(分)?""")

    /** 「60–90s」「2–3 分」取下限。「0」代表直上，不套用最短秒數。 */
    fun restSeconds(text: String?, minimum: Int = 10): Int? {
        val match = restRange.find(text ?: "") ?: return null
        val amount = match.groupValues[1].toIntOrNull() ?: return null
        if (amount == 0) return 0
        val multiplier = if (match.groups[2] != null) 60 else 1
        return (amount.coerceAtMost(600) * multiplier).coerceIn(minimum, 600)
    }

    /** 菜單顯示用：已有單位的不重複加；"0" 表示動作間不停。 */
    fun displaySets(text: String): String =
        text.takeIf { it.isNotBlank() }?.let {
            if (it.any(Char::isDigit)) "$it 組" else it
        } ?: text

    fun displayReps(text: String): String =
        text.takeIf { it.isNotBlank() }?.let {
            if (it.contains("下") || it.contains("秒") ||
                it.contains("力竭") || it.contains("邊") || it.contains("步") || it.contains("公尺") || it.contains("腿") || it.contains("sec", true)
            ) {
                it
            } else {
                "$it 下"
            }
        } ?: text

    fun displayRest(text: String): String =
        text.takeIf { it.isNotBlank() }?.let {
            if (it == "0") "直上" else "休 $it"
        } ?: text
}

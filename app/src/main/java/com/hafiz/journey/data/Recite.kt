package com.hafiz.journey.data

/**
 * التسميع الذكي: يقارن ما قرأه الطفل (بعد تحويل صوته إلى نص) بكلمات الآية.
 * يكشف الكلمات المنسية أو الخاطئة فقط، ولا يحكم على التجويد أو النطق.
 */
data class ReciteResult(
    val words: List<String>,       // كلمات الآية كما في المصحف
    val matched: List<Boolean>,    // هل قرأ الطفل كل كلمة
    val heard: String,             // ما سمعه الهاتف
) {
    val score: Float get() = if (words.isEmpty()) 0f else matched.count { it }.toFloat() / words.size
    val percent: Int get() = (score * 100).toInt()
    val stars: Int get() = when {
        score >= 0.9f -> 3
        score >= 0.7f -> 1
        else -> 0
    }
}

object Recite {

    /** توحيد الكتابة: حذف التشكيل وتوحيد أشكال الألف والياء والتاء المربوطة */
    fun norm(s: String): String {
        val sb = StringBuilder()
        for (c in Quran.plain(s)) {
            val m = when (c) {
                'ٱ', 'أ', 'إ', 'آ' -> 'ا'
                'ى', 'ئ' -> 'ي'
                'ة' -> 'ه'
                'ؤ' -> 'و'
                else -> c
            }
            if (m in 'ء'..'ي') sb.append(m)
        }
        return sb.toString()
    }

    private fun distance(a: String, b: String): Int {
        val prev = IntArray(b.length + 1) { it }
        val cur = IntArray(b.length + 1)
        for (i in 1..a.length) {
            cur[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                cur[j] = minOf(cur[j - 1] + 1, prev[j] + 1, prev[j - 1] + cost)
            }
            System.arraycopy(cur, 0, prev, 0, cur.size)
        }
        return prev[b.length]
    }

    /** تشابه الكلمتين مع تسامح بسيط لاختلاف الرسم العثماني عن الإملاء الحديث */
    fun similar(expected: String, heard: String): Boolean {
        val a = norm(expected)
        val b = norm(heard)
        if (a.isEmpty() || b.isEmpty()) return false
        if (a == b) return true
        // "و" أو "ف" أو "ب" الملتصقة قد تُكتب منفصلة في التعرّف
        if (a.length > 2 && (a.drop(1) == b || b.drop(1) == a)) return true
        val d = distance(a, b)
        val m = maxOf(a.length, b.length)
        // الكلمات القصيرة (٣ أحرف فأقل) تتطلب تطابقاً تاماً، وإلا قُبلت "مع" بدل "من"
        return if (m <= 3) false else 1f - d.toFloat() / m >= 0.7f
    }

    /** محاذاة كلمات الآية مع ما سُمع (أطول تسلسل مشترك مع التسامح) */
    fun compare(ayahWords: List<String>, heard: String): ReciteResult {
        val h = heard.split(Regex("\\s+")).filter { norm(it).isNotEmpty() }
        val n = ayahWords.size
        val m = h.size
        val dp = Array(n + 1) { IntArray(m + 1) }
        for (i in n - 1 downTo 0) for (j in m - 1 downTo 0) {
            dp[i][j] = if (similar(ayahWords[i], h[j])) dp[i + 1][j + 1] + 1 else maxOf(dp[i + 1][j], dp[i][j + 1])
        }
        val matched = BooleanArray(n)
        var i = 0
        var j = 0
        while (i < n && j < m) {
            when {
                similar(ayahWords[i], h[j]) && dp[i][j] == dp[i + 1][j + 1] + 1 -> { matched[i] = true; i++; j++ }
                dp[i + 1][j] >= dp[i][j + 1] -> i++
                else -> j++
            }
        }
        return ReciteResult(ayahWords, matched.toList(), heard)
    }

    /** يختار أفضل نتيجة من اقتراحات التعرّف على الكلام */
    fun best(ayahWords: List<String>, candidates: List<String>): ReciteResult? =
        candidates.map { compare(ayahWords, it) }.maxByOrNull { it.score }
}

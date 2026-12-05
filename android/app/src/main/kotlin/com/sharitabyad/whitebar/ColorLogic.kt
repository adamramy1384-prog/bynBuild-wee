package com.sharitabyad.whitebar

/** منطق اختيار اللون. لا يعتمد على Android حتى يسهل اختباره. */
object ColorLogic {
    const val TO_BLACK = 0.62
    const val TO_WHITE = 0.45

    /** سطوع اللون بين 0 (أسود) و1 (أبيض). */
    fun luminance(argb: Int): Double {
        val r = (argb shr 16) and 0xFF
        val g = (argb shr 8) and 0xFF
        val b = argb and 0xFF
        return (0.2126 * r + 0.7152 * g + 0.0722 * b) / 255.0
    }

    /** الوسيط أقل تأثراً بالأيقونات والنصوص من المتوسط. */
    fun median(values: List<Double>): Double? {
        if (values.isEmpty()) return null
        val s = values.sorted()
        val mid = s.size / 2
        return if (s.size % 2 == 1) s[mid] else (s[mid - 1] + s[mid]) / 2
    }

    /** هامش بين الحدين يمنع الوميض على الألوان المتوسطة. */
    fun shouldBeBlack(samples: List<Int>, currentlyBlack: Boolean): Boolean {
        val m = median(samples.map { luminance(it) }) ?: return currentlyBlack
        return if (currentlyBlack) m > TO_WHITE else m >= TO_BLACK
    }

    /** نقاط القياس أعلى وأسفل الشريط، دون الشريط نفسه. */
    fun samplePoints(
        left: Int, top: Int, width: Int, height: Int, gap: Int,
        screenWidth: Int, screenHeight: Int, columns: Int = 24,
    ): List<Pair<Int, Int>> {
        if (width <= 0 || height <= 0 || columns <= 0) return emptyList()
        val rows = listOf(top - gap * 2, top - gap, top + height + gap)
        return rows.filter { it in 0 until screenHeight }.flatMap { y ->
            (0 until columns).map { i -> left + (width * (2 * i + 1)) / (2 * columns) to y }
        }.filter { it.first in 0 until screenWidth }
    }
}

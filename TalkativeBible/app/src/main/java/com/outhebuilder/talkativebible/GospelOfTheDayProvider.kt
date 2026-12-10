package com.outhebuilder.talkativebible

import android.content.Context
import java.util.Calendar

enum class LiturgicalYearCycle(val label: String, val primaryGospel: String) {
    YEAR_A("Year A", "Matthew"),
    YEAR_B("Year B", "Mark"),
    YEAR_C("Year C", "Luke")
}

private data class GospelReadingSpec(
    val book: String,
    val chapter: Int,
    val startVerse: Int,
    val endVerse: Int
)

data class GospelOfTheDay(
    val cycle: LiturgicalYearCycle,
    val reference: String,
    val spokenText: String,
    val displayVerses: List<BibleVerse>
)

object GospelOfTheDayProvider {

    fun cycleForDate(calendar: Calendar = Calendar.getInstance()): LiturgicalYearCycle {
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH)
        val liturgicalYear = if (month == Calendar.DECEMBER) year + 1 else year

        return when (Math.floorMod(liturgicalYear, 3)) {
            1 -> LiturgicalYearCycle.YEAR_A
            2 -> LiturgicalYearCycle.YEAR_B
            else -> LiturgicalYearCycle.YEAR_C
        }
    }

    fun getTodayGospel(
        context: Context,
        calendar: Calendar = Calendar.getInstance()
    ): GospelOfTheDay {
        val cycle = cycleForDate(calendar)
        val dayOfYear = calendar.get(Calendar.DAY_OF_YEAR).coerceAtLeast(1)
        val spec = readingSpecFor(cycle, dayOfYear)

        val chapter = BibleRepository.getChapter(context, spec.book, spec.chapter)
        val verses = chapter?.verses
            ?.filter { it.number in spec.startVerse..spec.endVerse }
            .orEmpty()

        val ref = if (spec.startVerse == spec.endVerse) {
            "${spec.book} ${spec.chapter}:${spec.startVerse}"
        } else {
            "${spec.book} ${spec.chapter}:${spec.startVerse}-${spec.endVerse}"
        }

        val text = if (verses.isNotEmpty()) {
            verses.joinToString(" ") { it.text }
        } else {
            "Gospel of the Day (${cycle.label}): $ref."
        }

        return GospelOfTheDay(
            cycle = cycle,
            reference = ref,
            spokenText = "${cycle.label} — $ref. $text",
            displayVerses = verses
        )
    }

    private fun readingSpecFor(cycle: LiturgicalYearCycle, dayOfYear: Int): GospelReadingSpec {
        val pool: List<GospelReadingSpec> = when (cycle) {
            LiturgicalYearCycle.YEAR_A -> listOf(
                GospelReadingSpec("Matthew", 5, 1, 12),
                GospelReadingSpec("Matthew", 6, 9, 15),
                GospelReadingSpec("Matthew", 7, 7, 12),
                GospelReadingSpec("Matthew", 11, 28, 30),
                GospelReadingSpec("Matthew", 28, 16, 20)
            )
            LiturgicalYearCycle.YEAR_B -> listOf(
                GospelReadingSpec("Mark", 1, 14, 20),
                GospelReadingSpec("Mark", 4, 35, 41),
                GospelReadingSpec("Mark", 10, 13, 16),
                GospelReadingSpec("Mark", 12, 28, 34),
                GospelReadingSpec("Mark", 16, 15, 18)
            )
            LiturgicalYearCycle.YEAR_C -> listOf(
                GospelReadingSpec("Luke", 1, 46, 55),
                GospelReadingSpec("Luke", 4, 16, 21),
                GospelReadingSpec("Luke", 10, 25, 37),
                GospelReadingSpec("Luke", 15, 11, 24),
                GospelReadingSpec("Luke", 24, 28, 35)
            )
        }
        return pool[(dayOfYear - 1) % pool.size]
    }
}

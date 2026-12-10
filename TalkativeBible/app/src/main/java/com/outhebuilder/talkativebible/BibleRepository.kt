package com.outhebuilder.talkativebible

import android.content.Context
import org.json.JSONObject

data class BibleVerse(
    val number: Int,
    val text: String
)

data class BibleChapter(
    val number: Int,
    val verses: List<BibleVerse>
)

data class BibleBook(
    val name: String,
    val chapters: List<BibleChapter>
)

data class ScripturePassage(
    val reference: String,
    val spokenText: String
)

object BibleRepository {

    @Volatile
    private var cachedBooks: List<BibleBook>? = null

    fun getBooks(context: Context): List<BibleBook> {
        cachedBooks?.let { return it }

        synchronized(this) {
            cachedBooks?.let { return it }

            val jsonString = context.assets
                .open("bible_public_domain.json")
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }

            val root = JSONObject(jsonString)
            val booksArray = root.optJSONArray("books")
            val parsedBooks = mutableListOf<BibleBook>()

            if (booksArray != null) {
                for (b in 0 until booksArray.length()) {
                    val bookObj = booksArray.getJSONObject(b)
                    val bookName = bookObj.optString("name", "Book ${b + 1}")
                    val chaptersArray = bookObj.optJSONArray("chapters")
                    val parsedChapters = mutableListOf<BibleChapter>()

                    if (chaptersArray != null) {
                        for (c in 0 until chaptersArray.length()) {
                            val chapObj = chaptersArray.getJSONObject(c)
                            val chapNum = chapObj.optInt("chapter", c + 1)
                            val versesArray = chapObj.optJSONArray("verses")
                            val parsedVerses = mutableListOf<BibleVerse>()

                            if (versesArray != null) {
                                for (v in 0 until versesArray.length()) {
                                    val verseObj = versesArray.getJSONObject(v)
                                    val verseNum = verseObj.optInt("verse", v + 1)
                                    val verseText = verseObj.optString("text", "").trim()
                                    if (verseText.isNotEmpty()) {
                                        parsedVerses.add(BibleVerse(verseNum, verseText))
                                    }
                                }
                            }
                            parsedChapters.add(BibleChapter(chapNum, parsedVerses))
                        }
                    }
                    parsedBooks.add(BibleBook(bookName, parsedChapters))
                }
            }

            cachedBooks = parsedBooks
            return parsedBooks
        }
    }

    fun getChapter(context: Context, bookName: String, chapterNumber: Int): BibleChapter? {
        return getBooks(context)
            .firstOrNull { it.name.equals(bookName, ignoreCase = true) }
            ?.chapters
            ?.firstOrNull { it.number == chapterNumber }
    }

    fun getPassage(
        context: Context,
        bookName: String,
        chapterNumber: Int,
        startVerse: Int,
        endVerse: Int
    ): ScripturePassage {
        val chapter = getChapter(context, bookName, chapterNumber)
            ?: return ScripturePassage(
                reference = "$bookName $chapterNumber:$startVerse-$endVerse",
                spokenText = "Passage $bookName chapter $chapterNumber, verses $startVerse to $endVerse."
            )

        val selected = chapter.verses.filter { it.number in startVerse..endVerse }
        val ref = if (startVerse == endVerse) {
            "$bookName $chapterNumber:$startVerse"
        } else {
            "$bookName $chapterNumber:$startVerse-$endVerse"
        }

        val body = if (selected.isNotEmpty()) {
            selected.joinToString(" ") { it.text }
        } else {
            chapter.verses.joinToString(" ") { it.text }
        }

        return ScripturePassage(
            reference = ref,
            spokenText = "$ref. $body"
        )
    }
}

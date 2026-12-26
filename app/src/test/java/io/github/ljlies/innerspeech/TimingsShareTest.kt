// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innerspeech

import io.github.ljlies.innerspeech.ai.Compare
import io.github.ljlies.innerspeech.ai.NotePrompt
import io.github.ljlies.innerspeech.ai.Processor
import io.github.ljlies.innerspeech.ai.Timings
import io.github.ljlies.innerspeech.ai.Timings.About
import io.github.ljlies.innerspeech.ai.Timings.Entry
import io.github.ljlies.innerspeech.ai.Timings.Kind
import io.github.ljlies.innerspeech.ai.TimingsShare
import io.github.ljlies.innerspeech.ai.TimingsShare.Choice
import io.github.ljlies.innerspeech.data.Note
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class) // for org.json
class TimingsShareTest {
    private val notes = listOf(
        Note(id = 1, created = 0, title = "Dentist", category = "Health"),
        Note(id = 2, created = 0, title = "Logs", category = "App coding"),
        Note(id = 3, created = 0, transcript = "not written yet"),
    )

    private fun words(at: Long, about: About?, kind: Kind = Kind.ACTIONS) =
        Entry(at, kind, 1000, chars = 6, sent = "secret$at", answer = "reply$at", about = about)

    private val load = Entry(1, Kind.LOAD, 4000, answer = "cache made")
    private val dentist = words(2, About(listOf(1)))
    private val logs = words(3, About(listOf(2)))
    private val untidied = words(4, About(listOf(3)))
    private val deleted = words(5, About(listOf(9)))
    private val askBoth = words(7, About(listOf(1, 2), question = 70), Kind.ASK)
    private val askLogs = words(8, About(listOf(2), question = 80), Kind.ASK)
    private val keywords = words(9, About(question = 70), Kind.KEYWORDS)
    private val all = listOf(load, dentist, logs, untidied, deleted, askBoth, askLogs, keywords)

    private fun chosen(choice: Choice) = TimingsShare.chosen(all, notes, choice)

    @Test
    fun everythingUnlessLeftOut() = assertEquals(all, chosen(Choice()))

    @Test
    fun aCategoryLeftOutTakesWhatMayBeOfItAlong() {
        assertEquals(listOf(load, logs, askLogs), chosen(Choice().withCategory("health", included = false)))
    }

    @Test
    fun aNoteUntickedTakesTheQuestionsAnsweredFromIt() {
        val left = chosen(Choice(picked = mapOf("n1" to false)))
        assertEquals(all - setOf(dentist, askBoth, keywords), left)
    }

    @Test
    fun tickingByHandCountsMoreThanTheCategory() {
        val choice = Choice(leftOut = setOf("Health"), picked = mapOf("n1" to true))
        assertEquals(listOf(load, dentist, logs, askLogs), chosen(choice))
        // but not when the category is left out after it
        assertEquals(listOf(load, logs, askLogs), chosen(Choice(picked = mapOf("n1" to true)).withCategory("Health", false)))
    }

    @Test
    fun onlyTheLatestSteps() {
        assertEquals(listOf(askBoth, askLogs, keywords), chosen(Choice(last = 3)))
        // The latest steps of the log, then those left out taken from them
        assertEquals(listOf(askLogs), chosen(Choice(last = 3, leftOut = setOf("Health"))))
        assertEquals(listOf("q70", "q80"), TimingsShare.groups(all, notes, Choice(last = 3)).map { it.key })
    }

    @Test
    fun puttingACategoryBack() {
        assertEquals(Choice(), Choice(leftOut = setOf("Health")).withCategory("health", included = true))
    }

    @Test
    fun onlyNumbersHasNoWords() {
        val text = TimingsShare.text(all, notes, Choice(words = false))
        assertFalse(text, "secret" in text || "reply" in text)
        assertTrue(text, "cache made" in text)
        assertTrue(text, "ACTIONS  1000 ms  sent 7 characters  got 6 characters" in text)
        assertTrue("secret2" in TimingsShare.text(all, notes, Choice(words = true)))
    }

    @Test
    fun startsWithTheVersionsAndThePhone() {
        org.robolectric.shadows.ShadowBuild.setManufacturer("maker")
        org.robolectric.shadows.ShadowBuild.setModel("Phone 1")
        val start = "Inner Speech ${BuildConfig.VERSION_NAME}\nAndroid ${android.os.Build.VERSION.RELEASE}\n"
        for (words in listOf(false, true)) {
            val text = TimingsShare.text(all, notes, Choice(words = words))
            assertTrue(text, text.startsWith(start + "Maker Phone 1\n\n"))
        }
        // Some phones' model already names the maker
        org.robolectric.shadows.ShadowBuild.setModel("MAKER Phone 1")
        assertEquals(start + "MAKER Phone 1", TimingsShare.header())
    }

    @Test
    fun categoriesLeftOutAreNotNamedInOtherNotesRequests() {
        val request = NotePrompt.user("My health, Health", listOf("Health", "Work, home", "Healthy food"), "English")
        val e = Entry(1, Kind.TIDY, 1, sent = request, answer = "", about = About(listOf(2)))
        val text = TimingsShare.text(listOf(e), notes, Choice(words = true, leftOut = setOf("health")))
        assertTrue(text, "Existing categories: Work, home, Healthy food\n" in text)
        assertTrue(text, text.contains("My health, Health"))
        assertEquals("Existing categories: Healthy food", NotePrompt.withoutCategories(request, setOf("Health", "Work, home")).lines().first())
    }

    @Test
    fun ticksLastAsLongAsTheLogMentionsTheNote() {
        val choice = Choice(picked = mapOf("n1" to false, "n5" to false, "q70" to true))
        assertEquals(mapOf("n1" to false, "q70" to true), choice.forLog(listOf(askBoth)).picked)
    }

    @Test
    fun sharedAsAFileOthersCanRead() {
        val app = org.robolectric.RuntimeEnvironment.getApplication()
        val activity = org.robolectric.Robolectric.buildActivity(android.app.Activity::class.java).get()
        io.github.ljlies.innerspeech.ui.shareFile(activity, "the log, perché no")
        val chooser = org.robolectric.Shadows.shadowOf(activity).nextStartedActivity
        @Suppress("DEPRECATION")
        val send = chooser.getParcelableExtra<android.content.Intent>(android.content.Intent.EXTRA_INTENT)!!
        val uri = send.clipData!!.getItemAt(0).uri
        assertEquals("content", uri.scheme)
        assertTrue(uri.lastPathSegment!!.endsWith(".txt"))
        assertTrue(send.flags and android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
        assertEquals("the log, perché no", app.contentResolver.openInputStream(uri)!!.use { it.reader().readText() })
    }

    @Test
    fun choiceIsKept() {
        val choice = Choice(true, setOf("Health", "Dreams"), mapOf("n1" to true, "q70" to false), last = 20)
        assertEquals(choice, Choice.fromJson(choice.toJson()))
    }

    @Test
    fun aboutIsKept() {
        assertEquals(all, Timings.fromJson(Timings.toJson(all)))
        val asked = listOf(
            Compare.Asked("s", "p", Kind.ASK, "p", "a", Processor.GPU, About(listOf(1, 2), 70)),
            Compare.Asked("s", "p", Kind.OTHER, "p", "a", Processor.GPU),
        )
        assertEquals(asked, Compare.fromJson(Compare.toJson(asked)))
    }

    @Test
    fun aboutReachesWhatIsRecordedDeepInside() = runBlocking<Unit> {
        Timings.clear()
        Timings.about(About(listOf(7))) {
            coroutineScope {
                launch(Dispatchers.Default) {
                    withContext(Dispatchers.IO) { Timings.record(Kind.ACTIONS, 0) }
                    Timings.record(Kind.PRIME, 0)
                }
            }
            assertEquals(About(listOf(7)), Timings.currentAbout)
        }
        Timings.record(Kind.TIDY, 0)
        assertNull(Timings.currentAbout)
        assertEquals(listOf(About(listOf(7)), null, null), Timings.entries.value.map { it.about })
        Timings.clear()
    }
}

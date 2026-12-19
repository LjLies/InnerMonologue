// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import android.database.sqlite.SQLiteOpenHelper
import androidx.core.database.sqlite.transaction
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * The notes, in SQLite, with a full-text index (FTS4) over title, text, transcript, category and
 * tags. [notes] always holds every note, newest first; it's reloaded after each change.
 * Thread-safe: every method may be called from any thread.
 */
class NoteStore(context: Context, name: String? = "notes.db") {
    private val helper = Helper(context.applicationContext, name)
    private val lock = Any()
    private val _notes = MutableStateFlow<List<Note>>(emptyList())
    val notes: StateFlow<List<Note>> = _notes.asStateFlow()
    private val _todos = MutableStateFlow<List<Todo>>(emptyList())

    /** Every to-do, newest first. */
    val todos: StateFlow<List<Todo>> = _todos.asStateFlow()
    private val _reminders = MutableStateFlow<List<Reminder>>(emptyList())

    /** Every reminder, soonest first. */
    val reminders: StateFlow<List<Reminder>> = _reminders.asStateFlow()

    // Suggestions stay available on the note and in backups, never in the agenda or alarms.
    private val _activeReminders = MutableStateFlow<List<Reminder>>(emptyList())
    val activeReminders = _activeReminders.asStateFlow()
    private val _activeTodos = MutableStateFlow<List<Todo>>(emptyList())
    val activeTodos = _activeTodos.asStateFlow()

    /** Where the recordings are kept. */
    val audioDir: File = File(context.applicationContext.filesDir, "audio").apply { mkdirs() }

    init {
        reload()
    }

    fun audioFile(note: Note): File? = note.audio?.let { File(audioDir, it) }

    fun get(id: Long): Note? = synchronized(lock) {
        helper.readableDatabase.query("notes", null, "id = ?", arrayOf(id.toString()), null, null, null).use {
            if (it.moveToFirst()) it.toNote() else null
        }
    }

    /** Adds [note] (its id is ignored) and returns the new id. */
    fun add(note: Note): Long {
        val id = synchronized(lock) {
            helper.writableDatabase.transaction {
                val id = insertOrThrow("notes", null, note.values())
                index(this, note.copy(id = id))
                id
            }
        }
        reload()
        return id
    }

    /** Changes note [id] with [change]; returns the new note, or null if there's no such note. */
    fun update(id: Long, change: (Note) -> Note): Note? {
        val updated = synchronized(lock) {
            val old = get(id) ?: return null
            val new = change(old).copy(id = id)
            helper.writableDatabase.transaction {
                update("notes", new.values(), "id = ?", arrayOf(id.toString()))
                index(this, new)
            }
            new
        }
        reload()
        return updated
    }

    /**
     * Deletes the note, its recording, its to-dos and reminders. What it crossed off stays
     * crossed off.
     */
    fun delete(id: Long) {
        synchronized(lock) {
            get(id)?.let { audioFile(it)?.delete() }
            helper.writableDatabase.transaction {
                val arg = arrayOf(id.toString())
                delete("notes", "id = ?", arg)
                delete("notes_fts", "docid = ?", arg)
                delete("vectors", "note_id = ?", arg)
                delete("todos", "note_id = ?", arg)
                delete("reminders", "note_id = ?", arg)
                execSQL("UPDATE todos SET done_by = NULL WHERE done_by = ?", arg)
                execSQL("UPDATE reminders SET done_by = NULL WHERE done_by = ?", arg)
            }
            vectorCache?.remove(id)
        }
        reload()
    }

    /** The oldest note at [stage], if any. */
    fun firstAt(stage: Stage): Note? = notes.value.lastOrNull { it.stage == stage }

    /** Ids of the notes matching [query] (every word, as a prefix), newest first. */
    fun search(query: String): List<Long> {
        val match = ftsQuery(query) ?: return notes.value.map { it.id }
        return synchronized(lock) {
            try {
                helper.readableDatabase.rawQuery(
                    "SELECT docid FROM notes_fts WHERE notes_fts MATCH ? ORDER BY docid DESC", arrayOf(match),
                ).use { c -> buildList { while (c.moveToNext()) add(c.getLong(0)) } }
            } catch (e: SQLiteException) {
                emptyList()
            }
        }
    }

    /**
     * For a query of several words, like a spoken sentence ("find the note where I talked about
     * the dentist"), the notes containing only some of them, best first: each word counts more
     * the fewer notes have it, and filler words ([STOPWORDS]) and words most notes have don't
     * count. Notes with every word ([search]) are left out. Empty for a query of fewer than
     * [minWords] words.
     */
    fun searchSome(query: String, minWords: Int = MIN_WORDS_FOR_SOME): List<Long> {
        val all = words(query)
        if (all.size < minWords) return emptyList()
        val content = all.filter { it !in STOPWORDS && (it.length >= 3 || it.any(Char::isDigit)) }.distinct()
        val total = notes.value.size
        val every = search(query).toSet()
        val score = HashMap<Long, Double>()
        for (word in content) {
            val ids = search(word)
            if (ids.isEmpty() || (total >= 4 && ids.size * 2 > total)) continue
            val weight = Math.log(1.0 + total.toDouble() / ids.size)
            for (id in ids) if (id !in every) score[id] = (score[id] ?: 0.0) + weight
        }
        val best = score.values.maxOrNull() ?: return emptyList()
        return score.entries.filter { it.value >= best / 2 }
            .sortedWith(compareByDescending<Map.Entry<Long, Double>> { it.value }.thenByDescending { it.key })
            .take(MAX_SOME).map { it.key }
    }

    /**
     * Search by meaning: the vectors of the notes' text ([Note.searchText]), made by the search
     * model, with a key telling which text and model each was made from.
     */
    private var vectorCache: MutableMap<Long, Pair<String, FloatArray>>? = null

    private fun vectorMap(): MutableMap<Long, Pair<String, FloatArray>> = synchronized(lock) {
        vectorCache ?: helper.readableDatabase.query("vectors", null, null, null, null, null, null).use { c ->
            val map = HashMap<Long, Pair<String, FloatArray>>()
            while (c.moveToNext()) map[c.getLong(0)] = c.getString(1) to blobToFloats(c.getBlob(2))
            map
        }.also { vectorCache = it }
    }

    /** The vectors made with [key], by note id. */
    fun vectors(key: (Note) -> String): Map<Long, FloatArray> {
        val map = vectorMap()
        return notes.value.mapNotNull { n -> map[n.id]?.takeIf { it.first == key(n) }?.let { n.id to it.second } }.toMap()
    }

    /** The notes whose vector is missing or was made from other text or another model ([key]). */
    fun needingVectors(key: (Note) -> String): List<Note> {
        val map = vectorMap()
        return notes.value.filter { n -> n.stage == Stage.DONE && n.searchText.isNotBlank() && map[n.id]?.first != key(n) }
    }

    fun setVector(id: Long, key: String, vector: FloatArray) {
        synchronized(lock) {
            if (get(id) == null) return
            helper.writableDatabase.insertWithOnConflict(
                "vectors", null,
                ContentValues().apply {
                    put("note_id", id)
                    put("key", key)
                    put("vec", floatsToBlob(vector))
                },
                SQLiteDatabase.CONFLICT_REPLACE,
            )
            vectorMap()[id] = key to vector
        }
    }

    fun addTodo(noteId: Long, text: String, created: Long = System.currentTimeMillis()): Long =
        insertTodo(Todo(0, noteId, text, created))

    /** Adds [todo] as it is (its id is ignored), as when importing. */
    fun insertTodo(todo: Todo): Long = write {
        insertOrThrow("todos", null, ContentValues().apply {
            put("note_id", todo.noteId)
            put("text", todo.text)
            put("created", todo.created)
            todo.done?.let { put("done", it) }
            todo.doneBy?.let { put("done_by", it) }
        })
    }

    /** Adds [r] as it is (its id is ignored), as when importing. */
    fun insertReminder(r: Reminder): Long = write {
        insertOrThrow("reminders", null, ContentValues().apply {
            put("note_id", r.noteId)
            put("text", r.text)
            put("at", r.at)
            put("said", r.said)
            put("state", r.state.name)
            r.doneBy?.let { put("done_by", it) }
        })
    }

    /** Crosses the to-do off (by voice note [by], if one did it) or opens it again. */
    fun setTodoDone(id: Long, done: Boolean, by: Long? = null) = write {
        update("todos", ContentValues().apply {
            if (done) put("done", System.currentTimeMillis()) else putNull("done")
            if (done && by != null) put("done_by", by) else putNull("done_by")
        }, "id = ?", arrayOf(id.toString()))
    }

    /** Compare the original text so a late answer cannot overwrite an edit or restore a swipe. */
    fun refineText(item: Doable, text: String) = write {
        val table = if (item is Todo) "todos" else "reminders"
        update(table, ContentValues().apply { put("text", text) }, "id = ? AND text = ?",
            arrayOf(item.id.toString(), item.text))
    }

    fun setTodoText(id: Long, text: String) = write {
        update("todos", ContentValues().apply { put("text", text) }, "id = ?", arrayOf(id.toString()))
    }

    fun deleteTodo(id: Long) = write { delete("todos", "id = ?", arrayOf(id.toString())) }

    fun addReminder(noteId: Long, text: String, at: Long, said: String, state: Reminder.State = Reminder.State.PENDING): Long =
        insertReminder(Reminder(0, noteId, text, at, said, state))

    fun reminder(id: Long): Reminder? = reminders.value.firstOrNull { it.id == id }

    /** Sets the reminder's time (and makes it wait for it again). */
    fun setReminderTime(id: Long, at: Long) = write {
        update("reminders", ContentValues().apply {
            put("at", at)
            put("state", Reminder.State.PENDING.name)
            putNull("done_by")
        }, "id = ?", arrayOf(id.toString()))
    }

    fun setReminderState(id: Long, state: Reminder.State, by: Long? = null) = write {
        update("reminders", ContentValues().apply {
            put("state", state.name)
            if (state == Reminder.State.DONE && by != null) put("done_by", by) else putNull("done_by")
        }, "id = ?", arrayOf(id.toString()))
    }

    fun deleteReminder(id: Long) = write { delete("reminders", "id = ?", arrayOf(id.toString())) }

    /** Opens again what voice note [noteId] crossed off. */
    fun undoCrossings(noteId: Long) = write {
        val arg = arrayOf(noteId.toString())
        execSQL("UPDATE todos SET done = NULL, done_by = NULL WHERE done_by = ?", arg)
        // A reminder whose time is still to come waits again; one that rang is ringing again
        execSQL(
            "UPDATE reminders SET done_by = NULL, state = CASE WHEN at > ? THEN 'PENDING' ELSE 'RINGING' END WHERE done_by = ?",
            arrayOf(System.currentTimeMillis().toString(), noteId.toString()),
        )
    }

    /**
     * Forgets everything the language model understood from note [noteId]: its to-dos and
     * reminders go, what it crossed off is open again, and it's a plain note again.
     */
    fun clearActions(noteId: Long) = actionTransaction {
        clearItems(noteId)
        update(noteId) { it.copy(kind = Kind.NOTE, choices = emptyList(), understood = true).counted(null, null) }
        Unit
    }

    fun dismissCard(noteId: Long): Boolean = synchronized(lock) {
        if (get(noteId)?.pinned != false) return false
        clearActions(noteId)
        true
    }

    /** Serialize a swipe with the final model result. Never publish a partial replacement. */
    fun <T> actionTransaction(block: () -> T): T = synchronized(lock) {
        val result = helper.writableDatabase.transaction { block() }
        reload()
        result
    }

    private fun clearItems(noteId: Long) {
        undoCrossings(noteId)
        write {
            val arg = arrayOf(noteId.toString())
            delete("todos", "note_id = ?", arg)
            delete("reminders", "note_id = ?", arg)
        }
    }

    /** Open to-dos and reminders not done, newest first: what a voice note can cross off. */
    fun openItems(): List<Doable> {
        val notes = notes.value.associateBy { it.id }
        val items = activeTodos.value.filter { it.done == null }.map { it to (notes[it.noteId]?.created ?: it.created) } +
            activeReminders.value.filter { it.open }.map { it to (notes[it.noteId]?.created ?: 0L) }
        return items.sortedByDescending { it.second }.map { it.first }
    }

    private fun <T> write(block: SQLiteDatabase.() -> T): T {
        val result = synchronized(lock) { helper.writableDatabase.transaction { block() } }
        reload()
        return result
    }

    /** The categories in use, the most used first. */
    fun categories(): List<String> = categoriesOf(notes.value)

    private fun reload() = synchronized(lock) {
        if (helper.readableDatabase.inTransaction()) return@synchronized
        val list = helper.readableDatabase.query("notes", null, null, null, null, null, "created DESC, id DESC").use { c ->
            buildList { while (c.moveToNext()) add(c.toNote()) }
        }
        val todos = helper.readableDatabase.query("todos", null, null, null, null, null, "created DESC, id DESC").use { c ->
            buildList {
                while (c.moveToNext()) add(
                    Todo(
                        id = c.getLong(0), noteId = c.getLong(1), text = c.getString(2), created = c.getLong(3),
                        done = if (c.isNull(4)) null else c.getLong(4), doneBy = if (c.isNull(5)) null else c.getLong(5),
                    ),
                )
            }
        }
        val reminders = helper.readableDatabase.query("reminders", null, null, null, null, null, "at, id").use { c ->
            buildList {
                while (c.moveToNext()) add(
                    Reminder(
                        id = c.getLong(0), noteId = c.getLong(1), text = c.getString(2), at = c.getLong(3),
                        said = c.getString(4) ?: "",
                        state = runCatching { Reminder.State.valueOf(c.getString(5)) }.getOrDefault(Reminder.State.PENDING),
                        doneBy = if (c.isNull(6)) null else c.getLong(6),
                    ),
                )
            }
        }
        _notes.value = list
        _todos.value = todos
        _reminders.value = reminders
        val pinned = list.filter { it.pinned }.mapTo(mutableSetOf()) { it.id }
        _activeTodos.value = todos.filter { it.noteId in pinned }
        _activeReminders.value = reminders.filter { it.noteId in pinned }
    }

    private fun index(db: SQLiteDatabase, note: Note) {
        db.delete("notes_fts", "docid = ?", arrayOf(note.id.toString()))
        db.insert("notes_fts", null, ContentValues().apply {
            put("docid", note.id)
            put("title", note.title)
            put("body", note.body)
            put("transcript", note.transcript)
            put("category", note.category)
            put("tags", note.tags.joinToString(" "))
        })
    }

    private fun Note.values() = ContentValues().apply {
        put("created", created)
        put("duration", durationMs)
        put("audio", audio)
        put("transcript", transcript)
        put("segments", Note.segmentsToJson(segments))
        put("title", title)
        put("body", body)
        put("category", category)
        put("tags", Note.tagsToJson(tags))
        put("stage", stage.name)
        put("tidied", if (tidied) 1 else 0)
        put("problem", problem)
        put("kind", kind.name)
        put("pinned", if (pinned) 1 else 0)
        put("expected_reminders", expectedReminders)
        put("expected_todos", expectedTodos)
        put("understood", if (understood) 1 else 0)
        put("choices", Note.tagsToJson(choices))
    }

    private fun Cursor.toNote(): Note {
        fun s(col: String) = getString(getColumnIndexOrThrow(col))
        fun l(col: String) = getLong(getColumnIndexOrThrow(col))
        return Note(
            id = l("id"),
            created = l("created"),
            durationMs = l("duration"),
            audio = s("audio"),
            transcript = s("transcript") ?: "",
            segments = Note.segmentsFromJson(s("segments")),
            title = s("title") ?: "",
            body = s("body") ?: "",
            category = s("category") ?: "",
            tags = Note.tagsFromJson(s("tags")),
            stage = runCatching { Stage.valueOf(s("stage")) }.getOrDefault(Stage.DONE),
            tidied = l("tidied") != 0L,
            problem = s("problem"),
            kind = runCatching { Kind.valueOf(s("kind")) }.getOrDefault(Kind.NOTE),
            pinned = l("pinned") != 0L,
            expectedReminders = l("expected_reminders").toInt(),
            expectedTodos = l("expected_todos").toInt(),
            understood = l("understood") != 0L,
            choices = Note.tagsFromJson(s("choices")),
        )
    }

    private class Helper(context: Context, name: String?) : SQLiteOpenHelper(context, name, null, 4) {
        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL(
                """CREATE TABLE notes (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    created INTEGER NOT NULL,
                    duration INTEGER NOT NULL DEFAULT 0,
                    audio TEXT,
                    transcript TEXT NOT NULL DEFAULT '',
                    segments TEXT,
                    title TEXT NOT NULL DEFAULT '',
                    body TEXT NOT NULL DEFAULT '',
                    category TEXT NOT NULL DEFAULT '',
                    tags TEXT,
                    stage TEXT NOT NULL,
                    tidied INTEGER NOT NULL DEFAULT 0,
                    problem TEXT,
                    kind TEXT NOT NULL DEFAULT 'NOTE',
                    understood INTEGER NOT NULL DEFAULT 0,
                    choices TEXT
                )""",
            )
            // unicode61 folds case and accents ("perché" finds "perche"); older SQLite builds
            // without it fall back to the default tokenizer
            val columns = "title, body, transcript, category, tags"
            try {
                db.execSQL("CREATE VIRTUAL TABLE notes_fts USING fts4($columns, tokenize=unicode61)")
            } catch (e: SQLiteException) {
                db.execSQL("CREATE VIRTUAL TABLE notes_fts USING fts4($columns)")
            }
            createVectors(db)
            createActions(db)
            addCardColumns(db)
        }

        private fun addCardColumns(db: SQLiteDatabase) {
            db.execSQL("ALTER TABLE notes ADD COLUMN pinned INTEGER NOT NULL DEFAULT 1")
            db.execSQL("ALTER TABLE notes ADD COLUMN expected_reminders INTEGER NOT NULL DEFAULT -1")
            db.execSQL("ALTER TABLE notes ADD COLUMN expected_todos INTEGER NOT NULL DEFAULT -1")
        }

        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
            if (oldVersion < 2) createVectors(db)
            if (oldVersion < 3) {
                db.execSQL("ALTER TABLE notes ADD COLUMN kind TEXT NOT NULL DEFAULT 'NOTE'")
                db.execSQL("ALTER TABLE notes ADD COLUMN understood INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE notes ADD COLUMN choices TEXT")
                // Notes from before: not looked at again ("tomorrow" was days ago)
                db.execSQL("UPDATE notes SET understood = 1")
                createActions(db)
            }
            if (oldVersion < 4) addCardColumns(db)
        }

        private fun createActions(db: SQLiteDatabase) {
            db.execSQL(
                """CREATE TABLE todos (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    note_id INTEGER NOT NULL,
                    text TEXT NOT NULL,
                    created INTEGER NOT NULL,
                    done INTEGER,
                    done_by INTEGER
                )""",
            )
            db.execSQL(
                """CREATE TABLE reminders (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    note_id INTEGER NOT NULL,
                    text TEXT NOT NULL,
                    at INTEGER NOT NULL,
                    said TEXT,
                    state TEXT NOT NULL,
                    done_by INTEGER
                )""",
            )
        }

        private fun createVectors(db: SQLiteDatabase) {
            db.execSQL("CREATE TABLE vectors (note_id INTEGER PRIMARY KEY, key TEXT NOT NULL, vec BLOB NOT NULL)")
        }
    }

    companion object {
        fun floatsToBlob(v: FloatArray): ByteArray =
            ByteBuffer.allocate(v.size * 4).order(ByteOrder.LITTLE_ENDIAN).apply { asFloatBuffer().put(v) }.array()

        fun blobToFloats(b: ByteArray): FloatArray {
            val fb = ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer()
            return FloatArray(fb.remaining()).also { fb.get(it) }
        }

        /** The words of [input], lowercase. */
        fun words(input: String): List<String> =
            Regex("[\\p{L}\\p{N}]+").findAll(input.lowercase()).map { it.value }.toList()

        /** An FTS4 MATCH expression requiring every word of [input] as a prefix, or null if it has none. */
        fun ftsQuery(input: String): String? {
            val words = words(input)
            return if (words.isEmpty()) null else words.joinToString(" ") { "$it*" }
        }

        private const val MIN_WORDS_FOR_SOME = 3
        private const val MAX_SOME = 20

        /** Words that say nothing about which note is meant, in English and Italian. */
        val STOPWORDS = setOf(
            "the", "and", "for", "with", "about", "that", "this", "these", "those", "what", "when", "where",
            "which", "who", "how", "did", "does", "was", "were", "been", "have", "has", "had", "from", "there",
            "find", "show", "note", "notes", "talked", "talk", "said", "say", "told", "tell", "something",
            "thing", "things", "some", "any", "can", "you", "your", "mine", "was", "one", "remember",
            "che", "chi", "cosa", "come", "quando", "dove", "quale", "quali", "quella", "quello", "quelle",
            "quelli", "questa", "questo", "del", "della", "dello", "dei", "degli", "delle", "dal", "dalla",
            "nel", "nella", "nei", "nelle", "sul", "sulla", "alla", "allo", "agli", "alle", "con", "per",
            "tra", "fra", "una", "uno", "non", "sono", "era", "ero", "ho", "hai", "abbiamo", "avevo",
            "aveva", "detto", "dicevo", "parlato", "parlavo", "nota", "note", "appunto", "trova",
            "trovami", "mostra", "mostrami", "cerca", "cercami", "qualcosa", "ricordi", "ricordo",
        )

        fun categoriesOf(notes: List<Note>): List<String> =
            notes.map { it.category.trim() }.filter { it.isNotEmpty() }
                .groupingBy { it }.eachCount().entries
                .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key.lowercase() })
                .map { it.key }
    }
}

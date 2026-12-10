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

    /** Deletes the note and its recording. */
    fun delete(id: Long) {
        synchronized(lock) {
            get(id)?.let { audioFile(it)?.delete() }
            helper.writableDatabase.transaction {
                delete("notes", "id = ?", arrayOf(id.toString()))
                delete("notes_fts", "docid = ?", arrayOf(id.toString()))
                delete("vectors", "note_id = ?", arrayOf(id.toString()))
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

    /** The categories in use, the most used first. */
    fun categories(): List<String> = categoriesOf(notes.value)

    private fun reload() {
        val list = synchronized(lock) {
            helper.readableDatabase.query("notes", null, null, null, null, null, "created DESC, id DESC").use { c ->
                buildList { while (c.moveToNext()) add(c.toNote()) }
            }
        }
        _notes.value = list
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
        )
    }

    private class Helper(context: Context, name: String?) : SQLiteOpenHelper(context, name, null, 2) {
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
                    problem TEXT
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
        }

        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
            if (oldVersion < 2) createVectors(db)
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

        /** An FTS4 MATCH expression requiring every word of [input] as a prefix, or null if it has none. */
        fun ftsQuery(input: String): String? {
            val words = Regex("[\\p{L}\\p{N}]+").findAll(input.lowercase()).map { it.value }.toList()
            return if (words.isEmpty()) null else words.joinToString(" ") { "$it*" }
        }

        fun categoriesOf(notes: List<Note>): List<String> =
            notes.map { it.category.trim() }.filter { it.isNotEmpty() }
                .groupingBy { it }.eachCount().entries
                .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key.lowercase() })
                .map { it.key }
    }
}

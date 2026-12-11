// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue.data

/** A to-do or a reminder: what a voice note can cross off. */
sealed interface Doable {
    val id: Long
    val noteId: Long
    val text: String

    /** Unique among to-dos and reminders. */
    val key: String
}

/** A thing to do, picked out of a note by the language model (or crossed off by voice). */
data class Todo(
    override val id: Long,
    override val noteId: Long,
    override val text: String,
    val created: Long,
    /** When it was crossed off, or null while it's open. */
    val done: Long? = null,
    /** The voice note that crossed it off, if one did (for Undo). */
    val doneBy: Long? = null,
) : Doable {
    override val key: String get() = "t$id"
}

/** A reminder that rings at [at]. */
data class Reminder(
    override val id: Long,
    override val noteId: Long,
    override val text: String,
    val at: Long,
    /** The words the time was worked out from ("tomorrow 11:00"). */
    val said: String = "",
    val state: State = State.PENDING,
    /** The voice note that said it was done, if one did. */
    val doneBy: Long? = null,
) : Doable {
    enum class State {
        /** Waiting for its time. */
        PENDING,

        /**
         * The assistant wasn't sure of the time (or it couldn't be read): it doesn't ring until
         * the person confirms or changes it.
         */
        CHECK,

        /** Rang; not done yet. */
        RINGING,

        DONE,
    }

    override val key: String get() = "r$id"
    val open: Boolean get() = state != State.DONE
}

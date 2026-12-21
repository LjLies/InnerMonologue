// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue.transcribe

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.speech.RecognitionService

/** A speech engine installed on the phone. */
data class EngineInfo(val kind: Kind, val component: ComponentName?, val label: String) {
    enum class Kind(val prefix: String) { OPEN_TRANSCRIBE("ot"), RECOGNIZER("rs") }

    /** How the choice is stored in the settings. */
    val id: String get() = kind.prefix + ":" + (component?.flattenToString() ?: DEFAULT)

    companion object {
        const val DEFAULT = "default"
    }
}

object Engines {
    /**
     * The engines on the phone: those of the suggested apps first, in [Suggestions.APPS]'s order,
     * then other Open Transcribe apps, then other Android speech services (Android 13+).
     */
    fun list(context: Context): List<EngineInfo> {
        val pm = context.packageManager
        val own = context.packageName
        fun query(action: String) = pm.queryIntentServices(Intent(action), PackageManager.GET_META_DATA)
            .map { it.serviceInfo }
            .filter { it.packageName != own && it.exported }
        val open = query(OpenTranscribeTranscriber.ACTION).map {
            EngineInfo(EngineInfo.Kind.OPEN_TRANSCRIBE, ComponentName(it.packageName, it.name), it.loadLabel(pm).toString())
        }
        val recognizers = if (Build.VERSION.SDK_INT < 33) emptyList() else {
            listOf(EngineInfo(EngineInfo.Kind.RECOGNIZER, null, "")) +
                query(RecognitionService.SERVICE_INTERFACE).map {
                    val app = it.applicationInfo.loadLabel(pm).toString()
                    val service = it.loadLabel(pm).toString()
                    EngineInfo(
                        EngineInfo.Kind.RECOGNIZER, ComponentName(it.packageName, it.name),
                        if (service.isBlank() || service == app) app else "$app: $service",
                    )
                }
        }
        val all = open.sortedBy { it.label.lowercase() } + recognizers
        val rank = { e: EngineInfo -> Suggestions.APPS.indexOfFirst { it.pkg == e.component?.packageName }.let { if (it < 0) Int.MAX_VALUE else it } }
        return all.sortedBy(rank)
    }

    /** The engine stored as [id], if it's still installed. */
    fun find(context: Context, id: String?): EngineInfo? {
        if (id.isNullOrBlank()) return null
        return list(context).firstOrNull { it.id == id }
    }

    fun open(context: Context, engine: EngineInfo): Transcriber = when (engine.kind) {
        EngineInfo.Kind.OPEN_TRANSCRIBE -> OpenTranscribeTranscriber(context, engine.component!!)
        EngineInfo.Kind.RECOGNIZER ->
            if (Build.VERSION.SDK_INT >= 33) RecognizerTranscriber(context, engine.component)
            else throw TranscriptionException("Android speech services take recordings from Android 13")
    }
}

// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue.ai

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.os.SystemClock
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import io.github.ljlies.innermonologue.App
import io.github.ljlies.innermonologue.MainActivity
import io.github.ljlies.innermonologue.R
import io.github.ljlies.innermonologue.work.ProcessingService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.ConcurrentLinkedQueue

/** Downloads the [Model]s asked for, one after the other, resuming broken downloads, and checks them. */
class ModelDownloadService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val queue = ConcurrentLinkedQueue<Model>()
    private var job: Job? = null
    private var lastNotified = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_CANCEL) {
            job?.cancel()
            job = null
            queue.clear()
            Model.entries.forEach { if (it.state.value !is Model.State.Installed) it.set(Model.State.Missing) }
            Model.refreshAll(this)
            stop()
            return START_NOT_STICKY
        }
        val model = intent?.getStringExtra(EXTRA_MODEL)?.let { runCatching { Model.valueOf(it) }.getOrNull() }
        ServiceCompat.startForeground(this, App.NOTIFY_DOWNLOAD, notification(model ?: Model.WRITER, 0, 0), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        if (model != null && model !in queue) queue.add(model)
        if (job?.isActive != true) job = scope.launch {
            try {
                while (true) {
                    val next = queue.poll() ?: break
                    try {
                        download(next)
                        next.set(Model.State.Installed)
                        when (next) {
                            // Notes waiting to be tidied, or indexed, can now be
                            Model.WRITER, Model.WRITER_LARGE -> ProcessingService.tidyAll(this@ModelDownloadService)
                            Model.SEARCH -> ProcessingService.start(this@ModelDownloadService)
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.e(TAG, "Download of ${next.name} failed", e)
                        next.set(Model.State.Failed(e.message ?: e.toString()))
                    }
                }
            } finally {
                stop()
            }
        }
        return START_NOT_STICKY
    }

    private suspend fun download(model: Model) {
        val target = model.file(this)
        val part = model.partial(this)
        if (model.installed(this)) return
        var have = if (part.exists()) part.length() else 0L
        if (have > model.size) {
            part.delete()
            have = 0
        }
        // Room for the rest of the download and the cache made on first use, and some to spare
        val needed = model.size - have + model.cacheBytes + Model.RESERVE_BYTES
        val free = Model.freeBytes(Model.dir(this))
        if (free < needed) {
            throw IOException(getString(R.string.download_no_space, size(needed), size(free), size(Model.RESERVE_BYTES)))
        }
        model.set(Model.State.Downloading(have, model.size))
        if (have < model.size) {
            val conn = URL(model.url).openConnection() as HttpURLConnection
            conn.connectTimeout = 30_000
            conn.readTimeout = 60_000
            conn.setRequestProperty("User-Agent", "InnerMonologue")
            if (have > 0) conn.setRequestProperty("Range", "bytes=$have-")
            try {
                val code = conn.responseCode
                if (code == HttpURLConnection.HTTP_OK && have > 0) have = 0 // no resume: start over
                else if (code != HttpURLConnection.HTTP_OK && code != HttpURLConnection.HTTP_PARTIAL) {
                    throw IOException("HTTP $code")
                }
                conn.inputStream.use { input ->
                    FileOutputStream(part, have > 0).use { out ->
                        val buf = ByteArray(1 shl 16)
                        var bytes = have
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val n = input.read(buf)
                            if (n < 0) break
                            out.write(buf, 0, n)
                            bytes += n
                            val now = SystemClock.elapsedRealtime()
                            if (now - lastNotified > 500) {
                                lastNotified = now
                                model.set(Model.State.Downloading(bytes, model.size))
                                notify(model, bytes, model.size)
                            }
                        }
                    }
                }
            } finally {
                conn.disconnect()
            }
        }
        if (part.length() != model.size) throw IOException(getString(R.string.download_incomplete))
        model.set(Model.State.Verifying)
        if (sha256(part) != model.sha256) {
            part.delete()
            throw IOException(getString(R.string.download_corrupt))
        }
        if (!part.renameTo(target)) throw IOException(getString(R.string.error_cannot_save))
    }

    private suspend fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(1 shl 20)
            while (true) {
                currentCoroutineContext().ensureActive()
                val n = input.read(buf)
                if (n < 0) break
                digest.update(buf, 0, n)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun notify(model: Model, bytes: Long, total: Long) {
        getSystemService(NotificationManager::class.java).notify(App.NOTIFY_DOWNLOAD, notification(model, bytes, total))
    }

    private fun notification(model: Model, bytes: Long, total: Long): Notification {
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val cancel = PendingIntent.getService(
            this, 1, Intent(this, ModelDownloadService::class.java).setAction(ACTION_CANCEL),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val percent = if (total > 0) (bytes * 100 / total).toInt() else 0
        return NotificationCompat.Builder(this, App.CHANNEL_DOWNLOAD)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(getString(R.string.download_title, model.title))
            .setContentText(if (total > 0) "${size(bytes)} / ${size(total)}" else null)
            .setProgress(100, percent, total == 0L)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(open)
            .addAction(0, getString(R.string.cancel), cancel)
            .build()
    }

    private fun stop() {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "ModelDownload"
        private const val ACTION_CANCEL = "cancel"
        private const val EXTRA_MODEL = "model"

        fun start(context: Context, model: Model) {
            model.set(Model.State.Downloading(model.partial(context).length(), model.size))
            ContextCompat.startForegroundService(
                context, Intent(context, ModelDownloadService::class.java).putExtra(EXTRA_MODEL, model.name),
            )
        }

        /** Cancels all downloads (what was downloaded is kept, to resume later). */
        fun cancel(context: Context) {
            context.startService(Intent(context, ModelDownloadService::class.java).setAction(ACTION_CANCEL))
        }

        /** "2.6 GB", "165 MB". */
        fun size(bytes: Long): String = if (bytes >= 1_000_000_000) "%.1f GB".format(bytes / 1e9) else "%d MB".format(bytes / 1_000_000)
    }
}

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
import android.os.StatFs
import android.os.SystemClock
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import io.github.ljlies.innermonologue.App
import io.github.ljlies.innermonologue.MainActivity
import io.github.ljlies.innermonologue.R
import io.github.ljlies.innermonologue.work.ProcessingService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlinx.coroutines.currentCoroutineContext

/** Downloads the language model ([ModelFile]), resuming a broken download, and checks it. */
class ModelDownloadService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null
    private var lastNotified = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_CANCEL) {
            job?.cancel()
            job = null
            ModelFile.set(ModelFile.State.Missing)
            ModelFile.refresh(this)
            stop()
            return START_NOT_STICKY
        }
        ServiceCompat.startForeground(this, App.NOTIFY_DOWNLOAD, notification(0, 0), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        if (job?.isActive != true) job = scope.launch {
            try {
                download()
                ModelFile.set(ModelFile.State.Installed)
                // Notes waiting to be tidied can now be
                ProcessingService.tidyAll(this@ModelDownloadService)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Download failed", e)
                ModelFile.set(ModelFile.State.Failed(e.message ?: e.toString()))
            } finally {
                stop()
            }
        }
        return START_NOT_STICKY
    }

    private suspend fun download() {
        val target = ModelFile.file(this)
        val part = ModelFile.partial(this)
        if (ModelFile.installed(this)) return
        var have = if (part.exists()) part.length() else 0L
        if (have > ModelFile.SIZE) {
            part.delete()
            have = 0
        }
        val free = StatFs(ModelFile.dir(this).path).availableBytes
        if (free < ModelFile.SIZE - have + SPARE_BYTES) {
            throw IOException(getString(R.string.download_no_space, gb(ModelFile.SIZE - have + SPARE_BYTES)))
        }
        if (have < ModelFile.SIZE) {
            val conn = URL(ModelFile.URL).openConnection() as HttpURLConnection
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
                        ModelFile.set(ModelFile.State.Downloading(bytes, ModelFile.SIZE))
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val n = input.read(buf)
                            if (n < 0) break
                            out.write(buf, 0, n)
                            bytes += n
                            val now = SystemClock.elapsedRealtime()
                            if (now - lastNotified > 500) {
                                lastNotified = now
                                ModelFile.set(ModelFile.State.Downloading(bytes, ModelFile.SIZE))
                                notify(bytes, ModelFile.SIZE)
                            }
                        }
                    }
                }
            } finally {
                conn.disconnect()
            }
        }
        if (part.length() != ModelFile.SIZE) throw IOException(getString(R.string.download_incomplete))
        ModelFile.set(ModelFile.State.Verifying)
        if (sha256(part) != ModelFile.SHA256) {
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

    private fun notify(bytes: Long, total: Long) {
        getSystemService(NotificationManager::class.java).notify(App.NOTIFY_DOWNLOAD, notification(bytes, total))
    }

    private fun notification(bytes: Long, total: Long): Notification {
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
            .setContentTitle(getString(R.string.download_title, ModelFile.NAME))
            .setContentText(if (total > 0) "${gb(bytes)} / ${gb(total)}" else null)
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
        private const val SPARE_BYTES = 300L * 1024 * 1024

        fun start(context: Context) {
            ModelFile.set(ModelFile.State.Downloading(ModelFile.partial(context).length(), ModelFile.SIZE))
            ContextCompat.startForegroundService(context, Intent(context, ModelDownloadService::class.java))
        }

        fun cancel(context: Context) {
            context.startService(Intent(context, ModelDownloadService::class.java).setAction(ACTION_CANCEL))
        }

        fun gb(bytes: Long): String = "%.1f GB".format(bytes / 1e9)
    }
}

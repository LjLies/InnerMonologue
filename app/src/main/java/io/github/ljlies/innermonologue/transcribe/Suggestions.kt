// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue.transcribe

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.net.toUri
import android.os.Build
import io.github.ljlies.innermonologue.R

/**
 * Speech apps on F-Droid known to work with InnerMonologue (docs/research.md §1), best fit
 * first: Marmalade (Android 13 and newer) writes down while you speak, correcting earlier words
 * as it goes, and is also the phone's voice input that asking by voice uses; it was faster and
 * better than Scrib on LjL's phone (2026-12-21). Scrib writes down while you speak, adding only,
 * and gives each sentence's time; Anti-Vocale only once you've finished, and its service must be
 * turned on in its settings first.
 */
object Suggestions {
    data class App(val pkg: String, val name: String, val about: Int, val minSdk: Int = 0)

    val APPS = listOf(
        App("app.marmalade.stt", "Marmalade STT", R.string.engine_about_marmalade, minSdk = 33),
        App("org.scrib.transcriber", "Scrib", R.string.engine_about_scrib),
        App("com.antivocale.app", "Anti-Vocale", R.string.engine_about_antivocale),
    )

    /** F-Droid and the clients that use its repositories, in order of preference. */
    val STORES = listOf("org.fdroid.fdroid", "org.fdroid.basic", "com.looker.droidify", "com.machiav3lli.fdroid")

    fun usable(app: App) = Build.VERSION.SDK_INT >= app.minSdk

    fun installed(context: Context, pkg: String): Boolean = try {
        context.packageManager.getPackageInfo(pkg, 0)
        true
    } catch (e: PackageManager.NameNotFoundException) {
        false
    }

    /** Opens the app's page in an F-Droid client if there's one, else any store, else the web. */
    fun open(context: Context, pkg: String) {
        val market = Intent(Intent.ACTION_VIEW, "market://details?id=$pkg".toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val store = STORES.firstOrNull { installed(context, it) }
        val tries = listOfNotNull(
            store?.let { Intent(market).setPackage(it) },
            market,
            Intent(Intent.ACTION_VIEW, "https://f-droid.org/packages/$pkg/".toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        for (intent in tries) {
            try {
                context.startActivity(intent)
                return
            } catch (e: ActivityNotFoundException) {
                // the next way
            }
        }
    }
}

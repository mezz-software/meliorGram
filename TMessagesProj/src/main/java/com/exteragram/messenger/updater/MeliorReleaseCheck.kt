package com.exteragram.messenger.updater

import com.exteragram.messenger.meliorAutoUpdate
import org.json.JSONArray
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.BuildConfig
import org.telegram.messenger.LocaleController.getString
import org.telegram.messenger.R
import org.telegram.messenger.Utilities
import org.telegram.messenger.browser.Browser
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.LaunchActivity
import java.net.HttpURLConnection
import java.net.URL

object MeliorReleaseCheck {
    private const val repo = "https://github.com/mezz-software/meliorGram/releases"
    private const val api = "https://api.github.com/repos/mezz-software/meliorGram/releases?per_page=30"
    private val versionPattern = Regex(
        """(?:meliorGram[- ]?)?v?(\d{1,5})\.(\d{1,5})\.(\d{1,5})(b|-beta\.(\d{1,5}))?""",
        RegexOption.IGNORE_CASE,
    )
    private var running = false

    private data class Version(val major: Int, val minor: Int, val patch: Int, val beta: Int?) : Comparable<Version> {
        override fun compareTo(other: Version): Int =
            compareValuesBy(this, other, Version::major, Version::minor, Version::patch, { it.beta ?: Int.MAX_VALUE })
    }

    private fun version(text: String): Version? {
        val parts = versionPattern.matchEntire(text.trim())?.groupValues ?: return null
        return Version(parts[1].toInt(), parts[2].toInt(), parts[3].toInt(), if (parts[4].equals("b", ignoreCase = true)) 0 else parts[5].toIntOrNull())
    }

    @JvmStatic fun check(activity: LaunchActivity, force: Boolean, progress: Browser.Progress?) {
        val prefs = activity.getSharedPreferences("melior_releases", 0)
        val now = System.currentTimeMillis()
        if (running || !force && (!meliorAutoUpdate || now - prefs.getLong("checked", 0) in 0..21_599_999L)) return
        if (!force && com.exteragram.messenger.meliorUnmeteredUpdates) {
            val network = activity.getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
            if (network.isActiveNetworkMetered) return
        }
        running = true
        progress?.init()
        Utilities.globalQueue.postRunnable {
            val result = runCatching {
                val conn = URL(api).openConnection() as HttpURLConnection
                try {
                    conn.connectTimeout = 8000
                    conn.readTimeout = 10000
                    conn.setRequestProperty("Accept", "application/vnd.github+json")
                    conn.setRequestProperty("User-Agent", "meliorGram/" + BuildConfig.MELIOR_VERSION_NAME)
                    val releases = JSONArray(conn.inputStream.bufferedReader().use { it.readText() })
                    val current = requireNotNull(version(BuildConfig.MELIOR_VERSION_NAME))
                    var newest = current
                    var tag: String? = null
                    for (i in 0 until releases.length()) {
                        val release = releases.getJSONObject(i)
                        if (release.optBoolean("draft")) continue
                        val candidate = release.optString("tag_name")
                        val version = version(candidate) ?: continue
                        if (current.beta == null && (release.optBoolean("prerelease") || version.beta != null)) continue
                        if (version <= newest) continue
                        val assets = release.optJSONArray("assets") ?: continue
                        if ((0 until assets.length()).none { assets.getJSONObject(it).optString("name").endsWith(".apk", true) }) continue
                        newest = version
                        tag = candidate
                    }
                    Pair(tag, releases.length() == 0)
                } finally { conn.disconnect() }
            }
            AndroidUtilities.runOnUIThread {
                running = false
                progress?.end()
                if (result.isSuccess) prefs.edit().putLong("checked", now).apply()
                if (activity.isFinishing || activity.isDestroyed) return@runOnUIThread
                val release = result.getOrNull()
                val tag = release?.first
                if (!force && tag == null) return@runOnUIThread
                val message = when {
                    release == null -> getString(R.string.MeliorUpdateFailed)
                    tag != null -> "meliorGram " + tag
                    release.second -> getString(R.string.MeliorNoReleases)
                    else -> getString(R.string.YourVersionIsLatest)
                }
                val dialog = AlertDialog.Builder(activity).setTitle(getString(R.string.UpdateApp)).setMessage(message)
                if (tag != null) dialog.setPositiveButton(getString(R.string.UpdateApp)) { _, _ ->
                    Browser.openUrl(activity, repo + "/tag/" + android.net.Uri.encode(tag))
                }.setNegativeButton(getString(R.string.Cancel), null)
                else dialog.setPositiveButton(getString(R.string.OK), null)
                dialog.show()
            }
        }
    }
}

package com.melody.downloader.util

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast

object LinkLauncher {
    const val TELEGRAM_USERNAME = "josephaizawa"
    const val TELEGRAM_URL = "https://t.me/josephaizawa"
    const val GITHUB_URL = "https://github.com/JosephAizawa69"

    private val TELEGRAM_PACKAGES = listOf(
        "org.telegram.messenger",
        "org.telegram.messenger.web",
        "org.thunderdog.challegram"
    )

    /** Open Joseph Aizawa's channel directly in Telegram, with safe browser fallback. */
    fun openTelegram(context: Context) {
        val pm = context.packageManager
        val installedTelegram = TELEGRAM_PACKAGES.firstOrNull { pkg ->
            try {
                pm.getPackageInfo(pkg, 0)
                true
            } catch (_: PackageManager.NameNotFoundException) {
                false
            }
        }

        if (installedTelegram != null) {
            val tgIntent = Intent(Intent.ACTION_VIEW, Uri.parse("tg://resolve?domain=$TELEGRAM_USERNAME")).apply {
                setPackage(installedTelegram)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (tryStart(context, tgIntent)) return

            val httpsIntent = Intent(Intent.ACTION_VIEW, Uri.parse(TELEGRAM_URL)).apply {
                setPackage(installedTelegram)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (tryStart(context, httpsIntent)) return
        }

        // Fallback to any app handling tg:// or default browser
        if (tryStart(context, Intent(Intent.ACTION_VIEW, Uri.parse("tg://resolve?domain=$TELEGRAM_USERNAME")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))) {
            return
        }
        if (!tryStart(context, Intent(Intent.ACTION_VIEW, Uri.parse(TELEGRAM_URL)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))) {
            Toast.makeText(context, "Could not open Telegram link.", Toast.LENGTH_SHORT).show()
        }
    }

    /** Open Joseph Aizawa's GitHub profile directly in GitHub app if installed, else browser. */
    fun openGitHub(context: Context) {
        val githubAppIntent = Intent(Intent.ACTION_VIEW, Uri.parse(GITHUB_URL)).apply {
            setPackage("com.github.android")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (tryStart(context, githubAppIntent)) return

        if (!tryStart(context, Intent(Intent.ACTION_VIEW, Uri.parse(GITHUB_URL)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))) {
            Toast.makeText(context, "Could not open GitHub link.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun tryStart(context: Context, intent: Intent): Boolean {
        return try {
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }
}

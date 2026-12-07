package com.project.lol.ui.components

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable

/** Checks whether SpotiFree is the app that opens Spotify links, and offers to fix it. */
object LinkHandlerCheck {
    private val probes = listOf(
        "https://open.spotify.com/track/0000000000000000000000",
        "https://spotify.link/x",
        "https://spotify.app.link/x"
    )
    private const val SNOOZE_MS = 3L * 24 * 60 * 60 * 1000

    fun handlesLinks(ctx: Context): Boolean = probes.all {
        val info = ctx.packageManager.resolveActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(it)).addCategory(Intent.CATEGORY_BROWSABLE),
            PackageManager.MATCH_DEFAULT_ONLY
        )
        info?.activityInfo?.packageName == ctx.packageName
    }

    fun shouldPrompt(ctx: Context, prefs: SharedPreferences): Boolean =
        !prefs.getBoolean("LinkPromptNever", false) &&
            System.currentTimeMillis() >= prefs.getLong("LinkPromptNext", 0L) &&
            !handlesLinks(ctx)

    fun snooze(prefs: SharedPreferences) =
        prefs.edit().putLong("LinkPromptNext", System.currentTimeMillis() + SNOOZE_MS).apply()

    fun never(prefs: SharedPreferences) = prefs.edit().putBoolean("LinkPromptNever", true).apply()

    /** The system page where supported links can be switched on for this app. */
    fun settingsIntent(ctx: Context): Intent {
        val pkg = Uri.parse("package:${ctx.packageName}")
        val action = if (Build.VERSION.SDK_INT >= 31) Settings.ACTION_APP_OPEN_BY_DEFAULT_SETTINGS
        else Settings.ACTION_APPLICATION_DETAILS_SETTINGS
        return Intent(action, pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}

@Composable
fun LinkHandlerDialog(onOpenSettings: () -> Unit, onLater: () -> Unit, onNever: () -> Unit) {
    AlertDialog(
        onDismissRequest = onLater,
        title = { Text("Open Spotify links in SpotiFree?") },
        text = {
            Text(
                "Links to tracks, albums, playlists and artists open another app right now. " +
                    "In the next screen choose \"Open supported links\" (or \"Open by default\") and select all the links."
            )
        },
        confirmButton = { TextButton(onClick = onOpenSettings) { Text("Open settings") } },
        dismissButton = {
            Column {
                TextButton(onClick = onLater) { Text("Ask me later") }
                TextButton(onClick = onNever) { Text("Don't ask again") }
            }
        }
    )
}

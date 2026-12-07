package com.project.lol.ui.materialui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import compose.icons.TablerIcons
import compose.icons.tablericons.Share
import kotlinx.coroutines.launch

/** Public link for a "spotify:type:id" uri, or null when it isn't one. */
private fun spotifyUrl(uri: String): String? {
    val parts = uri.split(":")
    if (parts.size < 3) return null
    return "https://open.spotify.com/${parts[parts.size - 2]}/${parts.last()}"
}

private fun copyLink(ctx: Context, url: String) {
    ctx.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText(tr("Spotify link"), url))
    // Android 13+ confirms copies itself.
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) Toast.makeText(ctx, tr("Link copied"), Toast.LENGTH_SHORT).show()
}

private fun sendLink(ctx: Context, url: String) {
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, url)
    ctx.startActivity(Intent.createChooser(send, null))
}

/** Share icon with a small panel: copy the link, or open the system share sheet. */
@Composable
fun ShareButton(modifier: Modifier = Modifier, getUri: suspend () -> String) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var open by remember { mutableStateOf(false) }
    fun run(action: (Context, String) -> Unit) {
        open = false
        scope.launch { spotifyUrl(getUri())?.let { action(ctx, it) } }
    }
    Box(modifier) {
        IconButton(onClick = { open = true }) {
            Icon(TablerIcons.Share, contentDescription = tr("Share"), modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(text = { Text(tr("Copy link")) }, onClick = { run(::copyLink) })
            DropdownMenuItem(text = { Text(tr("Share…")) }, onClick = { run(::sendLink) })
        }
    }
}

@Composable
fun ShareButton(uri: String) = ShareButton(getUri = { uri })

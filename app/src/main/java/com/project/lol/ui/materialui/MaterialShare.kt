package com.project.lol.ui.materialui

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import compose.icons.TablerIcons
import compose.icons.tablericons.Share

/** Opens the system share sheet with the public Spotify link for a "spotify:type:id" uri. */
fun shareSpotify(ctx: Context, uri: String) {
    val parts = uri.split(":")
    if (parts.size < 3) return
    val url = "https://open.spotify.com/${parts[parts.size - 2]}/${parts.last()}"
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, url)
    ctx.startActivity(Intent.createChooser(send, null))
}

@Composable
fun ShareButton(uri: String, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    IconButton(onClick = { shareSpotify(ctx, uri) }, modifier = modifier) {
        Icon(TablerIcons.Share, contentDescription = "Share", modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

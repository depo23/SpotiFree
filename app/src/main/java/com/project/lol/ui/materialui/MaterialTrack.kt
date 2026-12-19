package com.project.lol.ui.materialui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import android.widget.Toast
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import com.project.lol.offline.DownloadManager
import com.project.lol.offline.OfflineStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import compose.icons.TablerIcons
import compose.icons.tablericons.ArrowLeft
import compose.icons.tablericons.PlayerPlay
import org.json.JSONObject
import java.util.Locale

private data class TrackArtist(val name: String, val uri: String)
private data class TrackData(
    val name: String, val image: String, val album: String, val albumUri: String, val year: String,
    val artists: List<TrackArtist>, val durationMs: Long, val plays: String
)

private fun parseTrack(json: String): Pair<TrackData?, String?> {
    val o = JSONObject(json)
    if (o.has("error")) return null to o.optString("error")
    val a = o.optJSONArray("artists")
    val artists = (0 until (a?.length() ?: 0)).map { a!!.getJSONObject(it).let { x -> TrackArtist(x.optString("name"), x.optString("uri")) } }
    return TrackData(
        o.optString("name"), o.optString("image"), o.optString("album"), o.optString("albumUri"), o.optString("year"),
        artists, o.optLong("duration"), o.optString("plays")
    ) to null
}

/** Single track page: cover, title, artists, album, play, like, share. */
@Composable
fun MaterialTrackScreen(uri: String, onBack: () -> Unit, onOpenArtist: (String) -> Unit, onOpenCollection: (String) -> Unit) {
    var data by remember(uri) { mutableStateOf<TrackData?>(null) }
    var error by remember(uri) { mutableStateOf<String?>(null) }

    LaunchedEffect(uri) {
        val answer = MaterialCalls.call("trackInfo", JSONObject.quote(uri))
        val parsed = try { parseTrack(answer) } catch (e: Exception) { null to (e.message ?: tr("Parse error")) }
        data = parsed.first
        if (data == null) error = parsed.second
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        Box(Modifier.fillMaxSize()) {
            // The page and its Play button show at once; title, cover and album fill in when Spotify answers.
            val d = data ?: TrackData(if (error != null) "" else tr("Loading…"), "", "", "", "", emptyList(), 0, "")
            run {
                Column(
                    Modifier.fillMaxWidth().statusBarsPadding().verticalScroll(rememberScrollState()).padding(top = 48.dp, start = 20.dp, end = 20.dp, bottom = 120.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    RemoteImage(d.image, Modifier.size(if (isTv()) 180.dp else 260.dp), MaterialTheme.shapes.large)
                    Text(d.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 16.dp))
                    if (d.plays.isNotEmpty()) {
                        Text(compactCount(d.plays) + " " + tr("plays"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
                    }
                    Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        d.artists.forEachIndexed { i, ar ->
                            Text(
                                ar.name + if (i < d.artists.size - 1) "," else "",
                                style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary,
                                modifier = if (ar.uri.isNotEmpty()) Modifier.clickable { onOpenArtist(ar.uri) } else Modifier
                            )
                        }
                    }
                    if (d.album.isNotEmpty()) {
                        val sub = d.album + (if (d.year.isNotEmpty()) " · ${d.year}" else "") +
                            (if (d.durationMs > 0) (d.durationMs / 1000).let { s -> String.format(Locale.US, " · %d:%02d", s / 60, s % 60) } else "")
                        Text(
                            sub, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 4.dp).then(if (d.albumUri.isNotEmpty()) Modifier.clickable { onOpenCollection(d.albumUri) } else Modifier)
                        )
                    }
                    Row(Modifier.fillMaxWidth().padding(top = 20.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Button(modifier = Modifier.widthIn(min = 150.dp), onClick = {
                            // With the album known, play inside it; otherwise spell the track out as the whole context.
                            val q = JSONObject.quote(uri)
                            MaterialUi.runJs(
                                if (d.albumUri.isNotEmpty()) "playFromUri($q, ${JSONObject.quote(d.albumUri)})"
                                else "playFromUri($q, $q, [$q])"
                            )
                        }) {
                            Icon(TablerIcons.PlayerPlay, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(tr("Play"), modifier = Modifier.padding(start = 6.dp))
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (data != null) TrackDownloadButton(uri, d)
                            ShareButton(uri)
                            SaveButton(uri)
                        }
                    }
                    error?.let { Text(tr("Could not load") + ": $it", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 16.dp)) }
                }
            }
            IconButton(onClick = onBack, modifier = Modifier.statusBarsPadding()) { Icon(TablerIcons.ArrowLeft, contentDescription = tr("Back")) }
        }
    }
}

/** Download button for a track page: downloads it with the app's own downloader, shows a check once saved. */
@Composable
private fun TrackDownloadButton(uri: String, d: TrackData) {
    val ctx = LocalContext.current
    val id = uri.substringAfterLast(':')
    val downloading by DownloadManager.downloading.collectAsState()
    val saved by produceState(false, id, downloading) {
        value = withContext(Dispatchers.IO) { OfflineStore.isTrackSaved(ctx, id) }
    }
    val state = when {
        downloading && DownloadManager.currentTrackId() == id -> DownloadUi.Downloading
        saved -> DownloadUi.Saved
        else -> DownloadUi.Idle
    }
    FilledTonalIconButton(onClick = {
        when (state) {
            DownloadUi.Downloading -> DownloadManager.cancelAll()
            DownloadUi.Saved -> Toast.makeText(ctx, tr("Downloaded"), Toast.LENGTH_SHORT).show()
            DownloadUi.Idle -> {
                val payload = JSONObject()
                    .put("trackId", id).put("title", d.name).put("artist", d.artists.joinToString(", ") { it.name })
                    .put("album", d.album).put("cover", d.image).put("trackNumber", 0).put("discNumber", 0)
                    .put("year", d.year.toIntOrNull() ?: 0)
                MaterialUi.runJs("window.AndBridge&&AndBridge.downloadTrack(${JSONObject.quote(payload.toString())})")
            }
        }
    }) { DownloadIconFor(state, 18) }
}

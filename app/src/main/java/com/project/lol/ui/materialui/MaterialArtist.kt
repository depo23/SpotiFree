package com.project.lol.ui.materialui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import compose.icons.TablerIcons
import compose.icons.tablericons.ArrowLeft
import compose.icons.tablericons.PlayerPlay
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import compose.icons.tablericons.UserCheck
import compose.icons.tablericons.UserPlus
import androidx.compose.ui.platform.LocalContext
import org.json.JSONObject
import java.util.Locale

private data class ArtistTrack(val uri: String, val name: String, val album: String, val image: String, val durationMs: Long, val plays: String)
private data class ArtistAlbum(val id: String, val name: String, val image: String, val year: String, val type: String)
private data class ArtistData(
    val name: String,
    val image: String,
    val followers: Long,
    val monthly: Long,
    val tracks: List<ArtistTrack>,
    val albums: List<ArtistAlbum>,
    val errors: List<String>,
    val bio: String,
    val playlists: List<ArtistPlaylist>,
    val gallery: List<String>
)
private data class ArtistPlaylist(val uri: String, val name: String, val image: String)

private fun parseArtist(json: String): Pair<ArtistData?, String?> {
    val o = JSONObject(json)
    if (o.has("error")) return null to o.optString("error")
    val tracks = ArrayList<ArtistTrack>()
    o.optJSONArray("tracks")?.let { a ->
        for (i in 0 until a.length()) a.optJSONObject(i)?.let {
            tracks.add(ArtistTrack(it.optString("uri"), it.optString("name"), it.optString("album"), it.optString("image"), it.optLong("duration"), it.optString("plays")))
        }
    }
    val albums = ArrayList<ArtistAlbum>()
    o.optJSONArray("albums")?.let { a ->
        for (i in 0 until a.length()) a.optJSONObject(i)?.let {
            albums.add(ArtistAlbum(it.optString("id"), it.optString("name"), it.optString("image"), it.optString("year"), it.optString("type")))
        }
    }
    val errors = ArrayList<String>()
    o.optJSONArray("errors")?.let { a -> for (i in 0 until a.length()) errors.add(a.optString(i)) }
    val playlists = ArrayList<ArtistPlaylist>()
    o.optJSONArray("playlists")?.let { a ->
        for (i in 0 until a.length()) a.optJSONObject(i)?.let { playlists.add(ArtistPlaylist(it.optString("uri"), it.optString("name"), it.optString("image"))) }
    }
    return ArtistData(o.optString("name"), o.optString("image"), o.optLong("followers"), o.optLong("monthly"), tracks, albums, errors, o.optString("bio"), playlists,
        o.optJSONArray("gallery")?.let { a -> (0 until a.length()).map { a.optString(it) }.filter { it.isNotEmpty() } } ?: emptyList()) to null
}

private fun fmtDuration(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return String.format(Locale.US, "%d:%02d", s / 60, s % 60)
}

@Composable
fun MaterialArtistScreen(uri: String, onBack: () -> Unit, onOpenWeb: (String) -> Unit, onOpenCollection: (String) -> Unit = { onOpenWeb("/album/" + it.substringAfterLast(":")) }) {
    var data by remember { mutableStateOf<ArtistData?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    val ctx = LocalContext.current
    LaunchedEffect(uri) {
        data = null; error = null
        // A kept copy (prefetched or seen before) draws at once; stale ones are refreshed.
        val cached = MaterialStore.get(ctx, "artist3:$uri")
        cached?.let { e -> data = try { parseArtist(e.json).first } catch (_: Exception) { null } }
        if (data != null && cached!!.ageMs() < MaterialStore.ARTIST_TTL) return@LaunchedEffect
        val answer = MaterialCalls.call("artist", JSONObject.quote(uri))
        val parsed = try { parseArtist(answer) } catch (e: Exception) { null to (e.message ?: tr("Parse error")) }
        parsed.first?.let { data = it; MaterialStore.put(ctx, "artist3:$uri", answer) }
        if (data == null) error = parsed.second
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        Box(modifier = Modifier.fillMaxSize()) {
            val d = data
            if (d != null) {
                val artistList = androidx.compose.foundation.lazy.rememberLazyListState()
                LazyColumn(state = artistList, contentPadding = PaddingValues(bottom = 120.dp), modifier = Modifier.tvScrollDown(artistList)) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().height(300.dp)) {
                            RemoteImage(d.image, Modifier.fillMaxSize(), RoundedCornerShape(0.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.Transparent, MaterialTheme.colorScheme.surface)
                                        )
                                    )
                            )
                            Column(modifier = Modifier.align(Alignment.BottomStart).padding(20.dp)) {
                                Text(d.name, style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
                                if (d.monthly > 0 || d.followers > 0) {
                                    Text(
                                        if (d.monthly > 0) String.format(Locale.getDefault(), "%,d monthly listeners", d.monthly)
                                        else String.format(Locale.getDefault(), "%,d followers", d.followers),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    item {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Button(modifier = Modifier.widthIn(min = 150.dp), onClick = { MaterialUi.runJs("playFromUri(${JSONObject.quote(uri)}, ${JSONObject.quote(uri)}, ${topUris(d)})") }) {
                                Icon(TablerIcons.PlayerPlay, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(tr("Play"))
                            }
                            Spacer(Modifier.weight(1f))
                            ShareButton(uri)
                            FollowButton(uri)
                        }
                    }
                    if (d.tracks.isNotEmpty()) {
                        item { SectionTitle(tr("Popular")) }
                        itemsIndexed(d.tracks) { index, t ->
                            val big = 24.dp
                            val small = 6.dp
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 1.dp)
                                    .clickable { MaterialUi.runJs("playFromUri(${JSONObject.quote(t.uri)}, ${JSONObject.quote(uri)}, ${topUris(d)})") },
                                shape = RoundedCornerShape(
                                    topStart = if (index == 0) big else small,
                                    topEnd = if (index == 0) big else small,
                                    bottomStart = if (index == d.tracks.lastIndex) big else small,
                                    bottomEnd = if (index == d.tracks.lastIndex) big else small
                                ),
                                color = MaterialTheme.colorScheme.surfaceContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${index + 1}", modifier = Modifier.width(22.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    RemoteImage(t.image, Modifier.size(48.dp), RoundedCornerShape(10.dp))
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(t.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            listOfNotNull(if (t.plays.isNotEmpty()) compactCount(t.plays) else null, t.album.ifEmpty { null }).joinToString(" · "),
                                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(fmtDuration(t.durationMs), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    SaveButton(t.uri)
                                }
                            }
                        }
                    }
                    if (d.albums.isNotEmpty()) {
                        item { SectionTitle(tr("Discography")) }
                        item {
                            LazyRow(contentPadding = PaddingValues(horizontal = 20.dp)) {
                                items(d.albums) { al ->
                                    Column(
                                        modifier = Modifier
                                            .width(150.dp)
                                            .padding(end = 14.dp)
                                            .clickable { onOpenCollection("spotify:album:" + al.id) }
                                    ) {
                                        RemoteImage(al.image, Modifier.size(150.dp), MaterialTheme.shapes.large)
                                        Text(al.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 8.dp))
                                        Text("${al.year} · ${al.type.replaceFirstChar { it.uppercase() }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                    if (d.playlists.isNotEmpty()) {
                        item { SectionTitle(tr("Playlists")) }
                        item {
                            LazyRow(contentPadding = PaddingValues(horizontal = 20.dp)) {
                                items(d.playlists) { pl ->
                                    Column(Modifier.width(150.dp).padding(end = 14.dp).clickable { onOpenCollection(pl.uri) }) {
                                        RemoteImage(pl.image, Modifier.size(150.dp), MaterialTheme.shapes.large)
                                        Text(pl.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 8.dp))
                                    }
                                }
                            }
                        }
                    }
                    if (d.bio.isNotEmpty() || d.gallery.isNotEmpty()) {
                        item { SectionTitle(tr("About")) }
                        if (d.gallery.isNotEmpty()) item {
                            LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), modifier = Modifier.padding(bottom = 12.dp)) {
                                items(d.gallery) { img -> RemoteImage(img, Modifier.padding(end = 10.dp).size(260.dp), MaterialTheme.shapes.large) }
                            }
                        }
                    }
                    if (d.bio.isNotEmpty()) {
                        item {
                            var expanded by remember(uri) { mutableStateOf(false) }
                            Text(
                                d.bio,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = if (expanded) Int.MAX_VALUE else 5,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 20.dp).clickable { expanded = !expanded }
                            )
                        }
                    }
                    if (d.errors.isNotEmpty()) {
                        item { Text("Some data could not load: ${d.errors.joinToString("; ")}", modifier = Modifier.padding(20.dp), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                    }
                }
            } else {
                Text(
                    error?.let { tr("Could not load") + ": $it" } ?: tr("Loading…"),
                    modifier = Modifier.align(Alignment.Center).padding(24.dp),
                    color = if (error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onBack, modifier = Modifier.statusBarsPadding().padding(8.dp)) {
                Icon(TablerIcons.ArrowLeft, contentDescription = tr("Back"))
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 20.dp, top = 20.dp, bottom = 8.dp)
    )
}

/** Follow / Following toggle; artists are followed through the library, as in the web player. */
@Composable
private fun FollowButton(uri: String) {
    var following by remember(uri) { mutableStateOf(LibrarySync.known(uri)) }
    val scope = rememberCoroutineScope()
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    LaunchedEffect(uri) {
        val answer = try { JSONObject(MaterialCalls.call("saved", JSONObject.quote(uri))).optBoolean("saved") } catch (_: Exception) { false }
        following = LibrarySync.chosen(uri) ?: answer
    }
    val on = following == true
    OutlinedButton(
        enabled = following != null,
        onClick = {
            val next = !on
            following = next
            LibrarySync.choose(uri, next)
            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
            scope.launch {
                val arg = JSONObject().put("uri", uri).put("on", next).toString()
                val ok = try { !JSONObject(MaterialCalls.call("setSaved", arg)).has("error") } catch (_: Exception) { false }
                if (ok) LibrarySync.bump() else { following = !next; LibrarySync.choose(uri, !next) }
            }
        }
    ) {
        Icon(if (on) TablerIcons.UserCheck else TablerIcons.UserPlus, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(if (on) tr("Following") else tr("Follow"))
    }
}

private fun topUris(d: ArtistData): String = org.json.JSONArray(d.tracks.map { it.uri }).toString()

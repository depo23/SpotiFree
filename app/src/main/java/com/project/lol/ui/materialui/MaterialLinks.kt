package com.project.lol.ui.materialui

import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow

/** Spotify links (https and spotify: URIs) routed into the Material UI. */
object MaterialLinks {
    /** A link to show; [kind] is empty when it has no native screen. */
    data class Open(val kind: String, val id: String, val path: String) {
        val uri get() = "spotify:$kind:$id"
    }

    val pending = MutableStateFlow<Open?>(null)

    private val contentTypes = setOf("track", "album", "artist", "playlist", "episode", "show")
    private val shortHosts = setOf("spotify.link", "spotify.app.link", "link.tospotify.com")

    fun isShortHost(host: String?) = host != null && host in shortHosts

    fun isSpotifyHost(host: String?) =
        host != null && (host in shortHosts || host == "spotify.com" || host.endsWith(".spotify.com"))

    /** Path segments of a link without locale (intl-xx) and embed prefixes, or null if it is not a content link. */
    private fun segments(link: String): List<String>? {
        val uri = Uri.parse(link)
        val raw = if (uri.scheme == "spotify") {
            // spotify:track:ID, spotify:user:NAME:playlist:ID, spotify:search:TEXT
            (uri.schemeSpecificPart ?: "").split(':')
        } else {
            uri.pathSegments
        }
        var s = raw.filter { it.isNotEmpty() }
        while (s.isNotEmpty() && (s[0].startsWith("intl-") || s[0] == "embed")) s = s.drop(1)
        if (s.size >= 4 && s[0] == "user" && s[2] == "playlist") s = s.drop(2)
        return s.ifEmpty { null }
    }

    /** The https open.spotify.com address of any link, so the web player can load it. */
    fun canonical(link: String): String {
        val uri = Uri.parse(link)
        if (uri.scheme != "spotify" && uri.host != "open.spotify.com" && uri.host != "play.spotify.com") return link
        val s = segments(link) ?: return "https://open.spotify.com"
        return "https://open.spotify.com/" + s.joinToString("/") { Uri.encode(it) }
    }

    fun parse(link: String): Open {
        val uri = Uri.parse(link)
        val web = uri.scheme == "spotify" || uri.host == "open.spotify.com" || uri.host == "play.spotify.com"
        val s = if (web) segments(link) else null
        val path = canonical(link).substringAfter("open.spotify.com", "")
        if (s != null && s.size >= 2 && s[0] in contentTypes) return Open(s[0], s[1], path)
        return Open("", "", path)
    }

    /** Kinds that have a native Material screen (tracks are not saved to playlists, so heart works as like). */
    fun isNative(o: Open) = o.kind == "track" || o.kind == "album" || o.kind == "playlist" || o.kind == "artist"
}

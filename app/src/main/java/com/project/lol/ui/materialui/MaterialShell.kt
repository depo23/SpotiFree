package com.project.lol.ui.materialui

import androidx.compose.foundation.focusGroup
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import kotlinx.coroutines.launch
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import compose.icons.TablerIcons
import compose.icons.tablericons.Home
import compose.icons.tablericons.Search
import kotlinx.coroutines.delay
import org.json.JSONObject

private sealed interface MaterialScreen {
    data object None : MaterialScreen
    data object Player : MaterialScreen
    data class Search(val query: String = "") : MaterialScreen
    data class Artist(val uri: String) : MaterialScreen
    data class Collection(val uri: String) : MaterialScreen
    data class Track(val uri: String) : MaterialScreen
}

/** Uri of the playing track's first artist, empty when it cannot be resolved. */
private suspend fun currentArtistUri(): String = try {
    val id = JSONObject(MaterialCalls.call("track", JSONObject.quote(""))).optString("id", "")
    if (id.isEmpty()) "" else JSONObject(MaterialCalls.call("trackInfo", JSONObject.quote("spotify:track:$id")))
        .optJSONArray("artists")?.optJSONObject(0)?.optString("uri", "") ?: ""
} catch (e: kotlin.coroutines.cancellation.CancellationException) {
    throw e
} catch (_: Exception) { "" }

/** Native player, search and artist page drawn over the web page (beta). */
@Composable
fun MaterialShell(onSleepTimer: () -> Unit) {
    val state by MaterialUi.player.collectAsState()
    var screen by remember { mutableStateOf<MaterialScreen>(MaterialScreen.None) }
    // Back stack of opened screens (search -> artist -> album -> player ...).
    val stack = remember { mutableStateListOf<MaterialScreen>() }

    fun open(next: MaterialScreen) {
        if (screen != MaterialScreen.None) stack.add(screen)
        screen = next
    }

    fun back() {
        screen = if (stack.isEmpty()) MaterialScreen.None else stack.removeAt(stack.size - 1)
    }

    // Home is the default screen; the web player shows only when asked for.
    var showHome by remember { mutableStateOf(true) }

    fun openWeb(path: String) {
        showHome = false
        MaterialUi.runJs("window.splNativeNav&&window.splNativeNav(${JSONObject.quote(path)})")
        screen = MaterialScreen.None
        stack.clear()
    }

    // Shows the web player and opens its account menu (profile, account, settings, log out).
    fun openProfile() {
        showHome = false
        screen = MaterialScreen.None
        stack.clear()
        MaterialUi.runJs("window.splOpenUserMenu&&window.splOpenUserMenu()")
    }

    // Signing in happens on the web page, so it is shown until the session exists.
    val ctx = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(Unit) {
        val prefs = ctx.getSharedPreferences("spotifree_prefs", android.content.Context.MODE_PRIVATE)
        var wasLogin = false
        while (true) {
            val url = com.project.lol.webview.WebViewHost.webView?.url.orEmpty()
            // Sign-in and account pages live outside the player: uncover the web view for them.
            val outsidePlayer = url.startsWith("http") && !url.startsWith("https://open.spotify.com")
            val login = outsidePlayer || !prefs.getBoolean("LoggedIn", false)
            if (login != wasLogin) { showHome = !login; wasLogin = login }
            delay(1500)
        }
    }

    // A Spotify link opened from outside: native screen when there is one, else the web player.
    val link by MaterialLinks.pending.collectAsState()
    LaunchedEffect(link) {
        val l = link ?: return@LaunchedEffect
        MaterialLinks.pending.value = null
        stack.clear()
        when (l.kind) {
            "artist" -> screen = MaterialScreen.Artist(l.uri)
            "album", "playlist" -> screen = MaterialScreen.Collection(l.uri)
            "track" -> screen = MaterialScreen.Track(l.uri)
            else -> { showHome = false; screen = MaterialScreen.None }
        }
    }

    val pager = rememberPagerState(pageCount = { 2 })
    val pagerScope = rememberCoroutineScope()

    BackHandler(enabled = screen != MaterialScreen.None) { back() }
    BackHandler(enabled = screen == MaterialScreen.None && showHome && pager.currentPage == 1) { pagerScope.launch { pager.animateScrollToPage(0) } }

    var videoDismissed by remember { mutableStateOf(false) }
    val showVideo = state.video && !videoDismissed && (screen == MaterialScreen.None || screen == MaterialScreen.Player)

    // With a remote, focus must live in the Material screens, never in the web page hidden under them.
    val tv = isTv()
    val hostView = androidx.compose.ui.platform.LocalView.current
    val tvFocus = remember { FocusRequester() }
    var tvFocused by remember { mutableStateOf(false) }
    LaunchedEffect(tv, showHome, screen, showVideo) {
        if (!tv) return@LaunchedEffect
        val usable = !showHome && screen == MaterialScreen.None && !showVideo
        // Kept running: the page or a late-loading list can move or drop the focus at any time.
        while (true) {
            com.project.lol.webview.WebViewHost.webView?.let { web ->
                web.isFocusable = usable
                web.isFocusableInTouchMode = usable
                (web.parent as? android.view.ViewGroup)?.descendantFocusability =
                    if (usable) android.view.ViewGroup.FOCUS_AFTER_DESCENDANTS else android.view.ViewGroup.FOCUS_BLOCK_DESCENDANTS
                if (usable) {
                    if (!web.hasFocus()) web.requestFocus()
                } else if (web.hasFocus() || !tvFocused) {
                    web.clearFocus()
                    hostView.requestFocusFromTouch()
                    runCatching { tvFocus.requestFocus() }
                }
            }
            delay(600)
        }
    }

    fun enterVideo() {
        videoDismissed = false
        MaterialUi.runJs("window.__splVfsEnter&&window.__splVfsEnter()")
    }

    LaunchedEffect(state.video) {
        if (!state.video) {
            videoDismissed = false
        } else if (!videoDismissed) {
            delay(800)
            enterVideo()
        }
    }

    LaunchedEffect(state.title, state.artist) {
        if (state.hasTrack) {
            delay(2500)
            QueueCache.refresh("${state.title}|${state.artist}")
        }
    }

    Box(modifier = Modifier.fillMaxSize().focusRequester(tvFocus).onFocusChanged { tvFocused = it.hasFocus }.focusGroup()) {
        // On TV the pages underneath are removed, or the remote would walk into hidden items.
        if (showHome && !showVideo && screen != MaterialScreen.Player && (!tv || screen == MaterialScreen.None)) {
            // Home and Library side by side: swipe or tap Library / Home to switch.
            HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
                if (page == 0) {
                    MaterialHomeScreen(
                        onOpenArtist = { open(MaterialScreen.Artist(it)) },
                        onOpenCollection = { open(MaterialScreen.Collection(it)) },
                        onOpenWeb = { openWeb(it) },
                        onShowWeb = { showHome = false },
                        onLibrary = { pagerScope.launch { pager.animateScrollToPage(1) } }
                    )
                } else {
                    MaterialLibraryScreen(
                        onOpen = { item ->
                            when (item.kind) {
                                "artist" -> open(MaterialScreen.Artist(item.uri))
                                "album", "playlist" -> open(MaterialScreen.Collection(item.uri))
                                "track" -> open(MaterialScreen.Track(item.uri))
                                "prerelease" -> {}
                                else -> openWeb("/" + item.uri.split(":").drop(1).take(2).joinToString("/"))
                            }
                        },
                        onHome = { pagerScope.launch { pager.animateScrollToPage(0) } }
                    )
                }
            }
        }
        if (showVideo) {
            MaterialVideoPlayer(state = state, onDismiss = { videoDismissed = true })
        } else if (screen == MaterialScreen.None) {
            if (state.hasTrack) {
                MaterialMiniPlayer(
                    state = state,
                    onOpen = { if (state.video) enterVideo() else open(MaterialScreen.Player) },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                )
            }
            FloatingActionButton(
                onClick = { open(MaterialScreen.Search()) },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 20.dp, bottom = if (state.hasTrack) 100.dp else 24.dp)
            ) {
                Icon(TablerIcons.Search, contentDescription = tr("Search"))
            }
            if (!showHome) {
                FloatingActionButton(
                    onClick = { showHome = true },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .navigationBarsPadding()
                        .padding(end = 20.dp, bottom = if (state.hasTrack) 172.dp else 96.dp)
                ) {
                    Icon(TablerIcons.Home, contentDescription = tr("Home"))
                }
            }
        }

        AnimatedVisibility(
            visible = screen == MaterialScreen.Player && !showVideo,
            enter = slideInVertically { it },
            exit = slideOutVertically { it }
        ) {
            MaterialFullPlayer(
                state = state,
                onClose = { back() },
                onArtist = {
                    val name = state.artist
                    pagerScope.launch {
                        val uri = currentArtistUri()
                        // The player may have been closed while the lookup ran.
                        if (screen == MaterialScreen.Player) open(if (uri.isNotEmpty()) MaterialScreen.Artist(uri) else MaterialScreen.Search(name))
                    }
                },
                onSleepTimer = onSleepTimer
            )
        }

        when (val s = screen) {
            is MaterialScreen.Search -> MaterialSearchScreen(
                initialQuery = s.query,
                onClose = { back() },
                onOpenArtist = { open(MaterialScreen.Artist(it)) },
                onOpenWeb = { openWeb(it) },
                onOpenCollection = { open(MaterialScreen.Collection(it)) }
            )
            is MaterialScreen.Artist -> MaterialArtistScreen(
                uri = s.uri,
                onBack = { back() },
                onOpenWeb = { openWeb(it) },
                onOpenCollection = { open(MaterialScreen.Collection(it)) }
            )
            is MaterialScreen.Collection -> MaterialCollectionScreen(uri = s.uri, onBack = { back() }, onOpenArtist = { open(MaterialScreen.Artist(it)) })
            is MaterialScreen.Track -> MaterialTrackScreen(
                uri = s.uri,
                onBack = { back() },
                onOpenArtist = { open(MaterialScreen.Artist(it)) },
                onOpenCollection = { open(MaterialScreen.Collection(it)) }
            )
            else -> {}
        }
        // Pages opened from home, library or search keep the mini player on top, like Spotify.
        val page = screen
        // Account circle, top right, level with the SpotiFree title.
        if (showHome && !showVideo && screen != MaterialScreen.Player && (!tv || screen == MaterialScreen.None)) {
            ProfileCircle(onClick = { openProfile() }, modifier = Modifier.align(Alignment.TopEnd).padding(top = 4.dp, end = 20.dp))
        }
        if (!showVideo && state.hasTrack && (page is MaterialScreen.Artist || page is MaterialScreen.Collection || page is MaterialScreen.Track)) {
            MaterialMiniPlayer(
                state = state,
                onOpen = { if (state.video) enterVideo() else open(MaterialScreen.Player) },
                modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding()
            )
        }
    }
}

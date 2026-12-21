package com.project.lol.ui.materialui

import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.onFocusedBoundsChanged
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.launch

/** True on Android TV and other devices driven by a remote. */
fun isTvDevice(ctx: Context): Boolean =
    (ctx.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager)?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION

@Composable
fun isTv(): Boolean {
    val ctx = LocalContext.current
    return remember(ctx) { isTvDevice(ctx) }
}

/**
 * On TV, outlines whatever has the remote's focus. Put it on a parent: every focusable child
 * reports its bounds up, so buttons, rows and cards need no changes of their own.
 */
@OptIn(ExperimentalFoundationApi::class)
fun Modifier.tvFocusRing(): Modifier = composed {
    if (!isTv()) return@composed Modifier
    val color = MaterialTheme.colorScheme.primary
    var root by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var focused by remember { mutableStateOf<Rect?>(null) }
    Modifier
        .onGloballyPositioned { root = it }
        .onFocusedBoundsChanged { child ->
            val parent = root
            focused = if (child != null && child.isAttached && parent != null && parent.isAttached) {
                parent.localBoundingBoxOf(child, clipBounds = false)
            } else null
        }
        .drawWithContent {
            drawContent()
            focused?.let { r ->
                val gap = 3.dp.toPx()
                drawRoundRect(
                    color = color,
                    topLeft = Offset(r.left - gap, r.top - gap),
                    size = Size(r.width + gap * 2, r.height + gap * 2),
                    cornerRadius = CornerRadius(14.dp.toPx()),
                    style = Stroke(3.dp.toPx())
                )
            }
        }
}

/**
 * On TV, Down at the last row that is composed scrolls the list instead of jumping to the mini player
 * below it. Rows past the screen do not exist until scrolled to, so the remote could never reach them.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun Modifier.tvScrollDown(state: LazyListState): Modifier {
    if (!isTv()) return this
    val scope = rememberCoroutineScope()
    val step = with(LocalDensity.current) { 260.dp.toPx() }
    return this.focusProperties {
        exit = { dir ->
            if (dir == FocusDirection.Down && state.canScrollForward) {
                scope.launch { state.animateScrollBy(step) }
                FocusRequester.Cancel
            } else FocusRequester.Default
        }
    }
}

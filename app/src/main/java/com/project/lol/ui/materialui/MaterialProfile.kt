package com.project.lol.ui.materialui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.json.JSONObject

/** The account circle: picture (or initial) taken from the web player's user button. */
@Composable
fun ProfileCircle(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val profile by produceState("" to "") {
        val o = try { JSONObject(MaterialCalls.call("profile", JSONObject.quote(""))) } catch (_: Exception) { JSONObject() }
        value = o.optString("name", "") to o.optString("image", "")
    }
    val (name, image) = profile
    Box(
        modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (image.isNotEmpty()) RemoteImage(image, Modifier.fillMaxSize(), CircleShape)
        else Text(name.take(1).uppercase(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
    }
}

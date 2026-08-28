package com.hcg.gisviewer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.ZoomInMap
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hcg.gisviewer.model.FeatureInfo

/** ArcGIS-style feature popup: anchored above the bottom of the map, one feature per page. */
@Composable
fun FeatureInfoSheet(
    isLoading: Boolean,
    results: List<FeatureInfo>,
    error: String?,
    onDismiss: () -> Unit,
    onZoomTo: (FeatureInfo) -> Unit,
) {
    var index by remember(results) { mutableIntStateOf(0) }
    val safeIndex = if (results.isEmpty()) 0 else index.coerceIn(0, results.lastIndex)

    Box(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Surface(
            // Consume all touches on the card itself so they never fall through to the map below.
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 440.dp)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
            shape = RoundedCornerShape(14.dp),
            color = Color.White,
            shadowElevation = 16.dp,
        ) {
            Column(Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(HcgBlue)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.Place, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (results.isNotEmpty()) results[safeIndex].layerTitle else "Feature Info",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (results.size > 1) {
                            Text(
                                "Feature ${safeIndex + 1} of ${results.size}",
                                color = Color.White.copy(alpha = 0.78f),
                                fontSize = 11.sp,
                            )
                        }
                    }
                    if (results.isNotEmpty()) {
                        IconButton(onClick = { onZoomTo(results[safeIndex]) }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Filled.ZoomInMap, contentDescription = "Zoom to feature", tint = Color.White)
                        }
                        Spacer(Modifier.width(2.dp))
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
                    }
                }

                when {
                    isLoading -> Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = HcgBlue, strokeWidth = 3.dp, modifier = Modifier.size(28.dp))
                            Spacer(Modifier.height(8.dp))
                            Text("Querying…", color = Color.Gray, fontSize = 13.sp)
                        }
                    }
                    error != null -> Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.width(8.dp))
                        Text(error, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
                    }
                    results.isEmpty() -> Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.LocationOff, contentDescription = null, tint = Color.Gray)
                        Spacer(Modifier.width(8.dp))
                        Text("No features at this location.", color = Color.Gray, fontSize = 13.sp)
                    }
                    else -> {
                        val feature = results[safeIndex]
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .heightIn(max = 300.dp)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                        ) {
                            if (feature.attributes.isEmpty()) {
                                Text(
                                    "No attributes.",
                                    color = Color.Gray,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(vertical = 12.dp),
                                )
                            } else {
                                feature.attributes.forEach { (key, value) ->
                                    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                                        Text(
                                            key.replace('_', ' ').uppercase(),
                                            modifier = Modifier.weight(0.42f),
                                            color = Color(0xFF8A8F98),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            letterSpacing = 0.4.sp,
                                        )
                                        Text(
                                            value.ifBlank { "—" },
                                            modifier = Modifier.weight(0.58f),
                                            color = Color(0xFF1B1F24),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }
                            }
                        }

                        if (results.size > 1) {
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                IconButton(onClick = { index = (safeIndex - 1 + results.size) % results.size }) {
                                    Icon(Icons.Filled.ChevronLeft, contentDescription = "Previous feature", tint = HcgBlue)
                                }
                                Text("${safeIndex + 1} / ${results.size}", color = Color.Gray, fontSize = 12.sp)
                                IconButton(onClick = { index = (safeIndex + 1) % results.size }) {
                                    Icon(Icons.Filled.ChevronRight, contentDescription = "Next feature", tint = HcgBlue)
                                }
                            }
                        } else {
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                }
            }
        }
    }
}

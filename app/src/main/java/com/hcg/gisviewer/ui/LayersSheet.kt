package com.hcg.gisviewer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ZoomInMap
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.hcg.gisviewer.wms.HARYANA_GAS_LAYERS
import com.hcg.gisviewer.wms.legendGraphicUrl
import kotlin.math.roundToInt

@Composable
fun LayersSheet(
    visibleLayers: Set<String>,
    onToggle: (String) -> Unit,
    onSelectAll: () -> Unit,
    onClearAll: () -> Unit,
    onZoomToLayer: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Layers", color = HcgBlue) },
        text = {
            Column {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onSelectAll) { Text("Select all", color = HcgBlue) }
                    TextButton(onClick = onClearAll) { Text("Clear all", color = HcgBlue) }
                }
                LazyColumn(Modifier.height(460.dp)) {
                    items(HARYANA_GAS_LAYERS) { layer ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = layer.name in visibleLayers,
                                onCheckedChange = { onToggle(layer.name) },
                            )
                            // Row 1: checkbox + name. Row 2: legend, left-aligned with the name
                            // above it (both are children of this same start-aligned Column;
                            // the legend box only pads top/end/bottom so its image's left edge
                            // lines up exactly with the name's left edge, not inset by padding).
                            Column(modifier = Modifier.weight(1f).padding(end = 4.dp)) {
                                Text(layer.title, fontSize = 14.sp)
                                Spacer(Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .background(Color(0xFFF2F2F5), RoundedCornerShape(4.dp))
                                        .padding(top = 4.dp, end = 4.dp, bottom = 4.dp),
                                ) {
                                    // Legend graphic at 2.5x its downloaded resolution — many come
                                    // back tiny (single small icons) and are hard to read at 1:1.
                                    ScaledImage(
                                        url = legendGraphicUrl(layer.name),
                                        contentDescription = "${layer.title} legend",
                                        scale = 2.5f,
                                    )
                                }
                            }
                            IconButton(onClick = { onZoomToLayer(layer.name) }, modifier = Modifier.size(36.dp)) {
                                Icon(
                                    Icons.Filled.ZoomInMap,
                                    contentDescription = "Zoom to ${layer.title}",
                                    tint = HcgBlue,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done", color = HcgBlue) }
        }
    )
}

/** Renders [url] at [scale]x its natural/downloaded pixel size — both visually and in the
 *  layout footprint it reserves, so surrounding content wraps around the enlarged size. */
@Composable
private fun ScaledImage(url: String, contentDescription: String, scale: Float) {
    Layout(
        content = {
            AsyncImage(
                model = url,
                contentDescription = contentDescription,
                contentScale = ContentScale.None,
            )
        }
    ) { measurables, _ ->
        val placeable = measurables.first().measure(Constraints())
        val width = (placeable.width * scale).roundToInt()
        val height = (placeable.height * scale).roundToInt()
        layout(width, height) {
            placeable.placeRelativeWithLayer(0, 0) {
                scaleX = scale
                scaleY = scale
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0f)
            }
        }
    }
}

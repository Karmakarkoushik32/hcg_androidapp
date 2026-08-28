package com.hcg.gisviewer.state

import com.hcg.gisviewer.model.FeatureInfo
import com.hcg.gisviewer.wms.DEFAULT_VISIBLE_LAYERS
import org.osmdroid.util.BoundingBox

data class MapUiState(
    val visibleLayers: Set<String> = DEFAULT_VISIBLE_LAYERS,
    val layersSheetVisible: Boolean = false,
    val isQuerying: Boolean = false,
    val resultsVisible: Boolean = false,
    val featureResults: List<FeatureInfo> = emptyList(),
    val queryError: String? = null,
    /** One-shot "zoom to layer" request from the layers sheet; consumed by the map once applied. */
    val pendingZoomBounds: BoundingBox? = null,
)

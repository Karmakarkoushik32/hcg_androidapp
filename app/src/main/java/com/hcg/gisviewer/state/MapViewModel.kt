package com.hcg.gisviewer.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hcg.gisviewer.wms.GA_BOUNDARY_LAYER
import com.hcg.gisviewer.wms.HARYANA_GAS_LAYERS
import com.hcg.gisviewer.wms.NON_QUERYABLE_LAYERS
import com.hcg.gisviewer.wms.WMS_BASE_URL
import com.hcg.gisviewer.wms.WmsClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.osmdroid.util.BoundingBox

class MapViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(MapUiState())
    val uiState: StateFlow<MapUiState> = _uiState.asStateFlow()

    init {
        // Land on the GA boundary's extent rather than a hardcoded lat/lon/zoom.
        zoomToLayer(GA_BOUNDARY_LAYER)
    }

    fun toggleLayer(layerName: String) {
        _uiState.update { state ->
            val visible = if (layerName in state.visibleLayers) {
                state.visibleLayers - layerName
            } else {
                state.visibleLayers + layerName
            }
            state.copy(visibleLayers = visible)
        }
    }

    fun setAllLayersVisible(visible: Boolean) {
        _uiState.update {
            it.copy(visibleLayers = if (visible) HARYANA_GAS_LAYERS.map { l -> l.name }.toSet() else emptySet())
        }
    }

    fun showLayersSheet(show: Boolean) {
        _uiState.update { it.copy(layersSheetVisible = show) }
    }

    fun dismissResults() {
        _uiState.update { it.copy(resultsVisible = false, featureResults = emptyList(), queryError = null) }
    }

    /** Fetches the layer's extent from GetCapabilities and asks the map to zoom to it. */
    fun zoomToLayer(layerName: String) {
        viewModelScope.launch {
            runCatching { WmsClient.getLayerBoundingBox(WMS_BASE_URL, layerName) }
                .onSuccess { bounds ->
                    if (bounds != null) {
                        _uiState.update { it.copy(pendingZoomBounds = bounds, layersSheetVisible = false) }
                    }
                }
        }
    }

    /** Called once the map has applied [MapUiState.pendingZoomBounds]. */
    fun consumePendingZoom() {
        _uiState.update { it.copy(pendingZoomBounds = null) }
    }

    fun queryFeatureInfo(bbox: BoundingBox, viewWidthPx: Int, viewHeightPx: Int, tapX: Int, tapY: Int) {
        val visible = _uiState.value.visibleLayers
        val queryable = HARYANA_GAS_LAYERS.map { it.name }.filter { it in visible && it !in NON_QUERYABLE_LAYERS }
        if (queryable.isEmpty()) return

        _uiState.update { it.copy(isQuerying = true, resultsVisible = true, queryError = null) }
        viewModelScope.launch {
            runCatching {
                WmsClient.getFeatureInfo(
                    baseUrl = WMS_BASE_URL,
                    queryLayers = queryable,
                    bbox = bbox,
                    viewWidthPx = viewWidthPx,
                    viewHeightPx = viewHeightPx,
                    tapX = tapX,
                    tapY = tapY,
                    layerTitles = HARYANA_GAS_LAYERS.associate { it.name to it.title },
                )
            }.onSuccess { results ->
                _uiState.update { it.copy(isQuerying = false, featureResults = results) }
            }.onFailure { error ->
                _uiState.update { it.copy(isQuerying = false, queryError = error.message ?: "Query failed") }
            }
        }
    }
}

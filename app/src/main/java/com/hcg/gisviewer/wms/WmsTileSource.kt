package com.hcg.gisviewer.wms

import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.util.MapTileIndex

/**
 * A WMS 1.1.1 GetMap raster tile source for a single layer. Each visible layer gets its own
 * [WmsTileSource]/overlay, named deterministically from the layer name, so toggling one layer's
 * visibility never touches the tiles already fetched (and disk-cached) for any other layer —
 * no full-map re-render or re-fetch on a single checkbox toggle.
 */
class WmsTileSource(
    private val baseUrl: String,
    private val layerName: String,
) : OnlineTileSourceBase(
    "HCG_${layerName.replace(':', '_')}",
    0,
    WMS_MAX_ZOOM,
    256,
    ".png",
    arrayOf(baseUrl),
) {
    override fun getTileURLString(pMapTileIndex: Long): String {
        val zoom = MapTileIndex.getZoom(pMapTileIndex)
        val x = MapTileIndex.getX(pMapTileIndex)
        val y = MapTileIndex.getY(pMapTileIndex)

        val tilesPerAxis = 1 shl zoom
        val tileSizeMeters = (2 * WEB_MERCATOR_HALF_WORLD) / tilesPerAxis
        val minX = -WEB_MERCATOR_HALF_WORLD + x * tileSizeMeters
        val maxX = minX + tileSizeMeters
        val maxY = WEB_MERCATOR_HALF_WORLD - y * tileSizeMeters
        val minY = maxY - tileSizeMeters

        return buildString {
            append(baseUrl)
            append("?service=WMS&version=1.1.1&request=GetMap")
            append("&layers=").append(layerName)
            append("&styles=")
            append("&bbox=").append(minX).append(',').append(minY).append(',').append(maxX).append(',').append(maxY)
            append("&width=256&height=256")
            append("&srs=EPSG:3857")
            append("&format=image/png")
            append("&transparent=true")
        }
    }
}

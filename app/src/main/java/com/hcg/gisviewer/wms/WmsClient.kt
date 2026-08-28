package com.hcg.gisviewer.wms

import com.hcg.gisviewer.model.FeatureInfo
import com.hcg.gisviewer.model.GeometryType
import java.io.StringReader
import java.net.HttpURLConnection
import java.net.URL
import javax.xml.parsers.DocumentBuilderFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.w3c.dom.Element
import org.xml.sax.InputSource

/** Pixel radius searched around a tap point for GetFeatureInfo — see [WmsClient.getFeatureInfo]. */
private const val TAP_HIT_TOLERANCE_PX = 15

/** Queries GeoServer's WMS GetFeatureInfo/GetCapabilities and parses the responses. */
object WmsClient {

    /** Layer name -> WGS84 extent, lazily fetched from GetCapabilities and cached for "zoom to layer". */
    private var cachedLayerBounds: Map<String, BoundingBox>? = null

    /** The WGS84 extent of one layer, as published in GetCapabilities' `LatLonBoundingBox`. */
    suspend fun getLayerBoundingBox(baseUrl: String, layerName: String): BoundingBox? =
        getLayerBoundingBoxes(baseUrl)[layerName]

    private suspend fun getLayerBoundingBoxes(baseUrl: String): Map<String, BoundingBox> = withContext(Dispatchers.IO) {
        cachedLayerBounds?.let { return@withContext it }

        val url = "$baseUrl?service=WMS&version=1.1.1&request=GetCapabilities"
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = 10_000
        connection.readTimeout = 15_000
        val xml = try {
            check(connection.responseCode == HttpURLConnection.HTTP_OK) {
                "GetCapabilities failed: HTTP ${connection.responseCode}"
            }
            connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }

        parseLayerBoundingBoxes(xml).also { cachedLayerBounds = it }
    }

    private fun parseLayerBoundingBoxes(xml: String): Map<String, BoundingBox> {
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(InputSource(StringReader(xml)))
        val layerNodes = document.getElementsByTagName("Layer")
        val result = mutableMapOf<String, BoundingBox>()
        for (i in 0 until layerNodes.length) {
            val layerElement = layerNodes.item(i) as? Element ?: continue
            val name = (layerElement.getElementsByTagName("Name").item(0) as? Element)?.textContent?.trim().orEmpty()
            val bboxElement = layerElement.getElementsByTagName("LatLonBoundingBox").item(0) as? Element
            if (name.isEmpty() || bboxElement == null) continue

            val minX = bboxElement.getAttribute("minx").toDoubleOrNull()
            val minY = bboxElement.getAttribute("miny").toDoubleOrNull()
            val maxX = bboxElement.getAttribute("maxx").toDoubleOrNull()
            val maxY = bboxElement.getAttribute("maxy").toDoubleOrNull()
            if (minX == null || minY == null || maxX == null || maxY == null) continue

            result[name] = BoundingBox(maxY, maxX, minY, minX)
        }
        return result
    }

    suspend fun getFeatureInfo(
        baseUrl: String,
        queryLayers: List<String>,
        bbox: BoundingBox,
        viewWidthPx: Int,
        viewHeightPx: Int,
        tapX: Int,
        tapY: Int,
        layerTitles: Map<String, String>,
    ): List<FeatureInfo> = withContext(Dispatchers.IO) {
        if (queryLayers.isEmpty() || viewWidthPx <= 0 || viewHeightPx <= 0) return@withContext emptyList()

        val (minX, minY) = lonLatToWebMercator(bbox.lonWest, bbox.latSouth)
        val (maxX, maxY) = lonLatToWebMercator(bbox.lonEast, bbox.latNorth)
        val layers = queryLayers.joinToString(",")

        val url = buildString {
            append(baseUrl)
            append("?service=WMS&version=1.1.1&request=GetFeatureInfo")
            append("&layers=").append(layers)
            append("&query_layers=").append(layers)
            append("&bbox=").append(minX).append(',').append(minY).append(',').append(maxX).append(',').append(maxY)
            append("&width=").append(viewWidthPx)
            append("&height=").append(viewHeightPx)
            append("&x=").append(tapX)
            append("&y=").append(tapY)
            append("&srs=EPSG:3857")
            append("&info_format=application/json")
            append("&feature_count=25")
            // Widen the hit-test radius around the tap point (GeoServer vendor param, in pixels) —
            // an exact-pixel match is nearly impossible to hit on a touchscreen for thin lines
            // (pipelines) or small point markers (valves).
            append("&buffer=").append(TAP_HIT_TOLERANCE_PX)
        }

        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = 10_000
        connection.readTimeout = 10_000
        try {
            check(connection.responseCode == HttpURLConnection.HTTP_OK) {
                "GetFeatureInfo failed: HTTP ${connection.responseCode}"
            }
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            parseFeatureCollection(body, layerTitles)
        } finally {
            connection.disconnect()
        }
    }

    private fun parseFeatureCollection(body: String, layerTitles: Map<String, String>): List<FeatureInfo> {
        val root = JSONObject(body)
        val features = root.optJSONArray("features") ?: JSONArray()
        val geographic = isGeographicCrs(root)

        val results = mutableListOf<FeatureInfo>()
        for (i in 0 until features.length()) {
            val feature = features.getJSONObject(i)
            val id = feature.optString("id", "")
            val layerName = if (id.contains('.')) id.substringBeforeLast('.') else id
            val layerTitle = layerTitles[layerName] ?: layerName

            val attributes = mutableListOf<Pair<String, String>>()
            feature.optJSONObject("properties")?.let { properties ->
                properties.keys().forEach { key ->
                    attributes += key to properties.opt(key)?.toString().orEmpty()
                }
            }

            val (geometryType, points) = feature.optJSONObject("geometry")
                ?.let { parseGeometry(it, geographic) }
                ?: (GeometryType.UNKNOWN to emptyList())

            results += FeatureInfo(
                id = id,
                layerName = layerName,
                layerTitle = layerTitle,
                attributes = attributes,
                geometryType = geometryType,
                points = points,
            )
        }
        return results
    }

    private fun isGeographicCrs(root: JSONObject): Boolean {
        val crsName = root.optJSONObject("crs")?.optJSONObject("properties")?.optString("name").orEmpty()
        return crsName.contains("4326") || crsName.contains("CRS84")
    }

    private fun parseGeometry(geometry: JSONObject, geographic: Boolean): Pair<GeometryType, List<GeoPoint>> {
        val type = geometry.optString("type")
        val coordinates = geometry.optJSONArray("coordinates") ?: return GeometryType.UNKNOWN to emptyList()

        fun toGeoPoint(pair: JSONArray): GeoPoint {
            val a = pair.getDouble(0)
            val b = pair.getDouble(1)
            val (lon, lat) = if (geographic) a to b else webMercatorToLonLat(a, b)
            return GeoPoint(lat, lon)
        }

        fun ring(array: JSONArray): List<GeoPoint> = (0 until array.length()).map { toGeoPoint(array.getJSONArray(it)) }

        return when (type) {
            "Point" -> GeometryType.POINT to listOf(toGeoPoint(coordinates))
            "MultiPoint" -> GeometryType.POINT to ring(coordinates)
            "LineString" -> GeometryType.LINE to ring(coordinates)
            "MultiLineString" -> GeometryType.LINE to ring(coordinates.optJSONArray(0) ?: JSONArray())
            "Polygon" -> GeometryType.POLYGON to ring(coordinates.optJSONArray(0) ?: JSONArray())
            "MultiPolygon" -> {
                val firstPolygon = coordinates.optJSONArray(0) ?: JSONArray()
                GeometryType.POLYGON to ring(firstPolygon.optJSONArray(0) ?: JSONArray())
            }
            else -> GeometryType.UNKNOWN to emptyList()
        }
    }
}

package com.hcg.gisviewer.model

import org.osmdroid.util.GeoPoint

/** One feature returned by GetFeatureInfo, with its attributes and geometry for highlighting. */
data class FeatureInfo(
    val id: String,
    val layerName: String,
    val layerTitle: String,
    val attributes: List<Pair<String, String>>,
    val geometryType: GeometryType,
    /** Outer ring / line / point vertices, in WGS84. For POLYGON this is the outer ring only. */
    val points: List<GeoPoint>,
)

enum class GeometryType { POINT, LINE, POLYGON, UNKNOWN }

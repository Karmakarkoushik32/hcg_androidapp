package com.hcg.gisviewer.wms

import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.tan

/** Half the circumference of the Web Mercator (EPSG:3857) projected world, in meters. */
const val WEB_MERCATOR_HALF_WORLD = 20037508.342789244

/** Converts WGS84 degrees to EPSG:3857 meters (x = easting, y = northing). */
fun lonLatToWebMercator(lon: Double, lat: Double): Pair<Double, Double> {
    val x = lon * WEB_MERCATOR_HALF_WORLD / 180.0
    val clampedLat = lat.coerceIn(-85.05112878, 85.05112878)
    val y = ln(tan((90.0 + clampedLat) * PI / 360.0)) / (PI / 180.0) * WEB_MERCATOR_HALF_WORLD / 180.0
    return x to y
}

/** Converts EPSG:3857 meters back to WGS84 degrees, returned as (lon, lat). */
fun webMercatorToLonLat(x: Double, y: Double): Pair<Double, Double> {
    val lon = x / WEB_MERCATOR_HALF_WORLD * 180.0
    val lat = 180.0 / PI * (2 * atan(exp(y / WEB_MERCATOR_HALF_WORLD * PI)) - PI / 2)
    return lon to lat
}

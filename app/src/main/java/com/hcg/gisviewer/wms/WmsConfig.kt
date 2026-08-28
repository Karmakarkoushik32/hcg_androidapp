package com.hcg.gisviewer.wms

/** GeoServer WMS endpoint for the Haryana City Gas GIS system. */
const val WMS_BASE_URL = "https://gis.hcgonline.co.in/geoserver/wms"

/** One queryable WMS layer, as published by the `haryanagas` workspace. */
data class WmsLayer(
    val name: String,
    val title: String,
)

/**
 * All queryable `haryanagas:*` data layers from GetCapabilities, excluding the two
 * raster basemap-imagery layers (Gurgaon-1 IGL / Gurgaon-2 HCG), which aren't feature
 * layers and return no GetFeatureInfo attributes.
 */
val HARYANA_GAS_LAYERS: List<WmsLayer> = listOf(
    WmsLayer("haryanagas:ca_boundary", "CA Boundary"),
    WmsLayer("haryanagas:cascade", "Cascade"),
    WmsLayer("haryanagas:cgs", "CGS"),
    WmsLayer("haryanagas:ci", "CI"),
    WmsLayer("haryanagas:cng_boundary", "CNG Boundary"),
    WmsLayer("haryanagas:cng_station", "CNG Station"),
    WmsLayer("haryanagas:compressor", "Compressor"),
    WmsLayer("haryanagas:connection_pit", "Connection Pit"),
    WmsLayer("haryanagas:depth", "Depth"),
    WmsLayer("haryanagas:dispenser", "Dispenser"),
    WmsLayer("haryanagas:dpng_survey", "DPNG Survey"),
    WmsLayer("haryanagas:drs", "DRS"),
    WmsLayer("haryanagas:electric_pole", "Electric Pole"),
    WmsLayer("haryanagas:fieldasset", "Field Asset"),
    WmsLayer("haryanagas:ga_boundary", "GA Boundary"),
    WmsLayer("haryanagas:gas_leak", "Gas Leak"),
    WmsLayer("haryanagas:house", "House"),
    WmsLayer("haryanagas:incident_reporting", "Incident Reporting"),
    WmsLayer("haryanagas:line", "Line"),
    WmsLayer("haryanagas:mdpe_pipeline", "MDPE Pipeline"),
    WmsLayer("haryanagas:odorizer", "Odorizer"),
    WmsLayer("haryanagas:offset_tbl", "Offset"),
    WmsLayer("haryanagas:pole_marker", "Pole Marker"),
    WmsLayer("haryanagas:rcc_marker", "RCC Marker"),
    WmsLayer("haryanagas:road", "Road"),
    WmsLayer("haryanagas:steel_pipelin", "Steel Pipeline Category"),
    WmsLayer("haryanagas:steel_pipeline", "Steel Pipeline"),
    WmsLayer("haryanagas:steel_valve", "Steel Valve"),
    WmsLayer("haryanagas:survey", "Survey"),
    WmsLayer("haryanagas:tlp", "TLP"),
    WmsLayer("haryanagas:valve", "Valve"),
    WmsLayer("haryanagas:wall", "Wall"),
)

const val CA_BOUNDARY_LAYER = "haryanagas:ca_boundary"
const val GA_BOUNDARY_LAYER = "haryanagas:ga_boundary"

/** The two boundary layers are the primary/default view; other layers start off to keep it readable. */
val DEFAULT_VISIBLE_LAYERS: Set<String> = setOf(CA_BOUNDARY_LAYER, GA_BOUNDARY_LAYER)

/** Highest zoom level the WMS tile source and the map view will request/allow — building-level detail. */
const val WMS_MAX_ZOOM = 22

/** Administrative boundary layers rendered for context but not meaningful to query via GetFeatureInfo. */
val NON_QUERYABLE_LAYERS: Set<String> = setOf(CA_BOUNDARY_LAYER, GA_BOUNDARY_LAYER)

/** GetLegendGraphic URL for a layer's default style, at the given scale denominator. */
fun legendGraphicUrl(layerName: String, scale: Int = 50): String =
    "$WMS_BASE_URL?REQUEST=GetLegendGraphic&VERSION=1.0.0&FORMAT=image/png&LAYER=$layerName&scale=$scale"

# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this is

An Android app (`com.hcg.gisviewer`, app name "Haryana City Gas") that renders GeoServer WMS
layers for Haryana City Gas's pipeline network over an OSM basemap, lets a field user toggle
individual data layers, tap the map to run GetFeatureInfo, and view/zoom-to the returned
features. Single-module Gradle project (Kotlin + Jetpack Compose), no backend of its own — the
whole data layer is one external GeoServer WMS endpoint (`haryanagas` workspace) it talks to
directly over HTTP.

## Commands

Build/run via Gradle wrapper from the project root:

```
./gradlew assembleDebug          # build debug APK
./gradlew installDebug           # build and install on connected device/emulator
./gradlew test                   # unit tests (app/src/test)
./gradlew connectedAndroidTest   # instrumented tests (app/src/androidTest), needs a device/emulator
./gradlew test --tests "com.hcg.gisviewer.SomeTest"   # single unit test class
```

There is currently no meaningful test suite (`app/src/test`/`app/src/androidTest` are the
default Android-template placeholders) and no lint/CI config beyond the standard AGP lint task
(`./gradlew lint`).

## Architecture

**Two activities, one screen.** `SplashActivity` (launcher) shows the brand splash for a fixed
delay then starts `MainActivity`, which just hosts the single Compose screen, `MapScreen`. There
is no navigation graph — this is intentionally a one-screen app.

**State flow:** `MapScreen` (ui/) holds the `MapView` (osmdroid) via `AndroidView` and owns all
Android-side objects (map, overlays, location provider). `MapViewModel` (state/) is pure state +
WMS calls, exposed as one `MapUiState` StateFlow. `MapScreen`'s Compose `update` block reconciles
the imperative osmdroid `MapView` against `uiState` on every recomposition — this is the
integration point between the reactive Compose state and the imperative osmdroid view, and is the
first place to look when a UI toggle isn't reflected on the map.

**Layer overlays are persistent and keyed by layer name** (`layerOverlays` map in `MapScreen`).
Each visible `haryanagas:*` layer gets its own `WmsTileSource` → `MapTileProviderBasic` →
`TilesOverlay`, added/removed individually as `visibleLayers` changes. This is deliberate: it
lets each layer's tiles cache independently on disk and means toggling one checkbox never
re-fetches or re-renders any other layer. Don't collapse this into a single shared overlay/tile
source without preserving that property.

**wms/ is the GeoServer integration boundary**, split by concern:
- `WmsConfig.kt` — the base URL, the static list of queryable `haryanagas:*` layers
  (`HARYANA_GAS_LAYERS`), which of those are non-queryable boundary layers, and default
  visibility. Layer names/titles are hardcoded here rather than derived from GetCapabilities at
  runtime — adding a new GeoServer layer means adding it here too.
- `WmsTileSource.kt` — turns osmdroid tile x/y/z into a WMS 1.1.1 GetMap request per 256×256 tile.
- `WmsClient.kt` — GetCapabilities (for layer bounding boxes, cached in-memory after first fetch)
  and GetFeatureInfo (tap-to-query, `application/json` format, GeoJSON parsed into `FeatureInfo`).
  Handles both EPSG:4326 and EPSG:3857 feature responses from GeoServer.
- `GeoMercator.kt` — WGS84 ↔ EPSG:3857 conversion, since WMS requests are always built in Web
  Mercator meters regardless of what osmdroid gives you in lat/lon.

**Tap-to-query flow:** a tap on the map (`Overlay.onSingleTapConfirmed` in `MapScreen`) calls
`MapViewModel.queryFeatureInfo` with the current map bounding box and tap pixel coords. The
ViewModel queries only layers that are both currently visible and queryable (excludes boundary
layers via `NON_QUERYABLE_LAYERS`), and results drive both the `FeatureInfoSheet` bottom sheet and
temporary highlight overlays (`Marker`/`Polyline`/`Polygon`) drawn back onto the map.

**"Zoom to layer"** (from `LayersSheet`, and the initial GA-boundary zoom on launch) is a one-shot
flow through `MapUiState.pendingZoomBounds`: the ViewModel fetches a layer's extent from
GetCapabilities and sets it; `MapScreen` observes it, applies `zoomToBoundingBox`, then calls back
`consumePendingZoom()` to clear it. Follow this same one-shot-field pattern for any other
"do a single imperative thing to the MapView" request driven from ViewModel state.

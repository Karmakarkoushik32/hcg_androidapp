# Project notes

In-repo notes that aren't derivable from the code itself. See `CLAUDE.md` for architecture and
build commands, and `.claude/skills/android-build/` for the build/run skill.

## Data source

- All map data (basemap tiles excepted) comes from one live external GeoServer instance:
  `https://gis.hcgonline.co.in/geoserver/wms`, workspace `haryanagas`. There is no staging/mock
  server and no local fixture data — development and testing both hit production GIS data.
- The queryable layer list (`HARYANA_GAS_LAYERS` in `WmsConfig.kt`) is hand-maintained against
  that server's `GetCapabilities` output, not fetched dynamically. If GeoServer adds, renames, or
  removes a `haryanagas:*` layer, `WmsConfig.kt` needs a matching manual update.
- Two raster basemap-imagery layers exist on the server (Gurgaon-1 IGL / Gurgaon-2 HCG) that are
  deliberately excluded from `HARYANA_GAS_LAYERS` — they're not feature layers and return nothing
  useful from GetFeatureInfo.

## Branding / product

- App display name "Haryana City Gas"; package/applicationId `com.hcg.gisviewer`. The splash
  screen and top bar both hardcode the brand name and logo (`hcg_logo.png`) rather than pulling
  from a resource that's meant to be swapped per-deployment — treat this as single-tenant.
- Default map center/zoom (`START_LAT`/`START_LON` in `MapScreen.kt`) is Gurgaon, Haryana — HCG's
  service area — but the actual initial view is overridden immediately by zooming to the GA
  boundary layer's extent (`MapViewModel.init`), so changing those constants mostly only affects
  the brief moment before that zoom completes.

## Repo hygiene

- `local.properties`, `.gradle/`, `.idea/`, and build outputs are gitignored — a fresh clone
  needs Android Studio (or a hand-written `local.properties`) to set `sdk.dir` before building.
- No CI configured yet.

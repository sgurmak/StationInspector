# Networking & APIs

## API 1: OpenRouteService (ORS)

- **Base URL**: `https://api.heigit.org/` (the old `api.openrouteservice.org` host was shut down on 2026-11-24 and answers `410 Gone`; same API key works on the new host)
- **Auth**: API key in the `Authorization` header from `BuildConfig.ORS_API_KEY` (sourced from `local.properties` — not hardcoded)
- **Timeouts**: connect 45s, read 45s
- **Logging**: `HttpLoggingInterceptor.Level.BODY` **only in debug** (`BuildConfig.DEBUG`); `Level.NONE` in release so keys/payloads never hit Logcat
- **DI**: `NetworkModule` → OkHttpClient → Retrofit → `OrsApiService`
- **Return types**: `RouteRepository` maps ORS responses to **domain** types (`RouteSegment`, `OptimizedRoute`, `GeoCoordinate`) — no DTOs/entities leak out. The order reconstruction is the pure, tested `reconstructOptimizedOrder`.

### Endpoints

| Method | Path | DTO | Purpose |
|---|---|---|---|
| `POST` | `openrouteservice/v2/directions/driving-car` | `DirectionsRequest` → `DirectionsResponse` | Driving directions with encoded polyline geometry |
| `POST` | `vroom/v0` | `OptimizationRequest` → `OptimizationResponse` | VROOM-based route optimization (TSP solver) |
| `GET` | `pelias/v1/search?text=` | — → `GeocodeResponse` | Geocode station names to lat/lon coordinates |

### DTOs

- `DirectionsRequest` — `coordinates: List<List<Double>>` (lon,lat pairs)
- `DirectionsResponse` → `RouteDto` → `RouteSummaryDto` (distance, duration) + geometry string
- `OptimizationRequest` — `jobs: List<JobDto>` + `vehicles: List<VehicleDto>`
- `OptimizationResponse` → `OptRouteDto` → `OptStepDto` (type: start/job/end, id, distance, duration)
- `GeocodeResponse` → `GeocodeFeature` → `GeocodeGeometry` (coordinates: lon,lat)

**Note**: ORS uses [longitude, latitude] coordinate order (GeoJSON convention).

---

## API 2: Mapy.cz Geocoding

- **Base URL**: `https://api.mapy.cz/`
- **Auth**: API key as `apikey` query parameter (from `local.properties` → `BuildConfig.MAPY_CZ_API_KEY`)
- **Timeouts**: connect 45s, read 45s (aligned with ORS); body logging DEBUG-gated
- **DI**: `AppModule` → separate OkHttpClient (auth interceptor) → Retrofit → `MapyCzApi`
- **Return type**: `MapyCzRepository.searchLocation(query)` returns `List<PoiLocation>` (domain), not a UI model; the UI maps `PoiLocation` → `PoiItem`.

### Endpoints

| Method | Path | Purpose |
|---|---|---|
| `GET` | `v1/geocode?query=` | Location search for adding POIs to routes |

### Response Structure

```
MapyCzResponse
  └── items: List<MapyCzItem>
        ├── name: String
        ├── label: String?
        ├── position: MapyCzPosition (lon, lat)
        └── regionalStructure: List<MapyCzRegion>
              ├── type: "regional.municipality" → city
              ├── type: "regional.street" → street
              ├── type: "regional.address" → house number
              └── type: "regional.region" / "regional.district" → region
```

---

## API 3: Mapy.cz Map Tiles

- **URL pattern**: `https://api.mapy.cz/v1/maptiles/basic/256/{z}/{x}/{y}?apikey=...`
- **Auth**: API key from `BuildConfig.MAPY_CZ_API_KEY` (in `MapWidget.kt`'s tile source — not hardcoded)
- **Consumer**: osmdroid's custom `OnlineTileSourceBase`
- **Zoom range**: 0–19; **Tile size**: 256px PNG
- **Cache**: 7-day tile expiration (`Configuration.expirationOverrideDuration`) so panning the same area doesn't re-download tiles (battery/network)

### Map Configuration (osmdroid)

- Default center: 49.8175°N, 15.4730°E (Czechia)
- Default zoom: 8
- Scroll bounds: N 51.05 / S 48.55 / W 12.09 / E 18.86 (Czech Republic)
- Min zoom: 7
- Multi-touch zoom: enabled
- Built-in zoom controls: disabled

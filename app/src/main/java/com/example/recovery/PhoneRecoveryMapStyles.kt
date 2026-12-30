package com.example.recovery

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.FillExtrusionLayer
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point
import org.maplibre.geojson.Polygon
import java.util.Locale
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

object PhoneRecoveryMapStyles {
    const val STANDARD_STYLE_URI = "https://tiles.openfreemap.org/styles/liberty"
    const val OPENFREEMAP_TILEJSON = "https://tiles.openfreemap.org/planet"
    const val OPENFREEMAP_GLYPHS = "https://tiles.openfreemap.org/fonts/{fontstack}/{range}.pbf"

    const val SOURCE_ACC = "recovery-accuracy-source"
    const val SOURCE_TRAIL = "recovery-trail-source"
    const val SOURCE_PIN = "recovery-pin-source"

    const val LAYER_ACC_FILL = "recovery-accuracy-fill"
    const val LAYER_ACC_STROKE = "recovery-accuracy-stroke"
    const val LAYER_TRAIL_GLOW = "recovery-trail-glow"
    const val LAYER_TRAIL_DOTS = "recovery-trail-dots"
    const val LAYER_PIN_PULSE = "recovery-pin-pulse"
    const val LAYER_PIN_CORE = "recovery-pin-core"
    const val LAYER_PIN_INNER = "recovery-pin-inner"
    const val LAYER_3D_BUILDINGS = "recovery-3d-buildings-extra"

    fun buildStyleBuilder(
        mode: RecoveryMapMode,
        isDarkMode: Boolean,
        enable3DBuildings: Boolean
    ): Style.Builder {
        return when (mode) {
            RecoveryMapMode.STANDARD -> Style.Builder().fromUri(STANDARD_STYLE_URI)
            RecoveryMapMode.MEGACHAT -> Style.Builder().fromJson(buildMegaChatPlanetStyleJson(isDarkMode, enable3DBuildings))
            RecoveryMapMode.SATELLITE -> Style.Builder().fromJson(buildSatelliteStyleJson(withLabels = false))
            RecoveryMapMode.HYBRID -> Style.Builder().fromJson(buildSatelliteStyleJson(withLabels = true))
            RecoveryMapMode.TERRAIN -> Style.Builder().fromJson(buildTerrainStyleJson())
        }
    }

    /**
     * Builds authentic custom vector MapLibre GL Style JSON for "MegaChat" style:
     * - Light or Dark purple/blue planet palette
     * - Bold town/village/city labels, smaller ward/suburb/road labels
     * - Optional 3D building extrusions on OpenFreeMap `building` source layer
     */
    private fun buildMegaChatPlanetStyleJson(isDarkMode: Boolean, enable3DBuildings: Boolean): String {
        val bg = if (isDarkMode) "#0E0A1D" else "#F4F1FE"
        val water = if (isDarkMode) "#151D44" else "#BFD4FF"
        val park = if (isDarkMode) "#171433" else "#E5DEFB"
        val buildingFill = if (isDarkMode) "#24194A" else "#DED6F7"
        val building3D = if (isDarkMode) "#3F297A" else "#9E84E8"
        val roadCasing = if (isDarkMode) "#1F143D" else "#FFFFFF"
        val roadMinor = if (isDarkMode) "#2F2157" else "#DDD4F8"
        val roadMajor = if (isDarkMode) "#5835A8" else "#B79DF4"
        val placeText = if (isDarkMode) "#F5F3FF" else "#29105E"
        val placeHalo = if (isDarkMode) "#0E0A1D" else "#FFFFFF"
        val wardText = if (isDarkMode) "#B9A5F5" else "#5D4B8C"
        val roadText = if (isDarkMode) "#A391E0" else "#6B5A96"

        val root = buildJsonObject {
            put("version", 8)
            put("name", if (isDarkMode) "MegaChat Planet Dark" else "MegaChat Planet Light")
            put("glyphs", OPENFREEMAP_GLYPHS)
            put("sources", buildJsonObject {
                put("openmaptiles", buildJsonObject {
                    put("type", "vector")
                    put("url", OPENFREEMAP_TILEJSON)
                })
            })
            put("layers", buildJsonArray {
                // Background
                add(buildJsonObject {
                    put("id", "background")
                    put("type", "background")
                    put("paint", buildJsonObject { put("background-color", bg) })
                })
                // Landcover / Parks
                add(buildJsonObject {
                    put("id", "landcover")
                    put("type", "fill")
                    put("source", "openmaptiles")
                    put("source-layer", "landcover")
                    put("paint", buildJsonObject {
                        put("fill-color", park)
                        put("fill-opacity", 0.72)
                    })
                })
                // Water
                add(buildJsonObject {
                    put("id", "water")
                    put("type", "fill")
                    put("source", "openmaptiles")
                    put("source-layer", "water")
                    put("paint", buildJsonObject { put("fill-color", water) })
                })
                // Waterway lines
                add(buildJsonObject {
                    put("id", "waterway")
                    put("type", "line")
                    put("source", "openmaptiles")
                    put("source-layer", "waterway")
                    put("paint", buildJsonObject {
                        put("line-color", water)
                        put("line-width", 2.0)
                    })
                })
                // Minor roads
                add(buildJsonObject {
                    put("id", "road-minor")
                    put("type", "line")
                    put("source", "openmaptiles")
                    put("source-layer", "transportation")
                    put("filter", buildJsonArray {
                        add(JsonPrimitive("in"))
                        add(JsonPrimitive("class"))
                        add(JsonPrimitive("minor"))
                        add(JsonPrimitive("service"))
                        add(JsonPrimitive("track"))
                        add(JsonPrimitive("path"))
                    })
                    put("layout", buildJsonObject {
                        put("line-cap", "round")
                        put("line-join", "round")
                    })
                    put("paint", buildJsonObject {
                        put("line-color", roadMinor)
                        put("line-width", 2.0)
                    })
                })
                // Major road casing
                add(buildJsonObject {
                    put("id", "road-major-casing")
                    put("type", "line")
                    put("source", "openmaptiles")
                    put("source-layer", "transportation")
                    put("filter", buildJsonArray {
                        add(JsonPrimitive("in"))
                        add(JsonPrimitive("class"))
                        add(JsonPrimitive("motorway"))
                        add(JsonPrimitive("trunk"))
                        add(JsonPrimitive("primary"))
                        add(JsonPrimitive("secondary"))
                        add(JsonPrimitive("tertiary"))
                    })
                    put("layout", buildJsonObject {
                        put("line-cap", "round")
                        put("line-join", "round")
                    })
                    put("paint", buildJsonObject {
                        put("line-color", roadCasing)
                        put("line-width", 6.0)
                    })
                })
                // Major roads
                add(buildJsonObject {
                    put("id", "road-major")
                    put("type", "line")
                    put("source", "openmaptiles")
                    put("source-layer", "transportation")
                    put("filter", buildJsonArray {
                        add(JsonPrimitive("in"))
                        add(JsonPrimitive("class"))
                        add(JsonPrimitive("motorway"))
                        add(JsonPrimitive("trunk"))
                        add(JsonPrimitive("primary"))
                        add(JsonPrimitive("secondary"))
                        add(JsonPrimitive("tertiary"))
                    })
                    put("layout", buildJsonObject {
                        put("line-cap", "round")
                        put("line-join", "round")
                    })
                    put("paint", buildJsonObject {
                        put("line-color", roadMajor)
                        put("line-width", 3.8)
                    })
                })
                // Buildings (2D fill or 3D extrusion)
                if (enable3DBuildings) {
                    add(buildJsonObject {
                        put("id", "building-3d")
                        put("type", "fill-extrusion")
                        put("source", "openmaptiles")
                        put("source-layer", "building")
                        put("minzoom", 13)
                        put("paint", buildJsonObject {
                            put("fill-extrusion-color", building3D)
                            put("fill-extrusion-height", buildJsonArray {
                                add(JsonPrimitive("coalesce"))
                                add(buildJsonArray {
                                    add(JsonPrimitive("get"))
                                    add(JsonPrimitive("render_height"))
                                })
                                add(JsonPrimitive(12))
                            })
                            put("fill-extrusion-base", buildJsonArray {
                                add(JsonPrimitive("coalesce"))
                                add(buildJsonArray {
                                    add(JsonPrimitive("get"))
                                    add(JsonPrimitive("render_min_height"))
                                })
                                add(JsonPrimitive(0))
                            })
                            put("fill-extrusion-opacity", 0.78)
                        })
                    })
                } else {
                    add(buildJsonObject {
                        put("id", "building-2d")
                        put("type", "fill")
                        put("source", "openmaptiles")
                        put("source-layer", "building")
                        put("minzoom", 13)
                        put("paint", buildJsonObject {
                            put("fill-color", buildingFill)
                            put("fill-opacity", 0.85)
                        })
                    })
                }
                // Smaller road labels
                add(buildJsonObject {
                    put("id", "road-labels")
                    put("type", "symbol")
                    put("source", "openmaptiles")
                    put("source-layer", "transportation_name")
                    put("minzoom", 12)
                    put("layout", buildJsonObject {
                        put("symbol-placement", "line")
                        put("text-field", "{name}")
                        put("text-font", buildJsonArray { add(JsonPrimitive("Noto Sans Regular")) })
                        put("text-size", 11)
                    })
                    put("paint", buildJsonObject {
                        put("text-color", roadText)
                        put("text-halo-color", placeHalo)
                        put("text-halo-width", 1.5)
                    })
                })
                // Smaller suburb / ward / neighbourhood labels
                add(buildJsonObject {
                    put("id", "ward-labels")
                    put("type", "symbol")
                    put("source", "openmaptiles")
                    put("source-layer", "place")
                    put("filter", buildJsonArray {
                        add(JsonPrimitive("in"))
                        add(JsonPrimitive("class"))
                        add(JsonPrimitive("suburb"))
                        add(JsonPrimitive("quarter"))
                        add(JsonPrimitive("neighbourhood"))
                        add(JsonPrimitive("hamlet"))
                    })
                    put("layout", buildJsonObject {
                        put("text-field", "{name}")
                        put("text-font", buildJsonArray { add(JsonPrimitive("Noto Sans Regular")) })
                        put("text-size", 12)
                    })
                    put("paint", buildJsonObject {
                        put("text-color", wardText)
                        put("text-halo-color", placeHalo)
                        put("text-halo-width", 1.5)
                    })
                })
                // Bold town / village / city labels
                add(buildJsonObject {
                    put("id", "town-city-labels")
                    put("type", "symbol")
                    put("source", "openmaptiles")
                    put("source-layer", "place")
                    put("filter", buildJsonArray {
                        add(JsonPrimitive("in"))
                        add(JsonPrimitive("class"))
                        add(JsonPrimitive("city"))
                        add(JsonPrimitive("town"))
                        add(JsonPrimitive("village"))
                    })
                    put("layout", buildJsonObject {
                        put("text-field", "{name}")
                        put("text-font", buildJsonArray { add(JsonPrimitive("Noto Sans Bold")) })
                        put("text-size", 16)
                    })
                    put("paint", buildJsonObject {
                        put("text-color", placeText)
                        put("text-halo-color", placeHalo)
                        put("text-halo-width", 2.0)
                    })
                })
            })
        }
        return root.toString()
    }

    private fun buildSatelliteStyleJson(withLabels: Boolean): String {
        val root = buildJsonObject {
            put("version", 8)
            put("name", if (withLabels) "Hybrid Satellite" else "Satellite")
            put("sources", buildJsonObject {
                put("esri-satellite", buildJsonObject {
                    put("type", "raster")
                    put("tiles", buildJsonArray {
                        add(JsonPrimitive("https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}"))
                    })
                    put("tileSize", 256)
                })
                if (withLabels) {
                    put("carto-labels", buildJsonObject {
                        put("type", "raster")
                        put("tiles", buildJsonArray {
                            add(JsonPrimitive("https://basemaps.cartocdn.com/light_only_labels/{z}/{x}/{y}.png"))
                        })
                        put("tileSize", 256)
                    })
                }
            })
            put("layers", buildJsonArray {
                add(buildJsonObject {
                    put("id", "satellite-layer")
                    put("type", "raster")
                    put("source", "esri-satellite")
                })
                if (withLabels) {
                    add(buildJsonObject {
                        put("id", "hybrid-labels-layer")
                        put("type", "raster")
                        put("source", "carto-labels")
                    })
                }
            })
        }
        return root.toString()
    }

    private fun buildTerrainStyleJson(): String {
        val root = buildJsonObject {
            put("version", 8)
            put("name", "Terrain")
            put("sources", buildJsonObject {
                put("opentopo", buildJsonObject {
                    put("type", "raster")
                    put("tiles", buildJsonArray {
                        add(JsonPrimitive("https://tile.opentopomap.org/{z}/{y}/{x}.png"))
                    })
                    put("tileSize", 256)
                })
            })
            put("layers", buildJsonArray {
                add(buildJsonObject {
                    put("id", "terrain-layer")
                    put("type", "raster")
                    put("source", "opentopo")
                })
            })
        }
        return root.toString()
    }

    /**
     * Ensures 3D building layer on Standard OpenFreeMap Liberty style when toggled on.
     */
    fun applyStandard3DBuildingsIfSupported(style: Style, enable: Boolean) {
        runCatching {
            val existing = style.getLayer(LAYER_3D_BUILDINGS)
            if (enable) {
                if (existing == null && style.getSource("openmaptiles") != null) {
                    val layer = FillExtrusionLayer(LAYER_3D_BUILDINGS, "openmaptiles").apply {
                        sourceLayer = "building"
                        minZoom = 13f
                        setProperties(
                            PropertyFactory.fillExtrusionColor("#8B5CF6"),
                            PropertyFactory.fillExtrusionOpacity(0.65f),
                            PropertyFactory.fillExtrusionHeight(14f),
                            PropertyFactory.fillExtrusionBase(0f)
                        )
                    }
                    style.addLayer(layer)
                } else {
                    existing?.setProperties(PropertyFactory.visibility(Property.VISIBLE))
                }
            } else {
                existing?.setProperties(PropertyFactory.visibility(Property.NONE))
            }
        }
    }

    /**
     * Installs or updates accuracy ring, glowing dotted trail, and pulsing planet pin on MapLibre [Style].
     */
    fun syncRecoveryOverlays(
        style: Style,
        points: List<PhoneRecoveryLocationPoint>,
        latestLat: Double?,
        latestLng: Double?,
        latestAccuracyM: Double?,
        isOffline: Boolean,
        pulsePhase: Float
    ) {
        // 1. GeoJSON sources
        val accFeatures = if (latestLat != null && latestLng != null) {
            val radiusM = (latestAccuracyM ?: 20.0).coerceIn(10.0, 2500.0)
            listOf(Feature.fromGeometry(createCirclePolygon(latestLat, latestLng, radiusM)))
        } else emptyList()
        val accCollection = FeatureCollection.fromFeatures(accFeatures)

        val trailPts = points.map { Point.fromLngLat(it.lng, it.lat) }
        val trailCollection = if (trailPts.size >= 2) {
            FeatureCollection.fromFeature(Feature.fromGeometry(LineString.fromLngLats(trailPts)))
        } else {
            FeatureCollection.fromFeatures(emptyList())
        }

        val pinCollection = if (latestLat != null && latestLng != null) {
            FeatureCollection.fromFeature(Feature.fromGeometry(Point.fromLngLat(latestLng, latestLat)))
        } else {
            FeatureCollection.fromFeatures(emptyList())
        }

        updateOrAddSource(style, SOURCE_ACC, accCollection)
        updateOrAddSource(style, SOURCE_TRAIL, trailCollection)
        updateOrAddSource(style, SOURCE_PIN, pinCollection)

        val accentHex = if (isOffline) "#6B7280" else "#7C3AED"
        val glowHex = if (isOffline) "#9CA3AF" else "#A855F7"

        // 2. Layers
        if (style.getLayer(LAYER_ACC_FILL) == null) {
            style.addLayer(
                FillLayer(LAYER_ACC_FILL, SOURCE_ACC).withProperties(
                    PropertyFactory.fillColor(glowHex),
                    PropertyFactory.fillOpacity(0.16f)
                )
            )
        } else {
            style.getLayer(LAYER_ACC_FILL)?.setProperties(PropertyFactory.fillColor(glowHex))
        }

        if (style.getLayer(LAYER_ACC_STROKE) == null) {
            style.addLayer(
                LineLayer(LAYER_ACC_STROKE, SOURCE_ACC).withProperties(
                    PropertyFactory.lineColor(accentHex),
                    PropertyFactory.lineWidth(1.5f),
                    PropertyFactory.lineOpacity(0.55f)
                )
            )
        } else {
            style.getLayer(LAYER_ACC_STROKE)?.setProperties(PropertyFactory.lineColor(accentHex))
        }

        if (style.getLayer(LAYER_TRAIL_GLOW) == null) {
            style.addLayer(
                LineLayer(LAYER_TRAIL_GLOW, SOURCE_TRAIL).withProperties(
                    PropertyFactory.lineColor(glowHex),
                    PropertyFactory.lineWidth(8.5f),
                    PropertyFactory.lineOpacity(0.28f),
                    PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                    PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)
                )
            )
        } else {
            style.getLayer(LAYER_TRAIL_GLOW)?.setProperties(PropertyFactory.lineColor(glowHex))
        }

        if (style.getLayer(LAYER_TRAIL_DOTS) == null) {
            style.addLayer(
                LineLayer(LAYER_TRAIL_DOTS, SOURCE_TRAIL).withProperties(
                    PropertyFactory.lineColor("#C084FC"),
                    PropertyFactory.lineWidth(3.5f),
                    PropertyFactory.lineDasharray(arrayOf(1.6f, 1.8f)),
                    PropertyFactory.lineCap(Property.LINE_CAP_ROUND)
                )
            )
        }

        val pulseRadius = 15f + (pulsePhase * 13f)
        val pulseAlpha = if (isOffline) 0.14f else (0.45f * (1f - pulsePhase)).coerceIn(0.08f, 0.45f)

        val pulseLayer = style.getLayer(LAYER_PIN_PULSE) as? CircleLayer
        if (pulseLayer == null) {
            style.addLayer(
                CircleLayer(LAYER_PIN_PULSE, SOURCE_PIN).withProperties(
                    PropertyFactory.circleRadius(pulseRadius),
                    PropertyFactory.circleColor(glowHex),
                    PropertyFactory.circleOpacity(pulseAlpha)
                )
            )
        } else {
            pulseLayer.setProperties(
                PropertyFactory.circleRadius(pulseRadius),
                PropertyFactory.circleColor(glowHex),
                PropertyFactory.circleOpacity(pulseAlpha)
            )
        }

        if (style.getLayer(LAYER_PIN_CORE) == null) {
            style.addLayer(
                CircleLayer(LAYER_PIN_CORE, SOURCE_PIN).withProperties(
                    PropertyFactory.circleRadius(10.5f),
                    PropertyFactory.circleColor(accentHex),
                    PropertyFactory.circleStrokeWidth(3f),
                    PropertyFactory.circleStrokeColor("#FFFFFF")
                )
            )
        } else {
            style.getLayer(LAYER_PIN_CORE)?.setProperties(PropertyFactory.circleColor(accentHex))
        }

        if (style.getLayer(LAYER_PIN_INNER) == null) {
            style.addLayer(
                CircleLayer(LAYER_PIN_INNER, SOURCE_PIN).withProperties(
                    PropertyFactory.circleRadius(4f),
                    PropertyFactory.circleColor("#DDD6FE")
                )
            )
        }
    }

    private fun updateOrAddSource(style: Style, id: String, fc: FeatureCollection) {
        val existing = style.getSourceAs<GeoJsonSource>(id)
        if (existing != null) {
            existing.setGeoJson(fc)
        } else {
            style.addSource(GeoJsonSource(id, fc))
        }
    }

    private fun createCirclePolygon(centerLat: Double, centerLng: Double, radiusMeters: Double, steps: Int = 48): Polygon {
        val earthRadius = 6378137.0
        val latRad = Math.toRadians(centerLat)
        val lngRad = Math.toRadians(centerLng)
        val angDist = radiusMeters / earthRadius
        val ring = ArrayList<Point>(steps + 1)
        for (i in 0..steps) {
            val bearing = 2.0 * Math.PI * i / steps
            val pLat = asin(sin(latRad) * cos(angDist) + cos(latRad) * sin(angDist) * cos(bearing))
            val pLng = lngRad + atan2(
                sin(bearing) * sin(angDist) * cos(latRad),
                cos(angDist) - sin(latRad) * sin(pLat)
            )
            ring.add(Point.fromLngLat(Math.toDegrees(pLng), Math.toDegrees(pLat)))
        }
        return Polygon.fromLngLats(listOf(ring))
    }

    fun openExternalGoogleMaps(context: Context, lat: Double, lng: Double, label: String) {
        val latStr = String.format(Locale.US, "%.6f", lat)
        val lngStr = String.format(Locale.US, "%.6f", lng)
        val encodedLabel = Uri.encode(label)
        Toast.makeText(
            context,
            "Google Maps pin is location at tap time, MegaChat map stays live.",
            Toast.LENGTH_LONG
        ).show()

        val geoUri = Uri.parse("geo:$latStr,$lngStr?q=$latStr,$lngStr($encodedLabel)")
        val mapsAppIntent = Intent(Intent.ACTION_VIEW, geoUri).apply {
            setPackage("com.google.android.apps.maps")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val launchedApp = runCatching {
            if (mapsAppIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(mapsAppIntent)
                true
            } else {
                false
            }
        }.getOrDefault(false)

        if (!launchedApp) {
            val anyGeo = Intent(Intent.ACTION_VIEW, geoUri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val webUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=$latStr,$lngStr")
            val webIntent = Intent(Intent.ACTION_VIEW, webUri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val target = if (anyGeo.resolveActivity(context.packageManager) != null) anyGeo else webIntent
            runCatching {
                context.startActivity(Intent.createChooser(target, "Open location in Maps"))
            }
        }
    }

    fun openExternalDirections(context: Context, lat: Double, lng: Double) {
        val latStr = String.format(Locale.US, "%.6f", lat)
        val lngStr = String.format(Locale.US, "%.6f", lng)
        val navUri = Uri.parse("google.navigation:q=$latStr,$lngStr")
        val navIntent = Intent(Intent.ACTION_VIEW, navUri).apply {
            setPackage("com.google.android.apps.maps")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val launchedNav = runCatching {
            if (navIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(navIntent)
                true
            } else {
                false
            }
        }.getOrDefault(false)
        if (!launchedNav) {
            val webDir = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$latStr,$lngStr")
            val webIntent = Intent(Intent.ACTION_VIEW, webDir).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(webIntent) }
        }
    }
}

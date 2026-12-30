package com.example.orbit

import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Multi-source instant search & playable resolver for Orbit Music / Watch Together.
 * Sources supported (no fake results):
 * - YouTube Data API v3 (if YOUTUBE_API_KEY or YOUTUBE_DATA_API_KEY is configured in BuildConfig/.env)
 * - Dailymotion public Graph API (key-free)
 * - Internet Archive advancedsearch + metadata resolver (key-free)
 * - PeerTube via SepiaSearch public API (key-free)
 * - Audius public Discovery API + stream resolver (key-free)
 */
object OrbitMediaSearchApi {
    private const val TAG = "OrbitMediaSearchApi"
    private const val SOURCE_TIMEOUT_MS = 8500L

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(7, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    @Volatile
    private var cachedAudiusHost: String? = null
    @Volatile
    private var cachedAudiusHostAtMs: Long = 0L

    private fun encode(v: String): String = URLEncoder.encode(v, "UTF-8")

    /**
     * Safely reads YouTube Data API key from BuildConfig (configured via AI Studio Secrets / .env).
     * Returns null if not configured or still set to the example placeholder.
     */
    fun getYouTubeApiKey(): String? {
        val direct = runCatching { BuildConfig.YOUTUBE_API_KEY }.getOrNull()?.trim()
        if (!direct.isNullOrBlank() && !direct.startsWith("MY_") && direct.length > 10) {
            return direct
        }
        val candidateFields = listOf("YOUTUBE_DATA_API_KEY", "GOOGLE_YOUTUBE_API_KEY")
        for (name in candidateFields) {
            val value = runCatching {
                BuildConfig::class.java.getField(name).get(null) as? String
            }.getOrNull()?.trim()
            if (!value.isNullOrBlank() && !value.startsWith("MY_") && value.length > 10) {
                return value
            }
        }
        return null
    }

    fun isYouTubeSearchConfigured(): Boolean = !getYouTubeApiKey().isNullOrBlank()

    /**
     * Searches selected source or mixes all supported searchable sources with round-robin interleaving.
     * Failures in one source are isolated and returned in [OrbitSearchResponse.sourceErrors].
     */
    suspend fun search(
        query: String,
        category: OrbitMusicCategory,
        sourceFilter: OrbitMusicSourceFilter
    ): OrbitSearchResponse = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim()
        if (cleanQuery.isBlank()) {
            return@withContext OrbitSearchResponse(emptyList(), emptyList())
        }

        val targetSources: List<String> = when (sourceFilter) {
            OrbitMusicSourceFilter.ALL -> when (category) {
                OrbitMusicCategory.LIVE -> listOf("youtube", "dailymotion")
                OrbitMusicCategory.SHORTS -> listOf("youtube", "dailymotion")
                OrbitMusicCategory.MUSIC -> listOf("youtube", "dailymotion", "audius", "peertube", "archive")
                OrbitMusicCategory.MOVIES -> listOf("youtube", "dailymotion", "archive", "peertube")
                OrbitMusicCategory.ALL -> listOf("youtube", "dailymotion", "archive", "peertube", "audius")
            }
            OrbitMusicSourceFilter.YOUTUBE -> listOf("youtube")
            OrbitMusicSourceFilter.DAILYMOTION -> listOf("dailymotion")
            OrbitMusicSourceFilter.ARCHIVE -> listOf("archive")
            OrbitMusicSourceFilter.PEERTUBE -> listOf("peertube")
            OrbitMusicSourceFilter.AUDIUS -> listOf("audius")
            OrbitMusicSourceFilter.SOUNDCLOUD -> return@withContext OrbitSearchResponse(
                items = emptyList(),
                sourceErrors = listOf(
                    OrbitSearchSourceError(
                        source = "soundcloud",
                        message = "SoundCloud works via Paste Link tab or share-to-Orbit"
                    )
                )
            )
        }

        val perSourceResults = mutableMapOf<String, List<OrbitSearchResultItem>>()
        val errors = mutableListOf<OrbitSearchSourceError>()

        coroutineScope {
            val jobs = targetSources.map { src ->
                async {
                    val outcome = withTimeoutOrNull(SOURCE_TIMEOUT_MS) {
                        when (src) {
                            "youtube" -> searchYouTube(cleanQuery, category)
                            "dailymotion" -> searchDailymotion(cleanQuery, category)
                            "archive" -> searchInternetArchive(cleanQuery, category)
                            "peertube" -> searchPeerTube(cleanQuery, category)
                            "audius" -> searchAudius(cleanQuery, category)
                            else -> Result.success(emptyList())
                        }
                    } ?: Result.failure(IllegalStateException("Timed out"))
                    src to outcome
                }
            }
            jobs.awaitAll().forEach { (src, res) ->
                res.onSuccess { list ->
                    if (list.isNotEmpty()) {
                        perSourceResults[src] = list
                    }
                }.onFailure { err ->
                    val msg = err.message?.takeIf { it.isNotBlank() } ?: "Unavailable"
                    errors += OrbitSearchSourceError(source = src, message = msg)
                }
            }
        }

        val combined = if (sourceFilter == OrbitMusicSourceFilter.ALL) {
            interleaveOrbitSearchResults(perSourceResults, order = targetSources)
        } else {
            perSourceResults.values.flatten()
        }

        OrbitSearchResponse(
            items = combined,
            sourceErrors = errors
        )
    }

    /**
     * YouTube Data API v3 search function.
     * Clearly named and isolated so adding YOUTUBE_API_KEY in AI Studio Secrets enables instant search automatically.
     */
    suspend fun searchYouTube(
        query: String,
        category: OrbitMusicCategory,
        maxResults: Int = 10
    ): Result<List<OrbitSearchResultItem>> = withContext(Dispatchers.IO) {
        val apiKey = getYouTubeApiKey()
            ?: return@withContext Result.failure(
                IllegalStateException("YouTube search needs YOUTUBE_API_KEY in Secrets. Use Paste Link or other sources meanwhile.")
            )
        runCatching {
            val qBoost = when (category) {
                OrbitMusicCategory.MUSIC -> "$query official audio music"
                OrbitMusicCategory.MOVIES -> "$query full movie trailer"
                OrbitMusicCategory.SHORTS -> "$query #shorts"
                OrbitMusicCategory.LIVE -> query
                OrbitMusicCategory.ALL -> query
            }
            val extraParams = buildString {
                if (category == OrbitMusicCategory.LIVE) append("&eventType=live")
                if (category == OrbitMusicCategory.SHORTS) append("&videoDuration=short")
                if (category == OrbitMusicCategory.MOVIES) append("&videoDuration=long")
                if (category == OrbitMusicCategory.MUSIC) append("&videoCategoryId=10")
            }
            val searchUrl = "https://www.googleapis.com/youtube/v3/search" +
                "?part=snippet&type=video&videoEmbeddable=true&safeSearch=moderate" +
                "&maxResults=$maxResults&q=${encode(qBoost)}$extraParams&key=${encode(apiKey)}"

            val searchBody = httpGetString(searchUrl)
                ?: error("YouTube search request failed")
            val searchJson = json.parseToJsonElement(searchBody).jsonObject
            searchJson["error"]?.jsonObject?.let { errObj ->
                val msg = errObj["message"]?.jsonPrimitive?.contentOrNull ?: "YouTube API error"
                error(msg)
            }
            val items = searchJson["items"]?.jsonArray ?: JsonArray(emptyList())
            val videoIds = items.mapNotNull {
                it.jsonObject["id"]?.jsonObject?.get("videoId")?.jsonPrimitive?.contentOrNull
            }.distinct()
            if (videoIds.isEmpty()) return@runCatching emptyList()

            // Fetch durations via videos endpoint
            val durationsMap = mutableMapOf<String, Int>()
            runCatching {
                val vidUrl = "https://www.googleapis.com/youtube/v3/videos" +
                    "?part=contentDetails&id=${encode(videoIds.joinToString(","))}&key=${encode(apiKey)}"
                val vidBody = httpGetString(vidUrl)
                if (!vidBody.isNullOrBlank()) {
                    val vidArr = json.parseToJsonElement(vidBody).jsonObject["items"]?.jsonArray ?: JsonArray(emptyList())
                    for (el in vidArr) {
                        val obj = el.jsonObject
                        val id = obj["id"]?.jsonPrimitive?.contentOrNull ?: continue
                        val iso = obj["contentDetails"]?.jsonObject?.get("duration")?.jsonPrimitive?.contentOrNull
                        val sec = parseIso8601DurationSeconds(iso)
                        if (sec != null && sec > 0) durationsMap[id] = sec
                    }
                }
            }

            items.mapNotNull { el ->
                val obj = el.jsonObject
                val id = obj["id"]?.jsonObject?.get("videoId")?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val snippet = obj["snippet"]?.jsonObject ?: return@mapNotNull null
                val title = htmlUnescape(snippet["title"]?.jsonPrimitive?.contentOrNull.orEmpty()).ifBlank { "YouTube Video" }
                val channel = htmlUnescape(snippet["channelTitle"]?.jsonPrimitive?.contentOrNull.orEmpty()).ifBlank { "YouTube" }
                val thumbs = snippet["thumbnails"]?.jsonObject
                val thumb = thumbs?.get("high")?.jsonObject?.get("url")?.jsonPrimitive?.contentOrNull
                    ?: thumbs?.get("medium")?.jsonObject?.get("url")?.jsonPrimitive?.contentOrNull
                    ?: "https://i.ytimg.com/vi/$id/hqdefault.jpg"
                val liveContent = snippet["liveBroadcastContent"]?.jsonPrimitive?.contentOrNull
                val isLive = liveContent.equals("live", true)
                val durInt = durationsMap[id]
                val dur = durInt?.toDouble()
                OrbitSearchResultItem(
                    source = "youtube",
                    externalId = id,
                    url = "https://www.youtube.com/watch?v=$id",
                    title = title,
                    artist = channel,
                    thumbnailUrl = thumb,
                    durationSeconds = dur,
                    isLive = isLive,
                    isShort = category == OrbitMusicCategory.SHORTS || (durInt != null && durInt in 1..65),
                    embedUrl = "https://www.youtube-nocookie.com/embed/$id"
                )
            }
        }
    }

    /**
     * Dailymotion public Graph API search (key-free).
     */
    suspend fun searchDailymotion(
        query: String,
        category: OrbitMusicCategory,
        limit: Int = 12
    ): Result<List<OrbitSearchResultItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val qBoost = when (category) {
                OrbitMusicCategory.MUSIC -> "$query music"
                OrbitMusicCategory.MOVIES -> "$query movie"
                else -> query
            }
            val flags = when (category) {
                OrbitMusicCategory.LIVE -> "&flags=live"
                OrbitMusicCategory.SHORTS -> "&shorter_than=1"
                OrbitMusicCategory.MOVIES -> "&longer_than=15"
                else -> ""
            }
            val url = "https://api.dailymotion.com/videos" +
                "?fields=id,title,thumbnail_360_url,duration,owner.screenname,embed_url,url,mode" +
                "&search=${encode(qBoost)}$flags&limit=$limit"

            val body = httpGetString(url) ?: error("Dailymotion unavailable")
            val arr = json.parseToJsonElement(body).jsonObject["list"]?.jsonArray ?: JsonArray(emptyList())
            arr.mapNotNull { el ->
                val obj = el.jsonObject
                val id = obj["id"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val title = obj["title"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty().ifBlank { "Dailymotion Video" }
                val owner = obj["owner.screenname"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty().ifBlank { "Dailymotion" }
                val thumb = obj["thumbnail_360_url"]?.jsonPrimitive?.contentOrNull?.trim()
                val dur = (obj["duration"]?.jsonPrimitive?.doubleOrNull?.let { normalizeIntSeconds(it) }
                    ?: normalizeIntSeconds(obj["duration"]?.jsonPrimitive?.contentOrNull))
                    ?.takeIf { it > 0 }?.toDouble()
                val mode = obj["mode"]?.jsonPrimitive?.contentOrNull
                val isLive = mode.equals("live", true)
                val watchUrl = obj["url"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                    ?: "https://www.dailymotion.com/video/$id"
                val embedUrl = obj["embed_url"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                    ?: "https://www.dailymotion.com/embed/video/$id"
                OrbitSearchResultItem(
                    source = "dailymotion",
                    externalId = id,
                    url = watchUrl,
                    title = title,
                    artist = owner,
                    thumbnailUrl = thumb,
                    durationSeconds = dur,
                    isLive = isLive,
                    isShort = category == OrbitMusicCategory.SHORTS || (dur != null && dur in 1.0..65.0),
                    embedUrl = embedUrl
                )
            }
        }
    }

    /**
     * Internet Archive advancedsearch API (key-free).
     * Mainly shown in All, Music concerts, and Movies — returns empty for Live/Shorts honestly.
     */
    suspend fun searchInternetArchive(
        query: String,
        category: OrbitMusicCategory,
        rows: Int = 10
    ): Result<List<OrbitSearchResultItem>> = withContext(Dispatchers.IO) {
        if (category == OrbitMusicCategory.LIVE || category == OrbitMusicCategory.SHORTS) {
            return@withContext Result.success(emptyList())
        }
        runCatching {
            val mediaFilter = when (category) {
                OrbitMusicCategory.MUSIC -> "(mediatype:audio OR mediatype:etree)"
                OrbitMusicCategory.MOVIES -> "mediatype:movies"
                else -> "(mediatype:movies OR mediatype:audio)"
            }
            val safeQ = query.replace("\"", " ").trim()
            val fullQuery = "($safeQ) AND $mediaFilter"
            val url = "https://archive.org/advancedsearch.php" +
                "?q=${encode(fullQuery)}" +
                "&fl[]=identifier&fl[]=title&fl[]=creator&fl[]=year&fl[]=mediatype&fl[]=downloads" +
                "&sort[]=downloads+desc&rows=$rows&output=json"

            val body = httpGetString(url) ?: error("Internet Archive unavailable")
            val docs = json.parseToJsonElement(body).jsonObject["response"]
                ?.jsonObject?.get("docs")?.jsonArray ?: JsonArray(emptyList())
            docs.mapNotNull { el ->
                val obj = el.jsonObject
                val id = obj["identifier"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val title = obj["title"]?.let {
                    if (it is JsonArray) it.firstOrNull()?.jsonPrimitive?.contentOrNull else it.jsonPrimitive.contentOrNull
                }?.trim().orEmpty().ifBlank { id }
                val creator = obj["creator"]?.let {
                    if (it is JsonArray) it.firstOrNull()?.jsonPrimitive?.contentOrNull else it.jsonPrimitive.contentOrNull
                }?.trim().orEmpty().ifBlank { "Internet Archive" }
                val year = obj["year"]?.jsonPrimitive?.contentOrNull
                val mediaType = obj["mediatype"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val playCount = obj["downloads"]?.jsonPrimitive?.intOrNull?.toLong()
                OrbitSearchResultItem(
                    source = "archive",
                    externalId = id,
                    url = "https://archive.org/details/$id",
                    title = title,
                    artist = if (!year.isNullOrBlank()) "$creator · $year" else creator,
                    thumbnailUrl = "https://archive.org/services/img/$id",
                    durationSeconds = null,
                    year = year,
                    playCount = playCount,
                    isAudioOnly = mediaType.equals("audio", true) || mediaType.equals("etree", true)
                )
            }
        }
    }

    /**
     * Resolves an Internet Archive identifier into the best mobile-friendly direct playable MP4 or MP3 URL.
     * Avoids gigantic originals when smaller playable derivatives exist.
     */
    suspend fun resolveArchivePlayableMedia(
        identifier: String,
        preferAudio: Boolean = false
    ): Result<OrbitMediaMetadata> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanId = identifier.trim()
            if (cleanId.isBlank()) error("Missing Internet Archive identifier")
            val body = httpGetString("https://archive.org/metadata/${encode(cleanId)}")
                ?: error("Could not reach Internet Archive metadata")
            val root = json.parseToJsonElement(body).jsonObject
            val meta = root["metadata"]?.jsonObject
            val title = meta?.get("title")?.let {
                if (it is JsonArray) it.firstOrNull()?.jsonPrimitive?.contentOrNull else it.jsonPrimitive.contentOrNull
            }?.trim().orEmpty().ifBlank { cleanId }
            val creator = meta?.get("creator")?.let {
                if (it is JsonArray) it.firstOrNull()?.jsonPrimitive?.contentOrNull else it.jsonPrimitive.contentOrNull
            }?.trim()

            val files = root["files"]?.jsonArray ?: JsonArray(emptyList())
            data class Candidate(val name: String, val size: Long, val lengthSec: Double?, val isVideo: Boolean)
            val candidates = files.mapNotNull { el ->
                val f = el.jsonObject
                val name = f["name"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val lower = name.lowercase(Locale.US)
                if (lower.contains(".ia.") && !lower.endsWith(".mp4")) return@mapNotNull null
                val isVid = lower.endsWith(".mp4")
                val isAud = lower.endsWith(".mp3") || lower.endsWith(".m4a") || lower.endsWith(".ogg")
                if (!isVid && !isAud) return@mapNotNull null
                val size = f["size"]?.jsonPrimitive?.contentOrNull?.toLongOrNull() ?: Long.MAX_VALUE
                val lenSec = parseArchiveLengthSeconds(f["length"]?.jsonPrimitive?.contentOrNull)
                Candidate(name = name, size = size, lengthSec = lenSec, isVideo = isVid)
            }
            if (candidates.isEmpty()) error("No playable MP4 or MP3 file found in this Archive item")

            val picked = if (preferAudio) {
                candidates.filter { !it.isVideo }.minByOrNull { it.size }
                    ?: candidates.minByOrNull { it.size }!!
            } else {
                // Prefer mobile-friendly MP4 <= 250MB, else smallest MP4, else MP3
                val mp4s = candidates.filter { it.isVideo }
                val reasonableMp4s = mp4s.filter { it.size in 1L..(250L * 1024L * 1024L) }
                reasonableMp4s.minByOrNull { it.size }
                    ?: mp4s.minByOrNull { it.size }
                    ?: candidates.minByOrNull { it.size }!!
            }

            val encodedPath = picked.name.split('/').joinToString("/") { encode(it).replace("+", "%20") }
            val streamUrl = "https://archive.org/download/${encode(cleanId)}/$encodedPath"
            OrbitMediaMetadata(
                url = streamUrl,
                source = "archive",
                title = title,
                artist = creator,
                externalId = cleanId,
                thumbnailUrl = "https://archive.org/services/img/$cleanId",
                durationSeconds = picked.lengthSec
            )
        }
    }

    /**
     * PeerTube federated search via SepiaSearch public API (key-free).
     * Returns empty honestly for Live/Shorts where SepiaSearch doesn't filter cleanly.
     */
    suspend fun searchPeerTube(
        query: String,
        category: OrbitMusicCategory,
        count: Int = 10
    ): Result<List<OrbitSearchResultItem>> = withContext(Dispatchers.IO) {
        if (category == OrbitMusicCategory.SHORTS) {
            return@withContext Result.success(emptyList())
        }
        runCatching {
            val isLiveFilter = if (category == OrbitMusicCategory.LIVE) "&isLive=true" else ""
            val url = "https://sepiasearch.org/api/v1/search/videos?search=${encode(query)}&count=$count$isLiveFilter"
            val body = httpGetString(url) ?: error("PeerTube search unavailable")
            val data = json.parseToJsonElement(body).jsonObject["data"]?.jsonArray ?: JsonArray(emptyList())
            data.mapNotNull { el ->
                val obj = el.jsonObject
                val uuid = obj["uuid"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val title = obj["name"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty().ifBlank { "PeerTube Video" }
                val channel = obj["channel"]?.jsonObject?.get("displayName")?.jsonPrimitive?.contentOrNull
                    ?: obj["account"]?.jsonObject?.get("displayName")?.jsonPrimitive?.contentOrNull
                    ?: "PeerTube"
                val host = obj["channel"]?.jsonObject?.get("host")?.jsonPrimitive?.contentOrNull
                    ?: obj["account"]?.jsonObject?.get("host")?.jsonPrimitive?.contentOrNull
                    ?: ""
                val dur = (obj["duration"]?.jsonPrimitive?.doubleOrNull?.let { normalizeIntSeconds(it) }
                    ?: normalizeIntSeconds(obj["duration"]?.jsonPrimitive?.contentOrNull))
                    ?.takeIf { it > 0 }?.toDouble()
                val thumbUrl = obj["thumbnailUrl"]?.jsonPrimitive?.contentOrNull?.takeIf { it.startsWith("http") }
                    ?: obj["previewUrl"]?.jsonPrimitive?.contentOrNull?.takeIf { it.startsWith("http") }
                    ?: if (host.isNotBlank()) obj["thumbnailPath"]?.jsonPrimitive?.contentOrNull?.let { "https://$host$it" } else null
                val watchUrl = obj["url"]?.jsonPrimitive?.contentOrNull?.takeIf { it.startsWith("http") }
                    ?: if (host.isNotBlank()) "https://$host/videos/watch/$uuid" else ""
                val embedUrl = obj["embedUrl"]?.jsonPrimitive?.contentOrNull?.takeIf { it.startsWith("http") }
                    ?: if (host.isNotBlank()) "https://$host/videos/embed/$uuid" else null
                val licence = obj["licence"]?.jsonObject?.get("label")?.jsonPrimitive?.contentOrNull
                val isLive = obj["isLive"]?.jsonPrimitive?.booleanOrNull == true
                if (watchUrl.isBlank()) return@mapNotNull null
                OrbitSearchResultItem(
                    source = "peertube",
                    externalId = if (host.isNotBlank()) "$host|$uuid" else uuid,
                    url = watchUrl,
                    title = title,
                    artist = if (host.isNotBlank()) "$channel · $host" else channel,
                    thumbnailUrl = thumbUrl,
                    durationSeconds = dur,
                    isLive = isLive,
                    licence = licence,
                    embedUrl = embedUrl,
                    instanceHost = host.takeIf { it.isNotBlank() }
                )
            }
        }
    }

    /**
     * Resolves active Audius discovery node host with fallback list.
     */
    private suspend fun fetchAudiusHosts(): List<String> = withContext(Dispatchers.IO) {
        val defaults = listOf(
            "https://discoveryprovider.audius.co",
            "https://discoveryprovider2.audius.co",
            "https://discoveryprovider3.audius.co"
        )
        val now = System.currentTimeMillis()
        val cached = cachedAudiusHost
        if (!cached.isNullOrBlank() && (now - cachedAudiusHostAtMs) < 10 * 60_000L) {
            return@withContext (listOf(cached) + defaults).distinct()
        }
        val fetched = runCatching {
            val body = httpGetString("https://api.audius.co") ?: return@runCatching emptyList()
            val arr = json.parseToJsonElement(body).jsonObject["data"]?.jsonArray ?: JsonArray(emptyList())
            arr.mapNotNull { it.jsonPrimitive.contentOrNull?.trimEnd('/') }.filter { it.startsWith("https://") }
        }.getOrDefault(emptyList())
        val hosts = (fetched + defaults).distinct()
        if (hosts.isNotEmpty()) {
            cachedAudiusHost = hosts.first()
            cachedAudiusHostAtMs = now
        }
        hosts
    }

    /**
     * Audius public API search (key-free). Supports Music/All categories honestly.
     */
    suspend fun searchAudius(
        query: String,
        category: OrbitMusicCategory,
        limit: Int = 10
    ): Result<List<OrbitSearchResultItem>> = withContext(Dispatchers.IO) {
        if (category == OrbitMusicCategory.MOVIES || category == OrbitMusicCategory.LIVE || category == OrbitMusicCategory.SHORTS) {
            return@withContext Result.success(emptyList())
        }
        val hosts = fetchAudiusHosts().take(4)
        var lastErr: String? = null
        for (host in hosts) {
            val res = runCatching {
                val url = "$host/v1/tracks/search?query=${encode(query)}&app_name=MegaChatGo"
                val body = httpGetString(url) ?: error("Audius node unreachable")
                val arr = json.parseToJsonElement(body).jsonObject["data"]?.jsonArray ?: JsonArray(emptyList())
                arr.take(limit).mapNotNull { el ->
                    val obj = el.jsonObject
                    val id = obj["id"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    val title = obj["title"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty().ifBlank { "Audius Track" }
                    val artist = obj["user"]?.jsonObject?.get("name")?.jsonPrimitive?.contentOrNull?.trim()
                        ?: obj["user"]?.jsonObject?.get("handle")?.jsonPrimitive?.contentOrNull?.trim()
                        ?: "Audius Artist"
                    val dur = (obj["duration"]?.jsonPrimitive?.doubleOrNull?.let { normalizeIntSeconds(it) }
                        ?: normalizeIntSeconds(obj["duration"]?.jsonPrimitive?.contentOrNull))
                        ?.takeIf { it > 0 }?.toDouble()
                    val plays = obj["play_count"]?.jsonPrimitive?.intOrNull?.toLong()
                    val artworkObj = obj["artwork"]?.jsonObject
                    val art = artworkObj?.get("480x480")?.jsonPrimitive?.contentOrNull
                        ?: artworkObj?.get("150x150")?.jsonPrimitive?.contentOrNull
                        ?: artworkObj?.get("1000x1000")?.jsonPrimitive?.contentOrNull
                    OrbitSearchResultItem(
                        source = "audius",
                        externalId = id,
                        url = "$host/v1/tracks/$id/stream?app_name=MegaChatGo",
                        title = title,
                        artist = artist,
                        thumbnailUrl = art,
                        durationSeconds = dur,
                        playCount = plays,
                        isAudioOnly = true
                    )
                }
            }
            if (res.isSuccess) {
                cachedAudiusHost = host
                cachedAudiusHostAtMs = System.currentTimeMillis()
                return@withContext res
            } else {
                lastErr = res.exceptionOrNull()?.message
            }
        }
        Result.failure(IllegalStateException(lastErr ?: "All Audius discovery hosts failed"))
    }

    /**
     * Refreshes an Audius stream URL across healthy discovery hosts when playing or recovering.
     */
    suspend fun resolveAudiusStreamUrl(trackId: String): String? = withContext(Dispatchers.IO) {
        val cleanId = trackId.trim()
        if (cleanId.isBlank()) return@withContext null
        val hosts = fetchAudiusHosts()
        for (host in hosts.take(4)) {
            val candidate = "$host/v1/tracks/$cleanId/stream?app_name=MegaChatGo"
            val ok = runCatching {
                val req = Request.Builder().url(candidate).head().build()
                httpClient.newCall(req).execute().use { it.code in 200..399 }
            }.getOrDefault(false)
            if (ok) {
                cachedAudiusHost = host
                cachedAudiusHostAtMs = System.currentTimeMillis()
                return@withContext candidate
            }
        }
        hosts.firstOrNull()?.let { "$it/v1/tracks/$cleanId/stream?app_name=MegaChatGo" }
    }

    /**
     * Fetches Dailymotion metadata for Paste Link flow.
     */
    suspend fun fetchDailymotionMetadata(rawUrl: String): OrbitMediaMetadata? = withContext(Dispatchers.IO) {
        val id = OrbitInviteCodeHelper.extractDailymotionId(rawUrl) ?: return@withContext null
        runCatching {
            val apiUrl = "https://api.dailymotion.com/video/${encode(id)}?fields=id,title,thumbnail_360_url,duration,owner.screenname,url"
            val body = httpGetString(apiUrl) ?: return@runCatching null
            val obj = json.parseToJsonElement(body).jsonObject
            OrbitMediaMetadata(
                url = obj["url"]?.jsonPrimitive?.contentOrNull ?: "https://www.dailymotion.com/video/$id",
                source = "dailymotion",
                title = obj["title"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty().ifBlank { "Dailymotion Video" },
                artist = obj["owner.screenname"]?.jsonPrimitive?.contentOrNull?.trim(),
                externalId = id,
                thumbnailUrl = obj["thumbnail_360_url"]?.jsonPrimitive?.contentOrNull?.trim(),
                durationSeconds = (obj["duration"]?.jsonPrimitive?.doubleOrNull?.let { normalizeIntSeconds(it) }
                    ?: normalizeIntSeconds(obj["duration"]?.jsonPrimitive?.contentOrNull))
                    ?.takeIf { it > 0 }?.toDouble()
            )
        }.getOrNull()
    }

    /**
     * Fetches PeerTube video metadata for Paste Link flow.
     */
    suspend fun fetchPeerTubeMetadata(rawUrl: String): OrbitMediaMetadata? = withContext(Dispatchers.IO) {
        val (host, id) = OrbitInviteCodeHelper.extractPeerTubeInfo(rawUrl) ?: return@withContext null
        runCatching {
            val apiUrl = "https://$host/api/v1/videos/${encode(id)}"
            val body = httpGetString(apiUrl) ?: return@runCatching null
            val obj = json.parseToJsonElement(body).jsonObject
            val title = obj["name"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty().ifBlank { "PeerTube Video" }
            val channel = obj["channel"]?.jsonObject?.get("displayName")?.jsonPrimitive?.contentOrNull
                ?: obj["account"]?.jsonObject?.get("displayName")?.jsonPrimitive?.contentOrNull
            val dur = (obj["duration"]?.jsonPrimitive?.doubleOrNull?.let { normalizeIntSeconds(it) }
                ?: normalizeIntSeconds(obj["duration"]?.jsonPrimitive?.contentOrNull))
                ?.takeIf { it > 0 }?.toDouble()
            val thumbPath = obj["thumbnailPath"]?.jsonPrimitive?.contentOrNull
            val thumb = thumbPath?.let { if (it.startsWith("http")) it else "https://$host$it" }
            OrbitMediaMetadata(
                url = "https://$host/videos/watch/$id",
                source = "peertube",
                title = title,
                artist = channel,
                externalId = "$host|$id",
                thumbnailUrl = thumb,
                durationSeconds = dur
            )
        }.getOrNull()
    }

    private fun redactSensitiveParams(url: String): String =
        url.replace(Regex("([?&]key=)[^&]+", RegexOption.IGNORE_CASE), "$1***")

    private fun httpGetString(url: String): String? = runCatching {
        val req = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("User-Agent", "MegaChatGo/1.0 (Orbit)")
            .get()
            .build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                Log.w(TAG, "HTTP ${resp.code} for ${redactSensitiveParams(url)}")
                return@use null
            }
            resp.body?.string()
        }
    }.getOrNull()

    internal fun parseIso8601DurationSeconds(iso: String?): Int? {
        if (iso.isNullOrBlank()) return null
        val match = Regex("""^P(?:(\d+)D)?T?(?:(\d+)H)?(?:(\d+)M)?(?:(\d+)S)?$""", RegexOption.IGNORE_CASE)
            .matchEntire(iso.trim()) ?: return null
        val d = match.groupValues[1].toLongOrNull() ?: 0L
        val h = match.groupValues[2].toLongOrNull() ?: 0L
        val m = match.groupValues[3].toLongOrNull() ?: 0L
        val s = match.groupValues[4].toLongOrNull() ?: 0L
        val total = d * 86_400L + h * 3600L + m * 60L + s
        return if (total > 0L && total <= Int.MAX_VALUE.toLong()) total.toInt() else null
    }

    internal fun parseArchiveLengthSeconds(raw: String?): Double? {
        val clean = raw?.trim().orEmpty()
        if (clean.isBlank()) return null
        normalizeIntSeconds(clean)?.takeIf { it > 0 }?.let { return it.toDouble() }
        val parts = clean.split(':').mapNotNull { it.trim().toDoubleOrNull() }
        val total = when (parts.size) {
            3 -> parts[0] * 3600.0 + parts[1] * 60.0 + parts[2]
            2 -> parts[0] * 60.0 + parts[1]
            else -> return null
        }
        return normalizeIntSeconds(total)?.takeIf { it > 0 }?.toDouble()
    }

    private fun htmlUnescape(input: String): String = input
        .replace("&amp;", "&")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
}

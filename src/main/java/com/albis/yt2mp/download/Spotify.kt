package com.albis.yt2mp.download

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Spotify links, downloaded from YouTube Music.
 *
 * Spotify's audio is DRM-protected and yt-dlp has no Spotify extractor, so
 * the song is read from Spotify's public embed page (name, artists, length),
 * looked up in YouTube Music's "Songs" search, and checked before anything
 * downloads. Taking the first hit is how a link turns into a cover or a
 * sped-up edit, so every candidate is scored on title, artist and length and
 * nothing below the bar is taken: "not found" beats the wrong song.
 *
 * A port of the desktop app's spotify.rs, without the optional AI check on
 * the top results.
 */
object Spotify {

    private const val UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
        "(KHTML, like Gecko) Chrome/140.0.0.0 Safari/537.36"

    /** Length gap past which a candidate is another recording, whatever its title. */
    private const val MAX_LENGTH_GAP = 20.0

    /** Lowest score taken. */
    private const val ACCEPT = 0.62

    enum class Kind(val path: String) { Track("track"), Album("album"), Playlist("playlist") }

    data class Link(val kind: Kind, val id: String)

    data class Track(
        val id: String,
        val title: String,
        val artists: List<String>,
        val seconds: Double,
        val cover: String?,
    ) {
        val fileTitle: String get() = if (artists.isEmpty()) title else "${artists.joinToString(", ")} - $title"
        val url: String get() = "https://open.spotify.com/track/$id"
    }

    data class Collection(val title: String, val tracks: List<Track>)

    data class Candidate(
        val videoId: String,
        val title: String,
        val artists: String,
        val seconds: Double?,
    )

    class Failure(message: String) : Exception(message)

    fun isTrackUrl(url: String): Boolean = parse(url)?.kind == Kind.Track

    // ---------- links ----------

    fun parse(raw: String): Link? {
        val url = raw.trim()
        if (url.startsWith("spotify:", ignoreCase = true)) {
            val parts = url.removePrefix("spotify:").removePrefix("SPOTIFY:").split(':')
            return if (parts.size >= 2) linkOf(parts[0], parts[1]) else null
        }
        val after = url.substringAfter("://", "")
        if (after.isEmpty()) return null
        val host = after.substringBefore('/').lowercase()
        if (host != "open.spotify.com" && host != "play.spotify.com") return null
        val segments = after.substringAfter('/', "").substringBefore('?').substringBefore('#')
            .split('/').filter { it.isNotEmpty() }.toMutableList()
        if (segments.firstOrNull()?.startsWith("intl-") == true) segments.removeAt(0)
        if (segments.firstOrNull() == "embed") segments.removeAt(0)
        return if (segments.size >= 2) linkOf(segments[0], segments[1]) else null
    }

    private fun linkOf(kind: String, id: String): Link? {
        val k = Kind.entries.firstOrNull { it.path == kind } ?: return null
        return if (id.length >= 16 && id.all { it.isLetterOrDigit() }) Link(k, id) else null
    }

    /** Short share links redirect to the real one; anything else is read as it is. */
    suspend fun resolve(url: String): Link {
        parse(url)?.let { return it }
        val (finalUrl, body) = get(url.trim()) ?: throw Failure("Couldn't open that Spotify link.")
        parse(finalUrl)?.let { return it }
        return body.split("https://open.spotify.com/").drop(1)
            .firstNotNullOfOrNull { parse("https://open.spotify.com/" + it.substringBefore('"')) }
            ?: throw Failure("That isn't a Spotify song, album or playlist link.")
    }

    // ---------- Spotify metadata ----------

    private suspend fun entity(link: Link): JSONObject {
        val (_, html) = get("https://open.spotify.com/embed/${link.kind.path}/${link.id}")
            ?: throw Failure("Couldn't reach Spotify. Check the link, or try again.")
        val open = "<script id=\"__NEXT_DATA__\" type=\"application/json\">"
        val start = html.indexOf(open).takeIf { it >= 0 }?.plus(open.length)
            ?: throw Failure("Spotify's page has changed. Check for updates in Settings.")
        val end = html.indexOf("</script>", start).takeIf { it >= 0 }
            ?: throw Failure("Spotify's page has changed. Check for updates in Settings.")
        val data = runCatching { JSONObject(html.substring(start, end)) }.getOrNull()
            ?: throw Failure("Spotify's page has changed. Check for updates in Settings.")
        return data.optJSONObject("props")?.optJSONObject("pageProps")?.optJSONObject("state")
            ?.optJSONObject("data")?.optJSONObject("entity")
            ?: throw Failure("That Spotify link doesn't exist, or it's private.")
    }

    private fun cover(entity: JSONObject): String? {
        val images = entity.optJSONObject("visualIdentity")?.optJSONArray("image")
            ?: entity.optJSONObject("coverArt")?.optJSONArray("sources")
            ?: return null
        var best: JSONObject? = null
        for (i in 0 until images.length()) {
            val img = images.optJSONObject(i) ?: continue
            val width = if (img.has("maxWidth")) img.optInt("maxWidth") else img.optInt("width")
            if (best == null || width > (if (best.has("maxWidth")) best.optInt("maxWidth") else best.optInt("width"))) best = img
        }
        return best?.optString("url")?.takeIf { it.isNotBlank() }
    }

    private fun JSONObject.str(key: String) = optString(key, "").trim()

    suspend fun track(id: String): Track {
        val e = entity(Link(Kind.Track, id))
        val title = e.str("title").ifEmpty { e.str("name") }
        if (title.isEmpty()) throw Failure("That Spotify link doesn't exist, or it's private.")
        val artistArray = e.optJSONArray("artists")
        val artists = artistArray?.let { a ->
            (0 until a.length()).mapNotNull { a.optJSONObject(it)?.str("name")?.takeIf { n -> n.isNotEmpty() } }
        }.orEmpty()
        return Track(id, title, artists, e.optDouble("duration", 0.0) / 1000.0, cover(e))
    }

    suspend fun collection(link: Link): Collection {
        val e = entity(link)
        val cover = cover(e)
        val list = e.optJSONArray("trackList") ?: JSONArray()
        val tracks = (0 until list.length()).mapNotNull { i ->
            val t = list.optJSONObject(i) ?: return@mapNotNull null
            if (t.optString("entityType") != "track") return@mapNotNull null
            val id = t.str("uri").removePrefix("spotify:track:").takeIf { it.isNotEmpty() && !it.contains(':') }
                ?: return@mapNotNull null
            Track(
                id = id,
                title = t.str("title"),
                artists = t.str("subtitle").split(", ").map { it.trim() }.filter { it.isNotEmpty() },
                seconds = t.optDouble("duration", 0.0) / 1000.0,
                cover = cover,
            )
        }
        if (tracks.isEmpty()) throw Failure("That Spotify list is empty, or it's private.")
        return Collection(e.str("title").ifEmpty { e.str("name") }, tracks)
    }

    // ---------- YouTube Music ----------

    private suspend fun searchSongs(query: String): List<Candidate> = withContext(Dispatchers.IO) {
        val body = JSONObject()
            .put(
                "context",
                JSONObject().put(
                    "client",
                    JSONObject().put("clientName", "WEB_REMIX").put("clientVersion", "1.20250101.01.00")
                        .put("hl", "en").put("gl", "US"),
                ),
            )
            .put("query", query)
            // The "Songs" filter.
            .put("params", "EgWKAQIIAWoKEAkQBRAKEAMQBA%3D%3D")
        val connection = (URL("https://music.youtube.com/youtubei/v1/search?prettyPrint=false").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 12_000
            readTimeout = 12_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Origin", "https://music.youtube.com")
            setRequestProperty("User-Agent", UA)
        }
        try {
            connection.outputStream.use { it.write(body.toString().toByteArray()) }
            if (connection.responseCode !in 200..299) {
                throw Failure("Couldn't reach YouTube Music. Check your connection.")
            }
            val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            val out = mutableListOf<Candidate>()
            collect(json, out)
            out
        } catch (e: Failure) {
            throw e
        } catch (e: Exception) {
            throw Failure("Couldn't reach YouTube Music. Check your connection.")
        } finally {
            connection.disconnect()
        }
    }

    private fun collect(node: Any?, out: MutableList<Candidate>) {
        when (node) {
            is JSONObject -> {
                node.optJSONObject("musicResponsiveListItemRenderer")?.let { item ->
                    candidate(item)?.let { c -> if (out.none { it.videoId == c.videoId }) out.add(c) }
                }
                node.keys().forEach { collect(node.opt(it), out) }
            }
            is JSONArray -> for (i in 0 until node.length()) collect(node.opt(i), out)
        }
    }

    private fun runs(item: JSONObject, column: Int): List<String> {
        val runs = item.optJSONArray("flexColumns")?.optJSONObject(column)
            ?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")?.optJSONObject("text")
            ?.optJSONArray("runs") ?: return emptyList()
        return (0 until runs.length()).map { runs.optJSONObject(it)?.optString("text", "").orEmpty() }
    }

    private fun candidate(item: JSONObject): Candidate? {
        val videoId = item.optJSONObject("playlistItemData")?.optString("videoId")?.takeIf { it.isNotBlank() }
            ?: return null
        val title = runs(item, 0).joinToString("")
        // "Artist • Album • 3:34", as runs with "•" separators between.
        val segments = mutableListOf(StringBuilder())
        for (run in runs(item, 1)) {
            if (run.trim() == "•") segments.add(StringBuilder()) else segments.last().append(run)
        }
        val parts = segments.map { it.toString().trim() }.filter { it.isNotEmpty() }.toMutableList()
        if (parts.firstOrNull() == "Song") parts.removeAt(0)
        val seconds = parts.lastOrNull()?.let(::parseClock)
        if (seconds != null) parts.removeAt(parts.lastIndex)
        return Candidate(videoId, title, parts.firstOrNull().orEmpty(), seconds)
    }

    private fun parseClock(s: String): Double? {
        val parts = s.split(':').map { it.toIntOrNull() ?: return null }
        return when (parts.size) {
            2 -> (parts[0] * 60 + parts[1]).toDouble()
            3 -> (parts[0] * 3600 + parts[1] * 60 + parts[2]).toDouble()
            else -> null
        }
    }

    // ---------- matching ----------

    /** Words that mark a different recording; only held against a candidate the Spotify title lacks. */
    private val OTHER_VERSION = listOf(
        "live", "cover", "remix", "karaoke", "instrumental", "sped", "slowed", "nightcore", "8d",
        "acoustic", "reverb", "tribute", "lofi", "piano", "orchestral", "mashup", "bootleg",
    )

    /** Lowercase words, with "(feat. X)" / "[with X]" and punctuation gone. */
    internal fun words(s: String): List<String> {
        val kept = StringBuilder()
        var depth = 0
        val bracket = StringBuilder()
        for (c in s.lowercase()) {
            when {
                c == '(' || c == '[' -> { depth++; bracket.clear() }
                (c == ')' || c == ']') && depth > 0 -> {
                    depth--
                    val b = bracket.toString().trim()
                    if (!(b.startsWith("feat") || b.startsWith("ft") || b.startsWith("with "))) kept.append(' ').append(b)
                    kept.append(' ')
                }
                depth > 0 -> bracket.append(c)
                else -> kept.append(c)
            }
        }
        return kept.split(Regex("[^\\p{L}\\p{N}]+")).filter { it.isNotEmpty() && it != "feat" && it != "ft" }
    }

    private fun coverage(want: List<String>, have: List<String>): Double {
        if (want.isEmpty()) return 0.0
        val set = have.toSet()
        return want.count { it in set }.toDouble() / want.size
    }

    /** 0..1: how likely [c] is the same recording as [t]; null when its length rules it out. */
    internal fun score(t: Track, c: Candidate): Double? {
        val gap = if (c.seconds != null && t.seconds > 0) abs(c.seconds - t.seconds) else 10.0
        if (gap > MAX_LENGTH_GAP) return null
        val length = when {
            gap <= 3.0 -> 1.0
            gap <= 8.0 -> 0.7
            else -> 0.35
        }
        val want = words(t.title)
        val have = words(c.title)
        val title = 0.65 * coverage(want, have) + 0.35 * coverage(have, want)
        val artist = coverage(t.artists.firstOrNull()?.let(::words).orEmpty(), words(c.artists))
        val penalty = OTHER_VERSION.count { w -> have.contains(w) && !want.contains(w) } * 0.35
        // The artist is a gate: "Never Gonna Give You Up" by "Rick Roll" is
        // otherwise a near-perfect score.
        val gate = if (artist >= 0.99) 1.0 else 0.6
        return ((0.45 * title + 0.35 * artist + 0.2 * length) * gate - penalty).coerceIn(0.0, 1.0)
    }

    /** Finds [t] on YouTube Music, or says it could not. */
    suspend fun find(t: Track): Candidate {
        val main = t.artists.firstOrNull().orEmpty()
        var found = searchSongs("${t.artists.joinToString(", ")} ${t.title}")
        if (found.isEmpty()) found = searchSongs("${t.title} $main")
        val best = found.take(10)
            .mapNotNull { c -> score(t, c)?.let { it to c } }
            .maxByOrNull { it.first }
        if (best == null || best.first < ACCEPT) {
            throw Failure(
                "Couldn't find \"${t.title}\" on YouTube Music. It may not be there, or only as a cover or a live version.",
            )
        }
        return best.second
    }

    /** The YouTube address a Spotify track link downloads from. */
    suspend fun youtubeUrl(url: String): String {
        val link = resolve(url)
        if (link.kind != Kind.Track) throw Failure("Open the list and download its songs one by one.")
        val c = find(track(link.id))
        return "https://www.youtube.com/watch?v=${c.videoId}"
    }

    // ---------- http ----------

    /** The final address and the page text, or null when it can't be reached. */
    private suspend fun get(url: String): Pair<String, String>? = withContext(Dispatchers.IO) {
        runCatching {
            val c = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 12_000
                readTimeout = 12_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", UA)
            }
            try {
                if (c.responseCode !in 200..299) return@runCatching null
                c.url.toString() to c.inputStream.bufferedReader().use { it.readText() }
            } finally {
                c.disconnect()
            }
        }.getOrNull()
    }

    internal fun lengthLabel(seconds: Double): String {
        val s = seconds.roundToInt()
        return "${s / 60}:${(s % 60).toString().padStart(2, '0')}"
    }
}

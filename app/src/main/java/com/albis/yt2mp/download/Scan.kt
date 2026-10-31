package com.albis.yt2mp.download

import android.content.Context
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Finding downloadable media on a page that is not itself a video page.
 *
 * Two passes, as on desktop. Quick: hand the page to yt-dlp's generic
 * extractor, which finds an obvious embedded player and nothing else. Deep:
 * read the page's links ourselves and ask yt-dlp, in one process, which of
 * them it recognises. `--use-extractors default,-generic` makes it reject a
 * link it doesn't know by shape alone, with no request, so a page of eighty
 * links costs a handful of real lookups, not eighty.
 */
object Scan {

    data class Found(
        val url: String,
        val title: String,
        val seconds: Int,
        val uploader: String,
        val site: String,
        /** True when it came out of an embedded player rather than a link. */
        val embedded: Boolean,
    )

    class Failure(message: String) : Exception(message)

    /** The worst case is this many real lookups at about a second each. */
    private const val MAX_CANDIDATES = 120

    /** A channel link in a footer must not bury the page's own videos. */
    private const val ITEMS_PER_COLLECTION = "1:5"

    private const val MAX_PAGE_CHARS = 8 * 1024 * 1024

    private val ASSET_SUFFIXES = listOf(
        ".css", ".js", ".png", ".jpg", ".jpeg", ".gif", ".svg", ".webp", ".ico", ".woff", ".woff2", ".ttf",
    )
    private val MEDIA_HINTS = listOf(
        "watch", "video", "embed", "/v/", "player", "episode", "clip", "media", "stream", "listen",
    )

    suspend fun scan(context: Context, pageUrl: String): List<Found> = withContext(Dispatchers.IO) {
        check(Engine.ensureReady(context) is Engine.Ready.Yes) { "The downloader isn't ready yet." }
        val quick = quick(pageUrl)
        val deep = deep(context, pageUrl)
        val seen = HashSet<String>()
        (quick + deep).filter { seen.add(it.url) }
    }

    private fun quick(pageUrl: String): List<Found> = runCatching {
        val request = YoutubeDLRequest(pageUrl).apply {
            addOption("-J")
            addOption("--flat-playlist")
            addOption("--ignore-errors")
            addOption("--no-warnings")
            addOption("--no-update")
            addOption("--socket-timeout", "10")
        }
        val json = JSONObject(YoutubeDL.execute(request).out)
        val entries = json.optJSONArray("entries")
        if (entries != null) {
            (0 until entries.length()).mapNotNull { entries.optJSONObject(it)?.let(::fromJson) }
        } else {
            listOfNotNull(fromJson(json))
        }
    }.getOrDefault(emptyList())

    private fun fromJson(v: JSONObject): Found? {
        val url = v.optString("webpage_url").ifBlank { v.optString("url") }
        if (!url.startsWith("http")) return null
        return Found(
            url = url,
            title = clean(v.optString("title")) ?: "Untitled",
            seconds = v.optDouble("duration", 0.0).toInt(),
            uploader = clean(v.optString("uploader")) ?: clean(v.optString("channel")).orEmpty(),
            site = clean(v.optString("extractor_key")).orEmpty(),
            embedded = true,
        )
    }

    private fun clean(raw: String): String? = raw.trim().takeIf { it.isNotEmpty() && it != "NA" && it != "None" && it != "null" }

    private suspend fun deep(context: Context, pageUrl: String): List<Found> {
        val html = fetchPage(pageUrl)
        val candidates = harvest(html, pageUrl)
            .filter { it.trimEnd('/') != pageUrl.trimEnd('/') }
            // Likely media first, before the cap: the harvest is alphabetical, so a
            // page whose assets sort early would spend the whole budget on them.
            .sortedBy { !looksLikeMedia(it) }
            .take(MAX_CANDIDATES)
        if (candidates.isEmpty()) return emptyList()

        val list = File(context.cacheDir, "scan-${System.nanoTime()}.txt")
        return try {
            list.writeText(candidates.joinToString("\n"))
            val request = YoutubeDLRequest(emptyList<String>()).apply {
                addOption("-a", list.absolutePath)
                addOption("--flat-playlist")
                addOption("--ignore-errors")
                addOption("--no-warnings")
                addOption("--no-update")
                addOption("--use-extractors", "default,-generic")
                addOption("--playlist-items", ITEMS_PER_COLLECTION)
                addOption("--socket-timeout", "10")
                addOption("--print", "%(webpage_url)s\t%(title)s\t%(duration)s\t%(uploader)s\t%(extractor_key)s")
            }
            // --ignore-errors makes yt-dlp exit non-zero whenever any link failed, and in a
            // batch harvested from a page most are meant to fail: read what it printed.
            val out = runCatching { YoutubeDL.execute(request).out }
                .getOrElse { (it as? com.yausername.youtubedl_android.YoutubeDLException)?.message.orEmpty() }
            out.lines().mapNotNull(::parsePrinted)
        } finally {
            list.delete()
        }
    }

    private fun parsePrinted(line: String): Found? {
        val parts = line.split('\t')
        val url = parts.firstOrNull()?.trim().orEmpty()
        if (!url.startsWith("http")) return null
        return Found(
            url = url,
            title = clean(parts.getOrElse(1) { "" }) ?: "Untitled",
            seconds = parts.getOrElse(2) { "" }.trim().toDoubleOrNull()?.toInt() ?: 0,
            uploader = clean(parts.getOrElse(3) { "" }).orEmpty(),
            site = clean(parts.getOrElse(4) { "" }).orEmpty(),
            embedded = false,
        )
    }

    private fun looksLikeMedia(url: String): Boolean {
        val lower = url.lowercase()
        val path = lower.substringBefore('?').substringBefore('#')
        if (ASSET_SUFFIXES.any { path.endsWith(it) }) return false
        return MEDIA_HINTS.any { lower.contains(it) }
    }

    // ---------- the page ----------

    private fun fetchPage(url: String): String {
        val c = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 20_000
            readTimeout = 20_000
            instanceFollowRedirects = true
            setRequestProperty(
                "User-Agent",
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 Safari/537.36",
            )
        }
        try {
            val code = try {
                c.responseCode
            } catch (e: Exception) {
                throw Failure("Couldn't open that page. Check the link, or your connection.")
            }
            if (code !in 200..299) {
                throw Failure(
                    when (code) {
                        401, 403 -> "That page needs you to be signed in, so it can't be scanned."
                        404 -> "That page isn't there any more."
                        429 -> "The site is asking us to slow down. Try again in a minute."
                        else -> "That page wouldn't open."
                    },
                )
            }
            val type = c.contentType.orEmpty()
            if (type.isNotEmpty() && !type.contains("html") && !type.contains("xml")) {
                throw Failure("That link is a file, not a page. Paste it in the Link tab instead.")
            }
            return c.inputStream.bufferedReader().use { it.readText() }.take(MAX_PAGE_CHARS)
        } finally {
            c.disconnect()
        }
    }

    /**
     * Every candidate link in the page, from href and src attributes (embeds
     * live in `<iframe src>`) and from the `"videoId":"…"` values pages that
     * draw their lists from JSON carry. Over-collects on purpose: yt-dlp is
     * the judge of what is real.
     */
    internal fun harvest(html: String, pageUrl: String): List<String> {
        val base = runCatching { URL(pageUrl) }.getOrNull() ?: throw Failure("That doesn't look like a web address.")
        val out = LinkedHashSet<String>()

        Regex("""(?:href|src)\s*=\s*(["'])(.*?)\1""", RegexOption.IGNORE_CASE).findAll(html).forEach { m ->
            resolve(base, decodeEntities(m.groupValues[2]))?.let(out::add)
        }
        Regex(""""videoId":"([A-Za-z0-9_-]{11})"""").findAll(html).forEach {
            out.add("https://www.youtube.com/watch?v=${it.groupValues[1]}")
        }
        return out.sorted()
    }

    private fun decodeEntities(raw: String) = raw
        .replace("&quot;", "\"").replace("&#39;", "'").replace("&apos;", "'")
        .replace("&lt;", "<").replace("&gt;", ">").replace("&#x2F;", "/").replace("&#47;", "/")
        // Last: decoding it first would turn "&amp;lt;" into "<" instead of "&lt;".
        .replace("&amp;", "&")

    /** Absolute http(s) links stay, relative ones resolve against the page, everything else goes. */
    private fun resolve(base: URL, raw: String): String? {
        val r = raw.trim()
        if (r.isEmpty() || r.startsWith("#")) return null
        if (r.startsWith("http://") || r.startsWith("https://")) return r
        if (r.contains(':') && !r.substringBefore(':').contains('/')) return null
        return runCatching { URL(base, r).toString() }.getOrNull()
    }
}

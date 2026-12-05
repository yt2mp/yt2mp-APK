package com.albis.yt2mp.model

/**
 * A place to fetch from. Each carries its own accent colour, which is the only
 * thing that changes across tabs — surfaces stay on one neutral ramp.
 */
enum class Source(
    val label: String,
    val placeholder: String,
    /** Shown on an empty screen under the input. */
    val lead: String,
) {
    YouTube(
        label = "YouTube",
        placeholder = "youtube.com/watch?v=…  ·  or a playlist link",
        lead = "Paste a video or playlist link to pull the audio or the video.",
    ),
    Spotify(
        label = "Spotify",
        placeholder = "open.spotify.com/track/…  ·  album  ·  playlist",
        lead = "Paste a Spotify song, album or playlist. The audio comes from YouTube Music.",
    ),
    TikTok(
        label = "TikTok",
        placeholder = "tiktok.com/@user/video/…",
        lead = "Paste a TikTok link to save the clip.",
    ),
    Instagram(
        label = "Insta",
        placeholder = "instagram.com/reel/…",
        lead = "Paste a reel or post link to save it.",
    ),
    X(
        label = "X",
        placeholder = "x.com/user/status/…",
        lead = "Paste a post link to save the video in it.",
    ),
    Twitch(
        label = "Twitch",
        placeholder = "twitch.tv/videos/…  ·  or a clip link",
        lead = "Paste a VOD or clip link to save it.",
    ),
    Link(
        label = "Link",
        placeholder = "Paste any link",
        lead = "Paste any link — around 1750 sites are supported.",
    ),
    Ai(
        label = "AI",
        placeholder = "Describe the song or video you want…",
        lead = "Describe what you're after and yt2mp finds it on YouTube.",
    ),
    Convert(
        label = "Convert",
        placeholder = "",
        lead = "Pick a video, song or picture from your phone and turn it into another format.",
    ),
    Find(
        label = "Find",
        placeholder = "Paste a page address…",
        lead = "Give it an article or a listing that is not a video itself and it digs out whatever is downloadable.",
    ),
    History(
        label = "History",
        placeholder = "",
        lead = "Everything you downloaded.",
    );

    val isAi: Boolean get() = this == Ai

    /** Tabs that are a page of their own rather than a link field. */
    val isPage: Boolean get() = this == Convert || this == History
}

/**
 * Sources known to be failing upstream. Saying so before someone pastes a link
 * is kinder than letting them hit a wall — and it stops the failure reading as
 * "my phone is broken".
 */
val Source.notice: String?
    get() = when (this) {
        Source.TikTok ->
            "TikTok downloads aren't working at the moment. It's a problem on " +
                "TikTok's side, not with your phone or this app — there's nothing " +
                "you need to change. It'll start working again by itself."
        Source.Instagram ->
            "Instagram downloads mostly aren't working at the moment. Instagram " +
                "is blocking apps like this one, so it fails even when you're " +
                "signed in — it's not your account and not something you can fix here."
        else -> null
    }

val Source.isDegraded: Boolean get() = notice != null

/** Which tab a pasted link belongs to; null when it isn't a web link at all. */
fun tabForUrl(raw: String): Source? {
    val url = raw.trim()
    if (url.startsWith("spotify:", ignoreCase = true)) return Source.Spotify
    if (!Regex("^https?://", RegexOption.IGNORE_CASE).containsMatchIn(url)) return null

    val host = url.replace(Regex("^https?://", RegexOption.IGNORE_CASE), "")
        .split('/', '?', '#').first().substringAfterLast('@').substringBefore(':').lowercase()
    fun on(domain: String) = host == domain || host.endsWith(".$domain")

    return when {
        listOf("youtube.com", "youtu.be", "youtube-nocookie.com").any(::on) -> Source.YouTube
        listOf("tiktok.com", "vm.tiktok.com").any(::on) -> Source.TikTok
        listOf("instagram.com", "instagr.am").any(::on) -> Source.Instagram
        listOf("twitter.com", "x.com", "t.co").any(::on) -> Source.X
        on("twitch.tv") -> Source.Twitch
        listOf("open.spotify.com", "play.spotify.com", "spotify.link", "spotify.app.link").any(::on) -> Source.Spotify
        else -> Source.Link
    }
}

package com.example.util

import java.net.URI
import java.net.URLEncoder

data class ParsedYouTubeLink(
    val videoId: String,
    val canonicalUrl: String,
    val startSeconds: Int = 0
)

object YouTubeUrlParser {

    private val VIDEO_ID_REGEX = Regex("^[A-Za-z0-9_-]{11}$")
    private val ALLOWED_HOSTS = setOf(
        "youtube.com",
        "www.youtube.com",
        "m.youtube.com",
        "music.youtube.com",
        "youtu.be",
        "www.youtu.be",
        "youtube-nocookie.com",
        "www.youtube-nocookie.com"
    )

    fun parse(rawInput: String): ParsedYouTubeLink? {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return null

        if (VIDEO_ID_REGEX.matches(trimmed)) {
            return ParsedYouTubeLink(
                videoId = trimmed,
                canonicalUrl = watchUrl(trimmed),
                startSeconds = 0
            )
        }

        val normalized = if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "https://$trimmed"
        }

        val uri = runCatching { URI(normalized) }.getOrNull() ?: return null
        val host = uri.host?.lowercase() ?: return null
        if (host !in ALLOWED_HOSTS) return null

        val queryParams = parseQueryParams(uri.rawQuery)
        val pathSegments = uri.path.orEmpty().split('/').filter { it.isNotBlank() }

        val candidateId = when {
            host.endsWith("youtu.be") -> pathSegments.firstOrNull()
            pathSegments.firstOrNull() in setOf("embed", "shorts", "live", "v") ->
                pathSegments.getOrNull(1)
            else -> queryParams["v"] ?: pathSegments.lastOrNull()
        }?.takeIf { VIDEO_ID_REGEX.matches(it) } ?: return null

        val startSeconds = parseStartTime(queryParams["t"] ?: queryParams["start"])
        return ParsedYouTubeLink(
            videoId = candidateId,
            canonicalUrl = watchUrl(candidateId),
            startSeconds = startSeconds
        )
    }

    fun isValidVideoId(videoId: String): Boolean = VIDEO_ID_REGEX.matches(videoId)

    fun thumbnailUrl(videoId: String): String = "https://img.youtube.com/vi/$videoId/hqdefault.jpg"

    fun watchUrl(videoId: String): String = "https://www.youtube.com/watch?v=$videoId"

    private fun parseQueryParams(rawQuery: String?): Map<String, String> {
        if (rawQuery.isNullOrBlank()) return emptyMap()
        return rawQuery.split('&')
            .mapNotNull { pair ->
                val idx = pair.indexOf('=')
                if (idx <= 0) null
                else pair.substring(0, idx).lowercase() to pair.substring(idx + 1)
            }
            .toMap()
    }

    private fun parseStartTime(raw: String?): Int {
        if (raw.isNullOrBlank()) return 0
        raw.toIntOrNull()?.let { return it.coerceAtLeast(0) }
        val pattern = Regex("^(?:(\\d+)h)?(?:(\\d+)m)?(?:(\\d+)s)?$", RegexOption.IGNORE_CASE)
        val match = pattern.matchEntire(raw.trim()) ?: return 0
        val hours = match.groupValues[1].toIntOrNull() ?: 0
        val minutes = match.groupValues[2].toIntOrNull() ?: 0
        val seconds = match.groupValues[3].toIntOrNull() ?: 0
        return (hours * 3600 + minutes * 60 + seconds).coerceAtLeast(0)
    }
}

object BrowserUrlHelper {

    private val BLOCKED_SCHEMES = listOf("javascript:", "file:", "content:", "data:", "vbscript:", "about:")
    private val DOMAIN_LIKE_REGEX = Regex("^[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)+([/:?#].*)?$")

    /**
     * Converts user input into a safe http/https URL. If the input looks like search text,
     * converts it to a Google search query. Returns null for dangerous schemes.
     */
    fun normalizeOrSearch(rawInput: String): String? {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return null
        val lower = trimmed.lowercase()
        if (BLOCKED_SCHEMES.any { lower.startsWith(it) }) return null

        val url = when {
            lower.startsWith("https://") || lower.startsWith("http://") -> trimmed
            DOMAIN_LIKE_REGEX.matches(trimmed) && !trimmed.contains(' ') -> "https://$trimmed"
            else -> {
                val encoded = URLEncoder.encode(trimmed, "UTF-8")
                "https://www.google.com/search?q=$encoded"
            }
        }
        return if (isSafeWebUrl(url)) url else null
    }

    /**
     * Checks that a URL strictly uses http or https scheme with a valid non-empty host.
     */
    fun isSafeWebUrl(url: String): Boolean {
        val uri = runCatching { URI(url.trim()) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase() ?: return false
        if (scheme != "http" && scheme != "https") return false
        return !uri.host.isNullOrBlank()
    }

    fun shortHost(url: String): String {
        val uri = runCatching { URI(url) }.getOrNull() ?: return "Web"
        return uri.host?.removePrefix("www.")?.removePrefix("m.") ?: "Web"
    }
}

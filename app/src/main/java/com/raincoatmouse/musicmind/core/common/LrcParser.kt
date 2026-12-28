package com.raincoatmouse.musicmind.core.common

data class LrcLine(
    val timestampMs: Long,
    val text: String,
)

/**
 * Parses standard LRC synced lyrics (`[mm:ss.xx] line`) into sorted timestamped lines.
 */
object LrcParser {
    private val lineRegex = Regex("""\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?](.*)""")

    fun parse(rawSyncedLyrics: String?): List<LrcLine> {
        if (rawSyncedLyrics.isNullOrBlank()) return emptyList()
        return rawSyncedLyrics
            .lineSequence()
            .mapNotNull { raw ->
                val match = lineRegex.matchEntire(raw.trim()) ?: return@mapNotNull null
                val mins = match.groupValues[1].toLongOrNull() ?: return@mapNotNull null
                val secs = match.groupValues[2].toLongOrNull() ?: return@mapNotNull null
                val fracRaw = match.groupValues[3]
                val ms =
                    when (fracRaw.length) {
                        0 -> 0L
                        1 -> fracRaw.toLong() * 100L
                        2 -> fracRaw.toLong() * 10L
                        else -> fracRaw.take(3).toLong()
                    }
                val text = match.groupValues[4].trim()
                if (text.isEmpty()) return@mapNotNull null
                LrcLine(timestampMs = (mins * 60_000L) + (secs * 1_000L) + ms, text = text)
            }.sortedBy { it.timestampMs }
            .toList()
    }

    fun activeLineIndex(
        lines: List<LrcLine>,
        positionMs: Long,
    ): Int {
        if (lines.isEmpty()) return -1
        var idx = -1
        for (i in lines.indices) {
            if (lines[i].timestampMs <= positionMs + 150L) {
                idx = i
            } else {
                break
            }
        }
        return idx
    }
}

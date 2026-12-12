/*
* NABEAT (C) 2026 — Licensed under GPL-3.0
*
* lrc.red lyrics provider (https://lrc.red, free, no key).
* Search/matching logic adapted from ArchiveTune's lrcred module:
* ArchiveTune (2026) © Rukamori — github.com/rukamori
* https://github.com/rukamori/lyrics (lrcred/LrcRed.kt), GPL-3.0 License
* Contributors: see git history. Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
*
* lrc.red API conditions (https://lrc.red/api):
* 1. Say who you are: send a User-Agent naming the app, with a link and an email address.
* 2. Credit lrc.red: link back to lrc.red wherever its data is shown (see LyricsFooter).
* Requests are rate limited; we make at most 1 search + 1 TTML fetch per song.
*/

package com.sonara.music.lyrics

import android.content.Context
import com.sonara.music.BuildConfig
import com.sonara.music.betterlyrics.TTMLParser
import com.sonara.music.constants.EnableLrcRedKey
import com.sonara.music.utils.dataStore
import com.sonara.music.utils.get
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.w3c.dom.Element
import java.text.Normalizer
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.math.abs

object LrcRedLyricsProvider: LyricsProvider {
/** Registry key and the name shown in "Lyrics from …". */
override val name = NAME

const val NAME = "lrc.red"
const val SITE_URL = "https://lrc.red"

private const val BASE_URL = "https://lrc.red/"
private const val MAX_DURATION_DELTA_SECONDS = 3.0
private const val MAX_RESULTS = 3

private val isrcRegex = Regex("^[A-Z0-9]{12}$")
private val bracketRegex = Regex("""\s*[(\[]*[)\]】]""")
private val featuringRegex = Regex("""\s+(?:feat\.?|ft\.?|featuring)\s+.*$""", RegexOption.IGNORE_CASE)
private val artistSeparatorRegex =
Regex("""\s*(?:,|&|/|\band\b|\bx\b|\bwith\b|\bfeat\.?|\bft\.?)\s*""", RegexOption.IGNORE_CASE)
private val nonWordRegex = Regex("""[^\p{L}\p{N}]+""")
private val diacriticsRegex = Regex("""\p{Mn}+""")

/** e.g. "NABEAT/1.1.0 (+https://github.com/volvasight/nabeat; someone@example.com)" */
private val userAgent: String by lazy {
val contact = listOf(BuildConfig.WEBSITE_URL, BuildConfig.CONTACT_EMAIL)
.filter { it.isNotBlank()}
.joinToString("; ")
"${BuildConfig.APP_NAME}/${BuildConfig.BASE_VERSION_NAME} (+$contact)"
}

private val json = Json { ignoreUnknownKeys = true; isLenient = true}

private val client by lazy {
HttpClient(OkHttp) {
install(HttpTimeout) {
requestTimeoutMillis = 10_000
connectTimeoutMillis = 5_000
socketTimeoutMillis = 10_000
}
defaultRequest {
url(BASE_URL)
}
expectSuccess = false
}
}

override fun isEnabled(context: Context): Boolean = context.dataStore[EnableLrcRedKey]?: true

override suspend fun getLyrics(
context: Context,
id: String,
title: String,
artist: String,
duration: Int,
album: String?,
): Result<String> = runSuspendCatching {
val match = search(title, artist, duration).firstOrNull()
?: throw IllegalStateException("Lyrics not found on lrc.red")
ttmlToLyrics(fetchTtml(match.isrc))
}

override suspend fun getAllLyrics(
context: Context,
id: String,
title: String,
artist: String,
duration: Int,
album: String?,
callback: (String) -> Unit,
) {
val hits = runSuspendCatching { search(title, artist, duration)}.getOrNull()?: return
hits.take(MAX_RESULTS).forEach { match ->
runSuspendCatching { ttmlToLyrics(fetchTtml(match.isrc))}.onSuccess(callback)
}
}

private suspend fun search(title: String, artist: String, durationSeconds: Int): List<SearchHit> {
val queryTitle = title.trim()
val queryArtist = artist.trim()
if (queryTitle.isEmpty() || queryArtist.isEmpty()) return emptyList()

val response = client.get("search.json") {
header(HttpHeaders.UserAgent, userAgent)
header(HttpHeaders.Accept, "application/json")
parameter("q", "${cleanTitle(queryTitle)} ${primaryArtist(queryArtist)}".trim())
}
if (!response.status.isSuccess()) {
throw IllegalStateException("lrc.red search failed: ${response.status.value}")
}
val hits = json.decodeFromString<SearchResponse>(response.bodyAsText()).hits

val wantedTitle = normalize(cleanTitle(queryTitle))
val wantedArtists = splitArtists(queryArtist)
if (wantedTitle.isEmpty() || wantedArtists.isEmpty()) return emptyList()

return hits
.asSequence()
.filter { isrcRegex.matches(it.isrc)}
.mapNotNull { hit ->
val score = titleScore(wantedTitle, normalize(cleanTitle(hit.title)))
if (score == 0 ||!artistMatches(wantedArtists, hit.artist)) return@mapNotNull null
val delta = if (durationSeconds > 0 && hit.duration!= null) {
abs(hit.duration - durationSeconds)
} else {
null
}
if (delta!= null && delta > MAX_DURATION_DELTA_SECONDS) return@mapNotNull null
RankedHit(hit, score, delta?: Double.MAX_VALUE)
}
.sortedWith(
compareByDescending<RankedHit> { it.titleScore}
.thenBy { it.hit.byModel}
.thenBy { it.durationDelta},
)
.map { it.hit}
.distinctBy { it.isrc}
.toList()
}

private suspend fun fetchTtml(isrc: String): String {
require(isrcRegex.matches(isrc)) { "Invalid lrc.red ISRC"}
val response = client.get("s/$isrc.ttml") {
header(HttpHeaders.UserAgent, userAgent)
header(HttpHeaders.Accept, "application/ttml+xml, application/xml, text/xml")
}
if (!response.status.isSuccess()) {
throw IllegalStateException("lrc.red TTML failed: ${response.status.value}")
}
return response.bodyAsText().trim()
}

/**
* lrc.red TTML: root attribute lrc:timing is Word, Line or None.
* Word/Line → Sonara's TTML parser → LRC (word stamps kept). None → plain text.
*/
private fun ttmlToLyrics(ttml: String): String {
if (ttml.isBlank()) throw IllegalStateException("Empty lrc.red lyrics")
val untimed = Regex("""lrc:timing\s*=\s*"None"""").containsMatchIn(ttml)
if (!untimed) {
val parsed = TTMLParser.parseTTML(ttml)
if (parsed.isNotEmpty()) return TTMLParser.toLRC(parsed)
}
val plain = plainTextFromTtml(ttml)
if (plain.isBlank()) throw IllegalStateException("Failed to parse lrc.red lyrics")
return plain
}

private fun plainTextFromTtml(ttml: String): String {
val factory = DocumentBuilderFactory.newInstance()
factory.isNamespaceAware = true
try { factory.setFeature("http://xml.org/sax/features/external-general-entities", false)} catch (_: Exception) {}
try { factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false)} catch (_: Exception) {}
try { factory.isExpandEntityReferences = false} catch (_: Exception) {}
val doc = factory.newDocumentBuilder().parse(ttml.byteInputStream())
val out = StringBuilder()
fun walk(el: Element) {
val local = el.localName?: el.nodeName.substringAfterLast(':')
when (local) {
"p" -> {
val text = el.textContent.replace(Regex("""\s+"""), " ").trim()
if (text.isNotEmpty()) out.append(text).append('\n')
return
}
"head" -> return
}
var child = el.firstChild
while (child!= null) {
if (child is Element) walk(child)
child = child.nextSibling
}
if (local == "div" && out.isNotEmpty() &&!out.endsWith("\n\n")) out.append('\n')
}
walk(doc.documentElement)
return out.toString().trim()
}

private fun titleScore(wanted: String, candidate: String): Int = when {
candidate.isEmpty() -> 0
candidate == wanted -> 2
candidate.contains(wanted) || wanted.contains(candidate) -> 1
else -> 0
}

private fun artistMatches(wantedArtists: List<String>, candidateArtist: String): Boolean {
val candidates = splitArtists(candidateArtist)
val joinedCandidate = normalize(candidateArtist)
return wantedArtists.any { wanted ->
joinedCandidate.contains(wanted) ||
candidates.any { candidate -> candidate.contains(wanted) || wanted.contains(candidate)}
}
}

private fun primaryArtist(artist: String): String =
artist.split(artistSeparatorRegex).firstOrNull { it.isNotBlank()}?.trim()?: artist

private fun splitArtists(artist: String): List<String> =
artist.split(artistSeparatorRegex).map(::normalize).filter { it.isNotEmpty()}.distinct()

private fun cleanTitle(title: String): String =
title.replace(bracketRegex, "")
.replace(featuringRegex, "")
.substringBefore(" - ")
.trim()
.ifEmpty { title.trim()}

private fun normalize(value: String): String =
Normalizer.normalize(value, Normalizer.Form.NFKD)
.replace(diacriticsRegex, "")
.lowercase()
.replace(nonWordRegex, "")

private suspend fun <T> runSuspendCatching(block: suspend () -> T): Result<T> =
try {
Result.success(block())
} catch (e: CancellationException) {
throw e
} catch (e: Exception) {
Result.failure(e)
}

private data class RankedHit(
val hit: SearchHit,
val titleScore: Int,
val durationDelta: Double,
)

@Serializable
private data class SearchResponse(
val hits: List<SearchHit> = emptyList(),
)

@Serializable
private data class SearchHit(
val isrc: String,
val title: String,
val artist: String,
val duration: Double? = null,
val byModel: Boolean = false,
)
}

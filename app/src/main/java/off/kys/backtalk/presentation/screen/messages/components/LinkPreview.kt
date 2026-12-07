package off.kys.backtalk.presentation.screen.messages.components

import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import off.kys.backtalk.R
import java.io.File
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.security.MessageDigest

private const val CONNECT_TIMEOUT_MS = 8_000
private const val READ_TIMEOUT_MS = 8_000
private const val MAX_HTML_BYTES = 512 * 1_024
private const val CACHE_DIR_NAME = "link_previews"
private const val CACHE_TTL_MS = 24L * 60 * 60 * 1_000

private val jsonConfig = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
    encodeDefaults = true
}

@Serializable
@Immutable
data class LinkMetadata(
    val url: String,
    val title: String? = null,
    val description: String? = null,
    val imageUrl: String? = null,
    val faviconUrl: String? = null,
    val siteName: String? = null,
    val domain: String? = null,
    val cachedAt: Long = System.currentTimeMillis(),
)

sealed interface LinkPreviewState {
    data object Loading : LinkPreviewState
    data class Success(val metadata: LinkMetadata) : LinkPreviewState
    data class Error(val message: String) : LinkPreviewState
}

private val memCache = mutableMapOf<String, LinkMetadata>()

private fun urlCacheKey(url: String): String =
    MessageDigest.getInstance("SHA-256")
        .digest(url.toByteArray())
        .joinToString("") { "%02x".format(it) }

private fun cacheFile(context: Context, url: String): File {
    val dir = File(context.cacheDir, CACHE_DIR_NAME).also { it.mkdirs() }
    return File(dir, "${urlCacheKey(url)}.json")
}

private fun readDiskCache(context: Context, url: String): LinkMetadata? = try {
    val file = cacheFile(context, url)
    if (!file.exists()) {
        null
    } else {
        val metadata = jsonConfig.decodeFromString<LinkMetadata>(file.readText())
        if (System.currentTimeMillis() - metadata.cachedAt > CACHE_TTL_MS) null else metadata
    }
} catch (_: Exception) {
    null
}

private fun writeDiskCache(context: Context, metadata: LinkMetadata) {
    runCatching {
        val jsonString = jsonConfig.encodeToString(metadata)
        cacheFile(context, metadata.url).writeText(jsonString)
    }
}

private fun String.decodeHtmlEntities(): String = this
    .replace("&amp;", "&")
    .replace("&lt;", "<")
    .replace("&gt;", ">")
    .replace("&quot;", "\"")
    .replace("&#39;", "'")
    .replace("&apos;", "'")
    .replace("&nbsp;", "\u00A0")
    .replace(Regex("&#(\\d+);")) {
        it.groupValues[1].toIntOrNull()?.toChar()?.toString() ?: it.value
    }
    .replace(Regex("&#x([0-9a-fA-F]+);")) {
        it.groupValues[1].toIntOrNull(16)?.toChar()?.toString() ?: it.value
    }

private fun resolveUrl(base: String, href: String): String? {
    val trimmed = href.trim()
    if (trimmed.isBlank() || trimmed.startsWith("data:")) return null
    return runCatching { URI(base).resolve(trimmed).toString() }.getOrNull()
}

suspend fun fetchLinkMetadata(url: String, context: Context): LinkMetadata =
    withContext(Dispatchers.IO) {
        memCache[url]?.let { return@withContext it }
        readDiskCache(context, url)?.also { memCache[url] = it }?.let { return@withContext it }

        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("User-Agent", "Mozilla/5.0 (compatible; LinkPreview/1.0)")
            setRequestProperty("Accept", "text/html,application/xhtml+xml;q=0.9,*/*;q=0.8")
            instanceFollowRedirects = true
        }

        val html = try {
            connection.inputStream.bufferedReader().use { reader ->
                val sb = StringBuilder()
                val buf = CharArray(8_192)
                var totalRead = 0
                var read: Int
                while (reader.read(buf).also { read = it } != -1) {
                    sb.appendRange(buf, 0, read)
                    totalRead += read
                    if (totalRead >= MAX_HTML_BYTES) break
                }
                sb.toString()
            }
        } finally {
            connection.disconnect()
        }

        fun ogContent(prop: String): String? = listOf(
            Regex(
                """<meta[^>]+property=["']og:$prop["'][^>]+content=["']([^"']+)["']""",
                RegexOption.IGNORE_CASE
            ),
            Regex(
                """<meta[^>]+content=["']([^"']+)["'][^>]+property=["']og:$prop["']""",
                RegexOption.IGNORE_CASE
            ),
        ).firstNotNullOfOrNull { it.find(html)?.groupValues?.get(1)?.trim()?.decodeHtmlEntities() }

        fun metaName(name: String): String? = listOf(
            Regex(
                """<meta[^>]+name=["']$name["'][^>]+content=["']([^"']+)["']""",
                RegexOption.IGNORE_CASE
            ),
            Regex(
                """<meta[^>]+content=["']([^"']+)["'][^>]+name=["']$name["']""",
                RegexOption.IGNORE_CASE
            ),
        ).firstNotNullOfOrNull { it.find(html)?.groupValues?.get(1)?.trim()?.decodeHtmlEntities() }

        data class LdSnippet(val name: String?, val description: String?, val image: String?)

        fun JsonObject.optString(key: String): String? =
            this[key]?.jsonPrimitive?.content?.ifBlank { null }

        fun JsonObject.imageUrl(): String? = when (val img = this["image"]) {
            is JsonObject -> img.optString("url")
            is JsonArray -> when (val first = img.firstOrNull()) {
                is JsonObject -> first.optString("url")
                else -> first?.jsonPrimitive?.content?.ifBlank { null }
            }

            else -> img?.jsonPrimitive?.content?.ifBlank { null }
        }

        fun JsonObject.toLdSnippet() = LdSnippet(
            name = optString("name") ?: optString("headline"),
            description = optString("description"),
            image = imageUrl(),
        )

        val jsonLd: LdSnippet = Regex(
            """<script[^>]+type=["']application/ld\+json["'][^>]*>(.*?)</script>""",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
        ).findAll(html).firstNotNullOfOrNull { m ->
            runCatching {
                val element = jsonConfig.parseToJsonElement(m.groupValues[1].trim())
                if (element is JsonObject) {
                    val candidates = if (element.containsKey("@graph")) {
                        element["@graph"]?.jsonArray?.mapNotNull { it as? JsonObject }
                            ?: emptyList()
                    } else {
                        listOf(element)
                    }
                    candidates
                        .map { it.toLdSnippet() }
                        .firstOrNull { it.name != null || it.image != null }
                } else null
            }.getOrNull()
        } ?: LdSnippet(null, null, null)

        val faviconHref: String? = listOf(
            Regex(
                """<link[^>]+rel=["']shortcut icon["'][^>]+href=["']([^"']+)["']""",
                RegexOption.IGNORE_CASE
            ),
            Regex(
                """<link[^>]+href=["']([^"']+)["'][^>]+rel=["']shortcut icon["']""",
                RegexOption.IGNORE_CASE
            ),
            Regex(
                """<link[^>]+rel=["']icon["'][^>]+href=["']([^"']+)["']""",
                RegexOption.IGNORE_CASE
            ),
            Regex(
                """<link[^>]+href=["']([^"']+)["'][^>]+rel=["']icon["']""",
                RegexOption.IGNORE_CASE
            ),
            Regex(
                """<link[^>]+rel=["']apple-touch-icon["'][^>]+href=["']([^"']+)["']""",
                RegexOption.IGNORE_CASE
            ),
            Regex(
                """<link[^>]+href=["']([^"']+)["'][^>]+rel=["']apple-touch-icon["']""",
                RegexOption.IGNORE_CASE
            ),
        ).firstNotNullOfOrNull { it.find(html)?.groupValues?.get(1)?.trim() }

        val title = ogContent("title")
            ?: metaName("twitter:title")
            ?: jsonLd.name
            ?: Regex("<title[^>]*>([^<]+)</title>", RegexOption.IGNORE_CASE)
                .find(html)?.groupValues?.get(1)?.trim()?.decodeHtmlEntities()

        val description = ogContent("description")
            ?: metaName("twitter:description")
            ?: metaName("description")
            ?: jsonLd.description

        val rawImageUrl = ogContent("image:secure_url")
            ?: ogContent("image")
            ?: metaName("twitter:image")
            ?: metaName("twitter:image:src")
            ?: jsonLd.image

        val domain = runCatching { URI(url).host?.removePrefix("www.") }.getOrNull()
        val imageUrl = rawImageUrl?.let { resolveUrl(url, it) }
        val faviconUrl =
            faviconHref?.let { resolveUrl(url, it) } ?: domain?.let { "https://$it/favicon.ico" }

        val metadata = LinkMetadata(
            url = url,
            title = title,
            description = description,
            imageUrl = imageUrl,
            faviconUrl = faviconUrl,
            siteName = ogContent("site_name") ?: domain,
            domain = domain,
        )

        memCache[url] = metadata
        writeDiskCache(context, metadata)
        metadata
    }

@Composable
fun LinkPreviewCard(
    url: String,
    modifier: Modifier = Modifier,
    inBubble: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current

    var state by remember(url) { mutableStateOf<LinkPreviewState>(LinkPreviewState.Loading) }
    var loadTrigger by remember(url) { mutableIntStateOf(0) }

    val handleClick by rememberUpdatedState<() -> Unit>(
        onClick ?: {
            runCatching { uriHandler.openUri(url) }
            Unit
        }
    )

    val previewErrorMessage = stringResource(R.string.link_preview_load_failed)
    LaunchedEffect(url, loadTrigger) {
        state = LinkPreviewState.Loading
        state = runCatching { LinkPreviewState.Success(fetchLinkMetadata(url, context)) }
            .getOrElse { e -> LinkPreviewState.Error(e.message ?: previewErrorMessage) }
    }

    val bubbleContentColor = contentColorFor(MaterialTheme.colorScheme.primary)
    val containerColor = if (inBubble) {
        bubbleContentColor.copy(alpha = 0.14f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val accentBarColor = if (inBubble) {
        bubbleContentColor.copy(alpha = 0.85f)
    } else {
        MaterialTheme.colorScheme.primary
    }
    val primaryTextColor = if (inBubble) bubbleContentColor else MaterialTheme.colorScheme.onSurface
    val secondaryTextColor = if (inBubble) {
        bubbleContentColor.copy(alpha = 0.82f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val siteTextColor = if (inBubble) bubbleContentColor else MaterialTheme.colorScheme.primary

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = handleClick),
        shape = RoundedCornerShape(8.dp),
        color = containerColor
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight()
                    .background(accentBarColor)
            )

            Box(modifier = Modifier.weight(1f)) {
                AnimatedContent(
                    targetState = state,
                    transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
                    label = "linkPreviewState",
                ) { currentState ->
                    when (currentState) {
                        is LinkPreviewState.Loading -> LinkPreviewSkeleton(inBubble = inBubble)
                        is LinkPreviewState.Error -> LinkPreviewError(
                            url = url,
                            message = currentState.message,
                            textColor = primaryTextColor,
                            secondaryColor = secondaryTextColor,
                            onRetry = { loadTrigger++ },
                        )

                        is LinkPreviewState.Success -> LinkPreviewContent(
                            metadata = currentState.metadata,
                            siteColor = siteTextColor,
                            titleColor = primaryTextColor,
                            descriptionColor = secondaryTextColor
                        )
                    }
                }
            }
        }
    }
}

/**
 * Compact Telegram-style link preview: site/title/description on the left, small rounded
 * square thumbnail (56dp) on the right so links never inflate into half-screen banners.
 */
@Composable
private fun LinkPreviewContent(
    metadata: LinkMetadata,
    siteColor: Color,
    titleColor: Color,
    descriptionColor: Color
) {
    val context = LocalContext.current

    val previewImageRequest = remember(metadata.imageUrl) {
        ImageRequest.Builder(context)
            .data(metadata.imageUrl)
            .diskCachePolicy(CachePolicy.ENABLED)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .crossfade(true)
            .build()
    }

    val faviconImageRequest = remember(metadata.faviconUrl) {
        ImageRequest.Builder(context)
            .data(metadata.faviconUrl)
            .diskCachePolicy(CachePolicy.ENABLED)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .crossfade(true)
            .build()
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            val headerLabel = metadata.siteName?.takeIf { it.isNotBlank() } ?: metadata.domain
            if (headerLabel != null) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (metadata.faviconUrl != null) {
                        AsyncImage(
                            model = faviconImageRequest,
                            contentDescription = null,
                            modifier = Modifier
                                .size(13.dp)
                                .clip(CircleShape),
                        )
                    }
                    Text(
                        text = headerLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = siteColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            metadata.title?.takeIf { it.isNotBlank() }?.let { title ->
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = titleColor
                )
            }

            metadata.description?.takeIf { it.isNotBlank() }?.let { desc ->
                Text(
                    text = desc,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    color = descriptionColor
                )
            }
        }

        if (metadata.imageUrl != null) {
            AsyncImage(
                model = previewImageRequest,
                contentDescription = metadata.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(8.dp))
            )
        }
    }
}

@Composable
private fun LinkPreviewSkeleton(inBubble: Boolean = false) {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val sweepPosition by transition.animateFloat(
        initialValue = -600f,
        targetValue = 1_400f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmerSweep",
    )

    val base = if (inBubble) {
        contentColorFor(MaterialTheme.colorScheme.primary).copy(alpha = 0.18f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val highlight = if (inBubble) {
        contentColorFor(MaterialTheme.colorScheme.primary).copy(alpha = 0.32f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }

    val shimmerBrush = Brush.linearGradient(
        colors = listOf(base, highlight, base),
        start = Offset(sweepPosition, 0f),
        end = Offset(sweepPosition + 600f, 300f),
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.weight(1f)
        ) {
            SkeletonLine(0.45f, 11.dp, shimmerBrush)
            SkeletonLine(0.85f, 14.dp, shimmerBrush)
            SkeletonLine(0.70f, 11.dp, shimmerBrush)
        }
        Box(
            Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(shimmerBrush)
        )
    }
}

@Composable
private fun LinkPreviewError(
    url: String,
    message: String = stringResource(R.string.link_preview_error_default),
    textColor: Color = MaterialTheme.colorScheme.error,
    secondaryColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    onRetry: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.round_link_off_24),
            contentDescription = null,
            tint = textColor,
            modifier = Modifier.size(18.dp)
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.labelMedium,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = url,
                style = MaterialTheme.typography.bodySmall,
                color = secondaryColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = onRetry, modifier = Modifier.size(32.dp)) {
            Icon(
                painter = painterResource(R.drawable.round_refresh_24),
                contentDescription = stringResource(R.string.link_preview_retry),
                tint = secondaryColor,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun SkeletonLine(
    widthFraction: Float,
    height: Dp,
    brush: Brush,
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.extraSmall,
) {
    Box(
        modifier = modifier
            .fillMaxWidth(widthFraction)
            .height(height)
            .clip(shape)
            .background(brush),
    )
}

@Preview(showBackground = true, widthDp = 320)
@Composable
private fun PreviewLinkPreviewCompact() {
    MaterialTheme {
        Box(modifier = Modifier.padding(16.dp)) {
            LinkPreviewCard(
                url = "https://kotlinlang.org/docs/compose.html",
            )
        }
    }
}
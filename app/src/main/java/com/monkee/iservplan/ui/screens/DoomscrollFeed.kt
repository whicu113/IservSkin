package com.monkee.iservplan.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.monkee.iservplan.ui.components.AppStateCard
import com.monkee.iservplan.ui.theme.AppAnim
import com.monkee.iservplan.ui.theme.AppRadius
import com.monkee.iservplan.ui.theme.AppSizes
import com.monkee.iservplan.ui.theme.AppSpacing
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

// ─────────────────────────────────────────────────────────────
//  Doomscroll-Feed: endloser Strom aus zufälligen Wikipedia-Artikeln.
//  Nutzt die MediaWiki Action-API als einzelne Batch-Anfrage (15 Artikel
//  pro Request statt 8 parallelen REST-Calls -> kein HTTP-429-Rate-Limit).
// ─────────────────────────────────────────────────────────────

internal data class FeedItem(
    val id: Long,
    val title: String,
    val extract: String,
    val url: String,
    val thumbUrl: String?
)

private const val WIKI_BATCH_URL =
    "https://de.wikipedia.org/w/api.php?action=query&format=json" +
        "&generator=random&grnnamespace=0&grnlimit=15" +
        "&prop=extracts|pageimages|info|pageprops" +
        "&exintro=1&explaintext=1&exchars=460" +
        "&piprop=thumbnail&pithumbsize=480" +
        "&inprop=url&ppprop=disambiguation"

private const val USER_AGENT = "IservPlanAndroid/1.0 (https://github.com/whicu113/IservSkin)"

private fun ensureHttpsUrl(raw: String?): String? {
    val trimmed = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    return when {
        trimmed.startsWith("https://") -> trimmed
        trimmed.startsWith("http://") -> "https://" + trimmed.removePrefix("http://")
        trimmed.startsWith("//") -> "https:$trimmed"
        else -> null
    }
}

private data class BatchFetchResult(
    val items: List<FeedItem>,
    val errorHint: String? = null
)

private suspend fun fetchArticleBatch(): BatchFetchResult = withContext(Dispatchers.IO) {
    var conn: HttpURLConnection? = null
    try {
        conn = (URL(WIKI_BATCH_URL).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 10_000
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", USER_AGENT)
        }
        val code = conn.responseCode
        if (code == 429) {
            return@withContext BatchFetchResult(emptyList(), "Wikipedia-Limit kurz erreicht – tippe auf Erneut versuchen.")
        }
        if (code != HttpURLConnection.HTTP_OK) {
            return@withContext BatchFetchResult(emptyList(), "Server-Antwort HTTP $code")
        }

        val root = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
        val pages = root.optJSONObject("query")?.optJSONObject("pages")
            ?: return@withContext BatchFetchResult(emptyList())

        val parsed = ArrayList<FeedItem>(15)
        val keys = pages.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val page = pages.optJSONObject(key) ?: continue
            val pageProps = page.optJSONObject("pageprops")
            if (pageProps != null && pageProps.has("disambiguation")) continue

            val pageId = page.optLong("pageid", -1L)
            if (pageId <= 0L) continue

            val title = page.optString("title").trim()
            val extract = page.optString("extract").trim()
            if (title.isEmpty() || extract.length < 70) continue

            val pageUrl = ensureHttpsUrl(page.optString("fullurl")) ?: continue
            val thumb = ensureHttpsUrl(page.optJSONObject("thumbnail")?.optString("source"))

            parsed.add(
                FeedItem(
                    id = pageId,
                    title = title,
                    extract = extract,
                    url = pageUrl,
                    thumbUrl = thumb
                )
            )
        }
        BatchFetchResult(parsed.shuffled())
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        BatchFetchResult(emptyList(), "Verbindung fehlgeschlagen. Prüfe deine Internetverbindung.")
    } finally {
        conn?.disconnect()
    }
}

internal class DoomscrollFeedState {
    val items = mutableStateListOf<FeedItem>()
    var loading by mutableStateOf(false)
        private set
    var failed by mutableStateOf(false)
        private set
    var errorMessage by mutableStateOf<String?>(null)
        private set
    private val seen = HashSet<Long>()
    private var fetchJob: Job? = null

    fun requestMore(scope: CoroutineScope) {
        if (loading || failed) return
        loading = true
        errorMessage = null
        fetchJob = scope.launch {
            try {
                var result = fetchArticleBatch()
                var fresh = result.items.filter { seen.add(it.id) }
                // One quiet retry after short pause if empty (e.g. brief 429/timeout)
                if (fresh.isEmpty()) {
                    delay(900L)
                    result = fetchArticleBatch()
                    fresh = result.items.filter { seen.add(it.id) }
                }
                if (fresh.isEmpty()) {
                    failed = true
                    errorMessage = result.errorHint ?: "Weitere Artikel konnten gerade nicht geladen werden."
                } else {
                    items.addAll(fresh)
                }
            } finally {
                loading = false
            }
        }
    }

    fun retry(scope: CoroutineScope) {
        failed = false
        errorMessage = null
        requestMore(scope)
    }

    fun refresh(scope: CoroutineScope) {
        fetchJob?.cancel()
        loading = false
        failed = false
        errorMessage = null
        items.clear()
        seen.clear()
        requestMore(scope)
    }
}

private val imageCache = LruCache<String, Bitmap>(32)

private fun downloadBitmap(url: String): Bitmap? {
    imageCache.get(url)?.let { if (!it.isRecycled) return it }
    var conn: HttpURLConnection? = null
    return try {
        conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8_000
            readTimeout = 8_000
            setRequestProperty("User-Agent", USER_AGENT)
        }
        if (conn.responseCode != HttpURLConnection.HTTP_OK) return null
        val opts = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        conn.inputStream.use { BitmapFactory.decodeStream(it, null, opts) }
            ?.also { imageCache.put(url, it) }
    } catch (_: Exception) {
        null
    } catch (_: OutOfMemoryError) {
        imageCache.evictAll()
        null
    } finally {
        conn?.disconnect()
    }
}

@Composable
private fun FeedImage(url: String) {
    val bitmap by produceState<Bitmap?>(initialValue = imageCache.get(url), key1 = url) {
        if (value == null || value?.isRecycled == true) {
            value = withContext(Dispatchers.IO) { downloadBitmap(url) }
        }
    }
    // Fixed 180.dp container prevents card height jumps while scrolling
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
    ) {
        Crossfade(
            targetState = bitmap?.takeIf { !it.isRecycled },
            animationSpec = tween(AppAnim.fastMs),
            label = "feedImg"
        ) { bmp ->
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
internal fun DoomscrollFeed(
    modifier: Modifier = Modifier,
    state: DoomscrollFeedState = remember { DoomscrollFeedState() },
    listState: LazyListState = rememberLazyListState()
) {
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current

    val nearEnd by remember(listState) {
        derivedStateOf {
            val info = listState.layoutInfo
            val total = info.totalItemsCount
            if (total == 0) true
            else {
                val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
                lastVisible >= total - 6
            }
        }
    }

    LaunchedEffect(nearEnd, state.items.size, state.failed) {
        if (nearEnd) state.requestMore(scope)
    }

    Box(modifier = modifier, contentAlignment = Alignment.TopCenter) {
        if (state.items.isEmpty() && state.failed) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(AppSpacing.xl),
                contentAlignment = Alignment.Center
            ) {
                AppStateCard(
                    icon = Icons.Rounded.WifiOff,
                    title = "Feed konnte nicht geladen werden",
                    subtitle = state.errorMessage ?: "Prüfe deine Internetverbindung oder tippe auf „Erneut versuchen“.",
                    actionLabel = "Erneut versuchen",
                    onAction = { state.retry(scope) },
                    isError = true,
                    modifier = Modifier.widthIn(max = AppSizes.maxContentWidth)
                )
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = AppSizes.maxContentWidth),
                contentPadding = PaddingValues(AppSpacing.md),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
            ) {
                items(state.items, key = { it.id }) { item ->
                    FeedCard(
                        item = item,
                        onOpen = {
                            try {
                                uriHandler.openUri(item.url)
                            } catch (_: Exception) {
                            }
                        }
                    )
                }
                item(key = "footer") {
                    FeedFooter(
                        isInitial = state.items.isEmpty(),
                        failed = state.failed,
                        errorMessage = state.errorMessage,
                        onRetry = { state.retry(scope) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FeedCard(item: FeedItem, onOpen: () -> Unit) {
    var expanded by remember(item.id) { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(AppRadius.lg),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(AppSizes.borderThin, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AppRadius.lg))
            .clickable { expanded = !expanded }
    ) {
        item.thumbUrl?.let { FeedImage(it) }

        Column(modifier = Modifier.padding(AppSpacing.lg)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(AppSpacing.xs))
            Text(
                text = item.extract,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = if (expanded) Int.MAX_VALUE else 5,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(AppSpacing.xs))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Wikipedia",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onOpen) {
                    Text("Artikel öffnen")
                    Spacer(modifier = Modifier.width(AppSpacing.xxs))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.height(AppSizes.iconSmall)
                    )
                }
            }
        }
    }
}

@Composable
private fun FeedFooter(
    isInitial: Boolean,
    failed: Boolean,
    errorMessage: String?,
    onRetry: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = AppSpacing.xl),
        contentAlignment = Alignment.Center
    ) {
        if (failed) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = AppSpacing.lg)
            ) {
                Text(
                    text = errorMessage ?: "Weitere Artikel konnten nicht geladen werden.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(AppSpacing.md))
                Button(onClick = onRetry) { Text("Erneut versuchen") }
            }
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
            ) {
                CircularProgressIndicator()
                if (isInitial) {
                    Text(
                        text = "Zufällige Artikel werden geladen…",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

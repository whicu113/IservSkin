package com.monkee.iservplan.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import com.monkee.iservplan.ui.theme.AppRadius
import com.monkee.iservplan.ui.theme.AppSizes
import com.monkee.iservplan.ui.theme.AppSpacing
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

// ─────────────────────────────────────────────────────────────
//  Doomscroll-Feed: endloser Strom aus zufälligen Wikipedia-Artikeln.
//  Keine neuen Dependencies (nur HttpURLConnection + org.json aus Android).
//  State ist in DoomscrollFeedState gekapselt, damit Tab-Wechsel in
//  MainScreen weder Artikel noch Scrollposition verlieren.
// ─────────────────────────────────────────────────────────────

internal data class FeedItem(
    val id: Long,
    val title: String,
    val extract: String,
    val url: String,
    val thumbUrl: String?
)

private const val WIKI_RANDOM = "https://de.wikipedia.org/api/rest_v1/page/random/summary"
private const val USER_AGENT = "IservSkin/1.0 (Schulprojekt)"
private const val BATCH_SIZE = 8

private fun ensureHttpsUrl(raw: String?): String? {
    val trimmed = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    return when {
        trimmed.startsWith("https://") -> trimmed
        trimmed.startsWith("http://") -> "https://" + trimmed.removePrefix("http://")
        trimmed.startsWith("//") -> "https:$trimmed"
        else -> null
    }
}

private suspend fun fetchOneArticle(): FeedItem? = withContext(Dispatchers.IO) {
    var conn: HttpURLConnection? = null
    try {
        conn = (URL(WIKI_RANDOM).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8_000
            readTimeout = 8_000
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", USER_AGENT)
        }
        if (conn.responseCode != HttpURLConnection.HTTP_OK) return@withContext null

        val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
        if (json.optString("type") != "standard") return@withContext null
        val pageId = json.optLong("pageid", -1L)
        if (pageId <= 0L) return@withContext null

        val title = json.optString("title").trim()
        val extract = json.optString("extract").trim()
        if (title.isEmpty() || extract.length < 80) return@withContext null

        val urls = json.optJSONObject("content_urls")
        val pageUrl = ensureHttpsUrl(
            urls?.optJSONObject("mobile")?.optString("page")
                ?: urls?.optJSONObject("desktop")?.optString("page")
        ) ?: return@withContext null

        FeedItem(
            id = pageId,
            title = title,
            extract = extract,
            url = pageUrl,
            thumbUrl = ensureHttpsUrl(json.optJSONObject("thumbnail")?.optString("source"))
        )
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    } finally {
        conn?.disconnect()
    }
}

private suspend fun fetchBatch(count: Int): List<FeedItem> = coroutineScope {
    (1..count).map { async { fetchOneArticle() } }.awaitAll().filterNotNull()
}

internal class DoomscrollFeedState {
    val items = mutableStateListOf<FeedItem>()
    var loading by mutableStateOf(false)
        private set
    var failed by mutableStateOf(false)
        private set
    private val seen = HashSet<Long>()
    private var fetchJob: Job? = null

    fun requestMore(scope: CoroutineScope) {
        if (loading || failed) return
        loading = true
        fetchJob = scope.launch {
            try {
                val fresh = fetchBatch(BATCH_SIZE).filter { seen.add(it.id) }
                if (fresh.isEmpty()) failed = true else items.addAll(fresh)
            } finally {
                loading = false
            }
        }
    }

    fun retry(scope: CoroutineScope) {
        failed = false
        requestMore(scope)
    }

    fun refresh(scope: CoroutineScope) {
        fetchJob?.cancel()
        loading = false
        failed = false
        items.clear()
        seen.clear()
        requestMore(scope)
    }
}

private val imageCache = LruCache<String, Bitmap>(40)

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
        conn.inputStream.use { BitmapFactory.decodeStream(it) }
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
    bitmap?.takeIf { !it.isRecycled }?.let { bmp ->
        Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
        )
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
                lastVisible >= total - 4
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
                    subtitle = "Prüfe deine Internetverbindung oder tippe auf „Erneut versuchen“.",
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
                    Spacer(modifier = Modifier.widthIn(min = AppSpacing.xxs))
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
                    text = "Weitere Artikel konnten nicht geladen werden. Prüfe deine Internetverbindung.",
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

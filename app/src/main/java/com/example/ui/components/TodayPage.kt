package com.example.ui.components

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.CalendarContract
import android.provider.ContactsContract
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.AgendaEvent
import com.example.data.AgendaRepository
import com.example.data.FavoriteContact
import com.example.data.FavoritesRepository
import com.example.data.Headline
import com.example.data.HeadlinesRepository
import com.example.data.TodoItem
import com.example.data.TodoStore
import com.example.model.InstalledApp
import com.example.model.TodayWidgetEntry
import com.example.model.TodayWidgetType
import com.example.model.WidgetSpanSize
import com.example.viewmodel.LauncherUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val TodayRed = Color(0xFFFF453A)
private val TodayBlue = Color(0xFF0A84FF)
private val TodayGreen = Color(0xFF30D158)
private val TodayPink = Color(0xFFFF375F)
private val TodayOrange = Color(0xFFFF9F0A)

private fun heightFor(span: WidgetSpanSize): Dp = when (span) {
    WidgetSpanSize.SMALL -> 172.dp
    WidgetSpanSize.MEDIUM -> 172.dp
    WidgetSpanSize.LARGE -> 358.dp
    WidgetSpanSize.XLARGE -> 544.dp
}

/** Consecutive Small widgets sit side by side in one row, exactly like the iOS Today view; everything else is full width. */
private fun groupRows(list: List<TodayWidgetEntry>): List<List<TodayWidgetEntry>> {
    val rows = ArrayList<List<TodayWidgetEntry>>()
    var i = 0
    while (i < list.size) {
        val a = list[i]
        val b = list.getOrNull(i + 1)
        if (a.span == WidgetSpanSize.SMALL && b != null && b.span == WidgetSpanSize.SMALL) {
            rows.add(listOf(a, b)); i += 2
        } else {
            rows.add(listOf(a)); i += 1
        }
    }
    return rows
}

private fun Context.safeStart(intent: Intent) {
    runCatching { startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

/**
 * The left-most page: a vertical stack of live widgets. Edit (top right) lets you drag to reorder, remove with the minus,
 * change a widget's size with the badge, and add new ones from the picker.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TodayPage(
    state: LauncherUiState,
    onLaunchApp: (InstalledApp) -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenWeather: () -> Unit,
    onOpenWallpaper: () -> Unit,
    onOpenNotes: () -> Unit,
    onSaveWidgets: (List<TodayWidgetEntry>) -> Unit,
    onScrollStateChanged: (Boolean) -> Unit = {}
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val cutoutTop = WindowInsets.displayCutout.asPaddingValues().calculateTopPadding()
    val topInset = maxOf(statusTop, cutoutTop, 30.dp)
    val listState = rememberLazyListState()

    LaunchedEffect(listState.isScrollInProgress) { onScrollStateChanged(listState.isScrollInProgress) }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { onScrollStateChanged(false) } }

    val saved = state.preferences.todayWidgets
    val widgets = remember { mutableStateListOf<TodayWidgetEntry>().apply { addAll(saved) } }
    var editing by remember { mutableStateOf(false) }
    var showAdd by remember { mutableStateOf(false) }
    var draggingId by remember { mutableStateOf<String?>(null) }
    var dragDelta by remember { mutableFloatStateOf(0f) }
    // while a drag is in progress the row grouping is frozen, so rows move as whole units and keep their identity
    var dragRows by remember { mutableStateOf<List<List<TodayWidgetEntry>>?>(null) }
    val rows = dragRows ?: groupRows(widgets.toList())

    // follow outside changes only while not editing (our own edits are already in the local list)
    LaunchedEffect(saved, editing) {
        if (!editing && widgets.toList() != saved) {
            widgets.clear()
            widgets.addAll(saved)
        }
    }

    fun commit() = onSaveWidgets(widgets.toList())

    BackHandler(enabled = editing || showAdd) {
        if (showAdd) showAdd = false else {
            editing = false
            draggingId = null
        }
    }

    fun finishDrag() {
        dragRows?.let { frozen ->
            val flat = frozen.flatten()
            widgets.clear()
            widgets.addAll(flat)
        }
        dragRows = null
        draggingId = null
        dragDelta = 0f
        commit()
    }

    fun swapIfNeeded() {
        val id = draggingId ?: return
        val current = dragRows ?: return
        val infos = listState.layoutInfo.visibleItemsInfo
        val cur = infos.firstOrNull { it.key == id } ?: return
        val center = cur.offset + dragDelta + cur.size / 2f
        val target = infos.firstOrNull { info ->
            info.key != id && current.any { it.first().id == info.key } && center >= info.offset && center <= info.offset + info.size
        }
        if (target != null) {
            val from = current.indexOfFirst { it.first().id == id }
            val to = current.indexOfFirst { it.first().id == target.key }
            if (from >= 0 && to >= 0 && from != to) {
                val newOffset = if (to > from) target.offset + target.size - cur.size else target.offset
                val moved = current.toMutableList()
                moved.add(to, moved.removeAt(from))
                dragRows = moved
                dragDelta += (cur.offset - newOffset)
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        }
        // keep the list moving while the dragged widget is held near an edge
        val vpStart = listState.layoutInfo.viewportStartOffset
        val vpEnd = listState.layoutInfo.viewportEndOffset
        val edge = with(density) { 90.dp.toPx() }
        val dy = when {
            center < vpStart + edge -> -22f
            center > vpEnd - edge -> 22f
            else -> 0f
        }
        if (dy != 0f) scope.launch { dragDelta += listState.scrollBy(dy) }
    }

    val fadeStart = topInset - 14.dp
    val fadeEnd = topInset + 20.dp

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .testTag("today_view_page")
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    // same soft fade as the App Library: content slides up under the status bar and dissolves instead of being cut off
                    if (size.height >= 2f) drawRect(
                        brush = Brush.verticalGradient(
                            colorStops = arrayOf(
                                0f to Color.Transparent,
                                (fadeStart.toPx() / size.height).coerceIn(0f, 0.98f) to Color.Transparent,
                                (fadeEnd.toPx() / size.height).coerceIn(0.01f, 0.99f) to Color.Black,
                                1f to Color.Black
                            )
                        ),
                        blendMode = BlendMode.DstIn
                    )
                }
                .imePadding()
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(top = fadeEnd + 6.dp, bottom = navBottom + 110.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            userScrollEnabled = draggingId == null
        ) {
            item(key = "today_header") {
                TodayHeader(
                    timeMillis = state.currentTimeMillis,
                    editing = editing,
                    onToggleEdit = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        editing = !editing
                        draggingId = null
                        if (!editing) showAdd = false
                    },
                    modifier = Modifier.widthIn(max = 560.dp).animateItem()
                )
            }

            items(rows, key = { it.first().id }) { group ->
                val rowKey = group.first().id
                val h by animateDpAsState(heightFor(group.first().span), spring(dampingRatio = 0.85f, stiffness = 420f), label = "todayWidgetH")
                val isDragging = draggingId == rowKey
                Row(
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .height(h)
                        .then(
                            if (isDragging) {
                                Modifier
                                    .zIndex(5f)
                                    .graphicsLayer {
                                        translationY = dragDelta
                                        scaleX = 1.03f
                                        scaleY = 1.03f
                                    }
                            } else Modifier.animateItem()
                        ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    group.forEach { entry ->
                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            TodayWidgetBody(
                                entry = entry,
                                state = state,
                                editing = editing,
                                onLaunchApp = onLaunchApp,
                                onOpenCalendar = onOpenCalendar,
                                onOpenWeather = onOpenWeather,
                                onOpenWallpaper = onOpenWallpaper,
                                onOpenNotes = onOpenNotes
                            )
                            if (editing) {
                                // drag layer: press and hold anywhere on the widget, then move its whole row
                                Box(
                                    modifier = Modifier
                                        .matchParentSizeCompat()
                                        .pointerInput(rowKey) {
                                            detectDragGesturesAfterLongPress(
                                                onDragStart = {
                                                    dragRows = groupRows(widgets.toList())
                                                    draggingId = rowKey
                                                    dragDelta = 0f
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                },
                                                onDragEnd = {
                                                    finishDrag()
                                                },
                                                onDragCancel = {
                                                    finishDrag()
                                                },
                                                onDrag = { change, amount ->
                                                    change.consume()
                                                    dragDelta += amount.y
                                                    swapIfNeeded()
                                                }
                                            )
                                        }
                                )
                                EditBadge(
                                    modifier = Modifier.align(Alignment.TopStart).padding(start = 4.dp, top = 4.dp),
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        widgets.removeAll { it.id == entry.id }
                                        commit()
                                    }
                                ) {
                                    Box(Modifier.width(11.dp).height(2.4.dp).clip(CircleShape).background(Color(0xFF14141C)))
                                }
                                SizeBadge(
                                    label = entry.span.title,
                                    modifier = Modifier.align(Alignment.TopEnd).padding(end = 6.dp, top = 6.dp),
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        val i = widgets.indexOfFirst { it.id == entry.id }
                                        if (i >= 0) {
                                            widgets[i] = widgets[i].copy(span = widgets[i].span.nextSize())
                                            commit()
                                        }
                                    }
                                )
                            }
                        }
                    }
                    if (group.size == 1 && group.first().span == WidgetSpanSize.SMALL) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            if (editing) {
                item(key = "today_add") {
                    AddWidgetButton(
                        modifier = Modifier.widthIn(max = 560.dp).animateItem(),
                        onClick = { showAdd = true }
                    )
                }
            } else if (widgets.isEmpty()) {
                item(key = "today_empty") {
                    EmptyToday(
                        modifier = Modifier.widthIn(max = 560.dp).animateItem(),
                        onAdd = {
                            editing = true
                            showAdd = true
                        }
                    )
                }
            }
        }

        if (showAdd) {
            AddWidgetSheet(
                onDismiss = { showAdd = false },
                onPick = { type ->
                    val newEntry = TodayWidgetEntry("w" + System.currentTimeMillis().toString(36), type, type.defaultSpan)
                    widgets.add(newEntry)
                    commit()
                    showAdd = false
                    scope.launch {
                        delay(120)
                        listState.animateScrollToItem((listState.layoutInfo.totalItemsCount - 2).coerceAtLeast(0))
                    }
                }
            )
        }
    }
}

private fun Modifier.matchParentSizeCompat(): Modifier = this.fillMaxSize()

@Composable
private fun TodayHeader(timeMillis: Long, editing: Boolean, onToggleEdit: () -> Unit, modifier: Modifier = Modifier) {
    val date = remember(timeMillis / 60_000L) {
        SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(Date(timeMillis)).uppercase(Locale.getDefault())
    }
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 4.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                date,
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp),
                color = Color.White.copy(alpha = 0.62f)
            )
            Text(
                "Today",
                style = MaterialTheme.typography.headlineLarge.copy(fontSize = 34.sp, fontWeight = FontWeight.Bold),
                color = Color.White
            )
        }
        val pill = RoundedCornerShape(50)
        Box(
            modifier = Modifier
                .padding(bottom = 6.dp)
                .clip(pill)
                .clickable(onClick = onToggleEdit)
        ) {
            QweaLiquidGlassBackground(shape = pill, highContrast = false, useModalBackdrop = true)
            Text(
                if (editing) "Done" else "Edit",
                color = if (editing) TodayBlue else Color.White,
                fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun EditBadge(modifier: Modifier, onClick: () -> Unit, content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier = modifier
            .size(26.dp)
            .clip(CircleShape)
            .background(Color(0xE6767684))
            .border(0.6.dp, Color.White.copy(alpha = 0.3f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
        content = content
    )
}

@Composable
private fun SizeBadge(label: String, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(Color(0xE6252B48))
            .border(0.8.dp, TodayBlue.copy(alpha = 0.7f), CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64D2FF))
    }
}

@Composable
private fun AddWidgetButton(modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier = modifier.fillMaxWidth().height(58.dp).clip(shape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        QweaLiquidGlassBackground(shape = shape, highContrast = false, useModalBackdrop = true)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier.size(24.dp).clip(CircleShape).background(TodayBlue),
                contentAlignment = Alignment.Center
            ) { PlusGlyph(Color.White, 12.dp, 2.dp) }
            Text("Add Widget", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun EmptyToday(modifier: Modifier, onAdd: () -> Unit) {
    val shape = RoundedCornerShape(26.dp)
    Box(modifier = modifier.fillMaxWidth().clip(shape).clickable(onClick = onAdd)) {
        QweaLiquidGlassBackground(shape = shape, highContrast = false, useModalBackdrop = true)
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("Nothing here yet", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            Text("Tap to add widgets: your calendar, to-dos, weather and more.", color = Color.White.copy(alpha = 0.65f), fontSize = 13.sp)
        }
    }
}

@Composable
private fun AddWidgetSheet(onDismiss: () -> Unit, onPick: (TodayWidgetType) -> Unit) {
    val shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.5f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.72f)
                .clip(shape)
                .background(Color(0xFF1C1C1E).copy(alpha = 0.97f))
                .border(0.8.dp, Color.White.copy(alpha = 0.14f), shape)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {})
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(top = 18.dp)) {
                Text(
                    "Add Widget",
                    color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 4.dp)
                )
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 40.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(TodayWidgetType.entries.toList(), key = { it.name }) { type ->
                        val row = RoundedCornerShape(18.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(row)
                                .background(Color.White.copy(alpha = 0.07f))
                                .clickable { onPick(type) }
                                .padding(horizontal = 16.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(type.title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                                Text(type.subtitle, color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
                            }
                            Box(
                                modifier = Modifier.size(28.dp).clip(CircleShape).background(TodayBlue),
                                contentAlignment = Alignment.Center
                            ) { PlusGlyph(Color.White, 13.dp, 2.dp) }
                        }
                    }
                }
            }
        }
    }
}

// =====================================================================================================================
// One widget
// =====================================================================================================================

@Composable
private fun TodayWidgetBody(
    entry: TodayWidgetEntry,
    state: LauncherUiState,
    editing: Boolean,
    onLaunchApp: (InstalledApp) -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenWeather: () -> Unit,
    onOpenWallpaper: () -> Unit,
    onOpenNotes: () -> Unit
) {
    val type = entry.type
    val base = type.base
    CompositionLocalProvider(LocalWidgetTapScope provides "today:${entry.id}:") {
        if (base != null) {
            val origin = remember { mutableStateOf(Offset.Zero) }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .onGloballyPositioned { origin.value = it.positionInRoot() }
                    .then(
                        if (!editing) {
                            // the shared widgets register their buttons with WidgetTapRegistry; fall back to "open the widget's app"
                            Modifier.pointerInput(entry.id, type) {
                                detectTapGestures { local ->
                                    if (!WidgetTapRegistry.dispatch(origin.value + local)) {
                                        when (type) {
                                            TodayWidgetType.CLOCK, TodayWidgetType.CALENDAR -> onOpenCalendar()
                                            TodayWidgetType.WEATHER, TodayWidgetType.SOLAR -> onOpenWeather()
                                            TodayWidgetType.BATTERY -> onOpenWallpaper()
                                            TodayWidgetType.SUGGESTIONS -> state.recentApps.firstOrNull()?.let(onLaunchApp)
                                            TodayWidgetType.NOTES -> onOpenNotes()
                                            else -> Unit
                                        }
                                    }
                                }
                            }
                        } else Modifier
                    )
            ) {
                HomeWidgetCard(
                    type = base,
                    spanSize = entry.span,
                    state = state,
                    isJiggleMode = editing,
                    fillCellBounds = true,
                    edgeInsetH = 0.dp,
                    edgeInsetTop = 0.dp,
                    edgeInsetBottom = 0.dp,
                    onLaunchApp = onLaunchApp,
                    onOpenWallpaperPicker = onOpenWallpaper,
                    modifier = Modifier.fillMaxSize()
                )
            }
        } else {
            TodayFrame(span = entry.span, jiggle = editing, padded = type != TodayWidgetType.PHOTO) {
                when (type) {
                    TodayWidgetType.UP_NEXT -> UpNextContent(entry.span, state.currentTimeMillis, editing, onOpenCalendar)
                    TodayWidgetType.TODO -> TodoContent(entry.span, editing)
                    TodayWidgetType.FAVORITES -> FavoritesContent(entry.span, editing)
                    TodayWidgetType.HEADLINES -> HeadlinesContent(entry.span, editing)
                    TodayWidgetType.PHOTO -> PhotoContent(entry.id, editing)
                    else -> Unit
                }
            }
        }
    }
}

@Composable
private fun TodayFrame(span: WidgetSpanSize, jiggle: Boolean, padded: Boolean = true, content: @Composable BoxScope.() -> Unit) {
    val shape = RoundedCornerShape(if (span == WidgetSpanSize.SMALL) 24.dp else 28.dp)
    val angle: Float = if (jiggle) {
        val t = rememberInfiniteTransition(label = "todayJiggle")
        val a by t.animateFloat(
            initialValue = -0.7f, targetValue = 0.7f,
            animationSpec = infiniteRepeatable(tween(durationMillis = 170, easing = LinearEasing), RepeatMode.Reverse),
            label = "todayJiggleAngle"
        )
        a
    } else 0f
    Box(modifier = Modifier.fillMaxSize().graphicsLayer { rotationZ = angle }) {
        QweaLiquidGlassBackground(shape = shape, highContrast = false, wiggleAngleDeg = 0f)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape)
                .then(
                    if (padded) Modifier.padding(
                        horizontal = if (span == WidgetSpanSize.SMALL) 14.dp else 16.dp,
                        vertical = if (span == WidgetSpanSize.SMALL) 14.dp else 16.dp
                    ) else Modifier
                ),
            content = content
        )
    }
}

@Composable
private fun WidgetTitle(title: String, color: Color, modifier: Modifier = Modifier, trailing: @Composable () -> Unit = {}) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            title.uppercase(Locale.getDefault()),
            color = color, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp,
            modifier = Modifier.weight(1f)
        )
        trailing()
    }
}

/** A plus drawn from two bars, so it is exactly centred (a typed "+" sits off-centre in its circle). */
@Composable
private fun PlusGlyph(color: Color, size: Dp, thickness: Dp = 1.8.dp) {
    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
        Box(Modifier.width(size).height(thickness).clip(CircleShape).background(color))
        Box(Modifier.width(thickness).height(size).clip(CircleShape).background(color))
    }
}

@Composable
private fun SmallButton(label: String, color: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) { Text(label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
}

// ---------------------------------------------------------------------------------------------------------------------
// Up Next
// ---------------------------------------------------------------------------------------------------------------------

@Composable
private fun UpNextContent(span: WidgetSpanSize, nowMillis: Long, editing: Boolean, onOpenCalendar: () -> Unit) {
    val ctx = LocalContext.current
    var granted by remember { mutableStateOf(AgendaRepository.hasPermission(ctx)) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    val events by produceState(emptyList<AgendaEvent>(), granted, nowMillis / 60_000L) {
        value = if (granted) AgendaRepository.upcoming(ctx, nowMillis, 14, 14) else emptyList()
    }
    val twoCol = span == WidgetSpanSize.MEDIUM
    val compact = span == WidgetSpanSize.SMALL || twoCol
    val maxRows = when (span) { WidgetSpanSize.SMALL -> 2; WidgetSpanSize.MEDIUM -> 4; WidgetSpanSize.LARGE -> 7; WidgetSpanSize.XLARGE -> 11 }
    val timeFmt = remember { android.text.format.DateFormat.getTimeFormat(ctx) }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        WidgetTitle(
            "Up Next", TodayRed,
            modifier = Modifier.clickable(enabled = !editing, onClick = onOpenCalendar)
        )
        when {
            !granted -> Column(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("See what's coming up", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                SmallButton("Allow Calendar", TodayRed) { if (!editing) launcher.launch(Manifest.permission.READ_CALENDAR) }
            }
            events.isEmpty() -> Column(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("Nothing coming up", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text("The next 7 days are clear", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
            }
            else -> {
                @Composable
                fun EventRow(ev: AgendaEvent) {
                    val color = if (ev.color != 0) Color(ev.color or (0xFF shl 24)) else TodayRed
                    val happening = ev.begin <= nowMillis && ev.end > nowMillis
                    val day = dayLabel(ev.begin, nowMillis)
                    val sub = buildString {
                        if (compact) {
                            if (happening) append("Now") else {
                                if (day != "Today") append(day).append(" · ")
                                append(if (ev.allDay) "All day" else timeFmt.format(Date(ev.begin)))
                            }
                        } else {
                            if (ev.allDay) append("All day") else append(timeFmt.format(Date(ev.begin))).append(" – ").append(timeFmt.format(Date(ev.end)))
                            if (ev.location.isNotBlank()) append("  ·  ").append(ev.location.lines().first())
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = !editing) {
                                ctx.safeStart(Intent(Intent.ACTION_VIEW, ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, ev.id)))
                            }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Box(Modifier.width(4.dp).height(32.dp).clip(RoundedCornerShape(2.dp)).background(color))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ev.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                sub,
                                color = if (compact && happening) TodayRed else Color.White.copy(alpha = 0.62f),
                                fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (!compact) {
                            Text(
                                if (happening) "Now" else day,
                                color = if (happening) TodayRed else Color.White.copy(alpha = 0.55f),
                                fontSize = 12.sp, fontWeight = if (happening) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }

                if (twoCol) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        events.take(maxRows).chunked(2).forEach { col ->
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) { col.forEach { EventRow(it) } }
                        }
                        if (events.size <= 2) Spacer(modifier = Modifier.weight(1f))
                    }
                } else {
                    events.take(maxRows).forEach { EventRow(it) }
                }
                if (events.size > maxRows) {
                    Text("+${events.size - maxRows} more", color = Color.White.copy(alpha = 0.5f), fontSize = 11.5.sp)
                }
            }
        }
    }
}

private fun dayLabel(begin: Long, now: Long): String {
    val a = Calendar.getInstance().apply { timeInMillis = begin }
    val b = Calendar.getInstance().apply { timeInMillis = now }
    val dayDiff = (startOfDay(a) - startOfDay(b)) / (24L * 60L * 60L * 1000L)
    return when {
        dayDiff <= 0L -> "Today"
        dayDiff == 1L -> "Tomorrow"
        else -> SimpleDateFormat("EEE", Locale.getDefault()).format(Date(begin))
    }
}

private fun startOfDay(c: Calendar): Long {
    val d = c.clone() as Calendar
    d.set(Calendar.HOUR_OF_DAY, 0); d.set(Calendar.MINUTE, 0); d.set(Calendar.SECOND, 0); d.set(Calendar.MILLISECOND, 0)
    return d.timeInMillis
}

// ---------------------------------------------------------------------------------------------------------------------
// To-Do
// ---------------------------------------------------------------------------------------------------------------------

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TodoContent(span: WidgetSpanSize, editing: Boolean) {
    val ctx = LocalContext.current
    androidx.compose.runtime.remember { TodoStore.ensureLoaded(ctx); true }
    val all = TodoStore.items
    val open = all.filter { !it.done }
    val ordered = open + all.filter { it.done }
    val maxRows = when (span) { WidgetSpanSize.SMALL -> 2; WidgetSpanSize.MEDIUM -> 6; WidgetSpanSize.LARGE -> 9; WidgetSpanSize.XLARGE -> 14 }
    var draft by remember { mutableStateOf("") }
    val requester = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()
    val addNow = {
        if (draft.isNotBlank()) {
            TodoStore.add(ctx, draft)
            draft = ""
        }
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        WidgetTitle("To-Do", TodayBlue) {
            Text(
                if (open.isEmpty()) "All done" else "${open.size} left",
                color = Color.White.copy(alpha = 0.55f), fontSize = 12.sp
            )
            if (all.any { it.done } && !editing && span != WidgetSpanSize.SMALL) {
                Spacer(Modifier.width(10.dp))
                Text(
                    "Clear",
                    color = TodayBlue, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable { TodoStore.clearDone(ctx) }
                )
            }
        }
        @Composable
        fun TaskRow(item: TodoItem) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(enabled = !editing) { TodoStore.toggle(ctx, item.id) }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(if (item.done) TodayBlue else Color.Transparent)
                        .border(1.6.dp, if (item.done) TodayBlue else Color.White.copy(alpha = 0.45f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (item.done) Text("✓", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Text(
                    item.text,
                    color = if (item.done) Color.White.copy(alpha = 0.45f) else Color.White,
                    fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    textDecoration = if (item.done) TextDecoration.LineThrough else TextDecoration.None,
                    modifier = Modifier.weight(1f)
                )
                if (item.done && !editing) {
                    Text(
                        "×", color = Color.White.copy(alpha = 0.5f), fontSize = 18.sp,
                        modifier = Modifier.clickable { TodoStore.remove(ctx, item.id) }.padding(horizontal = 4.dp)
                    )
                }
            }
        
        }
        if (span == WidgetSpanSize.MEDIUM) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                ordered.take(maxRows).chunked(3).forEach { col ->
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) { col.forEach { TaskRow(it) } }
                }
                if (ordered.size <= 3) Spacer(modifier = Modifier.weight(1f))
            }
        } else {
            ordered.take(maxRows).forEach { TaskRow(it) }
        }
        if (ordered.size > maxRows) {
            Text("+${ordered.size - maxRows} more", color = Color.White.copy(alpha = 0.5f), fontSize = 11.5.sp)
        }
        Spacer(Modifier.weight(1f))
        Box(Modifier.fillMaxWidth().height(0.8.dp).background(Color.White.copy(alpha = 0.14f)))
        // same layout as a task row: a circle on the left, text starting at the same x
        var focused by remember { mutableStateOf(false) }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(if (draft.isNotBlank()) TodayBlue else Color.Transparent)
                    .border(1.6.dp, if (draft.isNotBlank()) TodayBlue else Color.White.copy(alpha = 0.45f), CircleShape)
                    .clickable(enabled = !editing) { addNow() },
                contentAlignment = Alignment.Center
            ) { PlusGlyph(if (draft.isNotBlank()) Color.White else Color.White.copy(alpha = 0.6f), 10.dp) }
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (draft.isEmpty() && !focused) Text("Add a task", color = Color.White.copy(alpha = 0.5f), fontSize = 14.sp)
                BasicTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    enabled = !editing,
                    singleLine = true,
                    textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                    cursorBrush = SolidColor(Color.White),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { addNow() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewRequester(requester)
                        .onFocusChanged {
                            focused = it.isFocused
                            if (it.isFocused) scope.launch { delay(300); requester.bringIntoView() }
                        }
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------------------------------
// Favorites
// ---------------------------------------------------------------------------------------------------------------------

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FavoritesContent(span: WidgetSpanSize, editing: Boolean) {
    val ctx = LocalContext.current
    var granted by remember { mutableStateOf(FavoritesRepository.hasPermission(ctx)) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    val favorites by produceState(emptyList<FavoriteContact>(), granted) {
        value = if (granted) FavoritesRepository.starred(ctx, 30) else emptyList()
    }
    val perRow = if (span == WidgetSpanSize.SMALL) 2 else 5
    val rows = when (span) { WidgetSpanSize.SMALL -> 2; WidgetSpanSize.MEDIUM -> 1; WidgetSpanSize.LARGE -> 3; WidgetSpanSize.XLARGE -> 6 }
    val avatar = when (span) { WidgetSpanSize.SMALL -> 44.dp; WidgetSpanSize.MEDIUM -> 52.dp; else -> 56.dp }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        WidgetTitle("Favorites", TodayGreen)
        when {
            !granted -> Column(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("Your favorite people, one tap away", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                SmallButton("Allow Contacts", TodayGreen) { if (!editing) launcher.launch(Manifest.permission.READ_CONTACTS) }
            }
            favorites.isEmpty() -> Column(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("No favorites yet", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text("Star a contact and they show up here", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
                if (span != WidgetSpanSize.SMALL) {
                    Spacer(Modifier.height(8.dp))
                    SmallButton("Open Contacts", TodayGreen) {
                        if (!editing) ctx.safeStart(Intent(Intent.ACTION_VIEW, ContactsContract.Contacts.CONTENT_URI))
                    }
                }
            }
            else -> {
                favorites.take(perRow * rows).chunked(perRow).forEach { rowItems ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        rowItems.forEach { f ->
                            Column(
                                modifier = Modifier
                                    .width(58.dp)
                                    .combinedClickable(
                                        enabled = !editing,
                                        onClick = { ctx.safeStart(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(f.number)))) },
                                        onLongClick = { ctx.safeStart(Intent(Intent.ACTION_VIEW, Uri.parse(f.lookupUri))) }
                                    ),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                ContactAvatar(f.name, f.lookupUri, avatar)
                                Text(
                                    f.name.trim().substringBefore(' '),
                                    color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        repeat(perRow - rowItems.size) { Spacer(Modifier.width(58.dp)) }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------------------------------
// Headlines
// ---------------------------------------------------------------------------------------------------------------------

@Composable
private fun HeadlinesContent(span: WidgetSpanSize, editing: Boolean) {
    val ctx = LocalContext.current
    var refresh by remember { mutableIntStateOf(0) }
    var failed by remember { mutableStateOf(false) }
    val stories by produceState(HeadlinesRepository.cached(ctx), refresh) {
        val r = HeadlinesRepository.load(ctx, force = refresh > 0)
        failed = r.isEmpty()
        if (r.isNotEmpty()) value = r
    }
    val maxRows = when (span) { WidgetSpanSize.SMALL -> 1; WidgetSpanSize.MEDIUM -> 2; WidgetSpanSize.LARGE -> 5; WidgetSpanSize.XLARGE -> 8 }
    val now = System.currentTimeMillis()

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        WidgetTitle("Headlines", TodayPink) {
            Text(
                "↻", color = Color.White.copy(alpha = 0.6f), fontSize = 16.sp,
                modifier = Modifier.clickable(enabled = !editing) { refresh++ }.padding(horizontal = 4.dp)
            )
        }
        if (stories.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth().weight(1f).clickable(enabled = !editing) { refresh++ },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(if (failed) "Couldn't load headlines" else "Loading…", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                if (failed) Text("Tap to try again", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
            }
        } else {
            stories.take(maxRows).forEach { h ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(enabled = !editing) { ctx.safeStart(Intent(Intent.ACTION_VIEW, Uri.parse(h.url))) }
                        .padding(vertical = 2.dp)
                ) {
                    Text(
                        listOf(h.source, ageLabel(h.publishedMillis, now)).filter { it.isNotBlank() }.joinToString("  ·  "),
                        color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1
                    )
                    Text(
                        h.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                        lineHeight = 18.sp, maxLines = if (span == WidgetSpanSize.SMALL) 5 else 2, overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private fun ageLabel(published: Long, now: Long): String {
    if (published <= 0L) return ""
    val min = ((now - published) / 60_000L).coerceAtLeast(0)
    return when {
        min < 60 -> "${min.coerceAtLeast(1)}m ago"
        min < 60 * 24 -> "${min / 60}h ago"
        else -> "${min / (60 * 24)}d ago"
    }
}

// ---------------------------------------------------------------------------------------------------------------------
// Photo
// ---------------------------------------------------------------------------------------------------------------------

@Composable
private fun PhotoContent(id: String, editing: Boolean) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var version by remember { mutableIntStateOf(0) }
    val file = remember(id) { File(ctx.filesDir, "today_photo_$id.jpg") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            val ok = withContext(Dispatchers.IO) { savePhoto(ctx, uri, file) }
            if (ok) version++
        }
    }
    val bitmap by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, version, file) {
        value = withContext(Dispatchers.IO) {
            if (file.exists()) BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap() else null
        }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(enabled = !editing) {
                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
    ) {
        val b = bitmap
        if (b != null) {
            Image(bitmap = b, contentDescription = "Photo", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.linearGradient(listOf(Color(0xFF3A2A5C), Color(0xFF1B3A5E)))),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Tap to choose a photo", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text("Your own picture, right on Today", color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp)
                }
            }
        }
    }
}

private fun savePhoto(ctx: Context, uri: Uri, dest: File): Boolean = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 1800) sample *= 2
    val bmp = ctx.contentResolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
    } ?: return@runCatching false
    dest.outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 88, it) }
    true
}.getOrDefault(false)

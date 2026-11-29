package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter
import com.example.R
import com.example.model.InstalledApp
import com.example.model.NewsStoryItem
import com.example.model.WidgetSpanSize
import com.example.model.WidgetType
import com.example.ui.theme.IslandAmber
import com.example.ui.theme.IslandBlue
import com.example.ui.theme.IslandCoral
import com.example.ui.theme.IslandCyan
import com.example.ui.theme.IslandGreen
import com.example.ui.theme.IslandViolet
import com.example.viewmodel.LauncherUiState
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun TodayFeaturedPhotoCard(
    customPhotoPath: String?,
    onPickPhoto: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(28.dp)
    Box(
        modifier = modifier
            .testTag("today_featured_photo")
            .fillMaxWidth()
            .height(204.dp)
            .clip(shape)
            .border(0.8.dp, Color.White.copy(alpha = 0.22f), shape)
            .clickable(onClick = onPickPhoto)
    ) {
        if (customPhotoPath != null && File(customPhotoPath).exists()) {
            Image(
                painter = rememberAsyncImagePainter(model = File(customPhotoPath)),
                contentDescription = "Featured Photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Image(
                painter = painterResource(id = R.drawable.img_wallpaper_titanium),
                contentDescription = "Featured Memory",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF5A2512).copy(alpha = 0.52f),
                            Color(0xFF1F1629).copy(alpha = 0.35f),
                            Color(0xFF0E1324).copy(alpha = 0.62f)
                        )
                    )
                )
                val bokehSpots = listOf(
                    Triple(0.12f, 0.48f, 10.dp.toPx()),
                    Triple(0.18f, 0.51f, 7.dp.toPx()),
                    Triple(0.24f, 0.49f, 9.dp.toPx()),
                    Triple(0.08f, 0.52f, 6.dp.toPx()),
                    Triple(0.78f, 0.32f, 18.dp.toPx()),
                    Triple(0.86f, 0.26f, 12.dp.toPx())
                )
                bokehSpots.forEach { (fx, fy, rad) ->
                    drawCircle(
                        color = Color(0xFFFFC87A).copy(alpha = 0.32f),
                        radius = rad * 1.8f,
                        center = Offset(size.width * fx, size.height * fy)
                    )
                    drawCircle(
                        color = Color(0xFFFFF0C8).copy(alpha = 0.72f),
                        radius = rad * 0.55f,
                        center = Offset(size.width * fx, size.height * fy)
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.42f)
                        )
                    )
                )
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.36f))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PhotoLibrary,
                    contentDescription = "Change Photo",
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "Featured Photo",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                    color = Color.White.copy(alpha = 0.88f)
                )
            }

            Column(modifier = Modifier.align(Alignment.BottomStart)) {
                Text(
                    text = "FOR YOU",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    ),
                    color = Color.White.copy(alpha = 0.72f)
                )
                Text(
                    text = "Featured Memories",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
            }
        }
    }
}

@Composable
fun TodayCalendarAndWeatherRow(
    timeMillis: Long,
    onCalendarClick: () -> Unit,
    onWeatherClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val date = remember(timeMillis / 60000L) { Date(timeMillis) }
    val dayOfWeek = remember(date) {
        SimpleDateFormat("EEEE", Locale.getDefault()).format(date).uppercase()
    }
    val dayNumber = remember(date) {
        SimpleDateFormat("d", Locale.getDefault()).format(date)
    }

    val cityLabel = remember {
        val tzId = TimeZone.getDefault().id
        val rawCity = tzId.substringAfterLast('/', "Chicago").replace('_', ' ')
        if (rawCity.equals("GMT", ignoreCase = true) || rawCity.equals("UTC", ignoreCase = true)) {
            "Chicago"
        } else {
            rawCity
        }
    }

    val cal = remember(timeMillis / 60000L) {
        Calendar.getInstance().apply { timeInMillis = timeMillis }
    }
    val hour = cal.get(Calendar.HOUR_OF_DAY)
    val isNight = hour < 6 || hour >= 19

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(166.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF1F2028).copy(alpha = 0.90f),
                            Color(0xFF15161D).copy(alpha = 0.94f)
                        )
                    )
                )
                .border(0.8.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(26.dp))
                .clickable(onClick = onCalendarClick)
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = dayOfWeek,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp
                        ),
                        color = Color(0xFFFF453A)
                    )
                    Text(
                        text = dayNumber,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 44.sp,
                            fontWeight = FontWeight.Normal
                        ),
                        color = Color.White
                    )
                }

                Text(
                    text = "No Events Today",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = Color.White.copy(alpha = 0.52f),
                    modifier = Modifier.padding(bottom = 6.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .height(166.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(
                    Brush.verticalGradient(
                        colors = if (isNight) {
                            listOf(
                                Color(0xFF1B243B).copy(alpha = 0.92f),
                                Color(0xFF111829).copy(alpha = 0.95f)
                            )
                        } else {
                            listOf(
                                Color(0xFF234B82).copy(alpha = 0.90f),
                                Color(0xFF172F57).copy(alpha = 0.94f)
                            )
                        }
                    )
                )
                .border(0.8.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(26.dp))
                .clickable(onClick = onWeatherClick)
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = cityLabel,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = Color.White
                    )
                    Text(
                        text = if (isNight) "38°" else "64°",
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 46.sp,
                            fontWeight = FontWeight.Light
                        ),
                        color = Color.White
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Icon(
                        imageVector = if (isNight) Icons.Rounded.NightsStay else Icons.Rounded.WbSunny,
                        contentDescription = "Weather condition",
                        tint = if (isNight) Color.White else IslandAmber,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (isNight) "Clear" else "Mostly Sunny",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = Color.White.copy(alpha = 0.92f)
                    )
                    Text(
                        text = if (isNight) "H:46° L:33°" else "H:68° L:51°",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = Color.White.copy(alpha = 0.82f)
                    )
                }
            }
        }
    }
}

@Composable
fun TodayTrendingNewsCard(
    stories: List<NewsStoryItem>,
    onOpenStory: (NewsStoryItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val trendingStories = remember(stories) { stories.filter { it.section == "Trending" } }
    val topStories = remember(stories) { stories.filter { it.section == "Top Stories" } }

    Column(
        modifier = modifier
            .testTag("today_news_card")
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF1E1F27).copy(alpha = 0.94f),
                        Color(0xFF14151B).copy(alpha = 0.96f)
                    )
                )
            )
            .border(0.8.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(28.dp))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Trending",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = Color(0xFFF58A1F)
            )
            Canvas(modifier = Modifier.size(18.dp)) {
                val stroke = 3.2.dp.toPx()
                drawLine(
                    color = Color(0xFFFF2D55),
                    start = Offset(size.width * 0.15f, size.height * 0.85f),
                    end = Offset(size.width * 0.15f, size.height * 0.15f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color(0xFFFF375F),
                    start = Offset(size.width * 0.15f, size.height * 0.15f),
                    end = Offset(size.width * 0.85f, size.height * 0.85f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color(0xFFFF2D55),
                    start = Offset(size.width * 0.85f, size.height * 0.85f),
                    end = Offset(size.width * 0.85f, size.height * 0.15f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
            }
        }

        trendingStories.forEachIndexed { idx, story ->
            NewsHeadlineRow(
                story = story,
                thumbnailIndex = idx,
                onClick = { onOpenStory(story) }
            )
        }

        HorizontalDivider(
            color = Color.White.copy(alpha = 0.10f),
            thickness = 0.8.dp,
            modifier = Modifier.padding(vertical = 2.dp)
        )

        Text(
            text = "Top Stories",
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold
            ),
            color = Color(0xFFFF375F)
        )

        topStories.forEachIndexed { idx, story ->
            NewsHeadlineRow(
                story = story,
                thumbnailIndex = idx + 2,
                onClick = { onOpenStory(story) }
            )
        }
    }
}

@Composable
private fun NewsHeadlineRow(
    story: NewsStoryItem,
    thumbnailIndex: Int,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.Top
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = story.source,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontStyle = if (story.source == "ESPN") FontStyle.Italic else FontStyle.Normal,
                    letterSpacing = 0.4.sp
                ),
                color = Color.White.copy(alpha = 0.62f)
            )
            Text(
                text = story.headline,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 18.5.sp
                ),
                color = Color.White,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis
            )
        }

        Box(
            modifier = Modifier
                .size(76.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(story.accentColor.copy(alpha = 0.25f))
                .border(0.6.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                when (thumbnailIndex % 3) {
                    0 -> {
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(Color(0xFF38BDF8), Color(0xFFF59E0B), Color(0xFFEF4444))
                            )
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.28f),
                            radius = size.minDimension * 0.34f,
                            center = Offset(size.width * 0.7f, size.height * 0.35f)
                        )
                        drawRoundRect(
                            color = Color.Black.copy(alpha = 0.48f),
                            topLeft = Offset(size.width * 0.08f, size.height * 0.64f),
                            size = Size(size.width * 0.84f, size.height * 0.26f),
                            cornerRadius = CornerRadius(8f, 8f)
                        )
                    }
                    1 -> {
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(Color(0xFFDC2626), Color(0xFF7F1D1D))
                            )
                        )
                        drawCircle(
                            color = Color.White,
                            radius = size.minDimension * 0.28f,
                            center = Offset(size.width * 0.52f, size.height * 0.44f),
                            style = Stroke(width = 4.dp.toPx())
                        )
                    }
                    else -> {
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color(0xFF0F172A), Color(0xFF1E3A8A))
                            )
                        )
                        for (row in 0..3) {
                            drawRoundRect(
                                color = Color(0xFF38BDF8).copy(alpha = 0.65f),
                                topLeft = Offset(size.width * 0.24f, size.height * (0.20f + row * 0.16f)),
                                size = Size(size.width * 0.64f, size.height * 0.10f),
                                cornerRadius = CornerRadius(4f, 4f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HomeWidgetCard(
    type: WidgetType,
    spanSize: WidgetSpanSize = type.defaultSpan,
    state: LauncherUiState,
    isJiggleMode: Boolean = false,
    fillCellBounds: Boolean = false,
    edgeInsetH: androidx.compose.ui.unit.Dp = 4.dp,
    edgeInsetTop: androidx.compose.ui.unit.Dp = 4.dp,
    edgeInsetBottom: androidx.compose.ui.unit.Dp = 4.dp,
    onLaunchApp: (InstalledApp) -> Unit,
    onOpenWallpaperPicker: () -> Unit,
    onRemoveWidget: (() -> Unit)? = null,
    onCycleSpanSize: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(if (spanSize.rowSpan == 1) 22.dp else 26.dp)
    val jiggleAngleState: androidx.compose.runtime.State<Float>? = if (isJiggleMode) {
        val infiniteTransition = rememberInfiniteTransition(label = "widget_jiggle_${type.name}")
        val angle = infiniteTransition.animateFloat(
            initialValue = -0.9f,
            targetValue = 0.9f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 165, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "widget_jiggle_rot"
        )
        angle
    } else null

    Box(
        modifier = modifier
            .testTag("widget_${type.name}")
            .graphicsLayer { rotationZ = jiggleAngleState?.value ?: 0f }
            .then(
                if (fillCellBounds) {
                    Modifier.fillMaxSize()
                } else {
                    Modifier
                        .fillMaxWidth()
                        .height(152.dp)
                }
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (fillCellBounds) Modifier.padding(
                        start = edgeInsetH, end = edgeInsetH, top = edgeInsetTop, bottom = edgeInsetBottom
                    ) else Modifier
                )
        ) {
            QweaLiquidGlassBackground(
                shape = shape,
                highContrast = false,
                wiggleAngleDeg = 0f
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        horizontal = if (spanSize.rowSpan == 1) 14.dp else 16.dp,
                        vertical = if (spanSize.rowSpan == 1) 8.dp else if (spanSize.rowSpan == 2) 14.dp else 16.dp
                    )
            ) {
                when (type) {
                    WidgetType.CLOCK_CALENDAR -> ClockCalendarWidgetContent(
                        timeMillis = state.currentTimeMillis,
                        use24h = state.preferences.use24HourClock,
                        spanSize = spanSize,
                        onClick = { if (!isJiggleMode) onOpenWallpaperPicker() }
                    )
                    WidgetType.BATTERY_DEVICE -> BatteryStorageWidgetContent(
                        state = state,
                        spanSize = spanSize
                    )
                    WidgetType.SOLAR_ARC -> SolarRhythmWidgetContent(
                        timeMillis = state.currentTimeMillis,
                        spanSize = spanSize
                    )
                    WidgetType.QUICK_APPS -> QuickAppsWidgetContent(
                        apps = state.recentApps.ifEmpty { state.allApps.take(6) },
                        spanSize = spanSize,
                        onLaunchApp = { app -> if (!isJiggleMode) onLaunchApp(app) }
                    )
                    WidgetType.CALENDAR_MONTH -> CalendarMonthWidgetContent(
                        timeMillis = state.currentTimeMillis,
                        spanSize = spanSize
                    )
                    WidgetType.WEATHER -> WeatherWidgetContent(spanSize = spanSize)
                    WidgetType.WORLD_CLOCKS -> WorldClocksWidgetContent(
                        timeMillis = state.currentTimeMillis,
                        spanSize = spanSize,
                        use24h = state.preferences.use24HourClock
                    )
                    WidgetType.STOPWATCH_TIMER -> StopwatchTimerWidgetContent(spanSize = spanSize)
                    WidgetType.QUICK_CONTROLS -> QuickControlsWidgetContent(spanSize = spanSize)
                    WidgetType.NOTES -> NotesWidgetContent(notes = state.preferences.keepNotes, spanSize = spanSize)
                    WidgetType.NOW_PLAYING -> NowPlayingWidgetContent(spanSize = spanSize)
                }
            }
        }

        // Jiggle mode remove button (top-left) + span size cycler badge (top-right: 1x2 / 2x2 / 2x3)
        if (isJiggleMode) {
            if (onRemoveWidget != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = (-2).dp, y = (-2).dp)
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(Color(0xD9767684))
                        .border(0.6.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                        .clickable(onClick = onRemoveWidget),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(10.dp)
                            .height(2.2.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF14141C))
                    )
                }
            }

            if (onCycleSpanSize != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 2.dp, y = (-2).dp)
                        .clip(CircleShape)
                        .background(Color(0xE6252B48))
                        .border(0.8.dp, IslandCyan.copy(alpha = 0.65f), CircleShape)
                        .clickable(onClick = onCycleSpanSize)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = spanSize.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = IslandCyan
                    )
                }
            }
        }
    }
}

@Composable
private fun ClockCalendarWidgetContent(
    timeMillis: Long,
    use24h: Boolean,
    spanSize: WidgetSpanSize,
    onClick: () -> Unit
) {
    var liveSecMillis by remember(timeMillis) { mutableLongStateOf(timeMillis) }
    LaunchedEffect(timeMillis) {
        liveSecMillis = System.currentTimeMillis().coerceAtLeast(timeMillis)
        while (true) {
            delay(1000L)
            liveSecMillis = System.currentTimeMillis()
        }
    }

    val minuteKey = liveSecMillis / 60_000L
    val date = remember(minuteKey) { Date(liveSecMillis) }
    val dayName = remember(minuteKey) { SimpleDateFormat("EEE", Locale.getDefault()).format(date).uppercase() }
    val monthDay = remember(minuteKey) { SimpleDateFormat("MMM d", Locale.getDefault()).format(date) }
    val timeText = remember(minuteKey, use24h) {
        SimpleDateFormat(if (use24h) "HH:mm" else "h:mm", Locale.getDefault()).format(date)
    }

    val cal = remember(minuteKey) {
        Calendar.getInstance().apply { timeInMillis = liveSecMillis }
    }
    val hourAngle = ((cal.get(Calendar.HOUR) % 12) + cal.get(Calendar.MINUTE) / 60f) * 30f - 90f
    val minAngle = cal.get(Calendar.MINUTE) * 6f - 90f
    val secAngle = (((liveSecMillis / 1000L) % 60L).toFloat()) * 6f - 90f

    if (spanSize == WidgetSpanSize.SPAN_1X2) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .clickable(onClick = onClick),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "$dayName • $monthDay",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = IslandCoral
                )
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFeatureSettings = "tnum",
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color.White
                )
            }
            AnalogClockFace(
                hourAngle = hourAngle,
                minAngle = minAngle,
                secAngle = secAngle,
                sizeDp = 46.dp
            )
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clickable(onClick = onClick),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column {
                    Text(
                        text = dayName,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        ),
                        color = IslandCoral
                    )
                    Text(
                        text = monthDay,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White.copy(alpha = 0.94f)
                    )
                }
                AnalogClockFace(
                    hourAngle = hourAngle,
                    minAngle = minAngle,
                    secAngle = secAngle,
                    sizeDp = if (spanSize == WidgetSpanSize.SPAN_2X3) 58.dp else 48.dp
                )
            }

            Column {
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontFeatureSettings = "tnum",
                        fontSize = if (spanSize == WidgetSpanSize.SPAN_2X3) 36.sp else 30.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color.White
                )
                if (spanSize == WidgetSpanSize.SPAN_2X3) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Up Next • Design Review 3:00 PM",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.72f),
                        maxLines = 2
                    )
                }
            }
        }
    }
}

@Composable
private fun AnalogClockFace(
    hourAngle: Float,
    minAngle: Float,
    secAngle: Float,
    sizeDp: androidx.compose.ui.unit.Dp
) {
    Box(
        modifier = Modifier
            .size(sizeDp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.10f))
            .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(5.dp)) {
            val r = size.minDimension / 2f
            val c = center
            for (i in 0 until 12) {
                val rad = (i * 30f - 90f) * PI / 180.0
                val start = Offset(
                    c.x + (r * 0.78f) * cos(rad).toFloat(),
                    c.y + (r * 0.78f) * sin(rad).toFloat()
                )
                val end = Offset(
                    c.x + r * cos(rad).toFloat(),
                    c.y + r * sin(rad).toFloat()
                )
                drawLine(
                    color = Color.White.copy(alpha = if (i % 3 == 0) 0.78f else 0.35f),
                    start = start,
                    end = end,
                    strokeWidth = if (i % 3 == 0) 1.6.dp.toPx() else 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
            val hRad = hourAngle * PI / 180.0
            drawLine(
                color = Color.White,
                start = c,
                end = Offset(c.x + r * 0.48f * cos(hRad).toFloat(), c.y + r * 0.48f * sin(hRad).toFloat()),
                strokeWidth = 2.4.dp.toPx(),
                cap = StrokeCap.Round
            )
            val mRad = minAngle * PI / 180.0
            drawLine(
                color = Color.White.copy(alpha = 0.92f),
                start = c,
                end = Offset(c.x + r * 0.72f * cos(mRad).toFloat(), c.y + r * 0.72f * sin(mRad).toFloat()),
                strokeWidth = 1.8.dp.toPx(),
                cap = StrokeCap.Round
            )
            val sRad = secAngle * PI / 180.0
            drawLine(
                color = IslandAmber,
                start = c,
                end = Offset(c.x + r * 0.78f * cos(sRad).toFloat(), c.y + r * 0.78f * sin(sRad).toFloat()),
                strokeWidth = 1.2.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(color = IslandAmber, radius = 2.2.dp.toPx(), center = c)
        }
    }
}

@Composable
private fun BatteryStorageWidgetContent(
    state: LauncherUiState,
    spanSize: WidgetSpanSize
) {
    val t = state.telemetry
    val ringColor = when {
        t.isCharging -> IslandGreen
        t.batteryPercent <= 20 -> IslandCoral
        else -> IslandCyan
    }
    val storageFraction = (t.storageUsedGb / t.storageTotalGb).coerceIn(0f, 1f)
    val ramFraction = (t.ramUsedGb / t.ramTotalGb).coerceIn(0f, 1f)

    if (spanSize == WidgetSpanSize.SPAN_1X2) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (t.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                    contentDescription = "Battery",
                    tint = ringColor,
                    modifier = Modifier.size(22.dp)
                )
                Column {
                    Text(
                        text = "${t.batteryPercent}%",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Text(
                        text = t.pluggedSource,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.7f)
                    )
                }
            }
            Column(
                modifier = Modifier.width(74.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TelemetryBar(
                    label = "ROM",
                    detail = "${t.storageUsedGb.toInt()}G",
                    fraction = storageFraction,
                    barColor = IslandBlue
                )
                TelemetryBar(
                    label = "RAM",
                    detail = "${"%.1f".format(t.ramUsedGb)}G",
                    fraction = ramFraction,
                    barColor = IslandViolet
                )
            }
        }
    } else {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(54.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 5.5.dp.toPx()
                        drawArc(
                            color = Color.White.copy(alpha = 0.16f),
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(stroke, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = ringColor,
                            startAngle = -90f,
                            sweepAngle = 360f * (t.batteryPercent / 100f),
                            useCenter = false,
                            style = Stroke(stroke, cap = StrokeCap.Round)
                        )
                    }
                    Text(
                        text = "${t.batteryPercent}%",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = t.pluggedSource,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Text(
                        text = "${"%.1f".format(t.batteryTempC)}°C",
                        style = MaterialTheme.typography.labelSmall,
                        color = ringColor
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                TelemetryBar(
                    label = "Storage",
                    detail = "${"%.1f".format(t.storageUsedGb)}/${"%.0f".format(t.storageTotalGb)}G",
                    fraction = storageFraction,
                    barColor = IslandBlue
                )
                TelemetryBar(
                    label = "Memory",
                    detail = "${"%.1f".format(t.ramUsedGb)}/${"%.0f".format(t.ramTotalGb)}G",
                    fraction = ramFraction,
                    barColor = IslandViolet
                )
            }
        }
    }
}

@Composable
private fun TelemetryBar(
    label: String,
    detail: String,
    fraction: Float,
    barColor: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = Color.White.copy(alpha = 0.74f)
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontFeatureSettings = "tnum"),
                color = Color.White.copy(alpha = 0.9f)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.14f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0.04f, 1f))
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(barColor)
            )
        }
    }
}

@Composable
private fun SolarRhythmWidgetContent(
    timeMillis: Long,
    spanSize: WidgetSpanSize
) {
    val cal = remember(timeMillis / 60000L) {
        Calendar.getInstance().apply { timeInMillis = timeMillis }
    }
    val hourFloat = cal.get(Calendar.HOUR_OF_DAY) + cal.get(Calendar.MINUTE) / 60f
    val greeting = when {
        hourFloat < 6f -> "Late Night"
        hourFloat < 12f -> "Morning"
        hourFloat < 17f -> "Afternoon"
        hourFloat < 21f -> "Evening"
        else -> "Starlight"
    }
    val daylightProgress = ((hourFloat - 6f) / 13f).coerceIn(0f, 1f)
    val isDaytime = hourFloat in 6f..19f

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = if (isDaytime) Icons.Rounded.WbSunny else Icons.Rounded.DarkMode,
                    contentDescription = greeting,
                    tint = if (isDaytime) IslandAmber else IslandViolet,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = greeting,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
            }
            Text(
                text = if (isDaytime) "Day" else "Night",
                style = MaterialTheme.typography.labelSmall,
                color = (if (isDaytime) IslandAmber else IslandCyan).copy(alpha = 0.92f)
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (spanSize == WidgetSpanSize.SPAN_1X2) 28.dp else 54.dp)
        ) {
            val horizonY = size.height * 0.80f
            drawLine(
                color = Color.White.copy(alpha = 0.24f),
                start = Offset(0f, horizonY),
                end = Offset(size.width, horizonY),
                strokeWidth = 1.2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
            )

            val steps = 32
            val archHeight = size.height * 0.65f
            for (i in 0 until steps) {
                val t0 = i.toFloat() / steps
                val t1 = (i + 1).toFloat() / steps
                val x0 = t0 * size.width
                val x1 = t1 * size.width
                val y0 = horizonY - sin(t0 * PI).toFloat() * archHeight
                val y1 = horizonY - sin(t1 * PI).toFloat() * archHeight
                val active = t0 <= daylightProgress
                drawLine(
                    color = if (active) IslandAmber else Color.White.copy(alpha = 0.18f),
                    start = Offset(x0, y0),
                    end = Offset(x1, y1),
                    strokeWidth = 2.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            val sunX = daylightProgress * size.width
            val sunY = horizonY - sin(daylightProgress * PI).toFloat() * archHeight
            drawCircle(
                color = if (isDaytime) IslandAmber else IslandViolet,
                radius = 4.5.dp.toPx(),
                center = Offset(sunX, sunY)
            )
        }
    }
}

@Composable
private fun QuickAppsWidgetContent(
    apps: List<InstalledApp>,
    spanSize: WidgetSpanSize,
    onLaunchApp: (InstalledApp) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "Suggestions",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = Color.White.copy(alpha = 0.85f)
        )
        when (spanSize) {
            WidgetSpanSize.SPAN_1X2 -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    apps.take(3).forEach { app ->
                        SquircleAppIcon(
                            fittedIcon = app.fittedIcon,
                            foregroundGlyph = app.foregroundGlyph,
                            drawable = app.icon,
                            packageName = app.packageName,
                            label = app.label,
                            size = 38.dp,
                            cornerRadius = 10.dp,
                            modifier = Modifier.clickable { onLaunchApp(app) }
                        )
                    }
                }
            }
            WidgetSpanSize.SPAN_2X2 -> {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (r in 0..1) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            for (c in 0..1) {
                                val app = apps.getOrNull(r * 2 + c)
                                if (app != null) {
                                    SquircleAppIcon(
                                        fittedIcon = app.fittedIcon,
                                        foregroundGlyph = app.foregroundGlyph,
                                        drawable = app.icon,
                                        packageName = app.packageName,
                                        label = app.label,
                                        size = 44.dp,
                                        cornerRadius = 11.dp,
                                        modifier = Modifier.clickable { onLaunchApp(app) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
            WidgetSpanSize.SPAN_2X3 -> {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    for (r in 0..2) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            for (c in 0..1) {
                                val app = apps.getOrNull(r * 2 + c)
                                if (app != null) {
                                    SquircleAppIcon(
                                        fittedIcon = app.fittedIcon,
                                        foregroundGlyph = app.foregroundGlyph,
                                        drawable = app.icon,
                                        packageName = app.packageName,
                                        label = app.label,
                                        size = 46.dp,
                                        cornerRadius = 12.dp,
                                        modifier = Modifier.clickable { onLaunchApp(app) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

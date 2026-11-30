package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.search.ResultType
import com.example.search.SearchResult

private fun iconFor(r: SearchResult): ImageVector = when (r.type) {
    ResultType.INSTANT -> when (r.badge) {
        "url" -> Icons.Rounded.Link
        "phone" -> Icons.Rounded.Call
        else -> Icons.Rounded.Calculate
    }
    ResultType.APP -> Icons.Rounded.Bolt
    ResultType.SHORTCUT -> Icons.Rounded.Bolt
    ResultType.SETTING -> Icons.Rounded.Settings
    ResultType.CONTACT -> Icons.Rounded.Person
    ResultType.EVENT -> Icons.Rounded.Event
    ResultType.FILE -> Icons.Rounded.Description
    ResultType.SCREENSHOT -> Icons.Rounded.Image
    ResultType.BANG -> Icons.Rounded.Language
    ResultType.WEB -> Icons.Rounded.Search
}

private fun colorFor(r: SearchResult): Color = when (r.type) {
    ResultType.INSTANT -> Color(0xFF34C759)
    ResultType.APP -> Color(0xFF0A84FF)
    ResultType.SHORTCUT -> Color(0xFFFF9F0A)
    ResultType.SETTING -> Color(0xFF8E8E93)
    ResultType.CONTACT -> Color(0xFF5E5CE6)
    ResultType.EVENT -> Color(0xFFFF453A)
    ResultType.FILE -> Color(0xFF38BDF8)
    ResultType.SCREENSHOT -> Color(0xFFBF5AF2)
    ResultType.BANG -> Color(0xFF0A84FF)
    ResultType.WEB -> Color(0xFF64D2FF)
}

private fun subtitleFor(r: SearchResult): String =
    if (r.badge == "related") (if (r.subtitle.isBlank()) "Related" else "Related • ${r.subtitle}") else r.subtitle

/** Calculator answers, conversions, links and phone numbers: shown first, big, tap to copy / open. */
fun LazyListScope.searchInstantSection(results: List<SearchResult>, onOpen: (SearchResult) -> Unit) {
    val instant = results.filter { it.type == ResultType.INSTANT }
    if (instant.isEmpty()) return
    item(key = "engine_instant") {
        SpotlightSectionCard(title = ResultType.INSTANT.label) {
            instant.forEachIndexed { idx, r ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpen(r) }
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = r.title,
                        style = MaterialTheme.typography.headlineSmall.copy(fontSize = 30.sp, fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = r.subtitle,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 13.sp),
                            color = Color.White.copy(alpha = 0.65f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        val hint = when (r.badge) {
                            "url" -> "Open"
                            "phone" -> "Call"
                            else -> "Tap to copy"
                        }
                        Text(
                            text = hint,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                            color = Color.White.copy(alpha = 0.42f)
                        )
                    }
                }
                if (idx < instant.lastIndex) {
                    HorizontalDivider(color = Color.White.copy(alpha = 0.10f), thickness = 0.5.dp, modifier = Modifier.padding(start = 18.dp))
                }
            }
        }
    }
}

/** Everything except apps (those are in the app pod) and the instant answers: one card per kind of result. */
fun LazyListScope.searchEngineSections(results: List<SearchResult>, onOpen: (SearchResult) -> Unit) {
    val grouped = results
        .filter { it.type != ResultType.APP && it.type != ResultType.INSTANT }
        .groupBy { it.type }
    for (type in ResultType.entries.sortedBy { it.order }) {
        val rows = grouped[type] ?: continue
        if (rows.isEmpty()) continue
        item(key = "engine_${type.name}") {
            SpotlightSectionCard(title = type.label) {
                rows.forEachIndexed { idx, r ->
                    SpotlightResultItemRow(
                        icon = iconFor(r),
                        iconBg = colorFor(r),
                        title = r.title,
                        subtitle = subtitleFor(r),
                        trailingIcon = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                        onClick = { onOpen(r) }
                    )
                    if (idx < rows.lastIndex) {
                        HorizontalDivider(color = Color.White.copy(alpha = 0.10f), thickness = 0.5.dp, modifier = Modifier.padding(start = 52.dp))
                    }
                }
            }
        }
    }
}

/** Shown on the empty Spotlight screen until the user lets search read contacts, files and calendar. */
fun LazyListScope.searchAccessPrompt(visible: Boolean, onAllow: () -> Unit) {
    if (!visible) return
    item(key = "engine_access") {
        SpotlightSectionCard(title = "Search more") {
            SpotlightResultItemRow(
                icon = Icons.Rounded.Public,
                iconBg = Color(0xFF0A84FF),
                title = "Search contacts, files & calendar",
                subtitle = "Tap to allow on-device search. Nothing leaves your phone.",
                trailingIcon = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                onClick = onAllow
            )
        }
    }
}

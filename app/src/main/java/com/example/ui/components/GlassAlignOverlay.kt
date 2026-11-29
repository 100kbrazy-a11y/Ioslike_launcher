package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex

/**
 * Full-screen helper for lining the glass' copy of the system wallpaper up with the real one. The Home screen stays visible; the
 * copy is drawn half transparent over the real wallpaper, so when the two coincide the ghosting disappears. Drag to move, pinch
 * to resize.
 */
@Composable
fun GlassAlignOverlay(onDone: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(6f)
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    GlassAlign.dx += pan.x / size.width.coerceAtLeast(1)
                    GlassAlign.dy += pan.y / size.height.coerceAtLeast(1)
                    GlassAlign.scale = (GlassAlign.scale * zoom).coerceIn(0.8f, 1.6f)
                }
            }
    ) {
        Text(
            text = "Drag the image until it lines up with your real wallpaper. Pinch to resize.",
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 12.dp, start = 24.dp, end = 24.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color.Black.copy(alpha = 0.55f))
                .padding(horizontal = 16.dp, vertical = 10.dp)
        )
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 28.dp)
                .fillMaxWidth()
                .padding(horizontal = 32.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AlignButton(text = "Reset", modifier = Modifier.weight(1f)) { GlassAlign.reset() }
            AlignButton(text = "Done", modifier = Modifier.weight(1f), strong = true, onClick = onDone)
        }
    }
}

@Composable
private fun AlignButton(
    text: String,
    modifier: Modifier = Modifier,
    strong: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(if (strong) Color(0xFF0A84FF) else Color.Black.copy(alpha = 0.55f))
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text = text, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    }
}

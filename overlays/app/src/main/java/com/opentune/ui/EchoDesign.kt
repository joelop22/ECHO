package com.opentune.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opentune.ui.components.Artwork
import com.opentune.ui.components.glass
import com.opentune.ui.theme.AppIcons
import com.opentune.ui.theme.Icon
import com.opentune.ui.theme.Text

/** Insets are shared with the caller, not added twice on pages that already reserve them. */
@Composable
internal fun echoPadding(p: PaddingValues, insets: WindowInsets = WindowInsets.safeDrawing): PaddingValues {
    val safe = insets.asPaddingValues()
    val direction = androidx.compose.ui.platform.LocalLayoutDirection.current
    return echoSafePadding(p, safe, direction)
}

internal fun echoSafePadding(p: PaddingValues, safe: PaddingValues,
    direction: androidx.compose.ui.unit.LayoutDirection) = PaddingValues(
    start = maxOf(p.calculateStartPadding(direction), safe.calculateStartPadding(direction)) + 22.dp,
    end = maxOf(p.calculateEndPadding(direction), safe.calculateEndPadding(direction)) + 22.dp,
    top = maxOf(p.calculateTopPadding(), safe.calculateTopPadding()) + 14.dp,
    bottom = maxOf(p.calculateBottomPadding(), safe.calculateBottomPadding()) + 24.dp,
)

@Composable
internal fun EchoIcon(icon: Int, label: String?, modifier: Modifier = Modifier, tint: Color = Color.White) {
    Icon(ImageVector.vectorResource(icon), label, modifier.size(22.dp), tint = tint)
}

@Composable
internal fun EchoIconButton(icon: Int, label: String, onClick: () -> Unit, modifier: Modifier = Modifier, glass: Boolean = false) {
    val shape = CircleShape
    Box(modifier.size(44.dp).then(if (glass) Modifier.glass(shape) else Modifier.clip(shape))
        .clickable(onClickLabel = label, onClick = onClick), contentAlignment = Alignment.Center) {
        EchoIcon(icon, label)
    }
}

@Composable
internal fun EchoHeading(title: String, onBack: (() -> Unit)? = null, onProfile: (() -> Unit)? = null, action: (@Composable () -> Unit)? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (onBack != null) EchoIconButton(AppIcons.ArrowBack, "Back", onBack)
        if (title.isNotBlank()) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(title, Modifier.weight(1f), color = Color.White, fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.Medium)
            if (onProfile != null) EchoIconButton(AppIcons.PersonOutline, "Profile", onProfile, glass = true)
            action?.invoke()
        }
    }
}

@Composable
internal fun EchoPill(title: String, icon: Int? = null, primary: Boolean = false, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    val shape = CircleShape
    Row(modifier.heightIn(min = 48.dp)
        .then(if (primary) Modifier.clip(shape).background(Brush.linearGradient(listOf(Color(0xFFF0F5F5), Color(0xFFADBCBE)))) else Modifier.glass(shape))
        .clickable(enabled = enabled, onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        val ink = if (primary) Color.Black else Color.White
        if (icon != null) { EchoIcon(icon, null, tint = ink); Spacer(Modifier.width(9.dp)) }
        Text(title, color = ink.copy(alpha = if (enabled) 1f else .4f), fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun EchoMenu(title: String, icon: Int, subtitle: String? = null, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 60.dp).glass(CircleShape).clickable(onClick = onClick)
        .padding(horizontal = 20.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        EchoIcon(icon, null); Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp)
            if (!subtitle.isNullOrBlank()) Text(subtitle, fontSize = 12.sp, color = Color.White.copy(alpha = .6f))
        }
        EchoIcon(AppIcons.ChevronRight, null)
    }
}

@Composable
internal fun EchoCard(title: String, subtitle: String, artwork: String?, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Box(modifier.aspectRatio(.92f).clip(shape).background(Color(0xFF131719)).clickable(onClick = onClick)) {
        Artwork(artwork, Modifier.fillMaxSize(), shape)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = .85f)))))
        Column(Modifier.align(Alignment.BottomStart).padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (subtitle.isNotBlank()) Text(subtitle, fontSize = 12.sp, color = Color.White.copy(alpha = .7f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
internal fun EchoChips(labels: List<String>, selected: String, onSelect: (String) -> Unit) {
    androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        items(labels.size) { index ->
            val label = labels[index]
            EchoPill(label, primary = label == selected, onClick = { onSelect(label) })
        }
    }
}

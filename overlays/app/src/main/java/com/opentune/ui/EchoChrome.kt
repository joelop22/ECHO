package com.opentune.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.opentune.data.settings.DockLens
import com.opentune.data.settings.DockMotion
import com.opentune.ui.components.glass
import com.opentune.ui.theme.AppIcons
import com.opentune.ui.theme.Icon
import com.opentune.ui.theme.Text

/** Stable, accessible capsule with a separate mini player and 48 dp touch targets. */
@Composable
fun EchoBottomChrome(
    inline: Boolean, tabs: List<ChromeTab>, selected: Int?, onSelect: (Int) -> Unit,
    onExpand: () -> Unit, searchSelected: Boolean, onSearch: () -> Unit,
    onSearchLongPress: () -> Unit = {}, mini: (@Composable (Boolean, Modifier) -> Unit)?,
    modifier: Modifier = Modifier, motion: DockMotion = DockMotion.MINIMIZE,
    dockAway: Boolean = false, lens: DockLens = DockLens.STRETCH, reduceMotion: Boolean = false,
) {
    Column(modifier.fillMaxWidth().padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // MiniRow fills its constraints. Without a height it takes the whole
        // window, covering the page and measuring the navigation below it away.
        mini?.invoke(false, Modifier.widthIn(max = 520.dp).fillMaxWidth().height(CHROME_MINI_HEIGHT))
        Row(Modifier.widthIn(max = 440.dp).fillMaxWidth().height(60.dp)
            .glass(CircleShape).padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
            val labels = listOf("Home", "Search", "Library", "Together")
            val icons = listOf(AppIcons.HomeOutline, AppIcons.Search, AppIcons.LibraryMusicOutline, AppIcons.Groups)
            val active = if (searchSelected) 1 else when (selected) { 1 -> 2; 2 -> 3; else -> 0 }
            labels.forEachIndexed { index, title ->
                Row(Modifier.weight(if (index == active) 1.7f else 1f).fillMaxHeight().clip(CircleShape)
                    .then(if (index == active) Modifier.glass(CircleShape, Color.White.copy(alpha = .14f)) else Modifier)
                    .semantics { this.selected = index == active }
                    .clickable(role = Role.Tab, onClickLabel = title) {
                        when (index) { 0 -> onSelect(0); 1 -> onSearch(); 2 -> onSelect(1); else -> onSelect(2) }
                    }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                    Icon(ImageVector.vectorResource(icons[index]), title, Modifier.size(22.dp), tint = Color.White)
                    if (index == active) {
                        Spacer(Modifier.width(6.dp))
                        Text(title, color = Color.White, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                }
            }
        }
    }
}

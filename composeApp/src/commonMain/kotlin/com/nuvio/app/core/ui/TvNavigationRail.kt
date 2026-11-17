package com.nuvio.app.core.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.focusGroup
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource

/** Width the content keeps clear for the collapsed rail. */
internal val TvNavigationRailWidth = 88.dp

/**
 * TV replacement for the floating bottom bar: a left rail the remote reaches with Left. It shows icons only and
 * expands with labels while it holds focus. [selectedRequester] focuses the selected tab (used by Back).
 */
@Composable
internal fun TvNavigationRail(
    items: List<FloatingNavigationItem>,
    selectedRequester: FocusRequester,
    contentRequester: FocusRequester,
    modifier: Modifier = Modifier,
) {
    var railFocused by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxHeight()
            .onPreviewKeyEvent {
                if (it.type == KeyEventType.KeyDown && it.key == Key.DirectionRight) {
                    runCatching { contentRequester.requestFocus() }.isSuccess
                } else {
                    false
                }
            }
            // Entering the rail always lands on the selected tab.
            .focusProperties { onEnter = { runCatching { selectedRequester.requestFocus() } } }
            .focusGroup()
            .onFocusChanged { railFocused = it.hasFocus }
            .background(
                // Expanded, the labels sit over the posters, so keep it near-solid until the edge.
                if (railFocused) {
                    Brush.horizontalGradient(0f to Color.Black.copy(alpha = 0.95f), 0.8f to Color.Black.copy(alpha = 0.9f), 1f to Color.Transparent)
                } else {
                    Brush.horizontalGradient(listOf(Color.Black.copy(alpha = 0.7f), Color.Transparent))
                },
            )
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
    ) {
        items.forEach { item ->
            var focused by remember { mutableStateOf(false) }
            Row(
                modifier = Modifier
                    .then(if (item.selected) Modifier.focusRequester(selectedRequester) else Modifier)
                    .onFocusChanged { focused = it.isFocused }
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        when {
                            focused -> Color.White
                            item.selected -> Color.White.copy(alpha = 0.16f)
                            else -> Color.Transparent
                        },
                    )
                    .clickable(onClick = item.onClick)
                    .height(56.dp)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val tint = if (focused) Color.Black else if (item.selected) Color.White else colors.onSurface.copy(alpha = 0.7f)
                Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                    when {
                        item.icon != null -> Icon(item.icon, item.label, Modifier.size(24.dp), tint = tint)
                        item.drawable != null -> Icon(painterResource(item.drawable), item.label, Modifier.size(24.dp), tint = tint)
                        // The profile avatar: shown for looks only, the row itself is the focus stop.
                        item.content != null -> Box(Modifier.size(32.dp).focusProperties { canFocus = false }) {
                            item.content.invoke(item.onClick, tint)
                        }
                    }
                }
                AnimatedVisibility(
                    visible = railFocused,
                    enter = fadeIn() + expandHorizontally(),
                    exit = fadeOut() + shrinkHorizontally(),
                ) {
                    Row {
                        Spacer(Modifier.width(16.dp))
                        Text(
                            text = item.label,
                            color = tint,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = if (item.selected) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

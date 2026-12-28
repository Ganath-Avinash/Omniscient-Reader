package com.omniscientreader.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import com.omniscientreader.ui.theme.LocalMotionPolicy
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omniscientreader.ui.theme.Ink

@Composable
fun BackButton(onClick: () -> Unit) {
    Row(
        Modifier.defaultMinSize(minHeight = 48.dp).pressable(Role.Button, onClick).padding(end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(IconKind.ChevronLeft, size = 22.dp, tint = Ink.AccentText)
        Spacer(Modifier.width(4.dp))
        Text("Back", color = Ink.AccentText, fontWeight = FontWeight.Bold, fontSize = 18.sp)
    }
}

/** Small rounded stat chip, like the streak and freeze counters on Home. */
@Composable
fun StatPill(color: Color, description: String, content: @Composable RowScope.() -> Unit) {
    PanelCard(
        Modifier.semantics { contentDescription = description },
        fill = color, shadowOffset = 3.dp, border = 1.5.dp,
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, content = content)
    }
}

/** A selectable option (goal, theme, text size). The chosen one is filled with the accent and loses its shadow. */
@Composable
fun ChoiceChip(
    label: String,
    selected: Boolean,
    description: String,
    modifier: Modifier = Modifier,
    fontSize: androidx.compose.ui.unit.TextUnit = 18.sp,
    onClick: () -> Unit,
) {
    PanelCard(
        modifier.defaultMinSize(minHeight = 48.dp).semantics { contentDescription = description; role = Role.RadioButton }
            .pressable(Role.RadioButton, onClick),
        fill = if (selected) Ink.Accent else Ink.Panel, shadowOffset = if (selected) 0.dp else 3.dp, border = 1.5.dp,
    ) {
        Box(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
            Text(label, fontSize = fontSize, fontWeight = FontWeight.Black, color = if (selected) Color(0xFF1A1A1A) else Ink.Black)
        }
    }
}

/** On/off switch in the app's colours (accent track when on, dark thumb, outlined). */
@Composable
fun AccentSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    androidx.compose.material3.Switch(
        checked, onCheckedChange, modifier,
        colors = androidx.compose.material3.SwitchDefaults.colors(
            checkedThumbColor = Color(0xFF1A1A1A), checkedTrackColor = Ink.Accent, checkedBorderColor = Ink.Black,
            uncheckedThumbColor = Ink.Black, uncheckedTrackColor = Ink.Panel, uncheckedBorderColor = Ink.Black,
        ),
    )
}

/**
 * Clickable with a small "press in" squash (springs back on release). Skipped entirely when reduced motion is on.
 * Use instead of plain clickable on buttons and chips.
 */
fun Modifier.pressable(role: Role = Role.Button, onClick: () -> Unit): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val down by source.collectIsPressedAsState()
    val reduced = LocalMotionPolicy.current.reduced
    val scale by animateFloatAsState(
        if (down && !reduced) 0.95f else 1f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium), label = "press",
    )
    this.graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(interactionSource = source, indication = androidx.compose.foundation.LocalIndication.current, role = role, onClick = onClick)
}

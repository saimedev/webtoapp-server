package com.saime.devs.webtoapp.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.vector.path
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.saime.devs.webtoapp.R
import com.saime.devs.webtoapp.data.NavItemDto
import com.saime.devs.webtoapp.data.Options
import com.saime.devs.webtoapp.ui.theme.AccentPressed
import com.saime.devs.webtoapp.ui.theme.AccentSoft
import com.saime.devs.webtoapp.ui.theme.Danger
import com.saime.devs.webtoapp.ui.theme.DangerSoft
import com.saime.devs.webtoapp.ui.theme.Gray
import com.saime.devs.webtoapp.ui.theme.Ink
import com.saime.devs.webtoapp.ui.theme.Line
import com.saime.devs.webtoapp.ui.theme.Off
import com.saime.devs.webtoapp.ui.theme.Outline
import com.saime.devs.webtoapp.ui.theme.Soft
import com.saime.devs.webtoapp.ui.theme.Success
import com.saime.devs.webtoapp.ui.theme.SuccessSoft
import com.saime.devs.webtoapp.ui.theme.Surface1
import com.saime.devs.webtoapp.ui.theme.TextDim
import com.saime.devs.webtoapp.ui.theme.W2A
import com.saime.devs.webtoapp.ui.theme.Warn
import com.saime.devs.webtoapp.ui.theme.WarnSoft
import com.saime.devs.webtoapp.util.Validation
import com.saime.devs.webtoapp.util.hexToColor
import com.saime.devs.webtoapp.util.hexToHsv
import com.saime.devs.webtoapp.util.hsvToHex

// ------------------------------------------------------------------ design-system primitives (Web2App v3)

/** True inside a gray card, so fields switch to a white fill. */
val LocalOnCard = compositionLocalOf { false }

/** Main call to action: 56dp, radius 16, accent fill, 16sp ExtraBold. */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
    enabled: Boolean = true,
    loading: Boolean = false,
    icon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    height: Dp = 56.dp,
    container: Color = MaterialTheme.colorScheme.primary,
    content: Color = MaterialTheme.colorScheme.onPrimary,
) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    Button(
        onClick = onClick, enabled = enabled && !loading, interactionSource = src,
        modifier = modifier.height(height).scale(if (pressed) 0.97f else 1f),
        shape = RoundedCornerShape(16.dp), contentPadding = PaddingValues(horizontal = 20.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (pressed && container == MaterialTheme.colorScheme.primary) AccentPressed else container,
            contentColor = content,
            disabledContainerColor = if (loading) container.copy(alpha = 0.85f) else Soft,
            disabledContentColor = if (loading) content else TextDim,
        ),
    ) {
        if (loading) androidx.compose.material3.CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.5.dp, color = content)
        else {
            if (icon != null) { Icon(icon, null, Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)) }
            Text(text, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (trailingIcon != null) { Spacer(Modifier.width(8.dp)); Icon(trailingIcon, null, Modifier.size(20.dp)) }
        }
    }
}

/** Secondary action: gray fill, ink text, 16sp Bold. */
@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
    enabled: Boolean = true,
    icon: ImageVector? = null,
    height: Dp = 56.dp,
) {
    Button(
        onClick = onClick, enabled = enabled, modifier = modifier.height(height),
        shape = RoundedCornerShape(16.dp), contentPadding = PaddingValues(horizontal = 16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Gray, contentColor = Ink, disabledContainerColor = Gray, disabledContentColor = TextDim),
        elevation = null,
    ) {
        if (icon != null) { Icon(icon, null, Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)) }
        Text(text, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Pill button (Done / Continue): 40dp, radius 20, 14sp ExtraBold. */
@Composable
fun PillButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, loading: Boolean = false) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    Button(
        onClick = onClick, enabled = enabled && !loading, interactionSource = src,
        modifier = modifier.height(40.dp).widthIn(min = 80.dp).scale(if (pressed) 0.96f else 1f),
        shape = RoundedCornerShape(20.dp), contentPadding = PaddingValues(horizontal = 20.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (pressed) AccentPressed else MaterialTheme.colorScheme.primary,
            contentColor = Color.White,
            disabledContainerColor = if (loading) Color(0xFF9670FF) else Color(0xFFE3DDF5),
            disabledContentColor = if (loading) Color.White else TextDim,
        ),
    ) {
        if (loading) androidx.compose.material3.CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
        else Text(text, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
    }
}

/** 40dp round gray back button. */
@Composable
fun BackCircle(onClick: () -> Unit, icon: ImageVector = Icons.AutoMirrored.Outlined.ArrowBack, contentDescription: String? = null) {
    Box(
        Modifier.size(40.dp).clip(CircleShape).background(Gray).clickable(onClick = onClick, role = Role.Button),
        Alignment.Center,
    ) { Icon(icon, contentDescription ?: stringResource(R.string.back), Modifier.size(22.dp), tint = Ink) }
}

/** 40dp round gray icon button used in headers. */
@Composable
fun CircleIconButton(icon: ImageVector, contentDescription: String?, onClick: () -> Unit, enabled: Boolean = true) {
    Box(
        Modifier.size(40.dp).clip(CircleShape).background(Gray).clickable(enabled = enabled, onClick = onClick, role = Role.Button),
        Alignment.Center,
    ) { Icon(icon, contentDescription, Modifier.size(22.dp), tint = if (enabled) Ink else TextDim) }
}

/** Screen header: optional round back button, 18sp ExtraBold title, actions. */
@Composable
fun ScreenHeader(title: String, onBack: (() -> Unit)?, subtitle: String? = null, actions: @Composable RowScope.() -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().height(64.dp).padding(start = 16.dp, end = 16.dp, top = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (onBack != null) BackCircle(onBack)
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.ExtraBold, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) Text(subtitle, fontSize = 12.sp, lineHeight = 16.sp, color = TextDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        actions()
    }
}

/** Big page title (22sp ExtraBold) used by the tab screens. */
@Composable
fun PageTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier, fontSize = 22.sp, lineHeight = 32.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
}

/** Small uppercase-ish section label (13sp Bold, text2). */
@Composable
fun GroupLabel(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier.padding(horizontal = 4.dp), fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, color = TextDim)
}

/** Rounded coloured square with a white icon (settings rows, quick create). */
@Composable
fun IconTile(icon: ImageVector, bg: Color, size: Dp = 36.dp, radius: Dp = 10.dp, tint: Color = Color.White, iconSize: Dp = size * 0.55f) {
    Box(Modifier.size(size).clip(RoundedCornerShape(radius)).background(bg), Alignment.Center) {
        Icon(icon, null, Modifier.size(iconSize), tint = tint)
    }
}

/** Prototype switch: 48×24 track, 16dp knob, accent when on, --off when off. */
@Composable
fun W2ASwitch(checked: Boolean, onChange: ((Boolean) -> Unit)?, enabled: Boolean = true) {
    val track by animateColorAsState(if (checked) MaterialTheme.colorScheme.primary else Off, label = "track")
    val x by animateDpAsState(if (checked) 24.dp else 0.dp, spring(dampingRatio = 0.55f, stiffness = 600f), label = "knob")
    Box(
        Modifier.size(64.dp, 48.dp).then(
            if (onChange != null) Modifier.toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onChange) else Modifier,
        ),
        Alignment.Center,
    ) {
        Box(Modifier.size(48.dp, 24.dp).clip(RoundedCornerShape(16.dp)).background(if (enabled) track else track.copy(alpha = 0.45f)).padding(horizontal = 4.dp), Alignment.CenterStart) {
            Box(Modifier.offset(x = x).size(16.dp).clip(CircleShape).background(Color.White))
        }
    }
}

/** Pill filter chip: 40dp, accent when selected, gray otherwise. */
@Composable
fun PillChip(text: String, selected: Boolean, onClick: () -> Unit, leading: ImageVector? = null) {
    Row(
        Modifier.height(40.dp).clip(RoundedCornerShape(20.dp))
            .background(if (selected) MaterialTheme.colorScheme.primary else if (LocalOnCard.current) MaterialTheme.colorScheme.background else Gray)
            .clickable(onClick = onClick, role = Role.Tab).padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) { Icon(leading, null, Modifier.size(16.dp), tint = if (selected) Color.White else Ink); Spacer(Modifier.width(6.dp)) }
        Text(text, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = if (selected) Color.White else Ink, maxLines = 1)
    }
}

/** Gray grouped card (radius 20/24) used for lists of rows. */
@Composable
fun GrayCard(modifier: Modifier = Modifier, radius: Dp = 20.dp, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(radius)).background(Gray), content = content)
}

@Composable
fun RowDivider(start: Dp = 64.dp) {
    Box(Modifier.fillMaxWidth().padding(start = start).height(1.dp).background(com.saime.devs.webtoapp.ui.theme.Divider))
}

/** Prototype bottom sheet with an icon tile, title, body and two stacked or side-by-side buttons. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun W2ASheet(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss, sheetState = state, containerColor = W2A.c.bg,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { Box(Modifier.padding(top = 12.dp, bottom = 8.dp).size(36.dp, 4.dp).clip(RoundedCornerShape(2.dp)).background(Off)) },
    ) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 24.dp, end = 24.dp, bottom = 24.dp, top = 8.dp), verticalArrangement = Arrangement.spacedBy(16.dp), content = content)
    }
}

/** Confirm sheet (Delete / Exit) in the prototype's "Delete My Shop?" style. */
@Composable
fun ConfirmSheet(
    title: String, body: String, confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit,
    icon: ImageVector? = null, destructive: Boolean = true,
) {
    W2ASheet(onDismiss) {
        if (icon != null) IconTile(icon, if (destructive) DangerSoft else AccentSoft, size = 56.dp, radius = 16.dp,
            tint = if (destructive) Danger else MaterialTheme.colorScheme.primary, iconSize = 28.dp)
        Text(title, fontSize = 22.sp, lineHeight = 32.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
        Text(body, fontSize = 14.sp, lineHeight = 24.sp, color = TextDim)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SecondaryButton(stringResource(R.string.cancel), onDismiss, Modifier.weight(1f))
            PrimaryButton(confirm, onConfirm, Modifier.weight(1f), container = if (destructive) Danger else MaterialTheme.colorScheme.primary)
        }
    }
}

// ------------------------------------------------------------------ existing shared pieces, restyled

@Composable
fun AppIcon(name: String, color: String, url: String?, size: Dp = 52.dp, model: Any? = url) {
    val shape = RoundedCornerShape(size * 0.32f)
    val fallback: @Composable () -> Unit = {
        Box(Modifier.size(size).clip(shape).background(hexToColor(color)), contentAlignment = Alignment.Center) {
            Text(name.trim().take(1).uppercase().ifEmpty { "W" }, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = (size.value * 0.41f).sp)
        }
    }
    if (model == null) { fallback(); return }
    SubcomposeAsyncImage(
        model = model,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.size(size).clip(shape),
        loading = { fallback() },
        error = { fallback() },
    )
}

@Composable
fun statusColor(status: String?): Color = when (status) {
    "SUCCESS" -> Success
    "FAILED" -> Danger
    "IN_PROGRESS" -> MaterialTheme.colorScheme.primary
    "QUEUED" -> Warn
    else -> TextDim
}

@Composable
private fun statusBg(status: String?): Color = when (status) {
    "SUCCESS" -> com.saime.devs.webtoapp.ui.theme.Ink
    "FAILED" -> DangerSoft
    "IN_PROGRESS" -> AccentSoft
    "QUEUED" -> WarnSoft
    else -> Soft
}

@Composable
fun statusLabel(status: String?): String = stringResource(
    when (status) {
        "SUCCESS" -> R.string.status_ready
        "FAILED" -> R.string.status_failed
        "IN_PROGRESS" -> R.string.status_building
        "QUEUED" -> R.string.status_queued
        else -> R.string.status_draft
    },
)

/** Status pill: 24dp, radius 8, 11sp ExtraBold (Ready green, Draft lavender…). */
@Composable
fun StatusChip(status: String?) {
    Box(
        Modifier.height(24.dp).clip(RoundedCornerShape(8.dp)).background(statusBg(status)).padding(horizontal = 8.dp),
        Alignment.Center,
    ) { Text(statusLabel(status), color = if (status == "SUCCESS") W2A.c.bg else statusColor(status), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1) }
}

/** Gray rounded card with a title; collapsible when [initiallyOpen] is non-null. */
@Composable
fun Section(title: String, icon: ImageVector? = null, initiallyOpen: Boolean? = null, subtitle: String? = null, content: @Composable () -> Unit) {
    var open by rememberSaveable(title) { mutableStateOf(initiallyOpen ?: true) }
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Surface1).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().then(if (initiallyOpen != null) Modifier.clickable { open = !open } else Modifier),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(16.dp)).background(Soft), Alignment.Center) { Icon(icon, null, Modifier.size(20.dp), tint = Ink) }
                Spacer(Modifier.width(16.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                if (subtitle != null) Text(subtitle, fontSize = 12.sp, lineHeight = 16.sp, color = TextDim)
            }
            if (initiallyOpen != null) Icon(if (open) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, null, tint = TextDim)
        }
        if (open) CompositionLocalProvider(LocalOnCard provides true) { content() }
    }
}

/** Filled gray field, radius 16, 2dp accent ring when focused (prototype "Website link" input). */
@Composable
fun w2aFieldColors(container: Color = if (LocalOnCard.current) MaterialTheme.colorScheme.background else Gray): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = container, unfocusedContainerColor = container, disabledContainerColor = container, errorContainerColor = DangerSoft.copy(alpha = 0.6f),
    focusedBorderColor = MaterialTheme.colorScheme.primary, unfocusedBorderColor = Color.Transparent, disabledBorderColor = Color.Transparent, errorBorderColor = Danger,
    focusedTextColor = Ink, unfocusedTextColor = Ink, disabledTextColor = TextDim,
    focusedLeadingIconColor = Ink, unfocusedLeadingIconColor = TextDim, focusedTrailingIconColor = MaterialTheme.colorScheme.primary, unfocusedTrailingIconColor = MaterialTheme.colorScheme.primary,
    focusedPlaceholderColor = TextDim, unfocusedPlaceholderColor = TextDim,
    focusedSupportingTextColor = TextDim, unfocusedSupportingTextColor = TextDim, errorSupportingTextColor = Danger,
    cursorColor = MaterialTheme.colorScheme.primary,
)

/** Label above the field: 14sp ExtraBold. */
@Composable
fun FieldLabel(text: String) {
    Text(text, fontSize = 14.sp, lineHeight = 24.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
}

@Composable
fun Field(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    error: String? = null,
    keyboard: KeyboardType = KeyboardType.Text,
    enabled: Boolean = true,
    placeholder: String? = null,
    supporting: String? = null,
    minLines: Int = 1,
    mono: Boolean = false,
    modifier: Modifier = Modifier.fillMaxWidth(),
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FieldLabel(label)
        OutlinedTextField(
            value = value,
            onValueChange = onChange,
            placeholder = placeholder?.let { { Text(it, color = TextDim.copy(alpha = 0.8f)) } },
            isError = error != null,
            supportingText = (error ?: supporting)?.let { { Text(it, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = if (error != null) FontWeight.Bold else FontWeight.Normal) } },
            singleLine = minLines == 1,
            minLines = minLines,
            maxLines = if (minLines == 1) 1 else 12,
            enabled = enabled,
            textStyle = if (mono) MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace, fontSize = 13.sp)
            else MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold, color = Ink),
            keyboardOptions = KeyboardOptions(keyboardType = keyboard),
            shape = RoundedCornerShape(16.dp),
            colors = w2aFieldColors(),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
fun Toggle(title: String, subtitle: String?, checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(enabled = enabled) { onChange(!checked) }.padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.ExtraBold, color = if (enabled) Ink else TextDim)
            if (!subtitle.isNullOrBlank()) Text(subtitle, fontSize = 12.sp, lineHeight = 16.sp, color = TextDim)
        }
        W2ASwitch(checked, onChange, enabled)
    }
}

/** Single choice as pill chips. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Choice(label: String?, options: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (label != null) FieldLabel(label)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { (value, text) ->
                PillChip(text, value == selected, { onSelect(value) }, leading = if (value == selected) Icons.Outlined.Check else null)
            }
        }
    }
}

@Composable
fun Dropdown(label: String, options: List<String>, selected: String, display: (String) -> String = { it }, onSelect: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FieldLabel(label)
        Box {
            OutlinedTextField(
                value = display(selected), onValueChange = {}, readOnly = true,
                trailingIcon = { Icon(Icons.Outlined.ExpandMore, null) }, shape = RoundedCornerShape(16.dp),
                textStyle = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold, color = Ink),
                colors = w2aFieldColors(), modifier = Modifier.fillMaxWidth().height(56.dp),
            )
            Box(Modifier.matchParentSize().clickable { open = true })
            DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = W2A.c.bg, shape = RoundedCornerShape(16.dp)) {
                options.forEach { o -> DropdownMenuItem(text = { Text(display(o), fontWeight = if (o == selected) FontWeight.ExtraBold else FontWeight.SemiBold) }, onClick = { onSelect(o); open = false }) }
            }
        }
    }
}

@Composable
fun Stepper(label: String, value: Int, range: IntRange, step: Int = 1, suffix: String = "", onChange: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
        StepBtn("−") { onChange((value - step).coerceIn(range)) }
        Text("$value$suffix", Modifier.padding(horizontal = 10.dp), fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
        StepBtn("+") { onChange((value + step).coerceIn(range)) }
    }
}

@Composable
private fun StepBtn(t: String, onClick: () -> Unit) {
    Box(Modifier.size(36.dp).clip(CircleShape).background(MaterialTheme.colorScheme.background).clickable(onClick = onClick, role = Role.Button), Alignment.Center) {
        Text(t, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
    }
}

private val PRESETS = listOf(
    "#6750A4", "#7C5CFF", "#3F51B5", "#0B57D0", "#1E88E5", "#00ACC1", "#00897B", "#43A047", "#7CB342",
    "#FDD835", "#FB8C00", "#E65100", "#E53935", "#D81B60", "#8E24AA", "#5D4037", "#455A64", "#111111", "#FFFFFF",
)

/** Colour presets + hue/brightness + hex. With [allowDefault], empty string means "same as theme". */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorPicker(label: String, hex: String, allowDefault: Boolean = false, error: String? = null, onPick: (String) -> Unit) {
    var custom by remember { mutableStateOf(false) }
    var text by remember(hex) { mutableStateOf(hex) }
    val ring = MaterialTheme.colorScheme.primary
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FieldLabel(label)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (allowDefault) {
                val sel = hex.isBlank()
                Box(
                    Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.background)
                        .border(if (sel) 3.dp else 1.dp, if (sel) ring else Line, CircleShape)
                        .clickable { onPick("") },
                    Alignment.Center,
                ) { Text("A", color = TextDim, fontWeight = FontWeight.ExtraBold) }
            }
            PRESETS.forEach { c ->
                val selected = c.equals(hex, ignoreCase = true)
                Box(
                    Modifier.size(40.dp).clip(CircleShape)
                        .then(if (selected) Modifier.border(2.dp, ring, CircleShape).padding(4.dp).clip(CircleShape) else Modifier)
                        .background(hexToColor(c))
                        .then(if (c == "#FFFFFF") Modifier.border(1.dp, Line, CircleShape) else Modifier)
                        .clickable { onPick(c) },
                    Alignment.Center,
                ) { if (selected) Icon(Icons.Outlined.Check, null, Modifier.size(18.dp), tint = if (c == "#FFFFFF" || c == "#FDD835") Color.Black else Color.White) }
            }
            Box(
                Modifier.size(40.dp).clip(CircleShape)
                    .background(Brush.sweepGradient(listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red)))
                    .clickable { custom = !custom },
            )
        }
        if (error != null) Text(error, color = Danger, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        if (custom) {
            val base = hex.ifBlank { "#6750A4" }
            val hsv = remember(base) { hexToHsv(base) }
            Text("Hue", color = TextDim, style = MaterialTheme.typography.bodyMedium)
            Slider(value = hsv[0], onValueChange = { onPick(hsvToHex(it, hsv[1].coerceAtLeast(0.35f), hsv[2].coerceAtLeast(0.35f))) }, valueRange = 0f..360f,
                colors = SliderDefaults.colors(thumbColor = hexToColor(base), activeTrackColor = hexToColor(base), inactiveTrackColor = Line))
            Text("Brightness", color = TextDim, style = MaterialTheme.typography.bodyMedium)
            Slider(value = hsv[2], onValueChange = { onPick(hsvToHex(hsv[0], hsv[1], it)) }, valueRange = 0.05f..1f,
                colors = SliderDefaults.colors(thumbColor = hexToColor(base), activeTrackColor = hexToColor(base), inactiveTrackColor = Line))
            OutlinedTextField(
                value = text,
                onValueChange = { v ->
                    text = v.uppercase().take(9)
                    if (Validation.isValidColor(text)) onPick(text)
                },
                placeholder = { Text("Hex") },
                singleLine = true,
                leadingIcon = { Box(Modifier.size(20.dp).clip(CircleShape).background(hexToColor(base))) },
                shape = RoundedCornerShape(16.dp),
                colors = w2aFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** Editor for drawer / bottom-bar items: title, link and icon per row. */
@Composable
fun NavItemsEditor(items: List<NavItemDto>, max: Int, error: String?, onChange: (List<NavItemDto>) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items.forEachIndexed { i, item ->
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.background).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) { CompositionLocalProvider(LocalOnCard provides false) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("#${i + 1}", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = TextDim, modifier = Modifier.weight(1f))
                    IconButton(onClick = { onChange(items.filterIndexed { j, _ -> j != i }) }) { Icon(Icons.Outlined.Close, "Remove", tint = TextDim) }
                }
                Field("Title", item.title, { v -> onChange(items.mapIndexed { j, it -> if (j == i) it.copy(title = v.take(30)) else it }) })
                Field("Link", item.url, { v -> onChange(items.mapIndexed { j, it -> if (j == i) it.copy(url = v.trim()) else it }) },
                    error = if (item.url.isNotBlank() && !Validation.isValidLink(item.url)) "Use /path, https://… or tel:/mailto:" else null,
                    placeholder = "/contact", keyboard = KeyboardType.Uri)
                Dropdown("Icon", Options.ICONS, item.icon) { v -> onChange(items.mapIndexed { j, it -> if (j == i) it.copy(icon = v) else it }) }
            } }
        }
        if (error != null) Text(error, color = Danger, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        if (items.size < max) {
            TextButton(onClick = { onChange(items + NavItemDto(title = "", url = "/", icon = "globe")) }) {
                Icon(Icons.Outlined.Add, null); Spacer(Modifier.width(6.dp)); Text("Add item", fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

/** Feature tags: 32dp, radius 16, --soft fill, 12sp ExtraBold (prototype "Mobile-friendly" chips). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FeatureChips(labels: List<String>) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        labels.forEach { l -> SoftTag(l) }
    }
}

@Composable
fun SoftTag(text: String, icon: ImageVector? = null) {
    Row(
        Modifier.height(32.dp).clip(RoundedCornerShape(16.dp)).background(Soft).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) { Icon(icon, null, Modifier.size(16.dp), tint = Ink); Spacer(Modifier.width(8.dp)) }
        Text(text, color = Ink, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
    }
}

/** Centered empty-state block: soft icon tile, 20sp title, body. */
@Composable
fun EmptyState(icon: ImageVector, title: String, body: String, action: (@Composable () -> Unit)? = null) {
    Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        IconTile(icon, AccentSoft, size = 88.dp, radius = 28.dp, tint = Ink, iconSize = 40.dp)
        Text(title, fontSize = 20.sp, lineHeight = 28.sp, fontWeight = FontWeight.ExtraBold, color = Ink, textAlign = TextAlign.Center)
        Text(body, fontSize = 14.sp, lineHeight = 24.sp, color = TextDim, textAlign = TextAlign.Center)
        action?.invoke()
    }
}

@Composable
fun Gap(h: Dp = 12.dp) = Spacer(Modifier.height(h))


/** v4 gold "PRO" pill (crown + PRO). [small] = inline badge next to a label. */
@Composable
fun ProPill(small: Boolean = false, onClick: (() -> Unit)? = null) {
    Row(
        Modifier.height(if (small) 20.dp else 36.dp).clip(RoundedCornerShape(if (small) 6.dp else 18.dp))
            .background(if (small) androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(com.saime.devs.webtoapp.ui.theme.Accent, com.saime.devs.webtoapp.ui.theme.Accent))
                else androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(Color(0xFF9B74FF), com.saime.devs.webtoapp.ui.theme.Accent)))
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(horizontal = if (small) 6.dp else 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!small) { Icon(CrownIcon, null, Modifier.size(16.dp), tint = com.saime.devs.webtoapp.ui.theme.Gold); Spacer(Modifier.width(6.dp)) }
        Text("PRO", fontSize = if (small) 10.sp else 13.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, maxLines = 1)
    }
}

/** Gold gradient used by the Go Pro banner / screen. */
val GoldBrush = androidx.compose.ui.graphics.Brush.linearGradient(listOf(com.saime.devs.webtoapp.ui.theme.GoldLight, com.saime.devs.webtoapp.ui.theme.Gold))

/** Parses "#RRGGBB" safely. */
fun hexColor(hex: String?, fallback: Color = com.saime.devs.webtoapp.ui.theme.Accent): Color = try {
    if (hex.isNullOrBlank()) fallback else Color(android.graphics.Color.parseColor(if (hex.startsWith("#")) hex else "#$hex"))
} catch (_: Exception) { fallback }

/**
 * v4 "phone screenshot" stand-in: a tiny mock of the generated app (toolbar with name, theme-coloured
 * hero, two product tiles). The builder has no real screenshots, so this is drawn from the app's colours.
 */
@Composable
fun MiniSitePreview(name: String, theme: Color, modifier: Modifier = Modifier, radius: Dp = 16.dp) {
    Column(modifier.clip(RoundedCornerShape(radius)).background(Color.White).padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(name.lowercase().replace(" ", ""), fontSize = 8.sp, lineHeight = 10.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF1E1240), maxLines = 1, modifier = Modifier.weight(1f))
            Box(Modifier.size(6.dp).clip(CircleShape).background(Color(0xFF1E1240)))
        }
        Box(Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(8.dp)).background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(theme, theme.copy(alpha = 0.75f))))) {
            Column(Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Box(Modifier.size(34.dp, 4.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.9f)))
                Box(Modifier.size(24.dp, 4.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.7f)))
                Box(Modifier.size(16.dp, 6.dp).clip(CircleShape).background(Color.White))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            repeat(3) { i -> Box(Modifier.size(14.dp, 6.dp).clip(CircleShape).background(if (i == 0) Color(0xFF1E1240) else Color(0xFFEDEDF2))) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.weight(1f).height(30.dp).clip(RoundedCornerShape(6.dp)).background(theme.copy(alpha = 0.14f)))
            Box(Modifier.weight(1f).height(30.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xFFEAF1FF)))
        }
    }
}

/** v4 "Coming soon / not available" info sheet used by visual-only features. */
@Composable
fun InfoSheet(title: String, body: String, icon: ImageVector, onDismiss: () -> Unit, action: String = "OK", onAction: () -> Unit = onDismiss) {
    W2ASheet(onDismiss) {
        IconTile(icon, AccentSoft, size = 56.dp, radius = 16.dp, tint = MaterialTheme.colorScheme.primary, iconSize = 28.dp)
        Text(title, fontSize = 22.sp, lineHeight = 30.sp, fontWeight = FontWeight.ExtraBold, color = com.saime.devs.webtoapp.ui.theme.Ink)
        Text(body, fontSize = 14.sp, lineHeight = 22.sp, color = TextDim)
        PrimaryButton(action, onAction)
    }
}

/** v4 crown glyph (Go Pro / PRO pill). */
val CrownIcon: ImageVector by lazy {
    ImageVector.Builder("Crown", 24.dp, 24.dp, 24f, 24f).apply {
        path(fill = androidx.compose.ui.graphics.SolidColor(Color.Black)) {
            moveTo(3f, 7.5f); lineTo(7.6f, 11.2f); lineTo(12f, 4.5f); lineTo(16.4f, 11.2f); lineTo(21f, 7.5f)
            lineTo(19.2f, 17.5f); lineTo(4.8f, 17.5f); close()
            moveTo(4.8f, 19f); lineTo(19.2f, 19f); lineTo(19.2f, 20.8f); lineTo(4.8f, 20.8f); close()
        }
    }.build()
}

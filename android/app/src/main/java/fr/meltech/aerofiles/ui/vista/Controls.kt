package fr.meltech.aerofiles.ui.vista

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.FilterNone
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.meltech.aerofiles.ui.theme.LocalAero
import fr.meltech.aerofiles.ui.theme.Vista

@Composable
private fun pressedState(): Pair<MutableInteractionSource, Boolean> {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    return source to pressed
}

// MARK: Boutons de légende (réduire, agrandir, fermer)

@Composable
fun CaptionButtons(
    maximized: Boolean,
    onMinimize: () -> Unit,
    onMaximize: () -> Unit,
    onClose: () -> Unit,
    closeOnly: Boolean = false,
) {
    if (closeOnly) {
        CaptionButton(Icons.Filled.Close, "Fermer", Modifier.width(46.dp), close = true, onClose)
        return
    }
    val shape = RoundedCornerShape(bottomStart = 5.dp, bottomEnd = 5.dp)
    Row(
        Modifier
            .clip(shape)
            .border(1.dp, Color.Black.copy(alpha = 0.6f), shape)
    ) {
        CaptionButton(Icons.Filled.Remove, "Réduire", Modifier.width(28.dp), close = false, onMinimize)
        Box(Modifier.width(1.dp).height(20.dp).background(Color.Black.copy(alpha = 0.45f)))
        CaptionButton(if (maximized) Icons.Filled.FilterNone else Icons.Filled.CropSquare,
            if (maximized) "Niveau inférieur" else "Agrandir", Modifier.width(27.dp), close = false, onMaximize)
        Box(Modifier.width(1.dp).height(20.dp).background(Color.Black.copy(alpha = 0.45f)))
        CaptionButton(Icons.Filled.Close, "Fermer", Modifier.width(46.dp), close = true, onClose)
    }
}

@Composable
private fun CaptionButton(icon: ImageVector, label: String, modifier: Modifier, close: Boolean, onClick: () -> Unit) {
    val (source, pressed) = pressedState()
    val brush = if (close) {
        glossBrush(
            lerp(Vista.CloseTop, Color.White, if (pressed) 0f else 0.15f), Vista.CloseTop,
            Vista.CloseBottom, lerp(Vista.CloseBottom, Color(0xFFFF8060), if (pressed) 0.5f else 0.25f),
        )
    } else {
        val g = LocalAero.current.glass
        glossBrush(
            Color.White.copy(alpha = if (pressed) 0.35f else 0.55f), Color.White.copy(alpha = 0.25f),
            lerp(g, Color.Black, 0.25f).copy(alpha = 0.6f), lerp(g, Color.White, 0.2f).copy(alpha = 0.7f),
        )
    }
    Box(
        modifier
            .height(20.dp)
            .background(brush)
            .clickable(interactionSource = source, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(if (close) 15.dp else 13.dp))
    }
}

// MARK: Boutons ronds de navigation (précédent / suivant)

@Composable
fun NavigationOrbs(canBack: Boolean, canForward: Boolean, onBack: () -> Unit, onForward: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        OrbButton(Icons.AutoMirrored.Filled.ArrowBack, "Précédent", canBack, 32.dp, onBack)
        Spacer(Modifier.width(2.dp))
        OrbButton(Icons.AutoMirrored.Filled.ArrowForward, "Suivant", canForward, 28.dp, onForward)
    }
}

@Composable
fun OrbButton(icon: ImageVector, label: String, enabled: Boolean, size: Dp, onClick: () -> Unit) {
    val (source, pressed) = pressedState()
    val glass = LocalAero.current.glass
    val base = if (enabled) lerp(glass, Color(0xFF1FA35B), 0.35f) else Color(0xFF8A9AA3)
    Box(
        Modifier
            .size(size)
            .drawBehind {
                val r = this.size.minDimension / 2
                drawCircle(Color.Black.copy(alpha = 0.55f), r)
                drawCircle(
                    Brush.verticalGradient(
                        listOf(lerp(base, Color.White, 0.25f), lerp(base, Color.Black, if (pressed) 0.45f else 0.25f)),
                    ),
                    r - 1.5f,
                )
                // Halo lumineux au bas de la sphère.
                drawCircle(
                    Brush.radialGradient(
                        listOf(lerp(base, Color.White, 0.6f).copy(alpha = if (enabled) 0.85f else 0.3f), Color.Transparent),
                        center = Offset(center.x, this.size.height * 0.95f),
                        radius = r * 0.95f,
                    ),
                    r - 1.5f,
                )
                // Reflet du haut.
                drawOval(
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.85f), Color.White.copy(alpha = 0.08f)),
                        startY = this.size.height * 0.06f,
                        endY = this.size.height * 0.5f,
                    ),
                    topLeft = Offset(this.size.width * 0.17f, this.size.height * 0.06f),
                    size = Size(this.size.width * 0.66f, this.size.height * 0.44f),
                )
            }
            .clip(CircleShape)
            .clickable(enabled = enabled, interactionSource = source, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = label, tint = Color.White.copy(alpha = if (enabled) 1f else 0.6f), modifier = Modifier.size(size * 0.55f))
    }
}

// MARK: Bouton standard

@Composable
fun VistaButton(text: String, modifier: Modifier = Modifier, isDefault: Boolean = false, enabled: Boolean = true, onClick: () -> Unit) {
    val (source, pressed) = pressedState()
    val hot = pressed || isDefault
    val shape = RoundedCornerShape(3.dp)
    Box(
        modifier
            .widthIn(min = 86.dp)
            .height(32.dp)
            .clip(shape)
            .background(
                if (hot) glossBrush(Vista.ButtonHotTop1, Vista.ButtonHotTop2, Vista.ButtonHotBottom1, Vista.ButtonHotBottom2)
                else glossBrush(Vista.ButtonTop1, Vista.ButtonTop2, Vista.ButtonBottom1, Vista.ButtonBottom2)
            )
            .border(1.dp, if (hot) Vista.ButtonDefaultBorder else Vista.ButtonBorder, shape)
            .border(1.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(3.dp))
            .clickable(enabled = enabled, interactionSource = source, indication = null, onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, fontSize = 14.sp, color = if (enabled) Vista.Text else Color(0xFF9A9A9A), maxLines = 1)
    }
}

// MARK: Barre de commandes

@Composable
fun CommandBarButton(text: String?, icon: ImageVector?, dropdown: Boolean = false, enabled: Boolean = true, onClick: () -> Unit) {
    val (source, pressed) = pressedState()
    val shape = RoundedCornerShape(3.dp)
    Row(
        Modifier
            .height(30.dp)
            .clip(shape)
            .then(
                if (pressed) Modifier
                    .background(glossBrush(Color.White.copy(alpha = 0.35f), Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.2f)))
                    .border(1.dp, Color.White.copy(alpha = 0.55f), shape)
                else Modifier
            )
            .clickable(enabled = enabled, interactionSource = source, indication = null, onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        val tint = Color.White.copy(alpha = if (enabled) 1f else 0.45f)
        if (icon != null) Icon(icon, contentDescription = text, tint = tint, modifier = Modifier.size(18.dp))
        if (text != null) Text(text, color = tint, fontSize = 14.sp, maxLines = 1)
        if (dropdown) Icon(Icons.Filled.ArrowDropDown, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
    }
}

// MARK: Champ de saisie

@Composable
fun VistaTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    onDone: (() -> Unit)? = null,
    italicPlaceholder: Boolean = true,
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = TextStyle(fontSize = 15.sp, color = Vista.Text),
        cursorBrush = SolidColor(Vista.Text),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }, onSearch = { onDone?.invoke() }),
        modifier = modifier,
        decorationBox = { inner ->
            Row(
                Modifier
                    .heightIn(min = 32.dp)
                    .background(Color.White)
                    .drawBehind {
                        drawRect(Vista.FieldBorderLight, style = Stroke(2f))
                        drawLine(Vista.FieldBorder, Offset(0f, 1f), Offset(size.width, 1f), 2f)
                    }
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (leading != null) {
                    leading()
                    Spacer(Modifier.width(6.dp))
                }
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) {
                        Text(
                            placeholder,
                            color = Color(0xFF8A8A8A),
                            fontSize = 15.sp,
                            fontStyle = if (italicPlaceholder) androidx.compose.ui.text.font.FontStyle.Italic else null,
                            maxLines = 1,
                        )
                    }
                    inner()
                }
                if (trailing != null) trailing()
            }
        },
    )
}

// MARK: Case à cocher

@Composable
fun VistaCheckbox(checked: Boolean, label: String, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .clickable { onChange(!checked) }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(16.dp)
                .border(1.dp, Color(0xFF8E8F8F))
                .padding(2.dp)
                .background(Brush.linearGradient(listOf(Color(0xFFCBCFD5), Color(0xFFF6F6F6)))),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) Icon(Icons.Filled.Check, contentDescription = null, tint = Color(0xFF1B4A8A), modifier = Modifier.size(14.dp))
        }
        Spacer(Modifier.width(8.dp))
        Text(label, fontSize = 14.sp, color = Vista.Text)
    }
}

// MARK: Barres de progression et de capacité

@Composable
fun VistaProgressBar(fraction: Float?, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "progress")
    val shine by transition.animateFloat(-0.3f, 1.3f, infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart), label = "shine")
    Box(
        modifier
            .height(16.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(2.dp))
            .background(glossBrush(Color(0xFFF3F3F3), Color(0xFFE9E9E9), Color(0xFFDADADA), Color(0xFFE6E6E6)))
            .border(1.dp, Color(0xFFBCBCBC), RoundedCornerShape(2.dp))
            .drawBehind {
                val w = size.width
                val (start, end) = if (fraction == null) {
                    val seg = w * 0.25f
                    val x = (shine * (w + seg)) - seg
                    x.coerceAtLeast(0f) to (x + seg).coerceAtMost(w)
                } else 0f to w * fraction.coerceIn(0f, 1f)
                if (end > start) {
                    drawRect(
                        glossBrush(lerp(Vista.ProgressTop, Color.White, 0.35f), Vista.ProgressTop, Vista.ProgressBottom, lerp(Vista.ProgressBottom, Vista.ProgressTop, 0.4f)),
                        topLeft = Offset(start + 1f, 1f),
                        size = Size(end - start - 2f, size.height - 2f),
                    )
                    if (fraction != null) {
                        // Reflet qui parcourt la barre, comme dans les fenêtres de copie.
                        val sx = start + (end - start) * shine
                        drawRect(
                            Brush.horizontalGradient(
                                listOf(Color.Transparent, Color.White.copy(alpha = 0.55f), Color.Transparent),
                                startX = sx - 40f, endX = sx + 40f,
                            ),
                            topLeft = Offset(maxOf(start, sx - 40f), 1f),
                            size = Size((minOf(end, sx + 40f) - maxOf(start, sx - 40f)).coerceAtLeast(0f), size.height - 2f),
                        )
                    }
                }
            }
    )
}

@Composable
fun CapacityBar(fraction: Float, modifier: Modifier = Modifier) {
    val full = fraction >= 0.9f
    Box(
        modifier
            .height(14.dp)
            .fillMaxWidth()
            .background(glossBrush(Color(0xFFF4F4F4), Color(0xFFE6E6E6), Color(0xFFD9D9D9), Color(0xFFE8E8E8)))
            .border(1.dp, Color(0xFFA0A8B0))
            .drawBehind {
                val w = (size.width - 2f) * fraction.coerceIn(0f, 1f)
                val top = if (full) Vista.CapacityFullTop else Vista.CapacityTop
                val bottom = if (full) Vista.CapacityFullBottom else Vista.CapacityBottom
                drawRect(
                    glossBrush(lerp(top, Color.White, 0.3f), top, bottom, lerp(bottom, top, 0.5f)),
                    topLeft = Offset(1f, 1f),
                    size = Size(w, size.height - 2f),
                )
            }
    )
}

// MARK: En-tête de groupe (« Disques durs », « Liens favoris »)

@Composable
fun GroupHeader(text: String, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, color = Vista.GroupHeader, fontSize = 15.sp)
        Spacer(Modifier.width(8.dp))
        Box(
            Modifier
                .weight(1f)
                .height(1.dp)
                .background(Brush.horizontalGradient(listOf(Vista.GroupLine, Color.Transparent)))
        )
    }
}

// MARK: Menus

data class MenuEntry(
    val label: String,
    val icon: ImageVector? = null,
    val enabled: Boolean = true,
    val checked: Boolean = false,
    val separatorBefore: Boolean = false,
    val bold: Boolean = false,
    val onClick: () -> Unit,
)

/** Menu déroulant clair avec gouttière d'icônes et surbrillance bleutée. */
@Composable
fun VistaMenu(expanded: Boolean, onDismiss: () -> Unit, entries: List<MenuEntry>) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        containerColor = Color(0xFFF5F6F7),
        shape = RoundedCornerShape(2.dp),
        shadowElevation = 6.dp,
        tonalElevation = 0.dp,
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF979797)),
    ) {
        Column(Modifier.widthIn(min = 210.dp)) {
            entries.forEach { entry ->
                if (entry.separatorBefore) {
                    HorizontalDivider(Modifier.padding(start = 34.dp, top = 3.dp, bottom = 3.dp), color = Color(0xFFE0E0E0))
                }
                MenuRow(entry, onDismiss)
            }
        }
    }
}

@Composable
private fun MenuRow(entry: MenuEntry, onDismiss: () -> Unit) {
    val (source, pressed) = pressedState()
    val shape = RoundedCornerShape(3.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 3.dp, vertical = 1.dp)
            .clip(shape)
            .then(
                if (pressed) Modifier
                    .background(Brush.verticalGradient(listOf(Vista.HotTop, Vista.HotBottom)))
                    .border(1.dp, Vista.HotBorder, shape)
                else Modifier
            )
            .clickable(enabled = entry.enabled, interactionSource = source, indication = null) {
                onDismiss()
                entry.onClick()
            }
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(34.dp), contentAlignment = Alignment.Center) {
            when {
                entry.checked -> Icon(Icons.Filled.Check, contentDescription = null, tint = Color(0xFF1B4A8A), modifier = Modifier.size(16.dp))
                entry.icon != null -> Icon(entry.icon, contentDescription = null, tint = if (entry.enabled) Color(0xFF2B5797) else Color(0xFFB0B0B0), modifier = Modifier.size(18.dp))
            }
        }
        Text(
            entry.label,
            fontSize = 14.sp,
            color = if (entry.enabled) Vista.Text else Color(0xFF9A9A9A),
            fontWeight = if (entry.bold) androidx.compose.ui.text.font.FontWeight.SemiBold else null,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(end = 18.dp),
        )
    }
}

/** Surbrillance d'un élément sélectionné (dégradé bleu clair, bord bleu). */
fun Modifier.vistaSelection(selected: Boolean, pressed: Boolean = false): Modifier = drawBehind {
    if (!selected && !pressed) return@drawBehind
    val r = CornerRadius(3.dp.toPx())
    val top = if (selected) Vista.SelectionTop else Vista.HotTop
    val bottom = if (selected) Vista.SelectionBottom else Vista.HotBottom
    drawRoundRect(Brush.verticalGradient(listOf(top, bottom)), cornerRadius = r)
    drawRoundRect(if (selected) Vista.SelectionBorder else Vista.HotBorder, cornerRadius = r, style = Stroke(1.dp.toPx()))
    drawRoundRect(Color.White.copy(alpha = 0.6f), topLeft = Offset(1.5f, 1.5f), size = Size(size.width - 3f, size.height - 3f), cornerRadius = r, style = Stroke(1f))
}

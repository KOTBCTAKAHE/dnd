@file:OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)

package com.kotbctakahe.dndsheet

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Нажатие с пружинящим «вдавливанием». */
@Composable
fun Modifier.press(enabled: Boolean = true, onLong: (() -> Unit)? = null, onClick: () -> Unit): Modifier {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) 0.94f else 1f, spring(dampingRatio = 0.45f, stiffness = 700f), label = "press")
    return this
        .graphicsLayer { scaleX = s; scaleY = s }
        .combinedClickable(interactionSource = src, indication = LocalIndication.current, enabled = enabled, onLongClick = onLong, onClick = onClick)
}

@Composable
fun Panel(
    modifier: Modifier = Modifier,
    bg: Color = LocalPal.current.panel,
    brush: Brush? = null,
    border: Color = LocalPal.current.line,
    radius: Dp = 16.dp,
    padding: Dp = 12.dp,
    shadow: Dp = 0.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(radius)
    Column(
        modifier
            .then(if (shadow > 0.dp) Modifier.shadow(shadow, shape, ambientColor = Color.Black.copy(alpha = 0.5f), spotColor = Color.Black.copy(alpha = 0.5f)) else Modifier)
            .clip(shape)
            .then(if (brush != null) Modifier.background(brush) else Modifier.background(bg))
            .border(1.dp, border, shape)
            .padding(padding),
        content = content
    )
}

@Composable
fun Btn(
    text: String,
    modifier: Modifier = Modifier,
    bg: Color = LocalPal.current.panel2,
    fg: Color = LocalPal.current.text,
    border: Color = LocalPal.current.line,
    gold: Boolean = false,
    small: Boolean = false,
    enabled: Boolean = true,
    onLong: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(if (small) 10.dp else 13.dp)
    Box(
        modifier
            .alpha(if (enabled) 1f else 0.4f)
            .press(enabled, onLong, onClick)
            .clip(shape)
            .then(if (gold) Modifier.background(Brush.verticalGradient(listOf(GoldA, GoldB))) else Modifier.background(bg).border(1.dp, border, shape))
            .padding(horizontal = if (small) 11.dp else 14.dp, vertical = if (small) 8.dp else 13.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = if (gold) Color(0xFF2A1B0B) else fg, fontWeight = if (gold) FontWeight.ExtraBold else FontWeight.SemiBold,
            fontSize = if (small) 13.sp else 15.sp, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun Sq(text: String, size: Dp = 36.dp, color: Color = LocalPal.current.text, fontSize: TextUnit = 18.sp, onLong: (() -> Unit)? = null, onClick: () -> Unit) {
    val pal = LocalPal.current
    val shape = RoundedCornerShape(10.dp)
    Box(
        Modifier.size(size).press(onLong = onLong, onClick = onClick).clip(shape).background(pal.panel).border(1.dp, pal.line, shape),
        contentAlignment = Alignment.Center
    ) { Text(text, color = color, fontWeight = FontWeight.ExtraBold, fontSize = fontSize) }
}

@Composable
fun Caps(text: String, modifier: Modifier = Modifier, color: Color = LocalPal.current.muted) =
    Text(text.uppercase(), modifier, color = color, fontSize = 11.sp, letterSpacing = 1.1.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)

@Composable
fun Title(text: String, modifier: Modifier = Modifier, size: TextUnit = 18.sp) =
    Text(text, modifier, fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = size, color = LocalPal.current.text)

@Composable
fun Hint(text: String, modifier: Modifier = Modifier) = Text(text, modifier, fontSize = 12.sp, color = LocalPal.current.muted, lineHeight = 16.sp)

/** Число, которое «прокручивается» при изменении. */
@Composable
fun Rolling(v: Int, style: TextStyle, modifier: Modifier = Modifier, fmt: (Int) -> String = { "$it" }) {
    AnimatedContent(
        targetState = v, modifier = modifier, label = "roll",
        transitionSpec = {
            val up = targetState > initialState
            ((slideInVertically(tween(260)) { h -> if (up) h else -h } + fadeIn(tween(260))) togetherWith
                (slideOutVertically(tween(260)) { h -> if (up) -h else h } + fadeOut(tween(200)))).using(SizeTransform(clip = false))
        }
    ) { Text(fmt(it), style = style) }
}

@Composable
fun Stepper(value: Int, modifier: Modifier = Modifier, fmt: (Int) -> String = { "$it" }, minW: Dp = 52.dp, onMinus: () -> Unit, onPlus: () -> Unit) {
    val pal = LocalPal.current
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Sq("−", onClick = onMinus)
        Box(Modifier.width(minW), contentAlignment = Alignment.Center) {
            Rolling(value, TextStyle(fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = pal.text), fmt = fmt)
        }
        Sq("+", onClick = onPlus)
    }
}

/** Ряд кружков-зарядов. */
@Composable
fun Pips(max: Int, used: Int, color: Color, size: Dp = 28.dp, onTap: (Int) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(max) { i ->
            val on = i < max - used
            val fill by animateColorAsState(if (on) color else Color.Transparent, tween(220), label = "pip")
            val sc by animateFloatAsState(if (on) 1f else 0.8f, spring(dampingRatio = 0.35f, stiffness = 500f), label = "pipS")
            Box(
                Modifier.size(size).graphicsLayer { scaleX = sc; scaleY = sc }.clip(CircleShape).background(fill)
                    .border(2.dp, color.copy(alpha = if (on) 1f else 0.6f), CircleShape).clickable { onTap(i) }
            )
        }
    }
}

@Composable
fun Dot(on: Boolean, expert: Boolean = false, size: Dp = 16.dp, color: Color = LocalPal.current.gold) {
    val pal = LocalPal.current
    val fill by animateColorAsState(if (on || expert) color else Color.Transparent, label = "dot")
    val sc by animateFloatAsState(if (on || expert) 1f else 0.85f, spring(dampingRatio = 0.4f), label = "dotS")
    Box(
        Modifier.size(size).graphicsLayer { scaleX = sc; scaleY = sc }.clip(CircleShape).background(fill)
            .border(2.dp, if (on || expert) color else pal.muted, CircleShape),
        contentAlignment = Alignment.Center
    ) { if (expert) Box(Modifier.size(size / 3).clip(CircleShape).background(pal.panel)) }
}

@Composable
fun Tag(text: String, on: Boolean, modifier: Modifier = Modifier, color: Color = LocalPal.current.red, onBg: Color = LocalPal.current.redBg, onFg: Color = LocalPal.current.redTx, onLong: (() -> Unit)? = null, onClick: () -> Unit) {
    val pal = LocalPal.current
    val bg by animateColorAsState(if (on) onBg else pal.panel2, label = "tagbg")
    val bd by animateColorAsState(if (on) color else pal.line, label = "tagbd")
    val shape = RoundedCornerShape(50)
    Box(modifier.press(onLong = onLong, onClick = onClick).clip(shape).background(bg).border(1.dp, bd, shape).padding(horizontal = 12.dp, vertical = 8.dp)) {
        Text(text, fontSize = 13.sp, color = if (on) onFg else pal.text, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal)
    }
}

@Composable
fun Chip(text: String, color: Color = LocalPal.current.line, fg: Color = LocalPal.current.text, small: Boolean = false, onClick: (() -> Unit)? = null) {
    val pal = LocalPal.current
    val shape = RoundedCornerShape(50)
    Box(
        Modifier.then(if (onClick != null) Modifier.press(onClick = onClick) else Modifier).clip(shape).background(pal.panel2).border(1.dp, color, shape)
            .padding(horizontal = if (small) 8.dp else 11.dp, vertical = if (small) 3.dp else 5.dp)
    ) { Text(text, fontSize = if (small) 11.5.sp else 13.sp, color = fg, maxLines = 1) }
}

/** Полоса хитов: текущие + временные. */
@Composable
fun HpBar(c: Character, height: Dp = 8.dp, modifier: Modifier = Modifier) {
    val pal = LocalPal.current
    val tot = maxOf(c.hp.max, c.hp.current + c.hp.temp).coerceAtLeast(1)
    val w by animateFloatAsState(c.hp.current.toFloat() / tot, tween(450), label = "hpw")
    val t by animateFloatAsState(c.hp.temp.toFloat() / tot, tween(450), label = "hpt")
    val r = if (c.hp.max > 0) c.hp.current.toFloat() / c.hp.max else 0f
    val col by animateColorAsState(when { r > .5f -> pal.green; r > .25f -> Color(0xFFD9A43A); else -> pal.red }, tween(450), label = "hpc")
    val rest = (1f - w - t).coerceAtLeast(0f)
    Row(modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(height)).background(pal.sunk)) {
        if (w > 0.002f) Box(Modifier.weight(w).fillMaxHeight().clip(RoundedCornerShape(height)).background(col))
        if (t > 0.002f) Box(Modifier.weight(t).fillMaxHeight().clip(RoundedCornerShape(height)).background(pal.blue))
        if (rest > 0.002f) Spacer(Modifier.weight(rest))
    }
}

@Composable
fun ProgressLine(frac: Float, color: Color, modifier: Modifier = Modifier, height: Dp = 6.dp) {
    val pal = LocalPal.current
    val f by animateFloatAsState(frac.coerceIn(0f, 1f), tween(400), label = "prog")
    Box(modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(height)).background(pal.sunk)) {
        Box(Modifier.fillMaxWidth(f).fillMaxHeight().clip(RoundedCornerShape(height)).background(color))
    }
}

fun initials(n: String) = n.trim().split(Regex("\\s+")).mapNotNull { it.firstOrNull()?.toString() }.take(2).joinToString("").uppercase().ifBlank { "?" }

@Composable
fun Avatar(c: Character, size: Dp, onLong: (() -> Unit)? = null, onClick: (() -> Unit)? = null) {
    val pal = LocalPal.current
    val bmp = remember(c.portrait) {
        if (c.portrait.isBlank()) null else runCatching {
            val b = Base64.decode(c.portrait.substringAfter(","), Base64.DEFAULT)
            BitmapFactory.decodeByteArray(b, 0, b.size)?.asImageBitmap()
        }.getOrNull()
    }
    Box(
        Modifier.size(size).then(if (onClick != null) Modifier.press(onLong = onLong, onClick = onClick) else Modifier)
            .clip(CircleShape).background(pal.panel2).border(2.dp, pal.gold, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Crossfade(bmp, label = "avatar") { b ->
            if (b != null) Image(b, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            else Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(initials(c.name), fontFamily = Serif, fontWeight = FontWeight.Bold, color = pal.gold2, fontSize = (size.value * 0.38f).sp)
            }
        }
    }
}

/** Поле ввода в стиле приложения. */
@Composable
fun Field(label: String, value: String, modifier: Modifier = Modifier.fillMaxWidth(), number: Boolean = false, lines: Int = 1, placeholder: String = "", mono: Boolean = false, onChange: (String) -> Unit) {
    val pal = LocalPal.current
    var t by remember(value) { mutableStateOf(value) }
    val lbl: (@Composable () -> Unit)? = if (label.isNotEmpty()) { { Text(label) } } else null
    val ph: (@Composable () -> Unit)? = if (placeholder.isNotEmpty()) { { Text(placeholder, color = pal.muted) } } else null
    OutlinedTextField(
        value = t, onValueChange = { t = it; onChange(it) },
        label = lbl,
        placeholder = ph,
        modifier = modifier, singleLine = lines == 1, minLines = lines,
        textStyle = TextStyle(fontSize = if (mono) 13.sp else 15.sp, fontFamily = if (mono) androidx.compose.ui.text.font.FontFamily.Monospace else null, color = pal.text),
        keyboardOptions = if (number) KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done) else KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = pal.gold, unfocusedBorderColor = pal.line, focusedLabelColor = pal.gold2, unfocusedLabelColor = pal.muted,
            cursorColor = pal.gold, focusedContainerColor = pal.panel2, unfocusedContainerColor = pal.panel2,
            focusedTextColor = pal.text, unfocusedTextColor = pal.text
        )
    )
}

/** Компактное числовое поле без рамки (для КД, скорости, характеристик). */
@Composable
fun NumInline(value: Int, modifier: Modifier = Modifier, style: TextStyle, onChange: (Int) -> Unit) {
    val pal = LocalPal.current
    val focus = LocalFocusManager.current
    var t by remember(value) { mutableStateOf(value.toString()) }
    BasicTextField(
        value = t, onValueChange = { s -> t = s.filter { it.isDigit() || it == '-' }.take(4); t.toIntOrNull()?.let(onChange) },
        modifier = modifier, singleLine = true, textStyle = style.copy(textAlign = TextAlign.Center, color = pal.text),
        cursorBrush = SolidColor(pal.gold),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { focus.clearFocus() })
    )
}

/* ---------- универсальная форма для нижнего листа ---------- */
enum class K { TEXT, NUM, AREA, CHOICE, BOOL }
data class F(val key: String, val label: String, val kind: K = K.TEXT, val options: List<Pair<String, String>> = emptyList())

@Composable
fun FormSheet(title: String, fields: List<F>, init: Map<String, String>, isNew: Boolean, saveLabel: String = "Сохранить", onCancel: () -> Unit, onDelete: (() -> Unit)?, onSave: (Map<String, String>) -> Unit) {
    val pal = LocalPal.current
    val v = remember { mutableStateMapOf<String, String>().apply { putAll(init) } }
    var err by remember { mutableStateOf(false) }
    Title(title, size = 22.sp)
    Spacer(Modifier.height(14.dp))
    fields.forEach { f ->
        when (f.kind) {
            K.TEXT, K.NUM, K.AREA -> {
                Field(f.label, v[f.key] ?: "", number = f.kind == K.NUM, lines = if (f.kind == K.AREA) 3 else 1) { v[f.key] = it; err = false }
                if (f.options.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        f.options.forEach { (value, lbl) -> Tag(lbl, v[f.key] == value, color = pal.gold, onBg = pal.onBg, onFg = pal.gold2) { v[f.key] = value } }
                    }
                }
            }
            K.CHOICE -> {
                Caps(f.label, Modifier.padding(start = 2.dp, bottom = 6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    f.options.forEach { (value, lbl) -> Tag(lbl, v[f.key] == value, color = pal.gold, onBg = pal.onBg, onFg = pal.gold2) { v[f.key] = value } }
                }
            }
            K.BOOL -> Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { v[f.key] = if (v[f.key] == "1") "0" else "1" }, verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = v[f.key] == "1", onCheckedChange = { v[f.key] = if (it) "1" else "0" }, colors = CheckboxDefaults.colors(checkedColor = pal.gold, checkmarkColor = pal.onGold, uncheckedColor = pal.muted))
                Text(f.label, color = pal.text)
            }
        }
        Spacer(Modifier.height(12.dp))
    }
    if (err) { Text("Напиши название", color = pal.red, fontSize = 13.sp); Spacer(Modifier.height(8.dp)) }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        if (onDelete != null && !isNew) Btn("Удалить", Modifier.weight(1f), bg = pal.redBg, fg = pal.redTx, border = pal.red, onClick = onDelete)
        else Btn("Отмена", Modifier.weight(1f), onClick = onCancel)
        Btn(saveLabel, Modifier.weight(1f), gold = true) {
            if (fields.any { it.key == "name" } && (v["name"] ?: "").isBlank()) err = true else onSave(v.toMap())
        }
    }
}

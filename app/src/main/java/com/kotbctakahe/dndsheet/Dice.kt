@file:OptIn(ExperimentalLayoutApi::class)

package com.kotbctakahe.dndsheet

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

fun d(sides: Int) = Random.nextInt(1, sides + 1)

/** crit: 1 — натуральная 20, -1 — натуральная 1. */
data class Roll(val label: String, val total: Int, val detail: String, val crit: Int = 0, val t: Long = System.currentTimeMillis())

private val DICE = listOf(4, 6, 8, 10, 12, 20, 100)

@Composable
fun DiceSheet(vm: AppVM) {
    val pal = LocalPal.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val pool = remember { mutableStateMapOf<Int, Int>() }
    var mod by remember { mutableIntStateOf(0) }
    var mode by remember { mutableStateOf("") } // "", adv, dis
    var shown by remember { mutableStateOf<Int?>(null) }
    var last by remember { mutableStateOf<Roll?>(null) }
    var rolling by remember { mutableStateOf(false) }
    val spin = remember { Animatable(0f) }
    val pop = remember { Animatable(1f) }

    fun label(): String {
        val parts = DICE.filter { (pool[it] ?: 0) > 0 }.map { "${pool[it]}к$it" }
        val m = if (mod != 0) " ${if (mod > 0) "+" else "−"} ${kotlin.math.abs(mod)}" else ""
        return (parts.joinToString(" + ").ifBlank { "к20" }) + m
    }
    fun roll(single: Int? = null) {
        if (rolling) return
        val dice: Map<Int, Int> = if (single != null) mapOf(single to 1) else if (pool.values.sum() == 0) mapOf(20 to 1) else pool.toMap().filterValues { it > 0 }
        val onlyD20 = dice.size == 1 && dice[20] == 1
        val lbl = if (single != null) "к$single" + (if (mod != 0) " ${sg(mod)}" else "") else label()
        var total = mod; val det = mutableListOf<String>(); var crit = 0
        if (onlyD20 && mode.isNotEmpty()) {
            val a = d(20); val b = d(20); val pick = if (mode == "adv") maxOf(a, b) else minOf(a, b)
            total += pick; det += "к20: $a и $b → $pick (${if (mode == "adv") "преимущество" else "помеха"})"
            crit = if (pick == 20) 1 else if (pick == 1) -1 else 0
        } else dice.forEach { (s, n) ->
            val vs = List(n) { d(s) }; total += vs.sum()
            det += "к$s: " + vs.joinToString(", ")
            if (onlyD20) crit = if (vs[0] == 20) 1 else if (vs[0] == 1) -1 else 0
        }
        if (mod != 0) det += "модификатор ${sg(mod)}"
        val r = Roll(lbl + if (onlyD20 && mode.isNotEmpty()) (if (mode == "adv") " (преим.)" else " (помеха)") else "", total, det.joinToString(" · "), crit)
        val maxFace = dice.entries.sumOf { (s, n) -> s * n } + mod
        rolling = true
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        scope.launch {
            launch { spin.snapTo(0f); spin.animateTo(720f, tween(650)) }
            repeat(12) { shown = Random.nextInt(1, maxOf(2, maxFace + 1)); delay(48) }
            shown = total; last = r; vm.addRoll(r); rolling = false
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            pop.snapTo(1.35f); pop.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessMediumLow))
        }
    }

    val critCol by animateColorAsState(when (last?.crit) { 1 -> pal.gold; -1 -> pal.red; else -> pal.line }, label = "crit")
    Row(verticalAlignment = Alignment.CenterVertically) {
        Title("🎲 Кубики", Modifier.weight(1f), size = 22.sp)
        if (pool.isNotEmpty() || mod != 0) Btn("Сбросить", small = true) { pool.clear(); mod = 0; mode = "" }
    }
    Spacer(Modifier.height(12.dp))
    // Результат
    Box(
        Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(22.dp))
            .background(Brush.radialGradient(listOf(pal.onBg, pal.sunk))).border(2.dp, critCol, RoundedCornerShape(22.dp)),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                shown?.toString() ?: "?", fontFamily = Serif, fontWeight = FontWeight.ExtraBold, fontSize = 64.sp,
                color = when { rolling -> pal.muted; last?.crit == 1 -> pal.gold2; last?.crit == -1 -> pal.red; else -> pal.text },
                modifier = Modifier.rotate(if (rolling) spin.value else 0f).graphicsLayer { scaleX = pop.value; scaleY = pop.value }
            )
            val l = last
            if (!rolling && l != null) {
                Text(l.label, fontSize = 13.sp, color = pal.muted)
                if (l.crit != 0) Text(if (l.crit == 1) "КРИТ! Натуральная 20" else "Провал: натуральная 1", fontWeight = FontWeight.Bold, color = if (l.crit == 1) pal.gold2 else pal.red, fontSize = 13.sp)
            }
        }
    }
    last?.let { if (!rolling) Text(it.detail, Modifier.fillMaxWidth().padding(top = 6.dp), fontSize = 12.5.sp, color = pal.muted, textAlign = TextAlign.Center) }
    Spacer(Modifier.height(14.dp))
    // Набор костей
    Caps("Нажми — добавить в бросок · долгое нажатие — бросить сразу", Modifier.padding(bottom = 8.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        DICE.forEach { s ->
            val n = pool[s] ?: 0
            val bg by animateColorAsState(if (n > 0) pal.onBg else pal.panel2, label = "die")
            Box(
                Modifier.width(74.dp).height(62.dp).press(onLong = { roll(s) }) { pool[s] = minOf(20, n + 1) }
                    .clip(RoundedCornerShape(16.dp)).background(bg).border(1.5.dp, if (n > 0) pal.gold else pal.line, RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("к$s", fontFamily = Serif, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = if (n > 0) pal.gold2 else pal.text)
                    AnimatedVisibility(n > 0, enter = scaleIn() + fadeIn()) { Text("×$n", fontSize = 12.sp, color = pal.gold2, fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Модификатор", Modifier.weight(1f), color = pal.text)
        Stepper(mod, minW = 40.dp, fmt = { sg(it) }, onMinus = { mod -= 1 }, onPlus = { mod += 1 })
    }
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Tag("обычный", mode.isEmpty(), color = pal.gold, onBg = pal.onBg, onFg = pal.gold2) { mode = "" }
        Tag("преимущество", mode == "adv", color = pal.green, onBg = pal.greenBg, onFg = pal.greenTx) { mode = "adv" }
        Tag("помеха", mode == "dis", color = pal.red, onBg = pal.redBg, onFg = pal.redTx) { mode = "dis" }
    }
    if (mode.isNotEmpty()) Hint("Преимущество и помеха — для одного к20.", Modifier.padding(top = 4.dp))
    Spacer(Modifier.height(14.dp))
    Btn("Бросить  ${label()}", Modifier.fillMaxWidth(), gold = true) { roll() }
    if (vm.rolls.isNotEmpty()) {
        Spacer(Modifier.height(16.dp))
        Caps("История", Modifier.padding(bottom = 6.dp))
        vm.rolls.take(12).forEach { r ->
            Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.width(54.dp).clip(RoundedCornerShape(10.dp)).background(when (r.crit) { 1 -> pal.onBg; -1 -> pal.redBg; else -> pal.panel2 }).padding(vertical = 5.dp), contentAlignment = Alignment.Center) {
                    Text("${r.total}", fontFamily = Serif, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = when (r.crit) { 1 -> pal.gold2; -1 -> pal.redTx; else -> pal.text })
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(r.label, fontWeight = FontWeight.SemiBold, color = pal.text, fontSize = 13.5.sp)
                    Text(r.detail, fontSize = 11.5.sp, color = pal.muted, maxLines = 1)
                }
                Text(fmtTime(r.t), fontSize = 11.5.sp, color = pal.muted)
            }
        }
    }
}

@Suppress("unused") private val unusedColor = Color.Unspecified

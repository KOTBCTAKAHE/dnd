package com.kotbctakahe.dndsheet

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/**
 * Что бросать. dice: (сколько, граней). d20 — бросок к20 (проверка/спасбросок/попадание), тогда работают преимущество и помеха.
 * next — бросок, который предлагается следом (урон после попадания).
 */
data class RollSpec(
    val label: String, val dice: List<Pair<Int, Int>>, val mod: Int, val d20: Boolean,
    val mode: String = "", val crit: Boolean = false, val next: RollSpec? = null,
)

fun d20Spec(label: String, mod: Int, next: RollSpec? = null) = RollSpec(label, listOf(1 to 20), mod, true, next = next)

/** «1к12+3 рубящий», «2d6 + 1к4 - 1». Текст в скобках не учитывается. */
fun parseDice(s: String): Pair<List<Pair<Int, Int>>, Int>? {
    val t = s.replace(Regex("\\([^)]*\\)"), " ").replace('−', '-').replace('–', '-')
    val re = Regex("(\\d*)\\s*[кkdдКKDД]\\s*(\\d+)")
    val dice = re.findAll(t).mapNotNull { m -> val sides = m.groupValues[2].toIntOrNull() ?: return@mapNotNull null; (m.groupValues[1].toIntOrNull() ?: 1).coerceIn(1, 50) to sides.coerceIn(2, 1000) }.toList()
    val rest = re.replace(t, " ")
    val mod = Regex("([+-])\\s*(\\d+)").findAll(rest).sumOf { (if (it.groupValues[1] == "-") -1 else 1) * (it.groupValues[2].toIntOrNull() ?: 0) }
    if (dice.isEmpty() && mod == 0) return null
    return dice to mod
}
fun parseBonus(s: String): Int = Regex("[+\\-−]?\\s?\\d+").find(s)?.value?.replace("−", "-")?.replace(" ", "")?.toIntOrNull() ?: 0

fun attackSpecs(name: String, bonus: String, damage: String): Pair<RollSpec, RollSpec?> {
    val dmg = parseDice(damage)?.let { (dc, m) -> RollSpec("$name: урон", dc, m, false) }
    return d20Spec("$name: попадание", parseBonus(bonus), dmg) to dmg
}

fun execute(spec: RollSpec): Roll {
    val det = mutableListOf<String>(); var total = spec.mod; var crit = 0
    if (spec.d20) {
        val a = d(20)
        val pick = if (spec.mode.isNotEmpty()) { val b = d(20); val p = if (spec.mode == "adv") maxOf(a, b) else minOf(a, b); det += "к20: $a и $b → $p"; p } else { det += "к20: $a"; a }
        total += pick; crit = if (pick == 20) 1 else if (pick == 1) -1 else 0
    } else spec.dice.forEach { (n, s) ->
        val cnt = if (spec.crit) n * 2 else n
        val vs = List(cnt) { d(s) }; total += vs.sum()
        det += "${cnt}к$s: " + vs.joinToString(", ")
    }
    if (spec.mod != 0) det += "модификатор ${sg(spec.mod)}"
    val suffix = when { spec.mode == "adv" -> " · преимущество"; spec.mode == "dis" -> " · помеха"; spec.crit -> " · КРИТ ×2"; else -> "" }
    return Roll(spec.label + suffix, if (spec.d20) total else maxOf(0, total), det.joinToString(" · "), crit)
}

/** Карточка результата сверху экрана. */
@Composable
fun BoxScope.RollOverlay(vm: AppVM) {
    val pal = LocalPal.current
    val haptic = LocalHapticFeedback.current
    val r = vm.lastRoll
    val spec = vm.lastSpec
    var shown by remember { mutableIntStateOf(0) }
    val pop = remember { Animatable(1f) }
    LaunchedEffect(r?.t) {
        if (r == null) return@LaunchedEffect
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        repeat(8) { shown = (1..maxOf(2, r.total + 6)).random(); delay(35) }
        shown = r.total
        if (r.crit != 0) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        pop.snapTo(1.3f); pop.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMediumLow))
        delay(if (spec?.next != null) 9000 else 6000)
        vm.lastRoll = null
    }
    AnimatedVisibility(
        r != null, Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp),
        enter = slideInVertically { -it } + fadeIn(), exit = slideOutVertically { -it } + fadeOut()
    ) {
        val rr = r ?: vm.rolls.firstOrNull() ?: return@AnimatedVisibility
        val col = when (rr.crit) { 1 -> pal.gold; -1 -> pal.red; else -> pal.line }
        Column(
            Modifier.fillMaxWidth().shadow(14.dp, RoundedCornerShape(20.dp)).clip(RoundedCornerShape(20.dp))
                .background(Brush.linearGradient(listOf(pal.hpTop, pal.panel))).border(2.dp, col, RoundedCornerShape(20.dp))
                .clickable { vm.lastRoll = null }.padding(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.widthIn(min = 70.dp).clip(RoundedCornerShape(14.dp)).background(when (rr.crit) { 1 -> pal.onBg; -1 -> pal.redBg; else -> pal.sunk }).padding(horizontal = 10.dp, vertical = 6.dp), contentAlignment = Alignment.Center) {
                    Text("$shown", fontFamily = Serif, fontWeight = FontWeight.ExtraBold, fontSize = 36.sp,
                        color = when (rr.crit) { 1 -> pal.gold2; -1 -> pal.redTx; else -> pal.text }, modifier = Modifier.graphicsLayer { scaleX = pop.value; scaleY = pop.value })
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(rr.label, fontWeight = FontWeight.Bold, color = pal.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(rr.detail, fontSize = 12.sp, color = pal.muted, maxLines = 2)
                    if (rr.crit == 1) Text("Натуральная 20!", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = pal.gold2)
                    if (rr.crit == -1) Text("Натуральная 1", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = pal.red)
                }
            }
            if (spec != null) {
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (spec.d20) {
                        Btn("▲ Преим.", Modifier.weight(1f), small = true, bg = pal.greenBg, fg = pal.greenTx, border = pal.green) { vm.roll(spec.copy(mode = "adv")) }
                        Btn("▼ Помеха", Modifier.weight(1f), small = true, bg = pal.redBg, fg = pal.redTx, border = pal.red) { vm.roll(spec.copy(mode = "dis")) }
                    } else Btn("↻ Ещё раз", Modifier.weight(1f), small = true) { vm.roll(spec) }
                    spec.next?.let { nx ->
                        val crit = rr.crit == 1
                        Btn(if (crit) "💥 Крит-урон" else "💥 Урон", Modifier.weight(1.2f), small = true, gold = true) { vm.roll(nx.copy(crit = crit)) }
                    }
                }
            }
        }
    }
}

@file:OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)

package com.kotbctakahe.dndsheet

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Хиты участника: у персонажей группы берутся из их листа. */
private fun hpOf(vm: AppVM, cb: Combatant): Triple<Int, Int, Int> {
    val ch = vm.chars.firstOrNull { it.id == cb.charId }
    return if (ch != null) Triple(ch.hp.current, ch.hp.max, ch.hp.temp) else Triple(cb.hp, cb.maxHp, 0)
}

@Composable
fun GmScreen(vm: AppVM) {
    val pal = LocalPal.current
    val ui = LocalUi.current
    BackHandler { vm.gmOpen = false }
    val g = vm.gm
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).press { vm.gmOpen = false }.clip(RoundedCornerShape(12.dp)).background(pal.panel).border(1.dp, pal.line, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад", tint = pal.text)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Title("👑 Режим мастера", size = 20.sp)
                Text(if (g.round > 0) "Бой · раунд ${g.round}" else "Группа и инициатива", fontSize = 12.5.sp, color = pal.muted)
            }
            Sq("🎲", size = 40.dp, fontSize = 18.sp) { ui.open(Sh.Dice) }
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 60.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item("party_h") { Title("Группа", size = 17.sp) }
            item("party") {
                if (vm.chars.isEmpty()) Hint("Персонажей нет — добавь их на главном экране.")
                else LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(vm.chars, key = { it.id }) { c ->
                        Column(
                            Modifier.width(150.dp).press { ui.open(Sh.HpPadFor(c.id)) }.clip(RoundedCornerShape(16.dp))
                                .background(Brush.linearGradient(listOf(pal.hpTop, pal.panel))).border(1.dp, pal.line, RoundedCornerShape(16.dp)).padding(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Avatar(c, 30.dp)
                                Spacer(Modifier.width(8.dp))
                                Text(c.name, fontWeight = FontWeight.Bold, color = pal.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.Bottom) {
                                Rolling(c.hp.current, TextStyle(fontFamily = Serif, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp, color = pal.text))
                                Text(" /${c.hp.max}" + if (c.hp.temp > 0) " 🛡${c.hp.temp}" else "", fontSize = 13.sp, color = pal.muted, modifier = Modifier.padding(bottom = 3.dp))
                            }
                            HpBar(c, 6.dp)
                            Spacer(Modifier.height(6.dp))
                            Text("КД ${c.ac} · Вн ${c.passive} · Иниц ${sg(c.init)}", fontSize = 11.5.sp, color = pal.muted)
                            if (c.conditions.isNotEmpty() || c.hp.current == 0) Text(
                                (if (c.hp.current == 0) "☠ при смерти  " else "") + c.conditions.joinToString { CONDN[it] ?: it },
                                fontSize = 11.5.sp, color = pal.condTx, maxLines = 2
                            )
                        }
                    }
                }
            }
            item("init_h") {
                Panel(Modifier.fillMaxWidth(), brush = Brush.linearGradient(listOf(pal.hpTop, pal.panel)), border = if (g.round > 0) pal.gold else pal.line, radius = 18.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Caps("Инициатива")
                            Rolling(g.round, TextStyle(fontFamily = Serif, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp, color = pal.text), fmt = { if (it == 0) "Не начат" else "Раунд $it" })
                        }
                        if (g.list.isNotEmpty()) Btn(if (g.round == 0) "⚔ Начать" else "▶ Следующий", gold = true) { vm.gmNext() }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Btn("＋ Монстр", Modifier.weight(1f), small = true) { ui.open(Sh.GmAdd) }
                        Btn("＋ Группа 🎲", Modifier.weight(1f), small = true) { vm.gmAddParty() }
                    }
                    if (g.list.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Btn("Конец боя (убрать монстров)", Modifier.fillMaxWidth(), small = true) { ui.open(Sh.Confirm("Закончить бой? Монстры уберутся, группа останется.") { vm.gmEnd() }) }
                    }
                }
            }
            if (g.list.isEmpty()) item("empty") { Hint("Добавь монстров и группу — инициатива бросится сама, её можно поправить. Нажми на участника, чтобы нанести урон или изменить.") }
            items(g.list, key = { it.id }) { cb -> CombatantRow(vm, cb, cb.id == g.turnId, Modifier.animateItem()) }
        }
    }
}

@Composable
private fun CombatantRow(vm: AppVM, cb: Combatant, current: Boolean, modifier: Modifier) {
    val pal = LocalPal.current
    val ui = LocalUi.current
    val (hp, max, temp) = hpOf(vm, cb)
    val dead = max > 0 && hp == 0
    val bd by animateColorAsState(if (current) pal.gold else pal.line, tween(300), label = "cur")
    val a by animateFloatAsState(if (dead) 0.5f else 1f, label = "dead")
    val frac by animateFloatAsState(if (max > 0) hp.toFloat() / max else 0f, tween(400), label = "cbhp")
    val pc = cb.charId.isNotEmpty()
    Row(
        modifier.fillMaxWidth().alpha(a).press { ui.open(Sh.GmEdit(cb.id)) }.clip(RoundedCornerShape(14.dp))
            .background(if (current) pal.onBg else pal.panel).border(if (current) 2.dp else 1.dp, bd, RoundedCornerShape(14.dp)).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.widthIn(min = 42.dp).clip(RoundedCornerShape(10.dp)).background(pal.panel2).border(1.dp, pal.line, RoundedCornerShape(10.dp)).padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
            Text("${cb.init}", fontFamily = Serif, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = if (current) pal.gold2 else pal.text)
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (current) Text("▶ ", color = pal.gold2, fontWeight = FontWeight.Bold)
                Text(cb.name + (if (dead) " ☠" else ""), fontWeight = FontWeight.Bold, color = pal.text, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    textDecoration = if (dead) TextDecoration.LineThrough else null, modifier = Modifier.weight(1f, fill = false))
                Spacer(Modifier.width(6.dp))
                Chip(if (pc) "игрок" else "КД ${cb.ac}", color = if (pc) pal.blue else pal.line, small = true)
            }
            Spacer(Modifier.height(5.dp))
            if (max > 0) Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { ProgressLine(frac, when { frac > .5f -> pal.green; frac > .25f -> androidx.compose.ui.graphics.Color(0xFFD9A43A); else -> pal.red }) }
                Spacer(Modifier.width(8.dp))
                Text("$hp/$max" + if (temp > 0) " +$temp" else "", fontSize = 12.5.sp, color = pal.muted)
            }
            val conds = if (pc) vm.chars.firstOrNull { it.id == cb.charId }?.conditions ?: emptyList() else cb.conditions
            if (conds.isNotEmpty()) Text(conds.joinToString { CONDN[it] ?: it }, fontSize = 11.5.sp, color = pal.condTx)
        }
        Spacer(Modifier.width(8.dp))
        Sq("−", size = 36.dp, color = pal.minus) { vm.gmHp(cb.id, -1) }
        Spacer(Modifier.width(6.dp))
        Sq("+", size = 36.dp, color = pal.plus) { vm.gmHp(cb.id, 1) }
    }
}

/** Лист участника: урон/лечение с клавиатуры, инициатива, состояния. */
@Composable
fun GmEditSheet(vm: AppVM, id: String) {
    val pal = LocalPal.current
    val ui = LocalUi.current
    val cb = vm.gm.list.firstOrNull { it.id == id } ?: run { Hint("Участник удалён"); return }
    val pc = cb.charId.isNotEmpty()
    val (hp, max, _) = hpOf(vm, cb)
    var num by remember { mutableStateOf("") }
    val n = num.toIntOrNull() ?: 0
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Title(cb.name, size = 22.sp)
            Text(if (pc) "Персонаж группы — урон пишется в его лист" else "КД ${cb.ac}", fontSize = 12.5.sp, color = pal.muted)
        }
        Text("$hp/$max", fontFamily = Serif, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, color = pal.text)
    }
    Spacer(Modifier.height(12.dp))
    Box(Modifier.fillMaxWidth().height(60.dp).clip(RoundedCornerShape(14.dp)).background(pal.sunk).border(1.dp, pal.line, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
        Text(if (n == 0) "0" else "$n", fontFamily = Serif, fontWeight = FontWeight.ExtraBold, fontSize = 36.sp, color = if (n == 0) pal.muted else pal.text)
    }
    Spacer(Modifier.height(8.dp))
    listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "C", "0", "⌫").chunked(3).forEach { row ->
        Row(Modifier.padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            row.forEach { k ->
                Box(Modifier.weight(1f).height(46.dp).press { num = when (k) { "C" -> ""; "⌫" -> num.dropLast(1); else -> (num + k).trimStart('0').take(4) } }
                    .clip(RoundedCornerShape(12.dp)).background(pal.panel2).border(1.dp, pal.line, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                    Text(k, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = if (k == "C" || k == "⌫") pal.muted else pal.text, textAlign = TextAlign.Center)
                }
            }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Btn("Урон", Modifier.weight(1f), bg = pal.redBg, fg = pal.redTx, border = pal.red, enabled = n > 0) { vm.gmHp(id, -n); num = "" }
        Btn("Лечение", Modifier.weight(1f), bg = pal.greenBg, fg = pal.greenTx, border = pal.green, enabled = n > 0) { vm.gmHp(id, n); num = "" }
    }
    Spacer(Modifier.height(14.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Инициатива", Modifier.weight(1f), color = pal.text)
        Stepper(cb.init, minW = 36.dp, onMinus = { vm.gmUpdate(id) { it.copy(init = it.init - 1) } }, onPlus = { vm.gmUpdate(id) { it.copy(init = it.init + 1) } })
    }
    if (!pc) {
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("КД", Modifier.weight(1f), color = pal.text)
            Stepper(cb.ac, minW = 36.dp, onMinus = { vm.gmUpdate(id) { it.copy(ac = it.ac - 1) } }, onPlus = { vm.gmUpdate(id) { it.copy(ac = it.ac + 1) } })
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Макс. хиты", Modifier.weight(1f), color = pal.text)
            Stepper(cb.maxHp, minW = 40.dp, onMinus = { vm.gmUpdate(id) { it.copy(maxHp = maxOf(1, it.maxHp - 1), hp = minOf(it.hp, maxOf(1, it.maxHp - 1))) } }, onPlus = { vm.gmUpdate(id) { it.copy(maxHp = it.maxHp + 1) } })
        }
        Spacer(Modifier.height(10.dp))
        Caps("Состояния", Modifier.padding(bottom = 6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            CONDS.forEach { cd -> Tag(cd.name, cd.id in cb.conditions) { vm.gmUpdate(id) { x -> x.copy(conditions = if (cd.id in x.conditions) x.conditions - cd.id else x.conditions + cd.id) } } }
        }
        Spacer(Modifier.height(10.dp))
        Field("Заметка", cb.note) { v -> vm.gmUpdate(id) { it.copy(note = v) } }
    } else {
        Spacer(Modifier.height(10.dp))
        Btn("Открыть лист персонажа", Modifier.fillMaxWidth(), small = true) { ui.close(); vm.gmOpen = false; vm.open(cb.charId) }
    }
    Spacer(Modifier.height(14.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Btn("Убрать из боя", Modifier.weight(1f), bg = pal.redBg, fg = pal.redTx, border = pal.red) { vm.gmRemove(id); ui.close() }
        Btn("Готово", Modifier.weight(1f), gold = true, onClick = ui.close)
    }
}

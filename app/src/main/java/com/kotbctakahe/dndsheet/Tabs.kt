@file:OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)

package com.kotbctakahe.dndsheet

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
private fun TabList(content: LazyListScope.() -> Unit) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content
    )
}

@Composable
private fun SecHead(title: String, modifier: Modifier = Modifier, right: @Composable (() -> Unit)? = null) {
    Row(modifier.fillMaxWidth().padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Title(title, Modifier.weight(1f), size = 17.sp)
        right?.invoke()
    }
}

private fun typeColor(pal: Pal, t: String) = when (t) { "action" -> pal.red; "bonus" -> pal.gold; "reaction" -> pal.blue; else -> pal.violet }
private fun typeText(pal: Pal, t: String) = when (t) { "action" -> pal.minus; "bonus" -> pal.gold2; "reaction" -> pal.tempTx; else -> pal.violet }

/* =================== ⚡ ХОД =================== */
@Composable
fun TurnTab(vm: AppVM, c: Character) {
    val pal = LocalPal.current
    val ui = LocalUi.current
    val haptic = LocalHapticFeedback.current
    TabList {
        item("combat") {
            Panel(Modifier.fillMaxWidth().animateContentSize(), brush = Brush.linearGradient(listOf(pal.hpTop, pal.panel)), border = pal.gold, radius = 20.dp, padding = 14.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Caps(if (c.round > 0) "Бой идёт" else "Вне боя")
                        if (c.round > 0) Rolling(c.round, TextStyle(fontFamily = Serif, fontWeight = FontWeight.ExtraBold, fontSize = 30.sp, color = pal.text), fmt = { "Раунд $it" })
                        else Text("—", fontFamily = Serif, fontWeight = FontWeight.ExtraBold, fontSize = 30.sp, color = pal.text)
                    }
                    if (c.round > 0) Btn("▶ Следующий ход", gold = true) { haptic.performHapticFeedback(HapticFeedbackType.LongPress); vm.nextTurn() }
                    else Btn("⚔ Начать бой", gold = true) { vm.startCombat() }
                }
                c.effects.forEachIndexed { i, e ->
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text((if (e.conc) "◎ " else "") + e.name, fontWeight = FontWeight.Bold, color = pal.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(5.dp))
                            ProgressLine(e.rounds.toFloat() / e.max, if (e.conc) pal.violet else pal.gold)
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(rounds(e.rounds), fontFamily = Serif, fontWeight = FontWeight.Bold, color = pal.text)
                        Spacer(Modifier.width(8.dp))
                        Sq("−", size = 32.dp, fontSize = 16.sp) { vm.edit { x -> val ee = x.effects[i].copy(rounds = x.effects[i].rounds - 1); x.copy(effects = if (ee.rounds <= 0) x.effects.dropAt(i) else x.effects.setAt(i, ee)) } }
                        Spacer(Modifier.width(6.dp))
                        Sq("+", size = 32.dp, fontSize = 16.sp) { vm.edit { x -> x.copy(effects = x.effects.mapAt(i) { it.copy(rounds = it.rounds + 1, max = maxOf(it.max, it.rounds + 1)) }) } }
                        Spacer(Modifier.width(6.dp))
                        Sq("✕", size = 32.dp, color = pal.red, fontSize = 14.sp) { vm.edit { x -> x.copy(effects = x.effects.dropAt(i)) } }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Btn("＋ Эффект", Modifier.weight(1f), small = true) { ui.open(Sh.Form("effect", null)) }
                    if (c.round > 0 || c.effects.isNotEmpty()) Btn("Конец боя", Modifier.weight(1f), small = true) { ui.open(Sh.Confirm("Закончить бой? Раунды и эффекты сбросятся.") { vm.endCombat() }) }
                }
            }
        }
        item("econ") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("action" to "Действие", "bonus" to "Бонусное", "reaction" to "Реакция").forEach { (k, n) ->
                    val used = when (k) { "action" -> c.turn.action; "bonus" -> c.turn.bonus; else -> c.turn.reaction }
                    val a by animateFloatAsState(if (used) 0.42f else 1f, label = "econA")
                    val col = typeColor(pal, k)
                    Column(
                        Modifier.weight(1f).alpha(a).press {
                            vm.edit(undo = false) { x -> x.copy(turn = when (k) { "action" -> x.turn.copy(action = !used); "bonus" -> x.turn.copy(bonus = !used); else -> x.turn.copy(reaction = !used) }) }
                        }.clip(RoundedCornerShape(13.dp)).background(col.copy(alpha = 0.13f)).border(1.5.dp, col, RoundedCornerShape(13.dp)).padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(n, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = typeText(pal, k), textDecoration = if (used) TextDecoration.LineThrough else null)
                        Text(if (used) "потрачено" else "доступно", fontSize = 11.sp, color = typeText(pal, k).copy(alpha = 0.8f))
                    }
                }
            }
        }
        ATYPES.forEach { (t, title) ->
            val list = c.actions.withIndex().filter { it.value.type == t }
            val std = when (t) { "action" -> STD_ACTION; "reaction" -> STD_REACTION; else -> emptyList() }
            if (list.isEmpty() && std.isEmpty() && !(t == "action" && c.attacks.isNotEmpty())) return@forEach
            item("h_$t") {
                Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(typeColor(pal, t)))
                    Spacer(Modifier.width(8.dp))
                    Title(title, size = 16.sp)
                }
            }
            if (t == "action" && c.attacks.isNotEmpty()) item("atk") {
                Panel(Modifier.fillMaxWidth(), bg = pal.panel2, padding = 8.dp, radius = 14.dp) {
                    c.attacks.forEachIndexed { i, a ->
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { ui.open(Sh.Form("attack", i)) }.padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.widthIn(min = 46.dp).clip(RoundedCornerShape(10.dp)).background(pal.panel).border(1.dp, pal.line, RoundedCornerShape(10.dp)).padding(horizontal = 6.dp, vertical = 5.dp), contentAlignment = Alignment.Center) {
                                Text(a.bonus.ifBlank { "—" }, fontFamily = Serif, fontWeight = FontWeight.ExtraBold, color = pal.gold2, fontSize = 16.sp)
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(a.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = pal.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(a.damage, fontSize = 13.sp, color = pal.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
            list.forEach { (i, a) -> item("a_$i") { ActionCard(vm, c, i, a, Modifier.animateItem()) } }
            if (std.isNotEmpty()) item("std_$t") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    std.forEach { (n, d) ->
                        Box(Modifier.press { ui.open(Sh.Info(n, d, if (t == "action") "action" else "reaction")) }.clip(RoundedCornerShape(50)).border(1.dp, pal.line, RoundedCornerShape(50)).padding(horizontal = 11.dp, vertical = 6.dp)) {
                            Text(n, fontSize = 12.5.sp, color = pal.muted)
                        }
                    }
                }
            }
        }
        item("add") {
            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Btn("＋ Своё действие", Modifier.weight(1f)) { ui.open(Sh.Act(null)) }
                Btn("✦ Из умений", Modifier.weight(1f)) { vm.autoAddActions() }
            }
            Hint("Нажми на карточку — откроется описание, ✎ — правка. «Исп.» тратит заряд, отмечает действие, даёт временные хиты и запускает таймер эффекта.", Modifier.padding(top = 8.dp))
        }
    }
}

@Composable
private fun ActionCard(vm: AppVM, c: Character, i: Int, a: Action, modifier: Modifier) {
    val pal = LocalPal.current
    val ui = LocalUi.current
    val haptic = LocalHapticFeedback.current
    var open by remember { mutableStateOf(false) }
    val r = c.resIdx(a.res)?.let { c.resources[it] }
    val empty = r != null && r.used >= r.max
    val col = typeColor(pal, a.type)
    Row(modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(pal.panel2).border(1.dp, pal.line, RoundedCornerShape(14.dp))) {
        Box(Modifier.width(5.dp).fillMaxHeight().background(col))
        Column(Modifier.weight(1f).clickable { open = !open }.padding(12.dp).animateContentSize()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(a.name, Modifier.weight(1f), fontWeight = FontWeight.Bold, color = pal.text, fontSize = 15.sp)
                Text("✎", Modifier.clip(CircleShape).clickable { ui.open(Sh.Act(i)) }.padding(horizontal = 6.dp), color = pal.muted, fontSize = 15.sp)
            }
            if (a.text.isNotBlank()) Text(a.text, fontSize = 13.sp, color = pal.muted, maxLines = if (open) 50 else 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
            if (a.dur > 0 || a.conc || a.temp > 0) FlowRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (a.dur > 0) Chip("⏳ ${rounds(a.dur)}", small = true)
                if (a.conc) Chip("◎ концентрация", color = pal.violet, small = true)
                if (a.temp > 0) Chip("🛡 +${a.temp}", color = pal.blue, fg = pal.tempTx, small = true)
            }
        }
        Column(
            Modifier.align(Alignment.CenterVertically).padding(end = 10.dp).widthIn(min = 70.dp).alpha(if (empty) 0.35f else 1f)
                .press(enabled = !empty) { haptic.performHapticFeedback(HapticFeedbackType.LongPress); vm.useAction(i) }
                .clip(RoundedCornerShape(12.dp)).background(pal.panel).border(1.5.dp, col, RoundedCornerShape(12.dp)).padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(if (empty) "Нет" else "Исп.", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = typeText(pal, a.type))
            if (r != null) Rolling(r.max - r.used, TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = typeText(pal, a.type)), fmt = { "$it/${r.max}" })
        }
    }
}

/* =================== ОСНОВНОЕ =================== */
@Composable
fun MainTab(vm: AppVM, c: Character) {
    val pal = LocalPal.current
    val numStyle = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 21.sp)
    TabList {
        item("stats") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatBox("КД", Modifier.weight(1f)) { NumInline(c.ac, Modifier.fillMaxWidth(), numStyle) { v -> vm.edit(undo = false) { it.copy(ac = v) } } }
                    StatBox("Инициатива", Modifier.weight(1f)) { Text(sg(c.init), style = numStyle, color = pal.text) }
                    StatBox("Скорость", Modifier.weight(1f)) { NumInline(c.speed, Modifier.fillMaxWidth(), numStyle) { v -> vm.edit(undo = false) { it.copy(speed = v) } } }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatBox("Мастерство", Modifier.weight(1f)) { Text(sg(c.pb), style = numStyle, color = pal.text) }
                    StatBox("Пасс. внимат.", Modifier.weight(1f)) { Text("${c.passive}", style = numStyle, color = pal.text) }
                    StatBox("Спасброски", Modifier.weight(1f)) { Text(c.saves.joinToString(" ") { ABN[it]?.short ?: it }.ifBlank { "—" }, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = pal.text, maxLines = 1) }
                }
            }
        }
        item("insp") { InspirationCard(vm, c) }
        item("abil") {
            Panel(Modifier.fillMaxWidth()) {
                SecHead("Характеристики")
                ABIL.chunked(3).forEach { row ->
                    Row(Modifier.padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { ab -> AbilityCard(vm, c, ab, Modifier.weight(1f)) }
                    }
                }
                Hint("Кружок «Спас» включает владение спасброском.")
            }
        }
        item("skills") {
            Panel(Modifier.fillMaxWidth()) {
                SecHead("Навыки")
                SKILLS.forEach { s ->
                    val p = c.skills[s.id] ?: 0
                    val nameCol by animateColorAsState(if (p > 0) pal.gold2 else pal.text, label = "skc")
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable {
                            vm.edit { x -> val n = ((x.skills[s.id] ?: 0) + 1) % 3; x.copy(skills = if (n == 0) x.skills - s.id else x.skills + (s.id to n)) }
                        }.padding(vertical = 9.dp, horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Dot(p == 1, expert = p == 2)
                        Spacer(Modifier.width(12.dp))
                        Text(s.name, Modifier.weight(1f), color = nameCol, fontWeight = if (p > 0) FontWeight.SemiBold else FontWeight.Normal)
                        Text(ABN[s.ab]?.short ?: "", fontSize = 11.sp, color = pal.muted, modifier = Modifier.width(34.dp))
                        Rolling(c.skillB(s.id), TextStyle(fontFamily = Serif, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = pal.text), Modifier.widthIn(min = 36.dp), fmt = { sg(it) })
                    }
                }
                Hint("Нажми на навык: нет → владение → компетентность.")
            }
        }
    }
}

@Composable
private fun StatBox(label: String, modifier: Modifier, content: @Composable () -> Unit) {
    Panel(modifier, radius = 13.dp, padding = 8.dp) {
        Caps(label, Modifier.fillMaxWidth().padding(bottom = 2.dp))
        Box(Modifier.fillMaxWidth().height(30.dp), contentAlignment = Alignment.Center) { content() }
    }
}

@Composable
private fun InspirationCard(vm: AppVM, c: Character) {
    val pal = LocalPal.current
    val on = c.inspiration > 0
    val bg by animateColorAsState(if (on) pal.onBg else pal.panel, label = "inspbg")
    val bd by animateColorAsState(if (on) pal.gold else pal.line, label = "inspbd")
    Panel(Modifier.fillMaxWidth(), bg = bg, border = bd, padding = 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Caps("Героическое вдохновение", color = if (on) pal.gold2 else pal.muted)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (c.inspiration == 0) Text("нет", color = pal.muted, fontSize = 15.sp)
                    val shown = minOf(c.inspiration, 8)
                    for (k in 0 until shown) Star(pal.gold)
                    if (c.inspiration > 8) Text("×${c.inspiration}", color = pal.gold2, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 4.dp))
                }
            }
            Sq("−") { vm.edit { it.copy(inspiration = maxOf(0, it.inspiration - 1)) } }
            Spacer(Modifier.width(8.dp))
            Box(Modifier.widthIn(min = 30.dp), contentAlignment = Alignment.Center) {
                Rolling(c.inspiration, TextStyle(fontFamily = Serif, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = pal.text))
            }
            Spacer(Modifier.width(8.dp))
            Sq("+", color = pal.gold2) { vm.edit { it.copy(inspiration = minOf(99, it.inspiration + 1)) } }
        }
    }
}

@Composable
private fun Star(color: Color) {
    val vis = remember { androidx.compose.animation.core.MutableTransitionState(false) }.apply { targetState = true }
    AnimatedVisibility(vis, enter = scaleIn(spring(dampingRatio = 0.35f, stiffness = 400f)) + fadeIn(), exit = scaleOut() + fadeOut()) {
        Text("★", color = color, fontSize = 22.sp)
    }
}

@Composable
private fun AbilityCard(vm: AppVM, c: Character, ab: Ab, modifier: Modifier) {
    val pal = LocalPal.current
    val prof = ab.id in c.saves
    Column(
        modifier.clip(RoundedCornerShape(14.dp)).background(pal.panel2).border(1.dp, pal.line, RoundedCornerShape(14.dp)).padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(ab.short, fontSize = 11.sp, letterSpacing = 1.sp, color = pal.muted, fontWeight = FontWeight.Bold)
        Rolling(c.m(ab.id), TextStyle(fontFamily = Serif, fontWeight = FontWeight.ExtraBold, fontSize = 28.sp, color = pal.gold2), fmt = { sg(it) })
        Row(verticalAlignment = Alignment.CenterVertically) {
            Sq("−", size = 28.dp, fontSize = 15.sp) { vm.edit { x -> x.copy(abilities = x.abilities + (ab.id to maxOf(1, x.score(ab.id) - 1))) } }
            NumInline(c.score(ab.id), Modifier.width(40.dp), TextStyle(fontWeight = FontWeight.Bold, fontSize = 16.sp)) { v -> vm.edit(undo = false) { x -> x.copy(abilities = x.abilities + (ab.id to v.coerceIn(1, 30))) } }
            Sq("+", size = 28.dp, fontSize = 15.sp) { vm.edit { x -> x.copy(abilities = x.abilities + (ab.id to minOf(30, x.score(ab.id) + 1))) } }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            Modifier.clip(RoundedCornerShape(8.dp)).clickable { vm.edit { x -> x.copy(saves = if (ab.id in x.saves) x.saves - ab.id else x.saves + ab.id) } }.padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Dot(prof, size = 13.dp)
            Spacer(Modifier.width(6.dp))
            Text("Спас ${sg(c.saveB(ab.id))}", fontSize = 12.sp, color = if (prof) pal.gold2 else pal.text)
        }
    }
}

/* =================== БОЙ =================== */
@Composable
fun CombatTab(vm: AppVM, c: Character) {
    val pal = LocalPal.current
    val ui = LocalUi.current
    TabList {
        item("rest") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Btn("☕ Короткий отдых", Modifier.weight(1f)) { vm.shortRest() }
                Btn("🌙 Длинный отдых", Modifier.weight(1f), gold = true) { ui.open(Sh.Confirm("Длинный отдых? Хиты, ячейки и заряды восстановятся.") { vm.longRest() }) }
            }
        }
        item("atk") {
            Panel(Modifier.fillMaxWidth().animateContentSize()) {
                SecHead("Атаки") { Btn("＋", small = true) { ui.open(Sh.Form("attack", null)) } }
                if (c.attacks.isEmpty()) Text("Атак пока нет", color = pal.muted)
                c.attacks.forEachIndexed { i, a ->
                    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(12.dp)).background(pal.panel2).border(1.dp, pal.line, RoundedCornerShape(12.dp)).clickable { ui.open(Sh.Form("attack", i)) }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.widthIn(min = 50.dp).clip(RoundedCornerShape(10.dp)).background(pal.panel).border(1.dp, pal.line, RoundedCornerShape(10.dp)).padding(horizontal = 6.dp, vertical = 6.dp), contentAlignment = Alignment.Center) {
                            Text(a.bonus.ifBlank { "—" }, fontFamily = Serif, fontWeight = FontWeight.ExtraBold, color = pal.gold2, fontSize = 20.sp)
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(a.name.ifBlank { "Без названия" }, fontWeight = FontWeight.Bold, color = pal.text)
                            Text(a.damage, fontSize = 14.sp, color = pal.text)
                            if (a.notes.isNotBlank()) Text(a.notes, fontSize = 12.5.sp, color = pal.muted)
                        }
                    }
                }
            }
        }
        item("res") {
            Panel(Modifier.fillMaxWidth().animateContentSize()) {
                SecHead("Заряды") { Btn("＋", small = true) { ui.open(Sh.Form("res", null)) } }
                if (c.resources.isEmpty()) Text("Здесь заряды умений: Ярость, Ки и т. п.", color = pal.muted)
                c.resources.forEachIndexed { i, r ->
                    Column(Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(12.dp)).background(pal.panel2).border(1.dp, pal.line, RoundedCornerShape(12.dp)).padding(10.dp)) {
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { ui.open(Sh.Form("res", i)) }, verticalAlignment = Alignment.CenterVertically) {
                            Text(r.name, Modifier.weight(1f), fontWeight = FontWeight.Bold, color = pal.text)
                            Text("${r.max - r.used}/${r.max} · " + when { r.shortRest < 0 -> "кор.: все"; r.shortRest > 0 -> "кор.: +${r.shortRest}"; else -> "дл. отдых" }, fontSize = 12.5.sp, color = pal.muted)
                        }
                        Spacer(Modifier.height(8.dp))
                        if (r.max <= 12) Pips(r.max, r.used, pal.gold) { k -> vm.edit { x -> x.copy(resources = x.resources.mapAt(i) { rr -> val avail = rr.max - rr.used; rr.copy(used = (if (k < avail) rr.used + 1 else rr.used - 1).coerceIn(0, rr.max)) }) } }
                        else Stepper(r.max - r.used, onMinus = { vm.edit { x -> x.copy(resources = x.resources.mapAt(i) { it.copy(used = minOf(it.max, it.used + 1)) }) } }, onPlus = { vm.edit { x -> x.copy(resources = x.resources.mapAt(i) { it.copy(used = maxOf(0, it.used - 1)) }) } })
                        if (r.notes.isNotBlank()) Hint(r.notes, Modifier.padding(top = 6.dp))
                    }
                }
            }
        }
        item("hd") {
            Panel(Modifier.fillMaxWidth()) {
                SecHead("Кости хитов") { Text("${c.hitDice.total}${dieRu(c.hitDice.die)}", color = pal.muted, fontWeight = FontWeight.SemiBold) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Stepper(c.hitDice.total - c.hitDice.used, fmt = { "$it / ${c.hitDice.total}" }, minW = 70.dp,
                        onMinus = { vm.edit { x -> x.copy(hitDice = x.hitDice.copy(used = minOf(x.hitDice.total, x.hitDice.used + 1))) } },
                        onPlus = { vm.edit { x -> x.copy(hitDice = x.hitDice.copy(used = maxOf(0, x.hitDice.used - 1))) } })
                    Spacer(Modifier.width(10.dp))
                    Text("осталось", color = pal.muted, fontSize = 13.sp)
                }
                Hint("Потратил кость на коротком отдыхе — «−», бросок сделай сам и добавь хиты кнопкой «Лечение».", Modifier.padding(top = 8.dp))
            }
        }
        item("cond") {
            Panel(Modifier.fillMaxWidth()) {
                SecHead("Состояния")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CONDS.forEach { cd ->
                        Tag(cd.name, cd.id in c.conditions, onLong = { ui.open(Sh.Info(cd.name, cd.desc)) }) {
                            vm.edit { x -> x.copy(conditions = if (cd.id in x.conditions) x.conditions - cd.id else x.conditions + cd.id) }
                        }
                    }
                }
                Hint("Нажми — включить. Долгое нажатие — что это значит по правилам 2024.", Modifier.padding(top = 8.dp))
                val active = CONDS.filter { it.id in c.conditions }
                active.forEach { cd ->
                    Column(Modifier.padding(top = 8.dp).fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(pal.redBg.copy(alpha = 0.5f)).padding(10.dp)) {
                        Text(cd.name, fontWeight = FontWeight.Bold, color = pal.condTx, fontSize = 13.sp)
                        Text(cd.desc, fontSize = 12.5.sp, color = pal.text)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Истощение", Modifier.weight(1f), color = pal.text)
                    Stepper(c.exhaustion, minW = 36.dp, onMinus = { vm.edit { it.copy(exhaustion = maxOf(0, it.exhaustion - 1)) } }, onPlus = { vm.edit { it.copy(exhaustion = minOf(6, it.exhaustion + 1)) } })
                }
                if (c.exhaustion > 0) Hint("−${c.exhaustion * 2} к броскам к20, −${c.exhaustion * 5} фт. к скорости. На 6 — смерть.", Modifier.padding(top = 6.dp))
            }
        }
    }
}

/* =================== МАГИЯ =================== */
@Composable
fun MagicTab(vm: AppVM, c: Character) {
    val pal = LocalPal.current
    val ui = LocalUi.current
    val sc = c.spellcasting
    TabList {
        item("ab") {
            Panel(Modifier.fillMaxWidth().animateContentSize()) {
                SecHead("Заклинательство")
                Caps("Базовая характеристика", Modifier.padding(bottom = 6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Tag("нет", sc.ability.isBlank(), color = pal.gold, onBg = pal.onBg, onFg = pal.gold2) { vm.edit { it.copy(spellcasting = it.spellcasting.copy(ability = "")) } }
                    ABIL.forEach { a -> Tag(a.full, sc.ability == a.id, color = pal.gold, onBg = pal.onBg, onFg = pal.gold2) { vm.edit { it.copy(spellcasting = it.spellcasting.copy(ability = a.id)) } } }
                }
                if (sc.ability.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatBox("Сл. спасброска", Modifier.weight(1f)) { Text("${8 + c.pb + c.m(sc.ability)}", fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 21.sp, color = pal.text) }
                        StatBox("Бонус атаки", Modifier.weight(1f)) { Text(sg(c.pb + c.m(sc.ability)), fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 21.sp, color = pal.text) }
                    }
                }
            }
        }
        item("slots") {
            Panel(Modifier.fillMaxWidth().animateContentSize()) {
                SecHead("Ячейки") { Btn("Настроить", small = true) { ui.open(Sh.Slots) } }
                val lv = sc.slots.keys.mapNotNull { it.toIntOrNull() }.sorted()
                if (lv.isEmpty()) Text("Ячеек нет", color = pal.muted)
                lv.forEach { l ->
                    val s = sc.slots["$l"] ?: return@forEach
                    Column(Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(12.dp)).background(pal.panel2).border(1.dp, pal.line, RoundedCornerShape(12.dp)).padding(10.dp)) {
                        Row { Text("$l круг", Modifier.weight(1f), fontWeight = FontWeight.Bold, color = pal.text); Text("${s.max - s.used}/${s.max}", color = pal.muted, fontSize = 13.sp) }
                        Spacer(Modifier.height(8.dp))
                        Pips(s.max, s.used, pal.violet) { k ->
                            vm.edit { x -> val cur = x.spellcasting.slots["$l"] ?: return@edit x; val avail = cur.max - cur.used
                                x.copy(spellcasting = x.spellcasting.copy(slots = x.spellcasting.slots + ("$l" to cur.copy(used = (if (k < avail) cur.used + 1 else cur.used - 1).coerceIn(0, cur.max))))) }
                        }
                    }
                }
            }
        }
        item("spells") {
            Panel(Modifier.fillMaxWidth().animateContentSize()) {
                SecHead("Заклинания") { Btn("＋", small = true) { ui.open(Sh.Form("spell", null)) } }
                if (sc.spells.isEmpty()) Text("Заклинаний нет", color = pal.muted)
                sc.spells.withIndex().groupBy { it.value.level }.toSortedMap().forEach { (l, list) ->
                    Caps(if (l == 0) "Заговоры" else "$l круг", Modifier.padding(top = 6.dp, bottom = 6.dp))
                    list.forEach { (i, s) ->
                        Row(Modifier.fillMaxWidth().padding(bottom = 6.dp).clip(RoundedCornerShape(12.dp)).background(pal.panel2).border(1.dp, pal.line, RoundedCornerShape(12.dp)).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.clip(CircleShape).clickable { vm.edit { x -> x.copy(spellcasting = x.spellcasting.copy(spells = x.spellcasting.spells.mapAt(i) { it.copy(prepared = !it.prepared) })) } }.padding(4.dp)) { Dot(s.prepared, size = 20.dp, color = pal.violet) }
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f).clickable { ui.open(Sh.Form("spell", i)) }) {
                                Text(s.name, fontWeight = FontWeight.Bold, color = pal.text)
                                if (s.notes.isNotBlank()) Text(s.notes, fontSize = 12.5.sp, color = pal.muted, maxLines = 3, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
                Hint("Кружок слева — подготовлено.")
            }
        }
    }
}

/* =================== СНАРЯЖЕНИЕ =================== */
@Composable
fun GearTab(vm: AppVM, c: Character) {
    val pal = LocalPal.current
    val ui = LocalUi.current
    TabList {
        item("money") {
            Panel(Modifier.fillMaxWidth()) {
                SecHead("Деньги")
                val coins = listOf(Triple("ММ", Color(0xFFC07A43), c.money.cp), Triple("СМ", Color(0xFFBDBDBD), c.money.sp), Triple("ЭМ", Color(0xFF8FB6C9), c.money.ep), Triple("ЗМ", Color(0xFFE3B54F), c.money.gp), Triple("ПМ", Color(0xFFD8D2E6), c.money.pp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    coins.forEachIndexed { i, (n, col, v) ->
                        Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(pal.panel2).border(1.dp, pal.line, RoundedCornerShape(12.dp)).padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(10.dp).clip(CircleShape).background(col)); Spacer(Modifier.width(4.dp)); Text(n, fontSize = 11.sp, color = pal.muted, fontWeight = FontWeight.Bold) }
                            NumInline(v, Modifier.fillMaxWidth().padding(top = 4.dp), TextStyle(fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 17.sp)) { nv ->
                                vm.edit(undo = false) { x -> x.copy(money = when (i) { 0 -> x.money.copy(cp = nv); 1 -> x.money.copy(sp = nv); 2 -> x.money.copy(ep = nv); 3 -> x.money.copy(gp = nv); else -> x.money.copy(pp = nv) }) }
                            }
                        }
                    }
                }
            }
        }
        item("inv") {
            Panel(Modifier.fillMaxWidth().animateContentSize()) {
                SecHead("Инвентарь") { Btn("＋", small = true) { ui.open(Sh.Form("item", null)) } }
                if (c.inventory.isEmpty()) Text("Пусто", color = pal.muted)
                c.inventory.forEachIndexed { i, it ->
                    Row(Modifier.fillMaxWidth().padding(bottom = 6.dp).clip(RoundedCornerShape(12.dp)).background(pal.panel2).border(1.dp, pal.line, RoundedCornerShape(12.dp)).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Stepper(it.qty, minW = 30.dp,
                            onMinus = { vm.edit { x -> x.copy(inventory = x.inventory.mapAt(i) { q -> q.copy(qty = maxOf(0, q.qty - 1)) }) } },
                            onPlus = { vm.edit { x -> x.copy(inventory = x.inventory.mapAt(i) { q -> q.copy(qty = q.qty + 1) }) } })
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f).clickable { ui.open(Sh.Form("item", i)) }) {
                            Text(it.name, fontWeight = FontWeight.Bold, color = if (it.qty == 0) pal.muted else pal.text)
                            if (it.notes.isNotBlank()) Text(it.notes, fontSize = 12.5.sp, color = pal.muted)
                        }
                    }
                }
            }
        }
        item("prof") {
            Panel(Modifier.fillMaxWidth()) {
                SecHead("Владения")
                Field("Доспехи", c.proficiencies.armor) { v -> vm.edit(undo = false) { it.copy(proficiencies = it.proficiencies.copy(armor = v)) } }
                Spacer(Modifier.height(8.dp))
                Field("Оружие", c.proficiencies.weapons) { v -> vm.edit(undo = false) { it.copy(proficiencies = it.proficiencies.copy(weapons = v)) } }
                Spacer(Modifier.height(8.dp))
                Field("Инструменты", c.proficiencies.tools) { v -> vm.edit(undo = false) { it.copy(proficiencies = it.proficiencies.copy(tools = v)) } }
                Spacer(Modifier.height(8.dp))
                Field("Языки", c.proficiencies.languages) { v -> vm.edit(undo = false) { it.copy(proficiencies = it.proficiencies.copy(languages = v)) } }
            }
        }
    }
}

/* =================== УМЕНИЯ =================== */
@Composable
fun TraitsTab(vm: AppVM, c: Character) {
    val pal = LocalPal.current
    val ui = LocalUi.current
    TabList {
        item("feat") {
            Panel(Modifier.fillMaxWidth().animateContentSize()) {
                SecHead("Умения и черты") { Btn("＋", small = true) { ui.open(Sh.Form("feat", null)) } }
                if (c.features.isEmpty()) Text("Умений пока нет", color = pal.muted)
                c.features.forEachIndexed { i, f ->
                    Column(Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(12.dp)).background(pal.panel2).border(1.dp, pal.line, RoundedCornerShape(12.dp)).clickable { ui.open(Sh.Form("feat", i)) }.padding(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(f.name, Modifier.weight(1f, fill = false), fontWeight = FontWeight.Bold, color = pal.text)
                            if (f.source.isNotBlank()) { Spacer(Modifier.width(8.dp)); Chip(f.source, small = true, fg = pal.muted) }
                        }
                        if (f.text.isNotBlank()) Text(f.text, fontSize = 13.sp, color = pal.muted, modifier = Modifier.padding(top = 3.dp))
                    }
                }
            }
        }
        item("senses") {
            Panel(Modifier.fillMaxWidth()) {
                SecHead("Чувства")
                Field("", c.senses, placeholder = "Тёмное зрение 60 фт.") { v -> vm.edit(undo = false) { it.copy(senses = v) } }
            }
        }
    }
}

/* =================== ОПИСАНИЕ =================== */
@Composable
fun BioTab(vm: AppVM, c: Character) {
    val pal = LocalPal.current
    val ui = LocalUi.current
    TabList {
        item("portrait") {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Avatar(c, 140.dp, onLong = { if (c.portrait.isNotBlank()) vm.setPortrait("") }) { ui.pickPortrait() }
                Hint("Нажми — выбрать фото, долгое нажатие — убрать", Modifier.padding(top = 8.dp))
            }
        }
        item("main") {
            Panel(Modifier.fillMaxWidth()) {
                SecHead("Персонаж")
                Field("Имя", c.name) { v -> vm.edit(undo = false) { it.copy(name = v) } }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Field("Класс", c.cls, Modifier.weight(1f)) { v -> vm.edit(undo = false) { it.copy(cls = v) } }
                    Field("Уровень", "${c.level}", Modifier.weight(0.6f), number = true) { v -> v.toIntOrNull()?.let { n -> vm.edit(undo = false) { it.copy(level = n.coerceIn(1, 20)) } } }
                }
                Spacer(Modifier.height(8.dp))
                Field("Подкласс", c.subclass) { v -> vm.edit(undo = false) { it.copy(subclass = v) } }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Field("Вид", c.species, Modifier.weight(1f)) { v -> vm.edit(undo = false) { it.copy(species = v) } }
                    Field("Предыстория", c.background, Modifier.weight(1f)) { v -> vm.edit(undo = false) { it.copy(background = v) } }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Field("Мировоззрение", c.alignment, Modifier.weight(1f)) { v -> vm.edit(undo = false) { it.copy(alignment = v) } }
                    Field("Игрок", c.player, Modifier.weight(1f)) { v -> vm.edit(undo = false) { it.copy(player = v) } }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Field("Опыт", "${c.xp}", Modifier.weight(1f), number = true) { v -> v.toIntOrNull()?.let { n -> vm.edit(undo = false) { it.copy(xp = n) } } }
                    Field("Макс. хиты", "${c.hp.max}", Modifier.weight(1f), number = true) { v -> v.toIntOrNull()?.let { n -> vm.edit(undo = false) { it.copy(hp = it.hp.copy(max = maxOf(1, n), current = minOf(it.hp.current, maxOf(1, n)))) } } }
                }
            }
        }
        item("settings") {
            Panel(Modifier.fillMaxWidth()) {
                SecHead("Настройки")
                Caps("Кость хитов", Modifier.padding(bottom = 6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("d6", "d8", "d10", "d12").forEach { d -> Tag(dieRu(d), c.hitDice.die == d, color = pal.gold, onBg = pal.onBg, onFg = pal.gold2) { vm.edit { it.copy(hitDice = it.hitDice.copy(die = d)) } } }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Field("Костей всего", "${c.hitDice.total}", Modifier.weight(1f), number = true) { v -> v.toIntOrNull()?.let { n -> vm.edit(undo = false) { it.copy(hitDice = it.hitDice.copy(total = maxOf(1, n), used = minOf(it.hitDice.used, maxOf(1, n)))) } } }
                    Field("Доп. к инициативе", "${c.initiativeBonus}", Modifier.weight(1f), number = true) { v -> v.toIntOrNull()?.let { n -> vm.edit(undo = false) { it.copy(initiativeBonus = n) } } }
                }
                Spacer(Modifier.height(8.dp))
                Field("Бонус мастерства (пусто — по уровню: ${sg(pbOf(c.level))})", c.proficiencyBonus?.toString() ?: "", number = true) { v -> vm.edit(undo = false) { it.copy(proficiencyBonus = v.toIntOrNull()) } }
                Spacer(Modifier.height(8.dp))
                Field("Откуда КД", c.acNote) { v -> vm.edit(undo = false) { it.copy(acNote = v) } }
            }
        }
        item("notes") {
            Panel(Modifier.fillMaxWidth()) {
                SecHead("Заметки")
                Field("", c.notes, lines = 6) { v -> vm.edit(undo = false) { it.copy(notes = v) } }
            }
        }
        item("look") {
            Panel(Modifier.fillMaxWidth()) {
                SecHead("Внешность")
                Field("", c.appearance, lines = 3) { v -> vm.edit(undo = false) { it.copy(appearance = v) } }
                Spacer(Modifier.height(10.dp))
                SecHead("История")
                Field("", c.backstory, lines = 5) { v -> vm.edit(undo = false) { it.copy(backstory = v) } }
            }
        }
    }
}

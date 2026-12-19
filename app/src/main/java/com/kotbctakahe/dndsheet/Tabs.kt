@file:OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)

package com.kotbctakahe.dndsheet

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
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
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 40.dp),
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

/** Кнопка «＋», видна только в режиме правки. */
@Composable
private fun AddBtn(edit: Boolean, onClick: () -> Unit) {
    AnimatedVisibility(edit, enter = fadeIn() + scaleIn(), exit = fadeOut() + scaleOut()) { Btn("＋", small = true, onClick = onClick) }
}

@Composable
private fun Box12(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val pal = LocalPal.current
    Box(modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(pal.panel2).border(1.dp, pal.line, RoundedCornerShape(12.dp))) { content() }
}

private fun typeColor(pal: Pal, t: String) = when (t) { "action" -> pal.red; "bonus" -> pal.gold; "reaction" -> pal.blue; else -> pal.violet }
private fun typeText(pal: Pal, t: String) = when (t) { "action" -> pal.minus; "bonus" -> pal.gold2; "reaction" -> pal.tempTx; else -> pal.violet }

/* =================== ⚔ БОЙ =================== */
@Composable
fun FightTab(vm: AppVM, c: Character) {
    val pal = LocalPal.current
    val ui = LocalUi.current
    val edit = vm.editMode
    val haptic = LocalHapticFeedback.current
    val linked = c.actions.map { norm(it.res) }.filter { it.isNotBlank() }.toSet()
    val freeRes = c.resources.withIndex().filter { edit || norm(it.value.name) !in linked }
    TabList {
        if (edit) item("addrow") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Btn("✦ Умение", small = true) { ui.open(Sh.Ability(null)) }
                Btn("＋ Атака", small = true) { ui.open(Sh.Form("attack", null)) }
                Btn("＋ Действие", small = true) { ui.open(Sh.Act(null)) }
                Btn("＋ Заряды", small = true) { ui.open(Sh.Form("res", null)) }
                Btn("↻ Из умений", small = true) { vm.autoAddActions() }
            }
        }
        item("combat") {
            Panel(Modifier.fillMaxWidth().animateContentSize(), brush = Brush.linearGradient(listOf(pal.hpTop, pal.panel)), border = if (c.round > 0) pal.gold else pal.line, radius = 18.dp, padding = 12.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        if (c.round > 0) {
                            Caps("Бой идёт")
                            Rolling(c.round, TextStyle(fontFamily = Serif, fontWeight = FontWeight.ExtraBold, fontSize = 26.sp, color = pal.text), fmt = { "Раунд $it" })
                        } else Text("Вне боя", fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = pal.muted)
                    }
                    Sq("🎲", size = 42.dp, fontSize = 18.sp) { ui.open(Sh.Dice) }
                    Spacer(Modifier.width(8.dp))
                    if (c.round > 0) Btn("▶ Следующий ход", gold = true) { haptic.performHapticFeedback(HapticFeedbackType.LongPress); vm.nextTurn() }
                    else Btn("⚔ Начать бой", gold = true) { vm.startCombat() }
                }
                if (c.round > 0) {
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        listOf("action" to "Действие", "bonus" to "Бонусное", "reaction" to "Реакция").forEach { (k, n) ->
                            val used = when (k) { "action" -> c.turn.action; "bonus" -> c.turn.bonus; else -> c.turn.reaction }
                            val a by animateFloatAsState(if (used) 0.4f else 1f, label = "econ")
                            Row(Modifier.alpha(a).clip(RoundedCornerShape(8.dp)).clickable {
                                vm.edit(undo = false) { x -> x.copy(turn = when (k) { "action" -> x.turn.copy(action = !used); "bonus" -> x.turn.copy(bonus = !used); else -> x.turn.copy(reaction = !used) }) }
                            }.padding(vertical = 2.dp, horizontal = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                                Dot(!used, size = 11.dp, color = typeColor(pal, k))
                                Spacer(Modifier.width(5.dp))
                                Text(n, fontSize = 12.5.sp, color = typeText(pal, k), textDecoration = if (used) TextDecoration.LineThrough else null)
                            }
                        }
                    }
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
                        Sq("✕", size = 32.dp, color = pal.red, fontSize = 14.sp) { vm.edit { x -> x.copy(effects = x.effects.dropAt(i)) } }
                    }
                }
                if (c.round > 0 || c.effects.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Btn("＋ Эффект", Modifier.weight(1f), small = true) { ui.open(Sh.Form("effect", null)) }
                        Btn("Конец боя", Modifier.weight(1f), small = true) { ui.open(Sh.Confirm("Закончить бой? Раунды и эффекты сбросятся.") { vm.endCombat() }) }
                    }
                }
            }
        }
        ATYPES.forEach { (t, title) ->
            val list = c.actions.withIndex().filter { it.value.type == t }
            val withAtk = t == "action" && c.attacks.isNotEmpty()
            if (list.isEmpty() && !withAtk && t != "action") return@forEach
            item("h_$t") {
                Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(typeColor(pal, t)))
                    Spacer(Modifier.width(8.dp))
                    Title(title, Modifier.weight(1f), size = 16.sp)
                    if (t == "action") Text("базовые ›", Modifier.clip(RoundedCornerShape(8.dp)).clickable { ui.open(Sh.Std) }.padding(horizontal = 6.dp, vertical = 2.dp), color = pal.muted, fontSize = 13.sp)
                }
            }
            if (withAtk) item("atk") {
                Panel(Modifier.fillMaxWidth(), bg = pal.panel2, padding = 6.dp, radius = 14.dp) {
                    c.attacks.forEachIndexed { i, a ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable {
                                if (edit) ui.open(Sh.Form("attack", i)) else ui.open(Sh.Info(a.name, listOf("Бонус атаки: ${a.bonus.ifBlank { "—" }}", "Урон: ${a.damage.ifBlank { "—" }}", a.notes).filter { it.isNotBlank() }.joinToString("\n"), "action"))
                            }.padding(start = 6.dp, top = 6.dp, bottom = 6.dp, end = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(Modifier.widthIn(min = 46.dp).clip(RoundedCornerShape(10.dp)).background(pal.panel).border(1.dp, pal.line, RoundedCornerShape(10.dp)).padding(horizontal = 6.dp, vertical = 5.dp), contentAlignment = Alignment.Center) {
                                Text(a.bonus.ifBlank { "—" }, fontFamily = Serif, fontWeight = FontWeight.ExtraBold, color = pal.gold2, fontSize = 17.sp)
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(a.name, fontWeight = FontWeight.Bold, fontSize = 14.5.sp, color = pal.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(a.damage, fontSize = 13.sp, color = pal.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            if (edit) Text("✎", color = pal.muted)
                            else AttackButtons(vm, a.name, a.bonus, a.damage)
                        }
                    }
                }
            }
            list.forEach { (i, a) -> item("a_$i") { ActionCard(vm, c, i, a, edit, Modifier.animateItem()) } }
        }
        if (freeRes.isNotEmpty()) item("res") {
            Panel(Modifier.fillMaxWidth().animateContentSize()) {
                SecHead("⚡ Заряды")
                freeRes.forEach { (i, r) ->
                    Column(Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable(enabled = edit) { ui.open(Sh.Form("res", i)) }, verticalAlignment = Alignment.CenterVertically) {
                            Text(r.name + if (edit) "  ✎" else "", Modifier.weight(1f), fontWeight = FontWeight.Bold, color = pal.text)
                            Text("${r.max - r.used}/${r.max} · " + when { r.shortRest < 0 -> "кор.: все"; r.shortRest > 0 -> "кор.: +${r.shortRest}"; else -> "дл. отдых" }, fontSize = 12.5.sp, color = pal.muted)
                        }
                        Spacer(Modifier.height(6.dp))
                        if (r.max <= 12) Pips(r.max, r.used, pal.gold) { k -> vm.edit { x -> x.copy(resources = x.resources.mapAt(i) { rr -> val av = rr.max - rr.used; rr.copy(used = (if (k < av) rr.used + 1 else rr.used - 1).coerceIn(0, rr.max)) }) } }
                        else Stepper(r.max - r.used, onMinus = { vm.edit { x -> x.copy(resources = x.resources.mapAt(i) { it.copy(used = minOf(it.max, it.used + 1)) }) } }, onPlus = { vm.edit { x -> x.copy(resources = x.resources.mapAt(i) { it.copy(used = maxOf(0, it.used - 1)) }) } })
                    }
                }
            }
        }
        item("cond") {
            Panel(Modifier.fillMaxWidth().animateContentSize()) {
                SecHead("☠ Состояния")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CONDS.forEach { cd ->
                        Tag(cd.name, cd.id in c.conditions, onLong = { ui.open(Sh.Info(cd.name, cd.desc)) }) {
                            vm.edit { x -> x.copy(conditions = if (cd.id in x.conditions) x.conditions - cd.id else x.conditions + cd.id) }
                        }
                    }
                }
                CONDS.filter { it.id in c.conditions }.forEach { cd ->
                    Column(Modifier.padding(top = 8.dp).fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(pal.redBg.copy(alpha = 0.55f)).padding(10.dp)) {
                        Text(cd.name, fontWeight = FontWeight.Bold, color = pal.condTx, fontSize = 13.sp)
                        Text(cd.desc, fontSize = 12.5.sp, color = pal.text)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Истощение", Modifier.weight(1f), color = pal.text)
                    Stepper(c.exhaustion, minW = 36.dp, onMinus = { vm.edit { it.copy(exhaustion = maxOf(0, it.exhaustion - 1)) } }, onPlus = { vm.edit { it.copy(exhaustion = minOf(6, it.exhaustion + 1)) } })
                }
                if (c.exhaustion > 0) Hint("−${c.exhaustion * 2} к броскам к20, −${c.exhaustion * 5} фт. к скорости. На 6 — смерть.", Modifier.padding(top = 6.dp))
                Hint("Долгое нажатие на состояние — что оно значит.", Modifier.padding(top = 6.dp))
            }
        }
        item("hd") {
            Panel(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Title("❤ Кости хитов", size = 17.sp)
                        Text("${c.hitDice.total}${dieRu(c.hitDice.die)} · осталось", color = pal.muted, fontSize = 12.5.sp)
                    }
                    Stepper(c.hitDice.total - c.hitDice.used, fmt = { "$it/${c.hitDice.total}" }, minW = 48.dp,
                        onMinus = { vm.edit { x -> x.copy(hitDice = x.hitDice.copy(used = minOf(x.hitDice.total, x.hitDice.used + 1))) } },
                        onPlus = { vm.edit { x -> x.copy(hitDice = x.hitDice.copy(used = maxOf(0, x.hitDice.used - 1))) } })
                }
            }
        }
        item("rest") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Btn("☕ Короткий отдых", Modifier.weight(1f)) { vm.shortRest() }
                Btn("🌙 Длинный отдых", Modifier.weight(1f)) { ui.open(Sh.Confirm("Длинный отдых? Хиты, ячейки и заряды восстановятся.") { vm.longRest() }) }
            }
        }
    }
}

@Composable
private fun ActionCard(vm: AppVM, c: Character, i: Int, a: Action, edit: Boolean, modifier: Modifier) {
    val pal = LocalPal.current
    val ui = LocalUi.current
    var open by remember { mutableStateOf(false) }
    val r = c.resIdx(a.res)?.let { c.resources[it] }
    val empty = r != null && r.used >= r.max
    val col = typeColor(pal, a.type)
    Row(modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(pal.panel2).border(1.dp, pal.line, RoundedCornerShape(14.dp))) {
        Box(Modifier.width(5.dp).fillMaxHeight().background(col))
        Column(Modifier.weight(1f).clickable { if (edit) { if (c.features.any { norm(it.name) == norm(a.name) }) ui.open(Sh.Ability(a.name)) else ui.open(Sh.Act(i)) } else open = !open }.padding(12.dp).animateContentSize()) {
            Text(a.name + if (edit) "  ✎" else "", fontWeight = FontWeight.Bold, color = pal.text, fontSize = 15.sp)
            if (a.text.isNotBlank()) Text(a.text, fontSize = 13.sp, color = pal.muted, maxLines = if (open) 50 else 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
            if (r != null && r.max <= 12) {
                Spacer(Modifier.height(8.dp))
                Pips(r.max, r.used, col, size = 16.dp) { k ->
                    val ri = c.resIdx(a.res) ?: return@Pips
                    vm.edit { x -> x.copy(resources = x.resources.mapAt(ri) { rr -> val av = rr.max - rr.used; rr.copy(used = (if (k < av) rr.used + 1 else rr.used - 1).coerceIn(0, rr.max)) }) }
                }
            }
            if (a.dur > 0 || a.conc || a.temp > 0) FlowRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (a.dur > 0) Chip("⏳ ${rounds(a.dur)}", small = true)
                if (a.conc) Chip("◎ концентрация", color = pal.violet, small = true)
                if (a.temp > 0) Chip("🛡 +${a.temp}", color = pal.blue, fg = pal.tempTx, small = true)
            }
        }
        Column(
            Modifier.align(Alignment.CenterVertically).padding(end = 10.dp).widthIn(min = 68.dp).alpha(if (empty) 0.35f else 1f)
                .press(enabled = !empty) { vm.useAction(i) }
                .clip(RoundedCornerShape(12.dp)).background(col.copy(alpha = 0.14f)).border(1.5.dp, col, RoundedCornerShape(12.dp)).padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(if (empty) "Нет" else "Исп.", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = typeText(pal, a.type))
        }
    }
}

/* =================== 🛡 ПЕРСОНАЖ =================== */
@Composable
fun HeroTab(vm: AppVM, c: Character) {
    val pal = LocalPal.current
    val ui = LocalUi.current
    val edit = vm.editMode
    val numStyle = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 21.sp, color = pal.text)
    TabList {
        item("stats") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatBox("КД", Modifier.weight(1f), edit) {
                        if (edit) NumInline(c.ac, Modifier.fillMaxWidth(), numStyle) { v -> vm.edit(undo = false) { it.copy(ac = v) } } else Text("${c.ac}", style = numStyle)
                    }
                    StatBox("Инициатива 🎲", Modifier.weight(1f).clickable { vm.roll(d20Spec("Инициатива", c.init)) }) { Text(sg(c.init), style = numStyle) }
                    StatBox("Скорость", Modifier.weight(1f), edit) {
                        if (edit) NumInline(c.speed, Modifier.fillMaxWidth(), numStyle) { v -> vm.edit(undo = false) { it.copy(speed = v) } } else Text("${c.speed}", style = numStyle)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatBox("Мастерство", Modifier.weight(1f)) { Text(sg(c.pb), style = numStyle) }
                    StatBox("Пасс. внимат.", Modifier.weight(1f)) { Text("${c.passive}", style = numStyle) }
                    StatBox("Уровень", Modifier.weight(1f), edit) {
                        if (edit) NumInline(c.level, Modifier.fillMaxWidth(), numStyle) { v -> vm.edit(undo = false) { it.copy(level = v.coerceIn(1, 20)) } } else Text("${c.level}", style = numStyle)
                    }
                }
                if (c.acNote.isNotBlank()) Hint("КД: ${c.acNote}")
            }
        }
        item("lvl") {
            Row(
                Modifier.fillMaxWidth().press { ui.open(Sh.LevelUp) }.clip(RoundedCornerShape(16.dp))
                    .background(Brush.linearGradient(listOf(pal.onBg, pal.panel))).border(1.dp, pal.gold, RoundedCornerShape(16.dp)).padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("⬆", fontSize = 22.sp, color = pal.gold2)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Повысить уровень", fontWeight = FontWeight.Bold, color = pal.gold2)
                    Text(if (c.level < 20) "${c.level} → ${c.level + 1} · хиты, заряды, ячейки посчитаю сам" else "Максимальный уровень", fontSize = 12.sp, color = pal.muted)
                }
                Text("›", fontSize = 22.sp, color = pal.gold2)
            }
        }
        item("insp") { InspirationCard(vm, c) }
        item("abil") {
            Panel(Modifier.fillMaxWidth()) {
                SecHead("💪 Характеристики")
                ABIL.chunked(3).forEach { row ->
                    Row(Modifier.padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { ab -> AbilityCard(vm, c, ab, edit, Modifier.weight(1f)) }
                    }
                }
                if (edit) Hint("Кружок у «Спас» включает владение спасброском.")
            }
        }
        item("skills") {
            Panel(Modifier.fillMaxWidth()) {
                SecHead("🎯 Навыки")
                SKILLS.forEach { s ->
                    val p = c.skills[s.id] ?: 0
                    val nameCol by animateColorAsState(if (p > 0) pal.gold2 else pal.text, label = "skc")
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable {
                            if (edit) vm.edit { x -> val n = ((x.skills[s.id] ?: 0) + 1) % 3; x.copy(skills = if (n == 0) x.skills - s.id else x.skills + (s.id to n)) }
                            else vm.roll(d20Spec(s.name, c.skillB(s.id)))
                        }.padding(vertical = 8.dp, horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Dot(p == 1, expert = p == 2, size = 14.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(s.name, Modifier.weight(1f), color = nameCol, fontWeight = if (p > 0) FontWeight.SemiBold else FontWeight.Normal)
                        Text(ABN[s.ab]?.short ?: "", fontSize = 11.sp, color = pal.muted, modifier = Modifier.width(34.dp))
                        Rolling(c.skillB(s.id), TextStyle(fontFamily = Serif, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = pal.text), Modifier.widthIn(min = 36.dp), fmt = { sg(it) })
                    }
                }
                Hint(if (edit) "Нажми на навык: нет → владение → компетентность." else "Нажми на навык, спасбросок или модификатор — бросок к20 с бонусом.")
            }
        }
    }
}

@Composable
private fun StatBox(label: String, modifier: Modifier, editable: Boolean = false, content: @Composable () -> Unit) {
    val pal = LocalPal.current
    Panel(modifier, radius = 13.dp, padding = 8.dp, border = if (editable) pal.gold else pal.line) {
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
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (c.inspiration == 0) Text("нет", color = pal.muted, fontSize = 15.sp)
                    for (k in 0 until minOf(c.inspiration, 8)) Star(pal.gold)
                    if (c.inspiration > 8) Text("×${c.inspiration}", color = pal.gold2, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 4.dp))
                }
            }
            Sq("−") { vm.edit { it.copy(inspiration = maxOf(0, it.inspiration - 1)) } }
            Spacer(Modifier.width(8.dp))
            Sq("+", color = pal.gold2) { vm.edit { it.copy(inspiration = minOf(99, it.inspiration + 1)) } }
        }
    }
}

@Composable
private fun Star(color: Color) {
    val vis = remember { MutableTransitionState(false) }.apply { targetState = true }
    AnimatedVisibility(vis, enter = scaleIn(spring(dampingRatio = 0.35f, stiffness = 400f)) + fadeIn(), exit = scaleOut() + fadeOut()) {
        Text("★", color = color, fontSize = 22.sp)
    }
}

@Composable
private fun AbilityCard(vm: AppVM, c: Character, ab: Ab, edit: Boolean, modifier: Modifier) {
    val pal = LocalPal.current
    val prof = ab.id in c.saves
    Column(
        modifier.clip(RoundedCornerShape(14.dp)).background(pal.panel2).border(1.dp, if (edit) pal.gold else pal.line, RoundedCornerShape(14.dp)).padding(horizontal = 6.dp, vertical = 8.dp).animateContentSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(ab.short, fontSize = 11.sp, letterSpacing = 1.sp, color = pal.muted, fontWeight = FontWeight.Bold)
        Rolling(c.m(ab.id), TextStyle(fontFamily = Serif, fontWeight = FontWeight.ExtraBold, fontSize = 28.sp, color = pal.gold2), Modifier.clip(RoundedCornerShape(10.dp)).clickable { vm.roll(d20Spec("Проверка: ${ab.full}", c.m(ab.id))) }.padding(horizontal = 8.dp), fmt = { sg(it) })
        if (edit) Row(verticalAlignment = Alignment.CenterVertically) {
            Sq("−", size = 28.dp, fontSize = 15.sp) { vm.edit { x -> x.copy(abilities = x.abilities + (ab.id to maxOf(1, x.score(ab.id) - 1))) } }
            NumInline(c.score(ab.id), Modifier.width(40.dp), TextStyle(fontWeight = FontWeight.Bold, fontSize = 16.sp)) { v -> vm.edit(undo = false) { x -> x.copy(abilities = x.abilities + (ab.id to v.coerceIn(1, 30))) } }
            Sq("+", size = 28.dp, fontSize = 15.sp) { vm.edit { x -> x.copy(abilities = x.abilities + (ab.id to minOf(30, x.score(ab.id) + 1))) } }
        } else Text("${c.score(ab.id)}", fontSize = 14.sp, color = pal.muted, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Row(
            Modifier.clip(RoundedCornerShape(8.dp)).clickable {
                if (edit) vm.edit { x -> x.copy(saves = if (ab.id in x.saves) x.saves - ab.id else x.saves + ab.id) }
                else vm.roll(d20Spec("Спасбросок: ${ab.full}", c.saveB(ab.id)))
            }.background(if (edit) androidx.compose.ui.graphics.Color.Transparent else pal.panel).padding(horizontal = 6.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Dot(prof, size = 12.dp)
            Spacer(Modifier.width(5.dp))
            Text("Спас ${sg(c.saveB(ab.id))}", fontSize = 12.sp, color = if (prof) pal.gold2 else pal.text)
        }
    }
}

/* =================== ✨ МАГИЯ =================== */
@Composable
fun MagicTab(vm: AppVM, c: Character) {
    val pal = LocalPal.current
    val ui = LocalUi.current
    val edit = vm.editMode
    val sc = c.spellcasting
    TabList {
        if (edit || sc.ability.isNotBlank()) item("ab") {
            Panel(Modifier.fillMaxWidth().animateContentSize()) {
                if (edit) {
                    SecHead("Заклинательная характеристика")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Tag("нет", sc.ability.isBlank(), color = pal.gold, onBg = pal.onBg, onFg = pal.gold2) { vm.edit { it.copy(spellcasting = it.spellcasting.copy(ability = "")) } }
                        ABIL.forEach { a -> Tag(a.full, sc.ability == a.id, color = pal.gold, onBg = pal.onBg, onFg = pal.gold2) { vm.edit { it.copy(spellcasting = it.spellcasting.copy(ability = a.id)) } } }
                    }
                    if (sc.ability.isNotBlank()) Spacer(Modifier.height(10.dp))
                }
                if (sc.ability.isNotBlank()) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatBox("Сл. спасброска", Modifier.weight(1f)) { Text("${8 + c.pb + c.m(sc.ability)}", fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 21.sp, color = pal.text) }
                    StatBox("Атака 🎲", Modifier.weight(1f).clickable { vm.roll(d20Spec("Атака заклинанием", c.pb + c.m(sc.ability))) }) { Text(sg(c.pb + c.m(sc.ability)), fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 21.sp, color = pal.text) }
                    StatBox("Хар-ка", Modifier.weight(1f)) { Text(ABN[sc.ability]?.short ?: "", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = pal.text) }
                }
            }
        }
        val lv = sc.slots.keys.mapNotNull { it.toIntOrNull() }.sorted()
        if (edit || lv.isNotEmpty()) item("slots") {
            Panel(Modifier.fillMaxWidth().animateContentSize()) {
                SecHead("🔮 Ячейки") { if (edit) Btn("Настроить", small = true) { ui.open(Sh.Slots) } }
                if (lv.isEmpty()) Text("Ячеек нет", color = pal.muted)
                lv.forEach { l ->
                    val s = sc.slots["$l"] ?: return@forEach
                    Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("$l", Modifier.width(26.dp), fontFamily = Serif, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = pal.violet)
                        Box(Modifier.weight(1f)) {
                            Pips(s.max, s.used, pal.violet, size = 26.dp) { k ->
                                vm.edit { x -> val cur = x.spellcasting.slots["$l"] ?: return@edit x; val av = cur.max - cur.used
                                    x.copy(spellcasting = x.spellcasting.copy(slots = x.spellcasting.slots + ("$l" to cur.copy(used = (if (k < av) cur.used + 1 else cur.used - 1).coerceIn(0, cur.max))))) }
                            }
                        }
                        Text("${s.max - s.used}/${s.max}", color = pal.muted, fontSize = 13.sp)
                    }
                }
            }
        }
        item("spells") {
            Panel(Modifier.fillMaxWidth().animateContentSize()) {
                SecHead("📖 Заклинания") { AddBtn(edit) { ui.open(Sh.Form("spell", null)) } }
                if (sc.spells.isEmpty()) Text(if (edit) "Заклинаний нет — добавь «＋»" else "Заклинаний нет", color = pal.muted)
                sc.spells.withIndex().groupBy { it.value.level }.toSortedMap().forEach { (l, list) ->
                    Caps(if (l == 0) "Заговоры" else "$l круг", Modifier.padding(top = 6.dp, bottom = 6.dp))
                    list.forEach { (i, s) ->
                        Row(Modifier.fillMaxWidth().padding(bottom = 6.dp).clip(RoundedCornerShape(12.dp)).background(pal.panel2).border(1.dp, pal.line, RoundedCornerShape(12.dp)).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.clip(CircleShape).clickable { vm.edit { x -> x.copy(spellcasting = x.spellcasting.copy(spells = x.spellcasting.spells.mapAt(i) { it.copy(prepared = !it.prepared) })) } }.padding(4.dp)) { Dot(s.prepared, size = 18.dp, color = pal.violet) }
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f).clickable { if (edit) ui.open(Sh.Form("spell", i)) else if (s.notes.isNotBlank()) ui.open(Sh.Info(s.name, s.notes)) }) {
                                Text(s.name + if (edit) "  ✎" else "", fontWeight = FontWeight.Bold, color = if (s.prepared) pal.text else pal.muted)
                                if (s.notes.isNotBlank()) Text(s.notes, fontSize = 12.5.sp, color = pal.muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
                if (sc.spells.isNotEmpty()) Hint("Кружок слева — подготовлено.")
            }
        }
    }
}

/* =================== 🎒 ОСТАЛЬНОЕ =================== */
@Composable
fun MoreTab(vm: AppVM, c: Character) {
    val pal = LocalPal.current
    val ui = LocalUi.current
    val edit = vm.editMode
    TabList {
        item("profile") {
            Panel(Modifier.fillMaxWidth().animateContentSize()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(c, 76.dp, onLong = { if (c.portrait.isNotBlank()) vm.setPortrait("") }) { ui.pickPortrait() }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Title(c.name, size = 21.sp)
                        listOf("Класс" to listOf(c.cls, c.subclass.takeIf { it.isNotBlank() }?.let { "($it)" } ?: "").filter { it.isNotBlank() }.joinToString(" "),
                            "Вид" to c.species, "Предыстория" to c.background, "Мировоззрение" to c.alignment, "Игрок" to c.player)
                            .filter { it.second.isNotBlank() }.forEach { (k, v) -> Text("$k: $v", fontSize = 13.sp, color = pal.muted) }
                    }
                }
                AnimatedVisibility(edit, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                    Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Field("Имя", c.name) { v -> vm.edit(undo = false) { it.copy(name = v) } }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Field("Класс", c.cls, Modifier.weight(1f)) { v -> vm.edit(undo = false) { it.copy(cls = v) } }
                            Field("Подкласс", c.subclass, Modifier.weight(1f)) { v -> vm.edit(undo = false) { it.copy(subclass = v) } }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Field("Вид", c.species, Modifier.weight(1f)) { v -> vm.edit(undo = false) { it.copy(species = v) } }
                            Field("Предыстория", c.background, Modifier.weight(1f)) { v -> vm.edit(undo = false) { it.copy(background = v) } }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Field("Мировоззрение", c.alignment, Modifier.weight(1f)) { v -> vm.edit(undo = false) { it.copy(alignment = v) } }
                            Field("Игрок", c.player, Modifier.weight(1f)) { v -> vm.edit(undo = false) { it.copy(player = v) } }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Field("Макс. хиты", "${c.hp.max}", Modifier.weight(1f), number = true) { v -> v.toIntOrNull()?.let { n -> vm.edit(undo = false) { it.copy(hp = it.hp.copy(max = maxOf(1, n), current = minOf(it.hp.current, maxOf(1, n)))) } } }
                            Field("Опыт", "${c.xp}", Modifier.weight(1f), number = true) { v -> v.toIntOrNull()?.let { n -> vm.edit(undo = false) { it.copy(xp = n) } } }
                        }
                        Hint("Портрет: нажми на кружок — выбрать фото, долгое нажатие — убрать.")
                    }
                }
            }
        }
        item("money") {
            Panel(Modifier.fillMaxWidth()) {
                SecHead("💰 Деньги") { Text("изменить ›", Modifier.clip(RoundedCornerShape(8.dp)).clickable { ui.open(Sh.MoneyEdit) }.padding(4.dp), color = pal.muted, fontSize = 13.sp) }
                val coins = listOf(Triple("ММ", Color(0xFFC07A43), c.money.cp), Triple("СМ", Color(0xFFBDBDBD), c.money.sp), Triple("ЭМ", Color(0xFF8FB6C9), c.money.ep), Triple("ЗМ", Color(0xFFE3B54F), c.money.gp), Triple("ПМ", Color(0xFFD8D2E6), c.money.pp))
                Row(Modifier.clip(RoundedCornerShape(12.dp)).clickable { ui.open(Sh.MoneyEdit) }, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    coins.forEach { (n, col, v) ->
                        Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(pal.panel2).border(1.dp, pal.line, RoundedCornerShape(12.dp)).padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(9.dp).clip(CircleShape).background(col)); Spacer(Modifier.width(4.dp)); Text(n, fontSize = 11.sp, color = pal.muted, fontWeight = FontWeight.Bold) }
                            Rolling(v, TextStyle(fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = if (v == 0) pal.muted else pal.text))
                        }
                    }
                }
            }
        }
        item("inv") {
            Panel(Modifier.fillMaxWidth().animateContentSize()) {
                SecHead("🎒 Инвентарь") { Btn("＋", small = true) { ui.open(Sh.Form("item", null)) } }
                if (c.inventory.isEmpty()) Text("Пусто", color = pal.muted)
                c.inventory.forEachIndexed { i, item ->
                    Box12(Modifier.padding(bottom = 6.dp)) {
                        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Stepper(item.qty, minW = 26.dp,
                                onMinus = { vm.edit { x -> x.copy(inventory = x.inventory.mapAt(i) { q -> q.copy(qty = maxOf(0, q.qty - 1)) }) } },
                                onPlus = { vm.edit { x -> x.copy(inventory = x.inventory.mapAt(i) { q -> q.copy(qty = q.qty + 1) }) } })
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f).clickable { if (edit) ui.open(Sh.Form("item", i)) else if (item.notes.isNotBlank()) ui.open(Sh.Info(item.name, item.notes)) }) {
                                Text(item.name + if (edit) "  ✎" else "", fontWeight = FontWeight.Bold, color = if (item.qty == 0) pal.muted else pal.text)
                                if (item.notes.isNotBlank()) Text(item.notes, fontSize = 12.5.sp, color = pal.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
        item("feat") {
            Panel(Modifier.fillMaxWidth().animateContentSize()) {
                SecHead("✦ Умения и черты") { Btn("＋ Умение", small = true) { ui.open(Sh.Ability(null)) } }
                if (c.features.isEmpty()) Text("Умений пока нет", color = pal.muted)
                c.features.forEachIndexed { i, f ->
                    Box12(Modifier.padding(bottom = 6.dp)) {
                        Column(Modifier.fillMaxWidth().clickable { if (edit) ui.open(Sh.Ability(f.name)) else ui.open(Sh.Info(f.name, f.text.ifBlank { "Без описания" })) }.padding(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(f.name + if (edit) "  ✎" else "", Modifier.weight(1f, fill = false), fontWeight = FontWeight.Bold, color = pal.text)
                                if (f.source.isNotBlank()) { Spacer(Modifier.width(8.dp)); Chip(f.source, small = true, fg = pal.muted) }
                            }
                            if (f.text.isNotBlank()) Text(f.text, fontSize = 13.sp, color = pal.muted, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 3.dp))
                        }
                    }
                }
            }
        }
        item("prof") {
            Panel(Modifier.fillMaxWidth().animateContentSize()) {
                SecHead("🛠 Владения и чувства")
                val rows = listOf("Доспехи" to c.proficiencies.armor, "Оружие" to c.proficiencies.weapons, "Инструменты" to c.proficiencies.tools, "Языки" to c.proficiencies.languages, "Чувства" to c.senses)
                if (!edit) {
                    rows.filter { it.second.isNotBlank() }.forEach { (k, v) ->
                        Row(Modifier.padding(bottom = 6.dp)) { Text(k, Modifier.width(104.dp), color = pal.muted, fontSize = 13.5.sp); Text(v, color = pal.text, fontSize = 13.5.sp) }
                    }
                    if (rows.all { it.second.isBlank() }) Text("Пусто — заполни в режиме правки ✎", color = pal.muted)
                } else Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Field("Доспехи", c.proficiencies.armor) { v -> vm.edit(undo = false) { it.copy(proficiencies = it.proficiencies.copy(armor = v)) } }
                    Field("Оружие", c.proficiencies.weapons) { v -> vm.edit(undo = false) { it.copy(proficiencies = it.proficiencies.copy(weapons = v)) } }
                    Field("Инструменты", c.proficiencies.tools) { v -> vm.edit(undo = false) { it.copy(proficiencies = it.proficiencies.copy(tools = v)) } }
                    Field("Языки", c.proficiencies.languages) { v -> vm.edit(undo = false) { it.copy(proficiencies = it.proficiencies.copy(languages = v)) } }
                    Field("Чувства", c.senses, placeholder = "Тёмное зрение 60 фт.") { v -> vm.edit(undo = false) { it.copy(senses = v) } }
                }
            }
        }
        item("notes") {
            Panel(Modifier.fillMaxWidth().animateContentSize()) {
                SecHead("📝 Заметки") { Text("✎", Modifier.clip(CircleShape).clickable { ui.open(Sh.Notes) }.padding(6.dp), color = pal.muted) }
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { ui.open(Sh.Notes) }) {
                    Text(c.notes.ifBlank { "Нажми, чтобы записать что-нибудь" }, color = if (c.notes.isBlank()) pal.muted else pal.text, fontSize = 14.sp)
                }
            }
        }
        if (edit || c.appearance.isNotBlank() || c.backstory.isNotBlank()) item("bio") {
            Panel(Modifier.fillMaxWidth().animateContentSize()) {
                if (edit) {
                    SecHead("Внешность")
                    Field("", c.appearance, lines = 3) { v -> vm.edit(undo = false) { it.copy(appearance = v) } }
                    Spacer(Modifier.height(12.dp))
                    SecHead("История")
                    Field("", c.backstory, lines = 5) { v -> vm.edit(undo = false) { it.copy(backstory = v) } }
                } else {
                    if (c.appearance.isNotBlank()) { SecHead("Внешность"); Text(c.appearance, color = pal.text, fontSize = 14.sp); Spacer(Modifier.height(10.dp)) }
                    if (c.backstory.isNotBlank()) { SecHead("История"); Text(c.backstory, color = pal.text, fontSize = 14.sp) }
                }
            }
        }
        if (edit) item("settings") {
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
    }
}

/** Две кнопки атаки: 🎯 попадание (к20 + бонус) и 💥 урон. После попадания карточка предложит урон (на крите — удвоенный). */
@Composable
fun AttackButtons(vm: AppVM, name: String, bonus: String, damage: String) {
    val pal = LocalPal.current
    val (hit, dmg) = attackSpecs(name, bonus, damage)
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.press { vm.roll(hit) }.clip(RoundedCornerShape(10.dp)).background(pal.redBg).border(1.dp, pal.red, RoundedCornerShape(10.dp)).padding(horizontal = 9.dp, vertical = 7.dp)) {
            Text("🎯", fontSize = 15.sp)
        }
        if (dmg != null) Box(Modifier.press { vm.roll(dmg) }.clip(RoundedCornerShape(10.dp)).background(pal.onBg).border(1.dp, pal.gold, RoundedCornerShape(10.dp)).padding(horizontal = 9.dp, vertical = 7.dp)) {
            Text("💥", fontSize = 15.sp)
        }
    }
}

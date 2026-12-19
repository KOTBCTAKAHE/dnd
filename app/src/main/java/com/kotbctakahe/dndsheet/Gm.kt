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
            item("best") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Title("📚 Бестиарий", Modifier.weight(1f), size = 17.sp)
                    Btn("＋ Стат-блок", small = true) { ui.open(Sh.Block(null)) }
                }
                Spacer(Modifier.height(8.dp))
                if (g.blocks.isEmpty()) Column {
                    Hint("Заготовь монстров заранее: КД, хиты, атаки, способности. В бою — добавляешь в один тап, атаки бросаются по нажатию.")
                    Spacer(Modifier.height(8.dp))
                    Btn("Добавить примеры (гоблин, волк, скелет…)", Modifier.fillMaxWidth(), small = true) { vm.gmAddExamples() }
                } else LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(g.blocks, key = { it.id }) { b ->
                        Column(
                            Modifier.width(140.dp).press(onLong = { ui.open(Sh.Block(b.id)) }) { ui.open(Sh.GmAdd(b.id)) }.clip(RoundedCornerShape(14.dp))
                                .background(pal.panel).border(1.dp, pal.line, RoundedCornerShape(14.dp)).padding(10.dp)
                        ) {
                            Text(b.name, fontWeight = FontWeight.Bold, color = pal.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("КД ${b.ac} · ${b.hp} хп" + if (b.cr.isNotBlank()) " · ПО ${b.cr}" else "", fontSize = 11.5.sp, color = pal.muted)
                            Text(b.attacks.joinToString { it.name }.ifBlank { "без атак" }, fontSize = 11.5.sp, color = pal.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                if (g.blocks.isNotEmpty()) Hint("Нажми — добавить в бой, долгое нажатие — изменить.", Modifier.padding(top = 6.dp))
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
                        Btn("＋ Существа", Modifier.weight(1f), small = true) { ui.open(Sh.GmAdd(null)) }
                        Btn("＋ Игроки", Modifier.weight(1f), small = true) { ui.open(Sh.GmParty) }
                    }
                    if (g.list.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Btn("Конец боя (убрать монстров)", Modifier.fillMaxWidth(), small = true) { ui.open(Sh.Confirm("Закончить бой? Монстры уберутся, группа останется.") { vm.gmEnd() }) }
                    }
                }
            }
            if (g.list.isEmpty()) item("empty") { Hint("Добавь существ и игроков: инициативу можно вписать самому или бросить. Нажми на участника — урон, атаки, состояния.") }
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
    val pc = cb.charId.isNotEmpty() || cb.pc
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

/** Лист участника: урон/лечение с клавиатуры, инициатива, атаки стат-блока, состояния. */
@Composable
fun GmEditSheet(vm: AppVM, id: String) {
    val pal = LocalPal.current
    val ui = LocalUi.current
    val cb = vm.gm.list.firstOrNull { it.id == id } ?: run { Hint("Участник удалён"); return }
    val linked = cb.charId.isNotEmpty()
    val block = vm.gm.blocks.firstOrNull { it.id == cb.blockId }
    val (hp, max, _) = hpOf(vm, cb)
    var num by remember { mutableStateOf("") }
    val n = num.toIntOrNull() ?: 0
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Title(cb.name, size = 22.sp)
            Text(when { linked -> "Персонаж группы — урон пишется в его лист"; cb.pc -> "Игрок · КД ${cb.ac}"; else -> "КД ${cb.ac}" + (block?.let { " · ${it.speed}" } ?: "") }, fontSize = 12.5.sp, color = pal.muted)
        }
        Text("$hp/$max", fontFamily = Serif, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, color = if (hp == 0 && max > 0) pal.red else pal.text)
    }
    if (block != null && block.attacks.isNotEmpty()) {
        Spacer(Modifier.height(12.dp))
        Caps("Атаки — 🎯 попадание, 💥 урон", Modifier.padding(bottom = 6.dp))
        block.attacks.forEach { a ->
            Row(Modifier.fillMaxWidth().padding(bottom = 6.dp).clip(RoundedCornerShape(12.dp)).background(pal.panel2).border(1.dp, pal.line, RoundedCornerShape(12.dp)).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(a.bonus.ifBlank { "—" }, Modifier.widthIn(min = 38.dp), fontFamily = Serif, fontWeight = FontWeight.ExtraBold, color = pal.gold2, fontSize = 16.sp)
                Column(Modifier.weight(1f)) {
                    Text(a.name, fontWeight = FontWeight.Bold, color = pal.text, fontSize = 14.sp)
                    Text(listOf(a.damage, a.notes).filter { it.isNotBlank() }.joinToString(" · "), fontSize = 12.sp, color = pal.muted, maxLines = 2)
                }
                AttackButtons(vm, "${cb.name} · ${a.name}", a.bonus, a.damage)
            }
        }
    }
    if (block != null) {
        Spacer(Modifier.height(6.dp))
        Caps("Спасброски и проверки — нажми, чтобы бросить", Modifier.padding(bottom = 6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            ABIL.forEach { ab ->
                val m = mod(block.abilities[ab.id] ?: 10)
                Column(Modifier.weight(1f).press { vm.roll(d20Spec("${cb.name}: ${ab.full}", m)) }.clip(RoundedCornerShape(10.dp)).background(pal.panel2).border(1.dp, pal.line, RoundedCornerShape(10.dp)).padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(ab.short, fontSize = 10.sp, color = pal.muted, fontWeight = FontWeight.Bold)
                    Text(sg(m), fontWeight = FontWeight.ExtraBold, color = pal.text, fontSize = 14.sp)
                }
            }
        }
        if (block.notes.isNotBlank()) Text(block.notes, fontSize = 12.5.sp, color = pal.muted, modifier = Modifier.padding(top = 8.dp))
    }
    Spacer(Modifier.height(12.dp))
    Box(Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(14.dp)).background(pal.sunk).border(1.dp, pal.line, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
        Text(if (n == 0) "урон / лечение" else "$n", fontFamily = Serif, fontWeight = FontWeight.ExtraBold, fontSize = if (n == 0) 18.sp else 32.sp, color = if (n == 0) pal.muted else pal.text)
    }
    Spacer(Modifier.height(8.dp))
    listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "C", "0", "⌫").chunked(3).forEach { row ->
        Row(Modifier.padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            row.forEach { k ->
                Box(Modifier.weight(1f).height(44.dp).press { num = when (k) { "C" -> ""; "⌫" -> num.dropLast(1); else -> (num + k).trimStart('0').take(4) } }
                    .clip(RoundedCornerShape(12.dp)).background(pal.panel2).border(1.dp, pal.line, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                    Text(k, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = if (k == "C" || k == "⌫") pal.muted else pal.text, textAlign = TextAlign.Center)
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
        Field("", "${cb.init}", Modifier.width(80.dp), number = true) { v -> v.toIntOrNull()?.let { x -> vm.gmUpdate(id) { it.copy(init = x) } } }
        Spacer(Modifier.width(8.dp))
        Sq("🎲", size = 44.dp) { val bonus = block?.initBonus ?: vm.chars.firstOrNull { it.id == cb.charId }?.init ?: 0; val r = d(20) + bonus; vm.gmUpdate(id) { it.copy(init = r) }; vm.msg("${cb.name}: инициатива $r") }
    }
    if (!linked) {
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
            CONDS.forEach { cd -> Tag(cd.name, cd.id in cb.conditions, onLong = { ui.open(Sh.Info(cd.name, cd.desc)) }) { vm.gmUpdate(id) { x -> x.copy(conditions = if (cd.id in x.conditions) x.conditions - cd.id else x.conditions + cd.id) } } }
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

/** Добавить существ: из бестиария или вручную. Инициативу можно бросить (общую или каждому) или вписать свою. */
@Composable
fun GmAddSheet(vm: AppVM, blockId: String?) {
    val pal = LocalPal.current
    val ui = LocalUi.current
    val b = vm.gm.blocks.firstOrNull { it.id == blockId }
    var name by remember { mutableStateOf(b?.name ?: "Гоблин") }
    var count by remember { mutableStateOf(1) }
    var hp by remember { mutableStateOf("${b?.hp ?: 7}") }
    var rollHp by remember { mutableStateOf(false) }
    var ac by remember { mutableStateOf("${b?.ac ?: 15}") }
    var bonus by remember { mutableStateOf("${b?.initBonus ?: 2}") }
    var manual by remember { mutableStateOf(false) }
    var initVal by remember { mutableStateOf("") }
    var shared by remember { mutableStateOf(true) }
    Title(if (b != null) "В бой: ${b.name}" else "Добавить существ", size = 22.sp)
    Spacer(Modifier.height(12.dp))
    if (b == null) { Field("Название", name) { name = it }; Spacer(Modifier.height(10.dp)) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Сколько", Modifier.weight(1f), color = pal.text)
        Stepper(count, minW = 36.dp, onMinus = { count = maxOf(1, count - 1) }, onPlus = { count = minOf(30, count + 1) })
    }
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Field("Хиты", hp, Modifier.weight(1f), number = true) { hp = it }
        Field("КД", ac, Modifier.weight(1f), number = true) { ac = it }
        Field("Бонус иниц.", bonus, Modifier.weight(1f), number = true) { bonus = it }
    }
    if (b != null && b.hpDice.isNotBlank()) Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Tag("хиты: ${b.hp} у всех", !rollHp, color = pal.gold, onBg = pal.onBg, onFg = pal.gold2) { rollHp = false }
        Tag("бросить ${b.hpDice} каждому", rollHp, color = pal.gold, onBg = pal.onBg, onFg = pal.gold2) { rollHp = true }
    }
    Spacer(Modifier.height(14.dp))
    Caps("Инициатива", Modifier.padding(bottom = 6.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Tag("🎲 Бросить в приложении", !manual, color = pal.gold, onBg = pal.onBg, onFg = pal.gold2) { manual = false }
        Tag("✍ Впишу сам", manual, color = pal.gold, onBg = pal.onBg, onFg = pal.gold2) { manual = true }
    }
    Spacer(Modifier.height(8.dp))
    if (manual) Field("Что выпало (уже с бонусом)", initVal, number = true) { initVal = it.filter { c -> c.isDigit() || c == '-' }.take(3) }
    else if (count > 1) Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Tag("одна на всю группу", shared, color = pal.gold, onBg = pal.onBg, onFg = pal.gold2) { shared = true }
        Tag("каждому свою", !shared, color = pal.gold, onBg = pal.onBg, onFg = pal.gold2) { shared = false }
    }
    if (manual && count > 1) Hint("Одинаковые существа получат одну инициативу.", Modifier.padding(top = 4.dp))
    Spacer(Modifier.height(16.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Btn("Отмена", Modifier.weight(1f), onClick = ui.close)
        Btn("Добавить" + if (count > 1) " ×$count" else "", Modifier.weight(1.3f), gold = true, enabled = name.isNotBlank() && (!manual || initVal.toIntOrNull() != null)) {
            vm.gmAddMonsters(name.trim(), count, maxOf(1, hp.toIntOrNull() ?: 1), ac.toIntOrNull() ?: 10, bonus.toIntOrNull() ?: 0,
                if (manual) initVal.toIntOrNull() else null, shared, if (rollHp) b?.hpDice ?: "" else "", b?.id ?: "")
            ui.close()
        }
    }
}

/** Игроки в инициативу: вписать каждому, что он выкинул, или бросить за него. */
@Composable
fun GmPartySheet(vm: AppVM) {
    val pal = LocalPal.current
    val ui = LocalUi.current
    val have = vm.gm.list.map { it.charId }.toSet()
    val free = vm.chars.filter { it.id !in have }
    val inits = remember { androidx.compose.runtime.mutableStateMapOf<String, String>() }
    val take = remember { androidx.compose.runtime.mutableStateMapOf<String, Boolean>().apply { free.forEach { put(it.id, true) } } }
    Title("Игроки в бой", size = 22.sp)
    Hint("Впиши, что выкинул игрок (уже с бонусом). Пусто — брошу за него к20 + инициатива.", Modifier.padding(top = 4.dp, bottom = 10.dp))
    if (free.isEmpty()) Hint(if (vm.chars.isEmpty()) "Персонажей с листом нет." else "Все персонажи уже в инициативе.")
    free.forEach { c ->
        val on = take[c.id] == true
        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp).alpha(if (on) 1f else 0.45f).clip(RoundedCornerShape(12.dp)).background(pal.panel2).border(1.dp, if (on) pal.gold else pal.line, RoundedCornerShape(12.dp)).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.press { take[c.id] = !on }) { Dot(on, size = 20.dp) }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(c.name, fontWeight = FontWeight.Bold, color = pal.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("бонус ${sg(c.init)}", fontSize = 12.sp, color = pal.muted)
            }
            Field("", inits[c.id] ?: "", Modifier.width(78.dp), number = true, placeholder = "🎲") { inits[c.id] = it.filter { ch -> ch.isDigit() || ch == '-' }.take(3) }
            Spacer(Modifier.width(6.dp))
            Sq("🎲", size = 44.dp) { inits[c.id] = "${d(20) + c.init}" }
        }
    }
    Spacer(Modifier.height(6.dp))
    Btn("＋ Игрок без листа (имя, хиты, КД)", Modifier.fillMaxWidth(), small = true) { ui.open(Sh.GmQuickPc) }
    Spacer(Modifier.height(12.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Btn("Отмена", Modifier.weight(1f), onClick = ui.close)
        Btn("Добавить", Modifier.weight(1.3f), gold = true, enabled = free.any { take[it.id] == true }) {
            vm.gmAddParty(free.filter { take[it.id] == true }.associate { it.id to inits[it.id]?.toIntOrNull() })
            ui.close()
        }
    }
}

/** Редактор стат-блока для бестиария. */
@Composable
fun BlockEditor(vm: AppVM, id: String?) {
    val pal = LocalPal.current
    val ui = LocalUi.current
    val b0 = vm.gm.blocks.firstOrNull { it.id == id } ?: StatBlock(name = "")
    var name by remember { mutableStateOf(b0.name) }
    var cr by remember { mutableStateOf(b0.cr) }
    var ac by remember { mutableStateOf("${b0.ac}") }
    var hp by remember { mutableStateOf("${b0.hp}") }
    var hpDice by remember { mutableStateOf(b0.hpDice) }
    var initB by remember { mutableStateOf("${b0.initBonus}") }
    var speed by remember { mutableStateOf(b0.speed) }
    val abil = remember { androidx.compose.runtime.mutableStateMapOf<String, String>().apply { ABIL.forEach { put(it.id, "${b0.abilities[it.id] ?: 10}") } } }
    val atks = remember { androidx.compose.runtime.mutableStateListOf<Attack>().apply { addAll(b0.attacks) } }
    var notes by remember { mutableStateOf(b0.notes) }
    Title(if (id == null) "Новый стат-блок" else "Стат-блок", size = 22.sp)
    Spacer(Modifier.height(12.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Field("Название", name, Modifier.weight(2f)) { name = it }
        Field("ПО", cr, Modifier.weight(1f)) { cr = it }
    }
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Field("КД", ac, Modifier.weight(1f), number = true) { ac = it }
        Field("Хиты", hp, Modifier.weight(1f), number = true) { hp = it }
        Field("Кость хитов", hpDice, Modifier.weight(1.3f), placeholder = "2к8+2") { hpDice = it }
    }
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Field("Бонус иниц.", initB, Modifier.weight(1f), number = true) { initB = it }
        Field("Скорость", speed, Modifier.weight(1.4f)) { speed = it }
    }
    Spacer(Modifier.height(10.dp))
    Caps("Характеристики", Modifier.padding(bottom = 6.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        ABIL.forEach { a -> Field(a.short, abil[a.id] ?: "10", Modifier.weight(1f), number = true) { abil[a.id] = it } }
    }
    Spacer(Modifier.height(12.dp))
    Caps("Атаки", Modifier.padding(bottom = 6.dp))
    atks.forEachIndexed { i, a ->
        Column(Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(12.dp)).background(pal.panel2).border(1.dp, pal.line, RoundedCornerShape(12.dp)).padding(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Field("Название", a.name, Modifier.weight(1.6f)) { v -> atks[i] = atks[i].copy(name = v) }
                Field("Бонус", a.bonus, Modifier.weight(1f)) { v -> atks[i] = atks[i].copy(bonus = v) }
                Sq("✕", size = 36.dp, color = pal.red, fontSize = 13.sp) { atks.removeAt(i) }
            }
            Spacer(Modifier.height(6.dp))
            Field("Урон", a.damage, placeholder = "1к6+2 рубящий") { v -> atks[i] = atks[i].copy(damage = v) }
        }
    }
    Btn("＋ Атака", Modifier.fillMaxWidth(), small = true) { atks.add(Attack("", "+0", "")) }
    Spacer(Modifier.height(10.dp))
    Field("Способности и заметки", notes, lines = 3) { notes = it }
    Spacer(Modifier.height(14.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        if (id != null) Btn("Удалить", Modifier.weight(1f), bg = pal.redBg, fg = pal.redTx, border = pal.red) { vm.gmDeleteBlock(id); ui.close() }
        else Btn("Отмена", Modifier.weight(1f), onClick = ui.close)
        Btn("Сохранить", Modifier.weight(1.3f), gold = true, enabled = name.isNotBlank()) {
            vm.gmSaveBlock(b0.copy(
                name = name.trim(), cr = cr.trim(), ac = ac.toIntOrNull() ?: 10, hp = maxOf(1, hp.toIntOrNull() ?: 1), hpDice = hpDice.trim(),
                initBonus = initB.toIntOrNull() ?: 0, speed = speed.trim(), abilities = ABIL.associate { it.id to (abil[it.id]?.toIntOrNull() ?: 10).coerceIn(1, 30) },
                attacks = atks.filter { it.name.isNotBlank() }.toList(), notes = notes.trim()
            ))
            vm.msg("Стат-блок «${name.trim()}» сохранён"); ui.close()
        }
    }
}

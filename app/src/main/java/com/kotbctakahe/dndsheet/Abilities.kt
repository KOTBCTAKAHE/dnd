@file:OptIn(ExperimentalLayoutApi::class)

package com.kotbctakahe.dndsheet

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val SOURCES = listOf("Класс", "Подкласс", "Вид", "Черта", "Предмет", "Другое")
private val DURS = listOf(0 to "нет", 1 to "1 р.", 10 to "1 мин", 100 to "10 мин", 600 to "1 час")

/** Одна форма: умение, его заряды и кнопка в «Бою». */
@Composable
fun AbilitySheet(vm: AppVM, c: Character, editName: String?, tpl: Tpl?) {
    val pal = LocalPal.current
    val ui = LocalUi.current
    val key = editName?.let { norm(it) }
    val f0 = key?.let { k -> c.features.firstOrNull { norm(it.name) == k } }
    val r0 = key?.let { k -> c.resources.firstOrNull { norm(it.name) == k } }
    val a0 = key?.let { k -> c.actions.firstOrNull { norm(it.name) == k } }

    var name by remember { mutableStateOf(tpl?.name ?: f0?.name ?: editName ?: "") }
    var src by remember { mutableStateOf(tpl?.src ?: f0?.source?.ifBlank { null } ?: "Класс") }
    var text by remember { mutableStateOf(tpl?.text ?: f0?.text ?: a0?.text ?: r0?.notes ?: "") }
    val tplMaxV = tpl?.let { tplMax(it.max, c) } ?: 0
    var hasRes by remember { mutableStateOf(if (tpl != null) tplMaxV > 0 else r0 != null) }
    var max by remember { mutableStateOf(if (tpl != null) maxOf(1, tplMaxV) else r0?.max ?: 1) }
    var short by remember { mutableStateOf(tpl?.short ?: r0?.shortRest ?: 0) }
    var isAct by remember { mutableStateOf(if (tpl != null) tpl.type.isNotEmpty() else a0 != null) }
    var type by remember { mutableStateOf(tpl?.type?.ifEmpty { null } ?: a0?.type ?: "bonus") }
    var dur by remember { mutableStateOf(tpl?.dur ?: a0?.dur ?: 0) }
    var conc by remember { mutableStateOf(tpl?.conc ?: a0?.conc ?: false) }
    var temp by remember { mutableStateOf(tpl?.temp ?: a0?.temp ?: 0) }
    var err by remember { mutableStateOf(false) }

    Row(verticalAlignment = Alignment.CenterVertically) {
        Title(if (editName == null) "Новое умение" else "Умение", Modifier.weight(1f), size = 22.sp)
        if (editName == null) Btn("📚 Из списка", small = true) { ui.open(Sh.Templates) }
    }
    Spacer(Modifier.height(12.dp))
    Field("Название", name) { name = it; err = false }
    if (err) Text("Напиши название", color = pal.red, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
    Spacer(Modifier.height(10.dp))
    Caps("Откуда", Modifier.padding(bottom = 6.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SOURCES.forEach { s -> Tag(s, src == s, color = pal.gold, onBg = pal.onBg, onFg = pal.gold2) { src = s } }
    }
    Spacer(Modifier.height(10.dp))
    Field("Что делает", text, lines = 3) { text = it }
    Spacer(Modifier.height(12.dp))

    ToggleCard("⚡ Есть заряды", "Ярость 2/2, Второе дыхание, очки ки…", hasRes, pal.gold) { hasRes = it }
    AnimatedVisibility(hasRes, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
        Column(Modifier.padding(start = 6.dp, top = 10.dp, bottom = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Сколько зарядов", Modifier.weight(1f), color = pal.text)
                Stepper(max, minW = 40.dp, onMinus = { max = maxOf(1, max - 1) }, onPlus = { max = minOf(999, max + 1) })
            }
            Spacer(Modifier.height(10.dp))
            Caps("Короткий отдых возвращает", Modifier.padding(bottom = 6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(0 to "ничего", 1 to "+1", 2 to "+2", -1 to "все").forEach { (v, l) -> Tag(l, short == v, color = pal.gold, onBg = pal.onBg, onFg = pal.gold2) { short = v } }
            }
            Hint("Длинный отдых всегда восстанавливает все заряды.", Modifier.padding(top = 6.dp))
        }
    }
    Spacer(Modifier.height(10.dp))
    ToggleCard("🎯 Кнопка в «Бою»", "Появится карточка с «Исп.»: тратит заряд и отмечает действие", isAct, pal.red) { isAct = it }
    AnimatedVisibility(isAct, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
        Column(Modifier.padding(start = 6.dp, top = 10.dp, bottom = 4.dp)) {
            Caps("Чем тратится", Modifier.padding(bottom = 6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ATYPES.forEach { (k, n) -> Tag(n, type == k, color = pal.gold, onBg = pal.onBg, onFg = pal.gold2) { type = k } }
            }
            Spacer(Modifier.height(10.dp))
            Caps("Длится", Modifier.padding(bottom = 6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                DURS.forEach { (v, l) -> Tag(l, dur == v, color = pal.gold, onBg = pal.onBg, onFg = pal.gold2) { dur = v } }
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Checkbox(conc, { conc = it }, colors = CheckboxDefaults.colors(checkedColor = pal.gold, checkmarkColor = pal.onGold, uncheckedColor = pal.muted))
                Text("Концентрация", Modifier.weight(1f), color = pal.text)
                Text("Врем. хиты", color = pal.muted, fontSize = 13.sp)
                Spacer(Modifier.width(8.dp))
                Stepper(temp, minW = 28.dp, onMinus = { temp = maxOf(0, temp - 1) }, onPlus = { temp += 1 })
            }
        }
    }
    Spacer(Modifier.height(16.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        if (editName != null) Btn("Удалить", Modifier.weight(1f), bg = pal.redBg, fg = pal.redTx, border = pal.red) {
            ui.open(Sh.Confirm("Удалить «$editName» вместе с зарядами и кнопкой?") { vm.deleteAbility(editName) })
        } else Btn("Отмена", Modifier.weight(1f), onClick = ui.close)
        Btn(if (editName == null) "Добавить" else "Сохранить", Modifier.weight(1f), gold = true) {
            val nm = name.trim()
            if (nm.isEmpty()) { err = true; return@Btn }
            val f = Feature(nm, src, text.trim())
            val r = if (hasRes) Resource(nm, max, 0, short, "") else null
            val a = if (isAct) Action(nm, type, text.trim(), if (hasRes) nm else "", dur, conc, temp) else null
            vm.saveAbility(editName, f, r, a)
            ui.close()
        }
    }
}

@Composable
private fun ToggleCard(title: String, hint: String, on: Boolean, color: androidx.compose.ui.graphics.Color, onChange: (Boolean) -> Unit) {
    val pal = LocalPal.current
    val bd by animateColorAsState(if (on) color else pal.line, label = "tgl")
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(pal.panel2).border(1.dp, bd, RoundedCornerShape(14.dp)).press { onChange(!on) }.padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold, color = pal.text)
            Text(hint, fontSize = 12.sp, color = pal.muted)
        }
        Switch(on, onChange, colors = SwitchDefaults.colors(checkedThumbColor = pal.onGold, checkedTrackColor = color, uncheckedThumbColor = pal.muted, uncheckedTrackColor = pal.panel, uncheckedBorderColor = pal.line))
    }
}

/** Список готовых умений: нажал — открылась заполненная форма, можно поправить. */
@Composable
fun TemplatesSheet(c: Character) {
    val pal = LocalPal.current
    val ui = LocalUi.current
    var q by remember { mutableStateOf("") }
    val cls = norm(c.cls)
    val list = TEMPLATES.filter { q.isBlank() || norm(it.name + " " + it.group).contains(norm(q)) }
        .sortedBy { if (norm(it.group) in cls || cls.contains(norm(it.group))) 0 else 1 }
    Title("Готовые умения", size = 22.sp)
    Hint("Правила 2024, кратко. Выбери — откроется форма, всё можно поправить.", Modifier.padding(top = 4.dp, bottom = 10.dp))
    Field("", q, placeholder = "Поиск: ярость, монах, черта…") { q = it }
    Spacer(Modifier.height(10.dp))
    list.groupBy { it.group }.forEach { (g, items) ->
        Caps(g, Modifier.padding(top = 8.dp, bottom = 6.dp), color = if (norm(g) in cls) pal.gold2 else pal.muted)
        items.forEach { t ->
            val have = c.features.any { norm(it.name) == norm(t.name) }
            Column(
                Modifier.fillMaxWidth().padding(bottom = 6.dp).clip(RoundedCornerShape(12.dp)).background(pal.panel2).border(1.dp, pal.line, RoundedCornerShape(12.dp))
                    .press { ui.open(Sh.Ability(null, t)) }.padding(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(t.name, Modifier.weight(1f), fontWeight = FontWeight.Bold, color = pal.text)
                    val mx = tplMax(t.max, c)
                    if (mx > 0) Chip("⚡ $mx", color = pal.gold, small = true)
                    if (t.type.isNotEmpty()) { Spacer(Modifier.width(4.dp)); Chip(ATYPES[t.type] ?: "", small = true) }
                    if (have) { Spacer(Modifier.width(4.dp)); Chip("уже есть", color = pal.green, small = true) }
                }
                Text(t.text, fontSize = 12.5.sp, color = pal.muted, maxLines = 2)
            }
        }
    }
}

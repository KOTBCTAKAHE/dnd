@file:OptIn(ExperimentalLayoutApi::class)

package com.kotbctakahe.dndsheet

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val QUICK_DUR = listOf("1" to "1 р.", "10" to "1 мин", "100" to "10 мин", "600" to "1 час")

@Composable
fun SheetContent(vm: AppVM, sheet: Sh) {
    val ui = LocalUi.current
    val c = vm.active
    when (sheet) {
        is Sh.Form -> if (c != null) FormFor(vm, c, sheet.kind, sheet.index)
        is Sh.Act -> if (c != null) ActionForm(vm, c, sheet.index)
        Sh.HpEdit -> if (c != null) FormSheet(
            "Хиты",
            listOf(F("cur", "Текущие", K.NUM), F("max", "Максимум", K.NUM), F("temp", "Временные", K.NUM)),
            mapOf("cur" to "${c.hp.current}", "max" to "${c.hp.max}", "temp" to "${c.hp.temp}"),
            isNew = true, onCancel = ui.close, onDelete = null
        ) { v -> vm.setHp(v["cur"]?.toIntOrNull() ?: c.hp.current, v["max"]?.toIntOrNull() ?: c.hp.max, v["temp"]?.toIntOrNull() ?: 0); ui.close() }
        Sh.Slots -> if (c != null) FormSheet(
            "Ячейки заклинаний",
            (1..9).map { F("$it", "$it круг", K.NUM) },
            (1..9).associate { "$it" to "${c.spellcasting.slots["$it"]?.max ?: 0}" },
            isNew = true, onCancel = ui.close, onDelete = null
        ) { v ->
            vm.edit { x ->
                val n = linkedMapOf<String, Slot>()
                for (l in 1..9) { val mx = maxOf(0, v["$l"]?.toIntOrNull() ?: 0); if (mx > 0) n["$l"] = Slot(mx, minOf(mx, x.spellcasting.slots["$l"]?.used ?: 0)) }
                x.copy(spellcasting = x.spellcasting.copy(slots = n))
            }
            ui.close()
        }
        Sh.Import -> ImportSheet(vm)
        is Sh.Export -> ExportSheet(sheet.text, sheet.name)
        Sh.Log -> if (c != null) LogSheet(vm, c)
        Sh.Themes -> ThemesSheet(vm)
        Sh.Rest -> RestSheet(vm)
        is Sh.Info -> InfoSheet(vm, sheet)
        Sh.HpPad -> if (c != null) HpPad(vm, c)
        is Sh.HpPadFor -> vm.chars.firstOrNull { it.id == sheet.id }?.let { HpPad(vm, it) }
        is Sh.Ability -> if (c != null) AbilitySheet(vm, c, sheet.name, sheet.tpl)
        Sh.Templates -> if (c != null) TemplatesSheet(c)
        Sh.LevelUp -> if (c != null) LevelUpSheet(vm, c)
        Sh.Dice -> DiceSheet(vm)
        Sh.GmAdd -> FormSheet(
            "Добавить монстров",
            listOf(F("name", "Название"), F("count", "Сколько", K.NUM, listOf("1" to "1", "2" to "2", "3" to "3", "4" to "4", "6" to "6")),
                F("hp", "Хиты каждого", K.NUM), F("ac", "КД", K.NUM), F("init", "Бонус к инициативе (бросок сам)", K.NUM)),
            mapOf("name" to "Гоблин", "count" to "1", "hp" to "7", "ac" to "15", "init" to "2"),
            isNew = true, saveLabel = "Добавить", onCancel = ui.close, onDelete = null
        ) { v -> vm.gmAddMonsters(v["name"].orEmpty().trim().ifBlank { "Монстр" }, v["count"]?.toIntOrNull() ?: 1, maxOf(1, v["hp"]?.toIntOrNull() ?: 1), v["ac"]?.toIntOrNull() ?: 10, v["init"]?.toIntOrNull() ?: 0); ui.close() }
        is Sh.GmEdit -> GmEditSheet(vm, sheet.id)
        Sh.Std -> StdSheet(vm)
        Sh.MoneyEdit -> if (c != null) FormSheet(
            "Деньги",
            listOf(F("cp", "Медные (ММ)", K.NUM), F("sp", "Серебряные (СМ)", K.NUM), F("ep", "Электрумовые (ЭМ)", K.NUM), F("gp", "Золотые (ЗМ)", K.NUM), F("pp", "Платиновые (ПМ)", K.NUM)),
            mapOf("cp" to "${c.money.cp}", "sp" to "${c.money.sp}", "ep" to "${c.money.ep}", "gp" to "${c.money.gp}", "pp" to "${c.money.pp}"),
            isNew = true, onCancel = ui.close, onDelete = null
        ) { v ->
            fun n(k: String) = maxOf(0, v[k]?.toIntOrNull() ?: 0)
            vm.edit { it.copy(money = Money(n("cp"), n("sp"), n("ep"), n("gp"), n("pp"))) }; ui.close()
        }
        Sh.Notes -> if (c != null) NotesSheet(vm, c)
        is Sh.Confirm -> {
            Title(sheet.text, size = 20.sp)
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Btn("Отмена", Modifier.weight(1f), onClick = ui.close)
                Btn("Да", Modifier.weight(1f), bg = LocalPal.current.redBg, fg = LocalPal.current.redTx, border = LocalPal.current.red) { ui.close(); sheet.yes() }
            }
        }
    }
}

@Composable
private fun FormFor(vm: AppVM, c: Character, kind: String, i: Int?) {
    val ui = LocalUi.current
    val isNew = i == null
    fun del(name: String, f: (Character) -> Character) = { ui.open(Sh.Confirm("Удалить «$name»?") { vm.edit(f = f) }) }
    when (kind) {
        "attack" -> {
            val a = i?.let { c.attacks.getOrNull(it) } ?: Attack(bonus = "+0")
            FormSheet(if (isNew) "Новая атака" else "Атака",
                listOf(F("name", "Название"), F("bonus", "Бонус атаки"), F("damage", "Урон"), F("notes", "Свойства, заметки", K.AREA)),
                mapOf("name" to a.name, "bonus" to a.bonus, "damage" to a.damage, "notes" to a.notes), isNew, onCancel = ui.close,
                onDelete = if (i != null) del(a.name) { x -> x.copy(attacks = x.attacks.dropAt(i)) } else null
            ) { v ->
                val n = Attack(v["name"].orEmpty().trim(), v["bonus"].orEmpty().trim(), v["damage"].orEmpty().trim(), v["notes"].orEmpty().trim())
                vm.edit { x -> x.copy(attacks = if (i == null) x.attacks + n else x.attacks.setAt(i, n)) }; ui.close()
            }
        }
        "res" -> {
            val r = i?.let { c.resources.getOrNull(it) } ?: Resource()
            FormSheet(if (isNew) "Новые заряды" else "Заряды",
                listOf(F("name", "Название"), F("max", "Максимум", K.NUM),
                    F("short", "Короткий отдых", K.CHOICE, listOf("0" to "Ничего", "1" to "+1 заряд", "2" to "+2 заряда", "-1" to "Все заряды")),
                    F("notes", "Описание", K.AREA)),
                mapOf("name" to r.name, "max" to "${r.max}", "short" to "${r.shortRest}", "notes" to r.notes), isNew, onCancel = ui.close,
                onDelete = if (i != null) del(r.name) { x -> x.copy(resources = x.resources.dropAt(i)) } else null
            ) { v ->
                val mx = maxOf(0, v["max"]?.toIntOrNull() ?: 1)
                val n = Resource(v["name"].orEmpty().trim(), mx, minOf(r.used, mx), v["short"]?.toIntOrNull() ?: 0, v["notes"].orEmpty().trim())
                vm.edit { x ->
                    val acts = if (i != null && r.name != n.name) x.actions.map { a -> if (norm(a.res) == norm(r.name)) a.copy(res = n.name) else a } else x.actions
                    x.copy(resources = if (i == null) x.resources + n else x.resources.setAt(i, n), actions = acts)
                }; ui.close()
            }
        }
        "spell" -> {
            val s = i?.let { c.spellcasting.spells.getOrNull(it) } ?: Spell()
            FormSheet(if (isNew) "Новое заклинание" else "Заклинание",
                listOf(F("name", "Название"), F("level", "Круг (0 — заговор)", K.NUM), F("notes", "Описание", K.AREA)),
                mapOf("name" to s.name, "level" to "${s.level}", "notes" to s.notes), isNew, onCancel = ui.close,
                onDelete = if (i != null) del(s.name) { x -> x.copy(spellcasting = x.spellcasting.copy(spells = x.spellcasting.spells.dropAt(i))) } else null
            ) { v ->
                val n = s.copy(name = v["name"].orEmpty().trim(), level = (v["level"]?.toIntOrNull() ?: 0).coerceIn(0, 9), notes = v["notes"].orEmpty().trim())
                vm.edit { x -> x.copy(spellcasting = x.spellcasting.copy(spells = if (i == null) x.spellcasting.spells + n else x.spellcasting.spells.setAt(i, n))) }; ui.close()
            }
        }
        "item" -> {
            val it0 = i?.let { c.inventory.getOrNull(it) } ?: Item()
            FormSheet(if (isNew) "Новый предмет" else "Предмет",
                listOf(F("name", "Название"), F("qty", "Количество", K.NUM), F("notes", "Заметки", K.AREA)),
                mapOf("name" to it0.name, "qty" to "${it0.qty}", "notes" to it0.notes), isNew, onCancel = ui.close,
                onDelete = if (i != null) del(it0.name) { x -> x.copy(inventory = x.inventory.dropAt(i)) } else null
            ) { v ->
                val n = Item(v["name"].orEmpty().trim(), maxOf(0, v["qty"]?.toIntOrNull() ?: 1), v["notes"].orEmpty().trim())
                vm.edit { x -> x.copy(inventory = if (i == null) x.inventory + n else x.inventory.setAt(i, n)) }; ui.close()
            }
        }
        "feat" -> {
            val f = i?.let { c.features.getOrNull(it) } ?: Feature()
            FormSheet(if (isNew) "Новое умение" else "Умение",
                listOf(F("name", "Название"), F("source", "Источник (класс, вид, черта)"), F("text", "Описание", K.AREA)),
                mapOf("name" to f.name, "source" to f.source, "text" to f.text), isNew, onCancel = ui.close,
                onDelete = if (i != null) del(f.name) { x -> x.copy(features = x.features.dropAt(i)) } else null
            ) { v ->
                val n = Feature(v["name"].orEmpty().trim(), v["source"].orEmpty().trim(), v["text"].orEmpty().trim())
                vm.edit { x -> x.copy(features = if (i == null) x.features + n else x.features.setAt(i, n)) }; ui.close()
            }
        }
        "effect" -> FormSheet("Новый эффект",
            listOf(F("name", "Название (Благословение, Яд…)"), F("rounds", "Раундов", K.NUM, QUICK_DUR), F("conc", "Концентрация", K.BOOL)),
            mapOf("name" to "", "rounds" to "10", "conc" to "0"), true, saveLabel = "Добавить", onCancel = ui.close, onDelete = null
        ) { v -> vm.addEffect(v["name"].orEmpty().trim(), maxOf(1, v["rounds"]?.toIntOrNull() ?: 1), v["conc"] == "1"); ui.close() }
    }
}

@Composable
private fun ActionForm(vm: AppVM, c: Character, i: Int?) {
    val ui = LocalUi.current
    val a = i?.let { c.actions.getOrNull(it) } ?: Action()
    FormSheet(if (i == null) "Новое действие" else "Действие",
        listOf(
            F("name", "Название"),
            F("type", "Когда", K.CHOICE, ATYPES.entries.map { it.key to it.value }),
            F("text", "Описание", K.AREA),
            F("res", "Тратит заряд", K.CHOICE, listOf("" to "не тратит") + c.resources.map { it.name to it.name }),
            F("dur", "Длится, раундов (0 — нет)", K.NUM, listOf("0" to "нет") + QUICK_DUR),
            F("temp", "Даёт временные хиты", K.NUM),
            F("conc", "Требует концентрации", K.BOOL),
        ),
        mapOf("name" to a.name, "type" to a.type, "text" to a.text, "res" to a.res, "dur" to "${a.dur}", "temp" to "${a.temp}", "conc" to if (a.conc) "1" else "0"),
        i == null, onCancel = ui.close,
        onDelete = if (i != null) ({ ui.open(Sh.Confirm("Удалить действие «${a.name}»?") { vm.edit { x -> x.copy(actions = x.actions.dropAt(i)) } }) }) else null
    ) { v ->
        val n = Action(v["name"].orEmpty().trim(), v["type"] ?: "action", v["text"].orEmpty().trim(), v["res"].orEmpty(),
            maxOf(0, v["dur"]?.toIntOrNull() ?: 0), v["conc"] == "1", maxOf(0, v["temp"]?.toIntOrNull() ?: 0))
        vm.edit { x -> x.copy(actions = if (i == null) x.actions + n else x.actions.setAt(i, n)) }; ui.close()
    }
}

@Composable
private fun ImportSheet(vm: AppVM) {
    val pal = LocalPal.current
    val ui = LocalUi.current
    var text by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }
    Title("Добавить персонажа", size = 22.sp)
    Spacer(Modifier.height(6.dp))
    Hint("Вставь JSON или обычный текст листа («Имя: …», «Сила: 17 (+3)», умения с [2/2]…) — разберу сам.")
    Spacer(Modifier.height(12.dp))
    Field("", text, lines = 8, mono = true, placeholder = "Имя: Борг\nКласс и уровень: Варвар, 1\nСила: 17 (+3)\n…") { text = it; err = null }
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Btn("📋 Вставить", Modifier.weight(1f)) { val t = ui.paste(); if (t.isBlank()) err = "Буфер обмена пуст" else { text = t; err = null } }
        Btn("📁 Файл", Modifier.weight(1f)) { ui.pickFile() }
    }
    err?.let { Spacer(Modifier.height(8.dp)); Text(it, color = pal.red, fontSize = 13.sp) }
    Spacer(Modifier.height(10.dp))
    Btn("Импортировать", Modifier.fillMaxWidth(), gold = true) { val e = vm.doImport(text); if (e == null) ui.close() else err = e }
    Spacer(Modifier.height(8.dp))
    Btn("Создать пустого и заполнить вручную", Modifier.fillMaxWidth(), small = true) { ui.close(); vm.newChar() }
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Btn("Формат JSON", Modifier.weight(1f), small = true) { ui.open(Sh.Info("Формат JSON", "Обязательно только имя. Навыки: 1 — владение, 2 — компетентность. Заряды: shortRest 0/1/2 или \"all\". Действия: type = action / bonus / reaction / special.\n\nПример — Борг:\n\n" + ui.example())) }
        Btn("Пример: Борг", Modifier.weight(1f), small = true) { val e = vm.doImport(ui.example()); if (e == null) ui.close() else err = e }
    }
}

@Composable
private fun ExportSheet(text: String, name: String) {
    val pal = LocalPal.current
    val ui = LocalUi.current
    var shown = text.replace(Regex("\"data:image[^\"]{40,}\""), "\"data:image… (портрет)\"")
    if (shown.length > 8000) shown = shown.take(8000) + "\n…"
    Title("Экспорт JSON", size = 22.sp)
    Spacer(Modifier.height(12.dp))
    Box(Modifier.fillMaxWidth().heightIn(max = 320.dp).clip(RoundedCornerShape(12.dp)).background(pal.sunk).border(1.dp, pal.line, RoundedCornerShape(12.dp)).verticalScroll(rememberScrollState()).horizontalScroll(rememberScrollState()).padding(10.dp)) {
        Text(shown, fontFamily = FontFamily.Monospace, fontSize = 11.5.sp, color = pal.text)
    }
    Spacer(Modifier.height(12.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Btn("📋 Копия", Modifier.weight(1f)) { ui.copy(text) }
        Btn("↗ Отправить", Modifier.weight(1f)) { ui.share(text) }
        Btn("💾 Файл", Modifier.weight(1f), gold = true) { ui.saveFile(text, name.replace(Regex("[^\\wа-яёА-ЯЁ\\- ]"), "_") + ".json") }
    }
}

@Composable
private fun LogSheet(vm: AppVM, c: Character) {
    val pal = LocalPal.current
    val ui = LocalUi.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Title("Журнал хитов", Modifier.weight(1f), size = 22.sp)
        if (c.log.isNotEmpty()) Btn("Очистить", small = true) { ui.open(Sh.Confirm("Очистить журнал хитов?") { vm.clearLog() }) }
    }
    Spacer(Modifier.height(12.dp))
    if (c.log.isEmpty()) { Hint("Пока пусто. Урон и лечение будут появляться здесь."); return }
    val dmg = c.log.filter { it.k == "dmg" }.sumOf { it.v }
    val hl = c.log.filter { it.k == "heal" }.sumOf { it.v }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Panel(Modifier.weight(1f), padding = 10.dp) { Caps("Получено урона"); Text("$dmg", fontFamily = androidx.compose.ui.text.font.FontFamily.Serif, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp, color = pal.red) }
        Panel(Modifier.weight(1f), padding = 10.dp) { Caps("Вылечено"); Text("$hl", fontFamily = androidx.compose.ui.text.font.FontFamily.Serif, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp, color = pal.green) }
    }
    Spacer(Modifier.height(8.dp))
    Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
        c.log.forEach { e ->
            val (bg, fg) = when (e.k) { "dmg" -> pal.redBg to pal.redTx; "heal" -> pal.greenBg to pal.greenTx; "temp" -> pal.blueBg to pal.blueTx; else -> pal.panel2 to pal.muted }
            Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.width(60.dp).clip(RoundedCornerShape(10.dp)).background(bg).padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
                    Text(logLabel(e), fontFamily = androidx.compose.ui.text.font.FontFamily.Serif, fontWeight = FontWeight.ExtraBold, color = fg, fontSize = 16.sp)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(e.src.ifBlank { when (e.k) { "dmg" -> "Урон"; "heal" -> "Лечение"; "temp" -> "Временные хиты"; "rest" -> "Отдых"; else -> "Правка" } }, fontWeight = FontWeight.SemiBold, color = pal.text)
                    Text(logChange(e), fontSize = 12.5.sp, color = pal.muted)
                }
                Text(fmtTime(e.t), fontSize = 12.sp, color = pal.muted)
            }
        }
    }
}

@Composable
private fun ThemesSheet(vm: AppVM) {
    val pal = LocalPal.current
    Title("Оформление", size = 22.sp)
    Spacer(Modifier.height(14.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        THEMES.forEach { (key, v) ->
            val (name, p) = v
            val on = vm.theme == key
            Column(
                Modifier.weight(1f).press { vm.setThemeName(key) }.clip(RoundedCornerShape(16.dp)).border(if (on) 2.5.dp else 1.dp, if (on) pal.gold else pal.line, RoundedCornerShape(16.dp)).padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(Modifier.fillMaxWidth().height(70.dp).clip(RoundedCornerShape(11.dp)).background(p.bg).border(1.dp, Color(0x22000000), RoundedCornerShape(11.dp)).padding(8.dp), verticalArrangement = Arrangement.Bottom) {
                    Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(p.panel))
                    Spacer(Modifier.height(4.dp))
                    Box(Modifier.fillMaxWidth(0.7f).height(8.dp).clip(RoundedCornerShape(4.dp)).background(p.gold))
                    Spacer(Modifier.height(4.dp))
                    Box(Modifier.fillMaxWidth(0.45f).height(8.dp).clip(RoundedCornerShape(4.dp)).background(p.red))
                }
                Spacer(Modifier.height(8.dp))
                Text(name, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = pal.text)
            }
        }
    }
}

@Composable
private fun RestSheet(vm: AppVM) {
    val ui = LocalUi.current
    Title("Отдых", size = 22.sp)
    Spacer(Modifier.height(12.dp))
    Panel(Modifier.fillMaxWidth(), bg = LocalPal.current.panel2) {
        Text("☕ Короткий отдых", fontWeight = FontWeight.Bold)
        Hint("Восстанавливает заряды с пометкой «короткий отдых». Кости хитов трать на вкладке «Бой».", Modifier.padding(vertical = 6.dp))
        Btn("Отдохнуть 1 час", Modifier.fillMaxWidth()) { vm.shortRest(); ui.close() }
    }
    Spacer(Modifier.height(10.dp))
    Panel(Modifier.fillMaxWidth(), bg = LocalPal.current.panel2) {
        Text("🌙 Длинный отдых", fontWeight = FontWeight.Bold)
        Hint("Все хиты и кости хитов, ячейки и заряды, −1 истощение. Временные хиты, эффекты и бой сбрасываются.", Modifier.padding(vertical = 6.dp))
        Btn("Отдохнуть 8 часов", Modifier.fillMaxWidth(), gold = true) { vm.longRest(); ui.close() }
    }
}

@Composable
private fun InfoSheet(vm: AppVM, s: Sh.Info) {
    val ui = LocalUi.current
    Title(s.title, size = 22.sp)
    Spacer(Modifier.height(10.dp))
    Column(Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState())) {
        Text(s.text, fontSize = if (s.text.length > 600) 12.sp else 15.sp, fontFamily = if (s.text.length > 600) FontFamily.Monospace else null, color = LocalPal.current.text)
    }
    if (s.mark != null) {
        Spacer(Modifier.height(16.dp))
        Btn(if (s.mark == "action") "Отметить: действие потрачено" else "Отметить: реакция потрачена", Modifier.fillMaxWidth(), gold = true) {
            vm.edit(undo = false) { x -> x.copy(turn = if (s.mark == "action") x.turn.copy(action = true) else x.turn.copy(reaction = true)) }
            ui.close()
        }
    }
}

/* ---------- калькулятор хитов ---------- */
@Composable
private fun HpPad(vm: AppVM, c: Character) {
    val pal = LocalPal.current
    val ui = LocalUi.current
    var num by remember { mutableStateOf("") }
    var src by remember { mutableStateOf("") }
    val n = num.toIntOrNull() ?: 0
    Row(verticalAlignment = Alignment.CenterVertically) {
        Title(if (vm.activeId == c.id) "Хиты" else c.name, Modifier.weight(1f), size = 22.sp)
        Text("${c.hp.current} / ${c.hp.max}" + if (c.hp.temp > 0) "  🛡${c.hp.temp}" else "", color = pal.muted, fontWeight = FontWeight.SemiBold)
    }
    Spacer(Modifier.height(10.dp))
    Box(Modifier.fillMaxWidth().height(72.dp).clip(RoundedCornerShape(16.dp)).background(pal.sunk).border(1.dp, pal.line, RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) {
        Rolling(n, androidx.compose.ui.text.TextStyle(fontFamily = Serif, fontWeight = FontWeight.ExtraBold, fontSize = 44.sp, color = if (n == 0) pal.muted else pal.text))
    }
    if (n > 0) {
        val afterDmg = run { val t = minOf(c.hp.temp, n); maxOf(0, c.hp.current - (n - t)) }
        val afterHeal = minOf(c.hp.max, c.hp.current + n)
        Text("урон → $afterDmg · лечение → $afterHeal", Modifier.fillMaxWidth().padding(top = 6.dp), color = pal.muted, fontSize = 12.5.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
    Spacer(Modifier.height(10.dp))
    val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "C", "0", "⌫")
    keys.chunked(3).forEach { row ->
        Row(Modifier.padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { k ->
                Box(
                    Modifier.weight(1f).height(54.dp).press {
                        num = when (k) { "C" -> ""; "⌫" -> num.dropLast(1); else -> (num + k).trimStart('0').take(4) }
                    }.clip(RoundedCornerShape(14.dp)).background(pal.panel2).border(1.dp, pal.line, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) { Text(k, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = if (k == "C" || k == "⌫") pal.muted else pal.text) }
            }
        }
    }
    Field("", src, placeholder = "от кого или чего (необязательно)") { src = it }
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Btn("Урон", Modifier.weight(1f), bg = pal.redBg, fg = pal.redTx, border = pal.red, enabled = n > 0) { vm.damage(n, src.trim(), c.id); ui.close() }
        Btn("Лечение", Modifier.weight(1f), bg = pal.greenBg, fg = pal.greenTx, border = pal.green, enabled = n > 0) { vm.heal(n, src.trim(), c.id); ui.close() }
        Btn("Врем. хиты", Modifier.weight(1f), bg = pal.blueBg, fg = pal.blueTx, border = pal.blue) { vm.setTemp(n, src.trim(), c.id); ui.close() }
    }
    Spacer(Modifier.height(12.dp))
    if (vm.activeId == c.id) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Btn("Журнал", Modifier.weight(1f), small = true) { ui.open(Sh.Log) }
        Btn("Задать вручную", Modifier.weight(1f), small = true) { ui.open(Sh.HpEdit) }
    }
}

@Composable
private fun StdSheet(vm: AppVM) {
    val pal = LocalPal.current
    val ui = LocalUi.current
    Title("Базовые действия", size = 22.sp)
    Hint("Нажми, чтобы отметить действие или реакцию потраченными.", Modifier.padding(top = 4.dp, bottom = 10.dp))
    (STD_ACTION.map { Triple(it.first, it.second, "action") } + STD_REACTION.map { Triple(it.first, it.second, "reaction") }).forEach { (n, d, t) ->
        Column(
            Modifier.fillMaxWidth().padding(bottom = 6.dp).clip(RoundedCornerShape(12.dp)).background(pal.panel2).border(1.dp, if (t == "reaction") pal.blue else pal.line, RoundedCornerShape(12.dp))
                .press {
                    vm.edit(undo = false) { x -> x.copy(turn = if (t == "action") x.turn.copy(action = true) else x.turn.copy(reaction = true)) }
                    vm.msg("$n: " + if (t == "action") "действие потрачено" else "реакция потрачена"); ui.close()
                }.padding(10.dp)
        ) {
            Text(n + if (t == "reaction") " · реакция" else "", fontWeight = FontWeight.Bold, color = pal.text)
            Text(d, fontSize = 12.5.sp, color = pal.muted)
        }
    }
}

@Composable
private fun NotesSheet(vm: AppVM, c: Character) {
    val ui = LocalUi.current
    var t by remember { mutableStateOf(c.notes) }
    Title("Заметки", size = 22.sp)
    Spacer(Modifier.height(10.dp))
    Field("", t, lines = 10) { t = it }
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Btn("Отмена", Modifier.weight(1f), onClick = ui.close)
        Btn("Сохранить", Modifier.weight(1f), gold = true) { vm.edit { it.copy(notes = t) }; ui.close() }
    }
}

@file:OptIn(ExperimentalLayoutApi::class)

package com.kotbctakahe.dndsheet

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class NewFeat(val name: String, val text: String, val charges: Int, val type: String)

/** Мастер повышения уровня: шаг 1 — всё подготовлено и можно поправить, шаг 2 — проверка и «Применить». */
@Composable
fun LevelUpSheet(vm: AppVM, c: Character) {
    val pal = LocalPal.current
    val ui = LocalUi.current
    if (c.level >= 20) { Title("Уровень 20 — максимум", size = 22.sp); Spacer(Modifier.height(12.dp)); Btn("Понятно", Modifier.fillMaxWidth(), onClick = ui.close); return }
    val nl = c.level + 1
    val sides = dieSides(c.hitDice.die)
    val conM = c.m("con")
    val tough = c.features.any { val n = norm(it.name); "крепыш" in n || "tough" in n }
    val avg = sides / 2 + 1

    var step by remember { mutableStateOf(1) }
    var rolled by remember { mutableStateOf("") }
    var useRoll by remember { mutableStateOf(false) }
    val base = if (useRoll) (rolled.toIntOrNull() ?: 0).coerceIn(0, sides) else avg
    val autoGain = maxOf(1, base + conM) + (if (tough) 2 else 0)
    var gainOverride by remember { mutableStateOf<Int?>(null) }
    val gain = gainOverride ?: autoGain

    val resMax = remember { mutableStateListOf<Int>().apply { c.resources.forEach { add(suggestResMax(it, c, nl) ?: it.max) } } }
    val table = slotTable(c.cls, nl)
    val slots = remember { mutableStateMapOf<Int, Int>().apply { (1..9).forEach { l -> put(l, table[l] ?: c.spellcasting.slots["$l"]?.max ?: 0) } } }
    val abil = remember { mutableStateMapOf<String, Int>().apply { ABIL.forEach { put(it.id, c.score(it.id)) } } }
    var subclass by remember { mutableStateOf(c.subclass) }
    val feats = remember { mutableStateListOf<NewFeat>() }
    var fName by remember { mutableStateOf("") }
    var fText by remember { mutableStateOf("") }
    var fCharges by remember { mutableStateOf(0) }
    var fType by remember { mutableStateOf("") }

    fun build(): Character {
        var n = c.copy(
            level = nl,
            hp = c.hp.copy(max = c.hp.max + gain, current = c.hp.current + gain),
            hitDice = c.hitDice.copy(total = c.hitDice.total + 1),
            resources = c.resources.mapIndexed { i, r -> val m = resMax.getOrElse(i) { r.max }; r.copy(max = m, used = minOf(r.used, m)) },
            spellcasting = c.spellcasting.copy(slots = (1..9).mapNotNull { l -> val m = slots[l] ?: 0; if (m > 0) "$l" to Slot(m, minOf(m, c.spellcasting.slots["$l"]?.used ?: 0)) else null }.toMap()),
            abilities = c.abilities + abil.toMap(),
            subclass = subclass.trim(),
        )
        feats.forEach { f ->
            n = n.copy(features = n.features + Feature(f.name, "Класс", f.text))
            if (f.charges > 0) n = n.copy(resources = n.resources + Resource(f.name, f.charges, 0, 0, ""))
            if (f.type.isNotEmpty()) n = n.copy(actions = n.actions + Action(f.name, f.type, f.text, if (f.charges > 0) f.name else ""))
        }
        return n
    }

    AnimatedContent(step, label = "lvl", transitionSpec = {
        if (targetState > initialState) (slideInHorizontally { it / 3 } + fadeIn()) togetherWith (slideOutHorizontally { -it / 3 } + fadeOut())
        else (slideInHorizontally { -it / 3 } + fadeIn()) togetherWith (slideOutHorizontally { it / 3 } + fadeOut())
    }) { st ->
        Column {
            // Шапка: 1 → 2
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Brush.linearGradient(listOf(pal.onBg, pal.panel2))).border(1.dp, pal.gold, RoundedCornerShape(18.dp)).padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Caps(if (st == 1) "Новый уровень · шаг 1 из 2" else "Проверь и подтверди · шаг 2 из 2", color = pal.gold2)
                        Text("${c.name}", fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = pal.text)
                    }
                    Text("${c.level}", fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 26.sp, color = pal.muted)
                    Text("  →  ", fontSize = 20.sp, color = pal.muted)
                    Text("$nl", fontFamily = Serif, fontWeight = FontWeight.ExtraBold, fontSize = 34.sp, color = pal.gold2)
                }
            }
            Spacer(Modifier.height(14.dp))
            if (st == 1) {
                // Хиты
                Sec("❤ Хиты") {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Tag("Среднее: $avg", !useRoll, color = pal.gold, onBg = pal.onBg, onFg = pal.gold2) { useRoll = false; gainOverride = null }
                        Tag("Я бросил к$sides", useRoll, color = pal.gold, onBg = pal.onBg, onFg = pal.gold2) { useRoll = true; gainOverride = null }
                    }
                    if (useRoll) { Spacer(Modifier.height(8.dp)); Field("Что выпало на к$sides", rolled, number = true) { rolled = it.filter { ch -> ch.isDigit() }.take(2); gainOverride = null } }
                    Spacer(Modifier.height(8.dp))
                    Hint("$base ${sg(conM)} ТЕЛ" + (if (tough) " +2 Крепыш" else "") + " = ${autoGain}")
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Прибавка к максимуму", Modifier.weight(1f), color = pal.text)
                        Stepper(gain, minW = 44.dp, fmt = { "+$it" }, onMinus = { gainOverride = maxOf(1, gain - 1) }, onPlus = { gainOverride = gain + 1 })
                    }
                    Hint("Хиты: ${c.hp.max} → ${c.hp.max + gain}. Кости хитов: ${c.hitDice.total}${dieRu(c.hitDice.die)} → ${c.hitDice.total + 1}${dieRu(c.hitDice.die)}." +
                        if (pbOf(nl) != pbOf(c.level) && c.proficiencyBonus == null) " Бонус мастерства: ${sg(pbOf(c.level))} → ${sg(pbOf(nl))}!" else "", Modifier.padding(top = 4.dp))
                }
                if (nl == 3 || c.subclass.isBlank() || "с 3" in c.subclass) Sec("🏷 Подкласс") {
                    if (nl == 3) Hint("На 3 уровне выбирается подкласс.", Modifier.padding(bottom = 6.dp))
                    Field("Подкласс", subclass) { subclass = it }
                }
                if (nl in ASI_LEVELS) Sec("📈 Увеличение характеристик") {
                    Hint("На этом уровне: +2 к одной характеристике, +1 к двум или черта (добавь её ниже).", Modifier.padding(bottom = 8.dp))
                    ABIL.chunked(3).forEach { row ->
                        Row(Modifier.padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            row.forEach { a ->
                                val v = abil[a.id] ?: 10; val d = v - c.score(a.id)
                                Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(pal.panel2).border(1.dp, if (d > 0) pal.gold else pal.line, RoundedCornerShape(12.dp)).padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(a.short + if (d != 0) "  ${sg(d)}" else "", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (d > 0) pal.gold2 else pal.muted)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Sq("−", size = 26.dp, fontSize = 14.sp) { abil[a.id] = maxOf(1, v - 1) }
                                        Text("$v", Modifier.width(30.dp), fontWeight = FontWeight.Bold, color = pal.text, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                                        Sq("+", size = 26.dp, fontSize = 14.sp) { abil[a.id] = minOf(20, v + 1) }
                                    }
                                }
                            }
                        }
                    }
                }
                if (c.resources.isNotEmpty()) Sec("⚡ Заряды") {
                    Hint("Подставил по таблицам 2024 где знаю — поправь, если надо.", Modifier.padding(bottom = 6.dp))
                    c.resources.forEachIndexed { i, r ->
                        val m = resMax.getOrElse(i) { r.max }
                        Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(r.name, color = pal.text, fontWeight = FontWeight.SemiBold)
                                Text(if (m != r.max) "${r.max} → $m" else "без изменений", fontSize = 12.sp, color = if (m != r.max) pal.gold2 else pal.muted)
                            }
                            Stepper(m, minW = 36.dp, onMinus = { resMax[i] = maxOf(0, m - 1) }, onPlus = { resMax[i] = m + 1 })
                        }
                    }
                }
                if (c.hasMagic || table.isNotEmpty()) Sec("✨ Ячейки заклинаний") {
                    if (table.isNotEmpty()) Hint("По таблице класса «${c.cls}». Поправь, если у тебя мультикласс.", Modifier.padding(bottom = 6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        (1..9).filter { l -> (slots[l] ?: 0) > 0 || (c.spellcasting.slots["$l"]?.max ?: 0) > 0 || l <= (slots.filterValues { it > 0 }.keys.maxOrNull() ?: 0) + 1 }.forEach { l ->
                            val m = slots[l] ?: 0; val old = c.spellcasting.slots["$l"]?.max ?: 0
                            Column(Modifier.clip(RoundedCornerShape(12.dp)).background(pal.panel2).border(1.dp, if (m != old) pal.violet else pal.line, RoundedCornerShape(12.dp)).padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("$l круг" + if (m != old) "  $old→$m" else "", fontSize = 11.sp, color = if (m != old) pal.violet else pal.muted, fontWeight = FontWeight.Bold)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Sq("−", size = 26.dp, fontSize = 14.sp) { slots[l] = maxOf(0, m - 1) }
                                    Text("$m", Modifier.width(24.dp), fontWeight = FontWeight.Bold, color = pal.text, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                                    Sq("+", size = 26.dp, fontSize = 14.sp) { slots[l] = m + 1 }
                                }
                            }
                        }
                    }
                }
                Sec("✦ Новые умения") {
                    feats.forEachIndexed { i, f ->
                        Row(Modifier.fillMaxWidth().padding(bottom = 6.dp).clip(RoundedCornerShape(10.dp)).background(pal.panel2).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(f.name, fontWeight = FontWeight.Bold, color = pal.text)
                                Text(listOfNotNull(if (f.charges > 0) "⚡ ${f.charges}" else null, ATYPES[f.type]).joinToString(" · ").ifBlank { "пассивное" }, fontSize = 12.sp, color = pal.muted)
                            }
                            Sq("✕", size = 30.dp, color = pal.red, fontSize = 13.sp) { feats.removeAt(i) }
                        }
                    }
                    Field("Название", fName) { fName = it }
                    Spacer(Modifier.height(6.dp))
                    Field("Что делает (необязательно)", fText, lines = 2) { fText = it }
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Заряды", Modifier.weight(1f), color = pal.text)
                        Stepper(fCharges, minW = 30.dp, onMinus = { fCharges = maxOf(0, fCharges - 1) }, onPlus = { fCharges += 1 })
                    }
                    Spacer(Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Tag("пассивное", fType.isEmpty(), color = pal.gold, onBg = pal.onBg, onFg = pal.gold2) { fType = "" }
                        ATYPES.forEach { (k, n) -> Tag(n, fType == k, color = pal.gold, onBg = pal.onBg, onFg = pal.gold2) { fType = k } }
                    }
                    Spacer(Modifier.height(8.dp))
                    Btn("＋ Добавить в список", Modifier.fillMaxWidth(), small = true, enabled = fName.isNotBlank()) {
                        feats.add(NewFeat(fName.trim(), fText.trim(), fCharges, fType)); fName = ""; fText = ""; fCharges = 0; fType = ""
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Btn("Отмена", Modifier.weight(1f), onClick = ui.close)
                    Btn("Далее: проверить ›", Modifier.weight(1.4f), gold = true) { step = 2 }
                }
            } else {
                val n = build()
                val rows = buildList {
                    add("Уровень" to "${c.level} → $nl")
                    add("Максимум хитов" to "${c.hp.max} → ${n.hp.max}  (+$gain)")
                    add("Текущие хиты" to "${c.hp.current} → ${n.hp.current}")
                    add("Кости хитов" to "${c.hitDice.total}${dieRu(c.hitDice.die)} → ${n.hitDice.total}${dieRu(c.hitDice.die)}")
                    if (n.pb != c.pb) add("Бонус мастерства" to "${sg(c.pb)} → ${sg(n.pb)}")
                    ABIL.forEach { a -> if (n.score(a.id) != c.score(a.id)) add(a.full to "${c.score(a.id)} → ${n.score(a.id)}") }
                    if (n.subclass != c.subclass && n.subclass.isNotBlank()) add("Подкласс" to n.subclass)
                    c.resources.forEachIndexed { i, r -> val m = n.resources[i].max; if (m != r.max) add(r.name to "${r.max} → $m") }
                    (1..9).forEach { l -> val o = c.spellcasting.slots["$l"]?.max ?: 0; val m = n.spellcasting.slots["$l"]?.max ?: 0; if (o != m) add("Ячейки $l круга" to "$o → $m") }
                    feats.forEach { add("Новое умение" to it.name) }
                }
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(pal.panel2).border(1.dp, pal.line, RoundedCornerShape(16.dp)).padding(12.dp)) {
                    rows.forEach { (k, v) ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(k, Modifier.weight(1f), color = pal.muted, fontSize = 14.sp)
                            Text(v, color = pal.text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }
                }
                Hint("Если что-то не так — «Назад» и поправь. После применения можно отменить через «Отменить».", Modifier.padding(top = 8.dp))
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Btn("‹ Назад", Modifier.weight(1f)) { step = 1 }
                    Btn("✓ Применить", Modifier.weight(1.4f), gold = true) {
                        vm.applyLevelUp(n, "Уровень $nl! Хиты +$gain → ${n.hp.max}" + if (feats.isNotEmpty()) " · новых умений: ${feats.size}" else "")
                        ui.close()
                    }
                }
            }
        }
    }
}

@Composable
private fun Sec(title: String, content: @Composable () -> Unit) {
    val pal = LocalPal.current
    Column(Modifier.fillMaxWidth().padding(bottom = 12.dp).clip(RoundedCornerShape(16.dp)).background(pal.panel).border(1.dp, pal.line, RoundedCornerShape(16.dp)).padding(12.dp)) {
        Text(title, fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = pal.text, modifier = Modifier.padding(bottom = 8.dp))
        content()
    }
}

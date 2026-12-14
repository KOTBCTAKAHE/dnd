package com.kotbctakahe.dndsheet

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import java.io.File

data class Msg(val text: String, val undo: Boolean = false, val long: Boolean = false)

class AppVM(app: Application) : AndroidViewModel(app) {
    private val file = File(app.filesDir, "state.json")

    var chars by mutableStateOf(listOf<Character>()); private set
    var activeId by mutableStateOf<String?>(null)
    var theme by mutableStateOf("dark"); private set
    var tabId by mutableStateOf("fight")
    var editMode by mutableStateOf(false)
    /** Вспышка карточки хитов: dmg / heal / temp и счётчик, чтобы анимация срабатывала каждый раз. */
    var flashKind by mutableStateOf(""); private set
    var flashTick by mutableStateOf(0L); private set
    val needsMigration: Boolean = !file.exists()
    var migrationStarted = false
    val messages = Channel<Msg>(Channel.BUFFERED)

    private val hist = mutableMapOf<String, MutableList<Character>>()
    private var saveJob: Job? = null

    init {
        if (!needsMigration) runCatching {
            val s = JSON.decodeFromString(Saved.serializer(), file.readText())
            chars = s.chars; theme = if (s.theme in THEMES) s.theme else "dark"; tabId = s.tabId
        }
    }

    val active: Character? get() = chars.firstOrNull { it.id == activeId }

    /* ---------- сохранение ---------- */
    private fun snapshot() = Saved(chars, theme, tabId)
    private fun writeNow(s: Saved) {
        runCatching {
            val tmp = File(file.path + ".tmp")
            tmp.writeText(JSON.encodeToString(Saved.serializer(), s))
            if (!tmp.renameTo(file)) { file.writeText(tmp.readText()); tmp.delete() }
        }
    }
    fun save() {
        saveJob?.cancel()
        val s = snapshot()
        saveJob = viewModelScope.launch(Dispatchers.IO) { delay(300); writeNow(s) }
    }
    fun flush() { saveJob?.cancel(); val s = snapshot(); Thread { writeNow(s) }.start() }

    fun msg(text: String, undo: Boolean = false, long: Boolean = false) { messages.trySend(Msg(text, undo, long)) }

    /* ---------- правка с отменой ---------- */
    fun edit(undo: Boolean = true, f: (Character) -> Character) {
        val c = active ?: return
        val n = f(c)
        if (n == c) return
        if (undo) hist.getOrPut(c.id) { mutableListOf() }.apply { add(c); if (size > 80) removeAt(0) }
        chars = chars.map { if (it.id == c.id) n else it }
        save()
    }
    fun undo() {
        val c = active ?: return
        val h = hist[c.id]
        if (h.isNullOrEmpty()) { msg("Нечего отменять"); return }
        val prev = h.removeAt(h.lastIndex)
        chars = chars.map { if (it.id == c.id) prev.copy(portrait = c.portrait) else it }
        save()
        msg("↶ Отменено")
    }

    /* ---------- общее ---------- */
    fun open(id: String?) { activeId = id; editMode = false }
    fun setThemeName(t: String) { theme = t; save() }
    fun setTab(id: String) { if (tabId != id) { tabId = id; save() } }
    fun newChar() { val c = Character(); chars = chars + c; activeId = c.id; tabId = "more"; editMode = true; save() }
    private fun flash(k: String) { flashKind = k; flashTick = System.nanoTime() }
    fun duplicate() { val c = active ?: return; val d = c.copy(id = uid(), name = c.name + " (копия)", log = emptyList()); chars = chars + d; activeId = d.id; save(); msg("Создана копия") }
    fun deleteActive() { val c = active ?: return; chars = chars.filter { it.id != c.id }; activeId = null; save(); msg("«${c.name}» удалён") }
    fun setPortrait(data: String) = edit(undo = false) { it.copy(portrait = data) }

    fun doImport(text: String): String? = try {
        val list = importAny(text)
        chars = chars + list
        if (list.size == 1) { activeId = list[0].id; tabId = "fight"; editMode = false }
        save()
        msg(if (list.size == 1) "✓ ${list[0].name} импортирован" else "Импортировано: ${list.size}")
        null
    } catch (e: Exception) { e.message ?: "Не получилось" }

    fun finishMigration(raw: String?) {
        if (!raw.isNullOrBlank()) runCatching {
            val o = JSON.parseToJsonElement(raw).jsonObject
            val list = (o["chars"] as? JsonArray)?.mapNotNull { (it as? JsonObject)?.let { j -> normalize(j) } } ?: emptyList()
            chars = list
            (o["theme"] as? JsonPrimitive)?.content?.let { if (it in THEMES) theme = it }
            if (list.isNotEmpty()) msg("Персонажи перенесены из старой версии: ${list.size}")
        }
        writeNow(snapshot())
    }

    /* ---------- хиты ---------- */
    private fun Character.logged(k: String, v: Int, src: String, before: Character) = copy(
        log = (listOf(LogEntry(System.currentTimeMillis(), k, v, src, before.hp.current, hp.current, before.hp.temp, hp.temp)) + log).take(200)
    )
    fun damage(n: Int, src: String) {
        if (n <= 0) return
        val c = active ?: return
        edit {
            val t = minOf(it.hp.temp, n); val left = n - t
            val ds = if (it.hp.current == 0 && left > 0) it.deathSaves.copy(fail = minOf(3, it.deathSaves.fail + 1)) else it.deathSaves
            it.copy(hp = it.hp.copy(temp = it.hp.temp - t, current = maxOf(0, it.hp.current - left)), deathSaves = ds).logged("dmg", n, src, it)
        }
        flash("dmg")
        if (c.effects.any { it.conc }) msg("◎ −$n. Концентрация: спасбросок ТЕЛ, Сл ${(n / 2).coerceIn(10, 30)}", undo = true, long = true)
        else msg("−$n урона" + (if (src.isNotBlank()) " · $src" else ""), undo = true)
    }
    fun heal(n: Int, src: String) {
        if (n <= 0) return
        edit {
            val ds = if (it.hp.current == 0) DeathSaves() else it.deathSaves
            it.copy(hp = it.hp.copy(current = minOf(it.hp.max, it.hp.current + n)), deathSaves = ds).logged("heal", n, src, it)
        }
        flash("heal")
        msg("+$n хитов" + (if (src.isNotBlank()) " · $src" else ""), undo = true)
    }
    fun setTemp(n: Int, src: String) {
        edit { it.copy(hp = it.hp.copy(temp = maxOf(0, n))).logged("temp", n, src, it) }
        flash("temp")
        msg("🛡 Временные хиты: $n", undo = true)
    }
    fun setHp(cur: Int, max: Int, temp: Int) = edit {
        val mx = maxOf(1, max)
        it.copy(hp = Hp(mx, cur.coerceIn(0, mx), maxOf(0, temp))).logged("set", 0, "Правка вручную", it)
    }
    fun clearLog() = edit { it.copy(log = emptyList()) }

    /* ---------- отдых ---------- */
    fun shortRest() {
        edit { c -> c.copy(resources = c.resources.map { r -> when { r.shortRest < 0 -> r.copy(used = 0); r.shortRest > 0 -> r.copy(used = maxOf(0, r.used - r.shortRest)); else -> r } }) }
        msg("☕ Короткий отдых: заряды восстановлены", undo = true)
    }
    fun longRest() {
        edit { c ->
            c.copy(
                hp = c.hp.copy(current = c.hp.max, temp = 0), hitDice = c.hitDice.copy(used = 0), deathSaves = DeathSaves(),
                spellcasting = c.spellcasting.copy(slots = c.spellcasting.slots.mapValues { it.value.copy(used = 0) }),
                resources = c.resources.map { it.copy(used = 0) }, exhaustion = maxOf(0, c.exhaustion - 1),
                effects = emptyList(), round = 0, turn = Turn()
            ).logged("rest", 0, "Длинный отдых", c)
        }
        msg("🌙 Длинный отдых: всё восстановлено", undo = true)
    }

    /* ---------- бой ---------- */
    fun startCombat() { edit { it.copy(round = 1, turn = Turn()) }; msg("⚔ Бой начался — раунд 1") }
    fun endCombat() { edit { it.copy(round = 0, effects = emptyList(), turn = Turn()) }; msg("Бой окончен", undo = true) }
    fun nextTurn() {
        var ended = emptyList<String>()
        var r = 0
        edit { c ->
            val effs = c.effects.map { it.copy(rounds = it.rounds - 1) }
            ended = effs.filter { it.rounds <= 0 }.map { it.name }
            r = if (c.round == 0) 1 else c.round + 1
            c.copy(round = r, turn = Turn(), effects = effs.filter { it.rounds > 0 })
        }
        msg(if (ended.isNotEmpty()) "Раунд $r · закончилось: ${ended.joinToString()}" else "Раунд $r — твой ход", undo = true, long = ended.isNotEmpty())
    }
    fun useAction(i: Int) {
        val c = active ?: return
        val a = c.actions.getOrNull(i) ?: return
        val ri = c.resIdx(a.res)
        val r = ri?.let { c.resources[it] }
        if (r != null && r.used >= r.max) { msg("«${r.name}»: заряды закончились"); return }
        var text = a.name
        edit { cc ->
            var n = cc
            if (ri != null) {
                val rr = n.resources[ri]
                n = n.copy(resources = n.resources.mapAt(ri) { it.copy(used = it.used + 1) })
                text += " · осталось ${rr.max - rr.used - 1}/${rr.max}"
            }
            n = when (a.type) {
                "action" -> n.copy(turn = n.turn.copy(action = true))
                "bonus" -> n.copy(turn = n.turn.copy(bonus = true))
                "reaction" -> n.copy(turn = n.turn.copy(reaction = true))
                else -> n
            }
            if (a.temp > n.hp.temp) {
                val before = n
                n = n.copy(hp = n.hp.copy(temp = a.temp)).logged("temp", a.temp, a.name, before)
                text += " · +${a.temp} врем. хитов"
                flash("temp")
            }
            if (a.dur > 0) {
                var eff = n.effects
                if (a.conc) {
                    val old = eff.filter { it.conc }.map { it.name }
                    if (old.isNotEmpty()) text += " · концентрация на «${old.joinToString()}» прервана"
                    eff = eff.filter { !it.conc }
                }
                eff = eff.filter { norm(it.name) != norm(a.name) } + Effect(name = a.name, rounds = a.dur, max = a.dur, conc = a.conc)
                n = n.copy(effects = eff, round = if (n.round == 0) 1 else n.round)
            }
            n
        }
        msg("✓ $text", undo = true)
    }
    fun addEffect(name: String, r: Int, conc: Boolean) = edit { c ->
        val base = if (conc) c.effects.filter { !it.conc } else c.effects
        c.copy(effects = base + Effect(name = name, rounds = r, max = r, conc = conc), round = if (c.round == 0) 1 else c.round)
    }
    fun autoAddActions() {
        val c = active ?: return
        val add = autoActions(c).filter { n -> c.actions.none { norm(it.name) == norm(n.name) } }
        if (add.isEmpty()) { msg("Новых действий в умениях не нашёл"); return }
        edit { it.copy(actions = it.actions + add) }
        msg("Добавлено: " + add.joinToString { it.name }, undo = true)
    }
}

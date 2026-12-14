package com.kotbctakahe.dndsheet

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put

val JSON = Json { ignoreUnknownKeys = true; coerceInputValues = true; isLenient = true; encodeDefaults = true; explicitNulls = false }
val JSON_PRETTY = Json(from = JSON) { prettyPrint = true }

/* ---------- помощники ---------- */
private fun JsonElement?.s(): String? = (this as? JsonPrimitive)?.takeIf { it !is JsonNull }?.content
private fun JsonElement?.i(): Int? {
    val p = this as? JsonPrimitive ?: return null
    if (p is JsonNull) return null
    p.intOrNull?.let { return it }
    p.booleanOrNull?.let { return if (it) 1 else 0 }
    return p.content.replace(',', '.').replace('−', '-').replace(" ", "").toDoubleOrNull()?.toInt()
}
private fun JsonElement?.b(): Boolean? = (this as? JsonPrimitive)?.takeIf { it !is JsonNull }?.let { it.booleanOrNull ?: it.intOrNull?.let { n -> n != 0 } }
private fun JsonElement?.obj(): JsonObject? = this as? JsonObject
private fun JsonElement?.arr(): JsonArray? = this as? JsonArray
private fun joinEl(e: JsonElement?): String = when (e) {
    is JsonArray -> e.mapNotNull { it.s() }.joinToString(", ")
    else -> e.s() ?: ""
}

private val ABALIAS = mapOf(
    "strength" to "str", "dexterity" to "dex", "constitution" to "con", "intelligence" to "int", "wisdom" to "wis", "charisma" to "cha",
    "сила" to "str", "ловкость" to "dex", "телосложение" to "con", "интеллект" to "int", "мудрость" to "wis", "харизма" to "cha",
    "сил" to "str", "лов" to "dex", "тел" to "con", "инт" to "int", "мдр" to "wis", "муд" to "wis", "хар" to "cha"
)
fun abKey(k: String): String? { val n = norm(k); return if (ABN.containsKey(n)) n else ABALIAS[n] }
private val SKALIAS: Map<String, String> = SKILLS.flatMap { listOf(it.id to it.id, norm(it.name) to it.id) }.toMap() +
    mapOf("animal handling" to "animal", "animal_handling" to "animal", "sleight of hand" to "sleight", "sleight_of_hand" to "sleight", "внимательность" to "perception")

/* ---------- приведение любого JSON к нашему формату ---------- */
private fun canon(raw: JsonObject): JsonObject {
    val m = raw.toMutableMap()
    (raw["species"] ?: raw["race"])?.let { m["species"] = it }
    (raw["class"] ?: raw["className"])?.let { m["class"] = it }
    for (k in listOf("level", "xp", "ac", "speed", "initiativeBonus", "exhaustion", "round")) {
        val v = raw[k].i(); if (v != null) m[k] = JsonPrimitive(v) else m.remove(k)
    }
    if (raw["ac"].i() == null) raw["armorClass"].i()?.let { m["ac"] = JsonPrimitive(it) }
    val pbv = raw["proficiencyBonus"].i()
    if (pbv != null) m["proficiencyBonus"] = JsonPrimitive(pbv) else m.remove("proficiencyBonus")

    (raw["abilities"] ?: raw["stats"]).obj()?.let { ab ->
        val out = linkedMapOf("str" to 10, "dex" to 10, "con" to 10, "int" to 10, "wis" to 10, "cha" to 10)
        ab.forEach { (k, v) -> abKey(k)?.let { kk -> out[kk] = (v.obj()?.let { o -> (o["score"] ?: o["value"]).i() } ?: v.i()) ?: 10 } }
        m["abilities"] = JsonObject(out.mapValues { JsonPrimitive(it.value) })
    } ?: m.remove("abilities")

    val sv = raw["saves"] ?: raw["savingThrows"]
    val saves = when (sv) {
        is JsonArray -> sv.mapNotNull { e -> e.s()?.let { abKey(it) } }
        is JsonObject -> sv.filter { it.value.b() == true }.keys.mapNotNull { abKey(it) }
        else -> emptyList()
    }
    m["saves"] = JsonArray(saves.distinct().map { JsonPrimitive(it) })

    val skills = linkedMapOf<String, Int>()
    when (val sk = raw["skills"]) {
        is JsonArray -> sk.forEach { e -> e.s()?.let { SKALIAS[norm(it)] }?.let { skills[it] = 1 } }
        is JsonObject -> sk.forEach { (k, v) ->
            val id = SKALIAS[norm(k)] ?: return@forEach
            val lvl = when { v.s() == "expertise" || v.i() == 2 -> 2; v.b() == true || (v.i() ?: 0) > 0 || v.s() == "proficient" -> 1; else -> 0 }
            if (lvl > 0) skills[id] = lvl
        }
        else -> {}
    }
    m["skills"] = JsonObject(skills.mapValues { JsonPrimitive(it.value) })

    val hp = raw["hp"]
    val hpNum = if (hp is JsonPrimitive) hp.i() else null
    m["hp"] = if (hpNum != null) buildJsonObject { put("max", maxOf(1, hpNum)); put("current", hpNum); put("temp", 0) } else {
        val o = hp.obj(); val max = maxOf(1, (o?.get("max") ?: raw["maxHp"]).i() ?: 10)
        buildJsonObject { put("max", max); put("current", maxOf(0, o?.get("current").i() ?: max)); put("temp", maxOf(0, o?.get("temp").i() ?: 0)) }
    }

    val hd = raw["hitDice"]
    if (hd is JsonPrimitive && hd !is JsonNull) {
        val mm = Regex("(\\d+)\\s*[кkdд]\\s*(\\d+)", RegexOption.IGNORE_CASE).find(hd.content)
        if (mm != null) m["hitDice"] = buildJsonObject { put("die", "d" + mm.groupValues[2]); put("total", mm.groupValues[1].toInt()); put("used", 0) } else m.remove("hitDice")
    } else hd.obj()?.let { o ->
        m["hitDice"] = buildJsonObject { put("die", (o["die"].s() ?: "d8").replace(Regex("^[кдКД]"), "d")); put("total", maxOf(1, o["total"].i() ?: 1)); put("used", maxOf(0, o["used"].i() ?: 0)) }
    }

    m["inspiration"] = JsonPrimitive(maxOf(0, raw["inspiration"].i() ?: raw["heroicInspiration"].i() ?: 0))
    m.remove("heroicInspiration")

    (raw["attacks"] ?: raw["weapons"]).arr()?.let { a ->
        m["attacks"] = JsonArray(a.mapNotNull { it.obj() }.map { o ->
            buildJsonObject { put("name", o["name"].s() ?: ""); put("bonus", (o["bonus"] ?: o["toHit"]).s() ?: ""); put("damage", o["damage"].s() ?: ""); put("notes", (o["notes"] ?: o["properties"]).s() ?: "") }
        })
    }

    val sc = raw["spellcasting"].obj()
    val slots = linkedMapOf<String, JsonElement>()
    when (val sl = sc?.get("slots")) {
        is JsonArray -> sl.forEachIndexed { i, v -> val n = v.i() ?: 0; if (n > 0) slots["${i + 1}"] = buildJsonObject { put("max", n); put("used", 0) } }
        is JsonObject -> sl.forEach { (k, v) ->
            val lvl = k.toIntOrNull() ?: return@forEach
            val mx = v.obj()?.get("max").i() ?: v.i() ?: 0
            if (mx > 0) slots["$lvl"] = buildJsonObject { put("max", mx); put("used", (v.obj()?.get("used").i() ?: 0).coerceIn(0, mx)) }
        }
        else -> {}
    }
    val spells = ((sc?.get("spells") ?: raw["spells"]).arr() ?: JsonArray(emptyList())).map { e ->
        if (e is JsonPrimitive) buildJsonObject { put("name", e.content); put("level", 0); put("prepared", true); put("notes", "") }
        else { val o = e.obj() ?: JsonObject(emptyMap())
            buildJsonObject { put("name", o["name"].s() ?: ""); put("level", o["level"].i() ?: 0); put("prepared", o["prepared"].b() ?: true); put("notes", (o["notes"] ?: o["description"]).s() ?: "") } }
    }
    m["spellcasting"] = buildJsonObject { put("ability", sc?.get("ability").s()?.let { abKey(it) } ?: ""); put("slots", JsonObject(slots)); put("spells", JsonArray(spells)) }
    m.remove("spells")

    raw["resources"].arr()?.let { a ->
        m["resources"] = JsonArray(a.mapNotNull { it.obj() }.map { o ->
            val mx = maxOf(0, o["max"].i() ?: 1)
            buildJsonObject { put("name", o["name"].s() ?: ""); put("max", mx); put("used", (o["used"].i() ?: 0).coerceIn(0, mx)); put("shortRest", if (o["shortRest"].s() == "all") -1 else (o["shortRest"].i() ?: 0)); put("notes", o["notes"].s() ?: "") }
        })
    }

    (raw["inventory"] ?: raw["equipment"]).arr()?.let { a ->
        m["inventory"] = JsonArray(a.map { e ->
            if (e is JsonPrimitive) buildJsonObject { put("name", e.content); put("qty", 1); put("notes", "") }
            else { val o = e.obj() ?: JsonObject(emptyMap())
                buildJsonObject { put("name", o["name"].s() ?: ""); put("qty", (o["qty"] ?: o["quantity"]).i() ?: 1); put("notes", o["notes"].s() ?: "") } }
        })
    }
    m.remove("equipment")

    raw["money"].obj()?.let { mo -> m["money"] = buildJsonObject { listOf("cp", "sp", "ep", "gp", "pp").forEach { put(it, mo[it].i() ?: 0) } } }

    raw["features"].arr()?.let { a ->
        m["features"] = JsonArray(a.map { e ->
            if (e is JsonPrimitive) buildJsonObject { put("name", e.content); put("source", ""); put("text", "") }
            else { val o = e.obj() ?: JsonObject(emptyMap())
                buildJsonObject { put("name", o["name"].s() ?: ""); put("source", o["source"].s() ?: ""); put("text", (o["text"] ?: o["description"]).s() ?: "") } }
        })
    }

    val p = raw["proficiencies"]
    m["proficiencies"] = buildJsonObject {
        if (p is JsonObject) {
            put("armor", joinEl(p["armor"])); put("weapons", joinEl(p["weapons"])); put("tools", joinEl(p["tools"]))
            put("languages", joinEl(p["languages"]).ifBlank { joinEl(raw["languages"]) })
        } else {
            put("armor", ""); put("weapons", ""); put("tools", p.s() ?: ""); put("languages", joinEl(raw["languages"]))
        }
    }

    raw["actions"].arr()?.let { a ->
        m["actions"] = JsonArray(a.mapNotNull { it.obj() }.map { o ->
            buildJsonObject {
                put("name", o["name"].s() ?: ""); put("type", o["type"].s()?.takeIf { it in ATYPES } ?: "action")
                put("text", (o["text"] ?: o["description"]).s() ?: ""); put("res", (o["res"] ?: o["resource"]).s() ?: "")
                put("dur", maxOf(0, (o["dur"] ?: o["duration"]).i() ?: 0)); put("conc", o["conc"].b() ?: false); put("temp", maxOf(0, o["temp"].i() ?: 0))
            }
        })
    }
    raw["effects"].arr()?.let { a ->
        m["effects"] = JsonArray(a.mapNotNull { it.obj() }.map { o ->
            val r = o["rounds"].i() ?: 1
            buildJsonObject { put("id", o["id"].s() ?: uid()); put("name", o["name"].s() ?: ""); put("rounds", r); put("max", maxOf(1, o["max"].i() ?: r)); put("conc", o["conc"].b() ?: false) }
        })
    }
    raw["conditions"].arr()?.let { a -> m["conditions"] = JsonArray(a.mapNotNull { it.s() }.map { JsonPrimitive(it) }) }
    if (raw["log"] !is JsonArray) m.remove("log")

    for (k in listOf("name", "player", "species", "class", "subclass", "background", "alignment", "acNote", "senses", "appearance", "backstory", "notes", "portrait")) {
        when (val v = m[k]) {
            null -> {}
            is JsonNull -> m.remove(k)
            is JsonPrimitive -> if (!v.isString) m[k] = JsonPrimitive(v.content)
            else -> m.remove(k)
        }
    }
    m.remove("id"); m.remove("race"); m.remove("className"); m.remove("weapons"); m.remove("stats"); m.remove("savingThrows")
    return JsonObject(m)
}

fun normalize(raw: JsonObject): Character {
    val hasActions = raw["actions"] is JsonArray
    var c = JSON.decodeFromJsonElement(Character.serializer(), canon(raw))
    c = c.copy(
        id = uid(), level = c.level.coerceIn(1, 20), name = c.name.ifBlank { "Безымянный" },
        exhaustion = c.exhaustion.coerceIn(0, 6), portrait = if (c.portrait.startsWith("data:image")) c.portrait else "",
        hp = c.hp.copy(current = c.hp.current.coerceIn(0, maxOf(c.hp.max, c.hp.current)))
    )
    if (!hasActions && c.features.isNotEmpty()) c = c.copy(actions = autoActions(c))
    return c
}

/** Импорт: JSON (один персонаж, массив или {"characters": [...]}) или обычный текст листа. */
fun importAny(text: String): List<Character> {
    val t = text.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
    if (t.isEmpty()) throw IllegalArgumentException("Пусто — вставь JSON или текст листа")
    if (t.startsWith("{") || t.startsWith("[")) {
        val el = try { JSON.parseToJsonElement(t) } catch (e: Exception) { throw IllegalArgumentException("Ошибка в JSON: " + (e.message ?: "").lineSequence().first().take(90)) }
        val list: List<JsonElement> = when (el) {
            is JsonArray -> el
            is JsonObject -> (el["characters"] as? JsonArray) ?: listOf(el)
            else -> throw IllegalArgumentException("Это не персонаж")
        }
        val out = list.mapNotNull { it as? JsonObject }.map { normalize(it) }
        if (out.isEmpty()) throw IllegalArgumentException("Персонажей не нашёл")
        return out
    }
    return listOf(parseText(t))
}

fun exportJson(chars: List<Character>, single: Boolean): String {
    fun one(c: Character): JsonObject {
        val o = JSON.encodeToJsonElement(Character.serializer(), c).jsonObject.toMutableMap()
        o.remove("id"); o.remove("log")
        o["resources"] = JsonArray(c.resources.map { r ->
            val ro = JSON.encodeToJsonElement(Resource.serializer(), r).jsonObject
            if (r.shortRest < 0) JsonObject(ro + ("shortRest" to JsonPrimitive("all"))) else ro
        })
        return JsonObject(o)
    }
    val el: JsonElement = if (single) one(chars.first()) else buildJsonObject {
        put("format", "dnd-sheet"); put("version", 3); put("characters", JsonArray(chars.map { one(it) }))
    }
    return JSON_PRETTY.encodeToString(JsonElement.serializer(), el)
}

/** Действия для панели «Ход» из умений: «бонусным действием», «реакцией», заряды. */
fun autoActions(c: Character): List<Action> = c.features.mapNotNull { f ->
    val d = norm(f.name + " " + f.text)
    val r = c.resources.firstOrNull { norm(it.name) == norm(f.name) }
    val type = when { "бонусн" in d -> "bonus"; "реакци" in d -> "reaction"; r != null -> "special"; else -> return@mapNotNull null }
    val temp = Regex("\\+\\s*(\\d+)\\s*вр").find(d)?.groupValues?.get(1)?.toIntOrNull() ?: 0
    Action(f.name, type, f.text, r?.name ?: "", if ("ярост" in norm(f.name)) 100 else 0, false, temp)
}

/* ---------- разбор обычного текста листа ---------- */
private fun splitTop(s: String): List<String> {
    val out = mutableListOf<String>(); var d = 0; val cur = StringBuilder()
    for (ch in s) {
        if (ch == '(' || ch == '[') d++
        if (ch == ')' || ch == ']') d = maxOf(0, d - 1)
        if ((ch == ',' || ch == ';') && d == 0) { out += cur.toString(); cur.clear() } else cur.append(ch)
    }
    out += cur.toString()
    return out.map { it.trim() }.filter { it.isNotEmpty() && it != "—" && it != "-" }
}

fun parseText(txt: String): Character {
    var name = ""; var cls = ""; var level = 1; var subclass = ""; var species = ""; var background = ""; var alignment = ""; var player = ""; var xp = 0
    var pbRaw: Int? = null
    val abilities = mutableMapOf<String, Int>(); val savesRaw = mutableMapOf<String, Int>(); val skillsRaw = mutableListOf<Pair<String, Int?>>()
    var ac = 10; var acNote = ""; var initRaw: Int? = null; var speed = 30; var insp = 0
    var hpMax: Int? = null; var hpCur: Int? = null; var hpTemp = 0; var hitDice: String? = null
    val features = mutableListOf<Feature>(); val resources = mutableListOf<Resource>(); val attacks = mutableListOf<Attack>(); val inventory = mutableListOf<Item>()
    val money = mutableMapOf<String, Int>(); val profs = mutableMapOf<String, String>()
    var spellAb = ""; val slots = linkedMapOf<String, Slot>(); val spells = mutableListOf<Spell>()
    val notes = mutableListOf<String>(); val senses = mutableListOf<String>()
    var sec = ""; var featSrc = ""

    fun secOf(k: String): Pair<String, String> = when {
        Regex("^(характеристики|параметры)").containsMatchIn(k) -> "abil" to ""
        k.startsWith("спасброск") -> "saves" to ""
        Regex("(особенности|черты|умения) (вида|расы)|расовые").containsMatchIn(k) -> "feat" to "Вид"
        Regex("классов|умения класса|особенности класса").containsMatchIn(k) -> "feat" to "Класс"
        Regex("^(черты|черта|таланты)").containsMatchIn(k) -> "feat" to "Черта"
        Regex("^(умения|особенности|способности)").containsMatchIn(k) -> "feat" to ""
        Regex("^(снаряжение|инвентарь|экипировка)").containsMatchIn(k) -> "gear" to ""
        "владени" in k -> "prof" to ""
        k.startsWith("заклинани") -> "spell" to ""
        k.startsWith("ячейк") -> "slots" to ""
        Regex("^(оружие|атаки)").containsMatchIn(k) -> "atk" to ""
        else -> "notes" to ""
    }
    fun addFeat(text: String, src: String) {
        val mm = Regex("^(.+?)(?:\\s*\\[(\\d+)\\s*/\\s*(\\d+)])?\\s*:\\s*([\\s\\S]*)$").find(text)
        val nm = (mm?.groupValues?.get(1) ?: text).trim()
        val desc = mm?.groupValues?.get(4)?.trim() ?: ""
        features += Feature(nm, src, desc)
        val mx = mm?.groupValues?.get(3)?.toIntOrNull()
        if (mm != null && mx != null) {
            val curV = mm.groupValues[2].toIntOrNull() ?: mx
            val dl = norm(desc)
            val sr = if (Regex("(вс[еи]|полностью)[^.;)]{0,12}кор").containsMatchIn(dl)) -1
                else Regex("(\\d+)[^.;)\\d]{0,12}кор").find(dl)?.groupValues?.get(1)?.toIntOrNull() ?: 0
            resources += Resource(nm, mx, maxOf(0, mx - curV), sr, desc)
        }
        if (Regex("зрение|чувств").containsMatchIn(norm(nm))) senses += nm + (if (desc.isNotEmpty()) " " + desc.removeSuffix(".") else "")
    }
    fun addAtk(text: String) {
        val parts = text.split(Regex("\\s+[—–-]\\s+")).map { it.trim() }.toMutableList()
        val nm = parts.removeAt(0).ifBlank { "Атака" }
        var bonus = ""; var dmg = ""; val rest = mutableListOf<String>()
        for (p in parts) {
            if (bonus.isEmpty() && Regex("^[+\\-−]\\s?\\d+$").matches(p)) bonus = p.replace("−", "-").replace(" ", "")
            else if (dmg.isEmpty() && Regex("\\d+\\s*[кkdд]\\s*\\d+", RegexOption.IGNORE_CASE).containsMatchIn(p)) dmg = p
            else rest += p
        }
        attacks += Attack(nm, bonus, dmg, rest.joinToString(". "))
    }
    fun addItems(v: String) = splitTop(v).forEach { x ->
        var qty = 1; var nm = x; var nt = ""
        val q1 = Regex("^(\\d+)\\s*(?:x|х|шт\\.?)?\\s+(.+)$", RegexOption.IGNORE_CASE).find(nm)
        val q2 = Regex("^(.+?)\\s*[x×х]\\s*(\\d+)$", RegexOption.IGNORE_CASE).find(nm)
        if (q1 != null) { qty = q1.groupValues[1].toIntOrNull() ?: 1; nm = q1.groupValues[2] }
        else if (q2 != null) { nm = q2.groupValues[1]; qty = q2.groupValues[2].toIntOrNull() ?: 1 }
        val pm = Regex("^(.*?)\\s*\\((.+)\\)\\s*$").find(nm)
        if (pm != null) { nt = pm.groupValues[2]; nm = pm.groupValues[1] }
        inventory += Item(cap(nm.removeSuffix(".")), qty, cap(nt))
    }
    val coin = mapOf("мм" to "cp", "см" to "sp", "эм" to "ep", "зм" to "gp", "пм" to "pp", "медные" to "cp", "серебряные" to "sp", "золотые" to "gp", "платиновые" to "pp", "cp" to "cp", "sp" to "sp", "ep" to "ep", "gp" to "gp", "pp" to "pp")
    val bulletRe = Regex("^[*•▪◦·\\-–—]\\s+")
    val keyRe = Regex("^([^:]{1,48}):\\s*(.*)$")

    for (raw in txt.lines()) {
        val line = raw.trim(); if (line.isEmpty()) continue
        val bullet = bulletRe.containsMatchIn(line)
        val text = line.replace(bulletRe, "")
        val mm = keyRe.find(text)
        if (!bullet && mm != null && mm.groupValues[2].isBlank()) {
            val (s, src) = secOf(norm(mm.groupValues[1]))
            if (s == "notes") notes += (if (notes.isNotEmpty()) "\n" else "") + text
            sec = s; featSrc = src; continue
        }
        if (bullet) {
            when (sec) {
                "feat" -> addFeat(text, featSrc)
                "atk" -> addAtk(text)
                "gear" -> addItems(text)
                else -> notes += raw.trimEnd().replace(Regex("^(\\s*)[*•▪◦·\\-–—]\\s+"), "\$1• ")
            }
            continue
        }
        if (mm == null) { if (sec == "atk" && Regex("\\d+\\s*[кd]\\s*\\d+").containsMatchIn(text)) addAtk(text) else notes += text; continue }
        val k = norm(mm.groupValues[1]); val v = mm.groupValues[2].trim()
        val vn = Regex("[+\\-−]?\\s?\\d+").find(v)?.value?.replace("−", "-")?.replace(" ", "")?.toIntOrNull()
        val ak = abKey(k)
        if (ak != null && sec != "prof") { if (sec == "saves" || Regex("^[+\\-−]").containsMatchIn(v)) savesRaw[ak] = vn ?: 0 else abilities[ak] = vn ?: 10; continue }
        val cn = coin[k]; if (cn != null) { money[cn] = vn ?: 0; continue }
        if (sec == "prof" || k in setOf("доспехи", "инструменты", "языки") || (k == "оружие" && v.isNotEmpty())) {
            val pk = mapOf("доспехи" to "armor", "броня" to "armor", "оружие" to "weapons", "инструменты" to "tools", "языки" to "languages")[k]
            if (pk != null) { profs[pk] = v; continue }
        }
        if (sec == "gear") { addItems(v); continue }
        if (sec == "spell" || sec == "slots") {
            if (Regex("характ|хар-ка|базов").containsMatchIn(k)) { spellAb = abKey(v.replace(Regex("[^а-яёА-ЯЁa-zA-Z]"), "")) ?: ""; continue }
            if (Regex("сложност|бонус атаки").containsMatchIn(k)) continue
            val lv = Regex("^(\\d)\\s*(уров|круг)").find(k)
            if (sec == "slots" && lv != null) { val n = vn ?: 0; if (n > 0) slots[lv.groupValues[1]] = Slot(n, 0); continue }
            if (k.startsWith("заговор") || lv != null) { splitTop(v).forEach { spells += Spell(it, lv?.groupValues?.get(1)?.toIntOrNull() ?: 0, true, "") }; continue }
        }
        when {
            k == "имя" || k == "персонаж" -> name = v
            k.startsWith("класс и уровень") -> {
                val lm = Regex("^(.*?)[,\\s]+(\\d+)\\s*(ур.*)?$").find(v)
                if (lm != null) { cls = lm.groupValues[1].trim(); level = lm.groupValues[2].toIntOrNull() ?: 1 } else cls = v
            }
            k == "класс" -> cls = v
            k == "уровень" -> level = vn ?: 1
            k == "подкласс" || k == "архетип" -> subclass = v
            k == "вид" || k == "раса" -> species = v
            k == "предыстория" -> { val pm = Regex("^(.*?)\\s*\\((.+)\\)$").find(v); background = pm?.groupValues?.get(1) ?: v; if (pm != null) notes.add(0, "Предыстория: $v") }
            k == "мировоззрение" -> alignment = v
            k == "игрок" -> player = v
            k == "опыт" -> xp = vn ?: 0
            k == "бонус мастерства" -> pbRaw = vn
            k == "навыки" -> splitTop(v).forEach { s ->
                val sm = Regex("^(.+?)\\s*([+\\-−]\\s?\\d+)?$").find(s) ?: return@forEach
                val id = SKALIAS[norm(sm.groupValues[1])] ?: return@forEach
                skillsRaw += id to sm.groupValues[2].replace("−", "-").replace(" ", "").toIntOrNull()
            }
            k == "кд" || k.startsWith("класс доспех") -> { ac = vn ?: 10; Regex("\\((.+)\\)").find(v)?.let { acNote = it.groupValues[1] } }
            k == "инициатива" -> initRaw = vn
            k == "скорость" -> speed = vn ?: 30
            "вдохновени" in k -> insp = when { vn != null -> maxOf(0, vn); Regex("^(есть|да|\\+|yes)", RegexOption.IGNORE_CASE).containsMatchIn(v) -> 1; else -> 0 }
            Regex("^(максимальные хиты|максимум хитов|макс\\.? хиты|хиты максимум)").containsMatchIn(k) -> hpMax = vn
            k.startsWith("текущие хиты") -> hpCur = vn
            k.startsWith("временные хиты") -> hpTemp = vn ?: 0
            k == "хиты" || k == "хп" -> {
                val hm = Regex("(\\d+)\\s*/\\s*(\\d+)").find(v)
                if (hm != null) { hpCur = hm.groupValues[1].toIntOrNull(); hpMax = hm.groupValues[2].toIntOrNull() } else hpMax = vn
            }
            Regex("^кост[ьи] хитов").containsMatchIn(k) -> hitDice = v
            k.startsWith("пассивн") || Regex("^(сложность|бонус атаки)").containsMatchIn(k) -> {}
            Regex("зрение|чувства").containsMatchIn(k) -> senses += mm.groupValues[1] + " " + v
            sec == "feat" -> addFeat(text, featSrc)
            else -> notes += text
        }
    }
    if (name.isBlank()) throw IllegalArgumentException("Не нашёл строку «Имя: …»")
    val lvl = level.coerceIn(1, 20)
    val pbr = pbRaw
    val pbv = pbr ?: pbOf(lvl)
    val ab = ABIL.associate { it.id to (abilities[it.id] ?: 10) }
    val saves = savesRaw.filter { (a, v) -> v - mod(ab.getValue(a)) >= pbv }.keys.toList()
    val skills = linkedMapOf<String, Int>()
    skillsRaw.forEach { (id, b) ->
        val sk = SKILLS.first { it.id == id }
        val diff = if (b == null) pbv else b - mod(ab.getValue(sk.ab))
        if (diff >= 2 * pbv) skills[id] = 2 else if (diff >= pbv) skills[id] = 1
    }
    val hd = Regex("(\\d+)\\s*[кkdд]\\s*(\\d+)", RegexOption.IGNORE_CASE).find(hitDice ?: "")
    val dexM = mod(ab.getValue("dex"))
    val maxHp = maxOf(1, hpMax ?: 10)
    val c = Character(
        name = name, player = player, species = species, cls = cls, subclass = subclass, background = background, alignment = alignment,
        level = lvl, xp = xp, abilities = ab, saves = saves, skills = skills,
        hp = Hp(maxHp, (hpCur ?: maxHp).coerceIn(0, maxHp), hpTemp),
        hitDice = if (hd != null) HitDice("d" + hd.groupValues[2], hd.groupValues[1].toIntOrNull() ?: lvl, 0) else HitDice("d8", lvl, 0),
        ac = ac, acNote = acNote, speed = speed, initiativeBonus = (initRaw ?: dexM) - dexM,
        proficiencyBonus = if (pbr != null && pbr != pbOf(lvl)) pbr else null, inspiration = insp,
        senses = senses.joinToString("; "), attacks = attacks, spellcasting = Spellcasting(spellAb, slots, spells),
        resources = resources, inventory = inventory,
        money = Money(money["cp"] ?: 0, money["sp"] ?: 0, money["ep"] ?: 0, money["gp"] ?: 0, money["pp"] ?: 0),
        features = features,
        proficiencies = Profs(profs["armor"] ?: "", profs["weapons"] ?: "", profs["tools"] ?: "", profs["languages"] ?: ""),
        notes = notes.joinToString("\n").replace(Regex("\n{3,}"), "\n\n").trim()
    )
    return c.copy(actions = autoActions(c))
}

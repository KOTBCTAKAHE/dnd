package com.kotbctakahe.dndsheet

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.random.Random

fun uid(): String = java.lang.Long.toString(System.currentTimeMillis(), 36) + Integer.toString(Random.nextInt(1 shl 30), 36)

@Serializable data class Hp(val max: Int = 10, val current: Int = 10, val temp: Int = 0)
@Serializable data class HitDice(val die: String = "d8", val total: Int = 1, val used: Int = 0)
@Serializable data class DeathSaves(val success: Int = 0, val fail: Int = 0)
@Serializable data class Attack(val name: String = "", val bonus: String = "", val damage: String = "", val notes: String = "")
@Serializable data class Action(
    val name: String = "", val type: String = "action", val text: String = "",
    val res: String = "", val dur: Int = 0, val conc: Boolean = false, val temp: Int = 0
)
@Serializable data class Slot(val max: Int = 0, val used: Int = 0)
@Serializable data class Spell(val name: String = "", val level: Int = 0, val prepared: Boolean = true, val notes: String = "")
@Serializable data class Spellcasting(val ability: String = "", val slots: Map<String, Slot> = emptyMap(), val spells: List<Spell> = emptyList())
/** shortRest: 0 — только длинный отдых, N — вернуть N зарядов, -1 — все */
@Serializable data class Resource(val name: String = "", val max: Int = 1, val used: Int = 0, val shortRest: Int = 0, val notes: String = "")
@Serializable data class Item(val name: String = "", val qty: Int = 1, val notes: String = "")
@Serializable data class Money(val cp: Int = 0, val sp: Int = 0, val ep: Int = 0, val gp: Int = 0, val pp: Int = 0)
@Serializable data class Feature(val name: String = "", val source: String = "", val text: String = "")
@Serializable data class Profs(val armor: String = "", val weapons: String = "", val tools: String = "", val languages: String = "")
@Serializable data class Turn(val action: Boolean = false, val bonus: Boolean = false, val reaction: Boolean = false)
@Serializable data class Effect(val id: String = uid(), val name: String = "", val rounds: Int = 1, val max: Int = 1, val conc: Boolean = false)
@Serializable data class LogEntry(
    val t: Long = 0, val k: String = "", val v: Int = 0, val src: String = "",
    val from: Int = 0, val to: Int = 0, val tf: Int = 0, val tt: Int = 0
)

@Serializable
data class Character(
    val id: String = uid(),
    val format: String = "dnd-sheet",
    val version: Int = 3,
    val name: String = "Новый герой",
    val player: String = "",
    val species: String = "",
    @SerialName("class") val cls: String = "",
    val subclass: String = "",
    val background: String = "",
    val alignment: String = "",
    val level: Int = 1,
    val xp: Int = 0,
    val portrait: String = "",
    val abilities: Map<String, Int> = mapOf("str" to 10, "dex" to 10, "con" to 10, "int" to 10, "wis" to 10, "cha" to 10),
    val saves: List<String> = emptyList(),
    val skills: Map<String, Int> = emptyMap(),
    val hp: Hp = Hp(),
    val hitDice: HitDice = HitDice(),
    val ac: Int = 10,
    val acNote: String = "",
    val speed: Int = 30,
    val initiativeBonus: Int = 0,
    val proficiencyBonus: Int? = null,
    val deathSaves: DeathSaves = DeathSaves(),
    val conditions: List<String> = emptyList(),
    val exhaustion: Int = 0,
    val inspiration: Int = 0,
    val senses: String = "",
    val attacks: List<Attack> = emptyList(),
    val actions: List<Action> = emptyList(),
    val spellcasting: Spellcasting = Spellcasting(),
    val resources: List<Resource> = emptyList(),
    val inventory: List<Item> = emptyList(),
    val money: Money = Money(),
    val features: List<Feature> = emptyList(),
    val proficiencies: Profs = Profs(),
    val appearance: String = "",
    val backstory: String = "",
    val notes: String = "",
    val round: Int = 0,
    val turn: Turn = Turn(),
    val effects: List<Effect> = emptyList(),
    val log: List<LogEntry> = emptyList(),
)

@Serializable
data class Saved(val chars: List<Character> = emptyList(), val theme: String = "dark", val tabId: String = "fight", val gm: GmState = GmState())

/* ---------- режим мастера ---------- */
@Serializable data class Combatant(
    val id: String = uid(), val name: String = "", val init: Int = 0, val hp: Int = 0, val maxHp: Int = 0, val ac: Int = 10,
    val charId: String = "", val conditions: List<String> = emptyList(), val note: String = "",
    /** Игрок без листа (только имя, хиты, КД, инициатива). */
    val pc: Boolean = false,
    /** Из какого стат-блока бестиария. */
    val blockId: String = "",
)
@Serializable data class StatBlock(
    val id: String = uid(), val name: String = "", val cr: String = "", val ac: Int = 10, val hp: Int = 1, val hpDice: String = "",
    val initBonus: Int = 0, val speed: String = "30 фт.",
    val abilities: Map<String, Int> = mapOf("str" to 10, "dex" to 10, "con" to 10, "int" to 10, "wis" to 10, "cha" to 10),
    val attacks: List<Attack> = emptyList(), val notes: String = "",
)
@Serializable data class GmState(val round: Int = 0, val turnId: String = "", val list: List<Combatant> = emptyList(), val blocks: List<StatBlock> = emptyList())

/* ---------- справочники D&D 5e (2024) ---------- */
data class Ab(val id: String, val short: String, val full: String)
val ABIL = listOf(
    Ab("str", "СИЛ", "Сила"), Ab("dex", "ЛОВ", "Ловкость"), Ab("con", "ТЕЛ", "Телосложение"),
    Ab("int", "ИНТ", "Интеллект"), Ab("wis", "МДР", "Мудрость"), Ab("cha", "ХАР", "Харизма")
)
val ABN = ABIL.associateBy { it.id }

data class Sk(val id: String, val name: String, val ab: String)
val SKILLS = listOf(
    Sk("acrobatics", "Акробатика", "dex"), Sk("animal", "Уход за животными", "wis"), Sk("arcana", "Магия", "int"),
    Sk("athletics", "Атлетика", "str"), Sk("deception", "Обман", "cha"), Sk("history", "История", "int"),
    Sk("insight", "Проницательность", "wis"), Sk("intimidation", "Запугивание", "cha"), Sk("investigation", "Анализ", "int"),
    Sk("medicine", "Медицина", "wis"), Sk("nature", "Природа", "int"), Sk("perception", "Восприятие", "wis"),
    Sk("performance", "Выступление", "cha"), Sk("persuasion", "Убеждение", "cha"), Sk("religion", "Религия", "int"),
    Sk("sleight", "Ловкость рук", "dex"), Sk("stealth", "Скрытность", "dex"), Sk("survival", "Выживание", "wis")
)

data class Cond(val id: String, val name: String, val desc: String)
val CONDS = listOf(
    Cond("blinded", "Ослеплён", "Ничего не видишь и проваливаешь проверки, для которых нужно зрение. Атаки по тебе с преимуществом, твои атаки с помехой."),
    Cond("charmed", "Очарован", "Не можешь атаковать того, кто тебя очаровал, или выбирать его целью вредных умений и магии. У него преимущество на проверки общения с тобой."),
    Cond("deafened", "Оглох", "Ничего не слышишь и автоматически проваливаешь проверки, для которых нужен слух."),
    Cond("frightened", "Испуган", "Помеха на проверки характеристик и броски атаки, пока источник страха в поле зрения. Не можешь добровольно приближаться к нему."),
    Cond("grappled", "Схвачен", "Скорость 0. Помеха на атаки по всем, кроме того, кто тебя схватил. Он может тащить тебя за собой."),
    Cond("incapacitated", "Недееспособен", "Нельзя совершать действия, бонусные действия и реакции. Концентрация прерывается, говорить нельзя. Если недееспособен при броске инициативы — бросок с помехой."),
    Cond("invisible", "Невидим", "Преимущество на инициативу. Тебя не видят без особых чувств. Атаки по тебе с помехой, твои атаки с преимуществом."),
    Cond("paralyzed", "Парализован", "Недееспособен, скорость 0. Проваливаешь спасброски Силы и Ловкости. Атаки по тебе с преимуществом, попадание с 5 фт. — критическое."),
    Cond("petrified", "Окаменел", "Превращён в камень: недееспособен, скорость 0, проваливаешь спасброски Силы и Ловкости, атаки по тебе с преимуществом, сопротивление всему урону, иммунитет к яду."),
    Cond("poisoned", "Отравлен", "Помеха на броски атаки и проверки характеристик."),
    Cond("prone", "Лежит", "Ползёшь или тратишь половину скорости, чтобы встать. Твои атаки с помехой. Атаки по тебе с 5 фт. — с преимуществом, издалека — с помехой."),
    Cond("restrained", "Опутан", "Скорость 0. Атаки по тебе с преимуществом, твои атаки с помехой. Помеха на спасброски Ловкости."),
    Cond("stunned", "Ошеломлён", "Недееспособен. Проваливаешь спасброски Силы и Ловкости. Атаки по тебе с преимуществом."),
    Cond("unconscious", "Без сознания", "Недееспособен, лежишь и роняешь всё из рук, скорость 0. Проваливаешь спасброски Силы и Ловкости. Атаки по тебе с преимуществом, попадание с 5 фт. — критическое.")
)
val CONDN: Map<String, String> = CONDS.associate { it.id to it.name } + mapOf("raging" to "В ярости", "concentrating" to "Концентрация")

val ATYPES = linkedMapOf("action" to "Действие", "bonus" to "Бонусное действие", "reaction" to "Реакция", "special" to "Особое")

val STD_ACTION = listOf(
    "Атака" to "Атака оружием или без оружия. Сколько атак — зависит от умений (например, Дополнительная атака).",
    "Рывок" to "До конца хода получаешь дополнительное перемещение, равное твоей скорости.",
    "Отход" to "До конца хода твоё перемещение не провоцирует атак при возможности.",
    "Уклонение" to "До начала следующего хода атаки по тебе с помехой, спасброски Ловкости с преимуществом. Не работает, если ты недееспособен или скорость 0.",
    "Помощь" to "Союзник получает преимущество на следующую проверку или на атаку по врагу в пределах 5 фт. от тебя.",
    "Засада" to "Проверка Ловкости (Скрытность) Сл 15, чтобы скрыться, если тебя не видно.",
    "Влияние" to "Проверка Харизмы или Мудрости, чтобы повлиять на существо.",
    "Магия" to "Сотворить заклинание, использовать магический предмет или магическое умение.",
    "Подготовка" to "Готовишь действие на условие. Когда оно наступит, выполняешь его реакцией.",
    "Поиск" to "Проверка Мудрости: Восприятие, Проницательность, Медицина или Выживание.",
    "Изучение" to "Проверка Интеллекта: Магия, История, Анализ, Природа или Религия.",
    "Предмет" to "Использовать предмет, которому для этого нужно действие."
)
val STD_REACTION = listOf(
    "Атака при возможности" to "Когда враг, которого ты видишь, выходит из твоей досягаемости, можешь атаковать его рукопашной атакой."
)

data class TabDef(val id: String, val icon: String, val name: String)
val TAB_FIGHT = TabDef("fight", "⚔", "Бой")
val TAB_HERO = TabDef("hero", "🛡", "Персонаж")
val TAB_MAGIC = TabDef("magic", "✨", "Магия")
val TAB_MORE = TabDef("more", "🎒", "Остальное")
val Character.hasMagic get() = spellcasting.ability.isNotBlank() || spellcasting.slots.isNotEmpty() || spellcasting.spells.isNotEmpty()

/* ---------- вычисления ---------- */
fun mod(s: Int) = Math.floorDiv(s - 10, 2)
fun pbOf(l: Int) = 2 + (maxOf(1, l) - 1) / 4
fun sg(n: Int) = if (n >= 0) "+$n" else "−${-n}"
fun rounds(r: Int) = if (r >= 10 && r % 10 == 0) "${r / 10} мин" else "$r р."
fun norm(s: String) = s.lowercase().replace('ё', 'е').replace(Regex("\\s+"), " ").trim()
fun cap(s: String) = s.replaceFirstChar { it.uppercase() }
fun dieRu(d: String) = d.replace("d", "к")

val Character.pb get() = proficiencyBonus ?: pbOf(level)
fun Character.score(a: String) = abilities[a] ?: 10
fun Character.m(a: String) = mod(score(a))
fun Character.saveB(a: String) = m(a) + if (a in saves) pb else 0
fun Character.skillB(id: String): Int { val s = SKILLS.first { it.id == id }; return m(s.ab) + (skills[id] ?: 0) * pb }
val Character.init get() = m("dex") + initiativeBonus
val Character.passive get() = 10 + skillB("perception")
fun Character.resIdx(name: String): Int? = if (name.isBlank()) null else resources.indexOfFirst { norm(it.name) == norm(name) }.takeIf { it >= 0 }
val Character.subtitle get() = listOf(species, listOf(cls, if (subclass.isNotBlank()) "($subclass)" else "").filter { it.isNotBlank() }.joinToString(" "), "ур. $level").filter { it.isNotBlank() }.joinToString(" · ")

fun <T> List<T>.mapAt(i: Int, f: (T) -> T) = mapIndexed { j, x -> if (j == i) f(x) else x }
fun <T> List<T>.setAt(i: Int, v: T) = mapIndexed { j, x -> if (j == i) v else x }
fun <T> List<T>.dropAt(i: Int) = filterIndexed { j, _ -> j != i }

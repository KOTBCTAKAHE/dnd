# Формат персонажа (JSON)

> Можно вообще без JSON: в окне «Импорт» вставь обычный текст листа (как `Имя: Борг`, `Сила: 17 (+3)`, `Навыки: Атлетика +5, …`, умения со звёздочками и `[2/2]`) — приложение само разберёт характеристики, спасброски, навыки, хиты, заряды, атаки, снаряжение, деньги и заметки.

Обязательно только `name`. Всё, чего нет, получит значение по умолчанию. Импорт принимает один объект персонажа, массив персонажей или `{"characters": [...]}`.

```jsonc
{
  "format": "dnd-sheet", "version": 1,
  "name": "Борг",
  "player": "",
  "species": "Орк",              // можно "race"
  "class": "Варвар",
  "subclass": "Берсерк",
  "background": "Солдат",
  "alignment": "Хаотично-доброе",
  "level": 1,
  "xp": 0,

  "abilities": { "str": 17, "dex": 14, "con": 16, "int": 8, "wis": 12, "cha": 10 },
  // ключи можно и так: "strength", "сила", "сил"

  "saves": ["str", "con"],        // спасброски с владением
  "skills": { "athletics": 1, "stealth": 2 },   // 1 — владение, 2 — компетентность
  // можно и списком: ["athletics", "Скрытность"]

  "hp": { "max": 17, "current": 16, "temp": 0 },   // или просто "hp": 17
  "hitDice": { "die": "d12", "total": 1, "used": 0 },  // или "1к12"
  "ac": 15, "acNote": "10 + ЛОВ + ТЕЛ",
  "speed": 30,
  "initiativeBonus": 0,           // добавка к ЛОВ
  "proficiencyBonus": null,       // null — считать по уровню
  "inspiration": 2,               // сколько героических вдохновений (старое "heroicInspiration": true тоже понимается)
  "senses": "Тёмное зрение 120 фт.",
  "conditions": ["poisoned"],     // id состояний ниже
  "exhaustion": 0,
  "deathSaves": { "success": 0, "fail": 0 },

  "portrait": "data:image/jpeg;base64,...",   // необязательно, ставится из галереи

  "attacks": [
    { "name": "Секира", "bonus": "+5", "damage": "1к12+3 рубящий", "notes": "Двуручное" }
  ],

  "resources": [
    // shortRest: 0 — только длинный отдых, 1/2 — сколько вернуть, "all" — все
    { "name": "Ярость", "max": 2, "used": 0, "shortRest": 1, "notes": "+2 к урону" }
  ],

  // Быстрая панель «Ход»
  "actions": [
    // type: action — действие, bonus — бонусное, reaction — реакция, special — особое
    // res — какой заряд тратит; dur — сколько раундов длится эффект (10 = 1 минута);
    // conc — концентрация; temp — сколько временных хитов даёт
    { "name": "Ярость", "type": "bonus", "res": "Ярость", "dur": 100, "text": "+2 к урону…" },
    { "name": "Выброс адреналина", "type": "bonus", "res": "Выброс адреналина", "temp": 2, "text": "Рывок и +2 врем. хита" }
  ],
  // если actions нет, они соберутся из умений, где написано «бонусным действием» / «реакцией» или есть заряды

  // Состояние боя (обычно не нужно заполнять)
  "round": 0,
  "effects": [ { "name": "Благословение", "rounds": 10, "max": 10, "conc": true } ],

  "spellcasting": {
    "ability": "wis",
    "slots": { "1": { "max": 4, "used": 0 }, "2": 2 },   // или массив [4, 2]
    "spells": [ { "name": "Лечащее слово", "level": 1, "prepared": true, "notes": "" } ]
  },

  "inventory": [ { "name": "Лом", "qty": 1, "notes": "" } ],   // или просто строки
  "money": { "cp": 67, "sp": 0, "ep": 0, "gp": 10, "pp": 0 },

  "features": [ { "name": "Ярость", "source": "Класс", "text": "..." } ],
  "proficiencies": { "armor": "Лёгкие, средние, щиты", "weapons": "Простое, воинское", "tools": "", "languages": "Общий" },

  "appearance": "", "backstory": "", "notes": "Любые заметки"
}
```

## id навыков

acrobatics — Акробатика, animal — Уход за животными, arcana — Магия, athletics — Атлетика, deception — Обман, history — История, insight — Проницательность, intimidation — Запугивание, investigation — Анализ, medicine — Медицина, nature — Природа, perception — Восприятие, performance — Выступление, persuasion — Убеждение, religion — Религия, sleight — Ловкость рук, stealth — Скрытность, survival — Выживание.

Вместо id можно писать русское название навыка.

## id состояний

blinded, charmed, deafened, frightened, grappled, incapacitated, invisible, paralyzed, petrified, poisoned, prone, restrained, stunned, unconscious, raging (в ярости), concentrating (концентрация).

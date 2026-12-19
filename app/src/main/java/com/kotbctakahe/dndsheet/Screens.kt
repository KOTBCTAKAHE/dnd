@file:OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)

package com.kotbctakahe.dndsheet

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.runtime.key
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.shadow
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Animatable
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

/* ---------- нижние листы ---------- */
sealed interface Sh {
    data class Form(val kind: String, val index: Int?) : Sh
    data class Act(val index: Int?) : Sh
    data object HpEdit : Sh
    data object Slots : Sh
    data object Import : Sh
    data class Export(val text: String, val name: String) : Sh
    data object Log : Sh
    data object Themes : Sh
    data object Rest : Sh
    data class Info(val title: String, val text: String, val mark: String? = null) : Sh
    data class Confirm(val text: String, val yes: () -> Unit) : Sh
    data object HpPad : Sh
    data class HpPadFor(val id: String) : Sh
    data class Ability(val name: String?, val tpl: Tpl? = null) : Sh
    data object Templates : Sh
    data object LevelUp : Sh
    data object Dice : Sh
    data class GmAdd(val blockId: String?) : Sh
    data class GmEdit(val id: String) : Sh
    data object GmParty : Sh
    data object GmQuickPc : Sh
    data class Block(val id: String?) : Sh
    data object Std : Sh
    data object MoneyEdit : Sh
    data object Notes : Sh
}

class UiCtl(
    val open: (Sh) -> Unit,
    val close: () -> Unit,
    val pickPortrait: () -> Unit,
    val pickFile: () -> Unit,
    val saveFile: (String, String) -> Unit,
    val share: (String) -> Unit,
    val copy: (String) -> Unit,
    val paste: () -> String,
    val example: () -> String,
)
val LocalUi = staticCompositionLocalOf<UiCtl> { error("UiCtl") }

@Composable
fun App(vm: AppVM, ui: UiCtl, sheet: Sh?, onDismiss: () -> Unit) {
    val pal = LocalPal.current
    val snack = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        for (m in vm.messages) {
            snack.currentSnackbarData?.dismiss()
            launch {
                val r = snack.showSnackbar(m.text, if (m.undo) "Отменить" else null, duration = if (m.long) SnackbarDuration.Long else SnackbarDuration.Short)
                if (r == SnackbarResult.ActionPerformed) vm.undo()
            }
        }
    }
    CompositionLocalProvider(LocalUi provides ui) {
        Box(Modifier.fillMaxSize().background(pal.bg)) {
            // мягкое свечение сверху
            Box(Modifier.fillMaxWidth().height(280.dp).background(Brush.verticalGradient(listOf(pal.gold.copy(alpha = if (pal.light) 0.10f else 0.09f), Color.Transparent))))
            val route = if (vm.gmOpen) "gm" else vm.activeId ?: "list"
            AnimatedContent(
                targetState = route, label = "screen",
                transitionSpec = {
                    if (targetState != "list") (slideInHorizontally(tween(300)) { it / 4 } + fadeIn(tween(300))) togetherWith (slideOutHorizontally(tween(300)) { -it / 4 } + fadeOut(tween(200)))
                    else (slideInHorizontally(tween(300)) { -it / 4 } + fadeIn(tween(300))) togetherWith (slideOutHorizontally(tween(300)) { it / 4 } + fadeOut(tween(200)))
                }
            ) { r ->
                val c = vm.chars.firstOrNull { it.id == r }
                when {
                    r == "gm" -> GmScreen(vm)
                    c == null -> ListScreen(vm)
                    else -> SheetScreen(vm, c)
                }
            }
            RollOverlay(vm)
            UpdateDialog(vm)
            SnackbarHost(snack, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().imePadding().padding(10.dp)) { data ->
                Snackbar(data, containerColor = Color(0xF0100D0B), contentColor = Color(0xFFF1E7DA), actionColor = GoldA, shape = RoundedCornerShape(14.dp))
            }
        }
        if (sheet != null) {
            ModalBottomSheet(
                onDismissRequest = onDismiss,
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = pal.panel, contentColor = pal.text,
            ) {
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp).padding(bottom = 28.dp).imePadding()) { key(sheet) { SheetContent(vm, sheet) } }
            }
        }
    }
}

/* ---------- список персонажей ---------- */
@Composable
fun ListScreen(vm: AppVM) {
    val pal = LocalPal.current
    val ui = LocalUi.current
    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(Brush.radialGradient(listOf(GoldA, GoldB, Color(0xFF7A5524)))), contentAlignment = Alignment.Center) {
                    Text("d20", fontFamily = Serif, fontWeight = FontWeight.ExtraBold, color = Color(0xFF2A1B0B), fontSize = 18.sp)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) { Title("Лист персонажа", size = 24.sp); Text("D&D 5e · 2024", color = pal.muted, fontSize = 13.sp) }
                ListMenu(vm)
            }
        }
        item { Btn("＋ Добавить персонажа", Modifier.fillMaxWidth(), gold = true) { ui.open(Sh.Import) } }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ToolCard("🎲", "Кубики", "к4 … к100", Modifier.weight(1f)) { ui.open(Sh.Dice) }
                ToolCard("👑", "Режим мастера", if (vm.gm.round > 0) "бой · раунд ${vm.gm.round}" else "группа и инициатива", Modifier.weight(1f)) { vm.gmOpen = true }
            }
        }
        if (vm.chars.isEmpty()) item {
            Column(Modifier.fillMaxWidth().padding(vertical = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("🛡️", fontSize = 54.sp)
                Spacer(Modifier.height(8.dp))
                Text("Персонажей пока нет.\nВставь JSON или текст листа — или попробуй пример.", color = pal.muted, textAlign = TextAlign.Center)
                Spacer(Modifier.height(16.dp))
                Btn("Загрузить пример (Борг)") { vm.doImport(ui.example())?.let { vm.msg(it) } }
            }
        }
        items(vm.chars, key = { it.id }) { c ->
            Panel(Modifier.fillMaxWidth().animateItem().press { vm.open(c.id) }, brush = Brush.linearGradient(listOf(pal.hpTop, pal.panel)), radius = 20.dp, padding = 14.dp, shadow = 6.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(c, 62.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Title(c.name, Modifier.weight(1f, fill = false), size = 19.sp)
                            Spacer(Modifier.width(8.dp))
                            Chip("ур. ${c.level}", color = pal.gold, fg = pal.gold2, small = true)
                        }
                        Text(listOf(c.species, if (c.cls.isNotBlank()) "${c.cls} ${c.level}" else "Уровень ${c.level}").filter { it.isNotBlank() }.joinToString(" · "), color = pal.muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(8.dp))
                        HpBar(c)
                        Spacer(Modifier.height(6.dp))
                        Text("ХП ${c.hp.current}/${c.hp.max}" + (if (c.hp.temp > 0) " +${c.hp.temp}" else "") + " · КД ${c.ac}" + (if (c.round > 0) " · ⚔ раунд ${c.round}" else ""), color = pal.muted, fontSize = 13.sp)
                    }
                }
            }
        }
        if (vm.chars.size > 1) item {
            Btn("Выгрузить всех персонажей в JSON", Modifier.fillMaxWidth(), small = true) { ui.open(Sh.Export(exportJson(vm.chars, false), "characters")) }
        }
    }
}

/* ---------- лист персонажа ---------- */
fun tabsFor(c: Character, edit: Boolean): List<TabDef> =
    listOfNotNull(TAB_FIGHT, TAB_HERO, if (c.hasMagic || edit) TAB_MAGIC else null, TAB_MORE)

@Composable
fun SheetScreen(vm: AppVM, c: Character) {
    val pal = LocalPal.current
    val scope = rememberCoroutineScope()
    BackHandler { if (vm.editMode) vm.editMode = false else vm.open(null) }
    val tabs = tabsFor(c, vm.editMode)
    val startIdx = tabs.indexOfFirst { it.id == vm.tabId }.coerceAtLeast(0)
    val pager = key(tabs.size) { rememberPagerState(initialPage = startIdx) { tabs.size } }
    LaunchedEffect(pager, pager.currentPage) { tabs.getOrNull(pager.currentPage)?.let { vm.setTab(it.id) } }
    val cur = tabs.getOrNull(pager.currentPage)?.id ?: "fight"
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        TopBar(vm, c)
        AnimatedVisibility(vm.editMode, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Row(
                Modifier.padding(start = 14.dp, end = 14.dp, bottom = 8.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(pal.onBg).border(1.dp, pal.gold, RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("✎ Режим правки", fontWeight = FontWeight.Bold, color = pal.gold2, fontSize = 13.sp)
                Spacer(Modifier.width(8.dp))
                Text("нажимай на всё, что хочешь изменить", color = pal.muted, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        HpCard(vm, c)
        AnimatedVisibility(cur != "fight" && (c.round > 0 || c.effects.isNotEmpty()), enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            CombatStrip(vm, c)
        }
        Spacer(Modifier.height(4.dp))
        HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth()) { page ->
            when (tabs.getOrNull(page)?.id) {
                "fight" -> FightTab(vm, c)
                "hero" -> HeroTab(vm, c)
                "magic" -> MagicTab(vm, c)
                else -> MoreTab(vm, c)
            }
        }
        BottomNav(tabs, pager.currentPage) { i -> scope.launch { pager.animateScrollToPage(i) } }
    }
}

@Composable
fun BottomNav(tabs: List<TabDef>, current: Int, onSelect: (Int) -> Unit) {
    val pal = LocalPal.current
    Row(
        Modifier.navigationBarsPadding().padding(start = 12.dp, end = 12.dp, bottom = 8.dp, top = 4.dp).fillMaxWidth()
            .shadow(10.dp, RoundedCornerShape(26.dp), ambientColor = Color.Black, spotColor = Color.Black)
            .clip(RoundedCornerShape(26.dp)).background(pal.panel).border(1.dp, pal.line, RoundedCornerShape(26.dp))
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceAround
    ) {
        tabs.forEachIndexed { i, t ->
            val sel = i == current
            val bg by animateColorAsState(if (sel) pal.onBg else Color.Transparent, tween(220), label = "navbg")
            val fg by animateColorAsState(if (sel) pal.gold2 else pal.muted, tween(220), label = "navfg")
            val sc by animateFloatAsState(if (sel) 1.12f else 1f, spring(dampingRatio = 0.45f, stiffness = 500f), label = "navsc")
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).clickable { onSelect(i) }.padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(Modifier.clip(RoundedCornerShape(50)).background(bg).padding(horizontal = 18.dp, vertical = 4.dp)) {
                    Text(t.icon, fontSize = 18.sp, modifier = Modifier.graphicsLayer { scaleX = sc; scaleY = sc })
                }
                Text(t.name, fontSize = 11.5.sp, color = fg, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium, maxLines = 1)
            }
        }
    }
}

@Composable
fun TopBar(vm: AppVM, c: Character) {
    val pal = LocalPal.current
    val ui = LocalUi.current
    var menu by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(40.dp).press { vm.open(null) }.clip(RoundedCornerShape(12.dp)).background(pal.panel).border(1.dp, pal.line, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад", tint = pal.text)
        }
        Spacer(Modifier.width(10.dp))
        Avatar(c, 42.dp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(c.name, fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 20.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, color = pal.text)
            Text(c.subtitle, fontSize = 12.5.sp, color = pal.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        AnimatedContent(vm.editMode, label = "editbtn", transitionSpec = { (fadeIn(tween(180)) togetherWith fadeOut(tween(120))) }) { e ->
            if (e) Btn("Готово", gold = true, small = true) { vm.editMode = false }
            else Sq("✎", size = 40.dp, fontSize = 18.sp) { vm.editMode = true }
        }
        Spacer(Modifier.width(8.dp))
        Box {
            Box(Modifier.size(40.dp).press { menu = true }.clip(RoundedCornerShape(12.dp)).background(pal.panel).border(1.dp, pal.line, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.MoreVert, "Меню", tint = pal.text)
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }, containerColor = pal.panel) {
                val close = { menu = false }
                MenuItem("⬆  Повысить уровень", pal.gold2, close) { ui.open(Sh.LevelUp) }
                MenuItem("🎲  Кубики", pal.text, close) { ui.open(Sh.Dice) }
                MenuItem("↶  Отменить последнее", pal.text, close) { vm.undo() }
                MenuItem("⤴  Экспорт в JSON", pal.text, close) { ui.open(Sh.Export(exportJson(listOf(c), true), c.name)) }
                MenuItem("🖼  Сменить портрет", pal.text, close) { ui.pickPortrait() }
                if (c.portrait.isNotBlank()) MenuItem("✕  Убрать портрет", pal.text, close) { vm.setPortrait("") }
                MenuItem("☾  Отдых", pal.text, close) { ui.open(Sh.Rest) }
                MenuItem("🎨  Оформление", pal.text, close) { ui.open(Sh.Themes) }
                MenuItem("⎘  Дублировать", pal.text, close) { vm.duplicate() }
                MenuItem("🗑  Удалить персонажа", pal.red, close) { ui.open(Sh.Confirm("Удалить «${c.name}» навсегда?") { vm.deleteActive() }) }
            }
        }
    }
}

@Composable
fun HpCard(vm: AppVM, c: Character) {
    val pal = LocalPal.current
    val ui = LocalUi.current
    val haptic = LocalHapticFeedback.current
    val flash = remember { Animatable(Color.Transparent) }
    LaunchedEffect(vm.flashTick) {
        if (vm.flashTick == 0L) return@LaunchedEffect
        val col = when (vm.flashKind) { "dmg" -> pal.red; "heal" -> pal.green; else -> pal.blue }
        haptic.performHapticFeedback(if (vm.flashKind == "dmg") HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove)
        flash.snapTo(col.copy(alpha = 0.34f)); flash.animateTo(Color.Transparent, tween(700))
    }
    val big = TextStyle(fontFamily = Serif, fontWeight = FontWeight.ExtraBold, fontSize = 40.sp, color = pal.text)
    Panel(
        Modifier.padding(horizontal = 14.dp).fillMaxWidth().animateContentSize(tween(250)).drawWithContent { drawContent(); drawRect(flash.value) },
        brush = Brush.linearGradient(listOf(pal.hpTop, pal.panel)), radius = 22.dp, padding = 14.dp, shadow = 8.dp
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable { ui.open(Sh.HpPad) }) {
                Caps("Хиты · нажми, чтобы изменить")
                Row(verticalAlignment = Alignment.Bottom) {
                    Rolling(c.hp.current, big)
                    Text(" / ${c.hp.max}", color = pal.muted, fontFamily = Serif, fontWeight = FontWeight.SemiBold, fontSize = 19.sp, modifier = Modifier.padding(bottom = 6.dp))
                    AnimatedVisibility(c.hp.temp > 0, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                        Text("  🛡${c.hp.temp}", color = pal.tempTx, fontWeight = FontWeight.Bold, fontSize = 17.sp, modifier = Modifier.padding(bottom = 7.dp))
                    }
                }
            }
            Sq("−1", size = 50.dp, color = pal.minus, fontSize = 17.sp) { vm.damage(1, "") }
            Spacer(Modifier.width(8.dp))
            Sq("+1", size = 50.dp, color = pal.plus, fontSize = 17.sp) { vm.heal(1, "") }
        }
        Spacer(Modifier.height(10.dp))
        HpBar(c, 10.dp, Modifier.clickable { ui.open(Sh.HpPad) })
        val last = c.log.firstOrNull()
        if (last != null) {
            Row(Modifier.fillMaxWidth().padding(top = 7.dp).clip(RoundedCornerShape(6.dp)).clickable { ui.open(Sh.Log) }) {
                Text(logLabel(last) + (if (last.src.isNotBlank()) " · ${last.src}" else "") + " · " + logChange(last), Modifier.weight(1f), fontSize = 12.5.sp, color = pal.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(fmtTime(last.t) + " · журнал ›", fontSize = 12.5.sp, color = pal.muted)
            }
        }
        AnimatedVisibility(c.hp.current == 0, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Column(Modifier.padding(top = 12.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(pal.sunk).border(1.dp, pal.red, RoundedCornerShape(12.dp)).padding(12.dp)) {
                Text("Спасброски от смерти", fontWeight = FontWeight.Bold, color = pal.condTx)
                listOf("Успехи" to true, "Провалы" to false).forEach { (lbl, ok) ->
                    val cnt = if (ok) c.deathSaves.success else c.deathSaves.fail
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(lbl, Modifier.weight(1f), color = pal.text)
                        repeat(3) { i ->
                            Box(Modifier.padding(start = 8.dp).clip(CircleShape).clickable {
                                vm.edit { x -> val v = if (cnt > i) i else i + 1; x.copy(deathSaves = if (ok) x.deathSaves.copy(success = v) else x.deathSaves.copy(fail = v)) }
                            }) { Dot(i < cnt, size = 24.dp, color = if (ok) pal.green else pal.red) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MenuItem(t: String, color: Color, close: () -> Unit, f: () -> Unit) =
    DropdownMenuItem(text = { Text(t, color = color) }, onClick = { close(); f() })

fun logLabel(e: LogEntry) = when (e.k) { "dmg" -> "−${e.v}"; "heal" -> "+${e.v}"; "temp" -> "🛡${e.v}"; "set" -> "✎"; "rest" -> "☾"; else -> "" }
fun logChange(e: LogEntry) = if (e.from == e.to && e.tf != e.tt) "врем. ${e.tf} → ${e.tt}" else "${e.from} → ${e.to}"
fun fmtTime(t: Long): String {
    val d = java.util.Calendar.getInstance().apply { timeInMillis = t }
    val now = java.util.Calendar.getInstance()
    val hm = String.format(java.util.Locale.ROOT, "%02d:%02d", d.get(java.util.Calendar.HOUR_OF_DAY), d.get(java.util.Calendar.MINUTE))
    return if (d.get(java.util.Calendar.DAY_OF_YEAR) == now.get(java.util.Calendar.DAY_OF_YEAR) && d.get(java.util.Calendar.YEAR) == now.get(java.util.Calendar.YEAR)) hm
    else String.format(java.util.Locale.ROOT, "%02d.%02d %s", d.get(java.util.Calendar.DAY_OF_MONTH), d.get(java.util.Calendar.MONTH) + 1, hm)
}

@Composable
fun CombatStrip(vm: AppVM, c: Character) {
    val pal = LocalPal.current
    Row(
        Modifier.padding(start = 14.dp, end = 14.dp, top = 8.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(pal.panel).border(1.dp, pal.gold, RoundedCornerShape(14.dp)).padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(if (c.round > 0) "⚔ ${c.round}" else "⏳", fontFamily = Serif, fontWeight = FontWeight.Bold, color = pal.text)
        Spacer(Modifier.width(8.dp))
        LazyRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (c.effects.isEmpty()) item { Text("эффектов нет", color = pal.muted, fontSize = 12.5.sp) }
            items(c.effects, key = { it.id }) { e -> Box(Modifier.animateItem()) { Chip("${e.name} · ${rounds(e.rounds)}", color = if (e.conc) pal.violet else pal.line, small = true) } }
        }
        Spacer(Modifier.width(6.dp))
        Btn("▶ Ход", gold = true, small = true) { vm.nextTurn() }
    }
}

@Composable
fun ToolCard(icon: String, title: String, sub: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val pal = LocalPal.current
    Row(
        modifier.press(onClick = onClick).shadow(4.dp, RoundedCornerShape(18.dp)).clip(RoundedCornerShape(18.dp)).background(pal.panel).border(1.dp, pal.line, RoundedCornerShape(18.dp)).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(pal.onBg), contentAlignment = Alignment.Center) { Text(icon, fontSize = 20.sp) }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(title, fontWeight = FontWeight.Bold, color = pal.text, fontSize = 14.5.sp, maxLines = 1)
            Text(sub, color = pal.muted, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun ListMenu(vm: AppVM) {
    val pal = LocalPal.current
    val ui = LocalUi.current
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var open by remember { mutableStateOf(false) }
    Box {
        Sq("⋯", size = 42.dp, fontSize = 20.sp) { open = true }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = pal.panel) {
            val close = { open = false }
            MenuItem("🎨  Оформление", pal.text, close) { ui.open(Sh.Themes) }
            MenuItem(if (Updater.checking) "⟳  Проверяю…" else "⟳  Проверить обновления", pal.text, close) { Updater.check(ctx, true) { vm.msg(it) } }
            if (vm.chars.size > 1) MenuItem("⤴  Выгрузить всех в JSON", pal.text, close) { ui.open(Sh.Export(exportJson(vm.chars, false), "characters")) }
            DropdownMenuItem(text = { Text("Версия ${Updater.localName(ctx)}", color = pal.muted, fontSize = 12.sp) }, onClick = close, enabled = false)
        }
    }
}

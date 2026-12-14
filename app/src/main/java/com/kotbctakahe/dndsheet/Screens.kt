@file:OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)

package com.kotbctakahe.dndsheet

import androidx.activity.compose.BackHandler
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
            AnimatedContent(
                targetState = vm.activeId, label = "screen",
                transitionSpec = {
                    if (targetState != null) (slideInHorizontally(tween(300)) { it / 4 } + fadeIn(tween(300))) togetherWith (slideOutHorizontally(tween(300)) { -it / 4 } + fadeOut(tween(200)))
                    else (slideInHorizontally(tween(300)) { -it / 4 } + fadeIn(tween(300))) togetherWith (slideOutHorizontally(tween(300)) { it / 4 } + fadeOut(tween(200)))
                }
            ) { id ->
                val c = vm.chars.firstOrNull { it.id == id }
                if (c == null) ListScreen(vm) else SheetScreen(vm, c)
            }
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
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp).padding(bottom = 28.dp).imePadding()) { SheetContent(vm, sheet) }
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
                Sq("🎨", size = 42.dp, fontSize = 18.sp) { ui.open(Sh.Themes) }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Btn("⤓ Импорт", Modifier.weight(1f), gold = true) { ui.open(Sh.Import) }
                Btn("＋ Новый", Modifier.weight(1f)) { vm.newChar() }
            }
        }
        if (vm.chars.isEmpty()) item {
            Column(Modifier.fillMaxWidth().padding(vertical = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("🛡️", fontSize = 54.sp)
                Spacer(Modifier.height(8.dp))
                Text("Персонажей пока нет.\nВставь JSON или текст листа, либо создай нового.", color = pal.muted, textAlign = TextAlign.Center)
                Spacer(Modifier.height(16.dp))
                Btn("Загрузить пример (Борг)") { vm.doImport(ui.example())?.let { vm.msg(it) } }
            }
        }
        items(vm.chars, key = { it.id }) { c ->
            Panel(Modifier.fillMaxWidth().animateItem().press { vm.open(c.id) }, padding = 14.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(c, 58.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Title(c.name, size = 19.sp)
                        Text(listOf(c.species, if (c.cls.isNotBlank()) "${c.cls} ${c.level}" else "Уровень ${c.level}").filter { it.isNotBlank() }.joinToString(" · "), color = pal.muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(8.dp))
                        HpBar(c)
                        Spacer(Modifier.height(6.dp))
                        Text("ХП ${c.hp.current}/${c.hp.max}" + (if (c.hp.temp > 0) " +${c.hp.temp}" else "") + " · КД ${c.ac}" + (if (c.round > 0) " · ⚔ раунд ${c.round}" else ""), color = pal.muted, fontSize = 13.sp)
                    }
                }
            }
        }
        if (vm.chars.isNotEmpty()) item {
            Btn("Выгрузить всех персонажей в JSON", Modifier.fillMaxWidth(), small = true) { ui.open(Sh.Export(exportJson(vm.chars, false), "characters")) }
        }
    }
}

/* ---------- лист персонажа ---------- */
@Composable
fun SheetScreen(vm: AppVM, c: Character) {
    val pal = LocalPal.current
    val scope = rememberCoroutineScope()
    BackHandler { vm.open(null) }
    val pager = rememberPagerState(initialPage = vm.tab.coerceIn(0, TABS.lastIndex)) { TABS.size }
    LaunchedEffect(pager.currentPage) { vm.setTabIndex(pager.currentPage) }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        TopBar(vm, c)
        HpCard(vm, c)
        AnimatedVisibility(pager.currentPage != 0 && (c.round > 0 || c.effects.isNotEmpty()), enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            CombatStrip(vm, c)
        }
        ScrollableTabRow(
            selectedTabIndex = pager.currentPage, edgePadding = 12.dp, containerColor = pal.bg, contentColor = pal.gold2, divider = {},
            modifier = Modifier.padding(top = 6.dp)
        ) {
            TABS.forEachIndexed { i, t ->
                val sel = pager.currentPage == i
                Tab(selected = sel, onClick = { scope.launch { pager.animateScrollToPage(i) } }, selectedContentColor = pal.gold2, unselectedContentColor = pal.muted,
                    text = { Text(t, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium, fontSize = 14.sp) })
            }
        }
        HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth()) { page ->
            when (page) {
                0 -> TurnTab(vm, c)
                1 -> MainTab(vm, c)
                2 -> CombatTab(vm, c)
                3 -> MagicTab(vm, c)
                4 -> GearTab(vm, c)
                5 -> TraitsTab(vm, c)
                else -> BioTab(vm, c)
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
        Avatar(c, 42.dp) { ui.pickPortrait() }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(c.name, fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 20.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, color = pal.text)
            Text(c.subtitle, fontSize = 12.5.sp, color = pal.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Sq("↶", size = 40.dp, fontSize = 20.sp) { vm.undo() }
        Spacer(Modifier.width(8.dp))
        Box {
            Box(Modifier.size(40.dp).press { menu = true }.clip(RoundedCornerShape(12.dp)).background(pal.panel).border(1.dp, pal.line, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.MoreVert, "Меню", tint = pal.text)
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }, containerColor = pal.panel) {
                val close = { menu = false }
                MenuItem("⤴  Экспорт в JSON", pal.text, close) { ui.open(Sh.Export(exportJson(listOf(c), true), c.name)) }
                MenuItem("🖼  Сменить портрет", pal.text, close) { ui.pickPortrait() }
                if (c.portrait.isNotBlank()) MenuItem("✕  Убрать портрет", pal.text, close) { vm.setPortrait("") }
                MenuItem("🎨  Оформление", pal.text, close) { ui.open(Sh.Themes) }
                MenuItem("☾  Отдых", pal.text, close) { ui.open(Sh.Rest) }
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
    val focus = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    var num by remember { mutableStateOf("") }
    var src by remember { mutableStateOf("") }
    val flash = remember { Animatable(Color.Transparent) }
    fun pulse(col: Color) { scope.launch { flash.snapTo(col.copy(alpha = 0.32f)); flash.animateTo(Color.Transparent, tween(700)) } }
    fun dmg(n: Int) { if (n <= 0) return; vm.damage(n, src.trim()); haptic.performHapticFeedback(HapticFeedbackType.LongPress); pulse(pal.red); num = ""; src = ""; focus.clearFocus() }
    fun heal(n: Int) { if (n <= 0) return; vm.heal(n, src.trim()); haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); pulse(pal.green); num = ""; src = ""; focus.clearFocus() }
    fun temp(n: Int) { vm.setTemp(n, src.trim()); pulse(pal.blue); num = ""; src = ""; focus.clearFocus() }
    val big = TextStyle(fontFamily = Serif, fontWeight = FontWeight.ExtraBold, fontSize = 42.sp, color = pal.text)

    Panel(
        Modifier.padding(horizontal = 14.dp).fillMaxWidth().animateContentSize(tween(250))
            .drawWithContent { drawContent(); drawRect(flash.value) },
        brush = Brush.linearGradient(listOf(pal.hpTop, pal.panel)), radius = 20.dp, padding = 14.dp
    ) {
        if (vm.hpCollapsed) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Rolling(c.hp.current, big.copy(fontSize = 24.sp))
                Text(" / ${c.hp.max}", color = pal.muted, fontFamily = Serif, fontSize = 15.sp)
                if (c.hp.temp > 0) Text("  🛡${c.hp.temp}", color = pal.tempTx, fontSize = 13.sp)
                Spacer(Modifier.width(10.dp))
                HpBar(c, 8.dp, Modifier.weight(1f))
                Spacer(Modifier.width(10.dp))
                Sq("−1", size = 38.dp, color = pal.minus, fontSize = 15.sp) { dmg(1) }
                Spacer(Modifier.width(6.dp))
                Sq("+1", size = 38.dp, color = pal.plus, fontSize = 15.sp) { heal(1) }
                Spacer(Modifier.width(4.dp))
                Icon(Icons.Default.KeyboardArrowDown, "Развернуть", tint = pal.muted, modifier = Modifier.size(30.dp).clip(CircleShape).clickable { vm.toggleCollapsed() })
            }
            return@Panel
        }
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Caps("Хиты")
                Row(verticalAlignment = Alignment.Bottom) {
                    Rolling(c.hp.current, big)
                    Text(" / ${c.hp.max}", color = pal.muted, fontFamily = Serif, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, modifier = Modifier.padding(bottom = 6.dp))
                }
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Chip("🛡 ${c.hp.temp} врем.", color = pal.blue, fg = pal.tempTx) { ui.open(Sh.HpEdit) }
                    Icon(Icons.Default.KeyboardArrowUp, "Свернуть", tint = pal.muted, modifier = Modifier.padding(start = 4.dp).size(28.dp).clip(CircleShape).clickable { vm.toggleCollapsed() })
                }
                Chip("✎ изменить") { ui.open(Sh.HpEdit) }
            }
        }
        Spacer(Modifier.height(10.dp))
        HpBar(c, 12.dp)
        val last = c.log.firstOrNull()
        Row(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 10.dp).clip(RoundedCornerShape(6.dp)).clickable { ui.open(Sh.Log) }) {
            Text(
                if (last == null) "Журнал хитов пуст" else logLabel(last) + (if (last.src.isNotBlank()) " · ${last.src}" else "") + " · " + logChange(last),
                Modifier.weight(1f), fontSize = 12.5.sp, color = pal.muted, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text((if (last != null) fmtTime(last.t) + " · " else "") + "журнал ›", fontSize = 12.5.sp, color = pal.muted)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Sq("−5", size = 48.dp, color = pal.minus, fontSize = 16.sp) { dmg(5) }
            Sq("−1", size = 48.dp, color = pal.minus, fontSize = 16.sp) { dmg(1) }
            Box(Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(12.dp)).background(pal.panel2).border(1.dp, pal.line, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                if (num.isEmpty()) Text("число", color = pal.muted, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                BasicTextField(
                    num, { s -> num = s.filter { it.isDigit() }.take(4) }, Modifier.fillMaxWidth(), singleLine = true,
                    textStyle = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, color = pal.text),
                    cursorBrush = SolidColor(pal.gold),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focus.clearFocus() })
                )
            }
            Sq("+1", size = 48.dp, color = pal.plus, fontSize = 16.sp) { heal(1) }
            Sq("+5", size = 48.dp, color = pal.plus, fontSize = 16.sp) { heal(5) }
        }
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth().height(38.dp).clip(RoundedCornerShape(10.dp)).background(pal.panel2).border(1.dp, pal.line, RoundedCornerShape(10.dp)).padding(horizontal = 12.dp), contentAlignment = Alignment.CenterStart) {
            if (src.isEmpty()) Text("от кого или чего (необязательно)", color = pal.muted, fontSize = 13.5.sp)
            BasicTextField(src, { src = it.take(60) }, Modifier.fillMaxWidth(), singleLine = true, textStyle = TextStyle(fontSize = 14.sp, color = pal.text), cursorBrush = SolidColor(pal.gold),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }))
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Btn("Урон", Modifier.weight(1f), bg = pal.redBg, fg = pal.redTx, border = pal.red) { val n = num.toIntOrNull() ?: 0; if (n > 0) dmg(n) else vm.msg("Введи число") }
            Btn("Лечение", Modifier.weight(1f), bg = pal.greenBg, fg = pal.greenTx, border = pal.green) { val n = num.toIntOrNull() ?: 0; if (n > 0) heal(n) else vm.msg("Введи число") }
            Btn("Врем. хиты", Modifier.weight(1f), bg = pal.blueBg, fg = pal.blueTx, border = pal.blue) { temp(num.toIntOrNull() ?: 0) }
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

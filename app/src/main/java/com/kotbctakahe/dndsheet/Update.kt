package com.kotbctakahe.dndsheet

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.longOrNull
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** Проверка и установка обновлений из релизов GitHub. */
object Updater {
    private const val API = "https://api.github.com/repos/KOTBCTAKAHE/dnd/releases/latest"
    data class Upd(val code: Long, val name: String, val notes: String, val url: String, val size: Long)

    var avail by mutableStateOf<Upd?>(null)
    var progress by mutableFloatStateOf(-1f)
    var busy by mutableStateOf(false)
    var checking by mutableStateOf(false)
    private val main = Handler(Looper.getMainLooper())

    fun localCode(ctx: Context): Long = runCatching { PackageInfoCompat.getLongVersionCode(ctx.packageManager.getPackageInfo(ctx.packageName, 0)) }.getOrDefault(0)
    fun localName(ctx: Context): String = runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "" }.getOrDefault("")

    fun check(ctx: Context, manual: Boolean, msg: (String) -> Unit) {
        if (checking) return
        checking = true
        val app = ctx.applicationContext
        Thread {
            try {
                val c = (URL(API).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8000; readTimeout = 10000
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "DndSheet")
                }
                val txt = c.inputStream.bufferedReader().use { it.readText() }
                val o = JSON.parseToJsonElement(txt).jsonObject
                val tag = (o["tag_name"] as? JsonPrimitive)?.content ?: ""
                val code = Regex("(\\d+)$").find(tag)?.value?.toLongOrNull() ?: 0
                val asset = (o["assets"] as? JsonArray)?.mapNotNull { it as? JsonObject }?.firstOrNull { ((it["name"] as? JsonPrimitive)?.content ?: "").endsWith(".apk") }
                val url = (asset?.get("browser_download_url") as? JsonPrimitive)?.content
                val size = (asset?.get("size") as? JsonPrimitive)?.longOrNull ?: 0
                val notes = ((o["body"] as? JsonPrimitive)?.content ?: "").trim()
                val local = localCode(app)
                main.post {
                    checking = false
                    if (url != null && code > local) avail = Upd(code, tag.removePrefix("v"), notes, url, size)
                    else if (manual) msg("✓ Установлена последняя версия (${localName(app)})")
                }
            } catch (e: Exception) {
                main.post { checking = false; if (manual) msg("Не удалось проверить обновления: нет интернета?") }
            }
        }.start()
    }

    fun download(ctx: Context, msg: (String) -> Unit) {
        val u = avail ?: return
        if (busy) return
        busy = true; progress = 0f
        val app = ctx.applicationContext
        Thread {
            try {
                val file = File(app.cacheDir, "update.apk")
                val c = (URL(u.url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 10000; readTimeout = 20000; instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "DndSheet")
                }
                val total = c.contentLengthLong.takeIf { it > 0 } ?: u.size
                c.inputStream.use { inp ->
                    file.outputStream().use { out ->
                        val buf = ByteArray(32 * 1024); var done = 0L; var n: Int
                        while (inp.read(buf).also { n = it } > 0) {
                            out.write(buf, 0, n); done += n
                            if (total > 0) { val p = done.toFloat() / total; main.post { progress = p } }
                        }
                    }
                }
                main.post { busy = false; progress = 1f; install(ctx, file, msg) }
            } catch (e: Exception) {
                main.post { busy = false; progress = -1f; msg("Не удалось скачать обновление") }
            }
        }.start()
    }

    private fun install(ctx: Context, file: File, msg: (String) -> Unit) {
        if (Build.VERSION.SDK_INT >= 26 && !ctx.packageManager.canRequestPackageInstalls()) {
            msg("Разреши установку из этого приложения и снова нажми «Обновить»")
            runCatching { ctx.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + ctx.packageName)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            return
        }
        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".files", file)
        val i = Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { ctx.startActivity(i) }.onFailure { msg("Не получилось открыть установщик") }
    }
}

@Composable
fun UpdateDialog(vm: AppVM) {
    val u = Updater.avail ?: return
    val pal = LocalPal.current
    val ctx = LocalContext.current
    AlertDialog(
        onDismissRequest = { if (!Updater.busy) Updater.avail = null },
        containerColor = pal.panel, titleContentColor = pal.text, textContentColor = pal.text,
        title = { Text("Обновление ${u.name}", fontFamily = Serif, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text("Сейчас: ${Updater.localName(ctx)}" + if (u.size > 0) " · размер ${"%.1f".format(u.size / 1048576f)} МБ" else "", fontSize = 13.sp, color = pal.muted)
                if (u.notes.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Column(Modifier.heightIn(max = 220.dp).verticalScroll(rememberScrollState())) { Text(u.notes, fontSize = 14.sp, color = pal.text) }
                }
                if (Updater.busy || Updater.progress >= 0f) {
                    Spacer(Modifier.height(12.dp))
                    ProgressLine(maxOf(0f, Updater.progress), pal.gold, Modifier.fillMaxWidth(), 8.dp)
                    Text(if (Updater.busy) "Скачиваю… ${(Updater.progress * 100).toInt()}%" else "Скачано — откроется установщик", fontSize = 12.sp, color = pal.muted)
                }
                Spacer(Modifier.height(6.dp))
                Text("Персонажи сохранятся.", fontSize = 12.sp, color = pal.muted)
            }
        },
        confirmButton = { TextButton(onClick = { Updater.download(ctx) { vm.msg(it, long = true) } }, enabled = !Updater.busy) { Text(if (Updater.progress >= 1f) "Установить" else "Обновить", color = pal.gold2, fontWeight = FontWeight.Bold) } },
        dismissButton = { TextButton(onClick = { Updater.avail = null }, enabled = !Updater.busy) { Text("Позже", color = pal.muted) } },
    )
}

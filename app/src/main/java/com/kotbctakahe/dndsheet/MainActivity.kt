package com.kotbctakahe.dndsheet

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.webkit.JavascriptInterface
import android.webkit.WebView
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.exifinterface.media.ExifInterface
import java.io.ByteArrayOutputStream

class MainActivity : ComponentActivity() {
    private val vm: AppVM by viewModels()
    private var migrator: WebView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (vm.needsMigration && !vm.migrationStarted) startMigration()
        if (savedInstanceState == null) Updater.check(this, manual = false) { vm.msg(it) }

        setContent {
            val pal = THEMES[vm.theme]?.second ?: DarkPal
            LaunchedEffect(pal.light) {
                val style = if (pal.light) SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                else SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            var sheet by remember { mutableStateOf<Sh?>(null) }
            var pendingSave by remember { mutableStateOf<String?>(null) }

            val portraitL = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
                if (uri != null) { val d = loadPortrait(this, uri); if (d != null) { vm.setPortrait(d); vm.msg("Портрет обновлён") } else vm.msg("Не получилось открыть картинку") }
            }
            val fileL = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
                if (uri != null) {
                    val t = runCatching { contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) } }.getOrNull()
                    if (t == null) vm.msg("Не получилось прочитать файл")
                    else { val err = vm.doImport(t); if (err == null) sheet = null else vm.msg(err, long = true) }
                }
            }
            val saveL = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
                val t = pendingSave; pendingSave = null
                if (uri != null && t != null) {
                    val ok = runCatching { contentResolver.openOutputStream(uri, "wt")?.use { it.write(t.toByteArray(Charsets.UTF_8)) } }.isSuccess
                    vm.msg(if (ok) "Файл сохранён" else "Не удалось сохранить файл")
                }
            }
            val clip = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val example = remember { runCatching { assets.open("borg.json").use { it.readBytes().toString(Charsets.UTF_8) } }.getOrDefault("") }

            val ui = remember {
                UiCtl(
                    open = { sheet = it },
                    close = { sheet = null },
                    pickPortrait = { portraitL.launch("image/*") },
                    pickFile = { fileL.launch("*/*") },
                    saveFile = { t, n -> pendingSave = t; saveL.launch(n) },
                    share = { t ->
                        val i = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, t)
                        startActivity(Intent.createChooser(i, "Отправить персонажа"))
                    },
                    copy = { t -> clip.setPrimaryClip(ClipData.newPlainText("character.json", t)); vm.msg("Скопировано") },
                    paste = { clip.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(this)?.toString() ?: "" },
                    example = { example },
                )
            }
            AppTheme(pal) { App(vm, ui, sheet) { sheet = null } }
        }
    }

    override fun onStop() { super.onStop(); vm.flush() }

    /** Переносит персонажей из старой веб-версии (localStorage WebView). */
    private fun startMigration() {
        vm.migrationStarted = true
        var done = false
        fun finish(s: String?) { if (done) return; done = true; vm.finishMigration(s); migrator?.destroy(); migrator = null }
        val w = WebView(this)
        migrator = w
        w.settings.javaScriptEnabled = true
        w.settings.domStorageEnabled = true
        w.settings.allowFileAccess = true
        w.addJavascriptInterface(MigrationBridge { s -> runOnUiThread { finish(s) } }, "Bridge")
        w.loadUrl("file:///android_asset/migrate.html")
        Handler(Looper.getMainLooper()).postDelayed({ finish(null) }, 5000)
    }

    class MigrationBridge(private val cb: (String?) -> Unit) {
        @JavascriptInterface fun done(s: String?) = cb(s)
    }
}

fun loadPortrait(ctx: Context, uri: Uri): String? {
  return runCatching {
    val cr = ctx.contentResolver
    val rot = cr.openInputStream(uri)?.use { ExifInterface(it).rotationDegrees } ?: 0
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    var sample = 1
    while (minOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= 360) sample *= 2
    val bmp = cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) } ?: return null
    val s = minOf(bmp.width, bmp.height)
    var sq = Bitmap.createBitmap(bmp, (bmp.width - s) / 2, (bmp.height - s) / 2, s, s)
    if (rot != 0) sq = Bitmap.createBitmap(sq, 0, 0, sq.width, sq.height, Matrix().apply { postRotate(rot.toFloat()) }, true)
    val out = Bitmap.createScaledBitmap(sq, 320, 320, true)
    val bos = ByteArrayOutputStream()
    out.compress(Bitmap.CompressFormat.JPEG, 82, bos)
    "data:image/jpeg;base64," + Base64.encodeToString(bos.toByteArray(), Base64.NO_WRAP)
  }.getOrNull()
}

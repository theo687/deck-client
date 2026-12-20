package de.theo687.deck.data.update

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException

/** Eine neuere Version, die als APK an einem GitHub-Release hängt. */
data class UpdateInfo(val version: String, val apkUrl: String, val notes: String)

/** Ergebnis der Prüfung: entweder aktuell oder ein Update. */
sealed interface UpdateCheck {
    data object UpToDate : UpdateCheck
    data class Available(val info: UpdateInfo) : UpdateCheck
}

/**
 * Selbst-Updater: fragt die GitHub-Releases ab, lädt die APK und startet den Android-Installer.
 * Android verlangt dabei immer eine Bestätigung des Nutzers; die Signatur muss zur installierten App passen.
 */
class Updater(
    private val client: OkHttpClient = OkHttpClient(),
    private val releasesUrl: String = "https://api.github.com/repos/theo687/desk-for-android/releases",
) {
    /** [includePrereleases] ist nur sinnvoll, solange es noch keine stabile Version gibt oder bei Beta-Tests. */
    suspend fun check(currentVersion: String, includePrereleases: Boolean): UpdateCheck = withContext(Dispatchers.IO) {
        val req = Request.Builder().url("$releasesUrl?per_page=20").header("Accept", "application/vnd.github+json").build()
        client.newCall(req).execute().use { res ->
            if (!res.isSuccessful) throw IOException("GitHub antwortet mit ${res.code}")
            val best = parseBest(res.body?.string().orEmpty(), currentVersion, includePrereleases)
            if (best == null) UpdateCheck.UpToDate else UpdateCheck.Available(best)
        }
    }

    /** Lädt die APK in den Cache und gibt die Datei zurück. [onProgress] liefert 0..1 (oder -1, wenn die Größe unbekannt ist). */
    suspend fun download(context: Context, info: UpdateInfo, onProgress: (Float) -> Unit = {}): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "updates").apply { deleteRecursively(); mkdirs() }
        val target = File(dir, "deck-${info.version}.apk")
        val req = Request.Builder().url(info.apkUrl).build()
        client.newCall(req).execute().use { res ->
            if (!res.isSuccessful) throw IOException("Download fehlgeschlagen (${res.code})")
            val body = res.body ?: throw IOException("Leere Antwort")
            val total = body.contentLength()
            var done = 0L
            body.byteStream().use { input ->
                target.outputStream().use { out ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        done += n
                        onProgress(if (total > 0) done.toFloat() / total else -1f)
                    }
                }
            }
        }
        target
    }

    companion object {
        /** Installer-Intent für eine heruntergeladene APK (Datei kommt über den FileProvider). */
        fun installIntent(context: Context, apk: File): Intent {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", apk)
            return Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        /** Debug-Builds haben eine andere App-ID und Signatur und können sich nicht aus Releases aktualisieren. */
        fun isSupported(context: Context) = context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE == 0

        /** Version aus dem Tag/Namen: "v0.2.0-beta.1" → [0,2,0] plus Pre-release-Kennung. */
        internal fun parse(raw: String): Pair<List<Int>, String?>? {
            val m = Regex("""^v?(\d+(?:\.\d+)*)(?:-([0-9A-Za-z.-]+))?""").find(raw.trim()) ?: return null
            return m.groupValues[1].split(".").map { it.toInt() } to m.groupValues[2].ifEmpty { null }
        }

        /** true, wenn [candidate] neuer ist als [current]. Eine Vollversion schlägt ihre Beta (0.2.0 > 0.2.0-beta.1). */
        fun isNewer(candidate: String, current: String): Boolean {
            val (cv, cpre) = parse(candidate) ?: return false
            val (ov, opre) = parse(current.removeSuffix("-debug")) ?: return false
            for (i in 0 until maxOf(cv.size, ov.size)) {
                val a = cv.getOrElse(i) { 0 }
                val b = ov.getOrElse(i) { 0 }
                if (a != b) return a > b
            }
            return when {
                cpre == opre -> false
                cpre == null -> true
                opre == null -> false
                else -> comparePre(cpre, opre) > 0
            }
        }

        private fun comparePre(a: String, b: String): Int {
            val pa = a.split("."); val pb = b.split(".")
            for (i in 0 until maxOf(pa.size, pb.size)) {
                val x = pa.getOrNull(i) ?: return -1
                val y = pb.getOrNull(i) ?: return 1
                val nx = x.toIntOrNull(); val ny = y.toIntOrNull()
                val c = if (nx != null && ny != null) nx.compareTo(ny) else x.compareTo(y)
                if (c != 0) return c
            }
            return 0
        }

        /** Wählt aus der Release-Liste das neueste Release mit APK, das neuer als [current] ist. */
        internal fun parseBest(json: String, current: String, includePrereleases: Boolean): UpdateInfo? {
            val releases: JsonArray = Json.parseToJsonElement(json).jsonArray
            var best: UpdateInfo? = null
            for (r in releases) {
                val o: JsonObject = r.jsonObject
                if (o["draft"]?.jsonPrimitive?.boolean == true) continue
                if (!includePrereleases && o["prerelease"]?.jsonPrimitive?.boolean == true) continue
                val tag = o["tag_name"]?.jsonPrimitive?.content ?: continue
                val apk = o["assets"]?.jsonArray?.map { it.jsonObject }
                    ?.firstOrNull { it["name"]?.jsonPrimitive?.content?.endsWith(".apk") == true } ?: continue
                val url = apk["browser_download_url"]?.jsonPrimitive?.content ?: continue
                if (!isNewer(tag, current)) continue
                if (best == null || isNewer(tag, best.version)) {
                    best = UpdateInfo(tag.removePrefix("v"), url, o["body"]?.jsonPrimitive?.contentOrNull.orEmpty())
                }
            }
            return best
        }
    }
}

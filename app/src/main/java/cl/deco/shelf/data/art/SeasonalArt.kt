package cl.deco.shelf.data.art

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import cl.deco.shelf.settings.ShelfPrefs
import cl.deco.shelf.util.Seasonal
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Fondos de temporada: un respaldo liviano en el APK (`assets/seasonal/<temporada>/001.webp`) y el resto
 * descargado bajo demanda desde el repositorio solo durante la ventana de fechas (ver `seasonal/halloween/CREDITS.md`).
 * Al terminar la temporada se borran de disco. Bloqueante: llamar fuera del main thread.
 */
class SeasonalArt(context: Context) {

    private val app = context.applicationContext
    private val prefs by lazy { ShelfPrefs(app) }
    private val tickPrefs by lazy { app.getSharedPreferences("seasonal_art", Context.MODE_PRIVATE) }
    private val dir get() = File(app.filesDir, "seasonal")

    /** Próximo fondo de la temporada vigente, o null fuera de temporada (y entonces libera los archivos). */
    fun next(): Artwork? {
        val season = Seasonal.activeForMode(LocalDate.now(), prefs.seasonalMode)
        if (season == null) {
            if (dir.exists()) dir.deleteRecursively()
            return null
        }
        val list = catalogFor(season) ?: return null
        if (dir.exists()) {
            dir.listFiles()?.forEach { if (!it.name.startsWith("$season-")) it.delete() }
        }
        ensureFallback(season, list[0])
        if (list.any { !it.bundled && fileFor(season, it).length() == 0L }) {
            startDownload(season, list)
        }
        val lastKey = "${KEY_LAST}_$season"
        val start = (tickPrefs.getInt(lastKey, -1) + 1).mod(list.size)
        var pickedIdx = -1
        var pickedFile: File? = null
        for (offset in list.indices) {
            val idx = (start + offset) % list.size
            val f = fileFor(season, list[idx])
            if (f.length() > 0L) {
                pickedIdx = idx
                pickedFile = f
                break
            }
        }
        if (pickedIdx < 0 || pickedFile == null) return null
        tickPrefs.edit().putInt(lastKey, pickedIdx).apply()
        val w = list[pickedIdx]
        return Artwork(id = "season-$season-${w.file}", title = w.title, artist = w.author, year = w.year, museum = w.license, file = pickedFile)
    }

    /** Progreso de descarga del pack [season]: (obras listas en disco, total). */
    fun status(season: String): Pair<Int, Int> {
        val list = catalogFor(season) ?: return 0 to 0
        val ready = list.count { it.bundled || fileFor(season, it).length() > 0L }
        return ready to list.size
    }

    /** Inicia la descarga en segundo plano de las obras faltantes del pack [season]. */
    fun prefetch(season: String) {
        val list = catalogFor(season) ?: return
        ensureFallback(season, list[0])
        if (list.any { !it.bundled && fileFor(season, it).length() == 0L }) startDownload(season, list)
    }

    private fun fileFor(season: String, w: Wallpaper) = File(dir, "$season-${w.file}")

    private fun ensureFallback(season: String, w: Wallpaper) {
        val f = fileFor(season, w)
        if (f.length() > 0L) return
        try {
            dir.mkdirs()
            val part = File(dir, f.name + ".part")
            app.assets.open("seasonal/$season/${w.file}").use { i -> part.outputStream().use { i.copyTo(it) } }
            part.renameTo(f)
        } catch (e: Exception) {
            Log.w(TAG, "no se pudo copiar ${w.file}: $e")
        }
    }

    private fun startDownload(season: String, list: List<Wallpaper>) {
        if (!networkAvailable()) return
        if (!downloading.compareAndSet(false, true)) return
        Thread({
            try {
                dir.mkdirs()
                for (w in list) {
                    if (w.bundled) continue
                    val dest = fileFor(season, w)
                    if (dest.length() > 0L) continue
                    if (!networkAvailable()) break
                    downloadOne(season, w.file, dest)
                }
            } finally {
                downloading.set(false)
            }
        }, "lienzo-seasonal-dl").apply { isDaemon = true; priority = Thread.MIN_PRIORITY }.start()
    }

    private fun downloadOne(season: String, file: String, dest: File) {
        var conn: HttpURLConnection? = null
        val part = File(dir, dest.name + ".part")
        var ok = false
        try {
            conn = (URL(remoteUrl(season, file)).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6_000
                readTimeout = 10_000
                setRequestProperty("User-Agent", "Lienzo")
            }
            if (conn.responseCode !in 200..299) return
            conn.inputStream.use { ins ->
                part.outputStream().use { out ->
                    val buf = ByteArray(16 * 1024)
                    var total = 0
                    while (true) {
                        val n = ins.read(buf)
                        if (n < 0) break
                        total += n
                        if (total > MAX_BYTES) return
                        out.write(buf, 0, n)
                    }
                }
            }
            ok = part.length() > 0L && part.renameTo(dest)
        } catch (e: Exception) {
            Log.w(TAG, "descarga $file: $e")
        } finally {
            conn?.disconnect()
            if (!ok) part.delete()
        }
    }

    private fun networkAvailable(): Boolean {
        val cm = app.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val net = cm.activeNetwork ?: return false
        return cm.getNetworkCapabilities(net)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
    }

    private class Wallpaper(val file: String, val title: String, val author: String, val license: String, val bundled: Boolean = false, val year: String? = null)

    companion object {
        private const val TAG = "SeasonalArt"
        private const val KEY_LAST = "last"
        private const val MAX_BYTES = 1024 * 1024
        private val downloading = AtomicBoolean(false)

        internal fun remoteUrl(season: String, file: String): String =
            "https://raw.githubusercontent.com/Parzval-Net/Lienzo_Launcher/main/seasonal/$season/$file"

        private fun catalogFor(season: String): List<Wallpaper>? = when (season) {
            Seasonal.HALLOWEEN_ID -> HALLOWEEN
            Seasonal.CHRISTMAS_ID -> CHRISTMAS
            Seasonal.NEWYEAR_ID -> NEWYEAR
            else -> null
        }

        private val HALLOWEEN = listOf(
            Wallpaper("001.webp", "Casa embrujada", "Ilustración de CleanYourTV", "CC0 1.0", bundled = true),
            Wallpaper("002.jpg", "Calabaza en la escalera", "Alabama Extension", "CC0 1.0"),
            Wallpaper("003.jpg", "Luna llena tras un bosque de secuoyas, California", "US Forest Service", "Dominio público"),
            Wallpaper("004.jpg", "Capilla del cementerio en la niebla, Chorzów", "Adrian Tync", "CC BY-SA 4.0"),
            Wallpaper("005.jpg", "Calabaza a la luz de una vela", "Douglaspperkins", "CC BY 4.0"),
            Wallpaper("006.jpg", "La luna saliendo tras los árboles", "Halleyuncometafotografo", "CC BY-SA 4.0"),
            Wallpaper("007.jpg", "Cementerio antiguo en la niebla", "Andrey Romanenko", "CC BY-SA 4.0"),
            Wallpaper("008.jpg", "Luna llena sobre el fiordo Gullmarn, Suecia", "W.carter", "CC BY-SA 4.0"),
        )

        private val CHRISTMAS = listOf(
            Wallpaper("001.webp", "Feliz Navidad (Glade Jul)", "Viggo Johansen", "Colección Hirschsprung · Dominio público", bundled = true, year = "1891"),
            Wallpaper("002.jpg", "El censo de Belén", "Pieter Bruegel el Viejo", "Museos Reales de Bellas Artes de Bélgica · Dominio público", year = "1566"),
            Wallpaper("003.jpg", "La adoración de los pastores", "Gerard van Honthorst", "Wallraf-Richartz-Museum · Dominio público", year = "1622"),
            Wallpaper("004.jpg", "Nochebuena (Julaftonen)", "Carl Larsson", "Nationalmuseum, Estocolmo · Dominio público", year = "1904"),
            Wallpaper("005.jpg", "El recién nacido (Le Nouveau-Né)", "Georges de La Tour", "Musée des Beaux-Arts de Rennes · Dominio público", year = "c. 1648"),
            Wallpaper("006.jpg", "El corto día de invierno llega a su fin", "Joseph Farquharson", "Lady Lever Art Gallery · Dominio público", year = "1903"),
            Wallpaper("007.jpg", "Paisaje invernal con patinadores", "Hendrick Avercamp", "Dominio público", year = "c. 1610"),
            Wallpaper("008.jpg", "La urraca (La Pie)", "Claude Monet", "Musée d'Orsay · Dominio público", year = "1868-1869"),
        )

        private val NEWYEAR = listOf(
            Wallpaper("001.webp", "Muelle de Liverpool a la luz de la luna", "John Atkinson Grimshaw", "Dominio público", bundled = true, year = "1887"),
            Wallpaper("002.jpg", "¡Hip, hip, hurra! Fiesta de artistas en Skagen", "Peder Severin Krøyer", "Museo de Arte de Gotemburgo · Dominio público", year = "1888"),
            Wallpaper("003.jpg", "Noche de luna en el Dniéper", "Arkhip Kuindzhi", "Museo Estatal Ruso · Dominio público", year = "1880"),
            Wallpaper("004.jpg", "Velada en los Campos Elíseos", "Jean Béraud", "Dominio público", year = "c. 1890"),
            Wallpaper("005.jpg", "Constantinopla a la luz de la luna", "Ivan Aivazovsky", "Dominio público", year = "1846"),
            Wallpaper("006.jpg", "San Giorgio Maggiore al crepúsculo", "Claude Monet", "National Museum Cardiff · Dominio público", year = "1908"),
        )
    }
}

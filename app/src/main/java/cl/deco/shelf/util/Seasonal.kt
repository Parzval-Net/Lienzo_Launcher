package cl.deco.shelf.util

import java.time.LocalDate

/**
 * Skin de temporada (Halloween y Navidad). Solo cambia paleta, íconos y textos dentro de su ventana de fechas;
 * fuera de ella no queda nada aplicado y Lienzo vuelve solo a su aspecto normal.
 */
object Seasonal {
    /** Naranjo calabaza, violeta y fondo casi negro (misma base que el tema Halloween de CleanYourTV). */
    val HALLOWEEN = Palette(0xFFFF7A1A.toInt(), 0xFFB48CFF.toInt(), 0xFF07050B.toInt())

    /** Dorado de marco de museo, verde pino suave y fondo bosque nocturno para Navidad. */
    val CHRISTMAS = Palette(0xFFE5B54A.toInt(), 0xFF86DBA8.toInt(), 0xFF07120E.toInt())

    /** Halloween: del 24 de octubre al 1 de noviembre inclusive. */
    fun halloween(d: LocalDate): Boolean =
        (d.monthValue == 10 && d.dayOfMonth >= 24) || (d.monthValue == 11 && d.dayOfMonth == 1)

    /** Navidad: del 1 de diciembre al 6 de enero inclusive. */
    fun christmas(d: LocalDate): Boolean =
        d.monthValue == 12 || (d.monthValue == 1 && d.dayOfMonth <= 6)

    const val HALLOWEEN_ID = "halloween"
    const val CHRISTMAS_ID = "christmas"

    /** Temporada vigente para [d] ("halloween" o "christmas"), o null fuera de fechas o con el ajuste apagado. */
    fun active(d: LocalDate, enabled: Boolean): String? = when {
        !enabled -> null
        halloween(d) -> HALLOWEEN_ID
        christmas(d) -> CHRISTMAS_ID
        else -> null
    }

    /** Paleta vigente para [d], o null fuera de temporada o con el ajuste apagado. */
    fun paletteFor(d: LocalDate, enabled: Boolean): Palette? = when {
        !enabled -> null
        halloween(d) -> HALLOWEEN
        christmas(d) -> CHRISTMAS
        else -> null
    }

    /** Texto de la línea de feriado cuando no hay feriado ese día. */
    fun label(d: LocalDate, english: Boolean = false): String? = when {
        halloween(d) -> when {
            d.monthValue == 10 && d.dayOfMonth == 31 -> if (english) "🎃 Happy Halloween" else "🎃 Feliz Halloween"
            else -> if (english) "🎃 Halloween Season" else "🎃 Temporada de Halloween"
        }
        christmas(d) -> when {
            d.monthValue == 12 && d.dayOfMonth == 24 -> if (english) "❄ Christmas Eve" else "❄ Nochebuena"
            d.monthValue == 12 && d.dayOfMonth == 25 -> if (english) "❄ Merry Christmas" else "❄ Feliz Navidad"
            d.monthValue == 1 && d.dayOfMonth == 1 -> if (english) "❄ Happy New Year" else "❄ Feliz Año Nuevo"
            else -> if (english) "❄ Christmas Season" else "❄ Temporada de Navidad"
        }
        else -> null
    }

    /** Saludo especial de temporada en fechas clave. */
    fun greeting(d: LocalDate, hour: Int, english: Boolean = false): String? = when {
        d.monthValue == 10 && d.dayOfMonth == 31 && (hour >= 19 || hour < 6) ->
            if (english) "Halloween Night" else "Noche de Halloween"
        d.monthValue == 12 && d.dayOfMonth == 24 && (hour >= 19 || hour < 6) ->
            if (english) "Christmas Eve" else "Nochebuena"
        d.monthValue == 12 && d.dayOfMonth == 25 ->
            if (english) "Merry Christmas" else "Feliz Navidad"
        d.monthValue == 12 && d.dayOfMonth == 31 && hour >= 19 ->
            if (english) "New Year's Eve" else "Nochevieja"
        d.monthValue == 1 && d.dayOfMonth == 1 && hour < 6 ->
            if (english) "Happy New Year" else "Feliz Año Nuevo"
        else -> null
    }
}

package cl.deco.shelf.util

import java.time.LocalDate

/**
 * Temas temporales (Halloween, Navidad y Año Nuevo). En modo automático se activan solo dentro de su ventana
 * de fechas y fuera de ella Lienzo vuelve solo a su aspecto normal. El usuario también puede elegir un tema
 * manualmente o desactivarlo desde Ajustes.
 */
object Seasonal {
    /** Naranjo calabaza, violeta y fondo casi negro (misma base que el tema Halloween de CleanYourTV). */
    val HALLOWEEN = Palette(0xFFFF7A1A.toInt(), 0xFFB48CFF.toInt(), 0xFF07050B.toInt())

    /** Dorado de marco de museo, verde pino suave y fondo bosque nocturno para Navidad. */
    val CHRISTMAS = Palette(0xFFE5B54A.toInt(), 0xFF86DBA8.toInt(), 0xFF07120E.toInt())

    /** Oro champaña, azul estrella y cielo de medianoche para Año Nuevo. */
    val NEWYEAR = Palette(0xFFF2C94C.toInt(), 0xFFA8C7FA.toInt(), 0xFF070B18.toInt())

    const val MODE_AUTO = "auto"
    const val MODE_OFF = "off"
    const val HALLOWEEN_ID = "halloween"
    const val CHRISTMAS_ID = "christmas"
    const val NEWYEAR_ID = "newyear"

    /** Halloween: del 24 de octubre al 1 de noviembre inclusive. */
    fun halloween(d: LocalDate): Boolean =
        (d.monthValue == 10 && d.dayOfMonth >= 24) || (d.monthValue == 11 && d.dayOfMonth == 1)

    /** Navidad: del 1 al 28 de diciembre inclusive (cede el paso a Año Nuevo el 29 dic). */
    fun christmas(d: LocalDate): Boolean =
        d.monthValue == 12 && d.dayOfMonth <= 28

    /** Año Nuevo: del 29 de diciembre al 3 de enero inclusive (3 días antes de Nochevieja hasta el 3 ene). */
    fun newYear(d: LocalDate): Boolean =
        (d.monthValue == 12 && d.dayOfMonth >= 29) || (d.monthValue == 1 && d.dayOfMonth <= 3)

    /** Temporada vigente según fecha y ajuste booleano (modo automático). */
    fun active(d: LocalDate, enabled: Boolean): String? = activeForMode(d, if (enabled) MODE_AUTO else MODE_OFF)

    /** Temporada vigente según [mode]: "auto", "christmas", "newyear", "halloween" o "off". */
    fun activeForMode(d: LocalDate, mode: String): String? = when (mode) {
        MODE_OFF -> null
        HALLOWEEN_ID, CHRISTMAS_ID, NEWYEAR_ID -> mode
        else -> when {
            halloween(d) -> HALLOWEEN_ID
            christmas(d) -> CHRISTMAS_ID
            newYear(d) -> NEWYEAR_ID
            else -> null
        }
    }

    /** Paleta asociada a un identificador de temporada. */
    fun paletteForSeason(id: String?): Palette? = when (id) {
        HALLOWEEN_ID -> HALLOWEEN
        CHRISTMAS_ID -> CHRISTMAS
        NEWYEAR_ID -> NEWYEAR
        else -> null
    }

    /** Paleta vigente para [d] en modo automático. */
    fun paletteFor(d: LocalDate, enabled: Boolean): Palette? = paletteForSeason(active(d, enabled))

    /** Paleta vigente para [d] y [mode]. */
    fun paletteForMode(d: LocalDate, mode: String): Palette? = paletteForSeason(activeForMode(d, mode))

    /** Texto de la línea de feriado cuando no hay feriado ese día (modo automático). */
    fun label(d: LocalDate, english: Boolean = false): String? = labelForSeason(active(d, true), d, english)

    /** Texto de la línea de feriado para la temporada activa [id] (incluso en vista previa manual). */
    fun labelForSeason(id: String?, d: LocalDate, english: Boolean = false): String? = when (id) {
        HALLOWEEN_ID -> when {
            d.monthValue == 10 && d.dayOfMonth == 31 -> if (english) "🎃 Happy Halloween" else "🎃 Feliz Halloween"
            else -> if (english) "🎃 Halloween Season" else "🎃 Temporada de Halloween"
        }
        CHRISTMAS_ID -> when {
            d.monthValue == 12 && d.dayOfMonth == 24 -> if (english) "❄ Christmas Eve" else "❄ Nochebuena"
            d.monthValue == 12 && d.dayOfMonth == 25 -> if (english) "❄ Merry Christmas" else "❄ Feliz Navidad"
            else -> if (english) "❄ Christmas Season" else "❄ Temporada de Navidad"
        }
        NEWYEAR_ID -> when {
            d.monthValue == 12 && d.dayOfMonth == 31 -> if (english) "✦ New Year's Eve" else "✦ Nochevieja"
            d.monthValue == 1 && d.dayOfMonth == 1 -> if (english) "✦ Happy New Year" else "✦ Feliz Año Nuevo"
            else -> if (english) "✦ New Year Season" else "✦ Temporada de Año Nuevo"
        }
        else -> null
    }

    /** Saludo especial de temporada en fechas clave. */
    fun greeting(d: LocalDate, hour: Int, english: Boolean = false): String? = greetingForSeason(active(d, true), d, hour, english)

    fun greetingForSeason(id: String?, d: LocalDate, hour: Int, english: Boolean = false): String? = when {
        id == HALLOWEEN_ID && d.monthValue == 10 && d.dayOfMonth == 31 && (hour >= 19 || hour < 6) ->
            if (english) "Halloween Night" else "Noche de Halloween"
        id == CHRISTMAS_ID && d.monthValue == 12 && d.dayOfMonth == 24 && (hour >= 19 || hour < 6) ->
            if (english) "Christmas Eve" else "Nochebuena"
        id == CHRISTMAS_ID && d.monthValue == 12 && d.dayOfMonth == 25 ->
            if (english) "Merry Christmas" else "Feliz Navidad"
        id == NEWYEAR_ID && d.monthValue == 12 && d.dayOfMonth == 31 && hour >= 19 ->
            if (english) "New Year's Eve" else "Nochevieja"
        id == NEWYEAR_ID && d.monthValue == 1 && d.dayOfMonth == 1 && hour < 6 ->
            if (english) "Happy New Year" else "Feliz Año Nuevo"
        else -> null
    }
}

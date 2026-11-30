package cl.deco.shelf.util

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SeasonalTest {
    @Test fun ventana() {
        assertFalse(Seasonal.halloween(LocalDate.of(2026, 10, 23)))
        assertTrue(Seasonal.halloween(LocalDate.of(2026, 10, 24)))
        assertTrue(Seasonal.halloween(LocalDate.of(2026, 10, 31)))
        assertTrue(Seasonal.halloween(LocalDate.of(2026, 11, 1)))
        assertFalse(Seasonal.halloween(LocalDate.of(2026, 11, 2)))
        assertFalse(Seasonal.halloween(LocalDate.of(2026, 3, 31)))
    }

    @Test fun ventanaNavidadYAnoNuevo() {
        assertFalse(Seasonal.christmas(LocalDate.of(2026, 11, 30)))
        assertTrue(Seasonal.christmas(LocalDate.of(2026, 12, 1)))
        assertTrue(Seasonal.christmas(LocalDate.of(2026, 12, 24)))
        assertTrue(Seasonal.christmas(LocalDate.of(2026, 12, 25)))
        assertTrue(Seasonal.christmas(LocalDate.of(2026, 12, 28)))
        assertFalse(Seasonal.christmas(LocalDate.of(2026, 12, 29)))

        assertFalse(Seasonal.newYear(LocalDate.of(2026, 12, 28)))
        assertTrue(Seasonal.newYear(LocalDate.of(2026, 12, 29)))
        assertTrue(Seasonal.newYear(LocalDate.of(2026, 12, 31)))
        assertTrue(Seasonal.newYear(LocalDate.of(2027, 1, 1)))
        assertTrue(Seasonal.newYear(LocalDate.of(2027, 1, 3)))
        assertFalse(Seasonal.newYear(LocalDate.of(2027, 1, 4)))
    }

    @Test fun ajusteYModosManuales() {
        assertNull(Seasonal.paletteFor(LocalDate.of(2026, 10, 31), false))
        assertEquals(Seasonal.HALLOWEEN, Seasonal.paletteFor(LocalDate.of(2026, 10, 31), true))
        assertNull(Seasonal.paletteFor(LocalDate.of(2026, 11, 2), true))
        assertNull(Seasonal.paletteFor(LocalDate.of(2026, 12, 25), false))
        assertEquals(Seasonal.CHRISTMAS, Seasonal.paletteFor(LocalDate.of(2026, 12, 25), true))
        assertEquals(Seasonal.NEWYEAR, Seasonal.paletteFor(LocalDate.of(2026, 12, 31), true))
        assertEquals(Seasonal.CHRISTMAS_ID, Seasonal.active(LocalDate.of(2026, 12, 1), true))
        assertEquals(Seasonal.NEWYEAR_ID, Seasonal.active(LocalDate.of(2026, 12, 29), true))
        assertNull(Seasonal.active(LocalDate.of(2026, 12, 1), false))

        // Activación manual bajo demanda fuera de fecha y apagado explícito
        val offSeason = LocalDate.of(2026, 6, 15)
        assertNull(Seasonal.activeForMode(offSeason, Seasonal.MODE_AUTO))
        assertEquals(Seasonal.CHRISTMAS_ID, Seasonal.activeForMode(offSeason, Seasonal.CHRISTMAS_ID))
        assertEquals(Seasonal.CHRISTMAS, Seasonal.paletteForMode(offSeason, Seasonal.CHRISTMAS_ID))
        assertEquals(Seasonal.NEWYEAR_ID, Seasonal.activeForMode(offSeason, Seasonal.NEWYEAR_ID))
        assertEquals(Seasonal.NEWYEAR, Seasonal.paletteForMode(offSeason, Seasonal.NEWYEAR_ID))
        assertNull(Seasonal.activeForMode(LocalDate.of(2026, 12, 25), Seasonal.MODE_OFF))
    }

    @Test fun fondosEnElApkYRemotos() {
        val assetFallback = java.io.File("src/main/assets/seasonal/halloween/001.webp")
        assertTrue(assetFallback.length() in 1..46_080)
        val repoSeasonal = java.io.File("../seasonal/halloween")
        assertEquals(8, (1..8).count { java.io.File(repoSeasonal, "%03d.jpg".format(it)).length() > 0 })
        assertTrue(java.io.File(repoSeasonal, "CREDITS.md").exists())
        assertEquals(
            "https://raw.githubusercontent.com/Parzval-Net/Lienzo_Launcher/main/seasonal/halloween/002.jpg",
            cl.deco.shelf.data.art.SeasonalArt.remoteUrl("halloween", "002.jpg"),
        )

        val xmasFallback = java.io.File("src/main/assets/seasonal/christmas/001.webp")
        assertTrue(xmasFallback.length() in 1..46_080)
        val repoXmas = java.io.File("../seasonal/christmas")
        assertEquals(8, (1..8).count { java.io.File(repoXmas, "%03d.jpg".format(it)).length() > 0 })
        assertTrue(java.io.File(repoXmas, "CREDITS.md").exists())
        assertEquals(
            "https://raw.githubusercontent.com/Parzval-Net/Lienzo_Launcher/main/seasonal/christmas/002.jpg",
            cl.deco.shelf.data.art.SeasonalArt.remoteUrl("christmas", "002.jpg"),
        )

        val nyFallback = java.io.File("src/main/assets/seasonal/newyear/001.webp")
        assertTrue(nyFallback.length() in 1..46_080)
        val repoNy = java.io.File("../seasonal/newyear")
        assertEquals(6, (1..6).count { java.io.File(repoNy, "%03d.jpg".format(it)).length() > 0 })
        assertTrue(java.io.File(repoNy, "CREDITS.md").exists())
        assertEquals(
            "https://raw.githubusercontent.com/Parzval-Net/Lienzo_Launcher/main/seasonal/newyear/002.jpg",
            cl.deco.shelf.data.art.SeasonalArt.remoteUrl("newyear", "002.jpg"),
        )
    }

    @Test fun saludoYEtiquetas() {
        assertEquals("Noche de Halloween", Seasonal.greeting(LocalDate.of(2026, 10, 31), 21))
        assertNull(Seasonal.greeting(LocalDate.of(2026, 10, 31), 12))
        assertNull(Seasonal.greeting(LocalDate.of(2026, 10, 30), 21))

        assertEquals("Nochebuena", Seasonal.greeting(LocalDate.of(2026, 12, 24), 21))
        assertEquals("Christmas Eve", Seasonal.greeting(LocalDate.of(2026, 12, 24), 21, english = true))
        assertEquals("Feliz Navidad", Seasonal.greeting(LocalDate.of(2026, 12, 25), 11))
        assertEquals("Nochevieja", Seasonal.greeting(LocalDate.of(2026, 12, 31), 22))
        assertEquals("New Year's Eve", Seasonal.greeting(LocalDate.of(2026, 12, 31), 22, english = true))
        assertEquals("Feliz Año Nuevo", Seasonal.greeting(LocalDate.of(2027, 1, 1), 1))
        assertEquals("❄ Feliz Navidad", Seasonal.label(LocalDate.of(2026, 12, 25)))
        assertEquals("❄ Merry Christmas", Seasonal.label(LocalDate.of(2026, 12, 25), english = true))
        assertEquals("❄ Temporada de Navidad", Seasonal.label(LocalDate.of(2026, 12, 10)))
        assertEquals("✦ Nochevieja", Seasonal.label(LocalDate.of(2026, 12, 31)))
        assertEquals("✦ Feliz Año Nuevo", Seasonal.label(LocalDate.of(2027, 1, 1)))
        assertEquals("✦ Temporada de Año Nuevo", Seasonal.label(LocalDate.of(2026, 12, 29)))
        assertEquals("✦ New Year Season", Seasonal.labelForSeason(Seasonal.NEWYEAR_ID, LocalDate.of(2026, 6, 15), english = true))
    }
}

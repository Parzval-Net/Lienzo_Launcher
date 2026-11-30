package cl.deco.shelf.ui

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import cl.deco.shelf.data.weather.Weather
import cl.deco.shelf.data.weather.WeatherStatus
import cl.deco.shelf.data.weather.WeatherView

/**
 * Barra superior con saludo dinámico, reloj grande, fecha completa en español,
 * indicadores de estado, píldoras estilo tvOS (Entradas HDMI, Wi-Fi, Ajustes) y bloque de clima.
 */
class TopBar(
    private val ctx: Context,
    onClock: () -> Unit,
    onWeather: () -> Unit,
    onInputs: () -> Unit = {},
    onWifi: () -> Unit = {},
    onSettings: () -> Unit = {},
) : FrameLayout(ctx) {

    private val greeting = tv(ctx, 15f, Ui.TEXT, "sans-serif-medium").apply {
        alpha = 0.85f
        setShadowLayer(8f, 0f, 2f, 0x80000000.toInt())
    }

    private val clock = tv(ctx, 44f, Ui.TEXT, "sans-serif-light").apply {
        setShadowLayer(8f, 0f, 2f, 0x80000000.toInt())
    }
    private val date = tv(ctx, 16f, Ui.TEXT, "sans-serif-medium")
    private val holiday = tv(ctx, 13f, Ui.ACCENT, "sans-serif-medium").apply { visibility = GONE }
    private val icon = ImageView(ctx)
    private val right = LinearLayout(ctx)

    private fun chip(ctx: Context, res: Int) = tv(ctx, 15f, Ui.TEXT, "sans-serif-medium").apply {
        visibility = GONE
        compoundDrawablePadding = context.dp(4)
        setShadowLayer(8f, 0f, 2f, 0x80000000.toInt())
        val d = ctx.getDrawable(res)!!.mutate().also { it.setBounds(0, 0, context.dp(16), context.dp(16)) }
        setCompoundDrawablesRelative(d, null, null, null)
    }

    private val timerChip = chip(ctx, cl.deco.shelf.R.drawable.ic_timer)
    private val alarmChip = chip(ctx, cl.deco.shelf.R.drawable.ic_alarm)
    private val moonChip = chip(ctx, cl.deco.shelf.R.drawable.ic_moon)
    private val sleepChip = chip(ctx, cl.deco.shelf.R.drawable.ic_sleep)
    private val vpnChip = tv(ctx, 11f, Ui.TEXT, "sans-serif-medium").apply {
        text = "VPN"
        visibility = GONE
        setPadding(ctx.dp(7), ctx.dp(3), ctx.dp(7), ctx.dp(3))
        background = GradientDrawable().apply {
            setColor(Glass.PILL_IDLE)
            cornerRadius = ctx.dpf(10f)
            setStroke(ctx.dp(1), Glass.STROKE)
        }
    }

    /** Fondos con foco de píldoras y avisos: se retiñen con el acento vigente en [setAccent]. */
    private val accentBgs = ArrayList<GradientDrawable>()

    private fun accentFocus(): GradientDrawable = GradientDrawable().apply {
        setColor(Theme.withAlpha(Theme.accent, 0xD8))
        cornerRadius = context.dpf(18f)
        setStroke(context.dp(2), 0xFFFFFFFF.toInt())
    }.also { accentBgs.add(it) }

    /** Fondo de las píldoras y avisos estilo tvOS. */
    private fun noticeBg(ctx: Context) = StateListDrawable().apply {
        addState(intArrayOf(android.R.attr.state_focused), accentFocus())
        addState(
            intArrayOf(),
            GradientDrawable().apply {
                setColor(0x80000000.toInt())
                cornerRadius = context.dpf(18f)
            },
        )
    }

    private val lowChip = chip(ctx, cl.deco.shelf.R.drawable.ic_q_storage).apply {
        text = t("Poco espacio", "Low storage")
        isFocusable = true; isClickable = true
        setPadding(context.dp(12), context.dp(6), context.dp(12), context.dp(6))
        background = noticeBg(ctx)
    }

    private val healthChip = chip(ctx, cl.deco.shelf.R.drawable.ic_restart).apply {
        text = t("Reiniciar recomendado", "Restart recommended")
        isFocusable = true; isClickable = true
        setPadding(context.dp(12), context.dp(6), context.dp(12), context.dp(6))
        background = noticeBg(ctx)
    }

    fun healthFocused() = healthChip.visibility == VISIBLE && healthChip.hasFocus()
    fun setRestartHint(on: Boolean, onClick: () -> Unit) {
        healthChip.visibility = if (on) VISIBLE else GONE
        healthChip.setOnClickListener { onClick() }
        renderUpdate()
    }
    fun setLowSpace(on: Boolean, onClick: () -> Unit) {
        lowChip.visibility = if (on) VISIBLE else GONE
        lowChip.setOnClickListener { onClick() }
    }

    private val updateChip = chip(ctx, cl.deco.shelf.R.drawable.ic_update).apply {
        isFocusable = true; isClickable = true
        setPadding(context.dp(12), context.dp(6), context.dp(12), context.dp(6))
        background = noticeBg(ctx)
    }
    private var updateText: String? = null
    private fun renderUpdate() {
        updateChip.visibility = if (updateText != null && healthChip.visibility != VISIBLE) VISIBLE else GONE
    }
    fun setUpdateHint(text: String?, onClick: () -> Unit) {
        updateText = text
        if (text != null) updateChip.text = text
        updateChip.setOnClickListener { onClick() }
        renderUpdate()
    }

    private val status = LinearLayout(ctx).apply {
        gravity = Gravity.CENTER_VERTICAL
        addView(timerChip, LinearLayout.LayoutParams(-2, -2).apply { rightMargin = context.dp(10) })
        addView(alarmChip, LinearLayout.LayoutParams(-2, -2).apply { rightMargin = context.dp(10) })
        addView(sleepChip, LinearLayout.LayoutParams(-2, -2).apply { rightMargin = context.dp(10) })
        addView(moonChip)
    }
    private val rain = tv(ctx, 16f, Ui.TEXT).apply { alpha = 0.7f; visibility = GONE; setShadowLayer(8f, 0f, 2f, 0x80000000.toInt()); compoundDrawablePadding = context.dp(3) }
    private val temp = tv(ctx, 30f, Ui.TEXT, "sans-serif-light").apply { text = "--"; setShadowLayer(8f, 0f, 2f, 0x80000000.toInt()) }
    private val offlineText = tv(ctx, 16f, Ui.TEXT, "sans-serif-medium").apply { visibility = GONE; setShadowLayer(8f, 0f, 2f, 0x80000000.toInt()) }
    private var lastWeather: Weather? = null
    private var online = true

    private var wifiLabel: TextView? = null
    private var inputsLabel: TextView? = null
    private var settingsLabel: TextView? = null
    private var inputsPill: View? = null
    private var wifiPill: View? = null
    private var settingsPill: View? = null
    private var lastGreetingHour = -1
    private var lastGreetingOverride: String? = null
    /** Skin de temporada vigente ("halloween" o "christmas"), o null fuera de temporada. */
    private var season: String? = null
    private val artChip = tv(ctx, 13f, Ui.TEXT2, "sans-serif-medium").apply {
        visibility = GONE
        setPadding(context.dp(10), context.dp(4), context.dp(10), context.dp(4))
        background = GradientDrawable().apply { setColor(0x59000000); cornerRadius = context.dpf(14f) }
    }

    private fun focusBg(ctx: Context) = StateListDrawable().apply {
        addState(
            intArrayOf(android.R.attr.state_focused),
            GradientDrawable().apply { setColor(0x40FFFFFF); cornerRadius = context.dpf(16f) },
        )
        addState(intArrayOf(), ColorDrawable(0))
    }

    /** Crea una píldora traslúcida con icono y texto para la barra superior estilo Apple TV / tvOS. */
    private fun pill(iconRes: Int, text: String, onClick: () -> Unit) = LinearLayout(ctx).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        isFocusable = true
        isClickable = true
        setPadding(context.dp(12), context.dp(6), context.dp(14), context.dp(6))
        contentDescription = text
        // Estilo tvOS: vidrio ahumado neutro con borde claro; con foco, blanco con texto e ícono oscuros + microescala
        val on = GradientDrawable().apply { setColor(Glass.FOCUS); cornerRadius = context.dpf(20f) }
        background = StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_focused), on)
            addState(intArrayOf(android.R.attr.state_activated), on) // Entradas con su desplegable abierto
            addState(intArrayOf(), GradientDrawable().apply {
                setColor(Glass.PILL_IDLE)
                cornerRadius = context.dpf(20f)
                setStroke(context.dp(1), Glass.STROKE)
            })
        }
        val fg = android.content.res.ColorStateList(arrayOf(intArrayOf(android.R.attr.state_focused), intArrayOf(android.R.attr.state_activated), intArrayOf()),
            intArrayOf(Glass.FOCUS_TEXT, Glass.FOCUS_TEXT, Ui.TEXT))
        val img = ImageView(ctx).apply {
            setImageResource(iconRes)
            imageTintList = fg
            isDuplicateParentStateEnabled = true
            tag = iconRes
        }
        addView(img, LinearLayout.LayoutParams(context.dp(18), context.dp(18)))
        setOnFocusChangeListener { v, has ->
            v.animate().cancel()
            val s = if (has) 1.04f else 1f
            v.animate().scaleX(s).scaleY(s).setDuration(140).setInterpolator(Ui.DECEL).start()
            if (has && season != null) nudge(img)
            else {
                img.animate().cancel()
                img.scaleX = 1f; img.scaleY = 1f; img.rotation = 0f; img.translationY = 0f
            }
        }
        val lbl = tv(ctx, 14f, Ui.TEXT, "sans-serif-medium").apply {
            this.text = text
            tag = "pill_label"
            setTextColor(fg)
            isDuplicateParentStateEnabled = true
        }
        addView(lbl, LinearLayout.LayoutParams(-2, -2).apply { leftMargin = context.dp(6) })
        setOnClickListener { onClick() }
    }

    init {
        clipChildren = false
        clipToPadding = false
        val dateCol = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(context.dp(14), 0, 0, 0)
            addView(greeting, LinearLayout.LayoutParams(-2, -2))
            addView(date, LinearLayout.LayoutParams(-2, -2).apply { topMargin = context.dp(2) })
            addView(holiday, LinearLayout.LayoutParams(-2, -2).apply { topMargin = context.dp(1) })
        }

        val left = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(context.dp(16), context.dp(8), context.dp(18), context.dp(8))
            background = focusBg(ctx)
            isFocusable = true
            isClickable = true
            setOnClickListener { onClock() }
            addView(clock)
            addView(dateCol)
            addView(status, LinearLayout.LayoutParams(-2, -2).apply { leftMargin = context.dp(16) })
        }

        right.apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(context.dp(14), context.dp(6), context.dp(14), context.dp(6))
            background = focusBg(ctx)
            isFocusable = true
            isClickable = true
            setOnClickListener { onWeather() }
            addView(icon, LinearLayout.LayoutParams(context.dp(36), context.dp(36)))
            addView(temp, LinearLayout.LayoutParams(-2, -2).apply { leftMargin = context.dp(6) })
            addView(offlineText, LinearLayout.LayoutParams(-2, -2).apply { leftMargin = context.dp(6) })
            addView(rain, LinearLayout.LayoutParams(-2, -2).apply { leftMargin = context.dp(8) })
        }
        icon.visibility = GONE

        // Izquierda: saludo, reloj y fecha
        addView(left, LayoutParams(-2, -2, Gravity.START or Gravity.CENTER_VERTICAL))

        // Derecha: avisos (descarga de obras, espacio, salud, actualización), píldoras (Entradas, Wi-Fi, Ajustes) y clima.
        // Los avisos van en la misma fila, a la izquierda de las píldoras: centrados se montaban sobre "Entradas"
        val rightRow = LinearLayout(ctx).apply {
            clipChildren = false
            clipToPadding = false
            gravity = Gravity.CENTER_VERTICAL
            addView(artChip, LinearLayout.LayoutParams(-2, -2).apply { rightMargin = context.dp(10) })
            addView(lowChip, LinearLayout.LayoutParams(-2, -2).apply { rightMargin = context.dp(10) })
            addView(healthChip, LinearLayout.LayoutParams(-2, -2).apply { rightMargin = context.dp(10) })
            addView(updateChip, LinearLayout.LayoutParams(-2, -2).apply { rightMargin = context.dp(10) })
            val inPill = pill(cl.deco.shelf.R.drawable.ic_inputs, t("Entradas", "Inputs"), onInputs).also {
                inputsLabel = it.findViewWithTag("pill_label")
                inputsPill = it
            }
            addView(inPill)
            val wifiPill = pill(cl.deco.shelf.R.drawable.ic_q_wifi, "Wi-Fi", onWifi).also {
                wifiLabel = it.findViewWithTag("pill_label")
                this@TopBar.wifiPill = it
            }
            addView(wifiPill, LinearLayout.LayoutParams(-2, -2).apply { leftMargin = context.dp(8) })
            addView(vpnChip, LinearLayout.LayoutParams(-2, -2).apply { leftMargin = context.dp(6) })
            val setPill = pill(cl.deco.shelf.R.drawable.ic_q_settings, t("Ajustes", "Settings"), onSettings).also {
                settingsLabel = it.findViewWithTag("pill_label")
                settingsPill = it
            }
            addView(setPill, LinearLayout.LayoutParams(-2, -2).apply { leftMargin = context.dp(8); rightMargin = context.dp(10) })
            addView(this@TopBar.right)
        }
        addView(rightRow, LayoutParams(-2, -2, Gravity.END or Gravity.CENTER_VERTICAL))
    }

    /** Primera píldora visible (Entradas, o Wi-Fi en equipos sin entradas de video como un deco). */
    fun focusInputs(): Boolean = (inputsPill?.takeIf { it.visibility == VISIBLE } ?: wifiPill)?.requestFocus() ?: false

    /** Decos y equipos sin HDMI/AV/sintonizador: la píldora Entradas no tiene sentido y se oculta. */
    fun setInputsAvailable(on: Boolean) { inputsPill?.visibility = if (on) VISIBLE else GONE }

    /** Píldora Entradas: ancla del desplegable. */
    fun inputsAnchor(): View? = inputsPill

    /** Actualiza el saludo según la hora del día. */

    fun setGreeting(hour: Int, override: String? = null) {
        lastGreetingHour = hour
        lastGreetingOverride = override
        val text = override ?: when (hour) {
            in 6..11 -> t("Buenos días", "Good morning")
            in 12..19 -> t("Buenas tardes", "Good afternoon")
            else -> t("Buenas noches", "Good evening")
        }
        if (greeting.text != text) greeting.text = text
    }

    /** Refresca los textos propios de la barra al cambiar el idioma sin recrear la Activity. */
    fun refreshLocale() {
        lowChip.text = t("Poco espacio", "Low storage")
        healthChip.text = t("Reiniciar recomendado", "Restart recommended")
        inputsLabel?.text = t("Entradas", "Inputs")
        settingsLabel?.text = t("Ajustes", "Settings")
        if (lastGreetingHour >= 0 || lastGreetingOverride != null) setGreeting(lastGreetingHour, lastGreetingOverride)
    }

    fun setWeatherEnabled(on: Boolean) { right.visibility = if (on) VISIBLE else GONE }

    fun setAccent(accent: Int, light: Int) {
        for (b in accentBgs) b.setColor(Theme.withAlpha(accent, 0xD8))
        holiday.setTextColor(accent)
        rain.compoundDrawableTintList = android.content.res.ColorStateList.valueOf(light)
    }

    fun setStatus(timer: String?, alarm: String?, night: Boolean, sleep: String? = null) {
        timerChip.text = timer.orEmpty(); timerChip.visibility = if (timer == null) GONE else VISIBLE
        alarmChip.text = alarm.orEmpty(); alarmChip.visibility = if (alarm == null) GONE else VISIBLE
        sleepChip.text = sleep.orEmpty(); sleepChip.visibility = if (sleep == null) GONE else VISIBLE
        moonChip.visibility = if (night) VISIBLE else GONE
    }

    fun setVpn(on: Boolean) {
        vpnChip.visibility = if (on) VISIBLE else GONE
    }

    fun setWifiSsid(name: String?) {
        val label = if (!name.isNullOrBlank()) name else "Wi-Fi"
        if (wifiLabel?.text != label) wifiLabel?.text = label
    }

    fun setTime(text: String) { if (clock.text != text) clock.text = text }
    fun setDate(text: String) { date.text = text }

    fun setHoliday(name: String?) {
        holiday.text = name.orEmpty()
        holiday.visibility = if (name.isNullOrEmpty()) GONE else VISIBLE
    }

    fun setWeather(w: Weather?) { lastWeather = w; renderWeather() }

    fun setOnline(on: Boolean) { if (online != on) { online = on; renderWeather(); if (season != null) seasonIcons() } }

    /** Entra o sale de la skin de temporada: cambia los íconos de las píldoras según la temporada o restaura los originales. */
    fun setSeason(id: String?) {
        if (season == id) return
        season = id
        seasonIcons()
    }

    private fun pillIcon(p: View?) = (p as? LinearLayout)?.getChildAt(0) as? ImageView
    private fun pillLabel(p: View?) = p?.findViewWithTag<TextView>("pill_label")

    private fun pillBg(idleFill: Int, idleStroke: Int, focusFill: Int, focusStroke: Int = 0) = StateListDrawable().apply {
        val on = GradientDrawable().apply {
            setColor(focusFill)
            cornerRadius = ctx.dpf(20f)
            if (focusStroke != 0) setStroke(ctx.dp(2), focusStroke)
        }
        addState(intArrayOf(android.R.attr.state_focused), on)
        addState(intArrayOf(android.R.attr.state_activated), on)
        addState(intArrayOf(), GradientDrawable().apply {
            setColor(idleFill)
            cornerRadius = ctx.dpf(20f)
            setStroke(ctx.dp(1), idleStroke)
        })
    }

    private fun pillFg(focusColor: Int, idleColor: Int) = android.content.res.ColorStateList(
        arrayOf(intArrayOf(android.R.attr.state_focused), intArrayOf(android.R.attr.state_activated), intArrayOf()),
        intArrayOf(focusColor, focusColor, idleColor),
    )

    private fun seasonIcons() {
        val halloween = season == cl.deco.shelf.util.Seasonal.HALLOWEEN_ID
        val christmas = season == cl.deco.shelf.util.Seasonal.CHRISTMAS_ID
        val newYear = season == cl.deco.shelf.util.Seasonal.NEWYEAR_ID
        val entries = when {
            halloween -> listOf(
                wifiPill to (if (online) cl.deco.shelf.R.drawable.halloween_pumpkin_lit else cl.deco.shelf.R.drawable.halloween_pumpkin_dark),
                inputsPill to cl.deco.shelf.R.drawable.halloween_bat,
                settingsPill to cl.deco.shelf.R.drawable.halloween_ghost,
            )
            christmas -> listOf(
                wifiPill to cl.deco.shelf.R.drawable.ic_xmas_star,
                inputsPill to cl.deco.shelf.R.drawable.ic_xmas_tree,
                settingsPill to cl.deco.shelf.R.drawable.ic_xmas_gift,
            )
            newYear -> listOf(
                wifiPill to cl.deco.shelf.R.drawable.ic_ny_clock,
                inputsPill to cl.deco.shelf.R.drawable.ic_ny_sparkles,
                settingsPill to cl.deco.shelf.R.drawable.ic_ny_glass,
            )
            else -> listOf(wifiPill to 0, inputsPill to 0, settingsPill to 0)
        }
        for ((p, iconRes) in entries) {
            if (p == null) continue
            val img = pillIcon(p) ?: continue
            val lbl = pillLabel(p)
            // Estilo temporal de las píldoras según la temporada (vuelve a vidrio ahumado neutro al terminar)
            val fg = when {
                christmas -> {
                    p.background = pillBg(0x94102E20.toInt(), 0x8CE5B54A.toInt(), 0xF2B8293D.toInt(), 0xFFE5B54A.toInt())
                    pillFg(Ui.TEXT, 0xFFFFF8E8.toInt())
                }
                newYear -> {
                    p.background = pillBg(0x94101830.toInt(), 0x88F2C94C.toInt(), 0xF2EBC85B.toInt(), 0xFFFFF5CC.toInt())
                    pillFg(0xFF101522.toInt(), 0xFFF5F7FF.toInt())
                }
                halloween -> {
                    p.background = pillBg(0x941D1128.toInt(), 0x80FF7A1A.toInt(), Glass.FOCUS, 0xFFFF7A1A.toInt())
                    pillFg(Glass.FOCUS_TEXT, Ui.TEXT)
                }
                else -> {
                    p.background = pillBg(Glass.PILL_IDLE, Glass.STROKE, Glass.FOCUS)
                    pillFg(Glass.FOCUS_TEXT, Ui.TEXT)
                }
            }
            lbl?.setTextColor(fg)
            img.animate().cancel()
            img.scaleX = 1f; img.scaleY = 1f; img.rotation = 0f; img.translationY = 0f
            val size = ctx.dp(if (halloween) 24 else 18)
            img.layoutParams = img.layoutParams.apply { width = size; height = size }
            when {
                halloween -> {
                    img.setImageResource(iconRes)
                    img.imageTintList = null
                    img.alpha = 1f
                }
                christmas || newYear -> {
                    img.setImageResource(iconRes)
                    img.imageTintList = fg
                    img.alpha = if (p === wifiPill && !online) 0.45f else 1f
                }
                else -> {
                    img.setImageResource(img.tag as Int)
                    img.imageTintList = fg
                    img.alpha = 1f
                }
            }
            p.refreshDrawableState()
        }
    }

    /** Micro-animación al enfocar las píldoras en temporada (Halloween, Navidad o Año Nuevo). */
    private fun nudge(img: ImageView) {
        img.animate().cancel(); img.scaleX = 1f; img.scaleY = 1f; img.rotation = 0f; img.translationY = 0f
        when (season) {
            cl.deco.shelf.util.Seasonal.HALLOWEEN_ID -> when (img.tag as Int) {
                cl.deco.shelf.R.drawable.ic_inputs -> img.animate().scaleY(0.72f).setDuration(130).withEndAction {
                    img.animate().scaleY(1f).setDuration(130).withEndAction {
                        img.animate().scaleY(0.72f).setDuration(130).withEndAction { img.animate().scaleY(1f).setDuration(130) }
                    }
                }
                cl.deco.shelf.R.drawable.ic_q_settings -> img.animate().translationY(-ctx.dpf(3f)).setDuration(450).withEndAction {
                    img.animate().translationY(0f).setDuration(450)
                }
            }
            cl.deco.shelf.util.Seasonal.CHRISTMAS_ID -> when (img.tag as Int) {
                cl.deco.shelf.R.drawable.ic_inputs -> img.animate().rotation(-7f).setDuration(140).withEndAction {
                    img.animate().rotation(7f).setDuration(160).withEndAction { img.animate().rotation(0f).setDuration(140) }
                }
                cl.deco.shelf.R.drawable.ic_q_wifi -> img.animate().scaleX(1.18f).scaleY(1.18f).setDuration(150).withEndAction {
                    img.animate().scaleX(1f).scaleY(1f).setDuration(150)
                }
                cl.deco.shelf.R.drawable.ic_q_settings -> img.animate().translationY(-ctx.dpf(3f)).setDuration(160).withEndAction {
                    img.animate().translationY(0f).setDuration(160)
                }
            }
            cl.deco.shelf.util.Seasonal.NEWYEAR_ID -> when (img.tag as Int) {
                cl.deco.shelf.R.drawable.ic_inputs -> img.animate().scaleX(1.20f).scaleY(1.20f).setDuration(140).withEndAction {
                    img.animate().scaleX(1f).scaleY(1f).setDuration(140)
                }
                cl.deco.shelf.R.drawable.ic_q_wifi -> img.animate().rotation(-8f).setDuration(120).withEndAction {
                    img.animate().rotation(8f).setDuration(140).withEndAction { img.animate().rotation(0f).setDuration(120) }
                }
                cl.deco.shelf.R.drawable.ic_q_settings -> img.animate().rotation(10f).setDuration(160).withEndAction {
                    img.animate().rotation(0f).setDuration(180)
                }
            }
        }
    }

    fun setArtProgress(text: String?) {
        if (text == null) { artChip.visibility = GONE; return }
        if (artChip.text != text) artChip.text = text
        artChip.visibility = VISIBLE
    }

    private fun renderWeather() {
        val w = lastWeather
        when (WeatherStatus.of(w, online, System.currentTimeMillis())) {
            WeatherView.LOADING -> {
                icon.visibility = GONE; offlineText.visibility = GONE; rain.visibility = GONE
                temp.visibility = VISIBLE; temp.text = "--"
            }
            WeatherView.OFFLINE -> {
                icon.setImageResource(cl.deco.shelf.R.drawable.ic_wx_offline); icon.visibility = VISIBLE
                temp.visibility = GONE; rain.visibility = GONE
                offlineText.text = if (Es.english) "Offline" else "Sin conexión"; offlineText.visibility = VISIBLE
            }
            WeatherView.SHOW -> {
                w!!
                offlineText.visibility = GONE; temp.visibility = VISIBLE
                icon.setImageResource(WeatherIcons.iconFor(w.displayCode, w.isDay))
                icon.visibility = VISIBLE
                temp.text = "${Units.temp(w.currentTemp)}°"
                val p = w.rainSoonProb ?: 0
                if (p >= 50) {
                    rain.text = "$p%"
                    rain.setCompoundDrawablesRelativeWithIntrinsicBounds(cl.deco.shelf.R.drawable.ic_wx_drop, 0, 0, 0)
                    rain.visibility = VISIBLE
                } else rain.visibility = GONE
            }
        }
    }
}
package cl.deco.shelf.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.os.SystemClock
import android.view.View
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * Saludo de Navidad en el primer Home del día: nevada suave y serena que cae sobre la obra y se desvanece sola.
 * Capa transparente sin foco ni clics; sin bitmaps ni asignaciones por cuadro (60 fps en Mali-450).
 */
class SnowfallView(context: Context) : View(context) {

    private val density = context.resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() }
    private val rnd = Random(SystemClock.uptimeMillis())

    private var count = 0
    private var x0 = FloatArray(0); private var drift = FloatArray(0); private var delay = FloatArray(0)
    private var life = FloatArray(0); private var radius = FloatArray(0); private var sway = FloatArray(0)
    private var phase = FloatArray(0); private var maxAlpha = IntArray(0)

    private var playing = false
    private var start = 0L
    private var duration = 1L
    private var onDone: (() -> Unit)? = null
    private val finish = Runnable { finish() }

    init {
        isFocusable = false
        isClickable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        setWillNotDraw(false)
    }

    /** Deja caer [flakes] copos durante [durationMs] y luego llama [done] en el hilo principal. */
    fun play(flakes: Int, durationMs: Long, done: () -> Unit) {
        if (playing) { removeCallbacks(finish); finish() }
        val n = flakes.coerceAtLeast(0)
        if (x0.size < n) {
            x0 = FloatArray(n); drift = FloatArray(n); delay = FloatArray(n); life = FloatArray(n)
            radius = FloatArray(n); sway = FloatArray(n); phase = FloatArray(n); maxAlpha = IntArray(n)
        }
        count = n
        duration = durationMs.coerceAtLeast(1)
        onDone = done
        for (i in 0 until n) {
            x0[i] = (i + rnd.nextFloat()) / n
            drift[i] = (rnd.nextFloat() - 0.5f) * 0.14f
            delay[i] = rnd.nextFloat() * 0.28f
            life[i] = 0.62f + rnd.nextFloat() * (1f - delay[i] - 0.62f)
            val depth = rnd.nextFloat()
            radius[i] = (2.0f + depth * 3.0f) * density
            sway[i] = (8f + depth * 14f) * density
            phase[i] = rnd.nextFloat() * (2 * PI).toFloat()
            maxAlpha[i] = (115 + depth * 105).toInt()
        }
        playing = true
        start = SystemClock.uptimeMillis()
        postDelayed(finish, duration)
        postInvalidateOnAnimation()
    }

    private fun finish() {
        if (!playing) return
        playing = false
        invalidate()
        val done = onDone; onDone = null
        done?.invoke()
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        if (playing) { removeCallbacks(finish); finish() }
    }

    override fun onDraw(c: Canvas) {
        if (!playing) return
        val now = SystemClock.uptimeMillis()
        val elapsed = (now - start) / duration.toFloat()
        val secs = (now - start) / 1000f
        val w = width.toFloat(); val h = height.toFloat()
        for (i in 0 until count) {
            val p = (elapsed - delay[i]) / life[i]
            if (p <= 0f || p >= 1f) continue
            val r = radius[i]
            val y = -2f * r + (h + 4f * r) * p
            val x = (x0[i] + drift[i] * p) * w + sway[i] * sin(2 * PI * 0.45 * secs + phase[i]).toFloat()
            val fade = when {
                p < 0.15f -> p / 0.15f
                p > 0.78f -> (1f - p) / 0.22f
                else -> 1f
            }
            paint.alpha = (maxAlpha[i] * fade).toInt().coerceIn(0, 255)
            c.drawCircle(x, y, r, paint)
        }
        postInvalidateOnAnimation()
    }
}

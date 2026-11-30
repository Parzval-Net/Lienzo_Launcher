package cl.deco.shelf.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.os.SystemClock
import android.view.View
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Saludo de Año Nuevo en el primer Home del día: destellos dorados y champaña que se abren suavemente
 * en la parte superior de la pantalla y se desvanecen solos. Sin bitmaps ni asignaciones por cuadro (60 fps).
 */
class FireworksView(context: Context) : View(context) {

    private val density = context.resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
        strokeWidth = 2.4f * density
    }
    private val rnd = Random(SystemClock.uptimeMillis())

    private var bursts = 0
    private var bx = FloatArray(0); private var by = FloatArray(0)
    private var bDelay = FloatArray(0); private var bLife = FloatArray(0)
    private var bRadius = FloatArray(0); private var bColor = IntArray(0)
    private var bRays = IntArray(0); private var bRot = FloatArray(0)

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

    /** Lanza [count] destellos suaves durante [durationMs] y luego llama [done] en el hilo principal. */
    fun play(count: Int, durationMs: Long, done: () -> Unit) {
        if (playing) { removeCallbacks(finish); finish() }
        val n = count.coerceAtLeast(0)
        if (bx.size < n) {
            bx = FloatArray(n); by = FloatArray(n); bDelay = FloatArray(n); bLife = FloatArray(n)
            bRadius = FloatArray(n); bColor = IntArray(n); bRays = IntArray(n); bRot = FloatArray(n)
        }
        bursts = n
        duration = durationMs.coerceAtLeast(1)
        onDone = done
        val colors = intArrayOf(0xFFF2C94C.toInt(), 0xFFFFF1B8.toInt(), 0xFFA8C7FA.toInt(), 0xFFFFD580.toInt())
        for (i in 0 until n) {
            bx[i] = 0.16f + (i + 0.25f + rnd.nextFloat() * 0.5f) / n * 0.68f
            by[i] = 0.18f + rnd.nextFloat() * 0.34f
            bDelay[i] = (i.toFloat() / n) * 0.52f + rnd.nextFloat() * 0.08f
            bLife[i] = 0.36f + rnd.nextFloat() * 0.14f
            bRadius[i] = (46f + rnd.nextFloat() * 34f) * density
            bColor[i] = colors[i % colors.size]
            bRays[i] = 10 + (i % 3) * 2
            bRot[i] = rnd.nextFloat() * (2 * PI).toFloat()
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
        val elapsed = (SystemClock.uptimeMillis() - start) / duration.toFloat()
        val w = width.toFloat(); val h = height.toFloat()
        for (i in 0 until bursts) {
            val p = (elapsed - bDelay[i]) / bLife[i]
            if (p <= 0f || p >= 1f) continue
            val ease = 1f - (1f - p) * (1f - p)
            val alpha = when {
                p < 0.15f -> (235 * (p / 0.15f)).toInt()
                else -> (235 * (1f - (p - 0.15f) / 0.85f)).toInt()
            }.coerceIn(0, 255)
            paint.color = bColor[i]
            paint.alpha = alpha
            val cx = bx[i] * w
            val cy = by[i] * h + p * p * 18f * density
            val rOuter = bRadius[i] * ease
            val rInner = rOuter * (0.45f + 0.35f * p)
            val rays = bRays[i]
            val step = (2 * PI / rays).toFloat()
            for (k in 0 until rays) {
                val a = bRot[i] + k * step
                val ca = cos(a); val sa = sin(a)
                c.drawLine(cx + ca * rInner, cy + sa * rInner, cx + ca * rOuter, cy + sa * rOuter, paint)
                c.drawCircle(cx + ca * rOuter, cy + sa * rOuter, 2.2f * density, paint)
            }
        }
        postInvalidateOnAnimation()
    }
}

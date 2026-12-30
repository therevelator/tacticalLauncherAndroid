package ro.tactical.launcher

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private fun drawScrew(canvas: Canvas, cx: Float, cy: Float, r: Float, paint: Paint) {
    paint.style = Paint.Style.FILL
    paint.color = Color.parseColor("#545947")
    canvas.drawCircle(cx, cy, r, paint)

    paint.style = Paint.Style.STROKE
    paint.strokeWidth = r * 0.28f
    paint.color = Color.parseColor("#9A9D86")
    canvas.drawCircle(cx, cy, r * 0.85f, paint)

    paint.color = Color.parseColor("#1C1F16")
    paint.strokeWidth = r * 0.38f
    val d = r * 0.58f
    canvas.drawLine(cx - d, cy - d * 0.45f, cx + d, cy + d * 0.45f, paint)
}

/**
 * Painted olive metal chassis with beveled edges and corner screws,
 * matching IronGate Drive's Military theme palette.
 */
class OliveMetalBackgroundView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var bgShader: LinearGradient? = null

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        bgShader = LinearGradient(
            0f, 0f, 0f, h.toFloat(),
            intArrayOf(
                Color.parseColor("#5A5F4C"),
                Color.parseColor("#484D3D"),
                Color.parseColor("#383C30")
            ),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val dp = resources.displayMetrics.density

        // Base olive metal gradient
        paint.style = Paint.Style.FILL
        paint.shader = bgShader
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null

        // Subtle brushed horizontal grain
        linePaint.strokeWidth = 1f
        linePaint.color = Color.argb(18, 28, 31, 22)
        var y = 0f
        while (y < h) {
            canvas.drawLine(0f, y, w, y, linePaint)
            y += 6f * dp
        }

        // Recessed outer border
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f * dp
        paint.color = Color.parseColor("#1C1F16")
        canvas.drawRect(dp, dp, w - dp, h - dp, paint)

        paint.strokeWidth = 1f * dp
        paint.color = Color.argb(170, 154, 157, 134)
        canvas.drawRect(2.5f * dp, 2.5f * dp, w - 2.5f * dp, h - 2.5f * dp, paint)

        // Four corner screws
        val m = 8f * dp
        val r = 4.2f * dp
        drawScrew(canvas, m, m, r, paint)
        drawScrew(canvas, w - m, m, r, paint)
        drawScrew(canvas, m, h - m, r, paint)
        drawScrew(canvas, w - m, h - m, r, paint)
    }
}

/**
 * Circular tactical compass dial with olive bezel, dark face, crosshair grid and needle.
 */
class TacticalCompassView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    var headingDeg: Float = 0f
        set(value) {
            field = value
            invalidate()
        }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.MONOSPACE
        isFakeBoldText = true
        textAlign = Paint.Align.CENTER
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val cx = w / 2f
        val cy = h / 2f
        val r = min(w, h) / 2f - 2f

        // Bezel gradient
        paint.style = Paint.Style.FILL
        paint.shader = LinearGradient(
            cx - r, cy - r, cx + r, cy + r,
            intArrayOf(
                Color.parseColor("#8B8F7C"),
                Color.parseColor("#575B4A"),
                Color.parseColor("#33362B")
            ),
            floatArrayOf(0f, 0.45f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, r, paint)
        paint.shader = null

        // Outer dark rim
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = r * 0.04f
        paint.color = Color.parseColor("#14170F")
        canvas.drawCircle(cx, cy, r * 0.98f, paint)

        // Dial face gradient
        val faceR = r * 0.86f
        paint.style = Paint.Style.FILL
        paint.shader = RadialGradient(
            cx, cy * 0.9f, faceR,
            intArrayOf(
                Color.parseColor("#2C3327"),
                Color.parseColor("#1F241B"),
                Color.parseColor("#141810")
            ),
            floatArrayOf(0f, 0.75f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, faceR, paint)
        paint.shader = null

        // Green tactical grid lines
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.5f
        paint.color = Color.argb(90, 108, 196, 122)
        canvas.drawCircle(cx, cy, faceR * 0.42f, paint)
        canvas.drawCircle(cx, cy, faceR * 0.70f, paint)
        paint.color = Color.argb(180, 108, 196, 122)
        canvas.drawLine(cx - faceR * 0.82f, cy, cx + faceR * 0.82f, cy, paint)
        canvas.drawLine(cx, cy - faceR * 0.82f, cx, cy + faceR * 0.82f, paint)

        // Rotating rose ticks + cardinal letters
        canvas.save()
        canvas.rotate(-headingDeg, cx, cy)

        paint.color = Color.parseColor("#ECE4C4")
        for (deg in 0 until 360 step 15) {
            val rad = Math.toRadians((deg - 90).toDouble())
            val major = deg % 45 == 0
            val rIn = faceR * if (major) 0.74f else 0.80f
            val rOut = faceR * 0.86f
            paint.strokeWidth = if (major) 2.5f else 1.2f
            canvas.drawLine(
                cx + (cos(rad) * rIn).toFloat(),
                cy + (sin(rad) * rIn).toFloat(),
                cx + (cos(rad) * rOut).toFloat(),
                cy + (sin(rad) * rOut).toFloat(),
                paint
            )
        }

        textPaint.textSize = r * 0.21f
        val tr = faceR * 0.56f
        val cardinals = listOf("N" to -90.0, "E" to 0.0, "S" to 90.0, "V" to 180.0)
        for ((lbl, angle) in cardinals) {
            val rad = Math.toRadians(angle)
            textPaint.color = if (lbl == "N") Color.parseColor("#ECD27E") else Color.parseColor("#ECE8D2")
            val tx = cx + (cos(rad) * tr).toFloat()
            val ty = cy + (sin(rad) * tr).toFloat() + textPaint.textSize * 0.35f
            canvas.drawText(lbl, tx, ty, textPaint)
        }

        // North pointer needle
        val needlePath = Path().apply {
            moveTo(cx, cy - faceR * 0.40f)
            lineTo(cx - faceR * 0.09f, cy)
            lineTo(cx + faceR * 0.09f, cy)
            close()
        }
        paint.style = Paint.Style.FILL
        paint.color = Color.parseColor("#D3281F")
        canvas.drawPath(needlePath, paint)

        canvas.restore()

        // Center pin
        paint.style = Paint.Style.FILL
        paint.color = Color.parseColor("#ECD27E")
        canvas.drawCircle(cx, cy, r * 0.06f, paint)
    }
}

/**
 * Hazard-stripe rugged button (inspired by IronGate Drive Military REC plate).
 */
class HazardButtonView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    var active: Boolean = false
        set(value) {
            field = value
            invalidate()
        }

    var label: String = "LANTERNĂ"
        set(value) {
            field = value
            invalidate()
        }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.MONOSPACE
        isFakeBoldText = true
        textAlign = Paint.Align.CENTER
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val dp = resources.displayMetrics.density
        val rad = 7f * dp

        // Plate background
        val rect = RectF(dp, dp, w - dp, h - dp)
        paint.style = Paint.Style.FILL
        paint.color = Color.parseColor("#474B3D")
        canvas.drawRoundRect(rect, rad, rad, paint)

        // Amber hazard stripes at top and bottom edge
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2.6f * dp
        paint.color = Color.parseColor("#C9973A")
        val step = 9f * dp
        val band = 5.5f * dp
        var x = 10f * dp
        while (x < w - 12f * dp) {
            canvas.drawLine(x, 3f * dp + band, x + 4f * dp, 3f * dp, paint)
            canvas.drawLine(x, h - 3f * dp, x + 4f * dp, h - 3f * dp - band, paint)
            x += step
        }

        // Inner dark pill for toggle state
        val inner = RectF(10f * dp, 12f * dp, w - 10f * dp, h - 12f * dp)
        paint.style = Paint.Style.FILL
        paint.color = if (active) Color.parseColor("#D3281F") else Color.parseColor("#23261C")
        canvas.drawRoundRect(inner, 4f * dp, 4f * dp, paint)

        // Label text
        textPaint.textSize = 10.5f * dp
        textPaint.color = if (active) Color.parseColor("#ECE8D2") else Color.parseColor("#ECD27E")
        canvas.drawText(
            label,
            w / 2f,
            h / 2f + textPaint.textSize * 0.36f,
            textPaint
        )

        // Outer border
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.6f * dp
        paint.color = Color.parseColor("#1C1F16")
        canvas.drawRoundRect(rect, rad, rad, paint)

        // Corner screws
        val sr = 2.2f * dp
        val sm = 5.5f * dp
        drawScrew(canvas, sm, sm, sr, paint)
        drawScrew(canvas, w - sm, sm, sr, paint)
        drawScrew(canvas, sm, h - sm, sr, paint)
        drawScrew(canvas, w - sm, h - sm, sr, paint)
    }
}

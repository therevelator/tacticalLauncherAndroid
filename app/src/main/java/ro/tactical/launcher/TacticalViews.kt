package ro.tactical.launcher

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Draws a photorealistic 3D countersunk slotted military bolt.
 */
private fun drawBolt(canvas: Canvas, cx: Float, cy: Float, r: Float, angleDeg: Float, paint: Paint) {
    // Countersunk recessed well shadow
    paint.style = Paint.Style.FILL
    paint.shader = RadialGradient(
        cx, cy, r * 1.45f,
        intArrayOf(Color.argb(210, 8, 10, 7), Color.argb(110, 14, 17, 11), Color.TRANSPARENT),
        floatArrayOf(0.55f, 0.8f, 1f),
        Shader.TileMode.CLAMP
    )
    canvas.drawCircle(cx, cy, r * 1.45f, paint)
    paint.shader = null

    // Brushed metallic bolt head
    paint.shader = LinearGradient(
        cx - r, cy - r, cx + r, cy + r,
        intArrayOf(
            Color.parseColor("#A4A892"),
            Color.parseColor("#5C614F"),
            Color.parseColor("#2A2E23")
        ),
        floatArrayOf(0f, 0.45f, 1f),
        Shader.TileMode.CLAMP
    )
    canvas.drawCircle(cx, cy, r, paint)
    paint.shader = null

    // Subtle specular rim
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = r * 0.14f
    paint.color = Color.argb(140, 210, 212, 190)
    canvas.drawCircle(cx, cy, r * 0.88f, paint)

    // Machined slot
    canvas.save()
    canvas.rotate(angleDeg, cx, cy)
    val slotW = r * 1.3f
    val slotH = r * 0.28f
    paint.style = Paint.Style.FILL
    paint.color = Color.parseColor("#11140D")
    canvas.drawRoundRect(cx - slotW / 2f, cy - slotH / 2f, cx + slotW / 2f, cy + slotH / 2f, slotH * 0.3f, slotH * 0.3f, paint)
    // Inner slot highlight edge
    paint.color = Color.argb(90, 180, 182, 160)
    canvas.drawRect(cx - slotW / 2f + 1f, cy + slotH / 2f - 1f, cx + slotW / 2f - 1f, cy + slotH / 2f, paint)
    canvas.restore()
}

/**
 * Draws crisp stencil L-brackets inside the corners of an instrument panel.
 */
private fun drawBrackets(canvas: Canvas, rect: RectF, arm: Float, color: Int, sw: Float, paint: Paint) {
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = sw
    paint.color = color
    paint.strokeCap = Paint.Cap.SQUARE
    val l = rect.left; val t = rect.top; val r = rect.right; val b = rect.bottom
    canvas.drawLine(l, t + arm, l, t, paint); canvas.drawLine(l, t, l + arm, t, paint)
    canvas.drawLine(r - arm, t, r, t, paint); canvas.drawLine(r, t, r, t + arm, paint)
    canvas.drawLine(l, b - arm, l, b, paint); canvas.drawLine(l, b, l + arm, b, paint)
    canvas.drawLine(r - arm, b, r, b, paint); canvas.drawLine(r, b, r, b - arm, paint)
}

/**
 * Multi-layer recessed metallic glass instrument frame for the Clock & Telemetry block.
 */
class TacticalClockPanelView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    var timeText: String = "22:00"
        set(v) { field = v; invalidate() }
    var secondsText: String = "00"
        set(v) { field = v; invalidate() }
    var dateText: String = "MIE 30 DEC 2026"
        set(v) { field = v; invalidate() }
    var batteryPct: Int = 84
        set(v) { field = v; invalidate() }
    var isCharging: Boolean = false
        set(v) { field = v; invalidate() }
    var headingDeg: Int = 0
        set(v) { field = v; invalidate() }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.MONOSPACE
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val dp = resources.displayMetrics.density
        val rad = 9f * dp

        // Outer metallic bevel lip
        val outer = RectF(dp, dp, w - dp, h - dp)
        paint.style = Paint.Style.FILL
        paint.shader = LinearGradient(
            0f, 0f, 0f, h,
            intArrayOf(Color.parseColor("#6E735F"), Color.parseColor("#2A2E23"), Color.parseColor("#181B14")),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(outer, rad, rad, paint)
        paint.shader = null

        // Dark recessed LCD glass cavity
        val pad = 3.5f * dp
        val inner = RectF(pad, pad, w - pad, h - pad)
        paint.shader = LinearGradient(
            0f, pad, 0f, h - pad,
            intArrayOf(Color.parseColor("#141911"), Color.parseColor("#1D2319"), Color.parseColor("#11150E")),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(inner, rad - 2f * dp, rad - 2f * dp, paint)
        paint.shader = null

        // Subtle CRT/LCD scanlines inside glass
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1f
        paint.color = Color.argb(26, 0, 0, 0)
        var sy = inner.top + 3f * dp
        while (sy < inner.bottom - 2f * dp) {
            canvas.drawLine(inner.left + 2f * dp, sy, inner.right - 2f * dp, sy, paint)
            sy += 3f * dp
        }

        // Subtle inner rim glow
        paint.strokeWidth = 1f * dp
        paint.color = Color.argb(95, 134, 138, 116)
        canvas.drawRoundRect(inner, rad - 2f * dp, rad - 2f * dp, paint)

        // Corner L-brackets
        val br = RectF(inner.left + 6f * dp, inner.top + 6f * dp, inner.right - 6f * dp, inner.bottom - 6f * dp)
        drawBrackets(canvas, br, 8f * dp, Color.argb(145, 236, 210, 126), 1.3f * dp, paint)

        // Tiny corner bolts on outer bevel
        val bm = 6.5f * dp
        drawBolt(canvas, bm, bm, 2.2f * dp, 22f, paint)
        drawBolt(canvas, w - bm, bm, 2.2f * dp, -35f, paint)
        drawBolt(canvas, bm, h - bm, 2.2f * dp, 65f, paint)
        drawBolt(canvas, w - bm, h - bm, 2.2f * dp, -12f, paint)

        // Micro telemetry label line
        textPaint.isFakeBoldText = true
        textPaint.textSize = 8.5f * dp
        textPaint.color = Color.argb(180, 185, 185, 156)
        textPaint.textAlign = Paint.Align.LEFT
        canvas.drawText("LOCAL TIME // Z+2", inner.left + 12f * dp, inner.top + 17f * dp, textPaint)

        // LED indicator dot (green pulsing feel)
        paint.style = Paint.Style.FILL
        paint.color = Color.argb(70, 134, 214, 140)
        canvas.drawCircle(inner.right - 14f * dp, inner.top + 14f * dp, 5.5f * dp, paint)
        paint.color = Color.parseColor("#86D68C")
        canvas.drawCircle(inner.right - 14f * dp, inner.top + 14f * dp, 2.6f * dp, paint)

        // Main amber digital clock with soft halo
        textPaint.textSize = 40f * dp
        textPaint.color = Color.argb(55, 236, 210, 126)
        canvas.drawText(timeText, inner.left + 11f * dp, inner.top + 56f * dp, textPaint)
        textPaint.color = Color.parseColor("#ECD27E")
        canvas.drawText(timeText, inner.left + 11f * dp, inner.top + 55.5f * dp, textPaint)

        val timeW = textPaint.measureText(timeText)
        textPaint.textSize = 15f * dp
        textPaint.color = Color.argb(215, 201, 151, 58)
        canvas.drawText(":$secondsText", inner.left + 13f * dp + timeW, inner.top + 55f * dp, textPaint)

        // Date readout
        textPaint.textSize = 10f * dp
        textPaint.color = Color.parseColor("#ECE8D2")
        canvas.drawText(dateText, inner.left + 12f * dp, inner.top + 73f * dp, textPaint)

        // Heading & status
        textPaint.textSize = 9.5f * dp
        textPaint.color = Color.parseColor("#86D68C")
        val hdg = headingDeg.toString().padStart(3, '0')
        canvas.drawText("SYS: OK  HDG: $hdg°", inner.left + 12f * dp, inner.top + 88f * dp, textPaint)

        // Physical 10-cell segmented battery gauge at bottom of panel
        val cellTop = inner.bottom - 18f * dp
        val cellH = 8f * dp
        val cellStartX = inner.left + 12f * dp
        val cellTotalW = 108f * dp
        val gap = 2.5f * dp
        val cellW = (cellTotalW - gap * 9f) / 10f
        val filledCells = ((batteryPct + 4) / 10).coerceIn(0, 10)
        for (i in 0 until 10) {
            val cx0 = cellStartX + i * (cellW + gap)
            val rect = RectF(cx0, cellTop, cx0 + cellW, cellTop + cellH)
            paint.style = Paint.Style.FILL
            if (i < filledCells) {
                paint.color = when {
                    batteryPct <= 20 -> Color.parseColor("#D3281F")
                    isCharging -> Color.parseColor("#ECC25A")
                    else -> Color.parseColor("#86D68C")
                }
            } else {
                paint.color = Color.argb(65, 134, 138, 116)
            }
            canvas.drawRoundRect(rect, 1.5f * dp, 1.5f * dp, paint)
        }
        textPaint.textSize = 9.5f * dp
        textPaint.color = if (isCharging) Color.parseColor("#ECC25A") else Color.parseColor("#ECE8D2")
        val chg = if (isCharging) "+" else ""
        canvas.drawText("PWR $chg$batteryPct%", cellStartX + cellTotalW + 8f * dp, cellTop + cellH - 0.5f * dp, textPaint)

        // Diagonal subtle glass glare reflection
        val glare = Path().apply {
            moveTo(inner.left + 12f * dp, inner.top)
            lineTo(inner.left + w * 0.42f, inner.top)
            lineTo(inner.left + w * 0.16f, inner.bottom)
            lineTo(inner.left, inner.bottom)
            lineTo(inner.left, inner.top + 18f * dp)
            close()
        }
        paint.style = Paint.Style.FILL
        paint.shader = LinearGradient(
            0f, inner.top, w * 0.3f, inner.bottom,
            intArrayOf(Color.argb(26, 255, 255, 240), Color.argb(4, 255, 255, 240)),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawPath(glare, paint)
        paint.shader = null
    }
}

/**
 * Avionics-grade rugged compass dial with knurled machined bezel, degree scale,
 * stencil labels, glowing north needle and curved glass reflection.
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
        val r = min(w, h) / 2f - 3f

        // Deep drop shadow under bezel
        paint.style = Paint.Style.FILL
        paint.color = Color.argb(170, 5, 7, 4)
        canvas.drawCircle(cx, cy + 2f, r + 1f, paint)

        // Outer knurled machined ring
        paint.shader = LinearGradient(
            cx - r, cy - r, cx + r, cy + r,
            intArrayOf(Color.parseColor("#9DA18B"), Color.parseColor("#545947"), Color.parseColor("#25281F")),
            floatArrayOf(0f, 0.45f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, r, paint)
        paint.shader = null

        // Knurled grip notches around bezel
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2.2f
        for (i in 0 until 48) {
            val a = Math.toRadians(i * 7.5)
            paint.color = if (i % 2 == 0) Color.argb(140, 20, 23, 15) else Color.argb(70, 210, 212, 190)
            canvas.drawLine(
                cx + (cos(a) * r * 0.91f).toFloat(),
                cy + (sin(a) * r * 0.91f).toFloat(),
                cx + (cos(a) * r * 0.99f).toFloat(),
                cy + (sin(a) * r * 0.99f).toFloat(),
                paint
            )
        }

        // Inner bevel ring
        val faceR = r * 0.85f
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = r * 0.05f
        paint.color = Color.parseColor("#14170F")
        canvas.drawCircle(cx, cy, faceR + r * 0.02f, paint)

        // Recessed dial face
        paint.style = Paint.Style.FILL
        paint.shader = RadialGradient(
            cx, cy * 0.88f, faceR,
            intArrayOf(Color.parseColor("#2F3829"), Color.parseColor("#1D2319"), Color.parseColor("#0F130C")),
            floatArrayOf(0f, 0.7f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, faceR, paint)
        paint.shader = null

        // Fixed green tactical crosshair & range rings
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.2f
        paint.color = Color.argb(80, 108, 196, 122)
        canvas.drawCircle(cx, cy, faceR * 0.36f, paint)
        canvas.drawCircle(cx, cy, faceR * 0.66f, paint)
        paint.color = Color.argb(165, 108, 196, 122)
        canvas.drawLine(cx - faceR * 0.88f, cy, cx + faceR * 0.88f, cy, paint)
        canvas.drawLine(cx, cy - faceR * 0.88f, cx, cy + faceR * 0.88f, paint)

        // Rotating rose ticks + cardinals
        canvas.save()
        canvas.rotate(-headingDeg, cx, cy)

        for (deg in 0 until 360 step 5) {
            val rad = Math.toRadians((deg - 90).toDouble())
            val isMajor = deg % 30 == 0
            val isMid = deg % 15 == 0
            val rIn = faceR * when {
                isMajor -> 0.74f
                isMid -> 0.79f
                else -> 0.83f
            }
            val rOut = faceR * 0.90f
            paint.strokeWidth = when {
                isMajor -> 2.3f
                isMid -> 1.3f
                else -> 0.8f
            }
            paint.color = if (deg == 0) Color.parseColor("#ECD27E") else Color.parseColor("#ECE4C4")
            canvas.drawLine(
                cx + (cos(rad) * rIn).toFloat(),
                cy + (sin(rad) * rIn).toFloat(),
                cx + (cos(rad) * rOut).toFloat(),
                cy + (sin(rad) * rOut).toFloat(),
                paint
            )
        }

        // Cardinal letters
        textPaint.textSize = r * 0.20f
        val tr = faceR * 0.56f
        for ((lbl, angle) in listOf("N" to -90.0, "E" to 0.0, "S" to 90.0, "V" to 180.0)) {
            val rad = Math.toRadians(angle)
            textPaint.color = if (lbl == "N") Color.parseColor("#ECD27E") else Color.parseColor("#ECE8D2")
            canvas.drawText(
                lbl,
                cx + (cos(rad) * tr).toFloat(),
                cy + (sin(rad) * tr).toFloat() + textPaint.textSize * 0.35f,
                textPaint
            )
        }

        // North needle shadow + body
        val shadowPath = Path().apply {
            moveTo(cx + 1.5f, cy - faceR * 0.42f + 2f)
            lineTo(cx - faceR * 0.09f + 1.5f, cy + 2f)
            lineTo(cx + faceR * 0.09f + 1.5f, cy + 2f)
            close()
        }
        paint.style = Paint.Style.FILL
        paint.color = Color.argb(140, 0, 0, 0)
        canvas.drawPath(shadowPath, paint)

        val northPath = Path().apply {
            moveTo(cx, cy - faceR * 0.44f)
            lineTo(cx - faceR * 0.09f, cy)
            lineTo(cx + faceR * 0.09f, cy)
            close()
        }
        paint.color = Color.parseColor("#D3281F")
        canvas.drawPath(northPath, paint)

        val southPath = Path().apply {
            moveTo(cx, cy + faceR * 0.36f)
            lineTo(cx - faceR * 0.08f, cy)
            lineTo(cx + faceR * 0.08f, cy)
            close()
        }
        paint.color = Color.parseColor("#7D816C")
        canvas.drawPath(southPath, paint)

        canvas.restore()

        // Fixed top lubber triangle marker
        val lubber = Path().apply {
            moveTo(cx, cy - faceR * 0.90f + 5f)
            lineTo(cx - 5f, cy - faceR * 0.99f)
            lineTo(cx + 5f, cy - faceR * 0.99f)
            close()
        }
        paint.style = Paint.Style.FILL
        paint.color = Color.parseColor("#ECD27E")
        canvas.drawPath(lubber, paint)

        // Brass center cap
        paint.shader = RadialGradient(
            cx - 2f, cy - 2f, r * 0.09f,
            intArrayOf(Color.parseColor("#FFF0B0"), Color.parseColor("#C9973A"), Color.parseColor("#473612")),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, r * 0.08f, paint)
        paint.shader = null

        // Curved lens glass glare
        val lensArc = RectF(cx - faceR * 0.85f, cy - faceR * 0.85f, cx + faceR * 0.85f, cy + faceR * 0.85f)
        paint.shader = LinearGradient(
            cx - faceR * 0.5f, cy - faceR, cx + faceR * 0.2f, cy,
            intArrayOf(Color.argb(65, 255, 255, 240), Color.TRANSPARENT),
            floatArrayOf(0f, 0.72f),
            Shader.TileMode.CLAMP
        )
        canvas.drawArc(lensArc, 195f, 145f, true, paint)
        paint.shader = null
    }
}

/**
 * Heavy-duty hazard-stripe switch plate (inspired by IronGate Military REC button).
 */
class HazardButtonView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    var active: Boolean = false
        set(value) { field = value; invalidate() }

    var label: String = "LANTERNĂ"
        set(value) { field = value; invalidate() }

    private var pressedDown = false
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.MONOSPACE
        isFakeBoldText = true
        textAlign = Paint.Align.CENTER
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> { pressedDown = true; invalidate() }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> { pressedDown = false; invalidate() }
        }
        return super.onTouchEvent(event)
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val dp = resources.displayMetrics.density
        val rad = 8f * dp
        val rect = RectF(dp, dp, w - dp, h - dp)

        // Outer metallic guard plate
        paint.style = Paint.Style.FILL
        paint.shader = LinearGradient(
            0f, 0f, 0f, h,
            intArrayOf(Color.parseColor("#626753"), Color.parseColor("#3D4133"), Color.parseColor("#24271E")),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(rect, rad, rad, paint)
        paint.shader = null

        // Hazard amber diagonal stripes top & bottom (clipped cleanly)
        canvas.save()
        val clipPath = Path().apply { addRoundRect(RectF(6f * dp, 2.5f * dp, w - 6f * dp, h - 2.5f * dp), 4f * dp, 4f * dp, Path.Direction.CW) }
        canvas.clipPath(clipPath)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 3.2f * dp
        paint.color = Color.parseColor("#D49B35")
        val step = 9.5f * dp
        var x = -h
        while (x < w + h) {
            canvas.drawLine(x, 10f * dp, x + 9f * dp, 0f, paint)
            canvas.drawLine(x, h, x + 9f * dp, h - 10f * dp, paint)
            x += step
        }
        canvas.restore()

        // Inner recessed button housing
        val insetOffset = if (pressedDown) 1.5f * dp else 0f
        val inner = RectF(10f * dp, 11f * dp + insetOffset, w - 10f * dp, h - 11f * dp + insetOffset)
        paint.style = Paint.Style.FILL
        paint.color = Color.parseColor("#11140D")
        canvas.drawRoundRect(RectF(inner.left - 1.5f * dp, inner.top - 1.5f * dp, inner.right + 1.5f * dp, inner.bottom + 1.5f * dp), 5.5f * dp, 5.5f * dp, paint)

        paint.shader = if (active) {
            LinearGradient(
                0f, inner.top, 0f, inner.bottom,
                intArrayOf(Color.parseColor("#F04438"), Color.parseColor("#B82018")),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        } else {
            LinearGradient(
                0f, inner.top, 0f, inner.bottom,
                intArrayOf(Color.parseColor("#35392B"), Color.parseColor("#1C1F16")),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(inner, 4.5f * dp, 4.5f * dp, paint)
        paint.shader = null

        // LED glow bar along top of switch face
        val ledW = 24f * dp
        val ledRect = RectF(w / 2f - ledW / 2f, inner.top + 3.5f * dp, w / 2f + ledW / 2f, inner.top + 6f * dp)
        if (active) {
            paint.color = Color.argb(110, 255, 110, 90)
            canvas.drawRoundRect(RectF(ledRect.left - 3f * dp, ledRect.top - 2f * dp, ledRect.right + 3f * dp, ledRect.bottom + 2f * dp), 3f * dp, 3f * dp, paint)
            paint.color = Color.parseColor("#FFE4DE")
        } else {
            paint.color = Color.parseColor("#C9973A")
        }
        canvas.drawRoundRect(ledRect, 1.5f * dp, 1.5f * dp, paint)

        // Label
        textPaint.textSize = 10f * dp
        textPaint.color = if (active) Color.parseColor("#FFFFFF") else Color.parseColor("#ECD27E")
        canvas.drawText(label, w / 2f, inner.centerY() + 6f * dp, textPaint)

        // Outer dark border
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.6f * dp
        paint.color = Color.parseColor("#151810")
        canvas.drawRoundRect(rect, rad, rad, paint)

        // 4 countersunk bolts
        val bm = 6f * dp
        val br = 2.4f * dp
        drawBolt(canvas, bm, bm, br, 15f, paint)
        drawBolt(canvas, w - bm, bm, br, -25f, paint)
        drawBolt(canvas, bm, h - bm, br, 50f, paint)
        drawBolt(canvas, w - bm, h - bm, br, -40f, paint)
    }
}

/**
 * Tactile 3D beveled olive-metal hardware button with LED indicator dot.
 */
class TacticalHardwareButtonView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    var label: String = "BTN"
        set(v) { field = v; invalidate() }
    var ledColor: Int = Color.parseColor("#86D68C")
        set(v) { field = v; invalidate() }

    private var pressedDown = false
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.MONOSPACE
        isFakeBoldText = true
        textAlign = Paint.Align.CENTER
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> { pressedDown = true; invalidate() }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> { pressedDown = false; invalidate() }
        }
        return super.onTouchEvent(event)
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val dp = resources.displayMetrics.density
        val rad = 7f * dp
        val yOff = if (pressedDown) 1.5f * dp else 0f

        // Recessed shadow socket
        paint.style = Paint.Style.FILL
        paint.color = Color.parseColor("#11140D")
        canvas.drawRoundRect(RectF(dp, dp, w - dp, h - dp), rad, rad, paint)

        // Beveled 3D keycap body
        val face = RectF(2f * dp, 2f * dp + yOff, w - 2f * dp, h - 3.5f * dp + yOff)
        paint.shader = LinearGradient(
            0f, face.top, 0f, face.bottom,
            if (pressedDown)
                intArrayOf(Color.parseColor("#2A2E23"), Color.parseColor("#383C30"))
            else
                intArrayOf(Color.parseColor("#4F5442"), Color.parseColor("#2F3326"), Color.parseColor("#21241B")),
            if (pressedDown) floatArrayOf(0f, 1f) else floatArrayOf(0f, 0.45f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(face, rad - dp, rad - dp, paint)
        paint.shader = null

        // Top specular rim
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1f * dp
        paint.color = Color.argb(120, 185, 185, 156)
        canvas.drawLine(face.left + 8f * dp, face.top + 1f * dp, face.right - 8f * dp, face.top + 1f * dp, paint)

        // Small status LED
        paint.style = Paint.Style.FILL
        paint.color = ledColor
        canvas.drawCircle(face.left + 10f * dp, face.top + 10f * dp, 2.3f * dp, paint)

        // Stencil button text
        textPaint.textSize = 10.5f * dp
        textPaint.color = if (pressedDown) Color.parseColor("#ECD27E") else Color.parseColor("#ECE8D2")
        canvas.drawText(label, w / 2f, face.centerY() + 4.5f * dp, textPaint)
    }
}

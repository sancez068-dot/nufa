package dev.xnux.edgepress

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.view.View
import android.view.animation.PathInterpolator
import kotlin.math.max

class EdgeButtonView(context: Context) : View(context) {
    private val density = resources.displayMetrics.density
    private var progress = 0f
    private var half = 0
    private var pressed = false
    private var demo = false
    private var animator: ValueAnimator? = null
    private var finishAction: (() -> Unit)? = null

    private val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(1.1f)
        color = 0xFF9DAABD.toInt()
    }
    private val shinePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF000000.toInt()
        setShadowLayer(dp(8f), -dp(5f), dp(2f), 0x99000000.toInt())
    }

    init {
        setLayerType(LAYER_TYPE_SOFTWARE, null)
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        isFocusable = false
        isClickable = false
    }

    fun show(whichHalf: Int, isPressed: Boolean, isDemo: Boolean) {
        half = whichHalf
        pressed = isPressed
        demo = isDemo
        finishAction = null
        animateProgress(1f, 250L)
    }

    override fun setPressed(value: Boolean) {
        pressed = value
        invalidate()
    }

    fun hide(onFinished: () -> Unit) {
        finishAction = onFinished
        animateProgress(0f, 210L)
    }

    private fun animateProgress(target: Float, duration: Long) {
        animator?.cancel()
        animator = ValueAnimator.ofFloat(progress, target).apply {
            this.duration = duration
            interpolator = PathInterpolator(0.18f, 0.88f, 0.24f, 1f)
            addUpdateListener {
                progress = it.animatedValue as Float
                invalidate()
            }
            addListener(object : android.animation.AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: android.animation.Animator) {
                    if (target == 0f) finishAction?.invoke()
                }
            })
            start()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val travel = dp(34f) * (1f - progress)
        val centerY = h / 2f
        val buttonHeight = if (demo) dp(58f) else dp(80f)
        val left = w - dp(25f) + travel
        val right = w + dp(12f) + travel
        val top = centerY - buttonHeight / 2f
        val bottom = centerY + buttonHeight / 2f
        val rect = RectF(left, top, right, bottom)
        val radius = dp(11f)

        canvas.drawRoundRect(rect, radius, radius, shadowPaint)

        bodyPaint.shader = LinearGradient(
            left, 0f, right, 0f,
            intArrayOf(0xFF18202B.toInt(), 0xFF7F8B9A.toInt(), 0xFF35404F.toInt(), 0xFF202936.toInt()),
            floatArrayOf(0f, 0.25f, 0.58f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(rect, radius, radius, bodyPaint)
        bodyPaint.shader = null
        canvas.drawRoundRect(rect, radius, radius, outlinePaint)

        // Narrow reflective strip gives the button a machined-metal edge.
        shinePaint.color = 0x99E3ECF7.toInt()
        shinePaint.strokeWidth = dp(1.2f)
        shinePaint.strokeCap = Paint.Cap.ROUND
        canvas.drawLine(left + dp(5f), top + dp(12f), left + dp(5f), bottom - dp(12f), shinePaint)

        if (!demo) {
            val dividerY = centerY
            val divider = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0x77323D4B.toInt()
                strokeWidth = dp(1.2f)
            }
            canvas.drawLine(left + dp(5f), dividerY, right - dp(5f), dividerY, divider)

            val selectedTop = half > 0
            val selectedBottom = half < 0
            if (selectedTop || selectedBottom) {
                val accentTop = if (selectedTop) top + dp(7f) else centerY + dp(3f)
                val accentBottom = if (selectedTop) centerY - dp(3f) else bottom - dp(7f)
                val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (pressed) 0xFFEAF3FF.toInt() else 0xFF9ABDF4.toInt()
                    alpha = if (pressed) 210 else 125
                    strokeWidth = dp(if (pressed) 2.4f else 1.7f)
                    strokeCap = Paint.Cap.ROUND
                }
                canvas.drawLine(left + dp(10f), accentTop, left + dp(10f), accentBottom, glow)
            }
        } else {
            accentPaint.color = 0xFFBFD7FF.toInt()
            accentPaint.alpha = if (pressed) 220 else 130
            accentPaint.strokeWidth = dp(2f)
            accentPaint.strokeCap = Paint.Cap.ROUND
            canvas.drawLine(left + dp(10f), centerY - dp(12f), left + dp(10f), centerY + dp(12f), accentPaint)
        }

        // A subtle edge reflection stays visible while the button retracts.
        val reflection = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x447EBAFF.toInt()
            strokeWidth = dp(1f)
        }
        canvas.drawLine(left + dp(2f), top + dp(16f), left + dp(2f), bottom - dp(16f), reflection)
    }

    private fun dp(value: Float): Float = value * density
}

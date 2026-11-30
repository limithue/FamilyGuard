package com.limithue.familyguard.widget

import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.util.AttributeSet
import android.widget.FrameLayout

/**
 * 液态玻璃卡片容器。
 *
 * 背景在 onDraw 里直接绘制（玻璃主体 + 上缘高光 + 底部内阴影 + 白亮描边），
 * 自身是普通 FrameLayout，padding/测量正常，子内容（文字/图标）正常排布不被裁切。
 *
 * 磨砂浓度通过 [setFrostLevel]（0~100）控制：通透=更透明，磨砂=乳白雾面。
 */
class GlassCardView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()

    private var cornerRadiusPx = dp(20f)
    private var frostLevel = 50

    init {
        setWillNotDraw(false)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        val r = cornerRadiusPx.toFloat()
        path.reset()
        path.addRoundRect(0f, 0f, w, h, r, r, Path.Direction.CW)

        paint.style = Paint.Style.FILL
        paint.shader = null

        // 玻璃主体：白色雾面，透明度随磨砂浓度（基线保证文字可读）
        val bodyAlpha = 0x66 + (frostLevel * 0x80 / 100)
        paint.color = (bodyAlpha shl 24) or 0xFFFFFF
        canvas.drawPath(path, paint)

        // 上缘定向高光
        canvas.save()
        canvas.clipPath(path)
        paint.shader = LinearGradient(
            0f, 0f, 0f, r * 2.4f,
            0xB3FFFFFF.toInt(), 0x00FFFFFF.toInt(),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, r * 2.4f, paint)
        paint.shader = null
        canvas.restore()

        // 底部内阴影
        canvas.save()
        canvas.clipPath(path)
        paint.shader = LinearGradient(
            0f, h - r * 2.0f, 0f, h,
            0x00FFFFFF.toInt(), 0x20FFFFFF.toInt(),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, h - r * 2.0f, w, h, paint)
        paint.shader = null
        canvas.restore()

        // 描边
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = dp(1f).toFloat()
        paint.color = 0x99FFFFFF.toInt()
        canvas.drawPath(path, paint)
    }

    /** 设置磨砂浓度 0~100。 */
    fun setFrostLevel(level: Int) {
        frostLevel = level.coerceIn(0, 100)
        invalidate()
    }

    private fun dp(v: Float): Int = (v * resources.displayMetrics.density).toInt()
}

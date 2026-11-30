package com.limithue.familyguard.widget

import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import android.widget.FrameLayout
import com.limithue.familyguard.R

/**
 * 液态玻璃卡片容器（真·实时背景模糊版）。
 *
 * 层级（自下而上）：
 *   1. blurView：RealtimeBlurView，透出被模糊的壁纸（iPhone 液态玻璃的核心）
 *   2. XML 子内容（文字/图标），盖在 blurView 上，清晰不模糊
 *   3. overlayView：玻璃高光/描边，画在最顶层，且不拦截点击
 *
 * 磨砂浓度通过 [setFrostLevel]（0~100）控制模糊半径：通透=小模糊，磨砂=大模糊。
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

    private val blurView = RealtimeBlurView(context)
    private lateinit var overlayView: View

    init {
        setWillNotDraw(false)

        // 1. 底层：实时模糊壁纸
        addView(blurView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        // 2. 内容子 view 在 XML 里添加（blurView 之上）
        // 3. 顶层高光，post 到最上层
        overlayView = object : View(context) {
            override fun onDraw(canvas: Canvas) {
                drawGlassOverlay(canvas)
            }
        }
        overlayView.isClickable = false
        overlayView.isFocusable = false
        addView(overlayView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        setFrostLevel(50)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        blurView.findAndSetSource(R.id.wallpaper)
    }

    private fun drawGlassOverlay(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val r = cornerRadiusPx.toFloat()
        path.reset()
        path.addRoundRect(0f, 0f, w, h, r, r, Path.Direction.CW)

        paint.style = Paint.Style.FILL
        paint.shader = null

        // 玻璃主体：薄雾面（随磨砂浓度略微增强），保证文字可读
        val bodyAlpha = 0x24 + (frostLevel * 0x44 / 100)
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

        // 描边：白亮内缘
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = dp(1f).toFloat()
        paint.color = 0xA6FFFFFF.toInt()
        canvas.drawPath(path, paint)
    }

    /** 设置磨砂浓度 0~100，实时改模糊半径。 */
    fun setFrostLevel(level: Int) {
        frostLevel = level.coerceIn(0, 100)
        val radius = frostLevel / 100f * 20f * resources.displayMetrics.density
        blurView.setBlurRadius(radius)
        overlayView.invalidate()
    }

    private fun dp(v: Float): Int = (v * resources.displayMetrics.density).toInt()
}

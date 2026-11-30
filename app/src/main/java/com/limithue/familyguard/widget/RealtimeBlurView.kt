package com.limithue.familyguard.widget

import android.content.Context
import android.graphics.Canvas
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import android.view.View
import android.view.ViewTreeObserver

/**
 * 实时背景模糊 View。
 *
 * 核心原理：onDraw 时把「自己背后」的壁纸背景 drawable 平移到本 view 坐标系画出来，
 * 再对自身应用 RenderEffect 高斯模糊 —— 视觉上就等于「透出被模糊的壁纸」。
 *
 * 这就是 iPhone 液态玻璃的核心：玻璃透出的不是纯色，而是背后壁纸被模糊后的影像。
 * 卡片滚动/位置变化时自动重新绘制对应区域，磨砂滑块实时改模糊半径。
 *
 * API < 31 降级为不模糊（仍透出壁纸）。
 */
class RealtimeBlurView(context: Context) : View(context) {

    /** 作为模糊源的壁纸 View（通常是根布局里的 wallpaper）。 */
    private var sourceView: View? = null

    private val selfLoc = IntArray(2)
    private val srcLoc = IntArray(2)

    init {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            setLayerType(LAYER_TYPE_HARDWARE, null)
        }
    }

    fun setSource(view: View) {
        sourceView = view
        invalidate()
    }

    /** 主动向上查找根布局里的壁纸 View（懒加载，兼容 RecyclerView 复用）。 */
    fun findAndSetSource(wallpaperId: Int) {
        if (sourceView != null) return
        val root = rootView ?: return
        val src = root.findViewById<View>(wallpaperId)
        if (src != null) setSource(src)
    }

    /** 设置模糊半径（像素）。0 = 通透（不模糊），越大越磨砂。 */
    fun setBlurRadius(radius: Float) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            setLayerType(LAYER_TYPE_HARDWARE, null)
            setRenderEffect(
                if (radius > 0f)
                    RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP)
                else null
            )
        }
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val src = sourceView
        val bg = src?.background
        if (src == null || bg == null) {
            // 兜底：找不到壁纸源时画半透明白，保证卡片可读
            canvas.drawColor(0x40FFFFFF)
            return
        }

        // 计算本 view 与壁纸源在窗口中的位置差，把壁纸平移对齐后画出对应区域
        getLocationInWindow(selfLoc)
        src.getLocationInWindow(srcLoc)

        // 壁纸 drawable 的 bounds 设为壁纸源自身尺寸，保证按比例正确绘制
        val srcW = src.width.coerceAtLeast(1)
        val srcH = src.height.coerceAtLeast(1)
        bg.setBounds(0, 0, srcW, srcH)

        canvas.save()
        canvas.translate((srcLoc[0] - selfLoc[0]).toFloat(), (srcLoc[1] - selfLoc[1]).toFloat())
        bg.draw(canvas)
        canvas.restore()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        // 位置变化（滚动/布局）时重绘，保证透出的是当前背后的壁纸
        viewTreeObserver.addOnPreDrawListener(preDraw)
    }

    override fun onDetachedFromWindow() {
        viewTreeObserver.removeOnPreDrawListener(preDraw)
        super.onDetachedFromWindow()
    }

    private val preDraw = ViewTreeObserver.OnPreDrawListener {
        invalidate()
        true
    }
}

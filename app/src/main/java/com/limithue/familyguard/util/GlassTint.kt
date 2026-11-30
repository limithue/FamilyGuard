package com.limithue.familyguard.util

import android.view.View
import android.view.ViewGroup
import com.limithue.familyguard.widget.GlassCardView

/**
 * 将 Liquid Glass 浓度应用到所有标记 android:tag="glass" 的玻璃容器。
 *
 * 语义（通透 → 磨砂）：
 *   - GlassCardView：改玻璃主体的白雾浓度（0=通透，100=磨砂乳白）
 *   - 普通 view：改背景透明度（0=通透，100=乳白）
 */
object GlassTint {

    fun apply(root: View, level: Int) {
        applyToView(root, level.coerceIn(0, 100))
    }

    private fun applyToView(view: View, level: Int) {
        if (view is GlassCardView) {
            view.setFrostLevel(level)
        } else if (view.tag == "glass") {
            // 通透=低透明（壁纸透出），磨砂=高不透明（乳白）
            val alpha = (0x40 + (level * 0xBF / 100)).coerceIn(0x40, 0xFF)
            view.background?.mutate()?.alpha = alpha
        }
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) applyToView(view.getChildAt(i), level)
        }
    }
}

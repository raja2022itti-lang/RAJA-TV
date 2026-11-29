package com.raja.sadu

import android.animation.ObjectAnimator
import android.content.Context
import android.graphics.Rect
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout

/**
 * A horizontal row that scrolls to keep the focused card on screen. Used instead of HorizontalScrollView,
 * which starts at the wrong end in right-to-left layouts. The row is aligned to the start (right in Arabic),
 * so the first card is visible at once; moving focus slides the row smoothly.
 */
class HRow(c: Context, child: View) : FrameLayout(c) {
    private val tmp = Rect()
    private val pad = Ui.px(60)
    private var anim: ObjectAnimator? = null

    init {
        clipChildren = true
        clipToPadding = false
        isFocusable = false
        addView(child, LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.START or Gravity.TOP))
    }

    override fun measureChildWithMargins(child: View, wSpec: Int, wUsed: Int, hSpec: Int, hUsed: Int) {
        val lp = child.layoutParams as MarginLayoutParams
        val cw = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        val ch = getChildMeasureSpec(hSpec, paddingTop + paddingBottom + lp.topMargin + lp.bottomMargin + hUsed, lp.height)
        child.measure(cw, ch)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        // Never wider than the space given, however long the row is.
        if (MeasureSpec.getMode(widthMeasureSpec) != MeasureSpec.UNSPECIFIED) {
            setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), measuredHeight)
        }
    }

    override fun requestChildFocus(child: View?, focused: View?) {
        super.requestChildFocus(child, focused)
        if (focused == null) return
        tmp.set(0, 0, focused.width, focused.height)
        offsetDescendantRectToMyCoords(focused, tmp)
        // tmp is in content coordinates shifted by the current scroll; bring it inside [pad, width - pad].
        val left = tmp.left - scrollX
        val right = tmp.right - scrollX
        var target = scrollX
        if (right > width - pad) target += right - (width - pad)
        if (left < pad) target -= pad - left
        if (target != scrollX) {
            anim?.cancel()
            anim = ObjectAnimator.ofInt(this, "scrollX", scrollX, target).setDuration(220).also { it.start() }
        }
    }
}

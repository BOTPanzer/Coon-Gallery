package com.botpa.turbophotos.gallery.views.lists

import android.content.Context
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView

class GridHeaderLayoutManager(
    context: Context,
    spanCount: Int,
    private val isHeader: (position: Int) -> Boolean
) : GridLayoutManager(context, spanCount) {

    private var pendingOldBounds: MutableMap<Int, Pair<Int, Int>>? = null
    private var animateSpanChange: Boolean = false

    init {
        spanSizeLookup = object : SpanSizeLookup() {
            override fun getSpanSize(position: Int): Int {
                return if (isHeader(position)) this@GridHeaderLayoutManager.spanCount else 1
            }
        }
    }

    override fun supportsPredictiveItemAnimations(): Boolean = false

    override fun setSpanCount(spanCount: Int) {
        //Count didn't change -> Ignore
        if (spanCount == getSpanCount()) return

        //Snapshot current decorated positions before changing span count
        val bounds = HashMap<Int, Pair<Int, Int>>()
        for (i in 0 until childCount) {
            val child = getChildAt(i) ?: continue
            val pos = getPosition(child)
            if (pos != RecyclerView.NO_POSITION && !isHeader(pos)) {
                val left = (getDecoratedLeft(child) + child.translationX).toInt()
                val top = (getDecoratedTop(child) + child.translationY).toInt()
                bounds[pos] = left to top
            }
        }

        //Save snapshot and mark as needs animation
        pendingOldBounds = bounds
        animateSpanChange = true
        super.setSpanCount(spanCount)
    }

    override fun onLayoutCompleted(state: RecyclerView.State?) {
        super.onLayoutCompleted(state)

        //Check if needs animating
        val oldBounds = pendingOldBounds
        if (!animateSpanChange || oldBounds == null) return

        //Consume snapshot
        animateSpanChange = false
        pendingOldBounds = null

        //Get visible list items info
        val listTop = paddingTop
        val listBottom = height - paddingBottom

        //Animate children
        for (i in 0 until childCount) {
            //Get child
            val child = getChildAt(i) ?: continue

            //Cancel animations before repositioning
            child.animate().cancel()

            val pos = getPosition(child)
            val oldPos = if (pos != RecyclerView.NO_POSITION && !isHeader(pos)) oldBounds[pos] else null

            //Reset translation if the item is a header, newly added/visible, or wasn't tracked
            if (oldPos == null) {
                child.translationX = 0f
                child.translationY = 0f
                continue
            }

            val decLeft = getDecoratedLeft(child)
            val decTop = getDecoratedTop(child)
            val decBottom = getDecoratedBottom(child)

            //Skip items mostly outside the visible vertical bounds to avoid edge/scroll artifacts
            val isMostlyVisible = decBottom > listTop && decTop < listBottom
            if (!isMostlyVisible) {
                child.translationX = 0f
                child.translationY = 0f
                continue
            }

            val dx = (oldPos.first - decLeft).toFloat()
            val dy = (oldPos.second - decTop).toFloat()

            //Skip large vertical jumps
            if (kotlin.math.abs(dy) > height * 0.5f) {
                child.translationX = 0f
                child.translationY = 0f
                continue
            }

            //Animate view to its new slot
            if (dx != 0f || dy != 0f) {
                child.translationX = dx
                child.translationY = dy
                child.animate()
                    .translationX(0f)
                    .translationY(0f)
                    .setDuration(180L)
                    .start()
            } else {
                child.translationX = 0f
                child.translationY = 0f
            }
        }
    }

}
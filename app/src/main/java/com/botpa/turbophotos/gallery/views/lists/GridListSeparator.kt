package com.botpa.turbophotos.gallery.views.lists

import android.graphics.Rect
import android.view.View
import androidx.recyclerview.widget.RecyclerView
import com.botpa.turbophotos.util.Orion.dpToPx

class GridListSeparator(
    var spanCount: Int,
    private val gapSpace: Int,
    private val headerCount: Int = 0,
    private val sideSpace: Int = 0
) : RecyclerView.ItemDecoration() {

    override fun getItemOffsets(outRect: Rect, view: View, parent: RecyclerView, state: RecyclerView.State) {
        //Get density & gap size info
        val gapSize = gapSpace.dpToPx
        val outerGapSize = sideSpace.dpToPx

        //Get position (skip the header)
        val position = parent.getChildLayoutPosition(view)
        if (position == RecyclerView.NO_POSITION || position < headerCount) {
            outRect.set(0, 0, 0, 0)
            return
        }

        //Adjust position so the first grid item (pos 1) acts like index 0
        val adjPosition = position - headerCount
        val column = adjPosition % spanCount

        //Calculate column spacing
        var left = column * gapSize / spanCount
        var right = gapSize - (column + 1) * gapSize / spanCount

        //Add outer side padding to far edges
        if (column == 0) {
            left += outerGapSize
        }
        if (column == spanCount - 1) {
            right += outerGapSize
        }

        outRect.left = left
        outRect.right = right

        //Add top space if not in the first row
        if (adjPosition >= spanCount) {
            outRect.top = gapSize
        } else {
            outRect.top = 0
        }
    }

}
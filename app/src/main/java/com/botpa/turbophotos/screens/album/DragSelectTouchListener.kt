package com.botpa.turbophotos.screens.album

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import androidx.recyclerview.widget.RecyclerView
import com.botpa.turbophotos.util.Orion
import kotlin.math.max
import kotlin.math.min

class DragSelectTouchListener(
    private val context: Context,
    private val recyclerView: RecyclerView,
    private val startOffset: Int = 0,
    private val onSingleTap: ((position: Int) -> Unit)? = null,
    //Drag to select
    private val canDragToSelect: Boolean = true,
    private val onSelectRange: ((from: Int, to: Int, min: Int, max: Int) -> Unit)? = null,
    private val onDragSelectingChanged: ((isDragSelecting: Boolean) -> Unit)? = null,
    //Pinch
    private val canPinch: Boolean = true,
    private val onChangeSpanCount: ((delta: Int) -> Unit)? = null
) : RecyclerView.SimpleOnItemTouchListener() {

    //Touch
    private var lastX = 0f
    private var lastY = 0f
    private var isScrollbarTap = false

    //Drag selecting
    private var isDragSelecting = false
    private var startPosition = RecyclerView.NO_POSITION
    private var lastPosition = RecyclerView.NO_POSITION
    private var minPosition = RecyclerView.NO_POSITION
    private var maxPosition = RecyclerView.NO_POSITION

    //Automatic scrolling when touching the border
    private var maxScrollSpeed = 2000f  //Pixels per second
    private var currentScrollSpeed = 0  //Pixels per second
    private val scrollHandler = Handler(Looper.getMainLooper())
    private val autoScrollRunnable = object : Runnable {
        override fun run() {
            //Get delta based on screen refresh rate
            val delta = 1 / context.display.refreshRate

            //Check if should scroll
            if (currentScrollSpeed != 0) {
                //Scroll
                recyclerView.scrollBy(0, (currentScrollSpeed * delta).toInt())

                //Update selection with current touch position
                updateSelection()
            }

            //Continue loop
            scrollHandler.postDelayed(this, (delta * 1000).toLong())
        }
    }

    //Pinch
    private var hasZoomed = false
    private var isPinching = false
    private var accumulatedScale = 1f

    //Gestures
    private val gestureDetector = GestureDetector(recyclerView.context, object : GestureDetector.SimpleOnGestureListener() {

        override fun onLongPress(event: MotionEvent) {
            //Check if is scrollbar tap
            if (isScrollbarTap) return

            //Update touch info
            lastX = event.x
            lastY = event.y

            //Get hovered view position
            val pos = getHoveredViewPosition(lastX, lastY)
            if (pos < startOffset) return

            //Start drag selection
            setIsDragSelecting(true)

            //Reset positions
            startPosition = pos
            lastPosition = pos
            minPosition = pos
            maxPosition = pos

            //Select first item
            onSelectRange?.invoke(
                startPosition - startOffset,
                lastPosition - startOffset,
                minPosition - startOffset,
                maxPosition - startOffset
            )
        }

        override fun onSingleTapUp(event: MotionEvent): Boolean {
            //Update touch info
            lastX = event.x
            lastY = event.y

            //Get hovered view position
            val pos = getHoveredViewPosition(lastX, lastY)
            if (pos < startOffset) return true

            //Single tap
            onSingleTap?.invoke(pos - startOffset)
            return true
        }

    })

    private val scaleGestureDetector = ScaleGestureDetector(
        recyclerView.context,
        object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScaleBegin(detector: ScaleGestureDetector): Boolean {
                ///Ignore if drag selecting
                if (isDragSelecting) return false

                //Start pinching
                isPinching = true
                accumulatedScale = 1f
                return true
            }

            override fun onScale(detector: ScaleGestureDetector): Boolean {
                //Update scale
                accumulatedScale *= detector.scaleFactor

                //Check size to zoom
                if (!hasZoomed) {
                    if (accumulatedScale < 0.9f) {
                        //Pinch in -> Show more items
                        onChangeSpanCount?.invoke(+1)
                        accumulatedScale = 1f
                        hasZoomed = true
                    } else if (accumulatedScale > 1.3f) {
                        //Pinch out -> Show less items
                        onChangeSpanCount?.invoke(-1)
                        accumulatedScale = 1f
                        hasZoomed = true
                    }
                }
                return true
            }

            override fun onScaleEnd(detector: ScaleGestureDetector) {
                //Stop pinching
                hasZoomed = false
                isPinching = false
                accumulatedScale = 1f
            }
        }
    )

    override fun onInterceptTouchEvent(recyclerView: RecyclerView, event: MotionEvent): Boolean {
        //Save if touching scrollbar
        isScrollbarTap = isTouchOnScrollbar(event)

        //Detect scale gestures when not drag-selecting
        if (!isDragSelecting && canPinch) {
            scaleGestureDetector.onTouchEvent(event)
        }

        //Handle single-finger gestures when not pinching
        if (isPinching) {
            return true
        } else if (canDragToSelect) {
            gestureDetector.onTouchEvent(event)
        }

        //Check if drag selecting
        if (isDragSelecting) {
            //Drag selecting -> Steal all events until the finger is lifted
            if (event.action == MotionEvent.ACTION_UP || event.action == MotionEvent.ACTION_CANCEL) {
                //Stop touching -> Stop drag selecting
                setIsDragSelecting(false)
            }
            return true
        }
        return false
    }

    override fun onTouchEvent(reciclerView: RecyclerView, event: MotionEvent) {
        //Check if pinching
        if (isPinching) {
            scaleGestureDetector.onTouchEvent(event)
            if (event.actionMasked == MotionEvent.ACTION_UP || event.actionMasked == MotionEvent.ACTION_CANCEL) {
                isPinching = false
                accumulatedScale = 1f
            }
            return
        }

        //Check if drag selecting
        if (isDragSelecting) {
            when (event.action) {
                MotionEvent.ACTION_MOVE -> {
                    //Update touch info
                    lastX = event.x
                    lastY = event.y

                    //Scroll if touching borders
                    updateScrollSpeed(lastY)

                    //Update selection with current touch position
                    updateSelection()
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    setIsDragSelecting(false)
                }
            }
        }
    }

    //Helpers
    private fun setIsDragSelecting(newIsDragSelecting: Boolean) {
        //Toggle selecting
        isDragSelecting = newIsDragSelecting

        //Toggle autoscroll when dragging on a border
        if (isDragSelecting) {
            scrollHandler.post(autoScrollRunnable)
        } else {
            currentScrollSpeed = 0
            scrollHandler.removeCallbacks(autoScrollRunnable)
        }

        //Notify selecting changed
        onDragSelectingChanged?.invoke(isDragSelecting)
    }

    private fun updateSelection() {
        //Get hovered view position
        val pos = getHoveredViewPosition(lastX, lastY)
        if (pos < startOffset || pos == lastPosition) return

        //Update positions
        lastPosition = pos
        minPosition = min(minPosition, pos)
        maxPosition = max(maxPosition, pos)

        //Select range
        onSelectRange?.invoke(
            startPosition - startOffset,
            lastPosition - startOffset,
            minPosition - startOffset,
            maxPosition - startOffset
        )
    }

    private fun updateScrollSpeed(y: Float) {
        //Get info
        val height = recyclerView.height
        val scrollAreaHeight = height / 5

        //Check scroll
        if (y < scrollAreaHeight) {
            //Calculate percentage towards top
            val percent = (scrollAreaHeight - y) / scrollAreaHeight

            //Calculate scroll speed
            currentScrollSpeed = Orion.lerp(0f, -maxScrollSpeed, percent).toInt()
        } else if (y > height - scrollAreaHeight) {
            //Calculate percentage towards bot
            val percent = (y - height + scrollAreaHeight) / scrollAreaHeight

            //Calculate scroll speed
            currentScrollSpeed = Orion.lerp(0f, maxScrollSpeed, percent).toInt()
        } else {
            //Reset scroll speed
            currentScrollSpeed = 0
        }
    }

    private fun isTouchOnScrollbar(event: MotionEvent): Boolean {
        val touchTargetWidth = (48 * context.resources.displayMetrics.density).toInt() //48dp is the standard accessible touch target size
        val viewWidth = recyclerView.width

        return if (recyclerView.layoutDirection == android.view.View.LAYOUT_DIRECTION_RTL) {
            event.x <= touchTargetWidth
        } else {
            event.x >= viewWidth - touchTargetWidth
        }
    }

    private fun getHoveredViewPosition(x: Float, y: Float): Int {
        //Get hovered view
        val view = recyclerView.findChildViewUnder(lastX, lastY) ?: return -1

        //Get view position
        return recyclerView.getChildAdapterPosition(view)
    }

}
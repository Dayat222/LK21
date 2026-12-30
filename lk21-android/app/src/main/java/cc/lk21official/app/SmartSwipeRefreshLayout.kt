package cc.lk21official.app

import android.content.Context
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.ViewConfiguration
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import kotlin.math.abs

class SmartSwipeRefreshLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : SwipeRefreshLayout(context, attrs) {

    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private var startX = 0f
    private var startY = 0f
    private var declined = false

    override fun onInterceptTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                startX = event.x
                startY = event.y
                declined = false
            }
            MotionEvent.ACTION_MOVE -> {
                if (declined) return false
                val dx = abs(event.x - startX)
                val dy = event.y - startY
                if (dx > touchSlop && dx > abs(dy) * 0.8f) {
                    declined = true
                    return false
                }
                if (dy < -touchSlop) {
                    declined = true
                    return false
                }
                if (dy < touchSlop * 2) {
                    return false
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                declined = false
            }
        }
        return super.onInterceptTouchEvent(event)
    }
}

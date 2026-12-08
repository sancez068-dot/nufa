package dev.xnux.edgepress

import android.accessibilityservice.AccessibilityService
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager

class EdgeButtonService : AccessibilityService() {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var windowManager: WindowManager? = null
    private var edgeView: EdgeButtonView? = null
    private var windowParams: WindowManager.LayoutParams? = null
    private var hideTask: Runnable? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        serviceInfo = serviceInfo.apply {
            flags = flags or android.accessibilityservice.AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS
        }
        instance = this
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        val half = when (event.keyCode) {
            KeyEvent.KEYCODE_VOLUME_UP -> 1
            KeyEvent.KEYCODE_VOLUME_DOWN -> -1
            else -> return false
        }

        when (event.action) {
            KeyEvent.ACTION_DOWN -> {
                if (event.repeatCount == 0) showButton(half, pressed = true, demo = false)
            }
            KeyEvent.ACTION_UP -> {
                releaseButton()
            }
        }
        // Do not consume the event: Android's normal volume behaviour remains intact.
        return false
    }

    override fun onAccessibilityEvent(event: android.view.accessibility.AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    private fun showButton(half: Int, pressed: Boolean, demo: Boolean) {
        mainHandler.post {
            val wm = windowManager ?: return@post
            var view = edgeView
            if (view == null) {
                view = EdgeButtonView(this)
                edgeView = view
                val params = WindowManager.LayoutParams(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    dp(if (demo) 92 else 100),
                    WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                    PixelFormat.TRANSLUCENT
                ).apply {
                    gravity = Gravity.TOP or Gravity.START
                    x = 0
                    y = (resources.displayMetrics.heightPixels * if (demo) 0.48f else 0.34f).toInt()
                }
                windowParams = params
                try {
                    wm.addView(view, params)
                } catch (_: Exception) {
                    edgeView = null
                    windowParams = null
                    return@post
                }
            } else {
                windowParams?.let { params ->
                    params.y = (resources.displayMetrics.heightPixels * if (demo) 0.48f else 0.34f).toInt()
                    try {
                        wm.updateViewLayout(view, params)
                    } catch (_: Exception) {
                        removeOverlay()
                        return@post
                    }
                }
            }

            hideTask?.let(mainHandler::removeCallbacks)
            view.show(half, pressed, demo)
            if (pressed) {
                val safetyHide = Runnable { hideButton() }
                hideTask = safetyHide
                mainHandler.postDelayed(safetyHide, 1800L)
            } else {
                scheduleHide(500L)
            }
        }
    }

    private fun releaseButton() {
        mainHandler.post {
            edgeView?.setPressed(false)
            scheduleHide(430L)
        }
    }

    private fun scheduleHide(delay: Long) {
        hideTask?.let(mainHandler::removeCallbacks)
        val task = Runnable { hideButton() }
        hideTask = task
        mainHandler.postDelayed(task, delay)
    }

    private fun hideButton() {
        val view = edgeView ?: return
        view.hide {
            removeOverlay()
        }
    }

    private fun removeOverlay() {
        val view = edgeView ?: return
        try {
            windowManager?.removeView(view)
        } catch (_: Exception) {
            // The accessibility window can be removed by the system when the service stops.
        }
        edgeView = null
        windowParams = null
        hideTask = null
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        mainHandler.removeCallbacksAndMessages(null)
        removeOverlay()
        if (instance === this) instance = null
        return super.onUnbind(intent)
    }

    companion object {
        @Volatile
        private var instance: EdgeButtonService? = null

        fun showDemo() {
            instance?.showButton(0, pressed = true, demo = true)
            instance?.mainHandler?.postDelayed({ instance?.releaseButton() }, 260L)
        }
    }
}

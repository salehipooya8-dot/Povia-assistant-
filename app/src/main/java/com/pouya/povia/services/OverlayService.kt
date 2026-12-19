package com.pouya.povia.services

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.WindowManager
import com.pouya.povia.MainActivity
import com.pouya.povia.PoviaApp
import com.pouya.povia.data.AssistantState
import com.pouya.povia.utils.PermissionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.hypot

/**
 * Draggable floating bubble. Tap: opens POVIA and starts listening.
 * Long press: starts listening in place through the foreground service (best effort, device dependent).
 */
class OverlayService : Service() {

    private lateinit var wm: WindowManager
    private var bubble: BubbleView? = null
    private val handler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (bubble == null) addBubble()
        return START_STICKY
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun addBubble() {
        wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val size = dp(64)
        val lp = WindowManager.LayoutParams(
            size, size,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.LEFT
            x = dp(12)
            y = dp(220)
        }
        val view = BubbleView(this)
        attachTouch(view, lp)
        try {
            wm.addView(view, lp)
        } catch (e: Exception) {
            stopSelf()
            return
        }
        bubble = view
        ServiceState.bubble.value = true
        scope.launch {
            (application as PoviaApp).controller.ui.collect {
                bubble?.listening = it.state == AssistantState.LISTENING
            }
        }
    }

    private fun attachTouch(view: BubbleView, lp: WindowManager.LayoutParams) {
        val slop = ViewConfiguration.get(this).scaledTouchSlop
        var startX = 0
        var startY = 0
        var touchX = 0f
        var touchY = 0f
        var moved = false
        var longFired = false
        val longRunnable = Runnable {
            longFired = true
            onLongPress()
        }
        view.setOnTouchListener { v, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = lp.x
                    startY = lp.y
                    touchX = e.rawX
                    touchY = e.rawY
                    moved = false
                    longFired = false
                    handler.postDelayed(longRunnable, ViewConfiguration.getLongPressTimeout().toLong())
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = e.rawX - touchX
                    val dy = e.rawY - touchY
                    if (!moved && hypot(dx, dy) > slop) {
                        moved = true
                        handler.removeCallbacks(longRunnable)
                    }
                    if (moved) {
                        val dm = resources.displayMetrics
                        lp.x = (startX + dx).toInt().coerceIn(0, dm.widthPixels - lp.width)
                        lp.y = (startY + dy).toInt().coerceIn(0, dm.heightPixels - lp.height)
                        try {
                            wm.updateViewLayout(view, lp)
                        } catch (ex: Exception) {
                            // view already removed
                        }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    handler.removeCallbacks(longRunnable)
                    if (!moved && !longFired) {
                        v.performClick()
                        onTap()
                    }
                    true
                }
                MotionEvent.ACTION_CANCEL -> {
                    handler.removeCallbacks(longRunnable)
                    true
                }
                else -> false
            }
        }
    }

    private fun onTap() {
        val i = Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            .putExtra(MainActivity.EXTRA_AUTO_LISTEN, true)
        try {
            startActivity(i)
        } catch (e: Exception) {
            // blocked by the system; nothing else to do
        }
    }

    private fun onLongPress() {
        if (!PermissionManager.hasMic(this)) {
            onTap()
            return
        }
        try {
            VoiceService.listen(this)
        } catch (e: Exception) {
            onTap()
        }
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        scope.cancel()
        bubble?.let {
            try {
                wm.removeView(it)
            } catch (e: Exception) {
                // ignore
            }
        }
        bubble = null
        ServiceState.bubble.value = false
        super.onDestroy()
    }
}

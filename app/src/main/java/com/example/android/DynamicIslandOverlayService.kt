package com.example.android

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.provider.Settings
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.core.app.NotificationCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.MainActivity
import com.example.R
import com.example.ui.components.DynamicIslandPill
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class DynamicIslandOverlayService : Service() {

    private var windowManager: WindowManager? = null
    private var overlayView: ComposeView? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private val lifecycleOwner = OverlayLifecycleOwner()
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var batteryReceiver: ChargingBroadcastReceiver? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildForegroundNotification())

        if (!Settings.canDrawOverlays(this)) {
            Log.w(TAG, "SYSTEM_ALERT_WINDOW not granted; stopping overlay service")
            stopSelf()
            return
        }

        lifecycleOwner.performRestore()
        lifecycleOwner.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        lifecycleOwner.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleOwner.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)

        registerBatteryReceiver()
        attachOverlayWindow()
        observePositionUpdates()
        DynamicIslandStateHolder.setOverlayRunning(true)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        DynamicIslandStateHolder.setOverlayRunning(false)
        serviceScope.cancel()
        batteryReceiver?.let { runCatching { unregisterReceiver(it) } }
        batteryReceiver = null
        detachOverlayWindow()
        lifecycleOwner.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleOwner.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        lifecycleOwner.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun registerBatteryReceiver() {
        val receiver = ChargingBroadcastReceiver()
        batteryReceiver = receiver
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
            addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(receiver, filter, RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(receiver, filter)
        }
    }

    private fun attachOverlayWindow() {
        val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        windowManager = wm
        val config = DynamicIslandStateHolder.config.value

        val windowType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            dpToPx(config.horizontalOffsetDp.toFloat()),
            dpToPx(config.verticalOffsetDp.toFloat()),
            windowType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        }
        layoutParams = params

        val composeView = ComposeView(this).apply {
            setViewTreeLifecycleOwner(lifecycleOwner)
            setViewTreeSavedStateRegistryOwner(lifecycleOwner)
            setViewTreeViewModelStoreOwner(lifecycleOwner)
            setContent {
                val cfg by DynamicIslandStateHolder.config.collectAsState()
                val mode by DynamicIslandStateHolder.activeMode.collectAsState()
                val expanded by DynamicIslandStateHolder.expanded.collectAsState()
                val battery by DynamicIslandStateHolder.battery.collectAsState()
                val notification by DynamicIslandStateHolder.latestNotification.collectAsState()
                val media by DynamicIslandStateHolder.media.collectAsState()
                val mic by DynamicIslandStateHolder.mic.collectAsState()
                val liveActivity by DynamicIslandStateHolder.liveActivity.collectAsState()
                val cricket by DynamicIslandStateHolder.pinnedCricket.collectAsState()
                val football by DynamicIslandStateHolder.pinnedFootball.collectAsState()

                Box(modifier = Modifier.wrapContentSize(), contentAlignment = Alignment.TopCenter) {
                    DynamicIslandPill(
                        config = cfg,
                        mode = mode,
                        expanded = expanded,
                        battery = battery,
                        notification = notification,
                        media = media,
                        mic = mic,
                        liveActivity = liveActivity,
                        cricketMatch = cricket,
                        footballMatch = football,
                        onPillClick = { DynamicIslandStateHolder.toggleExpanded() },
                        onMediaPlayPause = { DynamicIslandStateHolder.toggleMediaPlayPause() },
                        onMediaNext = { DynamicIslandStateHolder.skipMediaNext() },
                        onMediaPrevious = { DynamicIslandStateHolder.skipMediaPrevious() }
                    )
                }
            }
        }
        overlayView = composeView
        runCatching {
            wm.addView(composeView, params)
        }.onFailure {
            Log.e(TAG, "Failed to add overlay view: ${it.message}", it)
            stopSelf()
        }
    }

    private fun observePositionUpdates() {
        serviceScope.launch {
            combine(
                DynamicIslandStateHolder.config,
                DynamicIslandStateHolder.expanded
            ) { config, _ -> config }.collect { config ->
                val view = overlayView ?: return@collect
                val params = layoutParams ?: return@collect
                val wm = windowManager ?: return@collect
                params.x = dpToPx(config.horizontalOffsetDp.toFloat())
                params.y = dpToPx(config.verticalOffsetDp.toFloat())
                runCatching {
                    if (view.isAttachedToWindow) {
                        wm.updateViewLayout(view, params)
                    }
                }
            }
        }
    }

    private fun detachOverlayWindow() {
        val view = overlayView ?: return
        runCatching {
            if (view.isAttachedToWindow) {
                windowManager?.removeViewImmediate(view)
            }
        }
        overlayView = null
        layoutParams = null
        windowManager = null
    }

    private fun dpToPx(dp: Float): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            dp,
            resources.displayMetrics
        ).toInt()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.overlay_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.overlay_channel_desc)
                setShowBadge(false)
            }
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildForegroundNotification(): Notification {
        val launchIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("NOW GLIDE Dynamic Island")
            .setContentText("Overlay active • Tap to customize")
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(pendingIntent)
            .build()
    }

    private class OverlayLifecycleOwner :
        LifecycleOwner, SavedStateRegistryOwner, ViewModelStoreOwner {
        private val registry = LifecycleRegistry(this)
        private val savedStateController = SavedStateRegistryController.create(this)
        private val store = ViewModelStore()

        override val lifecycle: Lifecycle get() = registry
        override val savedStateRegistry: SavedStateRegistry
            get() = savedStateController.savedStateRegistry
        override val viewModelStore: ViewModelStore get() = store

        fun performRestore() {
            savedStateController.performRestore(null)
        }

        fun handleLifecycleEvent(event: Lifecycle.Event) {
            registry.handleLifecycleEvent(event)
        }
    }

    companion object {
        private const val TAG = "NowGlideOverlaySvc"
        private const val CHANNEL_ID = "now_glide_overlay_channel"
        private const val NOTIFICATION_ID = 4201
    }
}

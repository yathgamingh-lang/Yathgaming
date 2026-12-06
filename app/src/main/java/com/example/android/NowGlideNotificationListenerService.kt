package com.example.android

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.example.domain.model.MediaPlaybackData
import com.example.domain.model.NotificationPreviewData

class NowGlideNotificationListenerService : NotificationListenerService() {

    private var mediaSessionManager: MediaSessionManager? = null
    private var activeController: MediaController? = null

    private val controllerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            publishCurrentMedia()
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            publishCurrentMedia()
        }
    }

    private val sessionsChangedListener =
        MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
            attachController(controllers?.firstOrNull())
        }

    override fun onListenerConnected() {
        super.onListenerConnected()
        try {
            val manager = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
            mediaSessionManager = manager
            val component = ComponentName(this, NowGlideNotificationListenerService::class.java)
            manager?.addOnActiveSessionsChangedListener(sessionsChangedListener, component)
            val currentSessions = manager?.getActiveSessions(component)
            attachController(currentSessions?.firstOrNull())
        } catch (e: SecurityException) {
            Log.w(TAG, "MediaSession access unavailable: ${e.message}")
        } catch (e: Exception) {
            Log.w(TAG, "Failed to bind MediaSessionManager: ${e.message}")
        }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        detachController()
        try {
            mediaSessionManager?.removeOnActiveSessionsChangedListener(sessionsChangedListener)
        } catch (_: Exception) {
        }
        DynamicIslandStateHolder.mediaTransportPlayPause = null
        DynamicIslandStateHolder.mediaTransportNext = null
        DynamicIslandStateHolder.mediaTransportPrevious = null
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        if (sbn.packageName == applicationContext.packageName) return
        if (sbn.isOngoing) return

        val extras = sbn.notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        if (title.isEmpty() && text.isEmpty()) return

        val appInfo = runCatching {
            packageManager.getApplicationInfo(sbn.packageName, 0)
        }.getOrNull()
        val appName = appInfo?.let {
            packageManager.getApplicationLabel(it).toString()
        } ?: sbn.packageName
        val appIconBitmap = appInfo?.let {
            runCatching { drawableToSmallBitmap(packageManager.getApplicationIcon(it)) }.getOrNull()
        }

        DynamicIslandStateHolder.postNotification(
            NotificationPreviewData(
                id = sbn.key ?: "${sbn.packageName}_${sbn.postTime}",
                packageName = sbn.packageName,
                appName = appName,
                title = title.ifEmpty { appName },
                text = text.ifEmpty { "New notification" },
                timestampMs = sbn.postTime,
                appIconBitmap = appIconBitmap
            )
        )
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        sbn ?: return
        val current = DynamicIslandStateHolder.latestNotification.value
        val key = sbn.key ?: "${sbn.packageName}_${sbn.postTime}"
        if (current != null && current.id == key) {
            DynamicIslandStateHolder.clearNotification()
        }
    }

    private fun attachController(controller: MediaController?) {
        detachController()
        activeController = controller
        if (controller != null) {
            controller.registerCallback(controllerCallback)
            DynamicIslandStateHolder.mediaTransportPlayPause = {
                val state = controller.playbackState?.state
                if (state == PlaybackState.STATE_PLAYING) {
                    controller.transportControls.pause()
                } else {
                    controller.transportControls.play()
                }
            }
            DynamicIslandStateHolder.mediaTransportNext = {
                controller.transportControls.skipToNext()
            }
            DynamicIslandStateHolder.mediaTransportPrevious = {
                controller.transportControls.skipToPrevious()
            }
        }
        publishCurrentMedia()
    }

    private fun detachController() {
        activeController?.unregisterCallback(controllerCallback)
        activeController = null
    }

    private fun publishCurrentMedia() {
        val controller = activeController
        if (controller == null) {
            DynamicIslandStateHolder.updateMedia(MediaPlaybackData(hasActiveSession = false))
            return
        }
        val meta = controller.metadata
        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() }
            ?: "Playing Media"
        val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)?.takeIf { it.isNotBlank() }
            ?: controller.packageName
        val appLabel = runCatching {
            val ai = packageManager.getApplicationInfo(controller.packageName, 0)
            packageManager.getApplicationLabel(ai).toString()
        }.getOrDefault(controller.packageName)
        val playing = controller.playbackState?.state == PlaybackState.STATE_PLAYING

        DynamicIslandStateHolder.updateMedia(
            MediaPlaybackData(
                title = title,
                artist = artist,
                appName = appLabel,
                playing = playing,
                hasActiveSession = true
            )
        )
    }

    private fun drawableToSmallBitmap(drawable: Drawable): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return Bitmap.createScaledBitmap(drawable.bitmap, 64, 64, true)
        }
        val bitmap = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }

    companion object {
        private const val TAG = "NowGlideNotifSvc"
    }
}

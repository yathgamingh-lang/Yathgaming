package com.example.android

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioRecordingConfiguration
import android.media.MediaRecorder
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.domain.model.MicStatusData
import com.example.domain.model.PermissionStatusState
import com.example.domain.model.QuickPanelTelemetry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

class SystemControlManager(context: Context) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val cameraManager = appContext.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val powerManager = appContext.getSystemService(Context.POWER_SERVICE) as PowerManager

    private var torchCameraId: String? = null
    private var torchEnabled = false
    private var micJob: Job? = null
    private var audioRecord: AudioRecord? = null

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == torchCameraId) {
                torchEnabled = enabled
                DynamicIslandStateHolder.updateQuickPanel { it.copy(flashlightOn = enabled) }
            }
        }
    }

    private val recordingCallback = object : AudioManager.AudioRecordingCallback() {
        override fun onRecordingConfigChanged(configs: MutableList<AudioRecordingConfiguration>?) {
            val activeCount = configs?.size ?: 0
            if (micJob == null) {
                DynamicIslandStateHolder.updateMic(
                    MicStatusData(
                        active = activeCount > 0,
                        sourceLabel = if (activeCount > 0) "System Mic Active" else "Idle",
                        amplitudeLevel = if (activeCount > 0) 0.55f else 0f,
                        monitoringEnabled = true
                    )
                )
            }
        }
    }

    init {
        torchCameraId = findFlashCameraId()
        runCatching {
            cameraManager.registerTorchCallback(torchCallback, Handler(Looper.getMainLooper()))
            audioManager.registerAudioRecordingCallback(
                recordingCallback,
                Handler(Looper.getMainLooper())
            )
        }
        refreshTelemetry()
    }

    fun release() {
        stopMicVisualizer()
        runCatching {
            cameraManager.unregisterTorchCallback(torchCallback)
            audioManager.unregisterAudioRecordingCallback(recordingCallback)
        }
    }

    fun readPermissionStatus(): PermissionStatusState {
        val overlay = Settings.canDrawOverlays(appContext)
        val notifListener = NotificationManagerCompat.getEnabledListenerPackages(appContext)
            .contains(appContext.packageName)
        val postNotif = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(appContext).areNotificationsEnabled()
        }
        val recordAudio = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        val writeSettings = Settings.System.canWrite(appContext)
        val ignoringBattery = powerManager.isIgnoringBatteryOptimizations(appContext.packageName)

        return PermissionStatusState(
            overlayGranted = overlay,
            notificationListenerGranted = notifListener,
            postNotificationsGranted = postNotif,
            recordAudioGranted = recordAudio,
            writeSettingsGranted = writeSettings,
            ignoringBatteryOptimizations = ignoringBattery
        )
    }

    fun refreshTelemetry() {
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val curVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val volPct = ((curVol * 100f) / maxVol).toInt().coerceIn(0, 100)

        val canWrite = Settings.System.canWrite(appContext)
        val rawBrightness = runCatching {
            Settings.System.getInt(appContext.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 160)
        }.getOrDefault(160)
        val brightnessPct = ((rawBrightness * 100f) / 255f).toInt().coerceIn(5, 100)

        val activeNet = connectivityManager.activeNetwork
        val caps = connectivityManager.getNetworkCapabilities(activeNet)
        val wifiConnected = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        val wifiLabel = when {
            wifiConnected -> "Wi-Fi Connected"
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true -> "Cellular Data"
            else -> "Offline"
        }

        val btEnabled = runCatching {
            val btMgr = appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            btMgr?.adapter?.isEnabled == true
        }.getOrDefault(false)

        DynamicIslandStateHolder.updateQuickPanel {
            it.copy(
                wifiConnected = wifiConnected,
                wifiLabel = wifiLabel,
                bluetoothEnabled = btEnabled,
                flashlightOn = torchEnabled,
                volumePercent = volPct,
                brightnessPercent = brightnessPct,
                canWriteBrightness = canWrite
            )
        }

        val battery = ChargingBroadcastReceiver.readCurrentBattery(appContext)
        DynamicIslandStateHolder.updateBattery(battery)
    }

    fun setMediaVolumePercent(percent: Int) {
        val clamped = percent.coerceIn(0, 100)
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val target = ((clamped / 100f) * maxVol).toInt().coerceIn(0, maxVol)
        runCatching {
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
            DynamicIslandStateHolder.updateQuickPanel { it.copy(volumePercent = clamped) }
        }
    }

    fun setBrightnessPercent(percent: Int): Boolean {
        if (!Settings.System.canWrite(appContext)) return false
        val clamped = percent.coerceIn(5, 100)
        val value = ((clamped / 100f) * 255f).toInt().coerceIn(10, 255)
        return runCatching {
            Settings.System.putInt(
                appContext.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            )
            Settings.System.putInt(
                appContext.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS,
                value
            )
            DynamicIslandStateHolder.updateQuickPanel { it.copy(brightnessPercent = clamped) }
            true
        }.getOrDefault(false)
    }

    fun toggleFlashlight(): Boolean {
        val cameraId = torchCameraId ?: return false
        return runCatching {
            val next = !torchEnabled
            cameraManager.setTorchMode(cameraId, next)
            torchEnabled = next
            DynamicIslandStateHolder.updateQuickPanel { it.copy(flashlightOn = next) }
            true
        }.getOrElse {
            Log.w(TAG, "Torch toggle failed: ${it.message}")
            false
        }
    }

    fun readClipboardPreview(): String? {
        val clipboard = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            ?: return null
        val clip = clipboard.primaryClip ?: return null
        if (clip.itemCount == 0) return null
        return clip.getItemAt(0).coerceToText(appContext)?.toString()?.take(120)
    }

    @SuppressLint("MissingPermission")
    fun startMicVisualizer(scope: CoroutineScope): Boolean {
        if (ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.RECORD_AUDIO
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        if (micJob != null) return true

        val sampleRate = 8000
        val bufferSize = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(1024)

        val recorder = runCatching {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSize
            )
        }.getOrNull() ?: return false

        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            return false
        }

        audioRecord = recorder
        recorder.startRecording()
        micJob = scope.launch(Dispatchers.Default) {
            val buffer = ShortArray(bufferSize / 2)
            try {
                while (isActive) {
                    val read = recorder.read(buffer, 0, buffer.size)
                    if (read > 0) {
                        var peak = 0
                        for (i in 0 until read) {
                            val amp = abs(buffer[i].toInt())
                            if (amp > peak) peak = amp
                        }
                        val normalized = (peak / 20000f).coerceIn(0.08f, 1f)
                        DynamicIslandStateHolder.updateMic(
                            MicStatusData(
                                active = true,
                                sourceLabel = "NOW GLIDE Mic Check",
                                amplitudeLevel = normalized,
                                monitoringEnabled = true
                            )
                        )
                    }
                }
            } finally {
                runCatching {
                    recorder.stop()
                    recorder.release()
                }
            }
        }
        return true
    }

    fun stopMicVisualizer() {
        micJob?.cancel()
        micJob = null
        runCatching {
            audioRecord?.stop()
            audioRecord?.release()
        }
        audioRecord = null
        DynamicIslandStateHolder.updateMic(MicStatusData(active = false, sourceLabel = "Idle", amplitudeLevel = 0f))
    }

    fun startOverlayService(): Boolean {
        if (!Settings.canDrawOverlays(appContext)) return false
        val intent = Intent(appContext, DynamicIslandOverlayService::class.java)
        return runCatching {
            ContextCompat.startForegroundService(appContext, intent)
            true
        }.getOrDefault(false)
    }

    fun stopOverlayService() {
        appContext.stopService(Intent(appContext, DynamicIslandOverlayService::class.java))
        DynamicIslandStateHolder.setOverlayRunning(false)
    }

    fun openOverlayPermissionSettings() {
        launchSettingsIntent(
            Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${appContext.packageName}")
            )
        )
    }

    fun openNotificationListenerSettings() {
        launchSettingsIntent(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
    }

    fun openWriteSettingsPermission() {
        launchSettingsIntent(
            Intent(
                Settings.ACTION_MANAGE_WRITE_SETTINGS,
                Uri.parse("package:${appContext.packageName}")
            )
        )
    }

    fun openWifiPanelOrSettings() {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
        } else {
            Intent(Settings.ACTION_WIFI_SETTINGS)
        }
        launchSettingsIntent(intent)
    }

    fun openBluetoothSettings() {
        launchSettingsIntent(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
    }

    fun openDisplaySettings() {
        launchSettingsIntent(Intent(Settings.ACTION_DISPLAY_SETTINGS))
    }

    fun openBatteryOptimizationSettings() {
        launchSettingsIntent(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
    }

    fun openAppDetailsSettings() {
        launchSettingsIntent(
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:${appContext.packageName}")
            )
        )
    }

    private fun launchSettingsIntent(intent: Intent) {
        runCatching {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            appContext.startActivity(intent)
        }.onFailure {
            Log.w(TAG, "Unable to launch settings intent: ${it.message}")
        }
    }

    private fun findFlashCameraId(): String? {
        return runCatching {
            cameraManager.cameraIdList.firstOrNull { id ->
                val chars = cameraManager.getCameraCharacteristics(id)
                chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        }.getOrNull()
    }

    companion object {
        private const val TAG = "SystemControlMgr"
    }
}

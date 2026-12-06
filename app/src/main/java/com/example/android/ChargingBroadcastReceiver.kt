package com.example.android

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.PowerManager
import com.example.domain.model.BatteryTelemetry

class ChargingBroadcastReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val isPowerSave = powerManager?.isPowerSaveMode == true

        when (action) {
            Intent.ACTION_BATTERY_CHANGED -> {
                val telemetry = extractTelemetry(intent, isPowerSave, System.currentTimeMillis())
                DynamicIslandStateHolder.updateBattery(telemetry)
            }
            Intent.ACTION_POWER_CONNECTED, Intent.ACTION_POWER_DISCONNECTED,
            PowerManager.ACTION_POWER_SAVE_MODE_CHANGED -> {
                val sticky = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                if (sticky != null) {
                    val telemetry = extractTelemetry(
                        sticky,
                        isPowerSave,
                        if (action == Intent.ACTION_POWER_CONNECTED) System.currentTimeMillis() else 0L
                    )
                    DynamicIslandStateHolder.updateBattery(telemetry)
                } else {
                    val current = DynamicIslandStateHolder.battery.value
                    DynamicIslandStateHolder.updateBattery(
                        current.copy(
                            charging = action == Intent.ACTION_POWER_CONNECTED,
                            powerSaveMode = isPowerSave,
                            justConnectedAtMs = if (action == Intent.ACTION_POWER_CONNECTED) {
                                System.currentTimeMillis()
                            } else {
                                current.justConnectedAtMs
                            }
                        )
                    )
                }
            }
        }
    }

    companion object {
        fun readCurrentBattery(context: Context): BatteryTelemetry {
            val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            val isPowerSave = powerManager?.isPowerSaveMode == true
            val sticky = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            return if (sticky != null) {
                extractTelemetry(sticky, isPowerSave, 0L)
            } else {
                BatteryTelemetry(powerSaveMode = isPowerSave)
            }
        }

        private fun extractTelemetry(
            intent: Intent,
            isPowerSave: Boolean,
            connectedAtMs: Long
        ): BatteryTelemetry {
            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
            val pct = if (level >= 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else 80
            val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
            val isFull = status == BatteryManager.BATTERY_STATUS_FULL
            val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
            val plugLabel = when (plugged) {
                BatteryManager.BATTERY_PLUGGED_AC -> "Fast AC"
                BatteryManager.BATTERY_PLUGGED_USB -> "USB"
                BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
                else -> "Battery"
            }
            val tempTenths = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 300)
            val voltageMv = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 4100)
            return BatteryTelemetry(
                levelPercent = pct,
                charging = isCharging,
                full = isFull,
                plugSource = plugLabel,
                temperatureCelsius = tempTenths / 10f,
                voltageMv = voltageMv,
                powerSaveMode = isPowerSave,
                justConnectedAtMs = connectedAtMs
            )
        }
    }
}

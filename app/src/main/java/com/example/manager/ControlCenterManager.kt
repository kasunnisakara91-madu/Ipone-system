package com.example.manager

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.os.BatteryManager
import android.os.Build
import android.provider.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class BatteryStatus(
    val levelPercent: Int = 100,
    val isCharging: Boolean = false,
    val statusText: String = "Charged"
)

class ControlCenterManager(private val context: Context) {

    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private var torchCameraId: String? = null
    private var torchCallback: CameraManager.TorchCallback? = null
    private var batteryReceiver: BroadcastReceiver? = null

    private val _torchAvailable = MutableStateFlow(false)
    val torchAvailable: StateFlow<Boolean> = _torchAvailable.asStateFlow()

    private val _isTorchOn = MutableStateFlow(false)
    val isTorchOn: StateFlow<Boolean> = _isTorchOn.asStateFlow()

    private val _batteryStatus = MutableStateFlow(BatteryStatus())
    val batteryStatus: StateFlow<BatteryStatus> = _batteryStatus.asStateFlow()

    private val _volumeFraction = MutableStateFlow(readVolumeFraction())
    val volumeFraction: StateFlow<Float> = _volumeFraction.asStateFlow()

    private val _windowBrightness = MutableStateFlow(0.75f)
    val windowBrightness: StateFlow<Float> = _windowBrightness.asStateFlow()

    init {
        discoverTorchCamera()
    }

    private fun discoverTorchCamera() {
        val cm = cameraManager ?: return
        runCatching {
            val ids = cm.cameraIdList
            for (id in ids) {
                val chars = cm.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val lensFacing = chars.get(CameraCharacteristics.LENS_FACING)
                if (hasFlash && lensFacing == CameraCharacteristics.LENS_FACING_BACK) {
                    torchCameraId = id
                    _torchAvailable.value = true
                    break
                }
            }
            if (torchCameraId == null) {
                for (id in ids) {
                    val hasFlash = cm.getCameraCharacteristics(id)
                        .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                    if (hasFlash) {
                        torchCameraId = id
                        _torchAvailable.value = true
                        break
                    }
                }
            }
        }
    }

    fun startObserving() {
        registerTorchCallback()
        registerBatteryReceiver()
        refreshVolume()
    }

    fun stopObserving() {
        torchCallback?.let { cb ->
            runCatching { cameraManager?.unregisterTorchCallback(cb) }
            torchCallback = null
        }
        batteryReceiver?.let { br ->
            runCatching { context.unregisterReceiver(br) }
            batteryReceiver = null
        }
    }

    private fun registerTorchCallback() {
        val cm = cameraManager ?: return
        if (torchCallback != null) return
        val callback = object : CameraManager.TorchCallback() {
            override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                if (cameraId == torchCameraId) {
                    _isTorchOn.value = enabled
                }
            }

            override fun onTorchModeUnavailable(cameraId: String) {
                if (cameraId == torchCameraId) {
                    _isTorchOn.value = false
                }
            }
        }
        torchCallback = callback
        runCatching { cm.registerTorchCallback(callback, null) }
    }

    private fun registerBatteryReceiver() {
        if (batteryReceiver != null) return
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                intent?.let { updateBatteryFromIntent(it) }
            }
        }
        batteryReceiver = receiver
        val sticky = context.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        sticky?.let { updateBatteryFromIntent(it) }
    }

    private fun updateBatteryFromIntent(intent: Intent) {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
        val percent = if (level >= 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else 100
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val statusLabel = when (status) {
            BatteryManager.BATTERY_STATUS_CHARGING -> "Charging"
            BatteryManager.BATTERY_STATUS_FULL -> "Full"
            else -> "Discharging"
        }
        _batteryStatus.value = BatteryStatus(percent, isCharging, statusLabel)
    }

    fun toggleTorch(): Boolean {
        val cm = cameraManager ?: return false
        val id = torchCameraId ?: return false
        val next = !_isTorchOn.value
        return runCatching {
            cm.setTorchMode(id, next)
            _isTorchOn.value = next
            true
        }.getOrDefault(false)
    }

    fun refreshVolume() {
        _volumeFraction.value = readVolumeFraction()
    }

    private fun readVolumeFraction(): Float {
        val am = audioManager ?: return 0.5f
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val current = am.getStreamVolume(AudioManager.STREAM_MUSIC)
        return (current.toFloat() / max.toFloat()).coerceIn(0f, 1f)
    }

    fun setVolumeFraction(fraction: Float) {
        val am = audioManager ?: return
        val clamped = fraction.coerceIn(0f, 1f)
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val target = (clamped * max).toInt().coerceIn(0, max)
        runCatching {
            am.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
            _volumeFraction.value = clamped
        }
    }

    fun setWindowBrightness(fraction: Float) {
        _windowBrightness.value = fraction.coerceIn(0.05f, 1f)
    }

    fun isAutoRotateEnabled(): Boolean {
        return runCatching {
            Settings.System.getInt(
                context.contentResolver,
                Settings.System.ACCELEROMETER_ROTATION,
                1
            ) == 1
        }.getOrDefault(true)
    }

    fun openWifiSettings() {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
        } else {
            Intent(Settings.ACTION_WIFI_SETTINGS)
        }
        launchSettingsIntent(intent, fallbackAction = Settings.ACTION_WIFI_SETTINGS)
    }

    fun openBluetoothSettings() {
        launchSettingsIntent(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
    }

    fun openAirplaneModeSettings() {
        launchSettingsIntent(Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS))
    }

    fun openDisplaySettings() {
        launchSettingsIntent(Intent(Settings.ACTION_DISPLAY_SETTINGS))
    }

    fun openSoundSettings() {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Intent(Settings.Panel.ACTION_VOLUME)
        } else {
            Intent(Settings.ACTION_SOUND_SETTINGS)
        }
        launchSettingsIntent(intent, fallbackAction = Settings.ACTION_SOUND_SETTINGS)
    }

    fun openSystemSettings() {
        launchSettingsIntent(Intent(Settings.ACTION_SETTINGS))
    }

    private fun launchSettingsIntent(intent: Intent, fallbackAction: String? = null) {
        val started = runCatching {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        }.getOrDefault(false)

        if (!started && fallbackAction != null) {
            runCatching {
                context.startActivity(
                    Intent(fallbackAction).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }
    }
}

package com.choom.app.playback

import android.media.AudioDeviceInfo
import android.media.AudioManager

object PlaybackPolicy {

    const val PREVIOUS_RESTART_THRESHOLD_MS = 3_000L

    /**
     * Pressing Previous beyond 3 seconds restarts the current track;
     * within the first 3 seconds navigates to the previous track.
     */
    fun shouldRestartCurrentTrack(positionMs: Long): Boolean =
        positionMs > PREVIOUS_RESTART_THRESHOLD_MS

    fun serializeTrackIds(trackIds: List<String>): String =
        trackIds.joinToString(separator = "\n")

    fun deserializeTrackIds(serialized: String): List<String> =
        serialized.split('\n').map { it.trim() }.filter { it.isNotEmpty() }

    fun resolveAudioOutputLabel(audioManager: AudioManager?): String {
        if (audioManager == null) return "Phone Speaker"
        val devices = runCatching {
            audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        }.getOrNull() ?: return "Phone Speaker"

        val hasBluetooth = devices.any {
            it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                it.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                it.type == AudioDeviceInfo.TYPE_BLE_SPEAKER
        }
        if (hasBluetooth) return "Bluetooth Audio"

        val hasUsb = devices.any {
            it.type == AudioDeviceInfo.TYPE_USB_DEVICE ||
                it.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
                it.type == AudioDeviceInfo.TYPE_USB_ACCESSORY
        }
        if (hasUsb) return "USB Audio Output"

        val hasWired = devices.any {
            it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES
        }
        if (hasWired) return "Wired Headphones"

        return "Phone Speaker"
    }

    fun resolveProfileRouteId(outputRouteLabel: String): String = when {
        outputRouteLabel.contains("Bluetooth", ignoreCase = true) -> "bluetooth"
        outputRouteLabel.contains("USB", ignoreCase = true) -> "usb"
        outputRouteLabel.contains("Headphone", ignoreCase = true) -> "headphones"
        else -> "speaker"
    }
}

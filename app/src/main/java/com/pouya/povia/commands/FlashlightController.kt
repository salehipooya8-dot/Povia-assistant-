package com.pouya.povia.commands

import android.content.Context
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Handler
import android.os.Looper

class FlashlightController(context: Context) {
    private val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    private val cameraId: String? = findTorchCamera()

    @Volatile
    var isOn: Boolean = false
        private set

    private val callback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == this@FlashlightController.cameraId) isOn = enabled
        }
    }

    init {
        try {
            cm.registerTorchCallback(callback, Handler(Looper.getMainLooper()))
        } catch (e: Exception) {
            // torch state tracking is optional
        }
    }

    val isSupported: Boolean get() = cameraId != null

    fun set(on: Boolean): Boolean {
        val id = cameraId ?: return false
        return try {
            cm.setTorchMode(id, on)
            true
        } catch (e: CameraAccessException) {
            false
        } catch (e: IllegalArgumentException) {
            false
        }
    }

    private fun findTorchCamera(): String? = try {
        cm.cameraIdList.firstOrNull { id ->
            val ch = cm.getCameraCharacteristics(id)
            ch.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                ch.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
        }
    } catch (e: Exception) {
        null
    }
}

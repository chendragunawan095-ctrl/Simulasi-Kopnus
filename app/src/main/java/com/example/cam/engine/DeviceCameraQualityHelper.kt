package com.example.cam.engine

import android.content.Context
import android.graphics.ImageFormat
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import com.example.cam.data.model.CameraQualityInfo
import com.example.cam.data.model.DeviceCameraCapabilities

/**
 * Inspects the physical device's Camera2 characteristics to detect the highest
 * supported JPEG output resolution for both back and front camera sensors.
 */
object DeviceCameraQualityHelper {

    fun queryCapabilities(context: Context): DeviceCameraCapabilities {
        return try {
            val manager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
                ?: return DeviceCameraCapabilities()

            var bestBack = CameraQualityInfo(facingLabel = "Belakang")
            var bestFront = CameraQualityInfo(facingLabel = "Depan")

            for (cameraId in manager.cameraIdList) {
                val chars = runCatching { manager.getCameraCharacteristics(cameraId) }.getOrNull()
                    ?: continue
                val facing = chars.get(CameraCharacteristics.LENS_FACING) ?: continue
                val map = chars.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP) ?: continue
                val sizes = map.getOutputSizes(ImageFormat.JPEG) ?: continue
                val largest = sizes.maxByOrNull { it.width.toLong() * it.height.toLong() } ?: continue

                when (facing) {
                    CameraCharacteristics.LENS_FACING_BACK -> {
                        if (largest.width.toLong() * largest.height.toLong() >
                            bestBack.maxWidth.toLong() * bestBack.maxHeight.toLong()
                        ) {
                            bestBack = CameraQualityInfo(largest.width, largest.height, "Belakang")
                        }
                    }
                    CameraCharacteristics.LENS_FACING_FRONT -> {
                        if (largest.width.toLong() * largest.height.toLong() >
                            bestFront.maxWidth.toLong() * bestFront.maxHeight.toLong()
                        ) {
                            bestFront = CameraQualityInfo(largest.width, largest.height, "Depan")
                        }
                    }
                }
            }

            DeviceCameraCapabilities(backMax = bestBack, frontMax = bestFront)
        } catch (_: Exception) {
            DeviceCameraCapabilities()
        }
    }

    /**
     * Caps max decoded edge conservatively based on available JVM heap so high-MP phones
     * save at maximum crisp resolution without risking OutOfMemoryError.
     */
    fun computeSafeMaxEdge(requestedEdge: Int): Int {
        val maxHeapMb = Runtime.getRuntime().maxMemory() / (1024L * 1024L)
        val heapCap = when {
            maxHeapMb >= 512L -> 4608
            maxHeapMb >= 384L -> 3840
            maxHeapMb >= 256L -> 2880
            else -> 2048
        }
        return requestedEdge.coerceAtMost(heapCap).coerceAtLeast(1280)
    }
}

package com.example.scanner

import android.graphics.ImageFormat
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.NotFoundException
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import java.util.EnumMap

/**
 * Pure offline CameraX ImageAnalysis analyzer using ZXing core.
 * Works on every Android device including environments without Google Play Services.
 */
class BarcodeAnalyzer(
    private val onBarcodeDetected: (String) -> Unit,
) : ImageAnalysis.Analyzer {

    private val reader = MultiFormatReader().apply {
        val hints = EnumMap<DecodeHintType, Any>(DecodeHintType::class.java).apply {
            put(
                DecodeHintType.POSSIBLE_FORMATS,
                listOf(
                    BarcodeFormat.EAN_13,
                    BarcodeFormat.EAN_8,
                    BarcodeFormat.UPC_A,
                    BarcodeFormat.UPC_E,
                    BarcodeFormat.CODE_128,
                    BarcodeFormat.QR_CODE,
                ),
            )
            put(DecodeHintType.TRY_HARDER, true)
        }
        setHints(hints)
    }

    private var lastDetectedValue: String? = null
    private var lastDetectedTime: Long = 0L

    override fun analyze(image: ImageProxy) {
        try {
            val format = image.format
            if (format != ImageFormat.YUV_420_888 &&
                format != ImageFormat.YUV_422_888 &&
                format != ImageFormat.YUV_444_888
            ) {
                return
            }
            val plane = image.planes[0]
            val buffer = plane.buffer
            val data = ByteArray(buffer.remaining())
            buffer.get(data)

            val width = image.width
            val height = image.height
            val dataWidth = plane.rowStride.coerceAtLeast(width)
            val safeHeight = (data.size / dataWidth).coerceAtMost(height).coerceAtLeast(1)
            val cropWidth = (width * 0.8f).toInt().coerceIn(1, dataWidth)
            val cropHeight = (safeHeight * 0.6f).toInt().coerceIn(1, safeHeight)
            val left = ((width - cropWidth) / 2).coerceIn(0, dataWidth - cropWidth)
            val top = ((safeHeight - cropHeight) / 2).coerceIn(0, safeHeight - cropHeight)

            val source = PlanarYUVLuminanceSource(
                data,
                dataWidth,
                safeHeight,
                left,
                top,
                cropWidth,
                cropHeight,
                false,
            )
            val bitmap = BinaryBitmap(HybridBinarizer(source))
            val result = reader.decodeWithState(bitmap)
            val rawText = result.text?.trim().orEmpty()
            if (rawText.isNotEmpty()) {
                val now = System.currentTimeMillis()
                if (rawText != lastDetectedValue || now - lastDetectedTime > 2500L) {
                    lastDetectedValue = rawText
                    lastDetectedTime = now
                    onBarcodeDetected(rawText)
                }
            }
        } catch (_: NotFoundException) {
            // No barcode in current frame — expected during live preview
        } catch (_: Throwable) {
            // Ignore malformed individual camera frames
        } finally {
            reader.reset()
            image.close()
        }
    }
}

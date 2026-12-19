package app.mypass

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.MultiFormatWriter
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import kotlin.math.max

object Barcode {
    data class Decoded(
        val text: String,
        val format: String,
    )

    val supportedFormats = listOf(
        "qr",
        "aztec",
        "pdf417",
        "datamatrix",
        "code128",
        "code39",
        "code93",
        "itf",
        "ean13",
        "ean8",
        "upca",
        "codabar",
    )

    private val linearFormats = setOf(
        "code128",
        "code39",
        "code93",
        "itf",
        "ean13",
        "ean8",
        "upca",
        "codabar",
    )

    fun isLinearFormat(format: String): Boolean = format in linearFormats

    fun formatLabel(format: String): String = when (format) {
        "pdf417" -> "PDF417"
        "aztec" -> "Aztec"
        "datamatrix" -> "Data Matrix"
        "code128" -> "Code 128"
        "code39" -> "Code 39"
        "code93" -> "Code 93"
        "itf" -> "ITF"
        "ean13" -> "EAN-13"
        "ean8" -> "EAN-8"
        "upca" -> "UPC-A"
        "codabar" -> "Codabar"
        else -> "QR"
    }

    fun decode(bitmap: Bitmap): Decoded? {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= 0 || height <= 0) {
            return null
        }

        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        val source = RGBLuminanceSource(width, height, pixels)
        val binary = BinaryBitmap(HybridBinarizer(source))
        val hints = mapOf(
            DecodeHintType.TRY_HARDER to true,
            DecodeHintType.POSSIBLE_FORMATS to listOf(
                BarcodeFormat.QR_CODE,
                BarcodeFormat.PDF_417,
                BarcodeFormat.AZTEC,
                BarcodeFormat.DATA_MATRIX,
                BarcodeFormat.CODE_128,
                BarcodeFormat.CODE_39,
                BarcodeFormat.CODE_93,
                BarcodeFormat.ITF,
                BarcodeFormat.EAN_13,
                BarcodeFormat.EAN_8,
                BarcodeFormat.UPC_A,
                BarcodeFormat.CODABAR,
            ),
        )
        val reader = MultiFormatReader().apply { setHints(hints) }
        val result = runCatching { reader.decodeWithState(binary) }.getOrNull() ?: return null
        return Decoded(
            text = result.text.orEmpty(),
            format = when (result.barcodeFormat) {
                BarcodeFormat.PDF_417 -> "pdf417"
                BarcodeFormat.AZTEC -> "aztec"
                BarcodeFormat.DATA_MATRIX -> "datamatrix"
                BarcodeFormat.CODE_128 -> "code128"
                BarcodeFormat.CODE_39 -> "code39"
                BarcodeFormat.CODE_93 -> "code93"
                BarcodeFormat.ITF -> "itf"
                BarcodeFormat.EAN_13 -> "ean13"
                BarcodeFormat.EAN_8 -> "ean8"
                BarcodeFormat.UPC_A -> "upca"
                BarcodeFormat.CODABAR -> "codabar"
                else -> "qr"
            },
        )
    }

    fun matchesPayload(expected: String, decoded: String?): Boolean {
        val target = expected.trim()
        val actual = decoded?.trim() ?: return false
        if (target == actual) {
            return true
        }
        // UPC-A codes may be reported by a reader as EAN-13 with a leading zero.
        return (target.length == 12 && actual == "0$target") ||
            (actual.length == 12 && target == "0$actual")
    }

    fun generate(
        payload: String,
        format: String,
        size: Int = 720,
        vector: BarcodeVector? = null,
    ): Bitmap? {
        if (payload.isBlank()) {
            return null
        }

        if (isLinearFormat(format) && vector != null) {
            val normalized = BarcodeVector.normalize(
                runs = vector.runs,
                quietZone = vector.quietZone,
                height = vector.height,
                verified = vector.verified,
            )
            if (normalized != null) {
                renderVector(normalized, size)?.let { return it }
            }
        }

        val barcodeFormat = when (format) {
            "pdf417" -> BarcodeFormat.PDF_417
            "aztec" -> BarcodeFormat.AZTEC
            "datamatrix" -> BarcodeFormat.DATA_MATRIX
            "code128" -> BarcodeFormat.CODE_128
            "code39" -> BarcodeFormat.CODE_39
            "code93" -> BarcodeFormat.CODE_93
            "itf" -> BarcodeFormat.ITF
            "ean13" -> BarcodeFormat.EAN_13
            "ean8" -> BarcodeFormat.EAN_8
            "upca" -> BarcodeFormat.UPC_A
            "codabar" -> BarcodeFormat.CODABAR
            else -> BarcodeFormat.QR_CODE
        }

        return encode(payload, barcodeFormat, size)
            ?: if (barcodeFormat != BarcodeFormat.QR_CODE) {
                encode(payload, BarcodeFormat.QR_CODE, size)
            } else {
                null
            }
    }

    private fun renderVector(vector: BarcodeVector, size: Int): Bitmap? {
        val totalModules = vector.runs.sum()
        if (totalModules <= 0) {
            return null
        }
        val widthModules = totalModules + vector.quietZone * 2
        val heightModules = vector.height + vector.quietZone * 2
        val targetWidth = size.coerceIn(120, 2048)
        val scale = max(1, targetWidth / widthModules).coerceAtMost(24)
        val pixelWidth = max(1, widthModules * scale)
        val pixelHeight = max(1, heightModules * scale)
        val pixels = IntArray(pixelWidth * pixelHeight) { Color.WHITE }
        val top = vector.quietZone * scale
        val bottom = (top + vector.height * scale).coerceAtMost(pixelHeight)

        var x = vector.quietZone * scale
        for ((index, run) in vector.runs.withIndex()) {
            val runWidth = run * scale
            if (index % 2 == 0) {
                val left = x.coerceIn(0, pixelWidth)
                val right = (x + runWidth).coerceIn(0, pixelWidth)
                for (y in top.coerceAtLeast(0) until bottom) {
                    val offset = y * pixelWidth
                    for (px in left until right) {
                        pixels[offset + px] = Color.BLACK
                    }
                }
            }
            x += runWidth
        }

        return runCatching {
            Bitmap.createBitmap(pixelWidth, pixelHeight, Bitmap.Config.ARGB_8888).apply {
                setPixels(pixels, 0, pixelWidth, 0, 0, pixelWidth, pixelHeight)
            }
        }.getOrNull()
    }

    private fun encode(payload: String, barcodeFormat: BarcodeFormat, size: Int): Bitmap? {
        val width = size.coerceIn(240, 1200)
        val linear = barcodeFormat != BarcodeFormat.QR_CODE &&
            barcodeFormat != BarcodeFormat.PDF_417 &&
            barcodeFormat != BarcodeFormat.AZTEC &&
            barcodeFormat != BarcodeFormat.DATA_MATRIX
        val height = if (linear) (width / 4).coerceAtLeast(120) else width
        val hints = mutableMapOf<EncodeHintType, Any>(
            EncodeHintType.MARGIN to when {
                barcodeFormat == BarcodeFormat.PDF_417 -> 12
                linear -> 10
                else -> 2
            },
        )
        if (barcodeFormat == BarcodeFormat.QR_CODE) {
            hints[EncodeHintType.ERROR_CORRECTION] = "M"
        } else if (barcodeFormat == BarcodeFormat.PDF_417) {
            hints[EncodeHintType.ERROR_CORRECTION] = 2
        }

        return runCatching {
            val matrix = MultiFormatWriter().encode(payload, barcodeFormat, width, height, hints)
            val pixels = IntArray(matrix.width * matrix.height)
            for (y in 0 until matrix.height) {
                for (x in 0 until matrix.width) {
                    pixels[y * matrix.width + x] = if (matrix.get(x, y)) Color.BLACK else Color.WHITE
                }
            }
            Bitmap.createBitmap(matrix.width, matrix.height, Bitmap.Config.ARGB_8888).apply {
                setPixels(pixels, 0, matrix.width, 0, 0, matrix.width, matrix.height)
            }
        }.getOrNull()
    }
}

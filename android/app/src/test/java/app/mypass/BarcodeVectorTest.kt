package app.mypass

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BarcodeVectorTest {
    private val sampleRuns = listOf(
        2, 1, 1, 2, 3, 1, 1, 2, 2, 1, 3, 1, 1, 2, 4, 1,
        2, 1, 1, 3, 2, 1, 2, 2, 1, 3, 1, 1, 3, 1, 2,
    )

    private fun makePixels(
        width: Int,
        height: Int,
        bars: List<Int>,
        axisX: Boolean = true,
        module: Int = 2,
        start: Int = 30,
        crossStart: Int = 35,
        thickness: Int = 90,
    ): IntArray {
        val pixels = IntArray(width * height) { 0xFFFFFFFF.toInt() }
        var cursor = start
        for ((index, run) in bars.withIndex()) {
            val widthPx = run * module
            if (index % 2 == 0) {
                for (offset in 0 until widthPx) {
                    val position = cursor + offset
                    if (axisX) {
                        for (y in crossStart until crossStart + thickness) {
                            pixels[y * width + position] = 0xFF000000.toInt()
                        }
                    } else {
                        for (x in crossStart until crossStart + thickness) {
                            pixels[position * width + x] = 0xFF000000.toInt()
                        }
                    }
                }
            }
            cursor += widthPx
        }
        return pixels
    }

    @Test
    fun vector_normalization_rejects_malformed_and_out_of_range_runs() {
        assertNull(BarcodeVector.normalize(listOf(2, 1)))
        assertNull(BarcodeVector.normalize(listOf(2, 0, 3)))
        assertNull(BarcodeVector.normalize(listOf(5000, 1, 2)))
        assertNull(BarcodeVector.normalize(List(2001) { 1 }))

        val clamped = BarcodeVector.normalize(listOf(2, 1, 2), quietZone = 200, height = 1)
        assertTrue(clamped != null)
        assertEquals(64, clamped!!.quietZone)
        assertEquals(6, clamped.height)
        assertFalse(clamped.verified)
    }

    @Test
    fun traces_horizontal_bars_from_pixels() {
        val width = 230
        val height = 160
        val pixels = makePixels(width, height, sampleRuns, axisX = true)
        val traced = BarcodeTracer.trace(pixels, width, height)

        assertTrue(traced != null)
        assertEquals(sampleRuns, traced!!.runs)
        assertFalse(traced.verified)

        val candidates = BarcodeTracer.traceCandidates(pixels, width, height, maxCandidates = 6)
        assertTrue(candidates.isNotEmpty())
        assertTrue(candidates.size <= 6)
        assertEquals(sampleRuns, candidates.first().runs)
    }

    @Test
    fun traces_wider_bars_without_hollowing_them_out() {
        val width = 330
        val height = 180
        val pixels = makePixels(
            width,
            height,
            sampleRuns,
            axisX = true,
            module = 4,
            start = 50,
            crossStart = 40,
            thickness = 100,
        )
        val traced = BarcodeTracer.trace(pixels, width, height)

        assertTrue(traced != null)
        assertEquals(sampleRuns, traced!!.runs)
    }

    @Test
    fun traces_rotated_bars_from_pixels() {
        val width = 180
        val height = 230
        val pixels = makePixels(width, height, sampleRuns, axisX = false, crossStart = 35)
        val traced = BarcodeTracer.trace(pixels, width, height)

        assertTrue(traced != null)
        assertEquals(sampleRuns, traced!!.runs)
    }

    @Test
    fun returns_null_when_no_barcode_is_present() {
        val pixels = IntArray(120 * 120) { 0xFFFFFFFF.toInt() }
        assertNull(BarcodeTracer.trace(pixels, 120, 120))
    }

    @Test
    fun exposes_all_supported_formats_and_linear_classification() {
        assertEquals(12, Barcode.supportedFormats.size)
        for (format in listOf("code128", "code39", "code93", "itf", "ean13", "ean8", "upca", "codabar")) {
            assertTrue(Barcode.isLinearFormat(format))
        }
        assertFalse(Barcode.isLinearFormat("qr"))
        assertFalse(Barcode.isLinearFormat("datamatrix"))
        assertEquals("Data Matrix", Barcode.formatLabel("datamatrix"))
        assertEquals("Code 93", Barcode.formatLabel("code93"))
        assertEquals("QR", Barcode.formatLabel("unknown"))
    }

    @Test
    fun compares_upc_a_with_leading_zero_ean_13() {
        assertTrue(Barcode.matchesPayload("036000291452", "036000291452"))
        assertTrue(Barcode.matchesPayload("036000291452", "0036000291452"))
        assertTrue(Barcode.matchesPayload("0036000291452", "036000291452"))
        assertFalse(Barcode.matchesPayload("036000291452", null))
        assertFalse(Barcode.matchesPayload("036000291452", "036000291453"))
    }
}

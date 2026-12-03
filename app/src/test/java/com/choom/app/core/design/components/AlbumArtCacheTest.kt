package com.choom.app.core.design.components

import android.graphics.Bitmap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AlbumArtCacheTest {

    @Test
    fun `decodeSampledBitmap downsamples oversized images and ignores invalid payloads`() {
        assertNull(AlbumArtCache.getCached(null))
        assertNull(AlbumArtCache.getCached(""))
        assertNull(AlbumArtCache.decodeSampledBitmap(ByteArray(0), 256))
        assertNull(AlbumArtCache.decodeSampledBitmap("not an image".toByteArray(), 256))
        assertEquals(8, AlbumArtCache.calculateInSampleSize(rawW = 2400, rawH = 2400, maxSizePx = 256))
        assertEquals(4, AlbumArtCache.calculateInSampleSize(rawW = 1600, rawH = 1600, maxSizePx = 256))
        assertEquals(1, AlbumArtCache.calculateInSampleSize(rawW = 300, rawH = 300, maxSizePx = 256))

        val bmp = Bitmap.createBitmap(1200, 1200, Bitmap.Config.ARGB_8888)
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out)

        val decoded = AlbumArtCache.decodeSampledBitmap(out.toByteArray(), maxSizePx = 256)
        assertNotNull(decoded)
        assertTrue(decoded!!.width <= 1200)
        assertTrue(decoded.height <= 1200)
    }
}

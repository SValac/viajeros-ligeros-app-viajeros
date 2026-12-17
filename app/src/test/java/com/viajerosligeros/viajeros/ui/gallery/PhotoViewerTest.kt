package com.viajerosligeros.viajeros.ui.gallery

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.IntSize
import org.junit.Assert.assertEquals
import org.junit.Test

class PhotoViewerTest {
    private val box = IntSize(1000, 2000)

    @Test
    fun landscapePhotoFitsTheBoxWidth() {
        assertEquals(Size(1000f, 500f), fittedSize(Size(4000f, 2000f), box))
    }

    @Test
    fun beforeLoadingThePhotoFillsTheBox() {
        assertEquals(Size(1000f, 2000f), fittedSize(Size.Unspecified, box))
    }

    @Test
    fun unzoomedPhotoCannotMove() {
        assertOffset(0f, 0f, clampOffset(Offset(300f, -300f), Size(1000f, 500f), box, 1f))
    }

    @Test
    fun zoomedPhotoMovesOnlyAsFarAsItSticksOut() {
        // A 1000x500 photo at 2x is 2000x1000 in a 1000x2000 box: 500 px stick out on each side, none vertically.
        assertOffset(500f, 0f, clampOffset(Offset(900f, -700f), Size(1000f, 500f), box, 2f))
        assertOffset(-200f, 0f, clampOffset(Offset(-200f, 300f), Size(1000f, 500f), box, 2f))
    }

    // Offset compares bits, so -0.0 and 0.0 differ; compare the numbers.
    private fun assertOffset(x: Float, y: Float, actual: Offset) {
        assertEquals(x, actual.x, 0.001f)
        assertEquals(y, actual.y, 0.001f)
    }
}

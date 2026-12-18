package com.viajerosligeros.viajeros.data.sync

import com.viajerosligeros.viajeros.data.model.TripMedia
import com.viajerosligeros.viajeros.data.sampleTrip
import com.viajerosligeros.viajeros.ui.components.updatedAgo
import org.junit.Assert.assertEquals
import org.junit.Test

class OfflineSyncTest {
    private val trip = sampleTrip.copy(
        travel = sampleTrip.travel.copy(imageUrl = "https://x/cover.jpg"),
        media = listOf(
            TripMedia("p1", "https://x/p1.jpg", thumbnailUrl = "https://x/p1-thumb.jpg"),
            TripMedia("p2", "https://x/p2.jpg"),
            TripMedia("v1", "https://www.youtube.com/watch?v=abc", mediaType = "video", youtubeId = "abc"),
        ),
    )

    @Test
    fun savesTheSameUrlsTheScreensLoad() {
        assertEquals(
            listOf("https://x/cover.jpg", "https://x/p1-thumb.jpg", "https://x/p2.jpg", "https://img.youtube.com/vi/abc/mqdefault.jpg"),
            imageUrls(trip, fullPhotos = false),
        )
    }

    @Test
    fun fullPhotosOnlyOffMeteredNetworksAndNeverVideos() {
        assertEquals(
            listOf(
                "https://x/cover.jpg", "https://x/p1-thumb.jpg", "https://x/p2.jpg", "https://img.youtube.com/vi/abc/mqdefault.jpg",
                "https://x/p1.jpg",
            ),
            imageUrls(trip, fullPhotos = true),
        )
    }

    @Test
    fun updatedAgoReadsLikeTheCoordinatorApp() {
        val min = 60_000L
        assertEquals("hace un momento", updatedAgo(0, 30_000))
        assertEquals("hace 5 min", updatedAgo(0, 5 * min))
        assertEquals("hace 3 h", updatedAgo(0, 3 * 60 * min))
        assertEquals("hace 1 día", updatedAgo(0, 30 * 60 * min))
        assertEquals("hace 2 días", updatedAgo(0, 48 * 60 * min))
        assertEquals("hace un momento", updatedAgo(10 * min, 0)) // a clock that moved back
    }
}

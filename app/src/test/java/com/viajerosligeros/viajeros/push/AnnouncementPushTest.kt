package com.viajerosligeros.viajeros.push

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AnnouncementPushTest {
    private val data = mapOf(
        "type" to "announcement", "travelId" to "t1", "announcementId" to "n1", "kind" to "meeting_point",
        "priority" to "urgent", "activityId" to "a3", "title" to "Caseta", "body" to "A las 13:30",
    )

    @Test
    fun tagGroupsByActivityAndUrgentTitleSaysSo() {
        val push = AnnouncementPush.from(data)!!
        assertEquals("activity:a3", push.tag)
        assertEquals("Urgente: Caseta", push.notificationTitle)
    }

    @Test
    fun withoutActivityTheTagIsTheNotice() {
        val push = AnnouncementPush.from(data + ("activityId" to "") + ("priority" to "normal"))!!
        assertEquals("n1", push.tag)
        assertEquals("Caseta", push.notificationTitle)
    }

    @Test
    fun otherMessagesAreIgnored() {
        assertNull(AnnouncementPush.from(data + ("type" to "other")))
        assertNull(AnnouncementPush.from(data - "travelId"))
    }
}

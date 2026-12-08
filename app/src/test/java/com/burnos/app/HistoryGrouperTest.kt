package com.burnos.app

import com.burnos.app.data.db.HistoryBucket
import com.burnos.app.data.db.HistoryGrouper
import java.time.LocalDateTime
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Test

class HistoryGrouperTest {
    private data class Item(val id: String, val ts: Long)

    @Test
    fun groupsIntoTodayYesterdayEarlierInDescendingOrder() {
        val zone = ZoneOffset.UTC
        val now = LocalDateTime.of(2026, 12, 8, 15, 0).toInstant(zone).toEpochMilli()
        val today1 = LocalDateTime.of(2026, 12, 8, 9, 0).toInstant(zone).toEpochMilli()
        val today2 = LocalDateTime.of(2026, 12, 8, 14, 0).toInstant(zone).toEpochMilli()
        val yesterday = LocalDateTime.of(2026, 12, 7, 20, 0).toInstant(zone).toEpochMilli()
        val earlier = LocalDateTime.of(2026, 12, 5, 11, 0).toInstant(zone).toEpochMilli()

        val groups = HistoryGrouper.groupByDay(
            items = listOf(
                Item("e", earlier),
                Item("t1", today1),
                Item("y", yesterday),
                Item("t2", today2),
            ),
            timestampProvider = { it.ts },
            nowMs = now,
            zoneId = zone,
        )

        assertEquals(3, groups.size)
        assertEquals(HistoryBucket.TODAY, groups[0].bucket)
        assertEquals(listOf("t2", "t1"), groups[0].items.map { it.id })
        assertEquals(HistoryBucket.YESTERDAY, groups[1].bucket)
        assertEquals(listOf("y"), groups[1].items.map { it.id })
        assertEquals(HistoryBucket.EARLIER, groups[2].bucket)
        assertEquals(listOf("e"), groups[2].items.map { it.id })
    }
}

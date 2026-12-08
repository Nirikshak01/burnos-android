package com.burnos.app.data.db

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class HistoryBucket(val label: String) {
    TODAY("Today"),
    YESTERDAY("Yesterday"),
    EARLIER("Earlier"),
}

data class GroupedHistory<T>(
    val bucket: HistoryBucket,
    val items: List<T>,
)

object HistoryGrouper {
    fun <T> groupByDay(
        items: List<T>,
        timestampProvider: (T) -> Long,
        nowMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): List<GroupedHistory<T>> {
        val today = Instant.ofEpochMilli(nowMs).atZone(zoneId).toLocalDate()
        val yesterday = today.minusDays(1)
        val sorted = items.sortedByDescending(timestampProvider)

        val buckets = linkedMapOf<HistoryBucket, MutableList<T>>(
            HistoryBucket.TODAY to mutableListOf(),
            HistoryBucket.YESTERDAY to mutableListOf(),
            HistoryBucket.EARLIER to mutableListOf(),
        )

        sorted.forEach { item ->
            val itemDate: LocalDate = Instant.ofEpochMilli(timestampProvider(item))
                .atZone(zoneId)
                .toLocalDate()
            val bucket = when {
                !itemDate.isBefore(today) -> HistoryBucket.TODAY
                itemDate == yesterday -> HistoryBucket.YESTERDAY
                else -> HistoryBucket.EARLIER
            }
            buckets.getValue(bucket).add(item)
        }

        return buckets.entries
            .filter { it.value.isNotEmpty() }
            .map { GroupedHistory(it.key, it.value) }
    }
}

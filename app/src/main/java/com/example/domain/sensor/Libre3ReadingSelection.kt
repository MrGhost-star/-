package com.example.domain.sensor

import com.example.data.db.GlucoseReadingEntity
import com.example.data.model.GlucoseSource

/**
 * Selects only valid, non-deleted readings received from the configured sensor bridge.
 * Manual and generic CSV-imported values must never be presented as live Libre 3 data.
 */
object Libre3ReadingSelection {
    fun sensorOnly(readings: List<GlucoseReadingEntity>): List<GlucoseReadingEntity> =
        readings.asSequence()
            .filterNot { it.isDeleted }
            .filter { it.source == GlucoseSource.SENSOR_DIRECT.name }
            .sortedBy { it.measuredAtMillis }
            .toList()
}

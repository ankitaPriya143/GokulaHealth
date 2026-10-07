package com.gokula.health.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/*
 * DATABASE DESIGN (from the project document)
 * All dates are stored as "epoch day" numbers (LocalDate.toEpochDay()) so that
 * no type converters are needed and date maths (+21 days etc.) is trivial.
 */

/** CATTLE table */
@Entity(tableName = "cattle")
data class Cattle(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val earTag: String,
    val breed: String,
    val dob: Long,
    val lastCalvingDate: Long? = null,
    val photoPath: String? = null
)

/** MILK YIELD table - one row per cattle per day. total = morning + evening (auto). */
@Entity(
    tableName = "milk_yield",
    foreignKeys = [
        ForeignKey(
            entity = Cattle::class,
            parentColumns = ["id"],
            childColumns = ["cattleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["cattleId", "date"], unique = true)]
)
data class MilkYield(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cattleId: Long,
    val date: Long,
    val morningMilk: Double,
    val eveningMilk: Double
) {
    fun total(): Double = morningMilk + eveningMilk
}

/** VACCINATION table */
@Entity(
    tableName = "vaccination",
    foreignKeys = [
        ForeignKey(
            entity = Cattle::class,
            parentColumns = ["id"],
            childColumns = ["cattleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["cattleId"])]
)
data class Vaccination(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cattleId: Long,
    val vaccineName: String,
    val dateDue: Long,
    val nextDueDate: Long? = null,   // when set, a new reminder is created after this one is completed
    val completed: Boolean = false,
    val dateGiven: Long? = null
)

/** HEALTH EVENT table (illness, treatment, check-up ...) */
@Entity(
    tableName = "health_event",
    foreignKeys = [
        ForeignKey(
            entity = Cattle::class,
            parentColumns = ["id"],
            childColumns = ["cattleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["cattleId"])]
)
data class HealthEvent(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cattleId: Long,
    val eventType: String,
    val date: Long,
    val medication: String = "",
    val notes: String = ""
)

/** HEAT CYCLE table - predictedNextDate = lastEstrusDate + 21 days */
@Entity(
    tableName = "heat_cycle",
    foreignKeys = [
        ForeignKey(
            entity = Cattle::class,
            parentColumns = ["id"],
            childColumns = ["cattleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["cattleId"])]
)
data class HeatCycle(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cattleId: Long,
    val lastEstrusDate: Long,
    val predictedNextDate: Long,
    val breedingAttempted: Boolean = false
)

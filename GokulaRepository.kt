package com.gokula.health.data

import android.content.Context
import com.gokula.health.reminder.ReminderScheduler
import com.gokula.health.util.DateUtils
import com.gokula.health.util.Presets
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import java.io.File

/** Everything needed to show / export one cattle's full record. */
data class CattleReport(
    val cattle: Cattle,
    val milk: List<MilkYield>,
    val vaccinations: List<Vaccination>,
    val health: List<HealthEvent>,
    val heat: List<HeatCycle>
)

/**
 * Single source of truth for the app (MVVM "Repository").
 * ViewModels talk only to this class; it talks to Room and the AlarmManager scheduler.
 */
class GokulaRepository(
    private val context: Context,
    db: GokulaDatabase
) {
    private val cattleDao = db.cattleDao()
    private val milkDao = db.milkDao()
    private val vaccinationDao = db.vaccinationDao()
    private val healthDao = db.healthDao()
    private val heatDao = db.heatDao()

    // ---------------------------------------------------------------- Cattle
    val allCattle: Flow<List<Cattle>> = cattleDao.observeAll()

    suspend fun getCattle(id: Long): Cattle? = cattleDao.getById(id)

    suspend fun isEarTagTaken(tag: String, excludeId: Long): Boolean =
        cattleDao.countTag(tag, excludeId) > 0

    suspend fun saveCattle(cattle: Cattle): Long {
        return if (cattle.id == 0L) {
            cattleDao.insert(cattle)
        } else {
            cattleDao.update(cattle)
            cattle.id
        }
    }

    suspend fun deleteCattle(cattle: Cattle) {
        // Remove pending alarms first, then the data (rows cascade-delete automatically)
        vaccinationDao.getForCattle(cattle.id).forEach {
            ReminderScheduler.cancel(context, ReminderScheduler.KIND_VACCINE, it.id)
        }
        ReminderScheduler.cancel(context, ReminderScheduler.KIND_HEAT, cattle.id)
        cattle.photoPath?.let { File(it).delete() }
        cattleDao.delete(cattle)
    }

    fun observeReport(cattleId: Long): Flow<CattleReport?> = combine(
        cattleDao.observeById(cattleId),
        milkDao.observeForCattle(cattleId),
        vaccinationDao.observeForCattle(cattleId),
        healthDao.observeForCattle(cattleId),
        heatDao.observeForCattle(cattleId)
    ) { cattle, milk, vaccinations, health, heat ->
        if (cattle == null) null else CattleReport(cattle, milk, vaccinations, health, heat)
    }

    suspend fun getReport(cattleId: Long): CattleReport? = observeReport(cattleId).first()

    // ------------------------------------------------------------------ Milk
    fun todayMilkTotal(): Flow<Double> = milkDao.observeTotalForDay(DateUtils.today())

    fun milkForCattle(cattleId: Long): Flow<List<MilkYield>> = milkDao.observeForCattle(cattleId)

    suspend fun saveMilk(entry: MilkYield) {
        milkDao.upsert(entry)
    }

    suspend fun deleteMilk(entry: MilkYield) {
        milkDao.delete(entry)
    }

    // ----------------------------------------------------------- Vaccination
    val allVaccinations: Flow<List<Vaccination>> = vaccinationDao.observeAll()

    fun dueVaccinationCount(limitDay: Long): Flow<Int> = vaccinationDao.observeDueCount(limitDay)

    fun cattleIdsDue(limitDay: Long): Flow<List<Long>> = vaccinationDao.observeCattleIdsDue(limitDay)

    suspend fun addVaccination(vaccination: Vaccination) {
        val id = vaccinationDao.insert(vaccination)
        scheduleVaccineReminder(vaccination.copy(id = id))
    }

    /** Farmer taps "Done": mark complete, cancel alarm, and create the next dose if it repeats. */
    suspend fun completeVaccination(vaccination: Vaccination) {
        val given = DateUtils.today()
        vaccinationDao.update(vaccination.copy(completed = true, dateGiven = given))
        ReminderScheduler.cancel(context, ReminderScheduler.KIND_VACCINE, vaccination.id)

        val nextDue = vaccination.nextDueDate
        if (nextDue != null) {
            val interval = nextDue - vaccination.dateDue
            if (interval > 0) {
                addVaccination(
                    Vaccination(
                        cattleId = vaccination.cattleId,
                        vaccineName = vaccination.vaccineName,
                        dateDue = given + interval,
                        nextDueDate = given + 2 * interval
                    )
                )
            }
        }
    }

    suspend fun deleteVaccination(vaccination: Vaccination) {
        ReminderScheduler.cancel(context, ReminderScheduler.KIND_VACCINE, vaccination.id)
        vaccinationDao.delete(vaccination)
    }

    private suspend fun scheduleVaccineReminder(vaccination: Vaccination) {
        val cattle = cattleDao.getById(vaccination.cattleId) ?: return
        ReminderScheduler.schedule(
            context = context,
            kind = ReminderScheduler.KIND_VACCINE,
            refId = vaccination.id,
            dueDay = vaccination.dateDue,
            title = "Vaccination due: ${cattle.name}",
            text = "${vaccination.vaccineName} vaccine is due for ${cattle.name} (Tag ${cattle.earTag})."
        )
    }

    // ---------------------------------------------------------------- Health
    val allHealthEvents: Flow<List<HealthEvent>> = healthDao.observeAll()

    suspend fun addHealthEvent(event: HealthEvent) {
        healthDao.insert(event)
    }

    suspend fun deleteHealthEvent(event: HealthEvent) {
        healthDao.delete(event)
    }

    // ------------------------------------------------------------ Heat cycle
    val allHeatCycles: Flow<List<HeatCycle>> = heatDao.observeAll()

    /** Records an observed heat and predicts the next one using the 21-day cycle. */
    suspend fun recordHeat(cattleId: Long, estrusDay: Long, breedingAttempted: Boolean) {
        val predicted = estrusDay + Presets.HEAT_CYCLE_DAYS
        heatDao.insert(
            HeatCycle(
                cattleId = cattleId,
                lastEstrusDate = estrusDay,
                predictedNextDate = predicted,
                breedingAttempted = breedingAttempted
            )
        )
        scheduleHeatReminder(cattleId)
    }

    suspend fun setBreedingAttempted(heat: HeatCycle, attempted: Boolean) {
        heatDao.update(heat.copy(breedingAttempted = attempted))
    }

    suspend fun deleteHeat(heat: HeatCycle) {
        heatDao.delete(heat)
        scheduleHeatReminder(heat.cattleId)
    }

    /** The alarm always follows the LATEST heat record of that cattle. */
    private suspend fun scheduleHeatReminder(cattleId: Long) {
        val latest = heatDao.getLatestForCattle(cattleId)
        val cattle = cattleDao.getById(cattleId)
        if (latest == null || cattle == null) {
            ReminderScheduler.cancel(context, ReminderScheduler.KIND_HEAT, cattleId)
            return
        }
        ReminderScheduler.schedule(
            context = context,
            kind = ReminderScheduler.KIND_HEAT,
            refId = cattleId,
            dueDay = latest.predictedNextDate,
            title = "Heat expected: ${cattle.name}",
            text = "${cattle.name} (Tag ${cattle.earTag}) is expected to come in heat. Watch for signs and plan breeding."
        )
    }

    // -------------------------------------------------------------- Reminders
    /** Called after phone restart (alarms are lost on reboot). */
    suspend fun rescheduleAllReminders() {
        vaccinationDao.getPending().forEach { scheduleVaccineReminder(it) }
        cattleDao.getAllOnce().forEach { scheduleHeatReminder(it.id) }
    }
}

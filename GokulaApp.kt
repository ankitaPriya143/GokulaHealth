package com.gokula.health

import android.app.Application
import com.gokula.health.data.GokulaDatabase
import com.gokula.health.data.GokulaRepository
import com.gokula.health.data.SessionManager
import com.gokula.health.reminder.ReminderScheduler

/** Creates the database, repository and notification channel once, when the app starts. */
class GokulaApp : Application() {

    lateinit var repository: GokulaRepository
        private set

    lateinit var session: SessionManager
        private set

    override fun onCreate() {
        super.onCreate()
        val database = GokulaDatabase.get(this)
        repository = GokulaRepository(this, database)
        session = SessionManager(this)
        ReminderScheduler.createChannel(this)
    }
}

package com.italeex.huiney.di

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Room
import com.italeex.huiney.data.EventRepository
import com.italeex.huiney.data.NoteRepository
import com.italeex.huiney.data.RuleRepository
import com.italeex.huiney.data.SessionRepository
import com.italeex.huiney.data.SettingsStore
import com.italeex.huiney.data.TargetRepository
import com.italeex.huiney.data.UnlockRepository
import com.italeex.huiney.data.db.HuineyDatabase

private val Context.dataStore by preferencesDataStore(name = "huiney_settings")

class AppContainer(context: Context) {

    val appContext: Context = context.applicationContext

    val database: HuineyDatabase = Room.databaseBuilder(
        appContext,
        HuineyDatabase::class.java,
        "huiney.db",
    ).build()

    val settings = SettingsStore(appContext.dataStore)

    val events = EventRepository(database.eventDao())
    val targets = TargetRepository(database.targetDao())
    val rules = RuleRepository(database.ruleDao())
    val sessions = SessionRepository(database.sessionDao(), events)
    val unlocks = UnlockRepository(database.grantDao(), events)
    val notes = NoteRepository(database.noteDao(), events)
}

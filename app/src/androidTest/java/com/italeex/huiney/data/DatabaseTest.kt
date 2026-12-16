package com.italeex.huiney.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.italeex.huiney.data.db.GrantEntity
import com.italeex.huiney.data.db.HuineyDatabase
import com.italeex.huiney.data.db.RuleEntity
import com.italeex.huiney.data.db.RuleTargetCrossRef
import com.italeex.huiney.data.db.TargetEntity
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DatabaseTest {

    private lateinit var db: HuineyDatabase

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            HuineyDatabase::class.java,
        ).allowMainThreadQueries().build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun insertTarget_and_readBack() = runBlocking {
        val id = db.targetDao().upsert(TargetEntity(kind = "APP", value = "org.telegram.messenger", title = "Telegram"))
        val all = db.targetDao().getAll()
        assertEquals(1, all.size)
        assertEquals(id, all.first().id)
        assertEquals("Telegram", all.first().title)
    }

    @Test
    fun ruleWithTargets_roundTrips() = runBlocking {
        val ruleId = db.ruleDao().upsertRule(RuleEntity(name = "Работа", enabled = true, daysMask = 1, startMinute = 540, endMinute = 1080))
        db.ruleDao().insertRefs(listOf(RuleTargetCrossRef(ruleId, 1L), RuleTargetCrossRef(ruleId, 2L)))

        val rules = db.ruleDao().getRulesWithTargets()

        assertEquals(1, rules.size)
        assertEquals("Работа", rules.first().name)
        assertEquals(setOf(1L, 2L), rules.first().targetIds)
    }

    @Test
    fun deleteRule_removesCrossRefs() = runBlocking {
        val ruleId = db.ruleDao().upsertRule(RuleEntity(name = "Работа", enabled = true, daysMask = 1, startMinute = 540, endMinute = 1080))
        db.ruleDao().insertRefs(listOf(RuleTargetCrossRef(ruleId, 1L)))

        db.ruleDao().delete(ruleId)

        assertEquals(emptyList<RuleTargetCrossRef>(), db.ruleDao().getRefs())
        assertEquals(0, db.ruleDao().getRulesWithTargets().size)
    }

    @Test
    fun grants_orderedByCreatedAt() = runBlocking {
        db.grantDao().insert(GrantEntity(scopePackage = null, expiresAt = 300, source = "BUTTON", reason = null, createdAt = 200))
        db.grantDao().insert(GrantEntity(scopePackage = "org.telegram.messenger", expiresAt = 100, source = "NOTIFICATION", reason = "msg", createdAt = 50))

        val grants = db.grantDao().grantsSince(0)

        assertEquals(listOf(50L, 200L), grants.map { it.createdAt })
    }
}

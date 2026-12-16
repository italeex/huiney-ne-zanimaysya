package com.italeex.huiney.enforcement

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.italeex.huiney.data.EventRepository
import com.italeex.huiney.data.RuleRepository
import com.italeex.huiney.data.SessionRepository
import com.italeex.huiney.data.TargetRepository
import com.italeex.huiney.data.UnlockRepository
import com.italeex.huiney.data.db.HuineyDatabase
import com.italeex.huiney.domain.EnforcementPlan
import com.italeex.huiney.domain.PolicySettings
import com.italeex.huiney.domain.TargetKind
import com.italeex.huiney.domain.UnlockSource
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDateTime
import java.time.ZoneId

@RunWith(AndroidJUnit4::class)
class PlanCalculatorTest {

    private lateinit var db: HuineyDatabase
    private lateinit var calculator: PlanCalculator
    private val applied = mutableListOf<EnforcementPlan>()

    private val zone = ZoneId.of("Europe/Moscow")
    private val now = LocalDateTime.of(2026, 12, 21, 10, 0).atZone(zone).toInstant().toEpochMilli()

    private val fakeEnforcer = object : Enforcer {
        override fun isAvailable() = true
        override fun apply(plan: EnforcementPlan) {
            applied += plan
        }
    }

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            HuineyDatabase::class.java,
        ).allowMainThreadQueries().build()

        val events = EventRepository(db.eventDao())
        calculator = PlanCalculator(
            targets = TargetRepository(db.targetDao()),
            rules = RuleRepository(db.ruleDao()),
            sessions = SessionRepository(db.sessionDao(), events),
            unlocks = UnlockRepository(db.grantDao(), events),
            settingsProvider = { PolicySettings() },
            enforcers = listOf(fakeEnforcer),
            onNextBoundary = {},
            zone = zone,
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun appliesSuspensionForBlockedApp_andOverlayForTelegram() = runBlocking {
        val tiktokId = db.targetDao().upsert(
            com.italeex.huiney.data.db.TargetEntity(kind = "APP", value = "com.zhiliaoapp.musically", title = "TikTok"),
        )
        val telegramId = db.targetDao().upsert(
            com.italeex.huiney.data.db.TargetEntity(kind = "APP", value = "org.telegram.messenger", title = "Telegram"),
        )

        calculator.startSession(setOf(tiktokId, telegramId), 25, now)

        val plan = calculator.recomputeAndApply(now)

        assertEquals(setOf("com.zhiliaoapp.musically"), plan.blockedPackages)
        assertEquals(setOf("org.telegram.messenger"), plan.overlayOnlyPackages)
        assertTrue(applied.isNotEmpty())
    }

    @Test
    fun expiryOfGrant_triggersReapply() = runBlocking {
        val tiktokId = db.targetDao().upsert(
            com.italeex.huiney.data.db.TargetEntity(kind = "APP", value = "com.zhiliaoapp.musically", title = "TikTok"),
        )
        calculator.startSession(setOf(tiktokId), 25, now)

        calculator.grant(now, UnlockSource.BUTTON)
        assertEquals(emptySet<String>(), calculator.recomputeAndApply(now).blockedPackages)

        val afterExpiry = calculator.recomputeAndApply(now + 6 * 60_000)
        assertEquals(setOf("com.zhiliaoapp.musically"), afterExpiry.blockedPackages)
    }
}

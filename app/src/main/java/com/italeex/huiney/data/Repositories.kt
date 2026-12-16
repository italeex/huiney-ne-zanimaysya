package com.italeex.huiney.data

import com.italeex.huiney.data.db.EventDao
import com.italeex.huiney.data.db.EventEntity
import com.italeex.huiney.data.db.GrantDao
import com.italeex.huiney.data.db.GrantEntity
import com.italeex.huiney.data.db.NoteDao
import com.italeex.huiney.data.db.NoteEntity
import com.italeex.huiney.data.db.RuleDao
import com.italeex.huiney.data.db.RuleEntity
import com.italeex.huiney.data.db.RuleTargetCrossRef
import com.italeex.huiney.data.db.SessionDao
import com.italeex.huiney.data.db.SessionEntity
import com.italeex.huiney.data.db.SessionTargetCrossRef
import com.italeex.huiney.data.db.TargetDao
import com.italeex.huiney.data.db.TargetEntity
import com.italeex.huiney.data.db.toDomain
import com.italeex.huiney.domain.EventType
import com.italeex.huiney.domain.ManualSession
import com.italeex.huiney.domain.Note
import com.italeex.huiney.domain.PolicySettings
import com.italeex.huiney.domain.Rule
import com.italeex.huiney.domain.Target
import com.italeex.huiney.domain.TargetKind
import com.italeex.huiney.domain.UnlockDecision
import com.italeex.huiney.domain.UnlockGrant
import com.italeex.huiney.domain.UnlockPolicy
import com.italeex.huiney.domain.UnlockSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.ZoneId

class TargetRepository(private val dao: TargetDao) {

    val targets: Flow<List<Target>> = dao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun loadAll(): List<Target> = dao.getAll().map { it.toDomain() }

    suspend fun add(kind: TargetKind, value: String, title: String): Long =
        dao.upsert(TargetEntity(kind = kind.name, value = value, title = title))

    suspend fun remove(id: Long) = dao.delete(id)
}

class RuleRepository(private val dao: RuleDao) {

    val rules: Flow<List<Rule>> =
        combine(dao.observeRules(), dao.observeRefs()) { rules, refs -> assembleRules(rules, refs) }

    suspend fun loadAll(): List<Rule> = dao.getRulesWithTargets()

    suspend fun save(rule: Rule) {
        val id = dao.upsertRule(
            RuleEntity(
                id = rule.id,
                name = rule.name,
                enabled = rule.enabled,
                daysMask = rule.daysMask,
                startMinute = rule.startMinute,
                endMinute = rule.endMinute,
            ),
        )
        dao.deleteRefs(id)
        dao.insertRefs(rule.targetIds.map { RuleTargetCrossRef(id, it) })
    }

    suspend fun setEnabled(id: Long, enabled: Boolean) = dao.setEnabled(id, enabled)

    suspend fun delete(id: Long) = dao.delete(id)
}

internal fun assembleRules(rules: List<RuleEntity>, refs: List<RuleTargetCrossRef>): List<Rule> =
    rules.map { entity ->
        Rule(
            id = entity.id,
            name = entity.name,
            enabled = entity.enabled,
            daysMask = entity.daysMask,
            startMinute = entity.startMinute,
            endMinute = entity.endMinute,
            targetIds = refs.filter { it.ruleId == entity.id }.map { it.targetId }.toSet(),
        )
    }

internal fun assembleSessions(
    sessions: List<SessionEntity>,
    refs: List<SessionTargetCrossRef>,
): List<ManualSession> = sessions.map { entity ->
    ManualSession(
        id = entity.id,
        label = entity.label,
        targetIds = refs.filter { it.sessionId == entity.id }.map { it.targetId }.toSet(),
        endAt = entity.endAt,
    )
}

class SessionRepository(
    private val dao: SessionDao,
    private val events: EventRepository,
) {

    val sessions: Flow<List<ManualSession>> =
        combine(dao.observeAll(), dao.observeRefs()) { sessions, refs -> assembleSessions(sessions, refs) }

    suspend fun loadActive(now: Long = System.currentTimeMillis()): List<ManualSession> =
        dao.getActiveSessions(now)

    suspend fun start(label: String, targetIds: Set<Long>, durationMin: Int, now: Long): Long {
        val id = dao.insertSession(SessionEntity(label = label, endAt = now + durationMin * 60_000L))
        dao.insertRefs(targetIds.map { SessionTargetCrossRef(id, it) })
        events.log(EventType.SESSION_START, at = now, detail = "$durationMin мин")
        return id
    }

    suspend fun cleanup(now: Long) = dao.deleteExpired(now)
}

class UnlockRepository(
    private val dao: GrantDao,
    private val events: EventRepository,
    private val zone: ZoneId = ZoneId.systemDefault(),
) {

    private val _changes = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val changes: SharedFlow<Unit> = _changes

    suspend fun activeGrants(now: Long): List<UnlockGrant> = dao.activeGrants(now).map { it.toDomain() }

    suspend fun grantsToday(now: Long): List<UnlockGrant> {
        val dayStart = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
            .atStartOfDay(zone).toInstant().toEpochMilli()
        return dao.grantsSince(dayStart).map { it.toDomain() }
    }

    suspend fun grant(
        now: Long,
        scopePackage: String?,
        source: UnlockSource,
        reason: String?,
        settings: PolicySettings,
    ): UnlockDecision {
        val decision = UnlockPolicy.check(now, grantsToday(now), settings, zone)
        if (decision !is UnlockDecision.Allowed) {
            events.log(
                EventType.UNLOCK_DENIED,
                at = now,
                packageName = scopePackage,
                detail = decision.toString(),
            )
            return decision
        }

        dao.insert(
            GrantEntity(
                scopePackage = scopePackage,
                expiresAt = now + settings.unlockDurationMin * 60_000L,
                source = source.name,
                reason = reason,
                createdAt = now,
            ),
        )
        events.log(EventType.UNLOCK_GRANTED, at = now, packageName = scopePackage, detail = reason)
        _changes.tryEmit(Unit)
        return decision
    }

    suspend fun cleanup(now: Long) = dao.deleteExpired(now)
}

class NoteRepository(
    private val dao: NoteDao,
    private val events: EventRepository,
) {

    val notes: Flow<List<Note>> = dao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun add(text: String, now: Long) {
        if (text.isBlank()) return
        dao.insert(NoteEntity(text = text.trim(), createdAt = now))
        events.log(EventType.NOTE_ADDED, at = now)
    }

    suspend fun delete(id: Long) = dao.delete(id)
}

class EventRepository(private val dao: EventDao) {

    val events: Flow<List<EventEntity>> = dao.observeRecent()

    suspend fun log(type: EventType, at: Long = System.currentTimeMillis(), packageName: String? = null, detail: String? = null) {
        dao.insert(EventEntity(at = at, type = type.name, packageName = packageName, detail = detail))
    }
}

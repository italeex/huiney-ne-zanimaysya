package com.italeex.huiney.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.italeex.huiney.domain.ManualSession
import com.italeex.huiney.domain.Note
import com.italeex.huiney.domain.Rule
import com.italeex.huiney.domain.Target
import com.italeex.huiney.domain.TargetKind
import com.italeex.huiney.domain.UnlockGrant
import com.italeex.huiney.domain.UnlockSource
import kotlinx.coroutines.flow.Flow

@Dao
interface TargetDao {

    @Query("SELECT * FROM targets ORDER BY title COLLATE NOCASE")
    fun observeAll(): Flow<List<TargetEntity>>

    @Query("SELECT * FROM targets ORDER BY title COLLATE NOCASE")
    suspend fun getAll(): List<TargetEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun upsert(entity: TargetEntity): Long

    @Query("DELETE FROM targets WHERE id = :id")
    suspend fun delete(id: Long)
}

fun TargetEntity.toDomain(): Target =
    Target(id = id, kind = TargetKind.valueOf(kind), value = value, title = title)

@Dao
abstract class RuleDao {

    @Query("SELECT * FROM rules ORDER BY id")
    abstract fun observeRules(): Flow<List<RuleEntity>>

    @Query("SELECT * FROM rule_targets")
    abstract fun observeRefs(): Flow<List<RuleTargetCrossRef>>

    @Query("SELECT * FROM rules ORDER BY id")
    abstract suspend fun getRules(): List<RuleEntity>

    @Query("SELECT * FROM rule_targets")
    abstract suspend fun getRefs(): List<RuleTargetCrossRef>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertRule(entity: RuleEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertRefs(refs: List<RuleTargetCrossRef>)

    @Query("DELETE FROM rule_targets WHERE ruleId = :ruleId")
    abstract suspend fun deleteRefs(ruleId: Long)

    @Query("UPDATE rules SET enabled = :enabled WHERE id = :id")
    abstract suspend fun setEnabled(id: Long, enabled: Boolean)

    @Query("DELETE FROM rules WHERE id = :id")
    abstract suspend fun delete(id: Long)

    @Transaction
    open suspend fun getRulesWithTargets(): List<Rule> {
        val refs = getRefs()
        return getRules().map { entity ->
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
    }
}

@Dao
abstract class SessionDao {

    @Query("SELECT * FROM sessions WHERE endAt > :now ORDER BY endAt")
    abstract fun observeActive(now: Long): Flow<List<SessionEntity>>

    @Query("SELECT * FROM sessions ORDER BY endAt")
    abstract fun observeAll(): Flow<List<SessionEntity>>

    @Query("SELECT * FROM sessions WHERE endAt > :now ORDER BY endAt")
    abstract suspend fun getActive(now: Long): List<SessionEntity>

    @Query("SELECT * FROM session_targets")
    abstract suspend fun getRefs(): List<SessionTargetCrossRef>

    @Query("SELECT * FROM session_targets")
    abstract fun observeRefs(): Flow<List<SessionTargetCrossRef>>

    @Insert
    abstract suspend fun insertSession(entity: SessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertRefs(refs: List<SessionTargetCrossRef>)

    @Query("DELETE FROM sessions WHERE endAt <= :now")
    abstract suspend fun deleteExpired(now: Long)

    @Transaction
    open suspend fun getActiveSessions(now: Long): List<ManualSession> {
        val entities = getActive(now)
        val refs = getRefs()
        return entities.map { entity ->
            ManualSession(
                id = entity.id,
                label = entity.label,
                targetIds = refs.filter { it.sessionId == entity.id }.map { it.targetId }.toSet(),
                endAt = entity.endAt,
            )
        }
    }
}

@Dao
interface GrantDao {

    @Query("SELECT * FROM grants WHERE expiresAt > :now ORDER BY createdAt DESC")
    suspend fun activeGrants(now: Long): List<GrantEntity>

    @Query("SELECT * FROM grants WHERE createdAt >= :since ORDER BY createdAt")
    suspend fun grantsSince(since: Long): List<GrantEntity>

    @Insert
    suspend fun insert(entity: GrantEntity)

    @Query("DELETE FROM grants WHERE expiresAt <= :now")
    suspend fun deleteExpired(now: Long)
}

fun GrantEntity.toDomain(): UnlockGrant = UnlockGrant(
    id = id,
    scopePackage = scopePackage,
    expiresAt = expiresAt,
    source = UnlockSource.valueOf(source),
    reason = reason,
    createdAt = createdAt,
)

@Dao
interface NoteDao {

    @Query("SELECT * FROM notes ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<NoteEntity>>

    @Insert
    suspend fun insert(entity: NoteEntity)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun delete(id: Long)
}

fun NoteEntity.toDomain(): Note = Note(id = id, text = text, createdAt = createdAt, ruleId = ruleId)

@Dao
interface EventDao {

    @Query("SELECT * FROM events ORDER BY at DESC LIMIT :limit")
    fun observeRecent(limit: Int = 200): Flow<List<EventEntity>>

    @Insert
    suspend fun insert(entity: EventEntity)
}

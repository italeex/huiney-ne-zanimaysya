package com.italeex.huiney.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "targets",
    indices = [Index(value = ["kind", "value"], unique = true)],
)
data class TargetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val kind: String,
    val value: String,
    val title: String,
)

@Entity(tableName = "rules")
data class RuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val enabled: Boolean,
    val daysMask: Int?,
    val startMinute: Int?,
    val endMinute: Int?,
)

@Entity(
    tableName = "rule_targets",
    primaryKeys = ["ruleId", "targetId"],
    foreignKeys = [
        ForeignKey(
            entity = RuleEntity::class,
            parentColumns = ["id"],
            childColumns = ["ruleId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("ruleId"), Index("targetId")],
)
data class RuleTargetCrossRef(
    val ruleId: Long,
    val targetId: Long,
)

@Entity(tableName = "sessions")
data class SessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val endAt: Long,
)

@Entity(
    tableName = "session_targets",
    primaryKeys = ["sessionId", "targetId"],
    foreignKeys = [
        ForeignKey(
            entity = SessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("sessionId"), Index("targetId")],
)
data class SessionTargetCrossRef(
    val sessionId: Long,
    val targetId: Long,
)

@Entity(tableName = "grants")
data class GrantEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val scopePackage: String?,
    val expiresAt: Long,
    val source: String,
    val reason: String?,
    val createdAt: Long,
)

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val createdAt: Long,
    val ruleId: Long? = null,
)

@Entity(tableName = "events")
data class EventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val at: Long,
    val type: String,
    val packageName: String? = null,
    val detail: String? = null,
)

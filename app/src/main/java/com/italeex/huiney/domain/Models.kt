package com.italeex.huiney.domain

enum class TargetKind { APP, SITE }

data class Target(
    val id: Long,
    val kind: TargetKind,
    val value: String,
    val title: String,
)

data class Rule(
    val id: Long,
    val name: String,
    val enabled: Boolean,
    val daysMask: Int?,
    val startMinute: Int?,
    val endMinute: Int?,
    val targetIds: Set<Long>,
)

data class ManualSession(
    val id: Long,
    val label: String,
    val targetIds: Set<Long>,
    val endAt: Long,
)

enum class UnlockSource { BUTTON, NOTIFICATION }

data class UnlockGrant(
    val id: Long,
    val scopePackage: String?,
    val expiresAt: Long,
    val source: UnlockSource,
    val reason: String?,
    val createdAt: Long,
)

data class Note(
    val id: Long,
    val text: String,
    val createdAt: Long,
    val ruleId: Long? = null,
)

enum class EventType {
    SESSION_START,
    UNLOCK_GRANTED,
    UNLOCK_DENIED,
    BLOCKED_OPEN,
    NOTE_ADDED,
    NOTIFY_UNLOCK_OFFERED,
}

data class PolicySettings(
    val unlockDurationMin: Int = 5,
    val unlockCooldownSec: Int = 30,
    val maxUnlocksPerDay: Int = 6,
    val notifyPackages: Set<String> = setOf("org.telegram.messenger"),
    val notifyUnlockEnabled: Boolean = true,
)

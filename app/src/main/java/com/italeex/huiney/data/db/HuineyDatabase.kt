package com.italeex.huiney.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        TargetEntity::class,
        RuleEntity::class,
        RuleTargetCrossRef::class,
        SessionEntity::class,
        SessionTargetCrossRef::class,
        GrantEntity::class,
        NoteEntity::class,
        EventEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class HuineyDatabase : RoomDatabase() {
    abstract fun targetDao(): TargetDao
    abstract fun ruleDao(): RuleDao
    abstract fun sessionDao(): SessionDao
    abstract fun grantDao(): GrantDao
    abstract fun noteDao(): NoteDao
    abstract fun eventDao(): EventDao
}

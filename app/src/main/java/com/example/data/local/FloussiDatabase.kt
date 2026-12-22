package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        AccountEntity::class,
        TransactionEntity::class,
        SavingsGoalEntity::class,
        SavingRuleEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class FloussiDatabase : RoomDatabase() {
    abstract fun floussiDao(): FloussiDao

    companion object {
        @Volatile
        private var INSTANCE: FloussiDatabase? = null

        fun getInstance(context: Context): FloussiDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FloussiDatabase::class.java,
                    "floussi_local.db",
                ).build().also { INSTANCE = it }
            }
    }
}

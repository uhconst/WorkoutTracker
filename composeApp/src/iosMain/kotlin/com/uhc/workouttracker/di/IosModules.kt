package com.uhc.workouttracker.di

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.uhc.workouttracker.core.db.WorkoutTrackerDatabase
import kotlinx.coroutines.Dispatchers
import com.uhc.workouttracker.core.sync.BackgroundSyncScheduler
import com.uhc.workouttracker.core.sync.NoOpBackgroundSyncScheduler
import org.koin.dsl.module

val iosDatabaseModule = module {
    single<WorkoutTrackerDatabase> {
        Room.databaseBuilder<WorkoutTrackerDatabase>(name = "workout_tracker.db")
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.Default.limitedParallelism(1))
            .addMigrations(WorkoutTrackerDatabase.MIGRATION_1_2, WorkoutTrackerDatabase.MIGRATION_2_3, WorkoutTrackerDatabase.MIGRATION_3_4, WorkoutTrackerDatabase.MIGRATION_4_5, WorkoutTrackerDatabase.MIGRATION_5_6)
            .build()
    }
    // No background execution hook here: pending uploads are retried on launch and while the app is open.
    single<BackgroundSyncScheduler> { NoOpBackgroundSyncScheduler }
}

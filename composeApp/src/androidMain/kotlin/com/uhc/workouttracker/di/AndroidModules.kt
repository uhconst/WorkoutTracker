package com.uhc.workouttracker.di

import androidx.room.Room
import com.uhc.workouttracker.core.db.WorkoutTrackerDatabase
import com.uhc.workouttracker.core.sync.AndroidBackgroundSyncScheduler
import com.uhc.workouttracker.core.sync.BackgroundSyncScheduler
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val androidDatabaseModule = module {
    single<WorkoutTrackerDatabase> {
        Room.databaseBuilder<WorkoutTrackerDatabase>(
            context = androidContext(),
            name = "workout_tracker.db"
        ).addMigrations(
            WorkoutTrackerDatabase.MIGRATION_1_2,
            WorkoutTrackerDatabase.MIGRATION_2_3,
            WorkoutTrackerDatabase.MIGRATION_3_4,
            WorkoutTrackerDatabase.MIGRATION_4_5,
            WorkoutTrackerDatabase.MIGRATION_5_6
        ).build()
    }
    // WorkManager retries pending uploads once the network is back, even if the app was closed.
    single<BackgroundSyncScheduler> { AndroidBackgroundSyncScheduler(androidContext()) }
}

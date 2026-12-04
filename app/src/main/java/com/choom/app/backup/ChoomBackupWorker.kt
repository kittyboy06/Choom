package com.choom.app.backup

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.choom.app.core.datastore.BackupFrequency
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@EntryPoint
@InstallIn(SingletonComponent::class)
interface BackupWorkerEntryPoint {
    fun backupManager(): ChoomBackupManager
}

class ChoomBackupWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val entryPoint = EntryPointAccessors.fromApplication(
            applicationContext,
            BackupWorkerEntryPoint::class.java
        )
        return when (entryPoint.backupManager().exportAutomaticBackup()) {
            is BackupExportOutcome.Success -> Result.success()
            is BackupExportOutcome.Error -> Result.retry()
        }
    }
}

@Singleton
class ChoomBackupScheduler @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun schedule(frequency: BackupFrequency) {
        val workManager = WorkManager.getInstance(context)
        if (frequency == BackupFrequency.MANUAL) {
            workManager.cancelUniqueWork(WORK_NAME)
            return
        }

        val intervalDays = when (frequency) {
            BackupFrequency.DAILY -> 1L
            BackupFrequency.WEEKLY -> 7L
            BackupFrequency.MONTHLY -> 30L
            BackupFrequency.MANUAL -> return
        }

        val constraints = Constraints.Builder()
            .setRequiresBatteryNotLow(true)
            .build()

        val request = PeriodicWorkRequestBuilder<ChoomBackupWorker>(intervalDays, TimeUnit.DAYS)
            .setConstraints(constraints)
            .build()

        workManager.enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    companion object {
        const val WORK_NAME = "choom_auto_backup"
    }
}

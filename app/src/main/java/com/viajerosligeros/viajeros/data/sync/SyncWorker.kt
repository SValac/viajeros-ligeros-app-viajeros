package com.viajerosligeros.viajeros.data.sync

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.viajerosligeros.viajeros.ViajerosApp
import java.util.concurrent.TimeUnit

/** Refreshes the saved trip and its pictures; Android runs it only with internet, even with the app closed. */
class SyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result =
        if ((applicationContext as ViajerosApp).offlineSync.syncInBackground()) Result.success() else Result.retry()

    companion object {
        private const val PERIODIC = "trip-sync-periodic"

        /** Every 6 h while a trip is saved; scheduling it again keeps the running schedule. */
        fun schedulePeriodic(context: Context) {
            val online = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
            val request = PeriodicWorkRequestBuilder<SyncWorker>(6, TimeUnit.HOURS).setConstraints(online).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(PERIODIC, ExistingPeriodicWorkPolicy.KEEP, request)
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(PERIODIC)
        }
    }
}

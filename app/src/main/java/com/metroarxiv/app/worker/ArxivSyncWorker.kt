package com.metroarxiv.app.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.metroarxiv.app.MetroArxivApp
import java.util.concurrent.TimeUnit

class ArxivSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as MetroArxivApp
        val prefs = app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedCategories = prefs.getStringSet(KEY_SYNC_CATEGORIES, null)
            ?.filter { it.isNotBlank() }
            ?.sorted()
        return try {
            if (savedCategories.isNullOrEmpty()) {
                app.arxivFetcher.syncRecentPapers()
            } else {
                savedCategories.forEach { category ->
                    app.arxivFetcher.syncRecentPapers(category = category)
                }
            }
            prefs.edit().putLong(KEY_LAST_SYNCED_MS, System.currentTimeMillis()).apply()
            Result.success()
        } catch (_: Exception) {
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "metro_arxiv_wifi_sync"
        const val PREFS_NAME = "metro_arxiv_prefs"
        const val KEY_LAST_SYNCED_MS = "last_synced_at_ms"
        const val KEY_SYNC_CATEGORIES = "sync_categories"

        fun schedulePeriodicSync(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.UNMETERED)
                .build()

            val request = PeriodicWorkRequestBuilder<ArxivSyncWorker>(6, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}

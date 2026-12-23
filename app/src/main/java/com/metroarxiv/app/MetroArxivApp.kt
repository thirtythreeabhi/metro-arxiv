package com.metroarxiv.app

import android.app.Application
import com.metroarxiv.app.data.AppDatabase
import com.metroarxiv.app.network.ArxivFetcher
import com.metroarxiv.app.worker.ArxivSyncWorker

class MetroArxivApp : Application() {
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val arxivFetcher: ArxivFetcher by lazy { ArxivFetcher(this, database.paperDao()) }

    override fun onCreate() {
        super.onCreate()
        // Only initialize WorkManager in the main process (not isolated services like PdfDocumentService).
        if (getProcessName() == packageName) {
            ArxivSyncWorker.schedulePeriodicSync(this)
        }
    }
}

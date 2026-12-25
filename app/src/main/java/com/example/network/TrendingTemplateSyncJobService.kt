package com.example.network

import android.app.job.JobParameters
import android.app.job.JobService
import com.example.ai.configureAppCheck
import com.example.data.AutoTrendingTemplateSyncManager
import com.example.data.LocalPreferencesStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Periodic background Android JobService that keeps trending starter templates refreshed
 * automatically on unmetered/metered internet connectivity without manual user taps.
 */
class TrendingTemplateSyncJobService : JobService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var runningJob: Job? = null

    override fun onStartJob(params: JobParameters?): Boolean {
        val appCtx = applicationContext
        if (!LocalPreferencesStore(appCtx).isAutoTrendingSyncEnabled()) {
            return false
        }
        runningJob?.cancel()
        runningJob = serviceScope.launch {
            try {
                configureAppCheck(appCtx, null)
                val cache = AutoTrendingTemplateSyncManager.loadCachedSnapshot(appCtx)
                if (cache.templates.isEmpty() || AutoTrendingTemplateSyncManager.isCacheStale(cache.syncedAtMs)) {
                    AutoTrendingTemplateSyncManager.syncNow(appCtx, publishToCloud = true)
                }
            } finally {
                jobFinished(params, false)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean {
        runningJob?.cancel()
        return true
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}

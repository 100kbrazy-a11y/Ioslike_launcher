package com.example.search.index

import android.content.Context
import android.os.SystemClock
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.search.SearchServices
import java.util.concurrent.TimeUnit

/**
 * Background indexing.
 *  quick: reads contacts, calendar and file lists (fast, names only), then embeds a small batch
 *  deep:  extracts text from documents / screenshots (OCR) and embeds everything still waiting
 */
class IndexWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val mode = inputData.getString(KEY_MODE) ?: MODE_QUICK
        return try {
            val s = SearchServices.get(applicationContext)
            s.ensureLoaded()
            val db = s.db
            var changed = false
            try { if (s.contactsIndexer.sync()) { changed = true; s.indexedProvider.invalidate() } } catch (_: Exception) {}
            try { if (s.calendarIndexer.sync()) changed = true } catch (_: Exception) {}
            try { if (s.filesIndexer.sync()) changed = true } catch (_: Exception) {}

            val deadline = SystemClock.elapsedRealtime() + if (mode == MODE_DEEP) 6 * 60_000L else 25_000L
            var needMore = false

            if (mode == MODE_DEEP) {
                s.deepIndexer.run(400, deadline)
                needMore = db.items().pendingDeepCount() > 0
            }

            // embed what is waiting (names first; document text was added by the deep pass above)
            val perBatch = if (mode == MODE_DEEP) 300 else 120
            while (SystemClock.elapsedRealtime() < deadline) {
                val n = s.semantic.embedPending(perBatch)
                if (n == 0) break
                if (mode != MODE_DEEP) { needMore = n >= perBatch; break }
            }
            if (mode == MODE_QUICK && (changed || needMore)) IndexScheduler.requestDeep(applicationContext)
            if (mode == MODE_DEEP && (needMore || db.items().needingEmbedding(s.engine.name, 1).isNotEmpty())) {
                IndexScheduler.requestDeep(applicationContext, delayMinutes = 2, chain = true)
            }
            Result.success()
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Throwable) {
            Result.retry()
        }
    }

    companion object {
        const val KEY_MODE = "mode"
        const val MODE_QUICK = "quick"
        const val MODE_DEEP = "deep"
    }
}

object IndexScheduler {
    private const val PERIODIC_QUICK = "search_index_quick_periodic"
    private const val PERIODIC_DEEP = "search_index_deep_periodic"
    private const val ONCE_QUICK = "search_index_quick_once"
    private const val ONCE_DEEP = "search_index_deep_once"

    fun schedule(context: Context) {
        val wm = try { WorkManager.getInstance(context) } catch (_: Throwable) { return }
        val quickCons = Constraints.Builder().setRequiresBatteryNotLow(true).build()
        wm.enqueueUniquePeriodicWork(
            PERIODIC_QUICK, ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<IndexWorker>(6, TimeUnit.HOURS)
                .setConstraints(quickCons)
                .setInputData(workDataOf(IndexWorker.KEY_MODE to IndexWorker.MODE_QUICK))
                .build()
        )
        val deepCons = Constraints.Builder().setRequiresBatteryNotLow(true).setRequiresDeviceIdle(true).build()
        wm.enqueueUniquePeriodicWork(
            PERIODIC_DEEP, ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<IndexWorker>(12, TimeUnit.HOURS)
                .setConstraints(deepCons)
                .setInputData(workDataOf(IndexWorker.KEY_MODE to IndexWorker.MODE_DEEP))
                .build()
        )
        requestQuick(context, delaySeconds = 4)
    }

    /** several change events in a row collapse into one run (the latest request replaces the waiting one) */
    fun requestQuick(context: Context, delaySeconds: Long = 20) {
        val wm = try { WorkManager.getInstance(context) } catch (_: Throwable) { return }
        wm.enqueueUniqueWork(
            ONCE_QUICK, ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<IndexWorker>()
                .setInitialDelay(delaySeconds, TimeUnit.SECONDS)
                .setInputData(workDataOf(IndexWorker.KEY_MODE to IndexWorker.MODE_QUICK))
                .build()
        )
    }

    fun requestDeep(context: Context, delayMinutes: Long = 1, chain: Boolean = false) {
        val wm = try { WorkManager.getInstance(context) } catch (_: Throwable) { return }
        wm.enqueueUniqueWork(
            ONCE_DEEP, if (chain) ExistingWorkPolicy.APPEND_OR_REPLACE else ExistingWorkPolicy.KEEP,
            OneTimeWorkRequestBuilder<IndexWorker>()
                .setInitialDelay(delayMinutes, TimeUnit.MINUTES)
                .setConstraints(Constraints.Builder().setRequiresBatteryNotLow(true).build())
                .setBackoffCriteria(BackoffPolicy.LINEAR, 5, TimeUnit.MINUTES)
                .setInputData(workDataOf(IndexWorker.KEY_MODE to IndexWorker.MODE_DEEP))
                .build()
        )
    }
}

package com.chinacallerid

import android.app.Application
import android.util.Log
import com.chinacallerid.caller.CallerRegionDatabase

/** Prepares the local caller-region index away from the main/UI thread. */
class CallerIdApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        Thread({
            runCatching { CallerRegionDatabase.initialize(this) }
                .onFailure { Log.e(TAG, "Caller-region database initialization failed", it) }
        }, "caller-region-db-warmup").apply { isDaemon = true }.start()
    }

    companion object {
        private const val TAG = "ChinaCallerID"
    }
}

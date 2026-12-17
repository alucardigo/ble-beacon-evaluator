package com.alucardigo.blebeaconevaluator

import android.app.Application
import com.alucardigo.blebeaconevaluator.sync.SyncManager

class BeaconEvaluatorApp : Application() {
    override fun onCreate() {
        super.onCreate()
        SyncManager.schedule(this)
    }
}

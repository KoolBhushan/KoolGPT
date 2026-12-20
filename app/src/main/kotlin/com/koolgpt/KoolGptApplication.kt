package com.koolgpt

import android.app.Application
import com.koolgpt.core.common.DispatcherProvider
import com.koolgpt.domain.engine.InferenceEngine
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@HiltAndroidApp
class KoolGptApplication : Application() {

    @Inject
    lateinit var inferenceEngine: InferenceEngine

    @Inject
    lateinit var dispatchers: DispatcherProvider

    private val appScope by lazy {
        CoroutineScope(SupervisorJob() + dispatchers.io)
    }

    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        // Unload on genuine memory pressure (RUNNING_CRITICAL=15 or MODERATE/COMPLETE >= 60),
        // without unloading on normal UI_HIDDEN=20 app switches.
        val shouldUnload = level == TRIM_MEMORY_RUNNING_CRITICAL || level >= TRIM_MEMORY_MODERATE
        if (shouldUnload && ::inferenceEngine.isInitialized && inferenceEngine.isModelLoaded()) {
            Timber.i("Memory trim (level=%d): unloading active model to free RAM", level)
            appScope.launch {
                inferenceEngine.unloadModel()
            }
        }
    }
}

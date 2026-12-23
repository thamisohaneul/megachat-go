package com.example

import android.app.Application
import android.util.Log
import coil.ImageLoader
import coil.ImageLoaderFactory
import com.example.cache.SmartMediaCacheManager
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class MegaApplication : Application(), ImageLoaderFactory {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        try {
            val apps = FirebaseApp.getApps(this)
            if (apps.isEmpty()) {
                val initialized = FirebaseApp.initializeApp(this)
                Log.i("PUSH_REG", "FirebaseApp initialized in MegaApplication: success=${initialized != null}")
            } else {
                Log.i("PUSH_REG", "FirebaseApp already initialized in MegaApplication (count=${apps.size})")
            }
        } catch (t: Throwable) {
            Log.e("PUSH_REG", "FirebaseApp init failed in MegaApplication (${t::class.java.name}): ${t.message}", t)
        }
        appScope.launch {
            try {
                SmartMediaCacheManager.runStartupMaintenance(applicationContext)
            } catch (t: Throwable) {
                Log.w("PUSH_REG", "Startup cache maintenance failed (${t::class.java.name}): ${t.message}")
            }
        }
    }

    override fun newImageLoader(): ImageLoader {
        return SmartMediaCacheManager.createImageLoader(this)
    }
}

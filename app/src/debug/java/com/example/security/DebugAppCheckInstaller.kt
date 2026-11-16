package com.example.security

import android.util.Log
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

class DebugAppCheckInstaller : AppCheckInstaller {
    override fun install() {
        try {
            val appCheck = FirebaseAppCheck.getInstance()
            appCheck.installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            Log.i(TAG, "Firebase App Check initialized with DebugAppCheckProviderFactory.")
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to initialize Firebase App Check debug provider: ${t.message}", t)
        }
    }

    companion object {
        private const val TAG = "AppCheckInstaller"
    }
}

val defaultAppCheckInstaller: AppCheckInstaller = DebugAppCheckInstaller()

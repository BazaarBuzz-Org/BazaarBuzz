package com.example.security

import android.util.Log
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory

class PlayIntegrityAppCheckInstaller : AppCheckInstaller {
    override fun install() {
        try {
            val appCheck = FirebaseAppCheck.getInstance()
            appCheck.installAppCheckProviderFactory(
                PlayIntegrityAppCheckProviderFactory.getInstance()
            )
            Log.i(TAG, "Firebase App Check initialized with PlayIntegrityAppCheckProviderFactory.")
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to initialize Firebase App Check Play Integrity provider: ${t.message}", t)
        }
    }

    companion object {
        private const val TAG = "AppCheckInstaller"
    }
}

val defaultAppCheckInstaller: AppCheckInstaller = PlayIntegrityAppCheckInstaller()

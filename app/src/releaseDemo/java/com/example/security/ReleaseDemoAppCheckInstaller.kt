package com.example.security

import android.util.Log
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

/**
 * App Check installer for the signed releaseDemo variant.
 * Enables physical device sideloading with full cryptographic release signing
 * while connecting to Firebase App Check via a registered device debug token.
 */
class ReleaseDemoAppCheckInstaller : AppCheckInstaller {
    override fun install() {
        try {
            val appCheck = FirebaseAppCheck.getInstance()
            appCheck.installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            Log.i(TAG, "Firebase App Check initialized with DebugAppCheckProviderFactory for releaseDemo.")
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to initialize Firebase App Check debug provider: ${t.message}", t)
        }
    }

    companion object {
        private const val TAG = "AppCheckInstaller"
    }
}

val defaultAppCheckInstaller: AppCheckInstaller = ReleaseDemoAppCheckInstaller()

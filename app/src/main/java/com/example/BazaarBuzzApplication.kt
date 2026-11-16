package com.example

import android.app.Application
import android.util.Log
import com.example.security.defaultAppCheckInstaller
import com.google.firebase.FirebaseApp

class BazaarBuzzApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        try {
            FirebaseApp.initializeApp(this)
            Log.i(TAG, "FirebaseApp initialized.")
        } catch (t: Throwable) {
            Log.e(TAG, "FirebaseApp initialization failed: ${t.message}", t)
        }

        defaultAppCheckInstaller.install()
    }

    companion object {
        private const val TAG = "BazaarBuzzApplication"
    }
}

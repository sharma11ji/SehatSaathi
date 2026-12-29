package com.example

import android.app.Application
import com.example.services.ReminderScheduler
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings

class SehatSaathiApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Configure Firestore offline-first persistent cache for the named database
        if (FirebaseApp.getApps(this).isNotEmpty()) {
            val databaseId = getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(databaseId)
            val settings = FirebaseFirestoreSettings.Builder()
                .setLocalCacheSettings(
                    PersistentCacheSettings.newBuilder()
                        .setSizeBytes(50L * 1024L * 1024L)
                        .build()
                )
                .build()
            runCatching { db.firestoreSettings = settings }
        }

        ReminderScheduler.createNotificationChannel(this)
    }
}

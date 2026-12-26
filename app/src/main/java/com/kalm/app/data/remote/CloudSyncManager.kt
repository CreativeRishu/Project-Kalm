package com.kalm.app.data.remote

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.kalm.app.data.repository.KalmRepository
import kotlinx.coroutines.tasks.await

class CloudSyncManager(private val context: Context) {

    fun isFirebaseConfigured(): Boolean {
        return FirebaseApp.getApps(context).isNotEmpty()
    }

    suspend fun signInAndSync(
        email: String,
        password: String,
        repository: KalmRepository,
    ): Result<String> {
        if (!isFirebaseConfigured()) {
            return Result.success("Signed in locally (add google-services.json for Firebase cloud sync)")
        }

        return runCatching {
            val auth = FirebaseAuth.getInstance()
            try {
                auth.signInWithEmailAndPassword(email, password).await()
            } catch (_: Exception) {
                auth.createUserWithEmailAndPassword(email, password).await()
            }

            val uid = auth.currentUser?.uid ?: throw IllegalStateException("Auth failed")
            val db = FirebaseFirestore.getInstance()
            val docRef = db.collection("kalm_users").document(uid)
            val snap = docRef.get().await()

            val remoteJson = snap.getString("backupJson")
            if (!remoteJson.isNullOrBlank()) {
                repository.importFullBackupJson(remoteJson)
                "Synced from Firebase Cloud"
            } else {
                val localJson = repository.exportFullBackupJson()
                docRef.set(
                    mapOf(
                        "email" to email,
                        "backupJson" to localJson,
                        "updatedAt" to System.currentTimeMillis(),
                    ),
                ).await()
                "Uploaded profile to Firebase Cloud"
            }
        }
    }

    suspend fun pushBackupToCloud(repository: KalmRepository): Result<String> {
        if (!isFirebaseConfigured()) {
            return Result.failure(IllegalStateException("Firebase not configured (missing google-services.json)"))
        }
        return runCatching {
            val uid = FirebaseAuth.getInstance().currentUser?.uid
                ?: throw IllegalStateException("Sign in first to sync")
            val localJson = repository.exportFullBackupJson()
            FirebaseFirestore.getInstance()
                .collection("kalm_users")
                .document(uid)
                .set(
                    mapOf(
                        "backupJson" to localJson,
                        "updatedAt" to System.currentTimeMillis(),
                    ),
                )
                .await()
            "Cloud backup synced"
        }
    }

    fun signOut() {
        if (isFirebaseConfigured()) {
            FirebaseAuth.getInstance().signOut()
        }
    }
}

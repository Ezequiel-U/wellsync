package com.example.proyectoricarte.util

import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

object FirebaseDebug {
    fun checkFirebaseConfiguration() {
        try {
            val firebaseApp = FirebaseApp.getInstance()
            Log.d("FirebaseDebug", "FirebaseApp name: ${firebaseApp.name}")
            Log.d("FirebaseDebug", "FirebaseApp options projectId: ${firebaseApp.options.projectId}")

            val auth = FirebaseAuth.getInstance()
            Log.d("FirebaseDebug", "FirebaseAuth instance: $auth")

            val firestore = FirebaseFirestore.getInstance()
            Log.d("FirebaseDebug", "Firestore instance: $firestore")

        } catch (e: Exception) {
            Log.e("FirebaseDebug", "Firebase configuration error: ${e.message}", e)
        }
    }
}
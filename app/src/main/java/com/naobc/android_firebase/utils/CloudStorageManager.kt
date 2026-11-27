package com.naobc.android_firebase.utils

import android.content.Context
import android.net.Uri
import android.util.Log
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageReference
import kotlinx.coroutines.tasks.await

class CloudStorageManager(context: Context) {
    private val storageRef = FirebaseStorage.getInstance().reference
    private val authManager = AuthManager(context)
    private val userId = authManager.getCurrentUser()?.uid

    fun getStorageReference(): StorageReference {
        return storageRef.child("photos").child(userId ?: "")
    }

    suspend fun uploadFile(fileName: String, filePath: Uri) {
        getStorageReference().child(fileName).putFile(filePath).await()
    }

    suspend fun getUserImages(): List<String> {
        return try {
            val listResult = getStorageReference().listAll().await()
            listResult.items.map { it.downloadUrl.await().toString() }
        } catch (e: Exception) {
            Log.e("CloudStorageManager", "Error al listar imágenes", e)
            emptyList()
        }
    }
}

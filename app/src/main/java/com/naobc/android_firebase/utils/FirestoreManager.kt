package com.naobc.android_firebase.utils

import android.content.Context
import android.util.Log
import com.google.firebase.firestore.FirebaseFirestore
import com.naobc.android_firebase.model.Note
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class FirestoreManager(context: Context) {
    private val firestore = FirebaseFirestore.getInstance()

    private val auth = AuthManager(context)
    private val userId = auth.getCurrentUser()?.uid

    suspend fun addNote(note: Note) {
        note.userId = userId.toString()
        firestore.collection("notes").add(note).await()
    }

    suspend fun updateNote(note: Note) {
        val noteRef = note.id?.let { firestore.collection("notes").document(it) }
        noteRef?.set(note)?.await()
    }

    suspend fun deleteNote(noteId: String) {
        firestore.collection("notes").document(noteId).delete().await()
    }

    // Se ordena en la app para no necesitar un índice compuesto en Firestore.
    fun getNotesFlow(): Flow<List<Note>> = callbackFlow {
        val subscription = firestore.collection("notes")
            .whereEqualTo("userId", userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("FirestoreManager", "Error al leer notas", error)
                    return@addSnapshotListener
                }
                val notes = snapshot?.documents?.mapNotNull { document ->
                    document.toObject(Note::class.java)?.also { it.id = document.id }
                }?.sortedBy { it.title.lowercase() } ?: emptyList()
                trySend(notes)
            }
        awaitClose { subscription.remove() }
    }
}

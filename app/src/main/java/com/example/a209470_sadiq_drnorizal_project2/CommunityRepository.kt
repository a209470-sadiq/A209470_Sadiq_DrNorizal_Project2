package com.example.a209470_sadiq_drnorizal_project2

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query

// FIREBASE FIRESTORE = cloud data shared by all users of the app.
// Collection "shared_systems" -> one document per shared system.

object CommunityRepository {
    private const val COLLECTION = "shared_systems"

    private fun collection() = FirebaseFirestore.getInstance().collection(COLLECTION)

    /** Same name + city always gives the same id, so sharing again UPDATES your entry. */
    private fun docId(p: SolarProfile): String =
        "${p.name}_${p.city}".lowercase().replace(Regex("[^a-z0-9]+"), "_")

    /** CREATE / UPDATE: push my system to the community board. */
    fun share(profile: SolarProfile, onDone: (Boolean, String?) -> Unit) {
        val data = hashMapOf<String, Any>(
            "name" to profile.name,
            "city" to profile.city,
            "systemKw" to profile.systemKw,
            "dailyKwh" to profile.dailyKwh,
            "sunHours" to profile.sunHours,
            "timestamp" to System.currentTimeMillis(),
        )
        collection().document(docId(profile)).set(data)
            .addOnSuccessListener { onDone(true, null) }
            .addOnFailureListener { onDone(false, it.message) }
    }

    /** DELETE: remove my entry from the board. */
    fun remove(profile: SolarProfile, onDone: (Boolean, String?) -> Unit) {
        collection().document(docId(profile)).delete()
            .addOnSuccessListener { onDone(true, null) }
            .addOnFailureListener { onDone(false, it.message) }
    }

    /**
     * READ (live): calls [onChange] now and again every time anyone changes the board.
     * Remove the returned registration when the screen is closed.
     */
    fun listen(onChange: (List<SharedSystem>) -> Unit, onError: (String) -> Unit): ListenerRegistration =
        collection()
            .orderBy("dailyKwh", Query.Direction.DESCENDING)
            .limit(50)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    onError(error.message ?: "Unknown error")
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(SharedSystem::class.java)?.copy(id = doc.id)
                } ?: emptyList()
                onChange(list)
            }
}

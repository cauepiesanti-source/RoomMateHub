package com.example.roommatehub.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.functions.FirebaseFunctions
import kotlinx.coroutines.tasks.await

enum class InterestState(val label: String) {
    AVAILABLE("Manifestar interesse"),
    PENDING("Interesse manifestado"),
    APPROVED("Interesse aprovado"),
    REJECTED("Interesse rejeitado"),
    REJECTED_BLOCKED("Interesse rejeitado")
}

/** Server-authoritative operations; never read private user profiles directly. */
class InterestRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val functions: FirebaseFunctions = FirebaseFunctions.getInstance("us-central1")
) {
    private fun checkSession(tenantId: String) {
        val user = auth.currentUser
        require(user?.uid == tenantId && user.isEmailVerified) {
            "Sessão Tenant indisponível."
        }
    }

    suspend fun states(tenantId: String, listingIds: List<String>): Map<String, InterestState> {
        val result = mutableMapOf<String, InterestState>()
        for (batch in listingIds.distinct().chunked(50)) {
            checkSession(tenantId)
            val data = functions.getHttpsCallable("getInterestStates")
                .call(mapOf("listingIds" to batch)).await().data as? Map<*, *>
                ?: error("Resposta inválida.")
            checkSession(tenantId)
            val rows = data["states"] as? List<*> ?: error("Resposta inválida.")
            val parsed = rows.associate { row ->
                val item = row as? Map<*, *> ?: error("Resposta inválida.")
                val id = item["listingId"] as? String ?: error("ID inválido.")
                val state = InterestState.valueOf(item["state"] as? String ?: error("Estado inválido."))
                id to state
            }
            require(rows.size == batch.size && parsed.keys == batch.toSet())
            result.putAll(parsed)
        }
        return result
    }

    suspend fun manifest(tenantId: String, listingId: String): InterestState {
        checkSession(tenantId)
        val data = functions.getHttpsCallable("manifestInterest")
            .call(mapOf("listingId" to listingId, "consentVersion" to 1))
            .await().data as? Map<*, *> ?: error("Resposta inválida.")
        checkSession(tenantId)
        require(data["listingId"] == listingId)
        return InterestState.valueOf(data["state"] as? String ?: error("Estado inválido."))
            .also { require(it != InterestState.AVAILABLE) }
    }
}

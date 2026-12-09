package com.example.roommatehub.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.functions.FirebaseFunctions
import kotlinx.coroutines.tasks.await

enum class InterestState(val label: String) {
    CLOSED("Encerrada"),
    AVAILABLE("Manifestar interesse"),
    PENDING("Interesse manifestado"),
    APPROVED("Interesse aprovado"),
    REJECTED("Interesse rejeitado"),
    REJECTED_BLOCKED("Interesse rejeitado")
}

data class InterestRow(
    val requestId: String,
    val generationId: String,
    val listingId: String,
    val title: String,
    val locality: String,
    val status: InterestState,
    val createdAt: Long,
    val decidedAt: Long?,
    val expiresAt: Long,
    val contactExpiresAt: Long?,
    val tenant: Map<String, Any?>?,
    val serverDeadlineElapsed: Long,
    val contactDeadlineElapsed: Long?,
    val listingDeleted: Boolean,
    val closedAt: Long?
)

data class OwnerContact(val method: String, val value: String, val deadlineElapsed: Long)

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

    private suspend fun call(uid: String, name: String, args: Map<String, Any?>): Map<*, *> {
        checkSession(uid)
        val result = functions.getHttpsCallable(name).call(args).await().data as? Map<*, *>
            ?: error("Resposta inválida.")
        checkSession(uid)
        return result
    }

    suspend fun list(uid: String, owner: Boolean): List<InterestRow> {
        val rows = linkedMapOf<String, InterestRow>()
        var cursor: Map<*, *>? = null
        var pages = 0
        do {
            check(++pages <= 200) { "Limite de consulta excedido." }
            val started = android.os.SystemClock.elapsedRealtime()
            val result = call(uid, if (owner) "listOwnerInterests" else "listTenantInterests",
                mapOf("cursor" to cursor))
            val now = (result["serverNow"] as Number).toLong()
            val items = result["rows"] as List<*>
            for (item in items) {
                val m = item as Map<*, *>
                fun str(key: String) = m[key] as String
                fun millis(key: String) = (m[key] as? Number)?.toLong()
                val expiry = requireNotNull(millis("expiresAt"))
                val contactExpiry = millis("contactExpiresAt")
                val tenant = (m["tenant"] as? Map<*, *>)?.entries?.associate { (k, v) -> (k as String) to v }
                val row = InterestRow(str("requestId"), str("generationId"), str("listingId"),
                    str("title"), str("locality"), InterestState.valueOf(str("status")),
                    requireNotNull(millis("createdAt")), millis("decidedAt"), expiry,
                    contactExpiry, tenant, started + (expiry - now).coerceAtLeast(0),
                    contactExpiry?.let { started + (it - now).coerceAtLeast(0) },
                    m["listingDeleted"] == true, millis("closedAt"))
                rows[row.requestId] = row
            }
            cursor = result["next"] as? Map<*, *>
        } while (cursor != null)
        return rows.values.toList()
    }

    suspend fun cancel(uid: String, row: InterestRow) {
        require(call(uid, "cancelInterest", mapOf("requestId" to row.requestId,
            "generationId" to row.generationId))["ok"] == true)
    }

    suspend fun decide(uid: String, row: InterestRow, approved: Boolean) {
        require(call(uid, "decideInterest", mapOf("requestId" to row.requestId,
            "generationId" to row.generationId, "decision" to if (approved) "APPROVED" else "REJECTED"))["ok"] == true)
    }

    suspend fun contact(uid: String, row: InterestRow): OwnerContact {
        val started = android.os.SystemClock.elapsedRealtime()
        val data = call(uid, "getOwnerContact", mapOf("requestId" to row.requestId,
            "generationId" to row.generationId))
        val remaining = (data["remainingMs"] as Number).toLong()
        require(remaining in 1..86_400_000)
        return OwnerContact(data["method"] as String, data["value"] as String, started + remaining)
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

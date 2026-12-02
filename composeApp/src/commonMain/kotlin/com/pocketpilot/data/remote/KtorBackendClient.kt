package com.pocketpilot.data.remote

import com.pocketpilot.domain.sync.SyncOperationItem
import com.pocketpilot.domain.sync.SyncTransport
import com.pocketpilot.domain.sync.SyncTransportResponse
import com.pocketpilot.intelligence.ai.CloudAiProvider
import com.pocketpilot.intelligence.ai.RedactedAiContext
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class ClientSyncPushRequest(
    val deviceId: String,
    val idempotencyKey: String,
    val entityType: String,
    val entityId: String,
    val operationType: String,
    val entityVersion: Long,
    val payloadJson: String,
)

@Serializable
data class ClientSyncPushResponse(
    val status: String,
    val remoteVersion: Long? = null,
    val remoteSummary: String? = null,
)

@Serializable
data class ClientAiExplainRequest(
    val sanitizedQuestion: String,
    val savingsRatePercent: Int,
    val topCategories: List<String>,
    val localBaselineAnswer: String,
)

@Serializable
data class ClientAiExplainResponse(
    val explanation: String,
    val providerMode: String,
)

object PocketPilotHttpClient {
    fun create(): HttpClient = HttpClient {
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
    }
}

class KtorSyncTransport(
    private val httpClient: HttpClient,
    private val baseUrl: String,
    private val deviceIdProvider: () -> String,
    private val accessTokenProvider: () -> String?,
) : SyncTransport {

    override val isRemoteConfigured: Boolean
        get() = baseUrl.isNotBlank() && !accessTokenProvider().isNullOrBlank()

    override suspend fun push(operation: SyncOperationItem): SyncTransportResponse {
        val token = accessTokenProvider()
            ?: return SyncTransportResponse.TransientFailure("UNAUTHENTICATED")

        return runCatching {
            val response = httpClient.post("${baseUrl.trimEnd('/')}/api/v1/sync/push") {
                header(HttpHeaders.Authorization, "Bearer $token")
                contentType(ContentType.Application.Json)
                setBody(
                    ClientSyncPushRequest(
                        deviceId = deviceIdProvider(),
                        idempotencyKey = operation.idempotencyKey,
                        entityType = operation.entityType.name,
                        entityId = operation.entityId,
                        operationType = operation.operationType.name,
                        entityVersion = operation.entityVersion,
                        payloadJson = operation.payloadJson,
                    ),
                )
            }

            when (response.status) {
                HttpStatusCode.OK, HttpStatusCode.Created -> {
                    val body = response.body<ClientSyncPushResponse>()
                    when (body.status) {
                        "ACCEPTED" -> SyncTransportResponse.Accepted
                        "ALREADY_APPLIED" -> SyncTransportResponse.AlreadyApplied
                        "CONFLICT" -> SyncTransportResponse.Conflict(
                            remoteVersion = body.remoteVersion ?: (operation.entityVersion + 1L),
                            remoteSummary = body.remoteSummary ?: "Remote conflict",
                        )
                        "REJECTED_TOMBSTONE" -> SyncTransportResponse.PermanentFailure("REJECTED_TOMBSTONE")
                        else -> SyncTransportResponse.TransientFailure("UNKNOWN_STATUS")
                    }
                }
                HttpStatusCode.Unauthorized -> SyncTransportResponse.TransientFailure("UNAUTHORIZED")
                HttpStatusCode.Forbidden -> SyncTransportResponse.PermanentFailure("SYNC_CONSENT_REVOKED")
                HttpStatusCode.BadRequest -> SyncTransportResponse.PermanentFailure("INVALID_PAYLOAD")
                else -> SyncTransportResponse.TransientFailure("HTTP_${response.status.value}")
            }
        }.getOrElse {
            SyncTransportResponse.TransientFailure("NETWORK_ERROR")
        }
    }
}

class KtorCloudAiProvider(
    private val httpClient: HttpClient,
    private val baseUrl: String,
    private val accessTokenProvider: () -> String?,
) : CloudAiProvider {
    override val providerName: String = "PocketPilot Ktor AI Proxy"
    override val modelName: String = "Server-Proxied"

    override suspend fun generateExplanation(
        sanitizedQuestion: String,
        redactedContext: RedactedAiContext,
        localBaselineAnswer: String,
    ): String {
        val token = accessTokenProvider()
            ?: throw IllegalStateException("Not authenticated with optional backend")

        val response = httpClient.post("${baseUrl.trimEnd('/')}/api/v1/ai/explain") {
            header(HttpHeaders.Authorization, "Bearer $token")
            contentType(ContentType.Application.Json)
            setBody(
                ClientAiExplainRequest(
                    sanitizedQuestion = sanitizedQuestion.take(500),
                    savingsRatePercent = redactedContext.savingsRatePercent,
                    topCategories = redactedContext.topCategories,
                    localBaselineAnswer = localBaselineAnswer.take(2000),
                ),
            )
        }
        if (response.status != HttpStatusCode.OK) {
            throw IllegalStateException("AI proxy returned HTTP ${response.status.value}")
        }
        return response.body<ClientAiExplainResponse>().explanation
    }
}

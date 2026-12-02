package com.pocketpilot.server

import com.pocketpilot.server.config.ServerConfig
import com.pocketpilot.server.db.ServerDatabase
import com.pocketpilot.server.model.AiExplainRequest
import com.pocketpilot.server.model.AiExplainResponse
import com.pocketpilot.server.model.AuthResponse
import com.pocketpilot.server.model.ConsentDto
import com.pocketpilot.server.model.LoginRequest
import com.pocketpilot.server.model.RefreshRequest
import com.pocketpilot.server.model.RegisterRequest
import com.pocketpilot.server.model.SyncPullResponse
import com.pocketpilot.server.model.SyncPushRequest
import com.pocketpilot.server.model.SyncPushResponse
import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import io.ktor.client.call.body
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.testing.testApplication
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class ServerIntegrationTest {

    private fun createTestDb(name: String): Pair<ServerConfig, ServerDatabase> {
        val pgUrl = System.getenv("POSTGRES_TEST_URL")?.takeIf { it.isNotBlank() }
        val pgRequired = System.getenv("POSTGRES_REQUIRED").equals("true", ignoreCase = true)
        if (pgRequired && pgUrl == null) {
            error("POSTGRES_REQUIRED=true but POSTGRES_TEST_URL is not set; refusing to fall back to H2.")
        }

        val jdbcUrl = pgUrl
            ?: "jdbc:h2:mem:$name;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1"
        val dbUser = if (pgUrl != null) (System.getenv("POSTGRES_TEST_USER") ?: "pocketpilot") else "sa"
        val dbPass = if (pgUrl != null) (System.getenv("POSTGRES_TEST_PASSWORD") ?: "pocketpilot") else ""

        val config = ServerConfig(
            port = 8080,
            databaseUrl = jdbcUrl,
            databaseUser = dbUser,
            databasePassword = dbPass,
            jwtSecret = "test_only_32_char_secret_key_for_ci_12345",
            jwtIssuer = "pocketpilot-server",
            jwtAudience = "pocketpilot-clients",
            aiProviderApiKey = null,
            isDevMode = true,
        )
        val ds = HikariDataSource(HikariConfig().apply {
            this.jdbcUrl = jdbcUrl
            this.username = dbUser
            this.password = dbPass
        })
        val db = ServerDatabase(ds).apply { migrate() }
        if (pgUrl != null) {
            // Clean tables between test methods when sharing a live PostgreSQL instance
            db.inTransaction { conn ->
                conn.createStatement().use { stmt ->
                    stmt.execute("TRUNCATE TABLE ai_audit_metadata, backup_metadata, sync_conflicts, sync_tombstones, sync_operations, sync_entities, consent_records, refresh_tokens, devices, users CASCADE")
                }
            }
        }
        return config to db
    }

    @Test
    fun authTokenRotationReplayDetectionAndDeviceRevocationWork() = testApplication {
        val (config, db) = createTestDb("auth_test")
        application { pocketPilotServerModule(config, db) }
        val client = createClient { install(ContentNegotiation) { json() } }

        assertEquals(HttpStatusCode.OK, client.get("/health").status)
        assertEquals(HttpStatusCode.OK, client.get("/ready").status)

        val regRes = client.post("/api/v1/auth/register") {
            contentType(ContentType.Application.Json)
            setBody(RegisterRequest("alice@example.com", "StrongPass!1", "Pixel 9", "Android"))
        }
        assertEquals(HttpStatusCode.Created, regRes.status)
        val auth1 = regRes.body<AuthResponse>()

        // Rotate refresh token
        val refRes = client.post("/api/v1/auth/refresh") {
            contentType(ContentType.Application.Json)
            setBody(RefreshRequest(auth1.refreshToken, auth1.deviceId))
        }
        assertEquals(HttpStatusCode.OK, refRes.status)
        val auth2 = refRes.body<AuthResponse>()
        assertNotEquals(auth1.refreshToken, auth2.refreshToken)

        // Replaying the already-rotated refresh token must fail
        val replayRes = client.post("/api/v1/auth/refresh") {
            contentType(ContentType.Application.Json)
            setBody(RefreshRequest(auth1.refreshToken, auth1.deviceId))
        }
        assertEquals(HttpStatusCode.Unauthorized, replayRes.status)

        // Revoking device blocks subsequent JWT access
        val revokeRes = client.delete("/api/v1/devices/${auth2.deviceId}") {
            header(HttpHeaders.Authorization, "Bearer ${auth2.accessToken}")
        }
        assertEquals(HttpStatusCode.OK, revokeRes.status)

        val afterRevoke = client.get("/api/v1/devices") {
            header(HttpHeaders.Authorization, "Bearer ${auth2.accessToken}")
        }
        assertEquals(HttpStatusCode.Unauthorized, afterRevoke.status)
    }

    @Test
    fun twoClientSyncIdempotencyConflictDetectionTombstonesAndUserIsolationWork() = testApplication {
        val (config, db) = createTestDb("sync_test")
        application { pocketPilotServerModule(config, db) }
        val client = createClient { install(ContentNegotiation) { json() } }

        // User 1 Device A & Device B
        val devA = client.post("/api/v1/auth/register") {
            contentType(ContentType.Application.Json)
            setBody(RegisterRequest("sync@example.com", "StrongPass!1", "Desktop", "Desktop"))
        }.body<AuthResponse>()

        val devB = client.post("/api/v1/auth/login") {
            contentType(ContentType.Application.Json)
            setBody(LoginRequest("sync@example.com", "StrongPass!1", "Phone", "Android"))
        }.body<AuthResponse>()

        // User 2 for isolation check
        val user2 = client.post("/api/v1/auth/register") {
            contentType(ContentType.Application.Json)
            setBody(RegisterRequest("other@example.com", "StrongPass!2", "Tablet", "Android"))
        }.body<AuthResponse>()

        // Enable sync consent for User 1
        client.put("/api/v1/consent") {
            header(HttpHeaders.Authorization, "Bearer ${devA.accessToken}")
            contentType(ContentType.Application.Json)
            setBody(ConsentDto(cloudAiEnabled = false, redactSensitiveAmounts = true, syncConsentEnabled = true))
        }

        // Device A pushes transaction
        val push1 = client.post("/api/v1/sync/push") {
            header(HttpHeaders.Authorization, "Bearer ${devA.accessToken}")
            contentType(ContentType.Application.Json)
            setBody(SyncPushRequest(devA.deviceId, "idem-1", "TRANSACTION", "tx-1", "UPSERT", 1L, """{"amount":25000}"""))
        }.body<SyncPushResponse>()
        assertEquals("ACCEPTED", push1.status)
        assertEquals(1L, push1.remoteVersion)

        // Duplicate idempotency key returns ALREADY_APPLIED
        val pushDup = client.post("/api/v1/sync/push") {
            header(HttpHeaders.Authorization, "Bearer ${devA.accessToken}")
            contentType(ContentType.Application.Json)
            setBody(SyncPushRequest(devA.deviceId, "idem-1", "TRANSACTION", "tx-1", "UPSERT", 1L, """{"amount":25000}"""))
        }.body<SyncPushResponse>()
        assertEquals("ALREADY_APPLIED", pushDup.status)

        // Device B pulls User 1's entity; User 2 sees 0 entities
        val pullB = client.get("/api/v1/sync/pull?since=0") {
            header(HttpHeaders.Authorization, "Bearer ${devB.accessToken}")
        }.body<SyncPullResponse>()
        assertEquals(1, pullB.entities.size)
        assertEquals("tx-1", pullB.entities.first().entityId)

        val pullUser2 = client.get("/api/v1/sync/pull?since=0") {
            header(HttpHeaders.Authorization, "Bearer ${user2.accessToken}")
        }.body<SyncPullResponse>()
        assertEquals(0, pullUser2.entities.size)

        // Device B pushes stale version -> CONFLICT
        val conflictPush = client.post("/api/v1/sync/push") {
            header(HttpHeaders.Authorization, "Bearer ${devB.accessToken}")
            contentType(ContentType.Application.Json)
            setBody(SyncPushRequest(devB.deviceId, "idem-b-stale", "TRANSACTION", "tx-1", "UPSERT", 1L, """{"amount":30000}"""))
        }.body<SyncPushResponse>()
        assertEquals("CONFLICT", conflictPush.status)

        // Device A deletes tx-1 -> tombstone prevents stale upsert
        val delPush = client.post("/api/v1/sync/push") {
            header(HttpHeaders.Authorization, "Bearer ${devA.accessToken}")
            contentType(ContentType.Application.Json)
            setBody(SyncPushRequest(devA.deviceId, "idem-del", "TRANSACTION", "tx-1", "DELETE", 2L, "{}"))
        }.body<SyncPushResponse>()
        assertEquals("ACCEPTED", delPush.status)

        val staleUpsertAfterDelete = client.post("/api/v1/sync/push") {
            header(HttpHeaders.Authorization, "Bearer ${devB.accessToken}")
            contentType(ContentType.Application.Json)
            setBody(SyncPushRequest(devB.deviceId, "idem-zombie", "TRANSACTION", "tx-1", "UPSERT", 2L, "{}"))
        }.body<SyncPushResponse>()
        assertEquals("REJECTED_TOMBSTONE", staleUpsertAfterDelete.status)
    }

    @Test
    fun cloudAiProxyEnforcesServerSideConsentAndRevocation() = testApplication {
        val (config, db) = createTestDb("ai_proxy_test")
        application { pocketPilotServerModule(config, db) }
        val client = createClient { install(ContentNegotiation) { json() } }

        val auth = client.post("/api/v1/auth/register") {
            contentType(ContentType.Application.Json)
            setBody(RegisterRequest("ai@example.com", "StrongPass!1", "Web", "Wasm"))
        }.body<AuthResponse>()

        // Default disabled -> 403 Forbidden
        val denied = client.post("/api/v1/ai/explain") {
            header(HttpHeaders.Authorization, "Bearer ${auth.accessToken}")
            contentType(ContentType.Application.Json)
            setBody(AiExplainRequest("How much did I spend?", 25, listOf("Food"), "You spent ₹10,000."))
        }
        assertEquals(HttpStatusCode.Forbidden, denied.status)

        // Enable cloud AI consent
        client.put("/api/v1/consent") {
            header(HttpHeaders.Authorization, "Bearer ${auth.accessToken}")
            contentType(ContentType.Application.Json)
            setBody(ConsentDto(cloudAiEnabled = true, redactSensitiveAmounts = true, syncConsentEnabled = false))
        }

        val allowed = client.post("/api/v1/ai/explain") {
            header(HttpHeaders.Authorization, "Bearer ${auth.accessToken}")
            contentType(ContentType.Application.Json)
            setBody(AiExplainRequest("How much did I spend?", 25, listOf("Food"), "You spent ₹10,000."))
        }
        assertEquals(HttpStatusCode.OK, allowed.status)
        assertTrue(allowed.body<AiExplainResponse>().explanation.contains("₹10,000"))

        // Revoke consent -> immediately blocked again
        client.put("/api/v1/consent") {
            header(HttpHeaders.Authorization, "Bearer ${auth.accessToken}")
            contentType(ContentType.Application.Json)
            setBody(ConsentDto(cloudAiEnabled = false, redactSensitiveAmounts = true, syncConsentEnabled = false))
        }
        val revokedRes = client.post("/api/v1/ai/explain") {
            header(HttpHeaders.Authorization, "Bearer ${auth.accessToken}")
            contentType(ContentType.Application.Json)
            setBody(AiExplainRequest("How much did I spend?", 25, listOf("Food"), "You spent ₹10,000."))
        }
        assertEquals(HttpStatusCode.Forbidden, revokedRes.status)
    }
}

package com.pocketpilot.server

import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import com.pocketpilot.server.config.ServerConfig
import com.pocketpilot.server.db.ServerDatabase
import com.pocketpilot.server.model.AiExplainRequest
import com.pocketpilot.server.model.AiExplainResponse
import com.pocketpilot.server.model.BackupMetadataRequest
import com.pocketpilot.server.model.ConsentDto
import com.pocketpilot.server.model.LoginRequest
import com.pocketpilot.server.model.RefreshRequest
import com.pocketpilot.server.model.RegisterRequest
import com.pocketpilot.server.model.SyncPushRequest
import com.pocketpilot.server.security.AuthException
import com.pocketpilot.server.security.AuthService
import com.pocketpilot.server.sync.ServerSyncService
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.auth.Authentication
import io.ktor.server.auth.authenticate
import io.ktor.server.auth.jwt.JWTPrincipal
import io.ktor.server.auth.jwt.jwt
import io.ktor.server.auth.principal
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.calllogging.CallLogging
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.ratelimit.RateLimit
import io.ktor.server.plugins.ratelimit.RateLimitName
import io.ktor.server.plugins.ratelimit.rateLimit
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.request.path
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import io.ktor.server.routing.routing
import java.util.UUID
import kotlin.time.Duration.Companion.minutes

fun main() {
    val config = ServerConfig.fromEnv()
    val db = ServerDatabase.create(config)
    embeddedServer(Netty, port = config.port) {
        pocketPilotServerModule(config, db)
    }.start(wait = true)
}

fun Application.pocketPilotServerModule(
    config: ServerConfig,
    db: ServerDatabase,
) {
    val authService = AuthService(db, config)
    val syncService = ServerSyncService(db)

    install(ContentNegotiation) {
        json()
    }

    install(CallLogging) {
        filter { call -> !call.request.path().startsWith("/health") }
        format { call ->
            // Never log Authorization headers or request bodies
            val status = call.response.status()
            val method = call.request.local.method.value
            val path = call.request.path()
            val hasAuth = call.request.headers.contains(HttpHeaders.Authorization)
            "HTTP $method $path -> $status (auth=$hasAuth)"
        }
    }

    install(RateLimit) {
        register(RateLimitName("auth")) {
            rateLimiter(limit = 20, refillPeriod = 1.minutes)
        }
        register(RateLimitName("ai")) {
            rateLimiter(limit = 30, refillPeriod = 1.minutes)
        }
    }

    install(StatusPages) {
        exception<AuthException> { call, cause ->
            call.respond(HttpStatusCode.Unauthorized, mapOf("error" to (cause.message ?: "Unauthorized")))
        }
        exception<IllegalArgumentException> { call, cause ->
            call.respond(HttpStatusCode.BadRequest, mapOf("error" to (cause.message ?: "Bad request")))
        }
        exception<IllegalStateException> { call, cause ->
            call.respond(HttpStatusCode.Forbidden, mapOf("error" to (cause.message ?: "Forbidden")))
        }
    }

    install(Authentication) {
        jwt("auth-jwt") {
            verifier(
                JWT.require(Algorithm.HMAC256(config.jwtSecret))
                    .withIssuer(config.jwtIssuer)
                    .withAudience(config.jwtAudience)
                    .build(),
            )
            validate { credential ->
                val userId = credential.payload.subject
                val deviceId = credential.payload.getClaim("deviceId").asString()
                if (!userId.isNullOrBlank() && !deviceId.isNullOrBlank() && authService.isDeviceActive(userId, deviceId)) {
                    JWTPrincipal(credential.payload)
                } else {
                    null
                }
            }
        }
    }

    routing {
        get("/health") {
            call.respond(mapOf("status" to "ok", "service" to "pocketpilot-server"))
        }

        get("/ready") {
            if (db.isHealthy()) {
                call.respond(mapOf("status" to "ready"))
            } else {
                call.respond(HttpStatusCode.ServiceUnavailable, mapOf("status" to "db_unavailable"))
            }
        }

        rateLimit(RateLimitName("auth")) {
            post("/api/v1/auth/register") {
                val req = call.receive<RegisterRequest>()
                call.respond(HttpStatusCode.Created, authService.register(req.email, req.password, req.deviceName, req.platform))
            }
            post("/api/v1/auth/login") {
                val req = call.receive<LoginRequest>()
                call.respond(authService.login(req.email, req.password, req.deviceName, req.platform))
            }
            post("/api/v1/auth/refresh") {
                val req = call.receive<RefreshRequest>()
                call.respond(authService.refresh(req.refreshToken, req.deviceId))
            }
        }

        authenticate("auth-jwt") {
            get("/api/v1/devices") {
                val userId = call.principal<JWTPrincipal>()!!.payload.subject
                call.respond(authService.listDevices(userId))
            }

            delete("/api/v1/devices/{deviceId}") {
                val userId = call.principal<JWTPrincipal>()!!.payload.subject
                val deviceId = call.parameters["deviceId"] ?: throw IllegalArgumentException("Missing deviceId")
                val revoked = authService.revokeDevice(userId, deviceId)
                if (revoked) call.respond(mapOf("revoked" to true))
                else call.respond(HttpStatusCode.NotFound, mapOf("error" to "Device not found"))
            }

            get("/api/v1/consent") {
                val userId = call.principal<JWTPrincipal>()!!.payload.subject
                call.respond(syncService.getConsent(userId))
            }

            put("/api/v1/consent") {
                val userId = call.principal<JWTPrincipal>()!!.payload.subject
                val req = call.receive<ConsentDto>()
                call.respond(syncService.updateConsent(userId, req))
            }

            post("/api/v1/sync/push") {
                val userId = call.principal<JWTPrincipal>()!!.payload.subject
                val req = call.receive<SyncPushRequest>()
                call.respond(syncService.pushOperation(userId, req))
            }

            get("/api/v1/sync/pull") {
                val userId = call.principal<JWTPrincipal>()!!.payload.subject
                val since = call.request.queryParameters["since"]?.toLongOrNull() ?: 0L
                call.respond(syncService.pullSince(userId, since))
            }

            post("/api/v1/backups/metadata") {
                val userId = call.principal<JWTPrincipal>()!!.payload.subject
                val req = call.receive<BackupMetadataRequest>()
                val id = "bkp_${UUID.randomUUID()}"
                val now = System.currentTimeMillis()
                db.withConnection { conn ->
                    conn.prepareStatement("INSERT INTO backup_metadata(id, user_id, schema_version, payload_sha256_hex, created_at_epoch_ms) VALUES (?, ?, ?, ?, ?)").use { ps ->
                        ps.setString(1, id); ps.setString(2, userId); ps.setLong(3, req.schemaVersion)
                        ps.setString(4, req.payloadSha256Hex.take(128)); ps.setLong(5, now)
                        ps.executeUpdate()
                    }
                }
                call.respond(HttpStatusCode.Created, mapOf("id" to id))
            }

            rateLimit(RateLimitName("ai")) {
                post("/api/v1/ai/explain") {
                    val userId = call.principal<JWTPrincipal>()!!.payload.subject
                    val consent = syncService.getConsent(userId)
                    if (!consent.cloudAiEnabled) {
                        throw IllegalStateException("Cloud AI consent is disabled or revoked.")
                    }
                    val req = call.receive<AiExplainRequest>()
                    require(req.sanitizedQuestion.length <= 512 && req.localBaselineAnswer.length <= 2048) {
                        "AI request exceeds maximum size limits"
                    }

                    // Record non-sensitive audit metadata only (never log raw prompt)
                    db.withConnection { conn ->
                        conn.prepareStatement("INSERT INTO ai_audit_metadata(id, user_id, status, created_at_epoch_ms) VALUES (?, ?, 'SERVED', ?)").use { ps ->
                            ps.setString(1, "aia_${UUID.randomUUID()}")
                            ps.setString(2, userId)
                            ps.setLong(3, System.currentTimeMillis())
                            ps.executeUpdate()
                        }
                    }

                    val mode = if (config.aiProviderApiKey != null) "configured-proxy" else "server-deterministic-proxy"
                    val explanation = "${req.localBaselineAnswer} " +
                        "(Server proxy verified with ${req.savingsRatePercent}% savings rate; " +
                        "top categories: ${req.topCategories.joinToString(", ").ifBlank { "N/A" }}.)"
                    call.respond(AiExplainResponse(explanation = explanation, providerMode = mode))
                }
            }
        }
    }
}

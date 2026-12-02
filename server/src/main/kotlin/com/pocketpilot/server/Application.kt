package com.pocketpilot.server

import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import com.pocketpilot.server.config.ServerConfig
import com.pocketpilot.server.db.ServerDatabase
import com.pocketpilot.server.model.AiExplainRequest
import com.pocketpilot.server.model.AiExplainResponse
import com.pocketpilot.server.model.BackupMetadataRequest
import com.pocketpilot.server.model.ChangePasswordRequest
import com.pocketpilot.server.model.ConsentDto
import com.pocketpilot.server.model.DeleteAccountRequest
import com.pocketpilot.server.model.LoginRequest
import com.pocketpilot.server.model.RefreshRequest
import com.pocketpilot.server.model.RegisterRequest
import com.pocketpilot.server.model.SyncPushRequest
import com.pocketpilot.server.model.UpdateMetadataDto
import com.pocketpilot.server.security.AuthException
import com.pocketpilot.server.security.AuthService
import com.pocketpilot.server.sync.ServerSyncService
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationCallPipeline
import io.ktor.server.application.call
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
import io.ktor.server.plugins.cors.routing.CORS
import io.ktor.server.plugins.ratelimit.RateLimit
import io.ktor.server.plugins.ratelimit.RateLimitName
import io.ktor.server.plugins.ratelimit.rateLimit
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.request.path
import io.ktor.server.request.receive
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.response.respondText
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import io.ktor.server.routing.routing
import java.net.URI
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

    install(CORS) {
        allowMethod(HttpMethod.Get)
        allowMethod(HttpMethod.Post)
        allowMethod(HttpMethod.Put)
        allowMethod(HttpMethod.Delete)
        allowMethod(HttpMethod.Options)
        allowHeader(HttpHeaders.Authorization)
        allowHeader(HttpHeaders.ContentType)
        config.corsAllowedOrigins.forEach { origin ->
            runCatching { URI(origin) }.getOrNull()?.let { uri ->
                val hostWithPort = if (uri.port > 0) "${uri.host}:${uri.port}" else uri.host
                if (!hostWithPort.isNullOrBlank()) {
                    allowHost(hostWithPort, schemes = listOf(uri.scheme ?: "https"))
                }
            }
        }
    }

    intercept(ApplicationCallPipeline.Plugins) {
        call.response.header("X-Content-Type-Options", "nosniff")
        call.response.header("Referrer-Policy", "no-referrer")
        call.response.header("X-Frame-Options", "DENY")
        call.response.header("Permissions-Policy", "camera=(), geolocation=(), microphone=(self)")
        if (call.request.path().startsWith("/api/")) {
            call.response.header(HttpHeaders.CacheControl, "no-store")
        }
        if (config.appBaseUrl?.startsWith("https://") == true) {
            call.response.header("Strict-Transport-Security", "max-age=31536000; includeSubDomains")
        }
    }

    install(CallLogging) {
        filter { call -> !call.request.path().startsWith("/health") }
        format { call ->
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
        register(RateLimitName("sync")) {
            rateLimiter(limit = 60, refillPeriod = 1.minutes)
        }
        register(RateLimitName("ai")) {
            rateLimiter(limit = 30, refillPeriod = 1.minutes)
        }
        register(RateLimitName("account")) {
            rateLimiter(limit = 10, refillPeriod = 1.minutes)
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
        exception<Throwable> { call, _ ->
            val correlationId = UUID.randomUUID().toString()
            call.respond(
                HttpStatusCode.InternalServerError,
                mapOf("error" to "Internal server error", "correlationId" to correlationId),
            )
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

        get("/api/v1/updates/latest") {
            call.respond(
                UpdateMetadataDto(
                    latestVersion = "0.1.0",
                    minimumSupportedVersion = "0.1.0",
                    versionCode = 1,
                    releaseNotes = "PocketPilot AI v0.1.0 production baseline.",
                    releaseDate = "2026-12-02",
                    severity = "OPTIONAL",
                    storeUrl = config.appBaseUrl ?: "https://github.com/ABHISHEK-DBZ/pocketmoney/releases",
                ),
            )
        }

        // Public legal & account-deletion pages (accessible without authentication)
        get("/privacy") { call.respondPublicPage("Privacy Policy", "PocketPilot AI stores your ledger locally first. Optional cloud sync and AI features require explicit opt-in consent.") }
        get("/terms") { call.respondPublicPage("Terms of Service", "PocketPilot AI is a personal finance tracking tool and does not provide regulated banking, investment, or tax advice.") }
        get("/legal/financial-disclaimer") { call.respondPublicPage("Financial Disclaimer", "Scores, simulations, and analytics are informational only and are not official credit bureau scores or financial advice.") }
        get("/legal/ai-disclosure") { call.respondPublicPage("AI Disclosure", "Layer 1 AI executes offline using read-only tools. Cloud AI requires explicit consent and sensitive-data redaction.") }
        get("/legal/bank-integration") { call.respondPublicPage("Bank Integration Disclosure", "Manual accounts and CSV import are supported. Mock bank data is labeled DEMO DATA. Live Account Aggregator requires a licensed FIU integration.") }
        get("/legal/data-retention") { call.respondPublicPage("Data Retention & Deletion Policy", "Local data stays on-device until deleted. Cloud sync records are deleted immediately upon authenticated DELETE /api/v1/account.") }
        get("/delete-account") {
            call.respondPublicPage(
                "Account Deletion",
                "Authenticated users can permanently delete their cloud account, devices, tokens, consents, and sync records via DELETE /api/v1/account with password re-authentication, or from Settings -> Privacy Centre in the app.",
            )
        }
        get("/support") { call.respondPublicPage("Support", "Support & grievance contact: [OWNER_SUPPORT_EMAIL_REQUIRED_BEFORE_PUBLIC_RELEASE].") }
        get("/security") { call.respondPublicPage("Security Disclosure", "Report vulnerabilities privately per SECURITY.md. Local SQLite files rely on OS sandboxing; exported backups use AES-GCM encryption.") }
        get("/licenses") { call.respondPublicPage("Open Source Licenses", "Built with Kotlin Multiplatform, Compose Multiplatform, SQLDelight, Ktor, and HikariCP under Apache-2.0 / MIT compatible licenses.") }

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
            rateLimit(RateLimitName("auth")) {
                post("/api/v1/auth/logout") {
                    val principal = call.principal<JWTPrincipal>()!!
                    val userId = principal.payload.subject
                    val deviceId = principal.payload.getClaim("deviceId").asString()
                    authService.logout(userId, deviceId)
                    call.respond(mapOf("loggedOut" to true))
                }

                post("/api/v1/auth/change-password") {
                    val userId = call.principal<JWTPrincipal>()!!.payload.subject
                    val req = call.receive<ChangePasswordRequest>()
                    authService.changePassword(userId, req.currentPassword, req.newPassword)
                    call.respond(mapOf("changed" to true))
                }
            }

            rateLimit(RateLimitName("account")) {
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

                delete("/api/v1/account") {
                    val userId = call.principal<JWTPrincipal>()!!.payload.subject
                    val req = call.receive<DeleteAccountRequest>()
                    require(req.confirmation == "DELETE") { "Explicit confirmation 'DELETE' is required." }
                    val deleted = authService.deleteAccount(userId, req.password)
                    if (deleted) call.respond(mapOf("deleted" to true))
                    else call.respond(HttpStatusCode.NotFound, mapOf("error" to "Account not found"))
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
            }

            rateLimit(RateLimitName("sync")) {
                post("/api/v1/sync/push") {
                    val principal = call.principal<JWTPrincipal>()!!
                    val userId = principal.payload.subject
                    val jwtDeviceId = principal.payload.getClaim("deviceId").asString()
                    val req = call.receive<SyncPushRequest>()
                    if (req.deviceId != jwtDeviceId) {
                        throw IllegalStateException("Device binding mismatch.")
                    }
                    call.respond(syncService.pushOperation(userId, req))
                }

                get("/api/v1/sync/pull") {
                    val userId = call.principal<JWTPrincipal>()!!.payload.subject
                    val since = call.request.queryParameters["since"]?.toLongOrNull() ?: 0L
                    call.respond(syncService.pullSince(userId, since))
                }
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

                    db.withConnection { conn ->
                        conn.prepareStatement("INSERT INTO ai_audit_metadata(id, user_id, status, created_at_epoch_ms) VALUES (?, ?, 'SERVED', ?)").use { ps ->
                            ps.setString(1, "aia_${UUID.randomUUID()}")
                            ps.setString(2, userId)
                            ps.setLong(3, System.currentTimeMillis())
                            ps.executeUpdate()
                        }
                    }

                    val explanation = "${req.localBaselineAnswer} " +
                        "(Server deterministic summary with ${req.savingsRatePercent}% savings rate; " +
                        "top categories: ${req.topCategories.joinToString(", ").ifBlank { "N/A" }}.)"
                    call.respond(AiExplainResponse(explanation = explanation, providerMode = "server-deterministic-proxy"))
                }
            }
        }
    }
}

private suspend fun io.ktor.server.application.ApplicationCall.respondPublicPage(title: String, body: String) {
    val safeTitle = title.replace("<", "&lt;").replace(">", "&gt;")
    val safeBody = body.replace("<", "&lt;").replace(">", "&gt;")
    val html = """
        <!DOCTYPE html>
        <html lang="en">
        <head><meta charset="UTF-8"><title>$safeTitle — PocketPilot AI</title></head>
        <body style="font-family:sans-serif;max-width:720px;margin:40px auto;padding:0 16px;background:#F5F7F4;color:#17241D;">
        <h1>$safeTitle</h1>
        <p>$safeBody</p>
        </body>
        </html>
    """.trimIndent()
    respondText(html, ContentType.Text.Html)
}

package com.pocketpilot.server.config

import java.security.SecureRandom

data class ServerConfig(
    val port: Int,
    val databaseUrl: String,
    val databaseUser: String,
    val databasePassword: String,
    val jwtSecret: String,
    val jwtIssuer: String,
    val jwtAudience: String,
    val aiProviderApiKey: String?,
    val isDevMode: Boolean,
    val corsAllowedOrigins: List<String> = listOf("http://localhost:8080", "http://127.0.0.1:8080"),
    val appBaseUrl: String? = null,
) {
    companion object {
        private val PLACEHOLDER_SECRETS = setOf(
            "replace_with_at_least_32_random_characters_for_production",
            "change_me_local_only",
            "secret",
            "password",
        )

        fun fromEnv(env: Map<String, String> = System.getenv()): ServerConfig {
            val envName = env["POCKETPILOT_ENV"]?.trim()?.ifEmpty { "dev" } ?: "dev"
            val isDev = envName.equals("dev", ignoreCase = true) || envName.equals("test", ignoreCase = true)

            val portRaw = env["PORT"]?.trim()
            val port = if (portRaw.isNullOrEmpty()) 8080 else portRaw.toIntOrNull()
                ?: error("Invalid PORT environment variable.")
            require(port in 1..65535) { "PORT must be between 1 and 65535." }

            val dbUrl = env["DATABASE_URL"]?.trim()?.takeIf { it.isNotEmpty() }
                ?: if (isDev) "jdbc:postgresql://localhost:5432/pocketpilot" else error("DATABASE_URL is required in production.")
            val dbUser = env["DATABASE_USER"]?.trim()?.takeIf { it.isNotEmpty() }
                ?: if (isDev) "pocketpilot" else error("DATABASE_USER is required in production.")
            val dbPassword = env["DATABASE_PASSWORD"] ?: ""

            val rawOrigins = env["CORS_ALLOWED_ORIGINS"]?.trim().orEmpty()
            val corsOrigins = if (rawOrigins.isEmpty()) {
                if (isDev) listOf("http://localhost:8080", "http://127.0.0.1:8080")
                else error("CORS_ALLOWED_ORIGINS is required in production.")
            } else {
                rawOrigins.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            }

            val appBaseUrl = env["APP_BASE_URL"]?.trim()?.takeIf { it.isNotEmpty() }

            val jwtSecret = env["JWT_SECRET"]?.trim()?.takeIf { it.length >= 32 } ?: run {
                if (!isDev) {
                    error("JWT_SECRET environment variable (32+ chars) is required in production.")
                }
                val bytes = ByteArray(32).also { SecureRandom().nextBytes(it) }
                bytes.joinToString("") { "%02x".format(it) }
            }

            if (!isDev) {
                require(dbUrl.startsWith("jdbc:postgresql://")) {
                    "Production DATABASE_URL must use jdbc:postgresql://."
                }
                require(dbPassword.isNotBlank() && dbPassword !in PLACEHOLDER_SECRETS) {
                    "Production DATABASE_PASSWORD must be non-empty and non-placeholder."
                }
                require(jwtSecret !in PLACEHOLDER_SECRETS && jwtSecret.toSet().size >= 10) {
                    "Production JWT_SECRET fails entropy or placeholder validation."
                }
                require(corsOrigins.isNotEmpty() && corsOrigins.none { it == "*" }) {
                    "Production CORS_ALLOWED_ORIGINS must specify explicit origins without wildcards."
                }
                if (appBaseUrl != null) {
                    require(appBaseUrl.startsWith("https://")) {
                        "Production APP_BASE_URL must use https://."
                    }
                }
            }

            return ServerConfig(
                port = port,
                databaseUrl = dbUrl,
                databaseUser = dbUser,
                databasePassword = dbPassword,
                jwtSecret = jwtSecret,
                jwtIssuer = env["JWT_ISSUER"]?.trim()?.takeIf { it.isNotEmpty() } ?: "pocketpilot-server",
                jwtAudience = env["JWT_AUDIENCE"]?.trim()?.takeIf { it.isNotEmpty() } ?: "pocketpilot-clients",
                aiProviderApiKey = env["AI_PROVIDER_API_KEY"]?.trim()?.takeIf { it.isNotBlank() },
                isDevMode = isDev,
                corsAllowedOrigins = corsOrigins,
                appBaseUrl = appBaseUrl,
            )
        }
    }
}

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
) {
    companion object {
        fun fromEnv(env: Map<String, String> = System.getenv()): ServerConfig {
            val envName = env["POCKETPILOT_ENV"] ?: "dev"
            val isDev = envName.equals("dev", ignoreCase = true) || envName.equals("test", ignoreCase = true)

            val jwtSecret = env["JWT_SECRET"]?.takeIf { it.length >= 32 } ?: run {
                if (!isDev) {
                    error("JWT_SECRET environment variable (32+ chars) is required in production.")
                }
                val bytes = ByteArray(32).also { SecureRandom().nextBytes(it) }
                bytes.joinToString("") { "%02x".format(it) }
            }

            return ServerConfig(
                port = env["PORT"]?.toIntOrNull() ?: 8080,
                databaseUrl = env["DATABASE_URL"] ?: "jdbc:postgresql://localhost:5432/pocketpilot",
                databaseUser = env["DATABASE_USER"] ?: "pocketpilot",
                databasePassword = env["DATABASE_PASSWORD"] ?: "",
                jwtSecret = jwtSecret,
                jwtIssuer = env["JWT_ISSUER"] ?: "pocketpilot-server",
                jwtAudience = env["JWT_AUDIENCE"] ?: "pocketpilot-clients",
                aiProviderApiKey = env["AI_PROVIDER_API_KEY"]?.takeIf { it.isNotBlank() },
                isDevMode = isDev,
            )
        }
    }
}

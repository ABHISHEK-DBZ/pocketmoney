package com.pocketpilot.server.db

import com.pocketpilot.server.config.ServerConfig
import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import java.sql.Connection
import javax.sql.DataSource

class ServerDatabase(val dataSource: DataSource) {

    fun migrate() {
        val sql = this::class.java.classLoader
            .getResourceAsStream("db/migration/V1__initial_schema.sql")
            ?.bufferedReader()
            ?.readText()
            ?: error("Missing V1__initial_schema.sql migration")

        val statements = sql.split(';')
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        withConnection { conn ->
            conn.autoCommit = false
            try {
                conn.createStatement().use { stmt ->
                    for (ddl in statements) {
                        stmt.execute(ddl)
                    }
                }
                conn.commit()
            } catch (e: Throwable) {
                conn.rollback()
                throw e
            } finally {
                conn.autoCommit = true
            }
        }
    }

    fun <T> withConnection(block: (Connection) -> T): T =
        dataSource.connection.use(block)

    fun <T> inTransaction(block: (Connection) -> T): T = dataSource.connection.use { conn ->
        conn.autoCommit = false
        try {
            val result = block(conn)
            conn.commit()
            result
        } catch (e: Throwable) {
            conn.rollback()
            throw e
        } finally {
            conn.autoCommit = true
        }
    }

    fun isHealthy(): Boolean = runCatching {
        withConnection { conn ->
            conn.createStatement().use { it.executeQuery("SELECT 1").next() }
        }
    }.getOrDefault(false)

    companion object {
        fun create(config: ServerConfig): ServerDatabase {
            val hikari = HikariConfig().apply {
                jdbcUrl = config.databaseUrl
                username = config.databaseUser
                password = config.databasePassword
                maximumPoolSize = 10
                isAutoCommit = true
            }
            return ServerDatabase(HikariDataSource(hikari)).apply { migrate() }
        }
    }
}

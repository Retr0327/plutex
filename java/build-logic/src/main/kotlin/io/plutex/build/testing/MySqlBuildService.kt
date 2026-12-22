package io.plutex.build.testing

import java.util.UUID
import org.flywaydb.core.Flyway
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.services.BuildService
import org.gradle.api.services.BuildServiceParameters
import org.testcontainers.mysql.MySQLContainer

abstract class MySqlBuildService : BuildService<MySqlBuildService.Parameters>, AutoCloseable {
    interface Parameters : BuildServiceParameters {
        val migrations: DirectoryProperty
    }

    private val mysql = MySQLContainer("mysql:8.0")

    private val properties by lazy {
        mysql.withDatabaseName("plutex_test")
        mysql.withPassword(UUID.randomUUID().toString())
        mysql.start()

        migrate()

        // Each test JVM verifies the server on the same connection it uses to reset data.
        val serverId = readServerUuid()
        mapOf(
            "spring.datasource.url" to mysql.jdbcUrl,
            "spring.datasource.username" to mysql.username,
            "spring.datasource.password" to mysql.password,
            "plutex.test.mysql.server-uuid" to serverId
        )
    }

    fun connectionProperties(): Map<String, String> = properties

    private fun migrate() {
        val path = parameters.migrations.get().asFile.absolutePath
        Flyway.configure(javaClass.classLoader)
            .dataSource(mysql.jdbcUrl, mysql.username, mysql.password)
            .locations("filesystem:$path")
            .load()
            .migrate()
    }

    private fun readServerUuid() =
        mysql.createConnection("").use { connection ->
            connection.createStatement().use { statement ->
                statement.executeQuery("SELECT @@server_uuid").use { rows ->
                    check(rows.next())
                    rows.getString(1)
                }
            }
        }

    override fun close() {
        mysql.stop()
    }
}

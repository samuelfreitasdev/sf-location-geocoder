package br.com.sf.geocoder.config

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean
import org.springframework.boot.WebApplicationType
import org.springframework.boot.builder.SpringApplicationBuilder
import org.springframework.core.io.ClassPathResource
import java.sql.DriverManager
import java.util.UUID

/** Starts only the migration configuration against an empty database, as a deployment does the first time. */
class DatabaseMigrationTest {
	private val settings =
		YamlPropertiesFactoryBean()
			.apply { setResources(ClassPathResource("application.yml")) }
			.getObject()!!
	private val url = settings.getProperty("spring.r2dbc.url")
	private val user = settings.getProperty("spring.r2dbc.username")
	private val password = settings.getProperty("spring.r2dbc.password")

	private fun connect(url: String) = DriverManager.getConnection(url.replace("r2dbc:", "jdbc:"), user, password)

	private fun execute(sql: String) = connect(url).use { it.createStatement().use { statement -> statement.execute(sql) } }

	@Test
	fun `the tables are created at startup, even with lazy initialization`() {
		val database = "migration_" + UUID.randomUUID().toString().replace("-", "")
		val databaseUrl = url.substringBeforeLast('/') + "/$database"
		execute("CREATE DATABASE $database")
		try {
			SpringApplicationBuilder(DatabaseMigrationConfig::class.java)
				.web(WebApplicationType.NONE)
				.run(
					"--spring.main.lazy-initialization=true",
					"--spring.r2dbc.url=$databaseUrl",
					"--spring.r2dbc.username=$user",
					"--spring.r2dbc.password=$password",
				).close()

			val tables =
				connect(databaseUrl).use { connection ->
					connection.createStatement().use { statement ->
						val result = statement.executeQuery("SELECT to_regclass('geocoder_problem') IS NOT NULL")
						result.next()
						result.getBoolean(1)
					}
				}
			assertEquals(true, tables)
		} finally {
			execute("DROP DATABASE $database WITH (FORCE)")
		}
	}
}

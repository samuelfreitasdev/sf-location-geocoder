package br.com.sf.geocoder.config

import org.flywaydb.core.Flyway
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.boot.r2dbc.autoconfigure.R2dbcProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Lazy
import org.springframework.core.env.Environment

/**
 * Creates and updates the database schema at startup. The application talks to the database through R2DBC and Flyway
 * needs JDBC, so the connection is derived from `spring.r2dbc.*`; `spring.flyway.url`, `user` and `password` replace it.
 * `spring.flyway.enabled=false` leaves the schema alone.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(R2dbcProperties::class)
@ConditionalOnProperty("spring.flyway.enabled", matchIfMissing = true)
class DatabaseMigrationConfig {
	// not lazy: nothing depends on this bean, so lazy initialization would never run the migrations
	@Lazy(false)
	@Bean(initMethod = "migrate")
	fun flyway(
		r2dbc: R2dbcProperties,
		environment: Environment,
	): Flyway =
		Flyway
			.configure()
			.dataSource(
				environment.getProperty("spring.flyway.url") ?: r2dbc.url!!.replaceFirst(Regex("^r2dbc:(pool:)?"), "jdbc:"),
				environment.getProperty("spring.flyway.user") ?: r2dbc.username,
				environment.getProperty("spring.flyway.password") ?: r2dbc.password,
			).locations("classpath:db/specific/postgres")
			.load()
}

package br.com.sf.geocoder.bootstrap

import br.com.sf.geocoder.core.domain.ports.repo.GeocoderProblemPort
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer
import org.springframework.boot.test.context.runner.ApplicationContextRunner
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Import

/** The example data must be off unless the dev profile (or the explicit property) turns it on. */
class SampleDataSeederConditionTest {
	@Configuration
	@Import(SampleDataSeeder::class)
	class Config {
		@Bean
		fun problems(): GeocoderProblemPort = mock(GeocoderProblemPort::class.java)
	}

	private fun runner() =
		ApplicationContextRunner()
			.withInitializer(ConfigDataApplicationContextInitializer())
			.withUserConfiguration(Config::class.java)

	@Test
	fun `no seeding by default`() {
		runner().run { context -> assertEquals(0, context.getBeansOfType(SampleDataSeeder::class.java).size) }
	}

	@Test
	fun `dev profile seeds`() {
		runner().withPropertyValues("spring.profiles.active=dev").run { context ->
			assertTrue(context.getBeansOfType(SampleDataSeeder::class.java).isNotEmpty())
		}
	}

	@Test
	fun `the property alone can enable it`() {
		runner().withPropertyValues("geocoder.sample-data.enabled=true").run { context ->
			assertTrue(context.getBeansOfType(SampleDataSeeder::class.java).isNotEmpty())
		}
	}
}

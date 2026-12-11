package br.com.sf.geocoder.contract

import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.api.extension.ExtendWith
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient
import org.springframework.test.context.junit.jupiter.SpringExtension
import org.springframework.test.web.reactive.server.WebTestClient
import org.testcontainers.containers.PostgreSQLContainer
import tools.jackson.databind.JsonNode
import tools.jackson.databind.ObjectMapper
import java.io.File

/**
 * Guards the REST contract the web client is generated from. The API as served (`/v3/api-docs`) is reduced to the
 * endpoints and the properties (with optionality) of every schema and compared with `contract.json`, which the web
 * client's `contract.test.ts` compares with the generated `api.d.ts`. So a rename such as `nlocations` -> `nLocations`
 * fails here until the contract is consciously updated and the client regenerated.
 *
 * To accept an intended change: `UPDATE_API_CONTRACT=true ./gradlew :geocoder-app:test --tests '*ApiContractTest'`,
 * then `npm run generate-ts-api` in geocoder-webcli.
 */
@ExtendWith(SpringExtension::class)
@AutoConfigureWebTestClient
@SpringBootTest(
	webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
	properties = ["geocoder.sample-data.enabled=false"],
)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ApiContractTest {
	companion object {
		private val postgres: PostgreSQLContainer<*> =
			PostgreSQLContainer<Nothing>("postgres:15-alpine")
				.apply {
					withDatabaseName("sf-location-geocoder")
					withUsername("postgres")
					withPassword("postgres")
				}

		private val contractFile = File("../geocoder-webcli/src/api/contract.json")
		private val methods = listOf("get", "put", "post", "delete", "patch")

		@JvmStatic
		@BeforeAll
		fun beforeAll() {
			postgres.start()
		}

		@JvmStatic
		@AfterAll
		fun afterAll() {
			postgres.stop()
		}
	}

	@Autowired
	lateinit var webTestClient: WebTestClient

	private val mapper = ObjectMapper()

	@Test
	fun `served API matches the committed contract`() {
		val docs =
			webTestClient
				.get()
				.uri("/v3/api-docs")
				.exchange()
				.expectStatus()
				.isOk
				.expectBody(String::class.java)
				.returnResult()
				.responseBody!!
		val actual = render(mapper.readTree(docs))

		if (System.getenv("UPDATE_API_CONTRACT") == "true") {
			contractFile.writeText(actual)
			return
		}
		assertEquals(
			contractFile.readText(),
			actual,
			"The REST API changed. If intended: UPDATE_API_CONTRACT=true ./gradlew :geocoder-app:test --tests '*ApiContractTest' " +
				"and then 'npm run generate-ts-api' in geocoder-webcli (see this class).",
		)
	}

	/** Endpoints and schema properties, sorted, in a stable text form (one entry per line, easy to review in a diff). */
	private fun render(docs: JsonNode): String {
		val endpoints =
			docs
				.get("paths")
				.properties()
				.flatMap { (path, item) -> methods.filter { item.has(it) }.map { "${it.uppercase()} $path" } }
				.sorted()

		val schemas =
			docs
				.get("components")
				.get("schemas")
				.properties()
				.sortedBy { it.key }
				.map { (name, schema) ->
					val required =
						schema
							.get("required")
							?.values()
							?.map { it.asString() }
							?.toSet() ?: emptySet<String>()
					val props =
						(schema.get("properties")?.propertyNames()?.toList() ?: emptyList<String>())
							.map { if (it in required) it else "$it?" }
							.sorted()
					name to props
				}

		return buildString {
			appendLine("{")
			appendLine("  \"endpoints\": [")
			appendLine(endpoints.joinToString(",\n") { "    \"$it\"" })
			appendLine("  ],")
			appendLine("  \"schemas\": {")
			appendLine(schemas.joinToString(",\n") { (name, props) -> "    \"$name\": [${props.joinToString(", ") { "\"$it\"" }}]" })
			appendLine("  }")
			appendLine("}")
		}
	}
}

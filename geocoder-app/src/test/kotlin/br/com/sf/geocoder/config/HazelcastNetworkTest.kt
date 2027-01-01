package br.com.sf.geocoder.config

import com.hazelcast.core.HazelcastInstance
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient
import org.springframework.test.context.junit.jupiter.SpringExtension

// same annotations as the other integration tests, so that the application context is reused
@ExtendWith(SpringExtension::class)
@AutoConfigureWebTestClient
@SpringBootTest(
	webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
	properties = ["geocoder.sample-data.enabled=false"],
)
class HazelcastNetworkTest {
	@Autowired
	lateinit var hazelcast: HazelcastInstance

	@Test
	fun `the embedded member is reachable from this machine only and looks for no other`() {
		val config = hazelcast.config
		val join = config.networkConfig.join

		assertTrue(
			hazelcast.cluster.localMember.socketAddress.address
				.isLoopbackAddress,
		)
		assertEquals("false", config.getProperty("hazelcast.socket.server.bind.any"))
		assertFalse(join.multicastConfig.isEnabled)
		assertFalse(join.autoDetectionConfig.isEnabled)
	}
}

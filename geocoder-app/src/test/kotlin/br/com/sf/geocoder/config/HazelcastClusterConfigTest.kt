package br.com.sf.geocoder.config

import com.hazelcast.config.Config
import com.hazelcast.config.YamlConfigBuilder
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

/** The cluster of compose.yaml has its own copy of the Hazelcast configuration: this keeps it from falling behind. */
class HazelcastClusterConfigTest {
	private val single = load("src/main/resources/hazelcast.yaml")
	private val cluster = load("../docker/hazelcast-cluster.yaml")

	private fun load(path: String): Config = YamlConfigBuilder(File(path).inputStream()).build()

	private fun serializers(config: Config) =
		config.serializationConfig.compactSerializationConfig.serializerClassNames
			.toSet()

	@Test
	fun `the cluster serializes the same messages as a single instance`() {
		assertEquals(serializers(single), serializers(cluster))
		assertEquals(single.clusterName, cluster.clusterName)
		assertEquals(single.instanceName, cluster.instanceName)
	}

	@Test
	fun `the cluster members are listed, not discovered`() {
		val join = cluster.networkConfig.join

		assertTrue(join.tcpIpConfig.isEnabled)
		assertEquals(listOf("app1", "app2"), join.tcpIpConfig.members)
		assertFalse(join.multicastConfig.isEnabled)
		assertFalse(join.autoDetectionConfig.isEnabled)
	}
}

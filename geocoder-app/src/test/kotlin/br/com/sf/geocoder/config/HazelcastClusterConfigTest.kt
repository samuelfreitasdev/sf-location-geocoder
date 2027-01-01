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
	private val singleFile = File("src/main/resources/hazelcast.yaml")
	private val clusterFile = File("../docker/hazelcast-cluster.yaml")
	private val single = load(singleFile)
	private val cluster = load(clusterFile)

	private fun load(file: File): Config = YamlConfigBuilder(file.inputStream()).build()

	// read from the text: Hazelcast does not give public access to the configured class names
	private fun serializers(file: File) =
		file
			.readLines()
			.map { it.trim() }
			.filter { it.startsWith("- serializer:") }
			.toSet()

	@Test
	fun `the cluster serializes the same messages as a single instance`() {
		assertTrue(serializers(singleFile).isNotEmpty())
		assertEquals(serializers(singleFile), serializers(clusterFile))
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

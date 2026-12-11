package br.com.sf.geocoder.config

import br.com.sf.geocoder.core.serialization.Serde
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import tools.jackson.databind.ObjectMapper
import java.lang.reflect.Type

@Configuration
class SerdeConfig {
	@Bean
	fun serde(objectMapper: ObjectMapper) =
		object : Serde {
			override fun <T : Any> fromJson(
				content: String,
				type: Type,
			): T = objectMapper.readValue(content, objectMapper.constructType(type))

			override fun toJson(value: Any): String = objectMapper.writeValueAsString(value)
		}
}

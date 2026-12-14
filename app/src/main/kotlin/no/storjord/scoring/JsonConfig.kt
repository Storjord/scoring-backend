package no.storjord.scoring

import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import tools.jackson.databind.cfg.CoercionAction
import tools.jackson.databind.cfg.CoercionInputShape
import tools.jackson.databind.type.LogicalType

@Configuration
class JsonConfig {

	// A JSON number is refused where text is expected, so a membership number sent as
	// 4711 is a 400 rather than a quiet "4711" (R28). A leading 0 would already be lost.
	@Bean
	fun refuseNumbersAsText() = JsonMapperBuilderCustomizer { builder ->
		builder.withCoercionConfig(LogicalType.Textual) { config ->
			config.setCoercion(CoercionInputShape.Integer, CoercionAction.Fail)
		}
	}
}

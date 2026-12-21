package no.storjord.scoring

import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component

/** The frontend's address, such as https://example.org, from FRONTEND_URL, with no default (R5, R7). */
@Component
class FrontendUrl(@Value("\${frontend.url:}") val value: String) {
	init {
		check(value.isNotBlank()) { "Set FRONTEND_URL to the frontend's address, which target links point to" }
	}
}

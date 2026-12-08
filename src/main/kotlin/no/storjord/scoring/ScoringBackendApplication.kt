package no.storjord.scoring

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication
class ScoringBackendApplication

fun main(args: Array<String>) {
	runApplication<ScoringBackendApplication>(*args)
}

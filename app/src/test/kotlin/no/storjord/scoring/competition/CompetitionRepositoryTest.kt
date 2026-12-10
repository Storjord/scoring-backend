package no.storjord.scoring.competition

import no.storjord.scoring.PostgresContainer
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import java.util.UUID
import kotlin.test.assertEquals

@SpringBootTest
@Import(PostgresContainer::class)
class CompetitionRepositoryTest(@Autowired private val competitions: CompetitionRepository) {

	@Test
	fun `a saved competition loads by id with its name`() {
		val id = UUID.randomUUID()
		competitions.save(CompetitionEntity(id, "Winter Indoor Open"))

		val loaded = competitions.findById(id).orElseThrow()

		assertEquals(id, loaded.id)
		assertEquals("Winter Indoor Open", loaded.name)
	}
}

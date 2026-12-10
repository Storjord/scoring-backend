package no.storjord.scoring.competition

import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface CompetitionRepository : JpaRepository<CompetitionEntity, UUID>

package application.dtos.results

import application.dtos.queries.Difficulty
import java.time.OffsetDateTime
import java.util.UUID

data class HikeSummary(
    val id: UUID,
    val title: String,
    val description: String,
    val trailName: String,
    val departurePoint: String,
    val startsAt: OffsetDateTime,
    val durationMinutes: Int,
    val registrationDeadline: OffsetDateTime,
    val difficulty: Difficulty,
    val organizerName: String,
    val remainingPlaces: Int,
    val matchesSkillLevel: Boolean?
)

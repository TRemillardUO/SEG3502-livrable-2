package application.usecases.implementation

import application.dtos.queries.BrowseHikesQuery
import application.dtos.results.HikeSummary
import application.services.Session
import application.usecases.BrowseHikes
import domain.hikers.HikersFacade
import domain.hiking.Hike
import domain.hiking.HikingFacade
import domain.registration.RegistrationFacade
import domain.trails.TrailsFacade

class BrowseHikesImpl(
    private val session: Session,
    private val hiking: HikingFacade,
    private val trails: TrailsFacade,
    private val hikers: HikersFacade,
    private val registration: RegistrationFacade,
) : BrowseHikes {

    override fun browseHikes(query: BrowseHikesQuery): List<HikeSummary> {
        val member = session.currentUser()?.hikerId?.let(hikers::hiker)
        val difficulty = query.difficulty?.toDomain()
        return hiking.browsableHikes()
            .filter { hike ->
                (query.date == null || hike.details.startsAt.toLocalDate() == query.date) &&
                    (difficulty == null || hike.difficulty == difficulty)
            }
            .map { it to trails.trail(it.trailId).name }
            .filter { (_, trailName) -> query.trailName == null || trailName.contains(query.trailName, ignoreCase = true) }
            .sortedBy { (hike, _) -> hike.details.startsAt }
            .map { (hike, trailName) -> summaryOf(hike, trailName, member?.matchesSkillLevel(hike.difficulty)) }
    }

    private fun summaryOf(hike: Hike, trailName: String, matchesSkillLevel: Boolean?) = HikeSummary(
        id = hike.id.value,
        title = hike.details.title,
        description = hike.details.description,
        trailName = trailName,
        departurePoint = hike.meetingPoint.name,
        startsAt = hike.details.startsAt,
        durationMinutes = hike.details.duration.toMinutes().toInt(),
        registrationDeadline = hike.details.registrationDeadline,
        difficulty = hike.difficulty.toDto(),
        organizerName = hikers.hiker(hike.organizerId).profile.name,
        remainingPlaces = registration.roster(hike.id).remainingPlaces(),
        matchesSkillLevel = matchesSkillLevel,
    )
}

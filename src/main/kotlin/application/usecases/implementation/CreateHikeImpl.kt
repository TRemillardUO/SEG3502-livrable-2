package application.usecases.implementation

import application.dtos.queries.CreateHikeQuery
import application.services.Session
import application.usecases.CreateHike
import domain.hikers.HikersFacade
import domain.hiking.HikeDetails
import domain.hiking.HikingFacade
import domain.registration.RegistrationFacade
import domain.trails.TrailId
import domain.trails.TrailsFacade
import java.time.Duration
import java.util.UUID

class CreateHikeImpl(
    private val session: Session,
    private val hikers: HikersFacade,
    private val trails: TrailsFacade,
    private val hiking: HikingFacade,
    private val registration: RegistrationFacade,
) : CreateHike {

    override fun createHike(query: CreateHikeQuery): UUID {
        val user = session.requireUser()
        val organizer = hikers.hiker(user.requireHiker())
        val details = HikeDetails(
            query.title, query.description, query.startsAt, Duration.ofMinutes(query.durationMinutes.toLong()),
            query.registrationDeadline, query.capacity,
        )
        val hikeId = hiking.createHike(details, trails.trail(TrailId(query.trailId)), organizer.id, organizer.certification, user.actor)
        registration.openRoster(hikeId, details.capacity)
        return hikeId.value
    }
}

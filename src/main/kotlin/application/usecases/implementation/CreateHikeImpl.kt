package application.usecases.implementation

import application.dtos.queries.CreateHikeQuery
import application.services.Session
import application.usecases.CreateHike
import domain.hikers.HikersFacade
import domain.hiking.HikingFacade
import domain.registration.RegistrationFacade
import domain.trails.TrailsFacade
import java.util.UUID

class CreateHikeImpl(
    private val session: Session,
    private val hikers: HikersFacade,
    private val trails: TrailsFacade,
    private val hiking: HikingFacade,
    private val registration: RegistrationFacade,
) : CreateHike {

    override fun createHike(query: CreateHikeQuery): UUID = TODO()
}

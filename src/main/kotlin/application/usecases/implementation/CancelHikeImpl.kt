package application.usecases.implementation

import application.dtos.queries.CancelHikeQuery
import application.services.EmailService
import application.services.Session
import application.usecases.CancelHike
import domain.hikers.HikersFacade
import domain.hiking.HikingFacade
import domain.registration.RegistrationFacade

class CancelHikeImpl(
    private val session: Session,
    private val hiking: HikingFacade,
    private val registration: RegistrationFacade,
    private val hikers: HikersFacade,
    private val emailService: EmailService,
) : CancelHike {

    override fun cancelHike(query: CancelHikeQuery): Unit = TODO()
}

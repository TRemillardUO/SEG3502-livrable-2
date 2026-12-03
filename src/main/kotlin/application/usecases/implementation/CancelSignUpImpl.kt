package application.usecases.implementation

import application.dtos.queries.CancelSignUpQuery
import application.services.EmailService
import application.services.Session
import application.usecases.CancelSignUp
import domain.hikers.HikersFacade
import domain.hiking.HikingFacade
import domain.registration.RegistrationFacade

class CancelSignUpImpl(
    private val session: Session,
    private val hiking: HikingFacade,
    private val registration: RegistrationFacade,
    private val hikers: HikersFacade,
    private val emailService: EmailService,
) : CancelSignUp {

    override fun cancelSignUp(query: CancelSignUpQuery): Unit = TODO()
}

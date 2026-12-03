package application.usecases.implementation

import application.dtos.queries.SignUpForHikeQuery
import application.services.EmailService
import application.services.Session
import application.usecases.SignUpForHike
import domain.hikers.HikersFacade
import domain.hiking.HikingFacade
import domain.registration.RegistrationFacade
import java.util.UUID

class SignUpForHikeImpl(
    private val session: Session,
    private val hikers: HikersFacade,
    private val hiking: HikingFacade,
    private val registration: RegistrationFacade,
    private val emailService: EmailService,
) : SignUpForHike {

    override fun signUpForHike(query: SignUpForHikeQuery): UUID = TODO()
}

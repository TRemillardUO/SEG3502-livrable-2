package application.usecases.implementation

import application.dtos.queries.CancelSignUpQuery
import application.services.EmailMessage
import application.services.EmailService
import application.services.Session
import application.usecases.CancelSignUp
import domain.hikers.HikersFacade
import domain.hiking.HikeStatus
import domain.hiking.HikingFacade
import domain.registration.RegistrationFacade
import domain.registration.RegistrationId

class CancelSignUpImpl(
    private val session: Session,
    private val hiking: HikingFacade,
    private val registration: RegistrationFacade,
    private val hikers: HikersFacade,
    private val emailService: EmailService,
) : CancelSignUp {

    override fun cancelSignUp(query: CancelSignUpQuery) {
        val user = session.requireUser()
        val registrationId = RegistrationId(query.registrationId)
        val hike = hiking.openForRegistration(registration.rosterOf(registrationId).hikeId)

        val outcome = registration.cancel(registrationId, user.requireHiker())
        outcome.promotedHikerId?.let { promoted ->
            val body = "Une place s’est libérée : votre inscription à « ${hike.details.title} » est confirmée."
            emailService.send(EmailMessage(hikers.hiker(promoted).email, "Place confirmée", body))
        }
        if (outcome.hasRemainingPlaces && hike.status == HikeStatus.FULL) hiking.reopen(hike.id, user.actor)
    }
}

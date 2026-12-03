package application.usecases.implementation

import application.dtos.queries.SignUpForHikeQuery
import application.services.EmailMessage
import application.services.EmailService
import application.services.Session
import application.usecases.SignUpForHike
import domain.hikers.HikersFacade
import domain.hiking.HikeId
import domain.hiking.HikeStatus
import domain.hiking.HikingFacade
import domain.registration.RegistrationFacade
import domain.shared.DomainException
import java.util.UUID

class SignUpForHikeImpl(
    private val session: Session,
    private val hikers: HikersFacade,
    private val hiking: HikingFacade,
    private val registration: RegistrationFacade,
    private val emailService: EmailService,
) : SignUpForHike {

    override fun signUpForHike(query: SignUpForHikeQuery): UUID {
        val user = session.requireUser()
        val hiker = hikers.hiker(user.requireHiker())
        val hike = hiking.openForRegistration(HikeId(query.hikeId))
        if (!hiker.canSignUpFor(hike.difficulty)) throw DomainException("Adhésion inactive ou difficulté trop élevée")

        val outcome = registration.signUp(hike.id, hiker.id)
        if (outcome.hikeIsFull && hike.status == HikeStatus.OPEN) hiking.markFull(hike.id, user.actor)

        val body = outcome.waitlistPosition
            ?.let { "Vous êtes en liste d’attente pour « ${hike.details.title} », position $it." }
            ?: "Votre inscription à « ${hike.details.title} » est confirmée."
        emailService.send(EmailMessage(hiker.email, "Inscription à une randonnée", body))
        return outcome.registrationId.value
    }
}

package application.usecases.implementation

import application.dtos.queries.CancelHikeQuery
import application.services.EmailMessage
import application.services.EmailService
import application.services.Session
import application.usecases.CancelHike
import domain.hikers.HikersFacade
import domain.hiking.HikeId
import domain.hiking.HikingFacade
import domain.registration.RegistrationFacade
import domain.shared.DomainException

class CancelHikeImpl(
    private val session: Session,
    private val hiking: HikingFacade,
    private val registration: RegistrationFacade,
    private val hikers: HikersFacade,
    private val emailService: EmailService,
) : CancelHike {

    override fun cancelHike(query: CancelHikeQuery) {
        val user = session.requireUser()
        val hike = hiking.hike(HikeId(query.hikeId))
        if (!user.isAdministrator && user.hikerId != hike.organizerId) {
            throw DomainException("Réservé à l’organisateur responsable ou à un administrateur")
        }

        hiking.cancel(hike.id, query.reason, user.actor)
        val body = "La randonnée « ${hike.details.title} » est annulée. Motif : ${query.reason}"
        registration.cancelAll(hike.id).forEach { hikerId ->
            emailService.send(EmailMessage(hikers.hiker(hikerId).email, "Randonnée annulée", body))
        }
    }
}

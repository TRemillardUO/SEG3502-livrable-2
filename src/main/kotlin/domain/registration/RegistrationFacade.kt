package domain.registration

import domain.hikers.HikerId
import domain.hiking.HikeId
import domain.shared.DomainEventEmitter
import domain.shared.DomainException
import java.time.Clock

interface HikeRosterFactory {
    fun create(hikeId: HikeId, capacity: Int): HikeRoster
}

interface HikeRosterRepository {
    fun save(roster: HikeRoster)
    fun findByHikeId(hikeId: HikeId): HikeRoster?
    fun findByRegistrationId(registrationId: RegistrationId): HikeRoster?
}

data class SignUpOutcome(
    val registrationId: RegistrationId,
    val status: RegistrationStatus,
    val waitlistPosition: Int?,
    val hikeIsFull: Boolean,
)

data class CancellationOutcome(
    val hikeId: HikeId,
    val promotedHikerId: HikerId?,
    val hasRemainingPlaces: Boolean,
)

/** Opérations du sous-domaine Participation aux randonnées offertes à la couche application. */
class RegistrationFacade(
    private val rosters: HikeRosterRepository,
    private val rosterFactory: HikeRosterFactory,
    private val events: DomainEventEmitter,
    private val clock: Clock,
) {

    fun roster(hikeId: HikeId): HikeRoster =
        rosters.findByHikeId(hikeId) ?: throw DomainException("Aucune liste de participants : ${hikeId.value}")

    fun rosterOf(registrationId: RegistrationId): HikeRoster =
        rosters.findByRegistrationId(registrationId)
            ?: throw DomainException("Inscription inconnue : ${registrationId.value}")

    fun openRoster(hikeId: HikeId, capacity: Int): Unit = TODO()

    fun signUp(hikeId: HikeId, hikerId: HikerId): SignUpOutcome = TODO()

    /** Seul le propriétaire de l’inscription peut l’annuler. */
    fun cancel(registrationId: RegistrationId, requesterId: HikerId): CancellationOutcome = TODO()

    /** Annule toutes les inscriptions actives et retourne les membres concernés. */
    fun cancelAll(hikeId: HikeId): List<HikerId> = TODO()

    fun recordReminderSent(hikeId: HikeId, registrationId: RegistrationId): Unit = TODO()
}

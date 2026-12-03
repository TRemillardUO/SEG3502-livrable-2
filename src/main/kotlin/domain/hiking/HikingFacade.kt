package domain.hiking

import domain.hikers.HikerId
import domain.hikers.OrganizerCertification
import domain.shared.Actor
import domain.shared.DomainEventEmitter
import domain.shared.DomainException
import domain.trails.Trail
import java.time.Clock

/** Opérations du sous-domaine Gestion des randonnées offertes à la couche application. */
class HikingFacade(
    private val hikes: HikeRepository,
    private val hikeFactory: HikeFactory,
    private val events: DomainEventEmitter,
    private val clock: Clock,
) {

    fun hike(id: HikeId): Hike =
        hikes.findById(id) ?: throw DomainException("Randonnée inconnue : ${id.value}")

    /** Randonnées ouvertes ou complètes dont la date limite n’est pas atteinte. */
    fun browsableHikes(): List<Hike> = TODO()

    /**
     * Vérifie le sentier (randonnée permise, saison), la certification et le niveau de l’organisateur,
     * les détails et la date limite (future, avant le début, au plus deux semaines avant).
     */
    fun createHike(
        details: HikeDetails,
        trail: Trail,
        organizerId: HikerId,
        certification: OrganizerCertification?,
        by: Actor,
    ): HikeId = TODO()

    fun markFull(id: HikeId, by: Actor): Unit = TODO()

    fun reopen(id: HikeId, by: Actor): Unit = TODO()

    fun close(id: HikeId): Unit = TODO()

    fun cancel(id: HikeId, reason: String, by: Actor): Unit = TODO()
}

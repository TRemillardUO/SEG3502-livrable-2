package domain.hiking

import domain.hikers.HikerId
import domain.shared.Actor
import domain.shared.DomainException
import domain.trails.DeparturePoint
import domain.trails.Difficulty
import domain.trails.TrailId
import java.time.Duration
import java.time.OffsetDateTime
import java.util.UUID

@JvmInline
value class HikeId(val value: UUID)

enum class HikeStatus { OPEN, FULL, CLOSED, CANCELLED }

/** Renseignements saisis par l’organisateur. */
data class HikeDetails(
    val title: String,
    val description: String,
    val startsAt: OffsetDateTime,
    val duration: Duration,
    val registrationDeadline: OffsetDateTime,
    val capacity: Int,
)

/** Étape du cycle de vie : statut atteint, auteur et moment. */
data class StatusChange(val status: HikeStatus, val by: Actor, val at: OffsetDateTime)

data class Cancellation(val reason: String, val by: Actor, val at: OffsetDateTime)

/** Racine de l’agrégat Randonnée. Le premier changement de statut correspond à la création. */
class Hike(
    val id: HikeId,
    val trailId: TrailId,
    val organizerId: HikerId,
    val details: HikeDetails,
    val difficulty: Difficulty,
    val meetingPoint: DeparturePoint,
    statusHistory: List<StatusChange>,
    cancellation: Cancellation? = null,
) {
    private val history = statusHistory.toMutableList()

    val statusHistory: List<StatusChange> get() = history
    val status: HikeStatus get() = history.last().status
    val createdBy: Actor get() = history.first().by
    val createdAt: OffsetDateTime get() = history.first().at

    var cancellation: Cancellation? = cancellation
        private set

    fun hasStarted(now: OffsetDateTime): Boolean = !now.isBefore(details.startsAt)

    fun isRegistrationOpen(now: OffsetDateTime): Boolean =
        isAcceptingRegistrations() && now.isBefore(details.registrationDeadline)

    private fun isAcceptingRegistrations(): Boolean = status == HikeStatus.OPEN || status == HikeStatus.FULL

    /** La dernière place est prise. */
    fun markFull(by: Actor, at: OffsetDateTime): HikeBecameFull {
        transition(HikeStatus.OPEN, HikeStatus.FULL, by, at)
        return HikeBecameFull(id, by, at)
    }

    /** Une place confirmée s’est libérée sans être reprise. */
    fun reopen(by: Actor, at: OffsetDateTime): HikeReopened {
        transition(HikeStatus.FULL, HikeStatus.OPEN, by, at)
        return HikeReopened(id, by, at)
    }

    /** Fermeture automatique à la date limite; attribuée au système. */
    fun close(at: OffsetDateTime): HikeClosed {
        if (!isAcceptingRegistrations()) throw DomainException("Randonnée non ouverte : $status")
        if (isRegistrationOpen(at)) throw DomainException("Date limite d’inscription non atteinte")
        history += StatusChange(HikeStatus.CLOSED, Actor.System, at)
        return HikeClosed(id, at)
    }

    /** Possible à tout moment avant le début, avec un motif. */
    fun cancel(reason: String, by: Actor, at: OffsetDateTime): HikeCancelled {
        if (status == HikeStatus.CANCELLED) throw DomainException("Randonnée déjà annulée")
        if (hasStarted(at)) throw DomainException("Randonnée déjà commencée")
        if (reason.isBlank()) throw DomainException("Motif d’annulation requis")
        cancellation = Cancellation(reason, by, at)
        history += StatusChange(HikeStatus.CANCELLED, by, at)
        return HikeCancelled(id, reason, by, at)
    }

    private fun transition(from: HikeStatus, to: HikeStatus, by: Actor, at: OffsetDateTime) {
        if (status != from) throw DomainException("Transition $status → $to impossible")
        history += StatusChange(to, by, at)
    }
}

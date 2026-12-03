package domain.hiking

import domain.hikers.HikerId
import domain.shared.Actor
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
        (status == HikeStatus.OPEN || status == HikeStatus.FULL) && now.isBefore(details.registrationDeadline)

    fun markFull(by: Actor, at: OffsetDateTime): HikeBecameFull = TODO()

    fun reopen(by: Actor, at: OffsetDateTime): HikeReopened = TODO()

    fun close(at: OffsetDateTime): HikeClosed = TODO()

    fun cancel(reason: String, by: Actor, at: OffsetDateTime): HikeCancelled = TODO()
}

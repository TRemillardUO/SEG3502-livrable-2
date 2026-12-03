package domain.hiking

import domain.hikers.HikerId
import domain.shared.Actor
import domain.shared.DomainEvent
import domain.trails.TrailId
import java.time.OffsetDateTime

data class HikeCreated(
    val hikeId: HikeId,
    val organizerId: HikerId,
    val trailId: TrailId,
    val by: Actor,
    override val occurredAt: OffsetDateTime,
) : DomainEvent

data class HikeBecameFull(val hikeId: HikeId, val by: Actor, override val occurredAt: OffsetDateTime) : DomainEvent

data class HikeReopened(val hikeId: HikeId, val by: Actor, override val occurredAt: OffsetDateTime) : DomainEvent

data class HikeClosed(val hikeId: HikeId, override val occurredAt: OffsetDateTime) : DomainEvent

data class HikeCancelled(
    val hikeId: HikeId,
    val reason: String,
    val by: Actor,
    override val occurredAt: OffsetDateTime,
) : DomainEvent

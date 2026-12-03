package domain.hikers

import domain.shared.DomainEvent
import domain.trails.Difficulty
import java.time.OffsetDateTime

data class HikerRegistered(val hikerId: HikerId, val email: String, override val occurredAt: OffsetDateTime) : DomainEvent

data class InvitationCodeUsed(val code: String, val hikerId: HikerId, override val occurredAt: OffsetDateTime) : DomainEvent

data class HikerProfileUpdated(val hikerId: HikerId, override val occurredAt: OffsetDateTime) : DomainEvent

data class MembershipStatusChanged(
    val hikerId: HikerId,
    val status: MembershipStatus,
    override val occurredAt: OffsetDateTime,
) : DomainEvent

data class OrganizerApproved(
    val hikerId: HikerId,
    val certificateNumber: String,
    val organizerLevel: Difficulty,
    override val occurredAt: OffsetDateTime,
) : DomainEvent

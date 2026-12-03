package domain.registration

import domain.hikers.HikerId
import domain.hiking.HikeId
import domain.shared.DomainEvent
import java.time.OffsetDateTime

data class HikerSignedUp(
    val hikeId: HikeId,
    val registrationId: RegistrationId,
    val hikerId: HikerId,
    override val occurredAt: OffsetDateTime,
) : DomainEvent

data class HikerWaitlisted(
    val hikeId: HikeId,
    val registrationId: RegistrationId,
    val hikerId: HikerId,
    val position: Int,
    override val occurredAt: OffsetDateTime,
) : DomainEvent

data class SignUpCancelled(
    val hikeId: HikeId,
    val registrationId: RegistrationId,
    val hikerId: HikerId,
    override val occurredAt: OffsetDateTime,
) : DomainEvent

data class WaitlistedHikerPromoted(
    val hikeId: HikeId,
    val registrationId: RegistrationId,
    val hikerId: HikerId,
    override val occurredAt: OffsetDateTime,
) : DomainEvent

data class ReminderRecorded(
    val hikeId: HikeId,
    val registrationId: RegistrationId,
    val hikerId: HikerId,
    override val occurredAt: OffsetDateTime,
) : DomainEvent

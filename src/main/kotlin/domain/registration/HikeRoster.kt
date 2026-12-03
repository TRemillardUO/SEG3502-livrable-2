package domain.registration

import domain.hikers.HikerId
import domain.hiking.HikeId
import domain.shared.DomainEvent
import domain.shared.DomainException
import java.time.OffsetDateTime
import java.util.UUID

@JvmInline
value class RegistrationId(val value: UUID)

enum class RegistrationStatus { CONFIRMED, WAITLISTED, CANCELLED }

/** Inscription d’un randonneur; modifiée seulement par sa liste de participants. */
class Registration(
    val id: RegistrationId,
    val hikerId: HikerId,
    val registeredAt: OffsetDateTime,
    status: RegistrationStatus,
    reminderSent: Boolean = false,
) {
    var status: RegistrationStatus = status
        private set
    var reminderSent: Boolean = reminderSent
        private set

    val isActive: Boolean get() = status != RegistrationStatus.CANCELLED

    internal fun confirm() {
        status = RegistrationStatus.CONFIRMED
    }

    internal fun cancel() {
        status = RegistrationStatus.CANCELLED
    }

    internal fun markReminderSent() {
        reminderSent = true
    }
}

/**
 * Racine de l’agrégat Liste des participants d’une randonnée.
 * Garantit la capacité et l’ordre d’inscription de la liste d’attente.
 */
class HikeRoster(
    val hikeId: HikeId,
    val capacity: Int,
    registrations: List<Registration> = emptyList(),
) {
    private val entries = registrations.toMutableList()

    val registrations: List<Registration> get() = entries

    fun confirmed(): List<Registration> = entries.filter { it.status == RegistrationStatus.CONFIRMED }

    fun waitlist(): List<Registration> =
        entries.filter { it.status == RegistrationStatus.WAITLISTED }.sortedBy { it.registeredAt }

    fun remainingPlaces(): Int = capacity - entries.count { it.status == RegistrationStatus.CONFIRMED }

    fun isFull(): Boolean = remainingPlaces() <= 0

    fun registration(id: RegistrationId): Registration? = entries.find { it.id == id }

    fun activeRegistrationOf(hikerId: HikerId): Registration? = entries.find { it.hikerId == hikerId && it.isActive }

    /** Position (à partir de 1) d’une inscription dans la liste d’attente, ou null. */
    fun waitlistPosition(registrationId: RegistrationId): Int? =
        waitlist().indexOfFirst { it.id == registrationId }.takeIf { it >= 0 }?.plus(1)

    /** Place confirmée si la capacité le permet, sinon liste d’attente; une seule inscription active par membre. */
    fun signUp(hikerId: HikerId, at: OffsetDateTime): List<DomainEvent> {
        if (activeRegistrationOf(hikerId) != null) throw DomainException("Inscription déjà active pour ce membre")
        val id = RegistrationId(UUID.randomUUID())
        val event = if (isFull()) {
            HikerWaitlisted(hikeId, id, hikerId, waitlist().size + 1, at)
        } else {
            HikerSignedUp(hikeId, id, hikerId, at)
        }
        val status = if (event is HikerWaitlisted) RegistrationStatus.WAITLISTED else RegistrationStatus.CONFIRMED
        entries += Registration(id, hikerId, at, status)
        return listOf(event)
    }

    /** Annule l’inscription; une place confirmée libérée revient au premier en attente. */
    fun cancel(registrationId: RegistrationId, at: OffsetDateTime): List<DomainEvent> {
        val registration = registration(registrationId)?.takeIf { it.isActive }
            ?: throw DomainException("Aucune inscription active : ${registrationId.value}")
        val freesAPlace = registration.status == RegistrationStatus.CONFIRMED
        registration.cancel()
        val events = mutableListOf<DomainEvent>(SignUpCancelled(hikeId, registration.id, registration.hikerId, at))
        if (freesAPlace) {
            waitlist().firstOrNull()?.let { next ->
                next.confirm()
                events += WaitlistedHikerPromoted(hikeId, next.id, next.hikerId, at)
            }
        }
        return events
    }

    /** Annulation de la randonnée : toutes les inscriptions actives deviennent annulées. */
    fun cancelAll(at: OffsetDateTime): List<SignUpCancelled> =
        entries.filter { it.isActive }.map { registration ->
            registration.cancel()
            SignUpCancelled(hikeId, registration.id, registration.hikerId, at)
        }

    fun recordReminderSent(registrationId: RegistrationId, at: OffsetDateTime): DomainEvent {
        val registration = registration(registrationId)?.takeIf { it.status == RegistrationStatus.CONFIRMED }
            ?: throw DomainException("Aucune inscription confirmée : ${registrationId.value}")
        registration.markReminderSent()
        return ReminderRecorded(hikeId, registration.id, registration.hikerId, at)
    }
}

package domain.shared

import java.time.OffsetDateTime
import java.util.UUID

/** Fait du domaine émis après chaque changement d’état. */
interface DomainEvent {
    val occurredAt: OffsetDateTime
}

/** Publie les événements de domaine; l’implémentation est fournie hors du domaine. */
fun interface DomainEventEmitter {
    fun emit(event: DomainEvent)
}

/** Auteur d’une transition : un utilisateur connecté ou le système. */
sealed interface Actor {
    data class User(val accountId: UUID) : Actor
    data object System : Actor
}

/** Règle du domaine non respectée; la commande est refusée sans changement d’état. */
class DomainException(message: String) : RuntimeException(message)

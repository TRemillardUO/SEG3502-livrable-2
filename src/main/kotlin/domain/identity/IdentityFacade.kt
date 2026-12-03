package domain.identity

import domain.hikers.HikerId
import domain.shared.DomainEventEmitter
import domain.shared.DomainException
import java.time.Clock

/** Opérations du sous-domaine Identité et accès offertes à la couche application. */
class IdentityFacade(
    private val accounts: AccountRepository,
    private val accountFactory: AccountFactory,
    private val events: DomainEventEmitter,
    private val clock: Clock,
) {

    fun account(id: AccountId): Account =
        accounts.findById(id) ?: throw DomainException("Compte inconnu : ${id.value}")

    fun isEmailInUse(email: String): Boolean = accounts.findByEmail(email) != null

    /** Crée le compte d’un randonneur avec le rôle HIKER; le courriel doit être unique. */
    fun createAccount(email: String, passwordHash: PasswordHash, hikerId: HikerId): AccountId = TODO()
}

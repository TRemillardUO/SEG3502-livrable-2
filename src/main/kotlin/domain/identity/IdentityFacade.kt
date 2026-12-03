package domain.identity

import domain.hikers.HikerId
import domain.shared.DomainEventEmitter
import domain.shared.DomainException
import java.time.Clock
import java.time.OffsetDateTime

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

    fun requireEmailAvailable(email: String) {
        if (isEmailInUse(email)) throw DomainException("Courriel déjà utilisé")
    }

    /** Crée le compte d’un randonneur avec le rôle HIKER; le courriel doit être unique. */
    fun createAccount(email: String, passwordHash: PasswordHash, hikerId: HikerId): AccountId {
        requireEmailAvailable(email)
        val account = accountFactory.create(email, passwordHash, hikerId)
        accounts.save(account)
        events.emit(AccountCreated(account.id, email, now()))
        return account.id
    }

    private fun now(): OffsetDateTime = OffsetDateTime.now(clock)
}

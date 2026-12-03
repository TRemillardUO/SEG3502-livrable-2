package domain.identity

import domain.hikers.HikerId
import domain.shared.DomainEvent
import java.time.OffsetDateTime
import java.util.UUID

@JvmInline
value class AccountId(val value: UUID)

/** Mot de passe haché; le mot de passe en clair n’entre jamais dans le domaine. */
@JvmInline
value class PasswordHash(val value: String)

enum class Role { HIKER, ADMINISTRATOR }

/** Racine de l’agrégat Compte : identifiants de connexion et rôles. */
class Account(
    val id: AccountId,
    val email: String,
    val passwordHash: PasswordHash,
    val roles: Set<Role>,
    val hikerId: HikerId?,
)

data class AccountCreated(val accountId: AccountId, val email: String, override val occurredAt: OffsetDateTime) : DomainEvent

interface AccountFactory {
    fun create(email: String, passwordHash: PasswordHash, hikerId: HikerId): Account
}

interface AccountRepository {
    fun save(account: Account)
    fun findById(id: AccountId): Account?
    fun findByEmail(email: String): Account?
}

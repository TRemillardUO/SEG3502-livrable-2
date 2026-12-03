package application.usecases.implementation

import application.dtos.queries.RegisterHikerQuery
import application.services.PasswordHasher
import application.usecases.RegisterHiker
import domain.hikers.HikersFacade
import domain.identity.IdentityFacade
import java.time.Clock
import java.time.LocalDate
import java.util.UUID

class RegisterHikerImpl(
    private val hikers: HikersFacade,
    private val identity: IdentityFacade,
    private val passwordHasher: PasswordHasher,
    private val clock: Clock,
) : RegisterHiker {

    /** Le courriel est vérifié avant toute création pour qu’un refus ne consomme aucun code. */
    override fun registerHiker(query: RegisterHikerQuery): UUID {
        identity.requireEmailAvailable(query.email)
        val hikerId = hikers.registerHiker(
            query.invitationCode, query.email, query.profile.toDomain(), query.waiver.toDomain(LocalDate.now(clock)),
        )
        identity.createAccount(query.email, passwordHasher.hash(query.password), hikerId)
        return hikerId.value
    }
}

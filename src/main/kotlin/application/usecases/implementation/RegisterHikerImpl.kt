package application.usecases.implementation

import application.dtos.queries.RegisterHikerQuery
import application.services.PasswordHasher
import application.usecases.RegisterHiker
import domain.hikers.HikersFacade
import domain.identity.IdentityFacade
import java.time.Clock
import java.util.UUID

class RegisterHikerImpl(
    private val hikers: HikersFacade,
    private val identity: IdentityFacade,
    private val passwordHasher: PasswordHasher,
    private val clock: Clock,
) : RegisterHiker {

    override fun registerHiker(query: RegisterHikerQuery): UUID = TODO()
}

package application.usecases

import application.dtos.queries.RegisterHikerQuery
import java.util.UUID

/** Création de compte autorisée par un code d’invitation valide. */
interface RegisterHiker {
    fun registerHiker(query: RegisterHikerQuery): UUID
}

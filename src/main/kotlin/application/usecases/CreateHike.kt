package application.usecases

import application.dtos.queries.CreateHikeQuery
import java.util.UUID

/** L’organisateur est identifié par sa session, pas par le DTO. */
interface CreateHike {
    fun createHike(query: CreateHikeQuery): UUID
}

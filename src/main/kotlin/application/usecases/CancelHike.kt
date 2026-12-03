package application.usecases

import application.dtos.queries.CancelHikeQuery

/** Réservé à l’organisateur responsable ou à un administrateur avant le départ. */
interface CancelHike {
    fun cancelHike(query: CancelHikeQuery)
}

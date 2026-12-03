package application.usecases

import application.dtos.queries.CloseHikeQuery

/** Commande automatique exécutée à la date limite d’inscription. */
interface CloseHike {
    fun closeHike(query: CloseHikeQuery)
}

package application.usecases

import application.dtos.queries.CancelSignUpQuery

/** Seul le propriétaire peut annuler son inscription avant la date limite. */
interface CancelSignUp {
    fun cancelSignUp(query: CancelSignUpQuery)
}

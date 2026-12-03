package application.usecases

import application.dtos.queries.SignUpForHikeQuery
import java.util.UUID

/** Le membre est identifié par sa session; place et attente sont attribuées atomiquement. */
interface SignUpForHike {
    fun signUpForHike(query: SignUpForHikeQuery): UUID
}

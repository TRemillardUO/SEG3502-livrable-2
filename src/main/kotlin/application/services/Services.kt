package application.services

import domain.hikers.HikerId
import domain.identity.AccountId
import domain.identity.PasswordHash
import domain.identity.Role
import domain.trails.DeparturePoint
import java.time.LocalDate

data class EmailMessage(val to: String, val subject: String, val body: String)

/** Service de courriel externe. */
interface EmailService {
    fun send(message: EmailMessage)
}

enum class Precipitation { NONE, RAIN, SNOW }

/** Service météo externe; peut lever une exception lorsqu’il est indisponible. */
interface WeatherService {
    fun precipitationForecast(location: DeparturePoint, date: LocalDate): Precipitation
}

/** Hachage du mot de passe avant son entrée dans le domaine. */
interface PasswordHasher {
    fun hash(rawPassword: String): PasswordHash
}

/** Utilisateur de la session courante. */
data class CurrentUser(val accountId: AccountId, val hikerId: HikerId?, val roles: Set<Role>) {
    val isAdministrator: Boolean get() = Role.ADMINISTRATOR in roles
}

/** Session de l’utilisateur connecté, fournie par la couche Web (livrable 3). */
interface Session {
    fun currentUser(): CurrentUser?
}

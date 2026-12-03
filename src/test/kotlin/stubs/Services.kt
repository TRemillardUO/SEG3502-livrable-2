package stubs

import application.services.CurrentUser
import application.services.EmailMessage
import application.services.EmailService
import application.services.PasswordHasher
import application.services.Precipitation
import application.services.Session
import application.services.WeatherService
import domain.identity.PasswordHash
import domain.shared.DomainEvent
import domain.shared.DomainEventEmitter
import domain.trails.DeparturePoint
import java.time.LocalDate

class RecordingEventEmitter : DomainEventEmitter {
    val events = mutableListOf<DomainEvent>()
    override fun emit(event: DomainEvent) { events += event }
    inline fun <reified T : DomainEvent> ofType(): List<T> = events.filterIsInstance<T>()
}

class RecordingEmailService : EmailService {
    val sent = mutableListOf<EmailMessage>()
    override fun send(message: EmailMessage) { sent += message }
    fun sentTo(address: String) = sent.filter { it.to == address }
}

/** Prévision fixée par le scénario; un service indisponible lève une exception. */
class StubWeatherService : WeatherService {
    var forecast = Precipitation.NONE
    var available = true
    override fun precipitationForecast(location: DeparturePoint, date: LocalDate): Precipitation {
        check(available) { "Service météo indisponible" }
        return forecast
    }
}

class StubPasswordHasher : PasswordHasher {
    override fun hash(rawPassword: String) = PasswordHash("hash:" + rawPassword.reversed())
}

class StubSession : Session {
    var user: CurrentUser? = null
    override fun currentUser() = user
}

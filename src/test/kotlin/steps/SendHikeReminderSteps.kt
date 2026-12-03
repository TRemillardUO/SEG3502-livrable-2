package steps

import application.dtos.queries.SendHikeReminderQuery
import application.services.Precipitation
import application.usecases.implementation.SendHikeReminderImpl.Companion.WEATHER_WARNING
import domain.hikers.Hiker
import domain.hiking.Hike
import domain.hiking.HikeStatus
import domain.registration.ReminderRecorded
import domain.trails.Trail
import io.cucumber.java.fr.Alors
import io.cucumber.java.fr.Et
import io.cucumber.java.fr.Etantdonné
import io.cucumber.java.fr.Quand
import org.assertj.core.api.Assertions.assertThat
import java.time.format.DateTimeFormatter

class SendHikeReminderSteps {
    private val world get() = World.current

    private lateinit var trail: Trail
    private lateinit var hike: Hike
    private lateinit var participants: List<Hiker>
    private lateinit var waiting: Hiker

    @Etantdonné("une randonnée non annulée qui commence dans 24 heures")
    fun hikeStartingIn24Hours() {
        trail = world.aTrail(name = "Sentier de Luskville")
        hike = world.aHike(
            trail, world.anOrganizer(), capacity = 2, startsAt = world.now.plusHours(24),
            registrationDeadline = world.now.minusHours(2), status = HikeStatus.CLOSED,
        )
    }

    @Et("des inscriptions confirmées dont le rappel n’a pas été envoyé")
    fun confirmedRegistrationsWithoutReminder() {
        participants = listOf(world.aHiker(), world.aHiker())
        waiting = world.aHiker()
        world.aRoster(hike, world.confirmed(participants[0]), world.confirmed(participants[1]), world.waitlisted(waiting))
    }

    @Et("^les prévisions au point de départ pour la date de la randonnée sont (.+)$")
    fun forecastIs(forecast: String) {
        when (forecast) {
            "pluie" -> world.weather.forecast = Precipitation.RAIN
            "neige" -> world.weather.forecast = Precipitation.SNOW
            "sans pluie" -> world.weather.forecast = Precipitation.NONE
            "indisponibles" -> world.weather.available = false
            else -> error("Prévision inconnue : $forecast")
        }
    }

    @Quand("le système prépare le rappel")
    fun systemPreparesReminder() {
        world.sendHikeReminder.sendHikeReminder(SendHikeReminderQuery(hike.id.value))
    }

    @Alors("chaque participant confirmé reçoit la date, l’heure, le sentier et le point de départ")
    fun participantsReceiveDetails() {
        val start = hike.details.startsAt
        participants.forEach { participant ->
            assertThat(reminderTo(participant)).contains(
                start.toLocalDate().toString(), start.format(DateTimeFormatter.ofPattern("HH:mm")),
                trail.name, trail.departurePoint.name,
            )
        }
        assertThat(world.roster(hike.id).confirmed().map { it.reminderSent }).containsOnly(true)
        assertThat(world.events.ofType<ReminderRecorded>().map { it.hikerId })
            .containsExactlyInAnyOrderElementsOf(participants.map { it.id })
    }

    @Et("^le courriel est envoyé (avec un|sans) avertissement météo$")
    fun emailWithOrWithoutWarning(kind: String) {
        participants.forEach { participant ->
            val body = reminderTo(participant)
            if (kind == "avec un") assertThat(body).contains(WEATHER_WARNING) else assertThat(body).doesNotContain(WEATHER_WARNING)
        }
    }

    @Et("aucun rappel n’est envoyé aux membres en attente")
    fun noReminderForWaitlist() {
        assertThat(world.emails.sentTo(waiting.email)).isEmpty()
        assertThat(world.roster(hike.id).activeRegistrationOf(waiting.id)?.reminderSent).isFalse()
    }

    private fun reminderTo(participant: Hiker): String = world.emails.sentTo(participant.email).single().body
}

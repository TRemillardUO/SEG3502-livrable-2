package application.usecases.implementation

import application.dtos.queries.SendHikeReminderQuery
import application.services.EmailMessage
import application.services.EmailService
import application.services.Precipitation
import application.services.WeatherService
import application.usecases.SendHikeReminder
import domain.hikers.HikersFacade
import domain.hiking.Hike
import domain.hiking.HikeId
import domain.hiking.HikeStatus
import domain.hiking.HikingFacade
import domain.registration.RegistrationFacade
import domain.shared.DomainException
import domain.trails.TrailsFacade
import java.time.format.DateTimeFormatter

class SendHikeReminderImpl(
    private val hiking: HikingFacade,
    private val trails: TrailsFacade,
    private val registration: RegistrationFacade,
    private val hikers: HikersFacade,
    private val weatherService: WeatherService,
    private val emailService: EmailService,
) : SendHikeReminder {

    override fun sendHikeReminder(query: SendHikeReminderQuery) {
        val hike = hiking.hike(HikeId(query.hikeId))
        if (hike.status == HikeStatus.CANCELLED) throw DomainException("Randonnée annulée : aucun rappel")

        val body = reminderBody(hike, trails.trail(hike.trailId).name, precipitationExpected(hike))
        registration.roster(hike.id).confirmed().filterNot { it.reminderSent }.forEach { participant ->
            emailService.send(EmailMessage(hikers.hiker(participant.hikerId).email, "Rappel de randonnée", body))
            registration.recordReminderSent(hike.id, participant.id)
        }
    }

    /** Un service météo indisponible ne bloque pas le rappel : il part sans avertissement. */
    private fun precipitationExpected(hike: Hike): Boolean = try {
        weatherService.precipitationForecast(hike.meetingPoint, hike.details.startsAt.toLocalDate()) != Precipitation.NONE
    } catch (unavailable: RuntimeException) {
        false
    }

    private fun reminderBody(hike: Hike, trailName: String, precipitationExpected: Boolean): String {
        val start = hike.details.startsAt
        val reminder = "Rappel : « ${hike.details.title} » le ${start.toLocalDate()} à ${start.format(TIME)}, " +
            "sentier $trailName, départ : ${hike.meetingPoint.name}."
        return if (precipitationExpected) "$reminder\n$WEATHER_WARNING : pluie ou neige prévue." else reminder
    }

    companion object {
        const val WEATHER_WARNING = "Avertissement météo"
        private val TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    }
}

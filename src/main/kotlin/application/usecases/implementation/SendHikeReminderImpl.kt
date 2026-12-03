package application.usecases.implementation

import application.dtos.queries.SendHikeReminderQuery
import application.services.EmailService
import application.services.WeatherService
import application.usecases.SendHikeReminder
import domain.hikers.HikersFacade
import domain.hiking.HikingFacade
import domain.registration.RegistrationFacade
import domain.trails.TrailsFacade

class SendHikeReminderImpl(
    private val hiking: HikingFacade,
    private val trails: TrailsFacade,
    private val registration: RegistrationFacade,
    private val hikers: HikersFacade,
    private val weatherService: WeatherService,
    private val emailService: EmailService,
) : SendHikeReminder {

    override fun sendHikeReminder(query: SendHikeReminderQuery): Unit = TODO()

    companion object {
        const val WEATHER_WARNING = "Avertissement météo"
    }
}

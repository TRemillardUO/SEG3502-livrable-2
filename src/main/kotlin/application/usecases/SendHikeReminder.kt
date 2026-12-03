package application.usecases

import application.dtos.queries.SendHikeReminderQuery

/** Commande automatique exécutée un jour avant la randonnée. */
interface SendHikeReminder {
    fun sendHikeReminder(query: SendHikeReminderQuery)
}

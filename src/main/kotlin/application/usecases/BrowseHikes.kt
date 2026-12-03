package application.usecases

import application.dtos.queries.BrowseHikesQuery
import application.dtos.results.HikeSummary

/** Consultation publique; la compatibilité utilise le membre connecté, s’il existe. */
interface BrowseHikes {
    fun browseHikes(query: BrowseHikesQuery): List<HikeSummary>
}

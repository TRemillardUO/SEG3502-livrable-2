package application.usecases.implementation

import application.dtos.queries.BrowseHikesQuery
import application.dtos.results.HikeSummary
import application.services.Session
import application.usecases.BrowseHikes
import domain.hikers.HikersFacade
import domain.hiking.HikingFacade
import domain.registration.RegistrationFacade
import domain.trails.TrailsFacade

class BrowseHikesImpl(
    private val session: Session,
    private val hiking: HikingFacade,
    private val trails: TrailsFacade,
    private val hikers: HikersFacade,
    private val registration: RegistrationFacade,
) : BrowseHikes {

    override fun browseHikes(query: BrowseHikesQuery): List<HikeSummary> = TODO()
}

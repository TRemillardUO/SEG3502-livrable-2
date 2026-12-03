package application.usecases.implementation

import application.dtos.queries.CloseHikeQuery
import application.usecases.CloseHike
import domain.hiking.HikeId
import domain.hiking.HikingFacade

class CloseHikeImpl(
    private val hiking: HikingFacade,
) : CloseHike {

    override fun closeHike(query: CloseHikeQuery) = hiking.close(HikeId(query.hikeId))
}

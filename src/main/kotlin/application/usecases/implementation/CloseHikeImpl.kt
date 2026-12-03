package application.usecases.implementation

import application.dtos.queries.CloseHikeQuery
import application.usecases.CloseHike
import domain.hiking.HikingFacade

class CloseHikeImpl(
    private val hiking: HikingFacade,
) : CloseHike {

    override fun closeHike(query: CloseHikeQuery): Unit = TODO()
}

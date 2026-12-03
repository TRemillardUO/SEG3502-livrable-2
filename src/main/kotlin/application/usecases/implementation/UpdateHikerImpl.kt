package application.usecases.implementation

import application.dtos.queries.ApproveOrganizerQuery
import application.dtos.queries.UpdateHikerProfileQuery
import application.dtos.queries.UpdateMembershipStatusQuery
import application.services.Session
import application.usecases.UpdateHiker
import domain.hikers.HikersFacade
import java.time.Clock

class UpdateHikerImpl(
    private val session: Session,
    private val hikers: HikersFacade,
    private val clock: Clock,
) : UpdateHiker {

    override fun updateHikerProfile(query: UpdateHikerProfileQuery): Unit = TODO()

    override fun updateMembershipStatus(query: UpdateMembershipStatusQuery): Unit = TODO()

    override fun approveOrganizer(query: ApproveOrganizerQuery): Unit = TODO()
}

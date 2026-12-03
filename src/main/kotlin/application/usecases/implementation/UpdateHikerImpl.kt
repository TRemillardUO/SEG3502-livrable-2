package application.usecases.implementation

import application.dtos.queries.ApproveOrganizerQuery
import application.dtos.queries.UpdateHikerProfileQuery
import application.dtos.queries.UpdateMembershipStatusQuery
import application.services.Session
import application.usecases.UpdateHiker
import domain.hikers.HikerId
import domain.hikers.HikersFacade
import domain.hikers.MembershipStatus
import domain.hikers.OrganizerCertification
import java.time.Clock
import java.time.LocalDate

class UpdateHikerImpl(
    private val session: Session,
    private val hikers: HikersFacade,
    private val clock: Clock,
) : UpdateHiker {

    override fun updateHikerProfile(query: UpdateHikerProfileQuery) {
        val hikerId = session.requireUser().requireHiker()
        hikers.updateProfile(hikerId, query.profile.toDomain(), query.guardianWaiver?.toDomain(LocalDate.now(clock)))
    }

    override fun updateMembershipStatus(query: UpdateMembershipStatusQuery) {
        session.requireAdministrator()
        hikers.changeMembershipStatus(HikerId(query.hikerId), MembershipStatus.valueOf(query.status.name))
    }

    override fun approveOrganizer(query: ApproveOrganizerQuery) {
        session.requireAdministrator()
        val certification = OrganizerCertification(
            query.certificateNumber, query.issuedOn, query.expiresOn, query.organizerLevel.toDomain(),
        )
        hikers.approveOrganizer(HikerId(query.hikerId), certification)
    }
}

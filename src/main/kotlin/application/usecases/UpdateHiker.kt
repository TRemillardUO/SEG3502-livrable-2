package application.usecases

import application.dtos.queries.UpdateHikerProfileQuery
import application.dtos.queries.UpdateMembershipStatusQuery
import application.dtos.queries.ApproveOrganizerQuery

/** Les droits dépendent de la modification demandée. */
interface UpdateHiker {
    // Profil du membre connecté.
    fun updateHikerProfile(query: UpdateHikerProfileQuery)
    // Administrateur seulement.
    fun updateMembershipStatus(query: UpdateMembershipStatusQuery)
    // Administrateur seulement.
    fun approveOrganizer(query: ApproveOrganizerQuery)
}

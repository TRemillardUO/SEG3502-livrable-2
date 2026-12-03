package domain.hikers

import domain.shared.DomainEventEmitter
import domain.shared.DomainException
import java.time.Clock

/** Opérations du sous-domaine Profils et qualifications offertes à la couche application. */
class HikersFacade(
    private val hikers: HikerRepository,
    private val invitationCodes: InvitationCodeRepository,
    private val hikerFactory: HikerFactory,
    private val events: DomainEventEmitter,
    private val clock: Clock,
) {

    fun hiker(id: HikerId): Hiker =
        hikers.findById(id) ?: throw DomainException("Randonneur inconnu : ${id.value}")

    /** Code valide et inutilisé, profil complet et décharge valide; le code est consommé. */
    fun registerHiker(invitationCode: String, email: String, profile: HikerProfile, waiver: Waiver): HikerId = TODO()

    fun updateProfile(id: HikerId, profile: HikerProfile, guardianWaiver: Waiver?): Unit = TODO()

    fun changeMembershipStatus(id: HikerId, status: MembershipStatus): Unit = TODO()

    fun approveOrganizer(id: HikerId, certification: OrganizerCertification): Unit = TODO()
}

package domain.hikers

import domain.trails.Difficulty
import java.time.LocalDate
import java.time.OffsetDateTime
import java.util.UUID

@JvmInline
value class HikerId(val value: UUID)

enum class SkillLevel {
    BEGINNER, INTERMEDIATE, ADVANCED, EXPERT;

    /** Difficulté la plus élevée permise : un niveau au-dessus de l’habileté. */
    fun maxDifficulty(): Difficulty = when (this) {
        BEGINNER -> Difficulty.MODERATE
        INTERMEDIATE -> Difficulty.DIFFICULT
        ADVANCED, EXPERT -> Difficulty.VERY_DIFFICULT
    }
}

enum class MembershipStatus { ACTIVE, EXPIRED, SUSPENDED }

data class EmergencyContact(val name: String, val phone: String)

data class HikerProfile(
    val name: String,
    val phone: String,
    val address: String,
    val birthDate: LocalDate,
    val emergencyContact: EmergencyContact,
    val skillLevel: SkillLevel,
) {
    fun isComplete(): Boolean =
        listOf(name, phone, address, emergencyContact.name, emergencyContact.phone).all { it.isNotBlank() }

    fun isMinorOn(date: LocalDate): Boolean = birthDate.plusYears(18).isAfter(date)
}

/** Décharge acceptée par le membre adulte, ou par un tuteur nommé pour un mineur. */
data class Waiver(
    val signedOn: LocalDate,
    val memberAccepted: Boolean,
    val guardianAccepted: Boolean = false,
    val guardianName: String? = null,
) {
    fun isValidFor(profile: HikerProfile): Boolean =
        if (profile.isMinorOn(signedOn)) guardianAccepted && !guardianName.isNullOrBlank() else memberAccepted
}

/** Certification de chef de randonnée délivrée par le club. */
data class OrganizerCertification(
    val certificateNumber: String,
    val issuedOn: LocalDate,
    val expiresOn: LocalDate,
    val organizerLevel: Difficulty,
) {
    fun isConsistent(): Boolean = certificateNumber.isNotBlank() && issuedOn.isBefore(expiresOn)

    fun isValidOn(date: LocalDate): Boolean = !date.isBefore(issuedOn) && !date.isAfter(expiresOn)

    fun canLead(difficulty: Difficulty): Boolean = organizerLevel >= difficulty
}

/** Racine de l’agrégat Randonneur. */
class Hiker(
    val id: HikerId,
    val email: String,
    profile: HikerProfile,
    waiver: Waiver,
    membershipStatus: MembershipStatus = MembershipStatus.ACTIVE,
    certification: OrganizerCertification? = null,
) {
    var profile: HikerProfile = profile
        private set
    var waiver: Waiver = waiver
        private set
    var membershipStatus: MembershipStatus = membershipStatus
        private set
    var certification: OrganizerCertification? = certification
        private set

    val isOrganizer: Boolean get() = certification != null

    /** Adhésion active et difficulté au plus un niveau au-dessus de l’habileté. */
    fun canSignUpFor(difficulty: Difficulty): Boolean =
        membershipStatus == MembershipStatus.ACTIVE && difficulty <= profile.skillLevel.maxDifficulty()

    fun updateProfile(profile: HikerProfile, guardianWaiver: Waiver?, at: OffsetDateTime): HikerProfileUpdated = TODO()

    fun changeMembershipStatus(status: MembershipStatus, at: OffsetDateTime): MembershipStatusChanged = TODO()

    fun approveAsOrganizer(certification: OrganizerCertification, at: OffsetDateTime): OrganizerApproved = TODO()
}

/** Racine de l’agrégat Code d’invitation : un code ne sert qu’une fois. */
class InvitationCode(val code: String, usedBy: HikerId? = null) {
    var usedBy: HikerId? = usedBy
        private set

    val isUsed: Boolean get() = usedBy != null

    fun use(hikerId: HikerId, at: OffsetDateTime): InvitationCodeUsed = TODO()
}

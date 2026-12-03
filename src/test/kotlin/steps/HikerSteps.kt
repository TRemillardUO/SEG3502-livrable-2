package steps

import application.dtos.queries.ApproveOrganizerQuery
import application.dtos.queries.UpdateHikerProfileQuery
import application.dtos.queries.UpdateMembershipStatusQuery
import domain.hikers.EmergencyContact
import domain.hikers.Hiker
import domain.hikers.HikerProfile
import domain.hikers.HikerProfileUpdated
import domain.hikers.MembershipStatus
import domain.hikers.MembershipStatusChanged
import domain.hikers.OrganizerApproved
import domain.hikers.OrganizerCertification
import domain.hikers.SkillLevel
import domain.trails.Difficulty
import io.cucumber.java.fr.Alors
import io.cucumber.java.fr.Et
import io.cucumber.java.fr.Etantdonné
import io.cucumber.java.fr.Quand
import org.assertj.core.api.Assertions.assertThat
import application.dtos.queries.Difficulty as DifficultyDto
import application.dtos.queries.HikerProfile as HikerProfileDto
import application.dtos.queries.MembershipStatus as MembershipStatusDto
import application.dtos.queries.SkillLevel as SkillLevelDto

class ApproveOrganizerSteps {
    private val world get() = World.current
    private lateinit var query: ApproveOrganizerQuery

    @Quand("il fournit un numéro de certificat, des dates cohérentes et un niveau d’organisateur")
    fun providesCertification() {
        query = ApproveOrganizerQuery(
            world.targetHiker.id.value, "CERT-2027-042", world.today.minusDays(10), world.today.plusYears(2),
            DifficultyDto.DIFFICULT,
        )
        world.updateHiker.approveOrganizer(query)
    }

    @Alors("la certification et le niveau sont enregistrés")
    fun certificationRecorded() {
        val expected = OrganizerCertification("CERT-2027-042", query.issuedOn, query.expiresOn, Difficulty.DIFFICULT)
        assertThat(world.hiker(world.targetHiker.id).certification).isEqualTo(expected)
    }

    @Et("le randonneur est approuvé comme organisateur")
    fun hikerApproved() {
        assertThat(world.hiker(world.targetHiker.id).isOrganizer).isTrue()
        assertThat(world.events.ofType<OrganizerApproved>().map { it.hikerId }).containsExactly(world.targetHiker.id)
    }
}

class UpdateMembershipStatusSteps {
    private val world get() = World.current
    private val chosen = listOf(MembershipStatus.EXPIRED, MembershipStatus.SUSPENDED, MembershipStatus.ACTIVE)
    private val recorded = mutableListOf<MembershipStatus>()

    @Quand("l’administrateur choisit un statut actif, expiré ou suspendu")
    fun choosesEachStatus() {
        for (status in chosen) {
            val query = UpdateMembershipStatusQuery(world.targetHiker.id.value, MembershipStatusDto.valueOf(status.name))
            world.updateHiker.updateMembershipStatus(query)
            recorded += world.hiker(world.targetHiker.id).membershipStatus
        }
    }

    @Alors("le nouveau statut est enregistré pour le randonneur")
    fun statusRecorded() {
        assertThat(recorded).containsExactlyElementsOf(chosen)
        assertThat(world.events.ofType<MembershipStatusChanged>().map { it.status }).containsExactlyElementsOf(chosen)
    }
}

class UpdateHikerProfileSteps {
    private val world get() = World.current
    private lateinit var hiker: Hiker
    private lateinit var certification: OrganizerCertification

    @Etantdonné("un randonneur connecté")
    fun aSignedInHiker() {
        certification = world.aCertification()
        hiker = world.aHiker(certification = certification)
        world.signIn(hiker)
    }

    @Quand("il soumet des renseignements personnels valides")
    fun submitsProfile() {
        val profile = HikerProfileDto(
            "Camille Nouveau", "819-555-0199", "12 rue Laurier, Gatineau", hiker.profile.birthDate,
            "Sam Urgence", "819-555-0100", SkillLevelDto.ADVANCED,
        )
        world.updateHiker.updateHikerProfile(UpdateHikerProfileQuery(profile))
    }

    @Alors("son profil est mis à jour")
    fun profileUpdated() {
        val expected = HikerProfile(
            "Camille Nouveau", "819-555-0199", "12 rue Laurier, Gatineau", hiker.profile.birthDate,
            EmergencyContact("Sam Urgence", "819-555-0100"), SkillLevel.ADVANCED,
        )
        assertThat(world.hiker(hiker.id).profile).isEqualTo(expected)
        assertThat(world.events.ofType<HikerProfileUpdated>().map { it.hikerId }).containsExactly(hiker.id)
    }

    @Et("son statut d’adhésion et sa certification restent inchangés")
    fun membershipAndCertificationUnchanged() {
        val stored = world.hiker(hiker.id)
        assertThat(stored.membershipStatus).isEqualTo(MembershipStatus.ACTIVE)
        assertThat(stored.certification).isEqualTo(certification)
    }
}

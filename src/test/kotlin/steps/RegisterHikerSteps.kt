package steps

import application.dtos.queries.RegisterHikerQuery
import domain.hikers.HikerId
import domain.hikers.HikerRegistered
import domain.hikers.InvitationCode
import domain.hikers.InvitationCodeUsed
import domain.hikers.MembershipStatus
import domain.identity.AccountCreated
import io.cucumber.java.fr.Alors
import io.cucumber.java.fr.Et
import io.cucumber.java.fr.Etantdonné
import io.cucumber.java.fr.Quand
import org.assertj.core.api.Assertions.assertThat
import java.time.LocalDate
import java.util.UUID
import application.dtos.queries.HikerProfile as HikerProfileDto
import application.dtos.queries.SkillLevel as SkillLevelDto
import application.dtos.queries.Waiver as WaiverDto

class RegisterHikerSteps {
    private val world get() = World.current

    private lateinit var adultProfile: HikerProfileDto
    private lateinit var minorProfile: HikerProfileDto
    private lateinit var adult: RegisterHikerQuery
    private lateinit var minor: RegisterHikerQuery
    private val createdIds = mutableListOf<UUID>()

    private val invalidRequests = mutableListOf<RegisterHikerQuery>()
    private var accountsBefore = 0
    private var refusals = 0

    @Etantdonné("un code d’invitation valide et inutilisé")
    fun validUnusedCodes() {
        world.invitationCodeRepository.save(InvitationCode(ADULT_CODE))
        world.invitationCodeRepository.save(InvitationCode(MINOR_CODE))
    }

    @Et("un courriel unique et des renseignements personnels complets")
    fun uniqueEmailAndCompleteProfile() {
        adultProfile = profile("Alex Adulte", LocalDate.of(1988, 3, 2))
        minorProfile = profile("Mia Mineure", world.today.minusYears(15))
        assertThat(world.identity.isEmailInUse(ADULT_EMAIL)).isFalse()
        assertThat(world.identity.isEmailInUse(MINOR_EMAIL)).isFalse()
    }

    @Et("une décharge acceptée par le membre adulte ou par un tuteur nommé pour un mineur")
    fun acceptedWaivers() {
        adult = RegisterHikerQuery(ADULT_CODE, ADULT_EMAIL, "Sentier!2027", adultProfile, WaiverDto(accepted = true))
        minor = RegisterHikerQuery(
            MINOR_CODE, MINOR_EMAIL, "Montagne!2027", minorProfile,
            WaiverDto(accepted = false, guardianAccepted = true, guardianName = GUARDIAN),
        )
    }

    @Quand("le membre soumet son inscription")
    fun memberSubmits() {
        createdIds += world.registerHiker.registerHiker(adult)
        createdIds += world.registerHiker.registerHiker(minor)
    }

    @Alors("un compte avec une adhésion active est créé")
    fun accountsCreated() {
        listOf(adult, minor).zip(createdIds).forEach { (query, id) ->
            assertThat(world.hiker(HikerId(id)).membershipStatus).isEqualTo(MembershipStatus.ACTIVE)
            assertThat(world.accountRepository.findByEmail(query.email)?.hikerId).isEqualTo(HikerId(id))
        }
        assertThat(world.events.ofType<HikerRegistered>()).hasSize(2)
        assertThat(world.events.ofType<AccountCreated>()).hasSize(2)
    }

    @Et("le mot de passe est conservé sous forme hachée")
    fun passwordHashed() {
        listOf(adult, minor).forEach { query ->
            val account = world.accountRepository.findByEmail(query.email)!!
            assertThat(account.passwordHash).isEqualTo(world.passwordHasher.hash(query.password))
            assertThat(account.passwordHash.value).doesNotContain(query.password)
        }
    }

    @Et("la décharge est conservée et le code est utilisé")
    fun waiverKeptAndCodeUsed() {
        val (adultId, minorId) = createdIds.map(::HikerId)
        assertThat(world.hiker(adultId).waiver.memberAccepted).isTrue()
        assertThat(world.hiker(minorId).waiver.guardianAccepted).isTrue()
        assertThat(world.hiker(minorId).waiver.guardianName).isEqualTo(GUARDIAN)
        assertThat(world.invitationCodeRepository.findByCode(ADULT_CODE)?.usedBy).isEqualTo(adultId)
        assertThat(world.invitationCodeRepository.findByCode(MINOR_CODE)?.usedBy).isEqualTo(minorId)
        assertThat(world.events.ofType<InvitationCodeUsed>()).hasSize(2)
    }

    @Etantdonné("un code invalide, un courriel déjà utilisé ou une décharge non acceptée")
    fun invalidRequests() {
        world.invitationCodeRepository.save(InvitationCode(VALID_CODE))
        val existing = world.aHiker()
        world.accountOf(existing)
        val profile = profile("Robin Refus", LocalDate.of(1995, 7, 20))
        invalidRequests += RegisterHikerQuery("INV-INCONNU", "robin1@exemple.ca", "Refus!2027", profile, WaiverDto(true))
        invalidRequests += RegisterHikerQuery(VALID_CODE, existing.email, "Refus!2027", profile, WaiverDto(true))
        invalidRequests += RegisterHikerQuery(VALID_CODE, "robin2@exemple.ca", "Refus!2027", profile, WaiverDto(false))
    }

    @Quand("le visiteur soumet son inscription")
    fun visitorSubmits() {
        accountsBefore = world.accountRepository.findAll().size
        refusals = world.countRefusals(invalidRequests.map { query -> { world.registerHiker.registerHiker(query) } })
    }

    @Alors("aucun compte n’est créé et aucun code supplémentaire n’est consommé")
    fun nothingCreated() {
        assertThat(refusals).isEqualTo(invalidRequests.size)
        assertThat(world.accountRepository.findAll()).hasSize(accountsBefore)
        assertThat(world.invitationCodeRepository.findByCode(VALID_CODE)?.isUsed).isFalse()
        assertThat(world.events.ofType<HikerRegistered>()).isEmpty()
    }

    private fun profile(name: String, birthDate: LocalDate) = HikerProfileDto(
        name, "613-555-0142", "200 rue Rideau, Ottawa", birthDate, "Dominique Contact", "613-555-0143",
        SkillLevelDto.BEGINNER,
    )

    private companion object {
        const val ADULT_CODE = "INV-ADULTE"
        const val MINOR_CODE = "INV-MINEUR"
        const val VALID_CODE = "INV-VALIDE"
        const val ADULT_EMAIL = "alex@exemple.ca"
        const val MINOR_EMAIL = "mia@exemple.ca"
        const val GUARDIAN = "Jean Tuteur"
    }
}

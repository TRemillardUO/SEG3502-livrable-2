package steps

import application.services.CurrentUser
import application.usecases.BrowseHikes
import application.usecases.CancelHike
import application.usecases.CancelSignUp
import application.usecases.CloseHike
import application.usecases.CreateHike
import application.usecases.RegisterHiker
import application.usecases.SendHikeReminder
import application.usecases.SignUpForHike
import application.usecases.UpdateHiker
import application.usecases.implementation.BrowseHikesImpl
import application.usecases.implementation.CancelHikeImpl
import application.usecases.implementation.CancelSignUpImpl
import application.usecases.implementation.CloseHikeImpl
import application.usecases.implementation.CreateHikeImpl
import application.usecases.implementation.RegisterHikerImpl
import application.usecases.implementation.SendHikeReminderImpl
import application.usecases.implementation.SignUpForHikeImpl
import application.usecases.implementation.UpdateHikerImpl
import domain.hikers.EmergencyContact
import domain.hikers.Hiker
import domain.hikers.HikerId
import domain.hikers.HikerProfile
import domain.hikers.HikersFacade
import domain.hikers.MembershipStatus
import domain.hikers.OrganizerCertification
import domain.hikers.SkillLevel
import domain.hikers.Waiver
import domain.hiking.Hike
import domain.hiking.HikeDetails
import domain.hiking.HikeId
import domain.hiking.HikeStatus
import domain.hiking.HikingFacade
import domain.hiking.StatusChange
import domain.identity.Account
import domain.identity.AccountId
import domain.identity.IdentityFacade
import domain.identity.PasswordHash
import domain.identity.Role
import domain.registration.HikeRoster
import domain.registration.Registration
import domain.registration.RegistrationFacade
import domain.registration.RegistrationId
import domain.registration.RegistrationStatus
import domain.shared.Actor
import domain.shared.DomainException
import domain.trails.DeparturePoint
import domain.trails.Difficulty
import domain.trails.Season
import domain.trails.Trail
import domain.trails.TrailId
import domain.trails.TrailsFacade
import stubs.InMemoryAccountRepository
import stubs.InMemoryHikeRepository
import stubs.InMemoryHikeRosterRepository
import stubs.InMemoryHikerRepository
import stubs.InMemoryInvitationCodeRepository
import stubs.InMemoryTrailRepository
import stubs.RecordingEmailService
import stubs.RecordingEventEmitter
import stubs.StubAccountFactory
import stubs.StubHikeFactory
import stubs.StubHikeRosterFactory
import stubs.StubHikerFactory
import stubs.StubPasswordHasher
import stubs.StubSession
import stubs.StubWeatherService
import java.time.Clock
import java.time.Duration
import java.time.LocalDate
import java.time.OffsetDateTime
import java.util.UUID

/** Système sous test d’un scénario : vraies façades et réalisations, stubs pour le reste. */
class TestWorld {
    val now: OffsetDateTime = OffsetDateTime.parse("2027-06-01T10:00:00-04:00")
    val today: LocalDate = now.toLocalDate()
    private val clock: Clock = Clock.fixed(now.toInstant(), now.offset)

    val events = RecordingEventEmitter()
    val emails = RecordingEmailService()
    val weather = StubWeatherService()
    val passwordHasher = StubPasswordHasher()
    private val session = StubSession()

    val trailRepository = InMemoryTrailRepository()
    val hikerRepository = InMemoryHikerRepository()
    val invitationCodeRepository = InMemoryInvitationCodeRepository()
    val accountRepository = InMemoryAccountRepository()
    val hikeRepository = InMemoryHikeRepository()
    val rosterRepository = InMemoryHikeRosterRepository()

    private val trails = TrailsFacade(trailRepository)
    private val hikers = HikersFacade(hikerRepository, invitationCodeRepository, StubHikerFactory(), events, clock)
    private val accountFactory = StubAccountFactory()
    val identity = IdentityFacade(accountRepository, accountFactory, events, clock)
    private val hiking = HikingFacade(hikeRepository, StubHikeFactory(), events, clock)
    private val registration = RegistrationFacade(rosterRepository, StubHikeRosterFactory(), events, clock)

    val browseHikes: BrowseHikes = BrowseHikesImpl(session, hiking, trails, hikers, registration)
    val registerHiker: RegisterHiker = RegisterHikerImpl(hikers, identity, passwordHasher, clock)
    val signUpForHike: SignUpForHike = SignUpForHikeImpl(session, hikers, hiking, registration, emails)
    val cancelSignUp: CancelSignUp = CancelSignUpImpl(session, hiking, registration, hikers, emails)
    val updateHiker: UpdateHiker = UpdateHikerImpl(session, hikers, clock)
    val closeHike: CloseHike = CloseHikeImpl(hiking)
    val sendHikeReminder: SendHikeReminder = SendHikeReminderImpl(hiking, trails, registration, hikers, weather, emails)
    val createHike: CreateHike = CreateHikeImpl(session, hikers, trails, hiking, registration)
    val cancelHike: CancelHike = CancelHikeImpl(session, hiking, registration, hikers, emails)

    /** Randonneur visé par une étape partagée entre plusieurs contrats. */
    lateinit var targetHiker: Hiker

    private var sequence = 0

    fun aTrail(
        difficulty: Difficulty = Difficulty.MODERATE,
        season: Season = Season.SUMMER,
        hikingAllowed: Boolean = true,
        name: String? = null,
    ): Trail {
        val n = ++sequence
        val trail = Trail(
            TrailId("CCN-$n"), name ?: "Sentier $n", "Parc de la Gatineau", difficulty, season, hikingAllowed,
            DeparturePoint("Stationnement P$n", 45.5 + n / 100.0, -75.8),
        )
        trailRepository.save(trail)
        return trail
    }

    fun aHiker(
        skillLevel: SkillLevel = SkillLevel.INTERMEDIATE,
        membershipStatus: MembershipStatus = MembershipStatus.ACTIVE,
        certification: OrganizerCertification? = null,
    ): Hiker {
        val n = ++sequence
        val profile = HikerProfile(
            "Membre $n", "613-555-%04d".format(n), "$n rue Principale, Ottawa", LocalDate.of(1990, 4, 12),
            EmergencyContact("Contact $n", "613-555-9%03d".format(n)), skillLevel,
        )
        val hiker = Hiker(
            HikerId(UUID.randomUUID()), "membre$n@exemple.ca", profile,
            Waiver(today.minusYears(1), memberAccepted = true), membershipStatus, certification,
        )
        hikerRepository.save(hiker)
        return hiker
    }

    fun aCertification(level: Difficulty = Difficulty.DIFFICULT, expiresOn: LocalDate = today.plusYears(1)) =
        OrganizerCertification("CERT-${++sequence}", today.minusYears(1), expiresOn, level)

    fun anOrganizer(): Hiker = aHiker(certification = aCertification(Difficulty.VERY_DIFFICULT))

    fun accountOf(hiker: Hiker): AccountId =
        accountRepository.findByEmail(hiker.email)?.id
            ?: accountFactory.create(hiker.email, PasswordHash("hash"), hiker.id).also(accountRepository::save).id

    fun actorOf(hiker: Hiker): Actor = Actor.User(accountOf(hiker).value)

    fun signIn(hiker: Hiker) {
        session.user = CurrentUser(accountOf(hiker), hiker.id, setOf(Role.HIKER))
    }

    fun signInAsAdministrator() {
        val admin = Account(AccountId(UUID.randomUUID()), "admin@cairn.ca", PasswordHash("hash"), setOf(Role.ADMINISTRATOR), null)
        accountRepository.save(admin)
        session.user = CurrentUser(admin.id, null, admin.roles)
    }

    fun signOut() {
        session.user = null
    }

    fun aHike(
        trail: Trail,
        organizer: Hiker,
        capacity: Int = 10,
        startsAt: OffsetDateTime = now.plusDays(7),
        registrationDeadline: OffsetDateTime = startsAt.minusDays(2),
        status: HikeStatus = HikeStatus.OPEN,
    ): Hike {
        val history = listOfNotNull(
            StatusChange(HikeStatus.OPEN, actorOf(organizer), now.minusDays(3)),
            status.takeIf { it != HikeStatus.OPEN }?.let {
                StatusChange(it, if (it == HikeStatus.CLOSED) Actor.System else actorOf(organizer), now.minusDays(1))
            },
        )
        val details = HikeDetails(
            "Randonnée ${++sequence}", "Sortie du club sur ${trail.name}", startsAt, Duration.ofHours(3),
            registrationDeadline, capacity,
        )
        val hike = Hike(HikeId(UUID.randomUUID()), trail.id, organizer.id, details, trail.difficulty, trail.departurePoint, history)
        hikeRepository.save(hike)
        return hike
    }

    fun aRoster(hike: Hike, vararg registrations: Registration): HikeRoster {
        val roster = HikeRoster(hike.id, hike.details.capacity, registrations.toList())
        rosterRepository.save(roster)
        return roster
    }

    fun confirmed(hiker: Hiker, hoursAgo: Long = 48) = registrationOf(hiker, hoursAgo, RegistrationStatus.CONFIRMED)

    fun waitlisted(hiker: Hiker, hoursAgo: Long = 24) = registrationOf(hiker, hoursAgo, RegistrationStatus.WAITLISTED)

    private fun registrationOf(hiker: Hiker, hoursAgo: Long, status: RegistrationStatus) =
        Registration(RegistrationId(UUID.randomUUID()), hiker.id, now.minusHours(hoursAgo), status)

    fun hike(id: HikeId): Hike = hikeRepository.findById(id)!!

    fun roster(id: HikeId): HikeRoster = rosterRepository.findByHikeId(id)!!

    fun registration(id: RegistrationId): Registration = rosterRepository.findByRegistrationId(id)!!.registration(id)!!

    fun hiker(id: HikerId): Hiker = hikerRepository.findById(id)!!

    /** Nombre de commandes refusées par une règle du domaine; toute autre erreur fait échouer le scénario. */
    fun countRefusals(attempts: List<() -> Any?>): Int = attempts.count { attempt ->
        try {
            attempt()
            false
        } catch (refused: DomainException) {
            true
        }
    }
}

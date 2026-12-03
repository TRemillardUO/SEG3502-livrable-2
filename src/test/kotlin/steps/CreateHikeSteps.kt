package steps

import application.dtos.queries.CreateHikeQuery
import domain.hikers.Hiker
import domain.hiking.HikeCreated
import domain.hiking.HikeId
import domain.hiking.HikeStatus
import domain.trails.Difficulty
import domain.trails.Season
import domain.trails.Trail
import io.cucumber.java.fr.Alors
import io.cucumber.java.fr.Et
import io.cucumber.java.fr.Etantdonné
import io.cucumber.java.fr.Quand
import org.assertj.core.api.Assertions.assertThat
import java.time.OffsetDateTime
import java.util.UUID

class CreateHikeSteps {
    private val world get() = World.current
    private val startsAt: OffsetDateTime get() = world.now.plusDays(10).withHour(9)

    private lateinit var organizer: Hiker
    private lateinit var trail: Trail
    private lateinit var query: CreateHikeQuery
    private lateinit var createdId: UUID

    private val invalidRequests = mutableListOf<Pair<Hiker, CreateHikeQuery>>()
    private var refusals = 0

    @Etantdonné("un organisateur connecté et approuvé")
    fun anApprovedOrganizer() {
        organizer = world.aHiker(certification = world.aCertification(Difficulty.DIFFICULT))
        world.signIn(organizer)
    }

    @Et("sa certification est valide à la date de la randonnée")
    fun certificationValidOnHikeDate() {
        assertThat(organizer.certification!!.isValidOn(startsAt.toLocalDate())).isTrue()
    }

    @Et("son niveau permet de diriger la difficulté du sentier")
    fun levelAllowsTrailDifficulty() {
        trail = world.aTrail(Difficulty.MODERATE, Season.SUMMER)
        assertThat(organizer.certification!!.canLead(trail.difficulty)).isTrue()
    }

    @Et("un sentier CCN de la région autorise la randonnée et est ouvert à la date choisie")
    fun trailAllowsHikeOnDate() {
        assertThat(trail.allowsHikeOn(startsAt.toLocalDate())).isTrue()
    }

    @Et("le titre, la description, le début, la durée et la capacité sont valides")
    fun validDetails() {
        query = validQuery(trail)
    }

    @Et("la date limite est future, avant le début et au maximum deux semaines avant la randonnée")
    fun validDeadline() {
        query = query.copy(registrationDeadline = startsAt.minusDays(7))
        assertThat(query.registrationDeadline).isAfter(world.now).isBefore(startsAt)
    }

    @Quand("l’organisateur soumet la randonnée")
    fun organizerSubmits() {
        createdId = world.createHike.createHike(query)
    }

    @Alors("une randonnée ouverte est enregistrée avec un identifiant unique")
    fun openHikeRecorded() {
        val hike = world.hike(HikeId(createdId))
        assertThat(hike.status).isEqualTo(HikeStatus.OPEN)
        assertThat(hike.details.title).isEqualTo(query.title)
        assertThat(hike.details.capacity).isEqualTo(query.capacity)
        assertThat(world.hikeRepository.findAll()).hasSize(1)
        assertThat(world.events.ofType<HikeCreated>().map { it.hikeId }).containsExactly(hike.id)
    }

    @Et("sa difficulté correspond à celle du sentier CCN")
    fun difficultyFromTrail() {
        assertThat(world.hike(HikeId(createdId)).difficulty).isEqualTo(trail.difficulty)
    }

    @Et("son point de rassemblement est le départ du sentier")
    fun meetingPointIsTrailDeparture() {
        assertThat(world.hike(HikeId(createdId)).meetingPoint).isEqualTo(trail.departurePoint)
    }

    @Et("son créateur et la date de création sont enregistrés")
    fun creatorAndDateRecorded() {
        val hike = world.hike(HikeId(createdId))
        assertThat(hike.organizerId).isEqualTo(organizer.id)
        assertThat(hike.createdBy).isEqualTo(world.actorOf(organizer))
        assertThat(hike.createdAt).isEqualTo(world.now)
    }

    @Etantdonné(
        "une certification invalide, un niveau insuffisant, un sentier non autorisé, une date hors saison ou des détails invalides",
    )
    fun invalidRequests() {
        val qualified = world.anOrganizer()
        val expiring = world.aHiker(certification = world.aCertification(expiresOn = startsAt.toLocalDate().minusDays(1)))
        val lowLevel = world.aHiker(certification = world.aCertification(Difficulty.EASY))
        val notOrganizer = world.aHiker()
        val open = world.aTrail(Difficulty.MODERATE)

        invalidRequests += expiring to validQuery(open)
        invalidRequests += notOrganizer to validQuery(open)
        invalidRequests += lowLevel to validQuery(open)
        invalidRequests += qualified to validQuery(world.aTrail(hikingAllowed = false))
        invalidRequests += qualified to validQuery(world.aTrail(season = Season.WINTER))
        invalidRequests += qualified to validQuery(open).copy(title = " ")
        invalidRequests += qualified to validQuery(open).copy(capacity = 0)
        invalidRequests += qualified to validQuery(open).copy(registrationDeadline = startsAt.minusDays(15))
        invalidRequests += qualified to validQuery(open).copy(registrationDeadline = startsAt.plusHours(1))
    }

    @Quand("un organisateur demande la création")
    fun organizerRequestsCreation() {
        refusals = world.countRefusals(
            invalidRequests.map { (requester, request) ->
                {
                    world.signIn(requester)
                    world.createHike.createHike(request)
                }
            },
        )
    }

    @Alors("aucune randonnée n’est créée")
    fun noHikeCreated() {
        assertThat(refusals).isEqualTo(invalidRequests.size)
        assertThat(world.hikeRepository.findAll()).isEmpty()
        assertThat(world.events.ofType<HikeCreated>()).isEmpty()
    }

    private fun validQuery(trail: Trail) = CreateHikeQuery(
        title = "Tour du lac",
        description = "Boucle panoramique avec arrêt au belvédère",
        trailId = trail.id.value,
        startsAt = startsAt,
        durationMinutes = 180,
        registrationDeadline = startsAt.minusDays(7),
        capacity = 12,
    )
}

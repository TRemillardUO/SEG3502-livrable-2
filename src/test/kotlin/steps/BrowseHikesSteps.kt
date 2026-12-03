package steps

import application.dtos.queries.BrowseHikesQuery
import application.dtos.results.HikeSummary
import domain.hikers.Hiker
import domain.hikers.SkillLevel
import domain.hiking.Hike
import domain.hiking.HikeId
import domain.hiking.HikeStatus
import domain.trails.Difficulty
import domain.trails.Trail
import io.cucumber.java.fr.Alors
import io.cucumber.java.fr.Et
import io.cucumber.java.fr.Etantdonné
import io.cucumber.java.fr.Quand
import org.assertj.core.api.Assertions.assertThat
import application.dtos.queries.Difficulty as DifficultyDto

class BrowseHikesSteps {
    private val world get() = World.current

    private lateinit var organizer: Hiker
    private lateinit var easyTrail: Trail
    private lateinit var openHike: Hike
    private lateinit var fullHike: Hike

    private lateinit var memberResults: List<HikeSummary>
    private lateinit var filteredResults: List<HikeSummary>
    private lateinit var visitorResults: List<HikeSummary>
    private var eventsBefore = 0
    private lateinit var statusesBefore: Map<HikeId, HikeStatus>

    @Etantdonné("un visiteur ou un utilisateur connecté")
    fun aVisitorOrSignedInMember() {
        world.signIn(world.aHiker(skillLevel = SkillLevel.BEGINNER))
    }

    @Et("des randonnées ouvertes et complètes avant leur date limite")
    fun openAndFullHikes() {
        organizer = world.anOrganizer()
        easyTrail = world.aTrail(Difficulty.EASY, name = "Lac Pink")
        val difficultTrail = world.aTrail(Difficulty.DIFFICULT, name = "Sentier Wolf")

        openHike = world.aHike(easyTrail, organizer, capacity = 10, startsAt = world.now.plusDays(10))
        world.aRoster(openHike, world.confirmed(world.aHiker()), world.confirmed(world.aHiker()))

        fullHike = world.aHike(difficultTrail, organizer, capacity = 1, startsAt = world.now.plusDays(5), status = HikeStatus.FULL)
        world.aRoster(fullHike, world.confirmed(world.aHiker()))

        val closed = world.aHike(
            easyTrail, organizer, startsAt = world.now.plusDays(1), registrationDeadline = world.now.minusHours(1),
            status = HikeStatus.CLOSED,
        )
        world.aRoster(closed)
        world.aRoster(world.aHike(easyTrail, organizer, startsAt = world.now.plusDays(8), status = HikeStatus.CANCELLED))
    }

    @Quand("il consulte les randonnées avec des filtres facultatifs de sentier, date et difficulté")
    fun browsesWithOptionalFilters() {
        eventsBefore = world.events.events.size
        statusesBefore = world.hikeRepository.findAll().associate { it.id to it.status }

        memberResults = world.browseHikes.browseHikes(BrowseHikesQuery())
        filteredResults = world.browseHikes.browseHikes(
            BrowseHikesQuery("Lac Pink", openHike.details.startsAt.toLocalDate(), DifficultyDto.EASY),
        )
        world.signOut()
        visitorResults = world.browseHikes.browseHikes(BrowseHikesQuery())
    }

    @Alors("les résultats correspondants sont triés par date")
    fun resultsSortedByDate() {
        assertThat(memberResults.map { it.id }).containsExactly(fullHike.id.value, openHike.id.value)
        assertThat(filteredResults.map { it.id }).containsExactly(openHike.id.value)
    }

    @Et("les détails, l’organisateur et les places restantes sont affichés")
    fun detailsDisplayed() {
        val open = memberResults.single { it.id == openHike.id.value }
        assertThat(open.title).isEqualTo(openHike.details.title)
        assertThat(open.description).isEqualTo(openHike.details.description)
        assertThat(open.trailName).isEqualTo("Lac Pink")
        assertThat(open.departurePoint).isEqualTo(easyTrail.departurePoint.name)
        assertThat(open.startsAt).isEqualTo(openHike.details.startsAt)
        assertThat(open.durationMinutes).isEqualTo(openHike.details.duration.toMinutes().toInt())
        assertThat(open.registrationDeadline).isEqualTo(openHike.details.registrationDeadline)
        assertThat(open.difficulty).isEqualTo(DifficultyDto.EASY)
        assertThat(open.organizerName).isEqualTo(organizer.profile.name)
        assertThat(open.remainingPlaces).isEqualTo(8)
        assertThat(memberResults.single { it.id == fullHike.id.value }.remainingPlaces).isZero()
    }

    @Et("un membre connecté voit la compatibilité avec son niveau")
    fun memberSeesSkillMatch() {
        assertThat(memberResults.single { it.id == openHike.id.value }.matchesSkillLevel).isTrue()
        assertThat(memberResults.single { it.id == fullHike.id.value }.matchesSkillLevel).isFalse()
        assertThat(visitorResults.map { it.matchesSkillLevel }).containsOnlyNulls()
    }

    @Et("aucune donnée n’est modifiée")
    fun nothingModified() {
        assertThat(world.events.events).hasSize(eventsBefore)
        assertThat(world.hikeRepository.findAll().associate { it.id to it.status }).isEqualTo(statusesBefore)
        assertThat(world.emails.sent).isEmpty()
    }
}

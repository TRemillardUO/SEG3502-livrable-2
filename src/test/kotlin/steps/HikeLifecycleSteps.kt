package steps

import application.dtos.queries.CancelHikeQuery
import application.dtos.queries.CancelSignUpQuery
import application.dtos.queries.CloseHikeQuery
import application.dtos.queries.SignUpForHikeQuery
import domain.hikers.Hiker
import domain.hikers.SkillLevel
import domain.hiking.Cancellation
import domain.hiking.Hike
import domain.hiking.HikeCancelled
import domain.hiking.HikeClosed
import domain.hiking.HikeStatus
import domain.hiking.StatusChange
import domain.registration.Registration
import domain.registration.RegistrationStatus
import domain.registration.SignUpCancelled
import domain.shared.Actor
import domain.shared.DomainException
import io.cucumber.java.fr.Alors
import io.cucumber.java.fr.Et
import io.cucumber.java.fr.Etantdonné
import io.cucumber.java.fr.Quand
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy

class CloseHikeSteps {
    private val world get() = World.current

    private lateinit var openHike: Hike
    private lateinit var fullHike: Hike
    private lateinit var participant: Hiker
    private lateinit var participantRegistration: Registration

    @Etantdonné("une randonnée ouverte ou complète dont la date limite est atteinte")
    fun openAndFullHikesPastDeadline() {
        val organizer = world.anOrganizer()
        val trail = world.aTrail()
        openHike = world.aHike(trail, organizer, capacity = 5, startsAt = world.now.plusDays(1), registrationDeadline = world.now)
        world.aRoster(openHike, world.confirmed(world.aHiker()))

        participant = world.aHiker()
        participantRegistration = world.confirmed(participant)
        fullHike = world.aHike(
            trail, organizer, capacity = 1, startsAt = world.now.plusDays(1), registrationDeadline = world.now.minusHours(2),
            status = HikeStatus.FULL,
        )
        world.aRoster(fullHike, participantRegistration)
    }

    @Quand("le système déclenche la fermeture")
    fun systemCloses() {
        listOf(openHike, fullHike).forEach { world.closeHike.closeHike(CloseHikeQuery(it.id.value)) }
    }

    @Alors("la randonnée devient fermée")
    fun hikeClosed() {
        listOf(openHike, fullHike).forEach { assertThat(world.hike(it.id).status).isEqualTo(HikeStatus.CLOSED) }
        assertThat(world.events.ofType<HikeClosed>().map { it.hikeId }).containsExactly(openHike.id, fullHike.id)
    }

    @Et("aucune inscription ni annulation individuelle n’est acceptée")
    fun noSignUpOrCancellationAccepted() {
        world.signIn(world.aHiker(skillLevel = SkillLevel.EXPERT))
        assertThatThrownBy { world.signUpForHike.signUpForHike(SignUpForHikeQuery(openHike.id.value)) }
            .isInstanceOf(DomainException::class.java)
        world.signIn(participant)
        assertThatThrownBy { world.cancelSignUp.cancelSignUp(CancelSignUpQuery(participantRegistration.id.value)) }
            .isInstanceOf(DomainException::class.java)
    }

    @Et("les inscriptions existantes sont conservées")
    fun registrationsKept() {
        assertThat(world.roster(fullHike.id).confirmed().map { it.hikerId }).containsExactly(participant.id)
        assertThat(world.roster(openHike.id).confirmed()).hasSize(1)
    }

    @Et("la transition est attribuée au système")
    fun transitionBySystem() {
        listOf(openHike, fullHike).forEach {
            assertThat(world.hike(it.id).statusHistory.last()).isEqualTo(StatusChange(HikeStatus.CLOSED, Actor.System, world.now))
        }
    }
}

class CancelHikeSteps {
    private val world get() = World.current

    private lateinit var organizer: Hiker
    private lateinit var hike: Hike
    private lateinit var affectedMembers: List<Hiker>

    @Etantdonné("l’organisateur responsable ou un administrateur connecté")
    fun responsibleOrganizerSignedIn() {
        organizer = world.anOrganizer()
        world.signIn(organizer)
    }

    @Et("une randonnée non annulée qui n’a pas commencé")
    fun hikeNotStarted() {
        hike = world.aHike(world.aTrail(), organizer, capacity = 1, status = HikeStatus.FULL)
        val confirmedMember = world.aHiker()
        val waitingMember = world.aHiker()
        world.aRoster(hike, world.confirmed(confirmedMember), world.waitlisted(waitingMember))
        affectedMembers = listOf(confirmedMember, waitingMember)
        assertThat(hike.hasStarted(world.now)).isFalse()
    }

    @Quand("il confirme l’annulation avec un motif non vide")
    fun confirmsWithReason() {
        world.cancelHike.cancelHike(CancelHikeQuery(hike.id.value, REASON))
    }

    @Alors("la randonnée devient annulée")
    fun hikeCancelled() {
        assertThat(world.hike(hike.id).status).isEqualTo(HikeStatus.CANCELLED)
        assertThat(world.events.ofType<HikeCancelled>().map { it.hikeId }).containsExactly(hike.id)
    }

    @Et("les inscriptions confirmées et en attente deviennent annulées")
    fun registrationsCancelled() {
        assertThat(world.roster(hike.id).registrations.map { it.status }).containsOnly(RegistrationStatus.CANCELLED)
        assertThat(world.events.ofType<SignUpCancelled>()).hasSize(affectedMembers.size)
    }

    @Et("chaque membre concerné est avisé par courriel avec le motif")
    fun membersNotified() {
        affectedMembers.forEach { member ->
            assertThat(world.emails.sentTo(member.email)).singleElement().extracting { it.body }.asString().contains(REASON)
        }
    }

    @Et("le responsable et la date de l’annulation sont enregistrés")
    fun responsibleAndDateRecorded() {
        assertThat(world.hike(hike.id).cancellation).isEqualTo(Cancellation(REASON, world.actorOf(organizer), world.now))
    }

    private companion object {
        const val REASON = "Orages violents prévus sur le parcours"
    }
}

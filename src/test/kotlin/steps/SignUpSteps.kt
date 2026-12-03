package steps

import application.dtos.queries.CancelSignUpQuery
import application.dtos.queries.SignUpForHikeQuery
import domain.hikers.Hiker
import domain.hikers.MembershipStatus
import domain.hikers.SkillLevel
import domain.hiking.Hike
import domain.hiking.HikeBecameFull
import domain.hiking.HikeReopened
import domain.hiking.HikeStatus
import domain.hiking.StatusChange
import domain.registration.HikeRoster
import domain.registration.HikerSignedUp
import domain.registration.HikerWaitlisted
import domain.registration.Registration
import domain.registration.RegistrationId
import domain.registration.RegistrationStatus
import domain.registration.SignUpCancelled
import domain.registration.WaitlistedHikerPromoted
import domain.trails.Difficulty
import io.cucumber.java.fr.Alors
import io.cucumber.java.fr.Et
import io.cucumber.java.fr.Etantdonné
import io.cucumber.java.fr.Quand
import org.assertj.core.api.Assertions.assertThat
import java.time.OffsetDateTime
import java.util.UUID

class SignUpForHikeSteps {
    private val world get() = World.current

    private lateinit var member: Hiker
    private lateinit var difficulty: Difficulty
    private val deadline: OffsetDateTime get() = world.now.plusDays(2)
    private lateinit var hike: Hike
    private lateinit var registrationId: UUID

    private val registration: Registration get() = world.registration(RegistrationId(registrationId))

    @Etantdonné("un membre connecté avec une adhésion active")
    fun activeMemberSignedIn() {
        member = world.aHiker(SkillLevel.INTERMEDIATE, MembershipStatus.ACTIVE)
        world.signIn(member)
    }

    @Et("une difficulté au plus un niveau au-dessus de son habileté")
    fun difficultyWithinReach() {
        difficulty = Difficulty.DIFFICULT
        assertThat(member.canSignUpFor(difficulty)).isTrue()
    }

    @Et("aucune inscription confirmée ou en attente pour ce membre à cette randonnée")
    fun noActiveRegistration() {
        assertThat(world.rosterRepository.findAll().mapNotNull { it.activeRegistrationOf(member.id) }).isEmpty()
    }

    @Et("la date limite n’est pas atteinte")
    fun deadlineNotReached() {
        assertThat(deadline).isAfter(world.now)
    }

    @Etantdonné("une randonnée ouverte avec une place restante")
    fun openHikeWithOnePlace() {
        hike = aHikeAtReach(capacity = 2, status = HikeStatus.OPEN)
        assertNoRegistrationOfMember(world.aRoster(hike, world.confirmed(world.aHiker())))
    }

    @Etantdonné("une randonnée complète")
    fun fullHike() {
        hike = aHikeAtReach(capacity = 1, status = HikeStatus.FULL)
        assertNoRegistrationOfMember(world.aRoster(hike, world.confirmed(world.aHiker()), world.waitlisted(world.aHiker())))
    }

    private fun assertNoRegistrationOfMember(roster: HikeRoster) {
        assertThat(roster.activeRegistrationOf(member.id)).isNull()
    }

    @Quand("le membre confirme son inscription")
    fun memberConfirms() {
        registrationId = world.signUpForHike.signUpForHike(SignUpForHikeQuery(hike.id.value))
    }

    @Alors("une inscription confirmée et horodatée est enregistrée")
    fun confirmedRegistrationRecorded() {
        assertThat(registration.status).isEqualTo(RegistrationStatus.CONFIRMED)
        assertThat(registration.hikerId).isEqualTo(member.id)
        assertThat(registration.registeredAt).isEqualTo(world.now)
        assertThat(world.events.ofType<HikerSignedUp>().map { it.registrationId }).containsExactly(registration.id)
    }

    @Et("la randonnée devient complète sans dépasser sa capacité")
    fun hikeBecomesFull() {
        assertThat(world.hike(hike.id).status).isEqualTo(HikeStatus.FULL)
        assertThat(world.roster(hike.id).confirmed()).hasSize(hike.details.capacity)
    }

    @Et("la transition est attribuée au membre")
    fun transitionByMember() {
        val actor = world.actorOf(member)
        assertThat(world.hike(hike.id).statusHistory.last()).isEqualTo(StatusChange(HikeStatus.FULL, actor, world.now))
        assertThat(world.events.ofType<HikeBecameFull>().map { it.by }).containsExactly(actor)
    }

    @Et("un courriel de confirmation est prévu")
    fun confirmationEmail() {
        assertThat(world.emails.sentTo(member.email)).hasSize(1)
    }

    @Alors("une inscription en attente et horodatée est ajoutée à la fin de la liste")
    fun waitlistedAtTheEnd() {
        assertThat(registration.status).isEqualTo(RegistrationStatus.WAITLISTED)
        assertThat(registration.registeredAt).isEqualTo(world.now)
        assertThat(world.roster(hike.id).waitlist().map { it.id }).hasSize(2).endsWith(registration.id)
        assertThat(world.events.ofType<HikerWaitlisted>().map { it.position }).containsExactly(2)
    }

    @Et("un courriel indique sa position")
    fun emailWithPosition() {
        assertThat(world.emails.sentTo(member.email)).singleElement().extracting { it.body }.asString()
            .containsIgnoringCase("attente").contains("2")
    }

    private fun aHikeAtReach(capacity: Int, status: HikeStatus) = world.aHike(
        world.aTrail(difficulty), world.anOrganizer(), capacity, startsAt = deadline.plusDays(2),
        registrationDeadline = deadline, status = status,
    )
}

class CancelSignUpSteps {
    private val world get() = World.current

    private lateinit var member: Hiker
    private val ownRegistrations = mutableListOf<Registration>()

    private lateinit var hikeWithWaitlist: Hike
    private lateinit var hikeWithoutWaitlist: Hike
    private lateinit var firstWaiting: Hiker
    private lateinit var secondWaiting: Hiker

    private lateinit var waitlistedHike: Hike
    private lateinit var confirmedOther: Hiker

    @Etantdonné("un membre connecté propriétaire d’une inscription confirmée")
    fun ownsConfirmedRegistrations() {
        signInMember()
        val organizer = world.anOrganizer()
        firstWaiting = world.aHiker()
        secondWaiting = world.aHiker()

        hikeWithWaitlist = world.aHike(world.aTrail(), organizer, capacity = 2, status = HikeStatus.FULL)
        val own = world.confirmed(member, hoursAgo = 72)
        world.aRoster(
            hikeWithWaitlist, own, world.confirmed(world.aHiker(), hoursAgo = 70),
            world.waitlisted(firstWaiting, hoursAgo = 30), world.waitlisted(secondWaiting, hoursAgo = 20),
        )

        hikeWithoutWaitlist = world.aHike(world.aTrail(), organizer, capacity = 1, status = HikeStatus.FULL)
        val ownWithoutWaitlist = world.confirmed(member, hoursAgo = 50)
        world.aRoster(hikeWithoutWaitlist, ownWithoutWaitlist)

        ownRegistrations += listOf(own, ownWithoutWaitlist)
    }

    @Et("la date limite d’inscription n’est pas atteinte")
    fun deadlineNotReached() {
        world.hikeRepository.findAll().forEach { assertThat(it.isRegistrationOpen(world.now)).isTrue() }
    }

    @Etantdonné("un membre connecté propriétaire d’une inscription en attente avant la date limite")
    fun ownsWaitlistedRegistration() {
        signInMember()
        confirmedOther = world.aHiker()
        waitlistedHike = world.aHike(world.aTrail(), world.anOrganizer(), capacity = 1, status = HikeStatus.FULL)
        val own = world.waitlisted(member)
        world.aRoster(waitlistedHike, world.confirmed(confirmedOther), own)
        ownRegistrations += own
        assertThat(waitlistedHike.isRegistrationOpen(world.now)).isTrue()
    }

    @Quand("il confirme l’annulation")
    fun confirmsCancellation() {
        ownRegistrations.forEach { world.cancelSignUp.cancelSignUp(CancelSignUpQuery(it.id.value)) }
    }

    @Alors("son inscription devient annulée")
    fun registrationsCancelled() {
        ownRegistrations.forEach { assertThat(world.registration(it.id).status).isEqualTo(RegistrationStatus.CANCELLED) }
        assertThat(world.events.ofType<SignUpCancelled>().map { it.registrationId })
            .containsExactlyInAnyOrderElementsOf(ownRegistrations.map { it.id })
    }

    @Et("le premier membre en attente prend la place et reçoit un courriel si la liste n’est pas vide")
    fun firstWaitingTakesThePlace() {
        val roster = world.roster(hikeWithWaitlist.id)
        assertThat(roster.activeRegistrationOf(firstWaiting.id)?.status).isEqualTo(RegistrationStatus.CONFIRMED)
        assertThat(roster.activeRegistrationOf(secondWaiting.id)?.status).isEqualTo(RegistrationStatus.WAITLISTED)
        assertThat(world.emails.sentTo(firstWaiting.email)).hasSize(1)
        assertThat(world.events.ofType<WaitlistedHikerPromoted>().map { it.hikerId }).containsExactly(firstWaiting.id)
    }

    @Et("la randonnée redevient ouverte si une place reste disponible")
    fun hikeReopensWhenAPlaceRemains() {
        assertThat(world.hike(hikeWithWaitlist.id).status).isEqualTo(HikeStatus.FULL)
        assertThat(world.hike(hikeWithoutWaitlist.id).status).isEqualTo(HikeStatus.OPEN)
        assertThat(world.events.ofType<HikeReopened>().map { it.hikeId }).containsExactly(hikeWithoutWaitlist.id)
    }

    @Et("tout changement d’état de la randonnée est attribué au membre")
    fun changesAttributedToMember() {
        val expected = StatusChange(HikeStatus.OPEN, world.actorOf(member), world.now)
        assertThat(world.hike(hikeWithoutWaitlist.id).statusHistory.last()).isEqualTo(expected)
    }

    @Alors("son inscription devient annulée sans attribuer de place confirmée")
    fun cancelledWithoutPromotion() {
        assertThat(world.registration(ownRegistrations.single().id).status).isEqualTo(RegistrationStatus.CANCELLED)
        assertThat(world.roster(waitlistedHike.id).confirmed().map { it.hikerId }).containsExactly(confirmedOther.id)
        assertThat(world.events.ofType<WaitlistedHikerPromoted>()).isEmpty()
        assertThat(world.hike(waitlistedHike.id).status).isEqualTo(HikeStatus.FULL)
    }

    private fun signInMember() {
        member = world.aHiker()
        world.signIn(member)
    }
}

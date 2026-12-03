package stubs

import domain.hikers.Hiker
import domain.hikers.HikerFactory
import domain.hikers.HikerId
import domain.hikers.HikerProfile
import domain.hikers.Waiver
import domain.hiking.Hike
import domain.hiking.HikeDetails
import domain.hiking.HikeFactory
import domain.hiking.HikeId
import domain.hiking.HikeStatus
import domain.hiking.StatusChange
import domain.identity.Account
import domain.identity.AccountFactory
import domain.identity.AccountId
import domain.identity.PasswordHash
import domain.identity.Role
import domain.registration.HikeRoster
import domain.registration.HikeRosterFactory
import domain.shared.Actor
import domain.trails.Trail
import java.time.OffsetDateTime
import java.util.UUID

class StubHikerFactory : HikerFactory {
    override fun create(email: String, profile: HikerProfile, waiver: Waiver) =
        Hiker(HikerId(UUID.randomUUID()), email, profile, waiver)
}

class StubAccountFactory : AccountFactory {
    override fun create(email: String, passwordHash: PasswordHash, hikerId: HikerId) =
        Account(AccountId(UUID.randomUUID()), email, passwordHash, setOf(Role.HIKER), hikerId)
}

class StubHikeFactory : HikeFactory {
    override fun create(details: HikeDetails, trail: Trail, organizerId: HikerId, createdBy: Actor, createdAt: OffsetDateTime) =
        Hike(
            id = HikeId(UUID.randomUUID()),
            trailId = trail.id,
            organizerId = organizerId,
            details = details,
            difficulty = trail.difficulty,
            meetingPoint = trail.departurePoint,
            statusHistory = listOf(StatusChange(HikeStatus.OPEN, createdBy, createdAt)),
        )
}

class StubHikeRosterFactory : HikeRosterFactory {
    override fun create(hikeId: HikeId, capacity: Int) = HikeRoster(hikeId, capacity)
}

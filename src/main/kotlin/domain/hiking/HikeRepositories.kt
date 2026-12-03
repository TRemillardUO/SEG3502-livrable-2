package domain.hiking

import domain.hikers.HikerId
import domain.shared.Actor
import domain.trails.Trail
import java.time.OffsetDateTime

/** Crée une randonnée ouverte; difficulté et point de rassemblement viennent du sentier. */
interface HikeFactory {
    fun create(details: HikeDetails, trail: Trail, organizerId: HikerId, createdBy: Actor, createdAt: OffsetDateTime): Hike
}

interface HikeRepository {
    fun save(hike: Hike)
    fun findById(id: HikeId): Hike?
    fun findAll(): List<Hike>
}

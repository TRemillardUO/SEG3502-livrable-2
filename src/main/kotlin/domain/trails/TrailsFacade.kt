package domain.trails

import domain.shared.DomainException

/** Opérations du référentiel des sentiers offertes à la couche application. */
class TrailsFacade(private val trails: TrailRepository) {

    fun trail(id: TrailId): Trail =
        trails.findById(id) ?: throw DomainException("Sentier CCN inconnu : ${id.value}")
}

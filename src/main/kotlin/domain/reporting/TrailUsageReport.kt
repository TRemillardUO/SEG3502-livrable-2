package domain.reporting

import domain.hiking.HikeRepository
import domain.registration.HikeRosterRepository
import domain.trails.TrailId
import java.time.LocalDate

data class ReportPeriod(val from: LocalDate, val to: LocalDate)

/** Statistiques d’un sentier pour une période; calculées à la demande, jamais modifiées. */
data class TrailUsageReport(
    val trailId: TrailId,
    val period: ReportPeriod,
    val hikeCount: Int,
    val participantCount: Int,
    val cancelledHikeCount: Int,
)

/** Le cas d’utilisation Générer un rapport est hors de la portée de ce livrable. */
class ReportingFacade(
    private val hikes: HikeRepository,
    private val rosters: HikeRosterRepository,
) {
    fun trailUsage(trailId: TrailId, period: ReportPeriod): TrailUsageReport = TODO()
}

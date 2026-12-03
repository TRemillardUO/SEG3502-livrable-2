package domain.trails

import java.time.LocalDate
import java.time.Month

@JvmInline
value class TrailId(val value: String)

enum class Difficulty { EASY, MODERATE, DIFFICULT, VERY_DIFFICULT }

/** Saison d’ouverture publiée par la CCN. Hypothèse : l’été va de mai à octobre, l’hiver de novembre à avril. */
enum class Season {
    ALL_YEAR, SUMMER, WINTER;

    fun includes(date: LocalDate): Boolean {
        val summer = date.month in Month.MAY..Month.OCTOBER
        return when (this) {
            ALL_YEAR -> true
            SUMMER -> summer
            WINTER -> !summer
        }
    }
}

/** Point de départ du sentier, utilisé comme point de rassemblement. */
data class DeparturePoint(val name: String, val latitude: Double, val longitude: Double)

/** Sentier publié par la CCN; le club ne modifie pas ce catalogue. */
class Trail(
    val id: TrailId,
    val name: String,
    val sector: String,
    val difficulty: Difficulty,
    val season: Season,
    val hikingAllowed: Boolean,
    val departurePoint: DeparturePoint,
) {
    fun allowsHikeOn(date: LocalDate): Boolean = hikingAllowed && season.includes(date)
}

/** Données CCN; l’implémentation lit la copie locale du catalogue (livrable 3). */
interface TrailRepository {
    fun findById(id: TrailId): Trail?
    fun findAll(): List<Trail>
}

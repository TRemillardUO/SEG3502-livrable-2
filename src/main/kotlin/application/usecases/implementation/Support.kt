package application.usecases.implementation

import application.services.CurrentUser
import application.services.Session
import domain.hikers.EmergencyContact
import domain.hikers.HikerId
import domain.hikers.HikerProfile
import domain.hikers.SkillLevel
import domain.hikers.Waiver
import domain.shared.Actor
import domain.shared.DomainException
import domain.trails.Difficulty
import java.time.LocalDate
import application.dtos.queries.Difficulty as DifficultyDto
import application.dtos.queries.HikerProfile as HikerProfileDto
import application.dtos.queries.Waiver as WaiverDto

internal fun Session.requireUser(): CurrentUser = currentUser() ?: throw DomainException("Connexion requise")

internal fun CurrentUser.requireHiker(): HikerId = hikerId ?: throw DomainException("Réservé aux randonneurs")

internal fun Session.requireAdministrator() {
    if (!requireUser().isAdministrator) throw DomainException("Réservé aux administrateurs")
}

internal val CurrentUser.actor: Actor get() = Actor.User(accountId.value)

internal fun HikerProfileDto.toDomain() = HikerProfile(
    name, phone, address, birthDate, EmergencyContact(emergencyContactName, emergencyContactPhone),
    SkillLevel.valueOf(skillLevel.name),
)

internal fun WaiverDto.toDomain(signedOn: LocalDate) = Waiver(signedOn, accepted, guardianAccepted, guardianName)

internal fun DifficultyDto.toDomain() = Difficulty.valueOf(name)

internal fun Difficulty.toDto() = DifficultyDto.valueOf(name)

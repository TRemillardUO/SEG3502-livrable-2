# Livrable 2 : Domaine

Produit : CAR-HMS, Système de gestion des événements de randonnée du Cairn

Cours : SEG 3502, automne 2026

Professeur : Kalonji Kalala

Date : 4 décembre 2026

Dépôt : <https://github.com/TRemillardUO/SEG3502-livrable-2>

| Membre | Utilisateur GitHub | Numéro d'étudiant |
|---|---|---|
| Tristan Rémillard | TRemillardUO | 300438053 |
| Jorge Guetchom | Zorze23 | 300354044 |

## Table des matières

2. [Sommaire exécutif](#2-sommaire-exécutif)
3. [Description de l'équipe et des rôles](#3-description-de-léquipe-et-des-rôles)
4. [Hypothèses et décisions de conception](#4-hypothèses-et-décisions-de-conception)
5. [Modèle du domaine](#5-modèle-du-domaine)
6. [Réalisations des cas d'utilisation](#6-réalisations-des-cas-dutilisation)
7. [Références](#7-références)
8. [Intégration continue (bonus)](#8-intégration-continue-bonus)

## 2. Sommaire exécutif

Ce document décrit le domaine de CAR-HMS tel qu'il est implémenté dans notre dépôt : un diagramme de classes par sous-domaine et les diagrammes de séquence de chaque cas d'utilisation. Il est écrit pour le professeur et les correcteurs de SEG 3502, et pour l'équipe de Rio Valden qui va maintenir le système après la première version.

## 3. Description de l'équipe et des rôles

| Membre | Tâches |
|---|---|
| Tristan Rémillard | Mise en place du projet Gradle, Spring Boot et Cucumber, et du workflow GitHub Actions (section 8).<br>Modèle et code des sous-domaines `hiking`, `trails` et `reporting`, et des éléments partagés `domain.shared` (sections 5.1, 5.5, 5.6 et 5.7).<br>Décisions sur les agrégats et le cycle de vie (sections 4.2 et 4.3).<br>Diagrammes de séquence des cas Parcourir, Fermer, Rappel, Créer et Annuler une randonnée (sections 6.1, 6.8 à 6.11).<br>Page titre et mise en forme du rapport. |
| Jorge Guetchom | Modèle et code des sous-domaines `registration`, `hikers` et `identity` (sections 5.2, 5.3 et 5.4).<br>Corrections du livrable 1, règles métier, événements et services externes (sections 4.1, 4.4 et 4.5).<br>Diagrammes de séquence des cas Enregistrer, S'inscrire, Annuler une inscription et des trois mises à jour d'un randonneur (sections 6.2 à 6.7).<br>Sommaire exécutif et références (sections 2 et 7). |

## 4. Hypothèses et décisions de conception

### 4.1 Corrections du livrable 1

1. Le rapport du livrable 1 donnait cinq sous-domaines, mais le code en avait six. On garde les six paquetages du code :
   - `hiking`, gestion des randonnées (cœur) ;
   - `registration`, participation aux randonnées (cœur) ;
   - `hikers`, profils et qualifications (support) ;
   - `identity`, identité et accès (générique) ;
   - `trails`, référentiel des sentiers (support) ;
   - `reporting`, rapports d'utilisation (support).
2. Le rapport mettait les certifications dans « Authentification ». Elles sont maintenant dans `hikers` : la certification de chef de randonnée est un objet-valeur de `Hiker`. Le sous-domaine `identity` ne s'occupe que des comptes, c'est-à-dire du courriel, du mot de passe haché et des rôles.
3. Notre hypothèse 3 du livrable 1 permettait de s'inscrire à des niveaux supérieurs. C'était une erreur. Les exigences et `signUpForHike.feature` limitent l'inscription à la difficulté de l'habileté ou à un niveau au-dessus. La règle est dans `SkillLevel.maxDifficulty()`.
4. On n'a pas modifié les fichiers `.feature`, les DTO de requête ni les interfaces de `application.usecases` du livrable 1.

### 4.2 Agrégats

5. La randonnée et sa liste de participants sont deux agrégats séparés, reliés par `HikeId`.
   - `Hike` (dans `hiking`) a le cycle de vie, c'est-à-dire les statuts, les auteurs des transitions et l'annulation.
   - `HikeRoster` (dans `registration`) a la capacité, les inscriptions et la liste d'attente.

   Avec ce découpage, une inscription ne verrouille pas toute la randonnée.
6. La capacité est contrôlée par `HikeRoster`. C'est le seul agrégat qui crée, confirme ou annule une `Registration`. Une place est confirmée seulement si `remainingPlaces()` est plus grand que zéro. Sinon, l'inscription va dans la liste d'attente.
7. C'est la couche application qui coordonne les deux agrégats.
   - `SignUpForHikeImpl` appelle `HikingFacade.markFull` quand la dernière place est prise.
   - `CancelSignUpImpl` appelle `HikingFacade.reopen` quand une place se libère et que personne ne la reprend.

   Chaque agrégat vérifie seulement ses propres règles.
8. `Registration` est une entité à l'intérieur de `HikeRoster`. Ses méthodes `confirm`, `cancel` et `markReminderSent` sont `internal`, donc seule la liste de participants peut changer une inscription.
9. `InvitationCode` est un agrégat à part. Un code sert une seule fois et on veut le consommer sans dépendre du randonneur qui est créé.
10. `Account` est séparé de `Hiker`, parce que la connexion est un sous-domaine générique. Le compte garde le `hikerId` de son randonneur.
11. On ne modifie jamais `Trail`, puisque le club ne change pas le catalogue de la CCN. `TrailRepository` a seulement des lectures. Au livrable 3, il lira une copie locale du catalogue, ce qui permet au système de marcher si le service de la CCN tombe.
12. `reporting` n'a pas d'agrégat. `TrailUsageReport` est un objet-valeur calculé quand on le demande, à partir des dépôts de `hiking` et `registration`. Le cas Générer un rapport ne fait pas partie de ce livrable. La façade `ReportingFacade.trailUsage` existe quand même.

### 4.3 Cycle de vie et traçabilité

13. Une randonnée a quatre statuts : `OPEN`, `FULL`, `CLOSED` et `CANCELLED`. On ne stocke pas « terminée ». On le calcule avec la date (`hasStarted`), puisque le système ne suit pas le jour de la randonnée.
14. Chaque transition ajoute un `StatusChange(status, by, at)` dans l'historique de `Hike`. Le premier élément est la création, ce qui donne `createdBy` et `createdAt`. On sait donc qui a fait chaque étape et à quel moment.
15. L'auteur d'une transition est un `Actor`. C'est `Actor.User(accountId)` pour un membre, un organisateur ou un administrateur connecté, et `Actor.System` pour la fermeture automatique.
16. Fermer une randonnée et Envoyer un rappel sont lancés par un planificateur, à la date limite et la veille de la randonnée. L'acteur est le système et ces deux cas ne demandent pas de session.
17. Les transitions permises sont :
    - `OPEN` vers `FULL` (`markFull`), et `FULL` vers `OPEN` (`reopen`) ;
    - `OPEN` ou `FULL` vers `CLOSED` (`close`), une fois la date limite passée ;
    - `OPEN`, `FULL` ou `CLOSED` vers `CANCELLED` (`cancel`), avant le début et avec un motif.

    Les autres transitions lèvent une `DomainException`.
18. On accepte une inscription ou une annulation individuelle seulement si `Hike.isRegistrationOpen(now)` est vrai : le statut est `OPEN` ou `FULL` et la date limite n'est pas atteinte. Une randonnée fermée ou annulée refuse les deux.

### 4.4 Règles métier

19. Quand une règle n'est pas respectée, le domaine lève une `DomainException` avec un message en français, avant tout changement d'état.
20. `HikingFacade.createHike` vérifie les conditions suivantes :
    - le créateur a une certification, valide à la date de la randonnée ;
    - son niveau d'organisateur est au moins égal à la difficulté du sentier (`canLead`) ;
    - la randonnée est permise sur le sentier et la date tombe dans sa saison (`allowsHikeOn`) ;
    - le titre et la description ne sont pas vides, et la durée et la capacité sont positives ;
    - la date limite est dans le futur, avant le début, et au plus 14 jours avant (`MAX_DEADLINE_LEAD`).
21. `HikeFactory` copie la difficulté et le point de départ du sentier dans la randonnée au moment de la créer. Le point de départ devient le point de rassemblement (`meetingPoint`).
22. La CCN publie trois saisons : toute l'année, été ou hiver. On a supposé que l'été va de mai à octobre et l'hiver de novembre à avril (`Season.includes`).
23. Pour s'inscrire à une randonnée :
    - il faut une adhésion `ACTIVE` et une difficulté au plus un niveau au-dessus de son habileté (`Hiker.canSignUpFor`) ;
    - un membre a au plus une inscription active par randonnée ;
    - la liste d'attente suit l'ordre d'inscription (`registeredAt`) ;
    - la position envoyée par courriel est la taille de la liste plus un.
24. Seul le propriétaire peut annuler son inscription. Si c'était une place confirmée, le premier en attente prend la place (`WaitlistedHikerPromoted`) et reçoit un courriel. S'il reste une place, la randonnée repasse à `OPEN`.
25. Une randonnée peut être annulée par son organisateur ou par un administrateur. Toutes les inscriptions actives, confirmées ou en attente, sont annulées et chaque membre reçoit le motif par courriel.
26. Pour enregistrer un randonneur :
    - on vérifie le courriel avant d'utiliser le code d'invitation, pour qu'un refus ne gaspille pas de code ;
    - le code doit exister et ne pas avoir servi, et le profil doit être complet ;
    - si le randonneur a moins de 18 ans le jour de la signature, un tuteur nommé doit accepter la décharge ;
    - le nouveau randonneur a une adhésion `ACTIVE`.
27. Le mot de passe en clair n'entre pas dans le domaine. La couche application le hache avec `PasswordHasher` et `Account` garde seulement un `PasswordHash`.
28. Seul un administrateur change le statut d'adhésion ou approuve un organisateur. La certification doit avoir un numéro, et la date de délivrance doit être avant la date d'expiration. Quand un randonneur modifie son profil, son adhésion et sa certification ne changent pas.
29. Le rappel :
    - part seulement vers les inscriptions confirmées qui n'ont pas encore reçu de rappel ;
    - donne la date, l'heure, le sentier et le point de départ ;
    - ajoute un avertissement si de la pluie ou de la neige est prévue ;
    - n'est jamais envoyé pour une randonnée annulée.

### 4.5 Événements, façades et services externes

30. Chaque méthode d'agrégat qui change un état retourne son événement de domaine. La façade sauvegarde l'agrégat dans le dépôt, puis émet l'événement avec `DomainEventEmitter`. L'heure vient d'une `Clock` injectée, ce qui rend les contrats reproductibles.
31. Ouvrir la liste de participants (`RegistrationFacade.openRoster`) fait partie de la création de la randonnée. L'événement `HikeCreated` couvre cette étape, alors on n'émet pas d'événement de plus.
32. Chaque sous-domaine a une façade pour la couche application : `HikingFacade`, `RegistrationFacade`, `HikersFacade`, `IdentityFacade`, `TrailsFacade` et `ReportingFacade`. Les fabriques et les dépôts sont des interfaces du domaine. Pour ce livrable, leurs implémentations sont des stubs dans les sources de test.
33. `EmailService`, `WeatherService`, `PasswordHasher` et `Session` sont des interfaces du paquetage `application.services`, en dehors du domaine.
34. Si le service météo lève une exception, le rappel part quand même, sans avertissement. Une panne de la météo ne bloque pas le cas d'utilisation.
35. Les droits sont vérifiés dans la couche application avec `Session.currentUser()` : connexion requise, rôle `ADMINISTRATOR`, propriétaire de l'inscription ou organisateur de la randonnée selon le cas. Le domaine ne connaît pas la session.

## 5. Modèle du domaine

Dans les diagrammes :
- `<<aggregate root>>` marque la racine d'un agrégat, `<<entity>>` une entité et `<<value object>>` un objet-valeur ;
- le losange vide (`o--`) est une agrégation UML à l'intérieur d'un agrégat ;
- une flèche pointillée (`..>`) vers un identifiant est une référence par id vers un autre agrégat ;
- les identifiants comme `HikeId` ou `HikerId` sont des objets-valeurs.

`Difficulty` et `DeparturePoint` viennent de `trails` et sont réutilisés ailleurs comme objets-valeurs. `Actor` est dans `domain.shared`.

### 5.1 Gestion des randonnées (`domain.hiking`, cœur)

```mermaid
classDiagram
    direction LR
    class Hike {
        <<aggregate root>>
        +id: HikeId
        +trailId: TrailId
        +organizerId: HikerId
        +details: HikeDetails
        +difficulty: Difficulty
        +meetingPoint: DeparturePoint
        +statusHistory: List~StatusChange~
        +cancellation: Cancellation
        +status: HikeStatus
        +hasStarted(now) Boolean
        +isRegistrationOpen(now) Boolean
        +markFull(by, at) HikeBecameFull
        +reopen(by, at) HikeReopened
        +close(at) HikeClosed
        +cancel(reason, by, at) HikeCancelled
    }
    class HikeId {
        <<value object>>
        +value: UUID
    }
    class HikeDetails {
        <<value object>>
        +title: String
        +description: String
        +startsAt: OffsetDateTime
        +duration: Duration
        +registrationDeadline: OffsetDateTime
        +capacity: Int
    }
    class StatusChange {
        <<value object>>
        +status: HikeStatus
        +by: Actor
        +at: OffsetDateTime
    }
    class Cancellation {
        <<value object>>
        +reason: String
        +by: Actor
        +at: OffsetDateTime
    }
    class HikeStatus {
        <<value object>>
        OPEN
        FULL
        CLOSED
        CANCELLED
    }
    class Actor {
        <<value object>>
        User(accountId)
        System
    }
    class Difficulty {
        <<value object>>
    }
    class DeparturePoint {
        <<value object>>
    }
    class TrailId {
        <<value object>>
    }
    class HikerId {
        <<value object>>
    }

    Hike "1" o-- "1" HikeId
    Hike "1" o-- "1" HikeDetails
    Hike "1" o-- "1..*" StatusChange : historique
    Hike "1" o-- "0..1" Cancellation
    Hike "1" o-- "1" Difficulty
    Hike "1" o-- "1" DeparturePoint : meetingPoint
    StatusChange "*" o-- "1" HikeStatus
    StatusChange "*" o-- "1" Actor : by
    Cancellation "*" o-- "1" Actor : by
    Hike "*" ..> "1" TrailId : trailId
    Hike "*" ..> "1" HikerId : organizerId
```

`Hike` garde l'historique de ses statuts : création, complète, rouverte, fermée et annulée, avec l'auteur et l'heure de chaque étape. Une annulation garde aussi son motif. Le sentier (`trails`) et l'organisateur (`hikers`) sont des références par id.

Le sous-domaine a la façade `HikingFacade`, la fabrique `HikeFactory` et le dépôt `HikeRepository`. Ses événements sont `HikeCreated`, `HikeBecameFull`, `HikeReopened`, `HikeClosed` et `HikeCancelled`.

### 5.2 Participation aux randonnées (`domain.registration`, cœur)

```mermaid
classDiagram
    direction LR
    class HikeRoster {
        <<aggregate root>>
        +hikeId: HikeId
        +capacity: Int
        +registrations: List~Registration~
        +confirmed() List~Registration~
        +waitlist() List~Registration~
        +remainingPlaces() Int
        +isFull() Boolean
        +waitlistPosition(registrationId) Int
        +signUp(hikerId, at) List~DomainEvent~
        +cancel(registrationId, at) List~DomainEvent~
        +cancelAll(at) List~SignUpCancelled~
        +recordReminderSent(registrationId, at) DomainEvent
    }
    class Registration {
        <<entity>>
        +id: RegistrationId
        +hikerId: HikerId
        +registeredAt: OffsetDateTime
        +status: RegistrationStatus
        +reminderSent: Boolean
    }
    class RegistrationId {
        <<value object>>
        +value: UUID
    }
    class RegistrationStatus {
        <<value object>>
        CONFIRMED
        WAITLISTED
        CANCELLED
    }
    class HikeId {
        <<value object>>
    }
    class HikerId {
        <<value object>>
    }

    HikeRoster "1" o-- "0..*" Registration : inscriptions
    Registration "1" o-- "1" RegistrationId
    Registration "*" o-- "1" RegistrationStatus
    HikeRoster "0..1" ..> "1" HikeId : hikeId
    Registration "*" ..> "1" HikerId : hikerId
```

`HikeRoster` est la liste des participants d'une randonnée. Il contrôle la capacité et garde la liste d'attente dans l'ordre de `registeredAt`. Il est le seul à créer et modifier des `Registration`. La randonnée (`hiking`) et chaque randonneur (`hikers`) sont des références par id.

Le sous-domaine a la façade `RegistrationFacade`, la fabrique `HikeRosterFactory` et le dépôt `HikeRosterRepository`. Ses événements sont `HikerSignedUp`, `HikerWaitlisted`, `SignUpCancelled`, `WaitlistedHikerPromoted` et `ReminderRecorded`.

### 5.3 Profils et qualifications (`domain.hikers`, support)

```mermaid
classDiagram
    direction LR
    class Hiker {
        <<aggregate root>>
        +id: HikerId
        +email: String
        +profile: HikerProfile
        +waiver: Waiver
        +membershipStatus: MembershipStatus
        +certification: OrganizerCertification
        +isOrganizer: Boolean
        +matchesSkillLevel(difficulty) Boolean
        +canSignUpFor(difficulty) Boolean
        +updateProfile(profile, guardianWaiver, at) HikerProfileUpdated
        +changeMembershipStatus(status, at) MembershipStatusChanged
        +approveAsOrganizer(certification, at) OrganizerApproved
    }
    class InvitationCode {
        <<aggregate root>>
        +code: String
        +usedBy: HikerId
        +isUsed: Boolean
        +use(hikerId, at) InvitationCodeUsed
    }
    class HikerId {
        <<value object>>
        +value: UUID
    }
    class HikerProfile {
        <<value object>>
        +name: String
        +phone: String
        +address: String
        +birthDate: LocalDate
        +isComplete() Boolean
        +isMinorOn(date) Boolean
    }
    class EmergencyContact {
        <<value object>>
        +name: String
        +phone: String
    }
    class SkillLevel {
        <<value object>>
        BEGINNER
        INTERMEDIATE
        ADVANCED
        EXPERT
        +maxDifficulty() Difficulty
    }
    class Waiver {
        <<value object>>
        +signedOn: LocalDate
        +memberAccepted: Boolean
        +guardianAccepted: Boolean
        +guardianName: String
        +isValidFor(profile) Boolean
    }
    class MembershipStatus {
        <<value object>>
        ACTIVE
        EXPIRED
        SUSPENDED
    }
    class OrganizerCertification {
        <<value object>>
        +certificateNumber: String
        +issuedOn: LocalDate
        +expiresOn: LocalDate
        +organizerLevel: Difficulty
        +isConsistent() Boolean
        +isValidOn(date) Boolean
        +canLead(difficulty) Boolean
    }
    class Difficulty {
        <<value object>>
        EASY
        MODERATE
        DIFFICULT
        VERY_DIFFICULT
    }

    Hiker "1" o-- "1" HikerId
    Hiker "1" o-- "1" HikerProfile
    Hiker "1" o-- "1" Waiver
    Hiker "*" o-- "1" MembershipStatus
    Hiker "1" o-- "0..1" OrganizerCertification
    HikerProfile "1" o-- "1" EmergencyContact
    HikerProfile "*" o-- "1" SkillLevel
    OrganizerCertification "*" o-- "1" Difficulty : organizerLevel
    InvitationCode "0..1" ..> "0..1" HikerId : usedBy
```

`Hiker` a le profil, la décharge et l'adhésion du randonneur, et sa certification s'il est organisateur. `isOrganizer` est vrai dès qu'une certification est enregistrée. `InvitationCode` sert une seule fois et garde l'id du randonneur qui l'a utilisé.

Le sous-domaine a la façade `HikersFacade`, la fabrique `HikerFactory` et les dépôts `HikerRepository` et `InvitationCodeRepository`. Ses événements sont `HikerRegistered`, `InvitationCodeUsed`, `HikerProfileUpdated`, `MembershipStatusChanged` et `OrganizerApproved`.

### 5.4 Identité et accès (`domain.identity`, générique)

```mermaid
classDiagram
    direction LR
    class Account {
        <<aggregate root>>
        +id: AccountId
        +email: String
        +passwordHash: PasswordHash
        +roles: Set~Role~
        +hikerId: HikerId
    }
    class AccountId {
        <<value object>>
        +value: UUID
    }
    class PasswordHash {
        <<value object>>
        +value: String
    }
    class Role {
        <<value object>>
        HIKER
        ADMINISTRATOR
    }
    class HikerId {
        <<value object>>
    }

    Account "1" o-- "1" AccountId
    Account "1" o-- "1" PasswordHash
    Account "*" o-- "1..*" Role
    Account "0..1" ..> "0..1" HikerId : hikerId
```

`Account` garde le courriel (unique), le mot de passe haché et les rôles. Un compte d'administrateur peut ne pas avoir de randonneur.

Le sous-domaine a la façade `IdentityFacade`, la fabrique `AccountFactory`, le dépôt `AccountRepository` et l'événement `AccountCreated`.

### 5.5 Référentiel des sentiers (`domain.trails`, support)

```mermaid
classDiagram
    direction LR
    class Trail {
        <<aggregate root>>
        +id: TrailId
        +name: String
        +sector: String
        +difficulty: Difficulty
        +season: Season
        +hikingAllowed: Boolean
        +departurePoint: DeparturePoint
        +allowsHikeOn(date) Boolean
    }
    class TrailId {
        <<value object>>
        +value: String
    }
    class Difficulty {
        <<value object>>
        EASY
        MODERATE
        DIFFICULT
        VERY_DIFFICULT
    }
    class Season {
        <<value object>>
        ALL_YEAR
        SUMMER
        WINTER
        +includes(date) Boolean
    }
    class DeparturePoint {
        <<value object>>
        +name: String
        +latitude: Double
        +longitude: Double
    }

    Trail "1" o-- "1" TrailId
    Trail "*" o-- "1" Difficulty
    Trail "*" o-- "1" Season
    Trail "1" o-- "1" DeparturePoint
```

`Trail` est un sentier publié par la CCN, en lecture seule. `allowsHikeOn` vérifie que la randonnée est permise sur le sentier et que la date tombe dans sa saison.

Le sous-domaine a la façade `TrailsFacade` et le dépôt `TrailRepository`. Il n'a pas de fabrique ni d'événement, puisque le club ne crée et ne modifie aucun sentier.

### 5.6 Rapports d'utilisation (`domain.reporting`, support)

```mermaid
classDiagram
    direction LR
    class TrailUsageReport {
        <<value object>>
        +trailId: TrailId
        +period: ReportPeriod
        +hikeCount: Int
        +participantCount: Int
        +cancelledHikeCount: Int
    }
    class ReportPeriod {
        <<value object>>
        +from: LocalDate
        +to: LocalDate
    }
    class TrailId {
        <<value object>>
    }

    TrailUsageReport "1" o-- "1" ReportPeriod
    TrailUsageReport "*" ..> "1" TrailId : trailId
```

`ReportingFacade.trailUsage(trailId, period)` calcule le rapport avec `HikeRepository` et `HikeRosterRepository`. Comme le rapport n'est jamais modifié, ce sous-domaine n'a pas d'agrégat, de fabrique ni d'événement (décision 12).

### 5.7 Éléments partagés (`domain.shared`)

| Élément | Rôle |
|---|---|
| `DomainEvent` | Interface des événements de domaine, avec `occurredAt`. |
| `DomainEventEmitter` | Interface qui publie les événements. Elle est implémentée hors du domaine. |
| `Actor` | Auteur d'une transition : `User(accountId)` ou `System`. |
| `DomainException` | Une règle du domaine est refusée. Aucun état n'est changé. |

## 6. Réalisations des cas d'utilisation

Chaque cas a deux diagrammes.
- Le niveau 1 montre la classe de `application.usecases.implementation` qui reçoit la commande et appelle les façades et les services externes.
- Le niveau 2 montre ce qui se passe dans les façades. La fabrique crée l'agrégat, le dépôt le charge et le sauvegarde, l'agrégat change d'état, et `DomainEventEmitter` publie un événement pour chaque changement d'état.

Dans les diagrammes, `now` est l'heure lue dans la `Clock` injectée. Quand une règle est refusée, une `DomainException` est levée avant tout changement. On n'a pas dessiné ces cas d'erreur pour garder les diagrammes lisibles.

Se connecter, Se déconnecter et Générer un rapport d'utilisation des sentiers ne sont pas réalisés dans ce livrable.

### 6.1 Parcourir les randonnées

Niveau 1

```mermaid
sequenceDiagram
    actor U as Visiteur ou membre
    participant UC as BrowseHikesImpl
    participant SE as Session
    participant HK as HikersFacade
    participant HG as HikingFacade
    participant TR as TrailsFacade
    participant RG as RegistrationFacade

    U->>UC: browseHikes(BrowseHikesQuery)
    UC->>SE: currentUser()
    SE-->>UC: CurrentUser ou null
    opt membre connecté
        UC->>HK: hiker(hikerId)
        HK-->>UC: Hiker
    end
    UC->>HG: browsableHikes()
    HG-->>UC: randonnées ouvertes et complètes avant la date limite
    Note over UC: filtre par date et par difficulté
    loop chaque randonnée retenue
        UC->>TR: trail(trailId)
        TR-->>UC: Trail
    end
    Note over UC: filtre par nom de sentier, tri par date de début
    loop chaque résultat
        UC->>HK: hiker(organizerId)
        HK-->>UC: organisateur
        UC->>RG: roster(hikeId)
        RG-->>UC: HikeRoster
        Note over UC: remainingPlaces(), et matchesSkillLevel(difficulty) pour un membre
    end
    UC-->>U: liste de HikeSummary
```

Niveau 2

```mermaid
sequenceDiagram
    participant HG as HikingFacade
    participant HR as HikeRepository
    participant H as Hike
    participant TR as TrailsFacade
    participant TRR as TrailRepository
    participant RG as RegistrationFacade
    participant RR as HikeRosterRepository
    participant R as HikeRoster

    HG->>HR: findAll()
    HR-->>HG: randonnées
    loop chaque randonnée
        HG->>H: isRegistrationOpen(now)
        H-->>HG: vrai si OPEN ou FULL et date limite pas atteinte
    end
    TR->>TRR: findById(trailId)
    TRR-->>TR: Trail
    RG->>RR: findByHikeId(hikeId)
    RR-->>RG: HikeRoster
    RG->>R: remainingPlaces()
    R-->>RG: places restantes
    Note over HG,R: lecture seulement, aucun événement
```

### 6.2 Enregistrer un randonneur

Niveau 1

```mermaid
sequenceDiagram
    actor V as Visiteur
    participant UC as RegisterHikerImpl
    participant ID as IdentityFacade
    participant HK as HikersFacade
    participant PH as PasswordHasher

    V->>UC: registerHiker(RegisterHikerQuery)
    UC->>ID: requireEmailAvailable(email)
    Note over UC: le courriel est vérifié avant d'utiliser le code
    UC->>HK: registerHiker(invitationCode, email, profile, waiver)
    HK-->>UC: HikerId
    UC->>PH: hash(password)
    PH-->>UC: PasswordHash
    UC->>ID: createAccount(email, passwordHash, hikerId)
    ID-->>UC: AccountId
    UC-->>V: id du randonneur
```

Niveau 2

```mermaid
sequenceDiagram
    participant HK as HikersFacade
    participant ICR as InvitationCodeRepository
    participant IC as InvitationCode
    participant HF as HikerFactory
    participant HR as HikerRepository
    participant ID as IdentityFacade
    participant AF as AccountFactory
    participant AR as AccountRepository
    participant EV as DomainEventEmitter

    HK->>ICR: findByCode(invitationCode)
    ICR-->>HK: InvitationCode
    Note over HK: code pas utilisé, profil complet, décharge valide (tuteur si mineur)
    HK->>HF: create(email, profile, waiver)
    HF-->>HK: Hiker avec adhésion ACTIVE
    HK->>IC: use(hikerId, now)
    IC-->>HK: InvitationCodeUsed
    HK->>HR: save(hiker)
    HK->>ICR: save(invitationCode)
    HK->>EV: emit(HikerRegistered)
    HK->>EV: emit(InvitationCodeUsed)
    ID->>AR: findByEmail(email)
    AR-->>ID: aucun compte
    ID->>AF: create(email, passwordHash, hikerId)
    AF-->>ID: Account avec le rôle HIKER
    ID->>AR: save(account)
    ID->>EV: emit(AccountCreated)
```

### 6.3 S'inscrire à une randonnée

Niveau 1

```mermaid
sequenceDiagram
    actor M as Randonneur
    participant UC as SignUpForHikeImpl
    participant SE as Session
    participant HK as HikersFacade
    participant HG as HikingFacade
    participant RG as RegistrationFacade
    participant EM as EmailService

    M->>UC: signUpForHike(SignUpForHikeQuery)
    UC->>SE: currentUser()
    SE-->>UC: CurrentUser
    UC->>HK: hiker(hikerId)
    HK-->>UC: Hiker
    UC->>HG: openForRegistration(hikeId)
    HG-->>UC: Hike
    Note over UC: hiker.canSignUpFor(hike.difficulty)
    UC->>RG: signUp(hikeId, hikerId)
    RG-->>UC: SignUpOutcome
    alt il reste une place
        opt dernière place prise et randonnée OPEN
            UC->>HG: markFull(hikeId, actor)
        end
        UC->>EM: send(courriel de confirmation)
    else randonnée complète
        UC->>EM: send(courriel avec la position dans la liste d'attente)
    end
    UC-->>M: id de l'inscription
```

Niveau 2

```mermaid
sequenceDiagram
    participant HG as HikingFacade
    participant HR as HikeRepository
    participant H as Hike
    participant RG as RegistrationFacade
    participant RR as HikeRosterRepository
    participant R as HikeRoster
    participant EV as DomainEventEmitter

    HG->>HR: findById(hikeId)
    HR-->>HG: Hike
    HG->>H: isRegistrationOpen(now)
    RG->>RR: findByHikeId(hikeId)
    RR-->>RG: HikeRoster
    RG->>R: signUp(hikerId, now)
    Note over R: refus si le membre a déjà une inscription active
    alt il reste une place
        R-->>RG: HikerSignedUp, inscription CONFIRMED
    else complet
        R-->>RG: HikerWaitlisted, inscription WAITLISTED avec sa position
    end
    RG->>RR: save(roster)
    RG->>EV: emit(HikerSignedUp ou HikerWaitlisted)
    opt la dernière place vient d'être prise
        HG->>HR: findById(hikeId)
        HR-->>HG: Hike
        HG->>H: markFull(actor, now)
        H-->>HG: HikeBecameFull, StatusChange FULL attribué au membre
        HG->>HR: save(hike)
        HG->>EV: emit(HikeBecameFull)
    end
```

### 6.4 Annuler une inscription

Niveau 1

```mermaid
sequenceDiagram
    actor M as Randonneur
    participant UC as CancelSignUpImpl
    participant SE as Session
    participant RG as RegistrationFacade
    participant HG as HikingFacade
    participant HK as HikersFacade
    participant EM as EmailService

    M->>UC: cancelSignUp(CancelSignUpQuery)
    UC->>SE: currentUser()
    SE-->>UC: CurrentUser
    UC->>RG: rosterOf(registrationId)
    RG-->>UC: HikeRoster
    UC->>HG: openForRegistration(hikeId)
    HG-->>UC: Hike
    UC->>RG: cancel(registrationId, hikerId)
    RG-->>UC: CancellationOutcome
    opt un membre en attente a eu la place
        UC->>HK: hiker(promotedHikerId)
        HK-->>UC: Hiker
        UC->>EM: send(courriel de place confirmée)
    end
    opt il reste une place et la randonnée est FULL
        UC->>HG: reopen(hikeId, actor)
    end
```

Niveau 2

```mermaid
sequenceDiagram
    participant RG as RegistrationFacade
    participant RR as HikeRosterRepository
    participant R as HikeRoster
    participant HG as HikingFacade
    participant HR as HikeRepository
    participant H as Hike
    participant EV as DomainEventEmitter

    RG->>RR: findByRegistrationId(registrationId)
    RR-->>RG: HikeRoster
    Note over RG: seul le propriétaire peut annuler
    RG->>R: cancel(registrationId, now)
    alt inscription confirmée
        Note over R: inscription CANCELLED, le premier en attente devient CONFIRMED s'il y en a un
        R-->>RG: SignUpCancelled et WaitlistedHikerPromoted
    else inscription en attente
        Note over R: inscription CANCELLED, personne ne change de place
        R-->>RG: SignUpCancelled
    end
    RG->>RR: save(roster)
    RG->>EV: emit(SignUpCancelled)
    opt quelqu'un a eu la place
        RG->>EV: emit(WaitlistedHikerPromoted)
    end
    opt la place reste libre et la randonnée est FULL
        HG->>HR: findById(hikeId)
        HR-->>HG: Hike
        HG->>H: reopen(actor, now)
        H-->>HG: HikeReopened, StatusChange OPEN attribué au membre
        HG->>HR: save(hike)
        HG->>EV: emit(HikeReopened)
    end
```

### 6.5 Mettre à jour un randonneur : modifier son profil

Niveau 1

```mermaid
sequenceDiagram
    actor M as Randonneur
    participant UC as UpdateHikerImpl
    participant SE as Session
    participant HK as HikersFacade

    M->>UC: updateHikerProfile(UpdateHikerProfileQuery)
    UC->>SE: currentUser()
    SE-->>UC: CurrentUser avec son hikerId
    UC->>HK: updateProfile(hikerId, profile, guardianWaiver)
```

Niveau 2

```mermaid
sequenceDiagram
    participant HK as HikersFacade
    participant HR as HikerRepository
    participant HI as Hiker
    participant EV as DomainEventEmitter

    HK->>HR: findById(hikerId)
    HR-->>HK: Hiker
    HK->>HI: updateProfile(profile, guardianWaiver, now)
    Note over HI: profil complet et décharge valide, adhésion et certification gardées
    HI-->>HK: HikerProfileUpdated
    HK->>HR: save(hiker)
    HK->>EV: emit(HikerProfileUpdated)
```

### 6.6 Mettre à jour un randonneur : statut d'adhésion

Niveau 1

```mermaid
sequenceDiagram
    actor A as Administrateur
    participant UC as UpdateHikerImpl
    participant SE as Session
    participant HK as HikersFacade

    A->>UC: updateMembershipStatus(UpdateMembershipStatusQuery)
    UC->>SE: currentUser()
    SE-->>UC: CurrentUser, rôle ADMINISTRATOR exigé
    UC->>HK: changeMembershipStatus(hikerId, status)
```

Niveau 2

```mermaid
sequenceDiagram
    participant HK as HikersFacade
    participant HR as HikerRepository
    participant HI as Hiker
    participant EV as DomainEventEmitter

    HK->>HR: findById(hikerId)
    HR-->>HK: Hiker
    HK->>HI: changeMembershipStatus(status, now)
    HI-->>HK: MembershipStatusChanged
    HK->>HR: save(hiker)
    HK->>EV: emit(MembershipStatusChanged)
```

### 6.7 Mettre à jour un randonneur : approuver un organisateur

Niveau 1

```mermaid
sequenceDiagram
    actor A as Administrateur
    participant UC as UpdateHikerImpl
    participant SE as Session
    participant HK as HikersFacade

    A->>UC: approveOrganizer(ApproveOrganizerQuery)
    UC->>SE: currentUser()
    SE-->>UC: CurrentUser, rôle ADMINISTRATOR exigé
    Note over UC: construit OrganizerCertification avec le numéro, les dates et le niveau
    UC->>HK: approveOrganizer(hikerId, certification)
```

Niveau 2

```mermaid
sequenceDiagram
    participant HK as HikersFacade
    participant HR as HikerRepository
    participant HI as Hiker
    participant EV as DomainEventEmitter

    HK->>HR: findById(hikerId)
    HR-->>HK: Hiker
    HK->>HI: approveAsOrganizer(certification, now)
    Note over HI: certification cohérente, le randonneur devient organisateur
    HI-->>HK: OrganizerApproved
    HK->>HR: save(hiker)
    HK->>EV: emit(OrganizerApproved)
```

### 6.8 Fermer une randonnée

Niveau 1

```mermaid
sequenceDiagram
    actor S as Système, à la date limite
    participant UC as CloseHikeImpl
    participant HG as HikingFacade

    S->>UC: closeHike(CloseHikeQuery)
    UC->>HG: close(hikeId)
```

Niveau 2

```mermaid
sequenceDiagram
    participant HG as HikingFacade
    participant HR as HikeRepository
    participant H as Hike
    participant EV as DomainEventEmitter

    HG->>HR: findById(hikeId)
    HR-->>HG: Hike
    HG->>H: close(now)
    Note over H: OPEN ou FULL et date limite passée, StatusChange CLOSED attribué à Actor.System
    H-->>HG: HikeClosed
    HG->>HR: save(hike)
    HG->>EV: emit(HikeClosed)
```

### 6.9 Envoyer un rappel de randonnée

Niveau 1

```mermaid
sequenceDiagram
    actor S as Système, la veille
    participant UC as SendHikeReminderImpl
    participant HG as HikingFacade
    participant TR as TrailsFacade
    participant WS as WeatherService
    participant RG as RegistrationFacade
    participant HK as HikersFacade
    participant EM as EmailService

    S->>UC: sendHikeReminder(SendHikeReminderQuery)
    UC->>HG: hike(hikeId)
    HG-->>UC: Hike pas annulée
    UC->>TR: trail(trailId)
    TR-->>UC: Trail
    UC->>WS: precipitationForecast(meetingPoint, date)
    alt prévisions reçues
        WS-->>UC: RAIN, SNOW ou NONE
    else service indisponible
        WS--xUC: exception
        Note over UC: le rappel part sans avertissement
    end
    UC->>RG: roster(hikeId)
    RG-->>UC: HikeRoster
    loop chaque inscription confirmée sans rappel
        UC->>HK: hiker(hikerId)
        HK-->>UC: Hiker
        UC->>EM: send(date, heure, sentier, point de départ, avertissement si pluie ou neige)
        UC->>RG: recordReminderSent(hikeId, registrationId)
    end
```

Niveau 2

```mermaid
sequenceDiagram
    participant HG as HikingFacade
    participant HR as HikeRepository
    participant RG as RegistrationFacade
    participant RR as HikeRosterRepository
    participant R as HikeRoster
    participant EV as DomainEventEmitter

    HG->>HR: findById(hikeId)
    HR-->>HG: Hike
    RG->>RR: findByHikeId(hikeId)
    RR-->>RG: HikeRoster
    loop chaque participant qui a reçu le courriel
        RG->>RR: findByHikeId(hikeId)
        RR-->>RG: HikeRoster
        RG->>R: recordReminderSent(registrationId, now)
        Note over R: l'inscription CONFIRMED est marquée reminderSent
        R-->>RG: ReminderRecorded
        RG->>RR: save(roster)
        RG->>EV: emit(ReminderRecorded)
    end
    Note over R: les membres en attente ne reçoivent pas de rappel
```

### 6.10 Créer une randonnée

Niveau 1

```mermaid
sequenceDiagram
    actor O as Organisateur
    participant UC as CreateHikeImpl
    participant SE as Session
    participant HK as HikersFacade
    participant TR as TrailsFacade
    participant HG as HikingFacade
    participant RG as RegistrationFacade

    O->>UC: createHike(CreateHikeQuery)
    UC->>SE: currentUser()
    SE-->>UC: CurrentUser
    UC->>HK: hiker(hikerId)
    HK-->>UC: Hiker avec sa certification
    Note over UC: construit HikeDetails à partir de la requête
    UC->>TR: trail(trailId)
    TR-->>UC: Trail
    UC->>HG: createHike(details, trail, organizerId, certification, actor)
    HG-->>UC: HikeId
    UC->>RG: openRoster(hikeId, capacity)
    UC-->>O: id de la randonnée
```

Niveau 2

```mermaid
sequenceDiagram
    participant HG as HikingFacade
    participant HF as HikeFactory
    participant HR as HikeRepository
    participant RG as RegistrationFacade
    participant RF as HikeRosterFactory
    participant RR as HikeRosterRepository
    participant EV as DomainEventEmitter

    Note over HG: certification valide à la date, canLead, allowsHikeOn
    Note over HG: détails valides, date limite future, avant le début et au plus 14 jours avant
    HG->>HF: create(details, trail, organizerId, actor, now)
    HF-->>HG: Hike OPEN avec la difficulté et le départ du sentier
    HG->>HR: save(hike)
    HG->>EV: emit(HikeCreated)
    RG->>RF: create(hikeId, capacity)
    RF-->>RG: HikeRoster vide
    RG->>RR: save(roster)
```

### 6.11 Annuler une randonnée

Niveau 1

```mermaid
sequenceDiagram
    actor O as Organisateur ou administrateur
    participant UC as CancelHikeImpl
    participant SE as Session
    participant HG as HikingFacade
    participant RG as RegistrationFacade
    participant HK as HikersFacade
    participant EM as EmailService

    O->>UC: cancelHike(CancelHikeQuery)
    UC->>SE: currentUser()
    SE-->>UC: CurrentUser
    UC->>HG: hike(hikeId)
    HG-->>UC: Hike
    Note over UC: administrateur, ou organisateur de cette randonnée
    UC->>HG: cancel(hikeId, reason, actor)
    UC->>RG: cancelAll(hikeId)
    RG-->>UC: membres touchés
    loop chaque membre touché
        UC->>HK: hiker(hikerId)
        HK-->>UC: Hiker
        UC->>EM: send(annulation avec le motif)
    end
```

Niveau 2

```mermaid
sequenceDiagram
    participant HG as HikingFacade
    participant HR as HikeRepository
    participant H as Hike
    participant RG as RegistrationFacade
    participant RR as HikeRosterRepository
    participant R as HikeRoster
    participant EV as DomainEventEmitter

    HG->>HR: findById(hikeId)
    HR-->>HG: Hike
    HG->>H: cancel(reason, actor, now)
    Note over H: pas déjà annulée, pas commencée, motif non vide
    H-->>HG: HikeCancelled, avec Cancellation et StatusChange CANCELLED
    HG->>HR: save(hike)
    HG->>EV: emit(HikeCancelled)
    RG->>RR: findByHikeId(hikeId)
    RR-->>RG: HikeRoster
    RG->>R: cancelAll(now)
    Note over R: les inscriptions confirmées et en attente passent à CANCELLED
    R-->>RG: un SignUpCancelled par inscription active
    RG->>RR: save(roster)
    loop chaque inscription annulée
        RG->>EV: emit(SignUpCancelled)
    end
```

## 7. Références

1. K. Kalala, Système de gestion des événements de randonnée du Cairn (CAR-HMS), Document des exigences initiales (CAR-Req-01), SEG 3102/3502, Université d'Ottawa, automne 2026.
2. K. Kalala, SEG 3502, Projet de l'automne 2026, Livrable 2 : Domaine, Université d'Ottawa, 2026.
3. K. Kalala, notes de cours de SEG 3502, Université d'Ottawa, 2026.
4. Commission de la capitale nationale, Sentiers de la CCN (données ouvertes), <https://ncc-hub-ncc-ccn.hub.arcgis.com/datasets/c0b7abc0c9a74a0285807ea257ae4e00_1/about>.
5. Cucumber, documentation, <https://cucumber.io/docs/>.
6. Gradle, Gradle User Manual, <https://docs.gradle.org/current/userguide/userguide.html>.
7. JetBrains, documentation de Kotlin, <https://kotlinlang.org/docs/home.html>.
8. Mermaid, documentation (diagrammes de classes et de séquence), <https://mermaid.js.org/>.
9. GitHub, documentation de GitHub Actions, <https://docs.github.com/actions>.

## 8. Intégration continue (bonus)

Le workflow [`contracts.yml`](../.github/workflows/contracts.yml) se lance à la main (`workflow_dispatch`). Il a un délai d'expiration de 10 minutes et exécute les contrats avec `./gradlew test`.

| Exécution | Commit | Résultat |
|---|---|---|
| [Tous les contrats échouent](https://github.com/TRemillardUO/SEG3502-livrable-2/actions/runs/47186899778/attempts/3) | `b9cd33e`, étapes et stubs, cas d'utilisation vides | 18 scénarios, 18 échecs |
| [Tous les contrats passent](https://github.com/TRemillardUO/SEG3502-livrable-2/actions/runs/47192295883) | `a503152`, domaine et cas d'utilisation implémentés | 18 scénarios, 0 échec |

# language: fr
Fonctionnalité: Modifier le statut d’adhésion

  Scénario: Modifier une adhésion
    Étant donné un administrateur connecté et un randonneur existant
    Quand l’administrateur choisit un statut actif, expiré ou suspendu
    Alors le nouveau statut est enregistré pour le randonneur

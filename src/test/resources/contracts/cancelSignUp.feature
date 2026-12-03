# language: fr
Fonctionnalité: Annuler une inscription

  Scénario: Annuler une place confirmée
    Étant donné un membre connecté propriétaire d’une inscription confirmée
    Et la date limite d’inscription n’est pas atteinte
    Quand il confirme l’annulation
    Alors son inscription devient annulée
    Et le premier membre en attente prend la place et reçoit un courriel si la liste n’est pas vide
    Et la randonnée redevient ouverte si une place reste disponible
    Et tout changement d’état de la randonnée est attribué au membre

  Scénario: Quitter la liste d’attente
    Étant donné un membre connecté propriétaire d’une inscription en attente avant la date limite
    Quand il confirme l’annulation
    Alors son inscription devient annulée sans attribuer de place confirmée

# language: fr
Fonctionnalité: S’inscrire à une randonnée

  Contexte:
    Étant donné un membre connecté avec une adhésion active
    Et une difficulté au plus un niveau au-dessus de son habileté
    Et aucune inscription confirmée ou en attente pour ce membre à cette randonnée
    Et la date limite n’est pas atteinte

  Scénario: Prendre une place disponible
    Étant donné une randonnée ouverte avec une place restante
    Quand le membre confirme son inscription
    Alors une inscription confirmée et horodatée est enregistrée
    Et la randonnée devient complète sans dépasser sa capacité
    Et la transition est attribuée au membre
    Et un courriel de confirmation est prévu

  Scénario: Rejoindre la liste d’attente
    Étant donné une randonnée complète
    Quand le membre confirme son inscription
    Alors une inscription en attente et horodatée est ajoutée à la fin de la liste
    Et un courriel indique sa position

# language: fr
Fonctionnalité: Annuler une randonnée

  Scénario: Annuler un événement avant son début
    Étant donné l’organisateur responsable ou un administrateur connecté
    Et une randonnée non annulée qui n’a pas commencé
    Quand il confirme l’annulation avec un motif non vide
    Alors la randonnée devient annulée
    Et les inscriptions confirmées et en attente deviennent annulées
    Et chaque membre concerné est avisé par courriel avec le motif
    Et le responsable et la date de l’annulation sont enregistrés

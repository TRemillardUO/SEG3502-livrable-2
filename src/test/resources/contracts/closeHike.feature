# language: fr
Fonctionnalité: Fermer une randonnée

  Scénario: Fermer les inscriptions à l’échéance
    Étant donné une randonnée ouverte ou complète dont la date limite est atteinte
    Quand le système déclenche la fermeture
    Alors la randonnée devient fermée
    Et aucune inscription ni annulation individuelle n’est acceptée
    Et les inscriptions existantes sont conservées
    Et la transition est attribuée au système

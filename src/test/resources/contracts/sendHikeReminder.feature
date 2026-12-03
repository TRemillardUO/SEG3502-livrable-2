# language: fr
Fonctionnalité: Envoyer un rappel

  Plan du scénario: Préparer le rappel selon les prévisions
    Étant donné une randonnée non annulée qui commence dans 24 heures
    Et des inscriptions confirmées dont le rappel n’a pas été envoyé
    Et les prévisions au point de départ pour la date de la randonnée sont <meteo>
    Quand le système prépare le rappel
    Alors chaque participant confirmé reçoit la date, l’heure, le sentier et le point de départ
    Et le courriel est envoyé <avertissement>
    Et aucun rappel n’est envoyé aux membres en attente

    Exemples:
      | meteo          | avertissement                 |
      | pluie          | avec un avertissement météo   |
      | neige          | avec un avertissement météo   |
      | sans pluie     | sans avertissement météo      |
      | indisponibles  | sans avertissement météo      |

# language: fr
Fonctionnalité: Parcourir les randonnées

  Scénario: Afficher les randonnées accessibles
    Étant donné un visiteur ou un utilisateur connecté
    Et des randonnées ouvertes et complètes avant leur date limite
    Quand il consulte les randonnées avec des filtres facultatifs de sentier, date et difficulté
    Alors les résultats correspondants sont triés par date
    Et les détails, l’organisateur et les places restantes sont affichés
    Et un membre connecté voit la compatibilité avec son niveau
    Et aucune donnée n’est modifiée

# language: fr
Fonctionnalité: Créer une randonnée

  Scénario: Enregistrer une randonnée valide
    Étant donné un organisateur connecté et approuvé
    Et sa certification est valide à la date de la randonnée
    Et son niveau permet de diriger la difficulté du sentier
    Et un sentier CCN de la région autorise la randonnée et est ouvert à la date choisie
    Et le titre, la description, le début, la durée et la capacité sont valides
    Et la date limite est future, avant le début et au maximum deux semaines avant la randonnée
    Quand l’organisateur soumet la randonnée
    Alors une randonnée ouverte est enregistrée avec un identifiant unique
    Et sa difficulté correspond à celle du sentier CCN
    Et son point de rassemblement est le départ du sentier
    Et son créateur et la date de création sont enregistrés

  Scénario: Refuser une randonnée invalide
    Étant donné une certification invalide, un niveau insuffisant, un sentier non autorisé, une date hors saison ou des détails invalides
    Quand un organisateur demande la création
    Alors aucune randonnée n’est créée

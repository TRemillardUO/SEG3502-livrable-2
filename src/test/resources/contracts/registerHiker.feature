# language: fr
Fonctionnalité: Enregistrer un randonneur

  Scénario: Créer un compte
    Étant donné un code d’invitation valide et inutilisé
    Et un courriel unique et des renseignements personnels complets
    Et une décharge acceptée par le membre adulte ou par un tuteur nommé pour un mineur
    Quand le membre soumet son inscription
    Alors un compte avec une adhésion active est créé
    Et le mot de passe est conservé sous forme hachée
    Et la décharge est conservée et le code est utilisé

  Scénario: Refuser des renseignements invalides
    Étant donné un code invalide, un courriel déjà utilisé ou une décharge non acceptée
    Quand le visiteur soumet son inscription
    Alors aucun compte n’est créé et aucun code supplémentaire n’est consommé

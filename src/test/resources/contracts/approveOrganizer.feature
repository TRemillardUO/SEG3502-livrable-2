# language: fr
Fonctionnalité: Approuver un organisateur

  Scénario: Enregistrer une certification
    Étant donné un administrateur connecté et un randonneur existant
    Quand il fournit un numéro de certificat, des dates cohérentes et un niveau d’organisateur
    Alors la certification et le niveau sont enregistrés
    Et le randonneur est approuvé comme organisateur

# language: fr
Fonctionnalité: Texte imprimé sur la pochette de vinyle
  # Sous l'image carrée de la pochette, on imprime le titre du morceau et, quand on les connaît,
  # l'artiste et l'album. Sans album connu, le nom de la playlist le remplace.

  Scénario: L'album remplace le nom de la playlist
    Quand on prépare le texte pour le morceau "Papaoutai · Stromae" de l'album "Racine carrée" et la playlist "Réveil du lundi"
    Alors le titre imprimé est "Papaoutai"
    Et le sous-titre imprimé est "Stromae · Racine carrée"

  Scénario: Un album vide laisse la place à la playlist
    Quand on prépare le texte pour le morceau "Babydoll · Jamie Miller" de l'album " " et la playlist "Matin doux"
    Alors le sous-titre imprimé est "Jamie Miller · Matin doux"

  Scénario: Titre YouTube avec nom de playlist
    Quand on prépare le texte pour le morceau "Veridis Quo" et la playlist "Discovery"
    Alors le titre imprimé est "Veridis Quo"
    Et le sous-titre imprimé est "Discovery"

  Scénario: Titre Spotify avec artiste et nom de playlist
    Quand on prépare le texte pour le morceau "Babydoll · Jamie Miller" et la playlist "Matin doux"
    Alors le titre imprimé est "Babydoll"
    Et le sous-titre imprimé est "Jamie Miller · Matin doux"

  Scénario: Titre Spotify sans nom de playlist
    Quand on prépare le texte pour le morceau "Babydoll · Jamie Miller" sans playlist
    Alors le titre imprimé est "Babydoll"
    Et il n'y a pas d'autre texte que le sous-titre "Jamie Miller"

  Scénario: Titre seul sans playlist
    Quand on prépare le texte pour le morceau "Veridis Quo" sans playlist
    Alors le titre imprimé est "Veridis Quo"
    Et il n'y a pas de sous-titre

  Scénario: Playlist seule quand le titre est absent ou vide
    Quand on prépare le texte sans morceau et la playlist "Matin doux"
    Alors le titre imprimé est "Matin doux"
    Et il n'y a pas de sous-titre

  Scénario: Aucun texte quand titre et playlist sont vides
    Quand on prépare le texte pour le morceau "   " et la playlist ""
    Alors aucun texte n'est imprimé

  Scénario: Séparateur orphelin dans le titre
    Quand on prépare le texte pour le morceau " · " et la playlist "Jazz"
    Alors le titre imprimé est "·"
    Et le sous-titre imprimé est "Jazz"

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

  Scénario: Un album du nom de l'artiste n'est pas répété
    Quand on prépare le texte pour le morceau "Ensemble · Aliocha Schneider" de l'album "Aliocha Schneider (Deluxe)" et la playlist "Réveil du lundi"
    Alors le titre imprimé est "Ensemble"
    Et le sous-titre imprimé est "Aliocha Schneider"

  Scénario: Les mentions autour du titre sont retirées
    Quand on prépare le texte pour le morceau "Il est cinq heures, Paris s'éveille (Remasterisé en 2017) [Clip officiel] · Jacques Dutronc" sans playlist
    Alors le titre imprimé est "Il est cinq heures, Paris s'éveille"

  Scénario: Les invités et la version quittent le titre
    Quand on prépare le texte pour le morceau "Get Lucky (feat. Pharrell Williams) - Radio Edit · Daft Punk" sans playlist
    Alors le titre imprimé est "Get Lucky"

  Scénario: Un titre fait seulement de mentions reste tel quel
    Quand on prépare le texte pour le morceau "(Official Video)" sans playlist
    Alors le titre imprimé est "(Official Video)"

  # Le titre passe à la ligne entre deux mots ; la 2e ligne garde le reste, que l'écran termine par « … ».
  Scénario: Un titre long passe sur deux lignes
    Quand le titre "Il est cinq heures, Paris s'éveille" est imprimé sur des lignes de 20 caractères
    Alors il occupe les lignes "Il est cinq heures," et "Paris s'éveille"

  Scénario: Un titre court tient sur une ligne
    Quand le titre "Papaoutai" est imprimé sur des lignes de 20 caractères
    Alors il occupe la seule ligne "Papaoutai"

  Scénario: Au-delà de deux lignes, la deuxième garde tout le reste
    Quand le titre "un deux trois quatre cinq six sept" est imprimé sur des lignes de 10 caractères
    Alors il occupe les lignes "un deux" et "trois quatre cinq six sept"

  Scénario: Un mot plus long que la ligne commence quand même la première ligne
    Quand le titre "Anticonstitutionnellement oui" est imprimé sur des lignes de 10 caractères
    Alors il occupe les lignes "Anticonstitutionnellement" et "oui"

  Scénario: Des espaces en trop ne comptent pas comme des mots
    Quand le titre "Papaoutai   remix" est imprimé sur des lignes de 20 caractères
    Alors il occupe la seule ligne "Papaoutai remix"

  Scénario: Sans artiste connu, l'album s'affiche seul
    Quand on prépare le texte pour le morceau "Veridis Quo" de l'album "Discovery" et la playlist "Matin doux"
    Alors le sous-titre imprimé est "Discovery"

  Scénario: Un single, dont l'album porte le nom du morceau, ne répète pas le titre
    Quand on prépare le texte pour le morceau "Ensemble · Aliocha Schneider" de l'album "Ensemble" et la playlist "Réveil du lundi"
    Alors le sous-titre imprimé est "Aliocha Schneider"

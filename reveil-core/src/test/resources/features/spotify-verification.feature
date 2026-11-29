# language: fr
Fonctionnalité: Vérifier sur YouTube Music les titres d'une playlist Spotify

  Contexte:
    Soit la playlist Spotify "Matin calme" de "Thibault" contient "Babydoll" de "Jamie Miller"
    Et elle contient "Holocene" de "Bon Iver"
    Et elle contient "Inconnu" de "Personne"
    Et YouTube Music trouve le morceau "yt-babydoll" pour "Babydoll Jamie Miller"
    Et YouTube Music trouve le morceau "yt-holocene" pour "Holocene Bon Iver"

  Scénario: Seuls les titres retrouvés sur YouTube Music sont joués
    Quand le réveil lit la playlist Spotify
    Alors les titres à jouer sont "Babydoll · Jamie Miller" puis "Holocene · Bon Iver"
    Et la vérification indique « 2 titres retrouvés sur 3 »
    Et "Inconnu · Personne" est marqué introuvable

  Scénario: Un titre déjà vérifié n'est plus recherché, même après un redémarrage
    Soit le réveil a lu la playlist Spotify
    Quand le téléphone redémarre
    Et le réveil lit la playlist Spotify
    Alors chaque titre n'a été cherché qu'une fois sur YouTube Music

  Scénario: Seul un titre ajouté depuis est vérifié
    Soit le réveil a lu la playlist Spotify
    Et la playlist contient maintenant "Bloom" de "The Paper Kites"
    Et YouTube Music trouve le morceau "yt-bloom" pour "Bloom The Paper Kites"
    Quand le réveil lit la playlist Spotify
    Alors la dernière recherche sur YouTube Music est "Bloom The Paper Kites"
    Et la vérification indique « 3 titres retrouvés sur 4 »

  Scénario: On suit la vérification titre par titre
    Quand le réveil lit la playlist Spotify
    Alors la vérification a d'abord indiqué « 0 titre retrouvé sur 3 », en cours
    Et elle a ensuite indiqué « 1 titre retrouvé sur 3 », en cours
    Et elle s'est terminée sur « 2 titres retrouvés sur 3 »

  Scénario: Si YouTube Music ne répond pas, les titres restent à vérifier
    Soit YouTube Music ne répond pas
    Quand le réveil lit la playlist Spotify
    Alors les titres à jouer sont "Babydoll · Jamie Miller", "Holocene · Bon Iver" puis "Inconnu · Personne"
    Et la vérification indique « 0 titre retrouvé sur 3 », en cours

  Scénario: Le résultat de la vérification se consulte sans réseau
    Soit le réveil a lu la playlist Spotify
    Et le téléphone est hors-ligne
    Quand j'ouvre la liste des titres de la playlist Spotify
    Alors la vérification indique « 2 titres retrouvés sur 3 »

  Scénario: Une playlist jamais lue n'a rien à montrer
    Quand j'ouvre la liste des titres de la playlist Spotify
    Alors la liste des titres est vide

  Scénario: Un titre vérifié se télécharge sans nouvelle recherche
    Soit le réveil a lu la playlist Spotify
    Quand le réveil prépare le titre Spotify "Babydoll" de "Jamie Miller"
    Alors il télécharge le morceau YouTube "yt-babydoll"
    Et chaque titre n'a été cherché qu'une fois sur YouTube Music

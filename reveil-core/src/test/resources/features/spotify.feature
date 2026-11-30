# language: fr
Fonctionnalité: Se réveiller avec une playlist Spotify, jouée depuis YouTube Music

  Scénario: Les liens de partage Spotify sont reconnus
    Alors le lien "https://open.spotify.com/playlist/37i9dQZF1DXcBWIGoYBM5M?si=abc" désigne la playlist "sp_37i9dQZF1DXcBWIGoYBM5M"
    Et le lien "https://open.spotify.com/intl-fr/playlist/37i9dQZF1DXcBWIGoYBM5M" désigne la playlist "sp_37i9dQZF1DXcBWIGoYBM5M"
    Et le lien "spotify:playlist:37i9dQZF1DXcBWIGoYBM5M" désigne la playlist "sp_37i9dQZF1DXcBWIGoYBM5M"
    Et le lien "https://open.spotify.com/album/37i9dQZF1DXcBWIGoYBM5M" n'est pas une playlist
    Et le lien "https://open.spotify.com/playlist/trop-court" n'est pas une playlist
    Et l'adresse de la playlist "sp_37i9dQZF1DXcBWIGoYBM5M" est "https://open.spotify.com/embed/playlist/37i9dQZF1DXcBWIGoYBM5M"

  Scénario: Coller un lien Spotify montre le nom de la playlist et son nombre de titres
    Soit la playlist Spotify "Matin calme" de "Thibault" contient "Babydoll" de "Jamie Miller"
    Et elle contient "Holocene" de "Bon Iver"
    Quand je colle le lien de la playlist Spotify
    Alors on me propose la playlist Spotify "Matin calme" de "Thibault sur Spotify" avec 2 titres

  Scénario: Une playlist faite par Spotify est présentée simplement
    Soit la playlist Spotify "Today's Top Hits" de "Spotify" contient "Babydoll" de "Jamie Miller"
    Quand je colle le lien de la playlist Spotify
    Alors on me propose la playlist Spotify "Today's Top Hits" de "Spotify" avec 1 titres

  Scénario: Une playlist Spotify privée ou supprimée l'indique
    Soit la playlist Spotify n'est pas publique
    Quand je colle le lien de la playlist Spotify
    Alors on m'indique « Cette playlist Spotify est introuvable. Vérifiez qu'elle est publique. »

  Scénario: Si Spotify change sa page, coller un lien l'indique au lieu de proposer une playlist vide
    Soit la page Spotify a changé de forme
    Quand je colle le lien de la playlist Spotify
    Alors on m'indique « Cette playlist Spotify est introuvable. Vérifiez qu'elle est publique. »

  Scénario: Sans réseau, coller un lien Spotify l'indique
    Soit le téléphone est hors-ligne
    Quand je colle le lien de la playlist Spotify
    Alors on m'indique « Spotify ne répond pas. Vérifiez votre connexion et réessayez. »

  Scénario: La veille, le réveil relit les titres de la playlist Spotify
    Soit la playlist Spotify "Matin calme" de "Thibault" contient "Babydoll" de "Jamie Miller"
    Et elle contient "Holocene" de "Bon Iver"
    Et YouTube Music trouve le morceau "yt-babydoll" pour "Babydoll Jamie Miller"
    Et YouTube Music trouve le morceau "yt-holocene" pour "Holocene Bon Iver"
    Quand le réveil lit la playlist Spotify
    Alors les titres à jouer sont "Babydoll · Jamie Miller" puis "Holocene · Bon Iver"

  Scénario: Les épisodes de podcast d'une playlist Spotify sont ignorés
    Soit la playlist Spotify "Matin calme" de "Thibault" contient "Babydoll" de "Jamie Miller"
    Et elle contient un épisode de podcast
    Et elle contient "Holocene" de "Bon Iver"
    Et YouTube Music trouve le morceau "yt-babydoll" pour "Babydoll Jamie Miller"
    Et YouTube Music trouve le morceau "yt-holocene" pour "Holocene Bon Iver"
    Quand le réveil lit la playlist Spotify
    Alors les titres à jouer sont "Babydoll · Jamie Miller" puis "Holocene · Bon Iver"

  Scénario: Une playlist Spotify devenue privée ne passe pas pour une playlist vide
    Soit la playlist Spotify n'est pas publique
    Quand le réveil lit la playlist Spotify
    Alors la lecture échoue, pour réessayer plus tard

  Scénario: Une playlist YouTube Music se lit comme avant
    Soit la playlist YouTube "PLabc123" contient le morceau "yt-matin"
    Quand le réveil lit la playlist YouTube "PLabc123"
    Alors le morceau à jouer est "yt-matin"
    Et Spotify n'a pas été consulté

  Scénario: Chaque titre Spotify est retrouvé sur YouTube Music pour être joué
    Soit YouTube Music trouve le morceau "yt-babydoll" pour "Babydoll Jamie Miller"
    Quand le réveil prépare le titre Spotify "Babydoll" de "Jamie Miller"
    Alors il télécharge le morceau YouTube "yt-babydoll"
    Et la pochette est celle du morceau YouTube "yt-babydoll"

  Scénario: Un titre Spotify introuvable sur YouTube Music est sauté
    Quand le réveil prépare le titre Spotify "Inconnu" de "Personne"
    Alors le titre n'est pas téléchargé

  Scénario: Un morceau YouTube se prépare comme avant
    Quand le réveil prépare le morceau YouTube "yt-matin"
    Alors il télécharge le morceau YouTube "yt-matin"
    Et aucune recherche n'a été faite sur YouTube Music

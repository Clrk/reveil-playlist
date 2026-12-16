# language: fr
Fonctionnalité: Vraies pochettes d'album pour les morceaux
  # Plutôt que la miniature 4:3 d'une vidéo YouTube, on cherche la vraie pochette carrée d'album :
  # - pour un morceau Spotify, via oEmbed Spotify (sans clé ni compte)
  # - sinon via Deezer, puis iTunes si Deezer ne trouve rien
  # - si rien ne correspond ou hors ligne, on garde la miniature de secours
  # - sans artiste dans le titre, on ne cherche pas : un même titre existe chez d'autres artistes

  Scénario: Un morceau Spotify récupère sa pochette officielle via oEmbed
    Soit Spotify oEmbed renvoie "https://i.scdn.co/cover-get-lucky.jpg" pour le titre "2Foc5Q5nqNiosCNqttzHof"
    Quand on cherche la pochette du morceau "sp_2Foc5Q5nqNiosCNqttzHof" nommé "Get Lucky · Daft Punk"
    Alors la pochette retenue est "https://i.scdn.co/cover-get-lucky.jpg"

  Scénario: Un morceau YouTube Music nettoie son titre et trouve sa pochette sur Deezer
    Soit Deezer renvoie "Papaoutai" de "Stromae" avec la pochette "https://dzcdn.net/papaoutai-500.jpg"
    Quand on cherche la pochette du morceau "yt1" nommé "Stromae - Papaoutai (Official Video)"
    Alors la pochette retenue est "https://dzcdn.net/papaoutai-500.jpg"
    Et la recherche Deezer portait sur "Stromae - Papaoutai"

  Scénario: Si Deezer ne trouve rien, iTunes prend le relais en 600x600
    Soit Deezer ne répond rien
    Et iTunes renvoie "Veridis Quo" de "Daft Punk" avec la pochette "https://mzstatic.com/art/100x100bb.jpg"
    Quand on cherche la pochette du morceau "yt2" nommé "Daft Punk - Veridis Quo [Official Audio]"
    Alors la pochette retenue est "https://mzstatic.com/art/600x600bb.jpg"

  Scénario: Un résultat Deezer ou iTunes sans rapport avec le titre est ignoré au profit du secours
    Soit Deezer renvoie "Autre Chanson" de "Inconnu" avec la pochette "https://dzcdn.net/faux.jpg"
    Et iTunes renvoie "Rien à voir" de "Personne" avec la pochette "https://mzstatic.com/art/100x100bb.jpg"
    Quand on cherche la pochette du morceau "yt3" nommé "Pluie forêt nuit - 10 heures ASMR"
    Alors la pochette retenue est la miniature de secours "https://fallback/yt3.jpg"

  Scénario: Un titre sans artiste ne prend pas la pochette d'une chanson homonyme
    Soit Deezer renvoie "Ensemble" de "GIMS" avec la pochette "https://dzcdn.net/gims.jpg"
    Quand on cherche la pochette du morceau "yt7" nommé "Ensemble"
    Alors la pochette retenue est la miniature de secours "https://fallback/yt7.jpg"
    Et aucune requête réseau n'a été envoyée

  Scénario: Le même titre chez un autre artiste est ignoré
    Soit Deezer renvoie "Ensemble" de "GIMS" avec la pochette "https://dzcdn.net/gims.jpg"
    Et iTunes ne répond rien
    Quand on cherche la pochette du morceau "sp_ens" nommé "Ensemble · Aliocha"
    Alors la pochette retenue est la miniature de secours "https://fallback/sp_ens.jpg"

  Scénario: Le bon artiste avec un invité en plus garde sa pochette
    Soit Deezer renvoie "Ensemble (feat. Charlotte Cardin)" de "Aliocha Schneider" avec la pochette "https://dzcdn.net/aliocha.jpg"
    Quand on cherche la pochette du morceau "sp_ens" nommé "Ensemble · Aliocha Schneider"
    Alors la pochette retenue est "https://dzcdn.net/aliocha.jpg"

  Scénario: Un morceau à plusieurs artistes garde sa pochette quand le résultat ne nomme que le premier
    Soit Deezer renvoie "Get Lucky" de "Daft Punk" avec la pochette "https://dzcdn.net/get-lucky.jpg"
    Quand on cherche la pochette du morceau "yt8" nommé "Get Lucky · Daft Punk, Pharrell Williams & Nile Rodgers"
    Alors la pochette retenue est "https://dzcdn.net/get-lucky.jpg"

  Scénario: Une mention de version après le titre n'empêche pas de trouver la pochette
    Soit Deezer renvoie "Creep" de "Radiohead" avec la pochette "https://dzcdn.net/creep.jpg"
    Quand on cherche la pochette du morceau "yt9" nommé "Creep - Remastered 2011 · Radiohead"
    Alors la pochette retenue est "https://dzcdn.net/creep.jpg"

  Scénario: Une vidéo « Artiste - Titre » publiée par une chaîne trouve sa pochette
    Soit Deezer renvoie "Papaoutai" de "Stromae" avec la pochette "https://dzcdn.net/papaoutai-500.jpg"
    Quand on cherche la pochette du morceau "yt10" nommé "Stromae - Papaoutai (Official Video) · StromaeVEVO"
    Alors la pochette retenue est "https://dzcdn.net/papaoutai-500.jpg"

  Scénario: Un titre « Titre - Artiste » trouve aussi sa pochette
    Soit Deezer renvoie "Papaoutai" de "Stromae" avec la pochette "https://dzcdn.net/papaoutai-500.jpg"
    Quand on cherche la pochette du morceau "yt11" nommé "Papaoutai - Stromae"
    Alors la pochette retenue est "https://dzcdn.net/papaoutai-500.jpg"

  Scénario: Un titre et un artiste sans mot significatif ne valident pas un résultat au hasard
    Soit Deezer renvoie "A" de "B" avec la pochette "https://dzcdn.net/court.jpg"
    Et iTunes ne répond rien
    Quand on cherche la pochette du morceau "yt6" nommé "!! - ?"
    Alors la pochette retenue est la miniature de secours "https://fallback/yt6.jpg"

  Scénario: Un titre inconnu ou vide passe directement au secours sans appeler le réseau
    Quand on cherche la pochette du morceau "yt4" nommé "Titre inconnu"
    Alors la pochette retenue est la miniature de secours "https://fallback/yt4.jpg"
    Et aucune requête réseau n'a été envoyée

  Scénario: Si Spotify oEmbed échoue, on tente Deezer puis le secours
    Soit Spotify oEmbed échoue
    Et Deezer renvoie "Babydoll" de "Jamie Miller" avec la pochette "https://dzcdn.net/babydoll.jpg"
    Quand on cherche la pochette du morceau "sp_abc" nommé "Babydoll · Jamie Miller"
    Alors la pochette retenue est "https://dzcdn.net/babydoll.jpg"

  Scénario: Hors ligne, on retombe proprement sur la miniature de secours
    Soit le réseau est coupé
    Quand on cherche la pochette du morceau "yt5" nommé "Radiohead - Creep"
    Alors la pochette retenue est la miniature de secours "https://fallback/yt5.jpg"

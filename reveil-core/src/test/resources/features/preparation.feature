# language: fr
Fonctionnalité: Suivre la préparation de la musique d'un réveil

  # Pour une playlist Spotify, la préparation a deux temps : retrouver les titres sur YouTube Music,
  # puis en télécharger quelques-uns pour le réveil. Un seul pourcentage suit les deux.

  Scénario: Pendant la recherche, la préparation avance jusqu'à la moitié
    Soit une playlist Spotify de 10 titres dont 4 recherchés
    Quand la préparation démarre
    Alors la préparation indique "Préparation… 20 %"
    Et le détail indique "Recherche sur YouTube Music : 4 titres sur 10"

  Scénario: Une fois les titres retrouvés, le téléchargement n'a pas encore commencé
    Soit une playlist Spotify de 10 titres dont 10 recherchés
    Quand la préparation démarre
    Alors la préparation indique "Préparation… 50 %"

  Scénario: Pendant le téléchargement, la préparation avance de la moitié à la fin
    Soit une playlist Spotify de 10 titres dont 10 recherchés
    Quand la préparation télécharge, 3 titres sur 5
    Alors la préparation indique "Préparation… 80 %"
    Et le détail indique "10 titres retrouvés sur 10 sur YouTube Music"
    Et le détail indique "Téléchargement pour le réveil : 3 sur 5"

  Scénario: Le détail range les titres par section
    Soit une playlist Spotify avec "Bloom" téléchargé, "Holocene" téléchargé, "Riptide" retrouvé et "Inconnu" introuvable
    Alors les sections du détail sont "Téléchargés pour le réveil (2)", "Retrouvés sur YouTube Music (1 autre)", "Introuvables, ignorés (1)"
    Et la section "Téléchargés pour le réveil (2)" contient "Bloom, Holocene"
    Et le détail indique "3 titres retrouvés sur 4 sur YouTube Music"
    Et le détail indique "2 téléchargés pour le prochain réveil"

  Scénario: Rien n'est encore téléchargé
    Soit une playlist Spotify avec "Riptide" retrouvé, "Bloom" retrouvé et "Skinny Love" pas encore recherché
    Alors les sections du détail sont "Retrouvés sur YouTube Music (2)", "Pas encore recherchés (1)"
    Et le détail indique "Téléchargement la veille du réveil"

  Scénario: Pendant la préparation, les titres restants sont en cours de recherche
    Soit une playlist Spotify avec "Riptide" téléchargé et "Skinny Love" pas encore recherché
    Quand la préparation démarre
    Alors les sections du détail sont "Téléchargés pour le réveil (1)", "Recherche en cours (1)"
    Et le détail indique "1 téléchargé pour le prochain réveil"

  Scénario: Les titres déjà entendus sont à part : ils seront remplacés
    Soit une playlist Spotify avec "Bloom" téléchargé, "Holocene" déjà joué et "Riptide" retrouvé
    Alors les sections du détail sont "Téléchargés pour le réveil (1)", "Déjà joués, bientôt remplacés (1)", "Retrouvés sur YouTube Music (1 autre)"
    Et le détail indique "2 téléchargés pour le prochain réveil"

  Scénario: Une playlist YouTube Music montre ses titres téléchargés
    Soit une playlist YouTube Music de 62 titres avec "Bloom" téléchargé, "Holocene" téléchargé et "Riptide" déjà joué
    Alors les sections du détail sont "Téléchargés pour le réveil (2)", "Déjà joués, bientôt remplacés (1)"
    Et le détail indique "3 téléchargés pour le prochain réveil"
    Et le détail indique "Playlist de 62 titres sur YouTube Music"

  Scénario: Une playlist YouTube Music jamais lue en entier ne dit pas sa taille
    Soit une playlist YouTube Music de 0 titres avec "Bloom" téléchargé
    Alors le détail indique seulement "1 téléchargé pour le prochain réveil"

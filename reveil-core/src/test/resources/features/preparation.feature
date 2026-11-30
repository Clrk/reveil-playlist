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
    Et le détail indique "Téléchargement pour le réveil : 3 sur 5"

  # Le détail tient en deux blocs : ce qui est sur le téléphone pour le réveil, et le reste de la playlist.

  Scénario: Les titres sur le téléphone d'abord, le reste de la playlist ensuite
    Soit une playlist Spotify avec "Bloom" téléchargé, "Holocene" téléchargé, "Riptide" retrouvé et "Inconnu" introuvable
    Alors le détail indique "2 titres sur le téléphone, 3 retrouvés sur 4"
    Et le bloc du téléphone est "Sur le téléphone pour le réveil (2)" avec "Bloom, Holocene"
    Et le bloc du reste est "Le reste de la playlist (2)" avec "Riptide, Inconnu (introuvable)"
    Et le reste se résume par "1 titre retrouvé sur YouTube Music, 1 introuvable."

  Scénario: Un titre déjà entendu reste sur le téléphone jusqu'à son remplacement
    Soit une playlist Spotify avec "Holocene" déjà joué, "Bloom" téléchargé et "Riptide" retrouvé
    Alors le bloc du téléphone est "Sur le téléphone pour le réveil (2)" avec "Bloom, Holocene (déjà joué)"
    Et le reste se résume par "1 titre retrouvé sur YouTube Music."

  Scénario: Rien n'est encore téléchargé
    Soit une playlist Spotify avec "Riptide" retrouvé, "Bloom" retrouvé et "Skinny Love" pas encore recherché
    Alors le détail indique "Téléchargement la veille du réveil, 2 retrouvés sur 3"
    Et il n'y a pas de bloc du téléphone
    Et le bloc du reste est "Le reste de la playlist (3)" avec "Riptide, Bloom, Skinny Love (à rechercher)"
    Et le reste se résume par "2 titres retrouvés sur YouTube Music, 1 pas encore recherché."

  Scénario: Pendant la préparation, les titres restants sont en cours de recherche
    Soit une playlist Spotify avec "Riptide" téléchargé, "Skinny Love" pas encore recherché et "Flume" pas encore recherché
    Quand la préparation démarre
    Alors le reste se résume par "2 en cours de recherche."

  Scénario: Une playlist YouTube Music montre ses titres sur le téléphone
    Soit une playlist YouTube Music de 62 titres avec "Bloom" téléchargé, "Holocene" téléchargé et "Riptide" déjà joué
    Alors le détail indique "3 titres sur le téléphone, playlist de 62 titres"
    Et le bloc du téléphone est "Sur le téléphone pour le réveil (3)" avec "Bloom, Holocene, Riptide (déjà joué)"
    Et il n'y a pas de bloc du reste

  Scénario: Une playlist YouTube Music jamais lue en entier ne dit pas sa taille
    Soit une playlist YouTube Music de 0 titres avec "Bloom" téléchargé
    Alors le détail indique "1 titre sur le téléphone"

  Scénario: Une playlist YouTube Music qui se prépare garde sa ligne tant que rien ne se télécharge
    Soit une playlist YouTube Music de 62 titres avec "Bloom" téléchargé
    Quand la préparation démarre
    Alors le détail indique "1 titre sur le téléphone, playlist de 62 titres"

  Scénario: Une playlist YouTube Music suit son téléchargement
    Soit une playlist YouTube Music de 62 titres avec "Bloom" téléchargé
    Quand la préparation télécharge, 2 titres sur 5
    Alors le détail indique "Téléchargement pour le réveil : 2 sur 5"

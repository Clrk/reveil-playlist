# language: fr
Fonctionnalité: Choisir une playlist
  # « Mes playlists » lit deux bibliothèques, YouTube Music et Spotify, pendant que l'écran reste utilisable.
  # Une réponse qui arrive tard ne défait jamais ce qui a été touché entre-temps.

  Scénario: Toucher « Spotify » pendant le chargement tient à l'arrivée des playlists
    Soit les deux bibliothèques en cours de chargement
    Quand je touche « Spotify »
    Et la bibliothèque YouTube Music arrive avec 3 playlists
    Et la bibliothèque Spotify arrive avec 5 playlists
    Alors la bibliothèque affichée est celle de Spotify, avec 5 playlists

  Scénario: Par défaut, la bibliothèque affichée est celle de YouTube Music
    Soit les deux bibliothèques en cours de chargement
    Quand la bibliothèque YouTube Music arrive avec 3 playlists
    Alors la bibliothèque affichée est celle de YouTube Music, avec 3 playlists

  Scénario: Passer à « Rechercher » pendant le chargement tient à l'arrivée des playlists
    Soit les deux bibliothèques en cours de chargement
    Quand je passe à l'onglet « Rechercher »
    Et la bibliothèque Spotify arrive avec 5 playlists
    Alors l'onglet affiché est « Rechercher »

  Scénario: Le résultat d'une recherche garde le texte tapé et le service choisi
    Soit les deux bibliothèques en cours de chargement
    Quand je touche « Spotify »
    Et je tape "matin"
    Et la recherche démarre
    Alors la recherche est en cours
    Quand la recherche ne trouve rien
    Alors la recherche est finie
    Et le texte cherché est "matin"
    Et le service choisi est « Spotify »

  Scénario: Se connecter recharge la bibliothèque du service choisi
    Soit aucun compte connecté
    Quand je touche « Spotify »
    Et la bibliothèque du service choisi se recharge
    Alors la bibliothèque Spotify est en cours de chargement
    Et la bibliothèque YouTube Music n'est pas connectée

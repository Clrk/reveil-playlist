# language: fr
Fonctionnalité: Titres des morceaux gardés sur le téléphone
  # Le soir, les morceaux déjà gardés prennent le titre et l'album lus dans la playlist.
  # Une lecture sans compte (moins précise) n'efface pas l'artiste ni l'album déjà connus.

  Scénario: Un morceau gardé prend l'artiste et l'album lus avec le compte
    Soit le téléphone garde "Ensemble" sans album
    Quand la playlist donne "Ensemble · Aliocha Schneider" de l'album "Aliocha Schneider (Deluxe)"
    Alors le morceau gardé s'appelle "Ensemble · Aliocha Schneider" de l'album "Aliocha Schneider (Deluxe)"

  Scénario: Une lecture sans compte garde l'artiste et l'album déjà connus
    Soit le téléphone garde "Ensemble · Aliocha Schneider" de l'album "Aliocha Schneider (Deluxe)"
    Quand la playlist donne "Ensemble" sans album
    Alors le morceau gardé s'appelle "Ensemble · Aliocha Schneider" de l'album "Aliocha Schneider (Deluxe)"

  Scénario: Un titre corrigé dans la playlist remplace l'ancien
    Soit le téléphone garde "Ensemble · Aliocha" sans album
    Quand la playlist donne "Ensemble · Aliocha Schneider" sans album
    Alors le morceau gardé s'appelle "Ensemble · Aliocha Schneider" sans album

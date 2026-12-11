# language: fr
Fonctionnalité: Place de la pochette le matin
  # Chaque matin, une des trois places (mur droite, mur gauche, à plat) est choisie au hasard.
  # La place reste fixe pendant toute la sonnerie, et indique comment les ombres de pluie tombent dessus.

  Scénario: La même sonnerie garde toujours la même place
    Quand le réveil démarre à l'instant "1700000000000"
    Et on demande à nouveau la place pour l'instant "1700000000000"
    Alors les deux places sont identiques

  Scénario: Sur plusieurs matins, les trois places apparaissent
    Quand on simule "30" matins différents
    Alors les trois places ont été choisies

  Scénario: Un instant négatif choisit aussi une place valide
    Quand le réveil démarre à l'instant "-42"
    Alors une place valide est choisie

  Scénario: La pochette sur le mur de gauche est dans l'ombre
    Quand la pochette est posée sur "mur-gauche"
    Alors elle ne reçoit pas d'ombres de gouttes

  Scénario: La pochette sur le mur de droite reçoit des ombres verticales
    Quand la pochette est posée sur "mur-droite"
    Alors elle reçoit des ombres de gouttes "verticales"

  Scénario: La pochette à plat reçoit des ombres horizontales
    Quand la pochette est posée sur "a-plat"
    Alors elle reçoit des ombres de gouttes "horizontales"

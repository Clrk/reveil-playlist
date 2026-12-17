# language: fr
Fonctionnalité: Écrire les nouveautés en facile à lire
  # Chaque version dit ce qui change en phrases courtes, au vouvoiement, sans mot technique.
  # Une phrase mal écrite fait échouer les tests : la version ne peut pas sortir.

  Scénario: Une phrase courte et simple est acceptée
    Soit la phrase "Les playlists se préparent plus vite."
    Alors elle est acceptée

  Scénario: Une phrase trop longue est refusée
    Soit la phrase "Les playlists se préparent bien plus vite qu'avant, même avec beaucoup de titres."
    Alors elle est refusée : "trop longue (81 caractères, 60 au plus)"

  Scénario: Une phrase commence par une majuscule
    Soit la phrase "les playlists se préparent plus vite."
    Alors elle est refusée : "commencez par une majuscule"

  Scénario: Une phrase finit par un point
    Soit la phrase "Les playlists se préparent plus vite"
    Alors elle est refusée : "finissez par un point"

  Scénario: Pas de tiret long
    Soit la phrase "Le réveil — enfin — sonne fort."
    Alors elle est refusée : "pas de tiret long"

  Scénario: Les textes vouvoient
    Soit la phrase "Tu peux choisir ta ville."
    Alors elle est refusée : "vouvoyez : « tu » devient « vous »"

  Scénario: Un mot technique est refusé, avec une autre façon de le dire
    Soit la phrase "Le cache est vidé plus souvent."
    Alors elle est refusée : "mot technique « cache » : dites « gardé sur le téléphone »"

  Scénario: Une panne se dit simplement
    Soit la phrase "Corrige un crash au réveil."
    Alors elle est refusée : "mot technique « crash » : dites « l'app se fermait »"

  Scénario: Le service de musique n'est pas mis en avant
    Soit la phrase "YouTube marche de nouveau."
    Alors elle est refusée : "ne nommez pas YouTube"

  Scénario: Une rubrique a cinq phrases au plus
    Soit la version "1.0" qui apporte 6 phrases
    Alors le fichier est refusé : "Version 1.0 : 5 phrases au plus par rubrique"

  Scénario: Une version sans phrase est refusée
    Soit le fichier "Version 1.0 / Nouveau"
    Alors le fichier est refusé : "Version 1.0 : aucune phrase"

  Scénario: Une phrase hors rubrique est refusée
    Soit le fichier "Version 1.0 / Le réveil sonne."
    Alors le fichier est refusé : "Ligne 2 : mettez la phrase sous « Nouveau » ou « Corrigé »"

  Scénario: Une rubrique hors version est refusée
    Soit le fichier "Nouveau / Le réveil sonne."
    Alors le fichier est refusé : "Ligne 1 : mettez « Version x.y.z » avant la rubrique"

  Scénario: Une version écrite deux fois est refusée
    Soit le fichier "Version 1.0 / Nouveau / Le réveil sonne. / Version 1.0 / Corrigé / Le réveil sonne."
    Alors le fichier est refusé : "Version 1.0 : écrite deux fois"

  Scénario: Une phrase refusée donne sa ligne
    Soit le fichier "Version 1.0 / Nouveau / le réveil sonne."
    Alors le fichier est refusé : "Ligne 3 : commencez par une majuscule"

  # Le vrai fichier de l'app, lu tel qu'il partira dans la prochaine version.

  Scénario: Le fichier des nouveautés de l'app respecte ces règles
    Alors le fichier des nouveautés de l'app est accepté

  Scénario: La version de l'app a ses nouveautés
    Alors la version de l'app a ses nouveautés

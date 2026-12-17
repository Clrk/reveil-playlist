# language: fr
Fonctionnalité: Ce qui change avec une nouvelle version
  # Après une mise à jour, un panneau dit ce qui est nouveau et ce qui est corrigé.
  # Les textes viennent d'un fichier écrit à la main, version par version.

  Contexte:
    Soit la version "0.9.24" apporte "Le panneau dit ce qui change."
    Et la version "0.9.24" corrige "La pochette montre le bon artiste."
    Et la version "0.9.23" apporte "Le nom de l'album est écrit sur la pochette."
    Et la version "0.9.22" corrige "La notification ouvre bien le réveil."

  Scénario: Après une mise à jour, le panneau montre la nouvelle version
    Soit la version installée "0.9.24"
    Et le panneau déjà vu pour la version "0.9.23"
    Alors le panneau a pour titre "Version 0.9.24"
    Et il dit en nouveau "Le panneau dit ce qui change."
    Et il dit en corrigé "La pochette montre le bon artiste."

  Scénario: Des versions sautées s'ajoutent, la plus récente d'abord
    Soit la version installée "0.9.24"
    Et le panneau déjà vu pour la version "0.9.21"
    Alors il dit en nouveau "Le panneau dit ce qui change. | Le nom de l'album est écrit sur la pochette."
    Et il dit en corrigé "La pochette montre le bon artiste. | La notification ouvre bien le réveil."

  Scénario: Le panneau ne revient pas une fois vu
    Soit la version installée "0.9.24"
    Et le panneau déjà vu pour la version "0.9.24"
    Alors aucun panneau ne s'affiche

  Scénario: Une première installation ne montre pas de panneau
    Soit la version installée "0.9.24"
    Et une première installation
    Alors aucun panneau ne s'affiche

  Scénario: Le premier panneau vu montre seulement la version installée
    Soit la version installée "0.9.24"
    Et un panneau jamais vu après une mise à jour
    Alors il dit en nouveau "Le panneau dit ce qui change."

  Scénario: Une version sans nouveautés écrites ne montre pas de panneau
    Soit la version installée "0.9.25"
    Et le panneau déjà vu pour la version "0.9.24"
    Alors aucun panneau ne s'affiche

  Scénario: Les versions plus récentes que celle installée ne s'affichent pas
    Soit la version installée "0.9.23"
    Et le panneau déjà vu pour la version "0.9.22"
    Alors il dit en nouveau "Le nom de l'album est écrit sur la pochette."
    Et il ne dit rien en corrigé


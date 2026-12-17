# language: fr
Fonctionnalité: La main sur le disque change la vitesse de la musique
  # Comme sur une vraie platine : un doigt posé sur le disque le freine et la musique
  # ralentit en devenant grave ; un coup de doigt le lance et la musique accélère en
  # devenant aiguë. Quand on lâche, le moteur ramène le disque à 33 tours en douceur.

  Scénario: Sans y toucher, le disque tourne à 33 tours et la musique est normale
    Soit un disque qui tourne à 33 tours
    Quand personne ne touche le disque pendant "1000" ms
    Alors le disque tourne à 33 tours
    Et la musique joue à sa vitesse normale

  Scénario: Un doigt qui vient de se poser freine le disque sans l'arrêter d'un coup
    Soit un disque qui tourne à 33 tours
    Quand un doigt tient le disque sans bouger pendant "50" ms
    Alors le disque tourne moins vite que 33 tours
    Et le disque tourne encore
    Et la musique est plus lente et plus grave

  Scénario: Un doigt qui reste posé arrête presque le disque
    Soit un disque qui tourne à 33 tours
    Quand un doigt tient le disque sans bouger pendant "1000" ms
    Alors le disque est presque arrêté
    Et la musique joue au plus lent

  Scénario: Un coup de doigt dans le sens du disque le lance plus vite
    Soit un disque qui tourne à 33 tours
    Quand un doigt pousse le disque à "60" tours par minute pendant "300" ms
    Alors le disque tourne plus vite que 33 tours
    Et la musique est plus rapide et plus aiguë

  Scénario: Un coup de doigt très fort ne dépasse pas la vitesse la plus rapide
    Soit un disque qui tourne à 33 tours
    Quand un doigt pousse le disque à "900" tours par minute pendant "1000" ms
    Alors la musique joue au plus vite

  Scénario: Un coup de doigt à contresens fait reculer le disque, mais la musique ne joue jamais à l'envers
    Soit un disque qui tourne à 33 tours
    Quand un doigt pousse le disque à "-33" tours par minute pendant "1000" ms
    Alors le disque tourne à l'envers
    Et la musique joue au plus lent

  Scénario: Lâché après un frein, le disque repart en douceur
    Soit un disque qui tourne à 33 tours
    Et un doigt tient le disque sans bouger pendant "1000" ms
    Quand personne ne touche le disque pendant "300" ms
    Alors le disque tourne moins vite que 33 tours
    Et le disque tourne encore

  Scénario: Lâché après un coup de doigt, le disque ralentit en douceur
    Soit un disque qui tourne à 33 tours
    Et un doigt pousse le disque à "60" tours par minute pendant "1000" ms
    Quand personne ne touche le disque pendant "300" ms
    Alors le disque tourne plus vite que 33 tours

  Scénario: Quelques secondes après le lâcher, tout est revenu à la normale
    Soit un disque qui tourne à 33 tours
    Et un doigt tient le disque sans bouger pendant "1000" ms
    Quand personne ne touche le disque pendant "6000" ms
    Alors le disque tourne à 33 tours
    Et la musique joue à sa vitesse normale

  Scénario: Le disque est vu de biais, le doigt est quand même bien repéré
    Soit un disque de rayon "100" vu de biais, deux fois moins haut que large, centré en "300" "600"
    Alors le point "400" "600" est sur le disque, à "0" degrés
    Et le point "300" "640" est sur le disque, à "90" degrés
    Et le point "220" "600" est sur le disque, à "180" degrés
    Et le point "300" "560" est sur le disque, à "270" degrés
    Et le point "300" "660" n'est pas sur le disque

  Scénario: Le doigt qui passe par le haut du disque ne fait pas faire un tour complet
    Alors passer de "350" à "10" degrés fait tourner de "20" degrés
    Et passer de "10" à "350" degrés fait tourner de "-20" degrés
    Et passer de "90" à "120" degrés fait tourner de "30" degrés

  Scénario: Le disque s'enfonce un peu sous le doigt, et penche vers lui
    Soit un disque de rayon "100" vu de biais, deux fois moins haut que large, centré en "300" "600"
    Alors appuyé en "300" "600" le disque s'enfonce sans pencher
    Et appuyé en "400" "600" le disque penche à droite
    Et appuyé en "200" "600" le disque penche à gauche
    Et appuyé en "300" "650" le disque s'enfonce plus qu'au centre

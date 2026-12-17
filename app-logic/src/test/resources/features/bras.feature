# language: fr
Fonctionnalité: Le bras de la platine se relève quand la sonnerie se termine
  # Une fois l'arrêt ou le snooze confirmé, le bras se soulève du disque et revient sur son
  # support, comme on le ferait à la main. Tant que la musique joue, il reste posé.

  Scénario: Pendant la sonnerie le bras est posé sur le disque
    Quand le retour du bras en est à "0" %
    Alors le bras est posé
    Et le bras est au-dessus du disque

  Scénario: Au début de son retour, le bras se soulève avant de bouger
    Quand le retour du bras en est à "25" %
    Alors le bras est soulevé
    Et le bras est au-dessus du disque

  Scénario: À mi-course le bras soulevé part vers son support
    Quand le retour du bras en est à "60" %
    Alors le bras est soulevé
    Et le bras est entre le disque et son support

  Scénario: Au bout de son retour le bras est reposé sur son support
    Quand le retour du bras en est à "100" %
    Alors le bras est posé
    Et le bras est sur son support

  Scénario: Quand la sonnerie commence, le bras attend sur son support et le disque est arrêté
    Quand la sonnerie dure depuis "0" ms
    Alors le bras est posé
    Et le bras est sur son support
    Et le disque est à l'arrêt

  Scénario: Le bras se soulève et part vers le disque
    Quand la sonnerie dure depuis "1000" ms
    Alors le bras est soulevé
    Et le bras est entre le disque et son support
    Et le disque est à l'arrêt

  Scénario: Une fois le bras posé, le disque se met à tourner doucement
    Quand la sonnerie dure depuis "2800" ms
    Alors le bras est posé
    Et le bras est au-dessus du disque
    Et le disque accélère

  Scénario: Ensuite le disque tourne à 33 tours
    Quand la sonnerie dure depuis "5000" ms
    Alors le disque tourne à "33" tours par minute

  Scénario: Le bras ondule très légèrement avec le disque, un peu voilé
    Quand le disque tourne à pleine vitesse
    Alors le bras monte et descend d'au plus "1" pixel à chaque tour

  Scénario: Disque arrêté, le bras ne bouge pas
    Quand le disque est arrêté
    Alors le bras ne monte ni ne descend

  Scénario: La musique prête tôt attend que le bras ait fini son chemin
    Alors une musique prête à "300" ms démarre "1700" ms plus tard
    Et une musique prête à "5000" ms démarre "700" ms plus tard

  Scénario: Tant que la musique n'est pas prête, le bras attend soulevé au-dessus du disque
    Quand la sonnerie dure depuis "4000" ms et la musique n'est pas prête
    Alors le bras est soulevé
    Et le bras est au-dessus du disque
    Et le disque est à l'arrêt
    Et l'aiguille ne touche pas le disque

  Scénario: L'aiguille touche le disque à l'instant où la musique démarre
    Quand la sonnerie dure depuis "5700" ms et la musique démarre à "5700" ms
    Alors le bras est posé
    Et le bras est au-dessus du disque
    Et l'aiguille touche le disque

  Scénario: Juste avant, le bras descend encore
    Quand la sonnerie dure depuis "5400" ms et la musique démarre à "5700" ms
    Alors l'aiguille ne touche pas le disque
    Et le disque est à l'arrêt

  Scénario: Le disque se met à tourner une fois l'aiguille posée, même en retard
    Quand la sonnerie dure depuis "6500" ms et la musique démarre à "5700" ms
    Alors le disque accélère

  Scénario: Une musique prête tout de suite ne change rien au départ habituel
    Quand la sonnerie dure depuis "1000" ms et la musique démarre à "2000" ms
    Alors le bras est soulevé
    Et le bras est entre le disque et son support

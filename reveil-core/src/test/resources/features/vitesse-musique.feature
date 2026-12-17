# language: fr
Fonctionnalité: La vitesse de la musique demandée par l'écran reste sans danger
  # L'écran de sonnerie peut ralentir ou accélérer la musique (la main sur le disque).
  # Le réveil doit sonner quoi qu'il arrive : une demande folle est ramenée à ce que le
  # lecteur accepte, et si l'écran ne donne plus de nouvelles, la musique reprend sa vitesse.

  Scénario: Sans demande, on ne touche pas à la musique
    Alors la vitesse de la musique ne change pas

  Scénario: L'écran demande de ralentir
    Quand l'écran demande la vitesse "50" %
    Alors la musique passe à "50" %

  Scénario: La même demande n'est pas renvoyée au lecteur
    Soit l'écran demande la vitesse "50" %
    Et la musique passe à "50" %
    Quand l'écran demande la vitesse "50" %
    Alors la vitesse de la musique ne change pas

  Scénario: Un changement trop petit pour s'entendre n'est pas envoyé au lecteur
    Soit l'écran demande la vitesse "50" %
    Et la musique passe à "50" %
    Quand l'écran demande la vitesse "51" %
    Alors la vitesse de la musique ne change pas

  Scénario: Le retour à la vitesse normale est toujours envoyé, même tout petit
    Soit l'écran demande la vitesse "50" %
    Et la musique passe à "50" %
    Et l'écran demande la vitesse "99" %
    Et la musique passe à "99" %
    Quand l'écran demande la vitesse "100" %
    Alors la musique passe à "100" %

  Scénario: Si l'écran ne donne plus de nouvelles, la musique reprend sa vitesse normale
    Soit l'écran demande la vitesse "50" %
    Et la musique passe à "50" %
    Quand l'écran ne dit plus rien pendant "1000" ms
    Alors la musique passe à "100" %

  Scénario: Tant que l'écran donne des nouvelles, la vitesse demandée est gardée
    Soit l'écran demande la vitesse "50" %
    Et la musique passe à "50" %
    Quand l'écran ne dit plus rien pendant "100" ms
    Alors la vitesse de la musique ne change pas

  Scénario: Une vitesse trop lente est ramenée à la plus lente que le lecteur accepte
    Quand l'écran demande la vitesse "0" %
    Alors la musique passe à "10" %

  Scénario: Une vitesse trop rapide est ramenée à la plus rapide que le lecteur accepte
    Quand l'écran demande la vitesse "5000" %
    Alors la musique passe à "800" %

  Scénario: Une demande qui n'est pas un nombre laisse la musique à sa vitesse normale
    Quand l'écran demande une vitesse qui n'est pas un nombre
    Alors la vitesse de la musique ne change pas

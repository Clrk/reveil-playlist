# language: fr
Fonctionnalité: La sonnerie se termine comme un disque qu'on arrête
  # Arrêter ou snooze : le bras se lève tout de suite, la musique se coupe, le disque ralentit.
  # Après un arrêt, le jour continue de se lever : « Bonjour », la météo en grand à la place de
  # l'heure, « Bonne journée », puis l'écran se ferme. Après un snooze, la pièce se rendort : le
  # soleil se recouche, et l'heure du prochain réveil prend la place de l'heure.

  Scénario: La pastille s'arme près du bout, et seule une pastille armée arrête le réveil
    Alors une pastille poussée à "84" % n'est pas armée
    Et une pastille poussée à "85" % est armée
    Et une pastille poussée à "100" % est armée

  Scénario: Ramenée en arrière, la pastille se désarme
    Alors une pastille armée ramenée à "80" % reste armée
    Et une pastille armée ramenée à "74" % n'est plus armée

  Scénario: À l'instant où l'arrêt est confirmé, rien n'a encore bougé
    Quand le réveil est arrêté depuis "0" ms
    Alors les boutons sont visibles
    Et la date et la météo sont visibles
    Et le bras est posé sur le disque
    Et le disque tourne à "100" % de sa vitesse
    Et l'heure est entièrement visible

  Scénario: Après l'arrêt, le bras se lève et le disque ralentit
    Quand le réveil est arrêté depuis "400" ms
    Alors les boutons ont disparu
    Et la date et la météo ont disparu
    Et le bras est soulevé
    Et le disque tourne moins vite

  Scénario: Puis le bras est sur son support, le disque ne tourne plus et l'heure descend
    Quand le réveil est arrêté depuis "1300" ms
    Alors le bras est reposé sur son support
    Et le disque est arrêté
    Et l'heure descend
    Et il fait toujours jour

  Scénario: Le bonjour apparaît sous l'heure pendant que le jour finit de se lever
    Quand le réveil est arrêté depuis "2600" ms
    Alors l'heure est à sa place d'au revoir
    Et les mots d'au revoir sont affichés
    Et le jour finit de se lever
    Et l'heure est entièrement visible

  Scénario: La météo en grand prend la place de l'heure
    Quand le réveil est arrêté depuis "4500" ms
    Alors la météo en grand est affichée
    Et l'heure a disparu
    Et il fait grand jour
    Et le bonjour n'est pas encore un souhait

  Scénario: Le souhait de bonne journée prend la place de la météo
    Quand le réveil est arrêté depuis "7200" ms
    Alors le bonjour est devenu un souhait
    Et la météo en grand a disparu
    Et l'écran n'est pas encore noir

  Scénario: À la fin de l'arrêt l'écran est noir
    Quand le réveil est arrêté depuis "9000" ms
    Alors l'écran est noir
    Et l'arrêt est terminé

  Scénario: Sans météo, le bonjour devient tout de suite un souhait
    Quand le réveil sans météo est arrêté depuis "3500" ms
    Alors la météo en grand n'est pas affichée
    Et le bonjour devient un souhait

  Scénario: Sans météo, l'arrêt se termine plus tôt
    Quand le réveil sans météo est arrêté depuis "6000" ms
    Alors l'écran est noir
    Et l'arrêt est terminé

  Scénario: Bonjour le jour, bonsoir le soir
    Alors à "7" h on lit "Bonjour" puis "Bonne journée"
    Et à "5" h on lit "Bonjour" puis "Bonne journée"
    Et à "17" h on lit "Bonjour" puis "Bonne journée"
    Et à "18" h on lit "Bonsoir" puis "Bonne soirée"
    Et à "4" h on lit "Bonsoir" puis "Bonne soirée"

  Scénario: Au début du snooze, le bras se lève tout de suite et le disque ralentit
    Quand le snooze est demandé depuis "400" ms
    Alors les boutons ont disparu
    Et la date et la météo ont disparu
    Et le bras est soulevé
    Et le disque tourne moins vite

  Scénario: Ensuite le disque s'arrête, le soleil se recouche et l'heure descend
    Quand le snooze est demandé depuis "1600" ms
    Alors le disque est arrêté
    Et le soleil se recouche
    Et l'heure descend
    Et l'heure du prochain réveil a remplacé l'heure

  Scénario: Puis « À tout à l'heure » apparaît dans la pièce rendormie
    Quand le snooze est demandé depuis "3000" ms
    Alors le bras est reposé sur son support
    Et il fait nuit
    Et l'heure est à sa place d'au revoir
    Et les mots d'au revoir sont affichés
    Et l'écran n'est pas encore noir

  Scénario: À la fin du snooze l'écran est noir
    Quand le snooze est demandé depuis "4000" ms
    Alors l'écran est noir
    Et le snooze est terminé

  Scénario: Le soleil se recouche depuis là où il était monté
    Alors à "30" s d'une lumière qui monte en "60" s, sans recul, la lumière est celle de "30000" ms
    Et à "30" s d'une lumière qui monte en "60" s, à moitié recouchée, la lumière est celle de "15000" ms
    Et à "300" s d'une lumière qui monte en "60" s, à moitié recouchée, la lumière est celle de "30000" ms
    Et à "300" s d'une lumière qui monte en "60" s, recouchée, la lumière est celle de "0" ms

  Scénario: Après un arrêt, le soleil finit de monter depuis là où il était
    Alors à "30" s d'une lumière qui monte en "60" s, à moitié levée, la lumière est celle de "45000" ms
    Et à "30" s d'une lumière qui monte en "60" s, levée, la lumière est celle de "60000" ms
    Et à "300" s d'une lumière qui monte en "60" s, levée, la lumière est celle de "60000" ms

# language: fr
Fonctionnalité: Retrouver ses playlists Spotify en se connectant

  Contexte:
    Soit je suis connecté à Spotify

  Scénario: Mes playlists Spotify, avec les titres likés en premier
    Soit ma bibliothèque Spotify contient "Morning Acoustic" de "Thibault" avec 62 titres
    Et elle contient "Discover Weekly" de "Spotify" avec 30 titres
    Et j'ai liké 214 titres
    Quand j'ouvre mes playlists Spotify
    Alors on me propose "Titres likés, Morning Acoustic, Discover Weekly"
    Et "Titres likés" compte 214 titres

  Scénario: Mes propres playlists sont signées « Vous sur Spotify »
    Soit ma bibliothèque Spotify contient "Morning Acoustic" de "Pauline" avec 62 titres
    Et elle contient ma propre playlist "Road trip"
    Quand j'ouvre mes playlists Spotify
    Alors "Road trip" est de "Vous sur Spotify"
    Et "Morning Acoustic" est de "Pauline sur Spotify"

  Scénario: Une grande bibliothèque est lue en entier, page après page
    Soit ma bibliothèque Spotify contient 120 playlists
    Quand j'ouvre mes playlists Spotify
    Alors on me propose 121 playlists

  Scénario: Une playlist privée se lit avec le compte
    Soit ma playlist privée contient "Babydoll" de "Jamie Miller" et "Holocene" de "Bon Iver"
    Quand le réveil lit ma playlist privée
    Alors les titres lus sont "Babydoll · Jamie Miller" puis "Holocene · Bon Iver"

  Scénario: L'album de chaque titre est lu avec le compte, pour la pochette du réveil
    Soit ma playlist privée contient "Holocene" de "Bon Iver" sur l'album "Bon Iver, Bon Iver"
    Quand le réveil lit ma playlist privée
    Alors le titre "Holocene · Bon Iver" est de l'album "Bon Iver, Bon Iver"

  Scénario: Un album sans nom n'empêche pas de lire la playlist
    Soit ma playlist privée contient "Holocene" de "Bon Iver" sur un album sans nom
    Et elle contient "Babydoll" de "Jamie Miller" sur un album au nom vide
    Quand le réveil lit ma playlist privée
    Alors le titre "Holocene · Bon Iver" n'a pas d'album
    Et le titre "Babydoll · Jamie Miller" n'a pas d'album

  Scénario: Une longue playlist est lue page après page
    Soit ma playlist privée contient 130 titres
    Quand le réveil lit ma playlist privée
    Alors 130 titres sont lus

  Scénario: Les titres likés se lisent comme une playlist
    Soit j'ai liké "Bloom" de "The Paper Kites"
    Quand le réveil lit mes titres likés
    Alors les titres lus sont "Bloom · The Paper Kites"

  Scénario: Les épisodes, et les titres retirés de Spotify, sont ignorés
    Soit ma playlist privée contient "Babydoll" de "Jamie Miller", un épisode et un titre retiré
    Quand le réveil lit ma playlist privée
    Alors les titres lus sont "Babydoll · Jamie Miller"

  Scénario: « Vos épisodes » n'est pas proposé, ni les artistes ou albums suivis
    Soit ma bibliothèque Spotify contient "Morning Acoustic" de "Thibault" avec 62 titres
    Et elle contient aussi mes épisodes, un artiste et un album
    Quand j'ouvre mes playlists Spotify
    Alors on me propose "Titres likés, Morning Acoustic"

  Scénario: Si Spotify ne reconnaît plus ma session, on me dit de me reconnecter
    Soit Spotify ne reconnaît plus ma session
    Quand j'ouvre mes playlists Spotify
    Alors on me dit "Spotify ne reconnaît plus votre session, reconnectez-vous"

  Scénario: Si le compte ne répond plus, une playlist publique se lit encore par sa page
    Soit la connexion à Spotify ne marche plus
    Et la page publique de la playlist contient "Holocene" de "Bon Iver"
    Quand le réveil lit la playlist publique
    Alors les titres lus sont "Holocene · Bon Iver"

  Scénario: Sans connexion, une playlist publique se lit par sa page
    Soit je ne suis pas connecté à Spotify
    Et la page publique de la playlist contient "Holocene" de "Bon Iver"
    Quand le réveil lit la playlist publique
    Alors les titres lus sont "Holocene · Bon Iver"

# Réutiliser les modules de reveil-playlist

reveil-playlist reste une app de réveil pour téléphone. Ses modules peuvent servir à une autre app, comme le Bonjour (réveil-enceinte sous Android 7). Rien n'est publié : on les prend par submodule git et `includeBuild`.

## Les modules

| Module | Type | Ce qu'il contient |
| --- | --- | --- |
| `reveil-core` | Kotlin pur | Alarmes, récurrence, planification, snooze, playlist, file de lecture, règles de préchargement, santé de la source. Ni Android, ni NewPipe. |
| `reveil-youtube` | Kotlin pur | NewPipeExtractor derrière les ports de `reveil-core`, `YouTubeHealth`. |
| `reveil-ring` | Bibliothèque Android | `RingService`, `RingMusic`, receivers, `VolumeFader`, préchargement du soir, cache des morceaux. |
| `app-logic` | Kotlin pur | Logique d'affichage propre au téléphone (platine, lumière, pluie, météo, mises à jour). Pas fait pour être réutilisé. |
| `app` | Application | L'app reveil-playlist. |

Tous les modules ont le groupe `fr.clrk.reveil`.

## Brancher les modules dans une autre app

```sh
git submodule add https://github.com/Clrk/reveil-playlist reveil
git -C reveil checkout <commit épinglé>
```

```kotlin
// settings.gradle.kts de l'app hôte
includeBuild("reveil")

// build.gradle.kts du module de l'app hôte
dependencies {
    implementation("fr.clrk.reveil:reveil-core")
    implementation("fr.clrk.reveil:reveil-youtube")
    implementation("fr.clrk.reveil:reveil-ring")
}
```

Gradle remplace ces coordonnées par les modules du submodule. L'app hôte ajoute aussi `maven("https://jitpack.io")` à ses dépôts (NewPipeExtractor vient de JitPack) et compile avec Kotlin 2.4 ou plus récent : NewPipeExtractor v0.27.2 est compilé avec Kotlin 2.5, illisible pour un compilateur plus ancien.

### YouTube : donner son propre client HTTP

`reveil-youtube` ne crée jamais de client HTTP. L'hôte lui donne le sien, avec ses certificats racines et ses délais :

```kotlin
YouTube.init(monClientOkHttp)
YouTubeHealth.init(monStockage) // HealthStore : garde le nombre de pages illisibles de suite
```

### « Mets tel morceau » : recherche et résolution à la demande

`reveil-core` définit le port `MusicSource` : la lecture d'une playlist (`PlaylistSource`), la recherche d'un titre en texte libre (`TrackSearch`) et la résolution d'un morceau en flux audio (`StreamResolver`). `OnDemand(source).play("la mer trenet")` cherche le titre, saute un morceau illisible (3 essais au plus) et rend `Playable(track, streamUrl)`, `NotFound` ou `Unavailable`.

`reveil-youtube` fournit `YouTubeSource()`. Une autre source (yt-dlp côté serveur) implémente simplement `MusicSource`.

### Échanger des alarmes entre deux apps

`AlarmFormat.encode(alarmes)` écrit `{"format":1,"alarms":[…]}`. `AlarmFormat.decode(texte)` rend `Alarms(…)`, `TooNew(format, known)` quand le message vient d'une version plus récente, ou `Unreadable`. Un champ inconnu est ignoré. Le texte exact de la version 1 est figé par `AlarmFormatContractTest` et les fichiers de `reveil-core/src/test/resources/contracts` : si l'un d'eux doit changer, le format a changé et `AlarmFormat.VERSION` monte.

### Sonnerie : implémenter `RingHost`

L'`Application` de l'hôte implémente `fr.clrk.reveil.alarm.RingHost` : les alarmes (`AlarmService`), la source des playlists, la résolution des morceaux en flux, le client qui télécharge les morceaux, l'écran de sonnerie, l'écran d'accueil, l'icône des notifications, et un `RingDisplay` qui suit la sonnerie pour l'écran.

L'hôte crée les canaux de notification avec `RingChannels.create(context, nomSonnerie, nomRappel)`. Le service, les receivers et leurs permissions arrivent par le manifeste de `reveil-ring`.

### Sonnerie de secours

La chaîne de secours joue la sonnerie d'alarme du téléphone, puis l'alarme système si le lecteur échoue. Un appareil qui n'est pas un téléphone fournit sa propre sonnerie, par exemple un fichier `res/raw` de son APK :

```kotlin
override val fallbackSound = Uri.parse("android.resource://$packageName/${R.raw.sonnerie}")
```

Elle remplace alors les deux sons du téléphone : d'abord jouée par le lecteur, puis par `MediaPlayer` en boucle si le lecteur a échoué.

### Bibliothèque locale

Par défaut, `RingHost.library` vaut `LibraryRules()` : 15 morceaux renouvelés chaque soir, comme le téléphone. Un hôte peut garder plus de morceaux, plus longtemps, dans une taille maximale :

```kotlin
override val library = LibraryRules(tracks = 80, keepFor = Duration.ofDays(28), maxBytes = 2_000_000_000)
```

Un morceau plus ancien que `keepFor` est remplacé seulement quand un nouveau est arrivé, comme un morceau déjà entendu. Au-delà de `maxBytes`, les plus anciens morceaux partent après le téléchargement du soir.

## Réponses pour le projet Bonjour V2

### Pourquoi minSdk 28 ?

Aucune raison n'est écrite : `minSdk = 28` est là depuis le premier commit (15 novembre 2026), sans explication. Un essai avec `minSdk = 24` (lint, 22 novembre 2026) montre ce qui casse en dessous :

| API | Ce qui casse | Où |
| --- | --- | --- |
| 28 | `Ringtone.setLooping` : la toute dernière sonnerie de secours ne boucle plus | `reveil-ring`, `RingService` |
| 27 | `showWhenLocked` et `turnScreenOn` du manifeste sont ignorés : l'écran de sonnerie ne s'allume pas sur l'écran verrouillé | `app`, `RingActivity` |
| 26 | `NotificationChannel` : les canaux de sonnerie et de rappel n'existent pas | `app`, `ReveilApp` |
| 26 | Icône adaptative (`<adaptive-icon>`) : la compilation échoue | `app`, `mipmap-anydpi` |

Le reste passe déjà sous l'API 24 : `ContextCompat.startForegroundService` et `ServiceCompat.startForeground` choisissent la bonne méthode, `java.time` est fourni par `coreLibraryDesugaring` (déjà activé), `setAlarmClock` existe depuis l'API 21 et `setExactAndAllowWhileIdle` depuis l'API 23. Le seul blocage dans `reveil-ring` est donc `Ringtone.setLooping`. `reveil-ring` est en minSdk 24 : sous Android 9, la dernière sonnerie de secours boucle avec `MediaPlayer` au lieu de `Ringtone`, et `RingChannels.create` ne fait rien sous Android 8 (pas de canaux). L'app reveil-playlist reste en minSdk 28.

L'app hôte active `coreLibraryDesugaring` (`com.android.tools:desugar_jdk_libs_nio`) : `reveil-core` utilise `java.time`, et NewPipeExtractor des API Java 8 absentes d'Android 7.

### Quels clients YouTube NewPipeExtractor utilise-t-il, et faut-il un PO token ?

Lu dans NewPipeExtractor v0.27.2, la version actuelle du dépôt :

- **Les flux audio** viennent du client InnerTube **visionOS** (`fetchVisionOsClient`, `getVisionOsPlayerResponse`).
- **Les métadonnées** de la vidéo viennent du client **WEB** (`getWebMetadataPlayerResponse`).
- **La recherche et les playlists** passent par les pages WEB de YouTube et YouTube Music (`WEB`, `WEB_REMIX`).
- **PO token** : NewPipeExtractor propose une interface `PoTokenProvider` (`getWebClientPoToken`), facultative. reveil-playlist n'en fournit pas, et les téléphones lisent pourtant les flux : avec cette version, le client visionOS se passe de PO token. Si YouTube l'exige un jour, le test quotidien `newpipe.yml` échouera et l'hôte devra fournir un `PoTokenProvider` (par exemple via une WebView BotGuard), ou passer par yt-dlp côté serveur.

Compte YouTube Music (facultatif, dans `app`) : requêtes `browse` du client `WEB_REMIX`, signées avec les cookies de l'utilisateur (SAPISIDHASH).

Ces clients changent à chaque version de NewPipeExtractor : relire cette section à chaque montée de version.

### Les écrans d'édition d'alarme s'extraient-ils en module d'interface ?

Mieux vaut les réécrire dans le compagnon, en réutilisant `reveil-core`. Les écrans d'édition (`AlarmEditor`, `NewAlarmFlow`, `PlaylistPicker`) sont liés à l'identité du téléphone : palette de nuit, pochettes qui volent entre les écrans (`Flight`), apparitions en cascade (`Reveal`), métaphore du vinyle. Ils lisent aussi des données propres au téléphone : le cache des morceaux, le compte YouTube Music par WebView, la ville de la météo.

Ce qui se réutilise tel quel vient de `reveil-core` : le modèle `Alarm`, `Recurrence` et ses raccourcis, `AlarmService` (créer, modifier, sauter, snooze), `NextTrigger`, les textes de `WakeInfo` (« Réveil dans 8 h 12 min »), `PlaylistLink` et `PlaylistFinder` pour la recherche. Le sélecteur d'heure `TimeWheel` (65 lignes de Compose) peut être copié s'il plaît.

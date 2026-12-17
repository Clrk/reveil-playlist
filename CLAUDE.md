# Consignes pour Claude Code

Lire d'abord [CONTRIBUTING.md](CONTRIBUTING.md) : architecture, BDD en `.feature` français, couverture ≥ 95 %, detekt, captures Paparazzi, commande `./gradlew gate :app:verifyPaparazziDebug`. Ce fichier ne le répète pas, il ajoute seulement ce qui manque.

Appliquer aussi la skill `normes-code-thibault` (`.claude/skills/`). Si elle et CONTRIBUTING diffèrent sur un seuil, CONTRIBUTING fait foi (ex. complexité detekt ≤ 6).

## Git et publication

- Ne jamais pousser sans demander à Thibault.
- Ne jamais publier une version depuis une branche : une release ne sort que par fusion d'une PR sur `main` (`release.yml`).
- Ne jamais ajouter la permission `REQUEST_INSTALL_PACKAGES` : Play Protect bloquait l'app. « Installer » une mise à jour ouvre le navigateur.
- Garder le test NewPipe quotidien (`newpipe.yml`). Ne pas le désactiver ni le sauter pour avoir une CI verte.
- Pas de Play Store. Dans les textes publics (README, posts), ne pas mettre YouTube en avant.

## Interface

- Textes de l'app au vouvoiement, jamais de tutoiement.
- Une revue UX peut simplifier les textes, mais ne touche ni aux polices, ni aux couleurs, ni au style visuel.
- « Supprimer » et « Sauter le prochain réveil » restent visibles, jamais cachés dans un menu ⋮.
- Toute proposition ou modification d'écran montre des maquettes ou des captures (avant / après).

## Docs utilisateur

README, guide d'installation (`docs/INSTALLATION.md`) et nouveautés de l'app (`nouveautes.txt`, voir « Écrire les nouveautés » dans CONTRIBUTING) : en FALC (facile à lire et à comprendre), phrases courtes, concis.

# GyroRider Speed

**Un compteur de vitesse GPS pour monoroue électrique, vélo et trottinette.** GyroRider Speed est une application web légère, pensée pour fonctionner sur téléphone et installable sur l’écran d’accueil. Gratuite, sans compte, sans publicité.

<p align="center">
  <a href="https://github.com/bigbadbenqc/GyroRider-Speed/releases/latest"><strong>Télécharger la dernière version</strong></a>
  ·
  <a href="https://github.com/bigbadbenqc/GyroRider-Speed/actions"><strong>Builds Android</strong></a>
</p>

> **État du projet :** préversion publique. Le workflow Android génère un APK de test et crée automatiquement une préversion GitHub lorsqu’un tag `v*` est poussé. Cet APK est signé avec une clé de développement et n’est pas destiné à Google Play.
>
> **Besoin d’un klaxon ?** Il vit dans sa propre application : [**GyroRider Horn**](https://github.com/bigbadbenqc/GyroRider-Horn). GyroRider Speed se concentre sur le compteur.

## Fonctionnalités

- **Compteur GPS** — jauge de 270° qui s’adapte à ta vitesse, en km/h ou en mph.
- **Statistiques de session** — vitesse maximale, moyenne en roulant, distance et durée.
- **Graphique de session** — passe du compteur au graphique avec les onglets ou en glissant l’écran; les statistiques sont colorées pour se repérer d’un coup d’œil.
- **Indicateur de signal GPS** — état du signal et précision en mètres, avec un bouton pour réessayer si la localisation est refusée.
- **Écran allumé** — option pour demander à l’appareil de garder l’écran actif pendant la sortie.
- **Apparence personnalisable** — huit couleurs d’arrière-plan, image personnelle et transparence réglable.
- **Interface bilingue** — français et anglais.
- **Fonctionne hors connexion** — après la première visite, l’application se charge sans réseau.

## Captures de l’application

<img src="docs/maquette/app/speed-main.png" width="200" alt="speed-main"> 
<img src="docs/maquette/app/speed-meter.png" width="200" alt="speed-meter"> 
<img src="docs/maquette/app/speed-alerts.png" width="200" alt="speed-alerts"> 
<img src="docs/maquette/app/speed-appearance.png" width="200" alt="speed-appearance"> 
<img src="docs/maquette/app/speed-info.png" width="200" alt="speed-info"> 

## Télécharger et démarrer

### Android — APK

1. Ouvre la page [Releases / Téléchargements](https://github.com/bigbadbenqc/GyroRider-Speed/releases/latest).
2. Si une version est publiée, télécharge le fichier `GyroRider-Speed.apk` joint à cette version.
3. Ouvre le fichier sur ton téléphone Android et suis les indications du système pour installer l’application.

**Aucune préversion publiée ?** Consulte les [exécutions Android](https://github.com/bigbadbenqc/GyroRider-Speed/actions) : ouvre une exécution réussie et télécharge l’artefact APK. Pour créer une préversion téléchargeable, pousse un tag de version, par exemple `v1.1.0`; le workflow construit l’APK et le joint automatiquement à une préversion GitHub.

### Web — installation sur téléphone

1. Publie le contenu de `dist/` sur un hébergement HTTPS (par exemple GitHub Pages), ou lance `npm run serve` pour l’essayer en local.
2. Ouvre la page dans un navigateur récent et autorise l’accès à la localisation.
3. Dans le menu du navigateur, choisis **Ajouter à l’écran d’accueil**.

Le GPS exige une connexion HTTPS (ou `localhost`) et une autorisation de localisation.

## Utilisation

1. Fixe solidement le téléphone dans un support adapté avant de rouler.
2. Ouvre **Compteur** et accorde la permission de localisation, de préférence « précise ».
3. Attends que l’indicateur affiche « GPS actif »; la vitesse apparaît dès qu’une position fiable est reçue.
4. Choisis ton unité (km/h ou mph) et glisse l’écran pour voir le graphique de la session.
5. Dans **Réglages**, garde « Garder l’écran allumé » activé pendant la sortie.
6. Appuie sur **Réinitialiser** pour repartir de zéro.

## Confidentialité

- Le GPS est utilisé localement pour calculer les mesures de la session; la position n’est ni envoyée ni enregistrée.
- Les préférences (langue, unité, apparence) sont conservées sur l’appareil via le stockage du navigateur.
- Le projet ne nécessite aucun compte ni serveur applicatif.
- Les polices sont chargées depuis Google Fonts, ce qui peut révéler l’adresse IP à ce service.

Voir la [politique de confidentialité](public/privacy-policy.html).

## Sécurité

- Configure GyroRider Speed **à l’arrêt**, avant de partir.
- Ne tiens pas le téléphone et ne manipule pas l’écran pendant que tu roules.
- Utilise un support solide et garde la route sous surveillance.
- Les mesures GPS sont indicatives et peuvent être imprécises à l’intérieur, dans les rues encaissées ou lorsque le signal est faible.

GyroRider Speed est un outil complémentaire et ne remplace pas les instruments de ton véhicule, l’équipement de sécurité ni les règles de circulation applicables.

## Développement

L’application tient dans un seul fichier, `index.html`, sans étape de compilation. Les ressources (icônes, manifeste, service worker) sont dans `public/`.

```bash
npm install              # dépendances Capacitor (Android / iOS)
npm run build            # assemble dist/ à partir de index.html et public/
npm run serve            # essai local
npm run build:android    # build + synchronisation du projet Android
```

Identifiant de l’application : `com.gyroryder.app`. Les projets natifs sont dans `android/` et `ios/`; leurs ressources web (`assets/public`, `App/public`) sont régénérées par `npx cap sync`.

- [Code source](https://github.com/bigbadbenqc/GyroRider-Speed)
- [Signaler un problème](https://github.com/bigbadbenqc/GyroRider-Speed/issues)
- [Releases et notes de version](https://github.com/bigbadbenqc/GyroRider-Speed/releases)
- [Actions / builds](https://github.com/bigbadbenqc/GyroRider-Speed/actions)

## Auteur et licence

Créé au Québec par **Benoît Dumont**. Projet déclaré sous licence Apache 2.0.

---

*GyroRider Speed — la vitesse, la distance et la durée de ta sortie, dans une interface simple conçue pour téléphone.*

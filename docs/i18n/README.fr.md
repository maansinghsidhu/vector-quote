# VectorQuote : Devis CAD & CNC

**VectorQuote** (`com.northfield.vectorquote`) est une application Android commerciale, hors ligne et axée sur la confidentialité pour les ateliers de fabrication, routeurs CNC, lasers CO2/fibre et tables plasma.

## Fonctionnalités principales
- **Canevas CAD accéléré matériellement :** Inspectez les fichiers `.dxf` et `.svg` directement depuis vos e-mails ou le stockage local.
- **Diagnostic des contours :** Détecte automatiquement les boucles ouvertes, supprime les doublons et sépare les calques de coupe, gravure et perçage.
- **Moteur de cinématique trapézoïdale :** Calcule le temps de cycle limité par l'accélération, les temps de perçage et la compensation de kerf.
- **Outils professionnels Pro :** Devis PDF personnalisés avec miniatures vectorielles, export DXF nettoyé, imbrication de tôles et analyse de croquis via Gemini 2.5 Flash.

## Architecture & Build
- **Platfome :** Kotlin natif, Jetpack Compose, Material 3, Room, DataStore et Widgets Glance.
- **SDK cible :** `compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`, JDK 17.

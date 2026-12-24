# AERO Files — iOS / iPadOS

Gestionnaire de fichiers avancé pour iPhone et iPad, direction artistique **Windows Vista Aero revisitée**
(verre dépoli, reflets, vert émeraude / citron / turquoise), en **Swift 6 + SwiftUI natif**.

| Choix validés | |
|---|---|
| Plateforme | iOS / iPadOS uniquement — app universelle iPhone + iPad |
| Version minimale | **iOS 26** — matériau natif *Liquid Glass* (`glassEffect`, `GlassEffectContainer`, `.buttonStyle(.glass)`) |
| Langage | Swift 6 (concurrence stricte), SwiftUI, Swift Testing |
| Monétisation | Hybride : gratuit + **AERO Pro** (abonnement mensuel/annuel **ou** achat à vie), StoreKit 2 |

## Démarrer

Prérequis : un Mac avec **Xcode 26** et [XcodeGen](https://github.com/yonaskolb/XcodeGen).

```bash
brew install xcodegen
xcodegen generate          # crée AeroFiles.xcodeproj à partir de project.yml
open AeroFiles.xcodeproj   # puis ⌘R sur un simulateur iPhone ou iPad
```

Tests du cœur métier (sans simulateur, aussi sous Linux) :

```bash
cd Packages/AeroKit && swift test     # 35 tests Swift Testing
```

En build *Debug*, un contenu de démonstration est créé dans le dossier Documents de l'app
(`DemoContent.swift`) pour tester l'explorateur, les catégories et la détection de doublons.

## Architecture

```
AeroFiles/                      App SwiftUI (iOS 26)
├── App/                        Point d'entrée, RootView (TabView adaptable), état global
│   ├── AppModel.swift          Emplacements autorisés (bookmarks), onglets, panneaux, presse-papiers, analyse
│   ├── PaneModel.swift         État d'un onglet / panneau : historique, tri, filtres, vue, sélection
│   └── OperationCenter.swift   File d'attente séquentielle, progression, conflits, annulation
├── DesignSystem/               Palette Aero, fond « aurore », modificateurs aeroGlass / aeroPanel, icônes
├── Features/
│   ├── Home/                   Tableau de bord stockage, catégories, analyse rapide, emplacements
│   ├── Explorer/               Onglets, fil d'Ariane, liste/grille, tri, filtres, menu contextuel, propriétés
│   ├── DualPane/               Double panneau (côte à côte sur iPad, empilé sur iPhone) + transferts
│   ├── Categories/             Regroupement transversal par type
│   ├── Cleaning/               Gros fichiers, doublons exacts, fichiers anciens — confirmation explicite
│   ├── Search/                 Recherche globale par nom/extension + catégories, recherches récentes
│   ├── Operations/             File des opérations, feuille de conflit
│   ├── Documents/              Routage d'ouverture, lecteur PDF (PDFKit), outils PDF, contenu d'archive
│   ├── Storage/                Carte du stockage (treemap interactive)
│   ├── Organize/               Favoris, Drop Zone, Historique (AERO Timeline)
│   ├── Vault/                  AERO Vault : Keychain + Face ID, modèle, écrans
│   └── Settings/               AERO Pro, confidentialité, emplacements
└── Store/ProStore.swift        StoreKit 2 (produits, achat, restauration, droits)

Packages/AeroKit/               Cœur métier Swift pur (aucune dépendance UI), testé
├── Models/                     FileItem, FileCategory, SortOptions, FileFilter
├── Navigation/                 NavigationHistory (retour / avance / parent / fil d'Ariane)
├── Operations/                 FileOperationEngine (actor) : copie, déplacement, suppression, duplication, ZIP
├── Archives/                   ArchiveService (ZIPFoundation) : lister, compresser, extraire
├── Storage/                    Treemap squarifiée, SizeNode (tailles récursives)
├── History/                    OperationLogStore (historique persistant JSON)
├── Vault/                      VaultCipher (format chiffré par blocs), VaultStore (coffre)
└── Services/                   FileSystemService (NSFileCoordinator), bookmarks, favoris, StorageScanner, DuplicateFinder
```

### Correspondance avec le cahier des charges (MVP – P0)

| Exigence | Implémentation |
|---|---|
| Accueil | `HomeView` : anneau de stockage appareil **et** volume analysé par AERO, distingués (§6) |
| Explorateur local + emplacements autorisés | Dossier Documents de l'app + dossiers choisis via `fileImporter` (iCloud Drive, fournisseurs, USB-C), persistés en bookmarks |
| Vues liste / grille, tri, filtres | `ExplorerPaneView`, `PaneHeaderView`, `FilterSheet` |
| Navigation, fil d'Ariane, retour/avance | `NavigationHistory` |
| Sélection multiple, par critères, actions groupées | `SelectionActionBar`, menu « Sélectionner par critère » |
| Copier / couper / coller / renommer / dupliquer / supprimer | Presse-papiers AERO + `FileOperationEngine` |
| Onglets | `ExplorerTabsView` — chaque onglet garde son emplacement et son historique |
| Double panneau | `DualPaneView` : copier/déplacer vers l'autre panneau, inverser, synchroniser |
| File d'opérations | `OperationCenter` : en attente / en cours / terminée / erreur / annulée, conflits (remplacer, conserver les deux, ignorer, appliquer à tous) |
| Catégories de base | `CategoriesView` |
| Aperçu compatible | Quick Look (`quickLookPreview`) + partage iOS (`ShareLink`) |
| Glisser-déposer | `draggable` / `dropDestination` sur dossiers et panneaux |
| Accessibilité | VoiceOver (libellés, traits), Dynamic Type (polices système), *Réduire les animations* (fond figé), *Réduire la transparence* (repli opaque) |

### V1 – P1 (livrée)

| Exigence | Implémentation |
|---|---|
| Analyse du stockage accessible, gros fichiers, doublons exacts | `StorageScanner`, `DuplicateFinder` (taille puis SHA-256 par blocs) |
| Treemap | `StorageMapView` : tuiles proportionnelles, navigation dans les dossiers, légende, ouverture des fichiers |
| Nettoyage guidé | `CleaningView` : seuils configurables, confirmation listant chaque élément, espace libéré journalisé |
| Archives | Compresser (un ou plusieurs éléments → `.zip`), voir le contenu **avant** extraction, extraire sans écraser |
| PDF | Lecteur PDFKit : miniatures, n° de page, recherche avec résultats surlignés, surlignage annotable, extraction de pages, fusion de plusieurs PDF |
| Propriétés avancées | Taille récursive des dossiers, dates, emplacement |
| Favoris | Dossiers et fichiers épinglés (bookmarks) : accueil, menu des emplacements, menu contextuel |
| Drop Zone | Zone de préparation multi-dossiers (menu contextuel, glisser-déposer) puis copie/déplacement groupé |
| Historique des opérations | AERO Timeline persistant, groupé par jour, total d'espace libéré par les nettoyages |

### AERO Vault (V2 – livré en avance)

| Exigence (§9) | Implémentation |
|---|---|
| Espace privé interne | `Application Support/AeroFiles/Vault` : invisible dans l'app Fichiers, exclu des sauvegardes |
| Face ID / Touch ID ou code de secours | `LAPolicy.deviceOwnerAuthentication` (biométrie, repli sur le code de l'appareil) |
| Chiffrement au repos | AES-256-GCM par blocs de 1 Mo ; clé par fichier dérivée par HKDF-SHA256 ; index et bloc final authentifiés (modification, inversion, troncature détectées) ; **noms de fichiers chiffrés** dans un manifeste ; protection des données iOS `.complete` en plus |
| Gestion prudente des clés | Clé maîtresse 256 bits générée sur l'appareil, Keychain `WhenPasscodeSetThisDeviceOnly` + `.userPresence` : jamais synchronisée, illisible sans authentification |
| Verrouillage automatique | À la mise en arrière-plan + après inactivité (arrière-plan seul / 1 / 5 / 15 min) ; copies d'aperçu effacées ; contenu masqué dans le sélecteur d'apps |
| Export avec confirmation | Copie déchiffrée vers un emplacement choisi, avertissement de perte de protection |

Entrées : bouton « + » du Vault (sélecteur iOS), « Déplacer dans le Vault » dans l'explorateur (élément ou sélection).
Les dossiers sont archivés en ZIP avant chiffrement. L'original n'est supprimé qu'**après** un chiffrement réussi.

⚠️ Conséquence assumée du choix « clé sur cet appareil uniquement » : si le code de l'appareil est supprimé,
ou après restauration sur un autre iPhone, le coffre devient illisible. L'app le détecte et propose de le réinitialiser.

Ouverture des fichiers : PDF → lecteur AERO, ZIP → contenu de l'archive, autres formats → Quick Look.

### Choix de design

- **Liquid Glass pour les contrôles, verre dépoli pour le contenu.** Apple réserve Liquid Glass à la couche de
  navigation/contrôles ; les listes utilisent `aeroPanel()` (matériau teinté vert + reflet Vista), plus lisible.
- **Mode sombre imposé** pour retrouver l'ambiance des maquettes (option clair/sombre envisageable plus tard).
- Typographie système (SF Pro) et SF Symbols, pour rester natif et accessible.

## Options proposées pour la suite

Recommandation marquée ★.

**1. Ordre de développement après le Vault**
- ★ A. Workspace & sessions + dossiers intelligents (recherches enregistrées).
- B. Cloud / réseau (voir point 3).
- C. OCR + recherche dans le contenu (Vision + index SwiftData).

**Vault — évolutions possibles**
- ★ Clé de secours : phrase de récupération affichée une fois, pour survivre à un changement d'appareil.
- Code propre au Vault (distinct du code de l'iPhone) ; sous-dossiers dans le coffre ; leurre « coffre vide ».
- Réserver le Vault à AERO Pro, ou offrir 10 éléments en version gratuite.

**2. Archives** — retenu : ZIP via [ZIPFoundation](https://github.com/weichsel/ZIPFoundation) (MIT).
RAR/7z via libarchive restent possibles plus tard.

**3. Connecteurs réseau / cloud**
- ★ A. S'appuyer d'abord sur les *File Providers* déjà visibles dans Fichiers (iCloud Drive, Google Drive, OneDrive installés) via le sélecteur — zéro SDK.
- B. Connecteurs intégrés (SDK officiels + OAuth) pour la copie inter-fournisseurs en arrière-plan.
- C. SMB/WebDAV natifs (bibliothèque SMB tierce ; WebDAV faisable en `URLSession`).

**4. AERO Intelligence**
- ★ A. 100 % local : *Foundation Models* d'Apple (iOS 26, Apple Intelligence) + Vision (OCR) + NaturalLanguage.
- B. Mixte : local par défaut, cloud optionnel avec consentement explicite.

**5. Recherche dans le contenu / indexation**
- ★ A. Index SwiftData local, incrémental, avec texte extrait par PDFKit/Vision.
- B. Core Spotlight en plus, pour retrouver les fichiers AERO depuis la recherche iOS.

**6. Tarification indicative (hybride)**
- ★ 2,99 €/mois · 19,99 €/an · 39,99 € à vie ; gratuit : explorateur, onglets, double panneau, catégories.

## Points d'attention

- **Marque Windows** : l'icône de l'app a été redessinée **sans le logo Windows** (dossiers vitrés + orbite lumineuse).
  Les visuels marketing d'origine contiennent encore ce logo et ne doivent pas être utilisés pour l'App Store.
- **Limites iOS** (§10) : pas d'accès au système de fichiers complet ni aux caches des autres apps ; l'app le dit
  explicitement dans l'écran Nettoyage.
- **Progression** : la copie d'un gros fichier unique avance par élément (pas octet par octet) ; un suivi fin
  pourra utiliser une copie par blocs ou `NSFileCoordinator` + `Progress`.
- Icône : `docs/icon/icon.html` (SVG source) → `node docs/icon/render.js` régénère les 3 variantes 1024 × 1024.

## Publication sur l'App Store

| Élément | Fichier |
|---|---|
| Icône (claire, sombre, teintée) | `AeroFiles/Resources/Assets.xcassets/AppIcon.appiconset/` |
| Site d'assistance + politique de confidentialité (FR/EN) | `docs/site/` (statique, à héberger) |
| Fiche App Store FR/EN, confidentialité, âge, notes pour Apple, achats, liste de contrôle | `docs/app-store/fiche-app-store.md` |
| Liens légaux dans l'app | `AeroFiles/App/AppLinks.swift` (URL à remplacer) |

Les textes de la fiche sont dans `docs/app-store/fields.py` : `python3 fields.py` vérifie les limites de caractères,
`python3 build.py` régénère la fiche.

## Licence

GPL-3.0 — voir `LICENSE`.

## Version Android (`android/`)

Application Kotlin + Jetpack Compose, au style Aero assumé : fenêtres en verre teinté (9 couleurs au choix),
boutons ronds Précédent/Suivant, barre d'adresse à segments, barre de commandes sombre (Organiser, Affichages),
volet des détails, barre des tâches avec bouton Démarrer, menu Démarrer, fond « aurore ».

- **Accès** : « Accès à tous les fichiers » (Android 11+) ; l'app s'ouvre directement à la racine du stockage interne.
- **Fonctions** : navigation multi-fenêtres, affichages Détails / Mosaïques / Grandes icônes / Très grandes icônes,
  tri, recherche, nouveau dossier, renommer, copier/couper/coller (« - Copie »), supprimer, propriétés,
  ouvrir/partager avec les autres apps, cartes SD, fichiers cachés, extensions.
- **Build** : chaque push lance `.github/workflows/android-build.yml`, qui produit l'APK (artefact `AeroFiles-android-apk`)
  et les captures de `docs/screenshots-android/` (Robolectric + Roborazzi, `./gradlew testDebugUnitTest`).
- **Signature** : `android/app/aero-debug.keystore` est une clé de test publique (mot de passe `android`) ;
  il faudra une vraie clé, gardée secrète, pour le Play Store.

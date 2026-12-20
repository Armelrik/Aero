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

Tests du cœur métier (sans simulateur) :

```bash
cd Packages/AeroKit && swift test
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
│   ├── Operations/             Journal des opérations, feuille de conflit
│   └── Settings/               AERO Pro, confidentialité, emplacements
└── Store/ProStore.swift        StoreKit 2 (produits, achat, restauration, droits)

Packages/AeroKit/               Cœur métier Swift pur (aucune dépendance UI), testé
├── Models/                     FileItem, FileCategory, SortOptions, FileFilter
├── Navigation/                 NavigationHistory (retour / avance / parent / fil d'Ariane)
├── Operations/                 FileOperationEngine (actor) : copie, déplacement, suppression, duplication
└── Services/                   FileSystemService (NSFileCoordinator), bookmarks, StorageScanner, DuplicateFinder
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

En avance sur la V1 : gros fichiers, doublons exacts (SHA-256 par blocs, regroupement par taille d'abord),
nettoyage guidé, propriétés.

### Choix de design

- **Liquid Glass pour les contrôles, verre dépoli pour le contenu.** Apple réserve Liquid Glass à la couche de
  navigation/contrôles ; les listes utilisent `aeroPanel()` (matériau teinté vert + reflet Vista), plus lisible.
- **Mode sombre imposé** pour retrouver l'ambiance des maquettes (option clair/sombre envisageable plus tard).
- Typographie système (SF Pro) et SF Symbols, pour rester natif et accessible.

## Options proposées pour la suite

Recommandation marquée ★.

**1. Ordre de développement après le MVP**
- ★ A. V1 « Stockage » : treemap interactive, archives ZIP (création/extraction), lecteur PDF (PDFKit), favoris, Drop Zone, historique.
- B. Cloud d'abord (Google Drive / OneDrive / Dropbox via SDK officiels).
- C. Vault d'abord (CryptoKit AES-GCM + Face ID via LocalAuthentication, clé dans le Keychain).

**2. Archives**
- ★ A. ZIP uniquement via [ZIPFoundation](https://github.com/weichsel/ZIPFoundation) (MIT, Swift pur).
- B. ZIP + RAR/7z via libarchive (plus de formats, licence et taille à évaluer).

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

- **Marque Windows** : le logo à quatre couleurs de Windows présent sur les visuels et l'icône est une marque de
  Microsoft. Il doit être retiré de l'icône et des captures App Store (risque de rejet, règle 5.2 de l'App Review).
  L'expression « inspiré de Windows Vista » dans la description est également à éviter : préférer « esthétique Aero ».
- **Limites iOS** (§10) : pas d'accès au système de fichiers complet ni aux caches des autres apps ; l'app le dit
  explicitement dans l'écran Nettoyage.
- **Progression** : la copie d'un gros fichier unique avance par élément (pas octet par octet) ; un suivi fin
  pourra utiliser une copie par blocs ou `NSFileCoordinator` + `Progress`.
- L'icône d'app (`AppIcon`, 1024 × 1024, variantes clair/sombre/teintée) reste à fournir.

## Licence

GPL-3.0 — voir `LICENSE`.

# Fiche App Store – AERO Files

> Généré par `python3 build.py` à partir de `fields.py` (les limites de caractères y sont vérifiées).


## Informations générales

| Champ | Valeur |
|---|---|
| Catégorie principale | Utilitaires |
| Catégorie secondaire | Productivité |
| Langue principale | Français (France) ; localisation Anglais (États-Unis) |
| URL d'assistance | `[URL]/index.html` (page `docs/site/index.html`) |
| URL de confidentialité | `[URL]/confidentialite.html` (anglais : `privacy.html`) |
| Copyright | `2026 [Nom de l'éditeur]` |
| Appareils | iPhone et iPad, iOS / iPadOS 26 ou version ultérieure |

## Confidentialité de l'app (App Store Connect › Confidentialité de l'app)

Réponse : **« Aucune donnée collectée »** (*Data Not Collected*).
Justification vérifiée dans le code : aucun appel réseau, aucun SDK d'analyse ou de publicité ; préférences, historique
et Vault restent sur l'appareil ; Face ID passe par iOS (l'app ne reçoit qu'un succès / échec) ; les achats sont gérés par Apple.
Les rapports de plantage transmis par Apple (si l'utilisateur l'a accepté) n'entrent pas dans la déclaration.

Le manifeste `PrivacyInfo.xcprivacy` déclare l'usage des dates de fichiers, de l'espace disque et des préférences, avec les justifications requises.

## Classification par âge

Toutes les réponses du questionnaire : **Aucun / Non** → **4+**.
(Pas de navigateur web non filtré, pas de contenu généré par d'autres utilisateurs, pas de messagerie.)

## Conformité export (chiffrement)

`ITSAppUsesNonExemptEncryption = NO` dans Info.plist. Le chiffrement (CryptoKit, AES-256-GCM) sert uniquement à protéger
les fichiers de l'utilisateur sur l'appareil. **À confirmer** lors de la première soumission : répondre au questionnaire
d'App Store Connect ; selon la réponse, un rapport annuel d'auto-classification peut être demandé (réglementation américaine).

## Notes pour l'équipe de vérification d'Apple (App Review)

```text
AERO Files is a file manager. No account or login is required.

- Demo content: the app only shows files in its own Documents folder and in folders the user picks
  with the system document picker (Home › "Ajouter un dossier"). Please add a few files via the Files
  app (On My iPhone › AERO Files) or pick an iCloud Drive folder to test browsing, tabs and dual pane.
- AERO Vault (Home › Vault): requires a device passcode. Face ID / passcode is requested by iOS;
  files are encrypted on device with CryptoKit. No data leaves the device.
- Storage clean-up only lists files in user-authorized locations and always asks for explicit
  confirmation before deleting. The app does not claim to clean other apps' caches.
- In-app purchases: AERO Pro (monthly, yearly, lifetime). "Restaurer les achats" is in Settings.
```

## Captures d'écran à fournir

Apple exige des captures **de l'app réelle**, prises dans le simulateur ou sur un appareil (les rendus de `docs/screenshots`
ne servent qu'à la maquette).

| Format | Taille (portrait) | Appareil de capture conseillé |
|---|---|---|
| iPhone 6,9" (obligatoire) | 1320 × 2868 | iPhone 17 Pro Max (simulateur) |
| iPad 13" (obligatoire, app iPad) | 2064 × 2752 | iPad Pro 13" (simulateur) |

Ordre suggéré (3 à 10 captures) : 1. Accueil · 2. Double panneau · 3. Carte du stockage · 4. Nettoyage ·
5. Lecteur PDF · 6. AERO Vault · 7. Catégories. Légendes courtes, par exemple « Deux dossiers, un geste »,
« Voyez ce qui prend de la place », « Vos fichiers privés, chiffrés ».

## Achats intégrés à créer

| Référence | Identifiant produit | Type | Prix indicatif |
|---|---|---|---|
| AERO Pro mensuel | `com.aerofiles.pro.monthly` | Abonnement auto-renouvelable (groupe « AERO Pro ») | 2,99 € |
| AERO Pro annuel | `com.aerofiles.pro.yearly` | Abonnement auto-renouvelable (même groupe) | 19,99 € |
| AERO Pro à vie | `com.aerofiles.pro.lifetime` | Non consommable | 39,99 € |

Chaque achat nécessite un nom, une description et une capture de l'écran d'achat (Réglages › AERO Pro).

## Liste de contrôle avant soumission

- [ ] Remplacer les champs `[…]` : éditeur, adresse, e-mails, URL, liste des fonctions Pro
- [ ] Mettre en ligne `docs/site` (GitHub Pages, Vercel…) et reporter les URL dans la fiche et dans l'app
- [ ] Décider des fonctions réservées à AERO Pro **et** les bloquer dans le code (la description doit correspondre)
- [ ] Ajouter un écran d'abonnement conforme (prix, durée, renouvellement, liens Conditions et Confidentialité)
- [ ] Renseigner `DEVELOPMENT_TEAM` et le Bundle ID définitif dans `project.yml`
- [ ] Premier build Xcode, tests sur appareil réel (Face ID, clé USB, iCloud Drive)
- [ ] Captures réelles iPhone 6,9" et iPad 13"
- [ ] Vérifier la disponibilité du nom « AERO Files » dans App Store Connect et l'absence de conflit de marque

## Textes – Français

### Nom (10/30)

```text
AERO Files
```

### Sous-titre (30/30)

```text
Explorateur de fichiers avancé
```

### Texte promotionnel (137/170)

```text
Onglets, double panneau, carte du stockage et coffre chiffré par Face ID : gérez vos fichiers sur iPhone et iPad comme sur un ordinateur.
```

### Mots-clés (99/100)

```text
gestionnaire,dossier,zip,pdf,coffre,doublons,stockage,nettoyage,usb,icloud,onglets,archive,document
```

### Description (2521/4000)

```text
Prenez le contrôle de vos fichiers sur iPhone et iPad.

AERO Files est un gestionnaire de fichiers complet, pensé comme un explorateur de bureau, avec une interface vitrée vert émeraude, fluide et lisible.

EXPLORATEUR AVANCÉ
• Onglets : chaque onglet garde son dossier et son historique
• Double panneau : copiez ou déplacez d'un dossier à l'autre en un geste
• Fil d'Ariane cliquable, retour et avance, vues liste et grille
• Tri par nom, type, taille ou date ; filtres combinables
• Sélection multiple et sélection par critère (tous les PDF, fichiers de plus de 100 Mo…)
• Copier, couper, coller, dupliquer, renommer, glisser-déposer
• File d'opérations avec progression, annulation et gestion des conflits

TOUS VOS EMPLACEMENTS
• Fichiers de l'app, iCloud Drive et apps compatibles avec Fichiers
• Clés USB et disques externes compatibles
• Favoris et Drop Zone pour rassembler des fichiers de plusieurs dossiers

COMPRENDRE ET LIBÉRER L'ESPACE
• Catégories : documents, images, vidéos, audio, archives, développement
• Carte du stockage interactive : repérez d'un coup d'œil ce qui prend de la place
• Gros fichiers, doublons exacts, fichiers anciens
• Nettoyage guidé : rien n'est supprimé sans votre confirmation, élément par élément
• Historique des opérations et de l'espace libéré

DOCUMENTS ET ARCHIVES
• Aperçu des formats pris en charge par iOS
• Lecteur PDF : miniatures, recherche, surlignage, extraction et fusion de pages
• Archives ZIP : création, aperçu du contenu, extraction

AERO VAULT, VOTRE COFFRE PRIVÉ
• Fichiers et noms chiffrés en AES-256 sur l'appareil
• Déverrouillage par Face ID, Touch ID ou code
• Verrouillage automatique en arrière-plan et après inactivité

CONFIDENTIALITÉ
Aucun compte, aucune publicité, aucun traçage. Vos fichiers ne quittent jamais votre appareil.

TRANSPARENT SUR LES LIMITES D'iOS
iOS protège chaque application : AERO accède uniquement aux emplacements que vous autorisez et ne peut pas vider le cache des autres apps. L'espace analysé par AERO est toujours distingué de l'espace total de l'appareil.

AERO PRO
Les fonctions avancées [À CONFIRMER : Nettoyage avancé, Vault…] sont proposées avec AERO Pro, en abonnement mensuel ou annuel, ou en achat unique à vie. L'abonnement se renouvelle automatiquement sauf résiliation au moins 24 h avant la fin de la période, depuis les réglages de votre compte Apple.

Conditions d'utilisation : https://www.apple.com/legal/internet-services/itunes/dev/stdeula/
Confidentialité : [URL de la politique de confidentialité]
```

### Nouveautés (192/4000)

```text
Première version d'AERO Files :
• Explorateur à onglets et double panneau
• Carte du stockage, gros fichiers et doublons
• Lecteur PDF et archives ZIP
• AERO Vault chiffré, protégé par Face ID
```

## Texts – English (U.S.)

### Nom (10/30)

```text
AERO Files
```

### Sous-titre (21/30)

```text
Advanced file manager
```

### Texte promotionnel (121/170)

```text
Tabs, dual pane, storage map and a Face ID-protected encrypted vault: manage files on iPhone and iPad like on a computer.
```

### Mots-clés (97/100)

```text
explorer,folder,zip,pdf,vault,duplicate,storage,cleaner,usb,icloud,tabs,browser,archive,documents
```

### Description (2112/4000)

```text
Take control of your files on iPhone and iPad.

AERO Files is a full-featured file manager designed like a desktop explorer, with a fluid, readable emerald-glass interface.

ADVANCED EXPLORER
• Tabs that each keep their folder and history
• Dual pane: copy or move between two folders in one tap
• Clickable path bar, back and forward, list and grid views
• Sort by name, type, size or date; combinable filters
• Multi-select and select by rule (all PDFs, files over 100 MB…)
• Copy, cut, paste, duplicate, rename, drag and drop
• Operations queue with progress, cancel and conflict handling

ALL YOUR LOCATIONS
• App files, iCloud Drive and apps that work with Files
• Compatible USB drives and external disks
• Favorites and a Drop Zone to gather files from several folders

UNDERSTAND AND FREE UP SPACE
• Categories: documents, images, videos, audio, archives, code
• Interactive storage map to spot what takes up space
• Large files, exact duplicates, old files
• Guided clean-up: nothing is deleted without your confirmation
• History of operations and space freed

DOCUMENTS AND ARCHIVES
• Preview of every format iOS supports
• PDF reader: thumbnails, search, highlights, page extraction and merging
• ZIP archives: create, preview contents, extract

AERO VAULT, YOUR PRIVATE SAFE
• Files and names encrypted with AES-256 on device
• Unlock with Face ID, Touch ID or passcode
• Auto-lock in background and after inactivity

PRIVACY
No account, no ads, no tracking. Your files never leave your device.

HONEST ABOUT iOS LIMITS
iOS sandboxes every app: AERO only accesses the locations you allow and cannot clear other apps' caches. Space analysed by AERO is always shown separately from total device storage.

AERO PRO
Advanced features [TO CONFIRM: advanced clean-up, Vault…] come with AERO Pro, as a monthly or yearly subscription or a one-time lifetime purchase. Subscriptions renew automatically unless cancelled at least 24 hours before the end of the period in your Apple Account settings.

Terms of Use: https://www.apple.com/legal/internet-services/itunes/dev/stdeula/
Privacy: [privacy policy URL]
```

### Nouveautés (168/4000)

```text
First release of AERO Files:
• Tabbed explorer and dual pane
• Storage map, large files and duplicates
• PDF reader and ZIP archives
• Encrypted AERO Vault with Face ID
```

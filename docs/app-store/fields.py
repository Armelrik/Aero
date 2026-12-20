# Champs de la fiche App Store (source unique) + vérification des limites d'App Store Connect.
LIMITS = {"name": 30, "subtitle": 30, "promo": 170, "keywords": 100, "description": 4000, "whats_new": 4000}

FR = {
"name": "AERO Files",
"subtitle": "Explorateur de fichiers avancé",
"promo": "Onglets, double panneau, carte du stockage et coffre chiffré par Face ID : gérez vos fichiers sur iPhone et iPad comme sur un ordinateur.",
"keywords": "gestionnaire,dossier,zip,pdf,coffre,doublons,stockage,nettoyage,usb,icloud,onglets,archive,document",
"description": """Prenez le contrôle de vos fichiers sur iPhone et iPad.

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
Confidentialité : [URL de la politique de confidentialité]""",
"whats_new": """Première version d'AERO Files :
• Explorateur à onglets et double panneau
• Carte du stockage, gros fichiers et doublons
• Lecteur PDF et archives ZIP
• AERO Vault chiffré, protégé par Face ID""",
}

EN = {
"name": "AERO Files",
"subtitle": "Advanced file manager",
"promo": "Tabs, dual pane, storage map and a Face ID-protected encrypted vault: manage files on iPhone and iPad like on a computer.",
"keywords": "explorer,folder,zip,pdf,vault,duplicate,storage,cleaner,usb,icloud,tabs,browser,archive,documents",
"description": """Take control of your files on iPhone and iPad.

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
Privacy: [privacy policy URL]""",
"whats_new": """First release of AERO Files:
• Tabbed explorer and dual pane
• Storage map, large files and duplicates
• PDF reader and ZIP archives
• Encrypted AERO Vault with Face ID""",
}

if __name__ == "__main__":
    ok = True
    for lang, data in (("FR", FR), ("EN", EN)):
        for key, limit in LIMITS.items():
            n = len(data[key])
            flag = "OK " if n <= limit else "TROP LONG"
            ok &= n <= limit
            print(f"{lang} {key:12} {n:5}/{limit:<5} {flag}")
        kw = data["keywords"]
        assert ", " not in kw, "mots-clés : pas d'espace après les virgules"
        name_words = set(data["name"].lower().split())
        dup = [w for w in kw.split(",") if w in name_words]
        print(f"{lang} mots-clés répétant le nom : {dup or 'aucun'}")
    raise SystemExit(0 if ok else 1)

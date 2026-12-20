"""Génère fiche-app-store.md à partir de fields.py (python3 build.py)."""
from fields import FR, EN, LIMITS

def block(data, title):
    out = [f"## {title}\n"]
    labels = {"name": "Nom", "subtitle": "Sous-titre", "promo": "Texte promotionnel",
              "keywords": "Mots-clés", "description": "Description", "whats_new": "Nouveautés"}
    for key, label in labels.items():
        out.append(f"### {label} ({len(data[key])}/{LIMITS[key]})\n\n```text\n{data[key]}\n```\n")
    return "\n".join(out)

STATIC = """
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
"""

doc = ["# Fiche App Store – AERO Files\n",
       "> Généré par `python3 build.py` à partir de `fields.py` (les limites de caractères y sont vérifiées).\n",
       STATIC, block(FR, "Textes – Français"), block(EN, "Texts – English (U.S.)")]
open("fiche-app-store.md", "w").write("\n".join(doc))
print("ok")

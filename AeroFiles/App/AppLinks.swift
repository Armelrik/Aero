import Foundation

/// Liens publics de l'app. À remplacer par les URL définitives une fois `docs/site` mis en ligne.
enum AppLinks {
    static let support = URL(string: "https://example.com/aero-files/")!            // TODO: URL d'assistance
    static let privacy = URL(string: "https://example.com/aero-files/confidentialite.html")!  // TODO: URL de confidentialité
    /// Contrat de licence standard d'Apple (EULA), accepté pour les abonnements.
    static let terms = URL(string: "https://www.apple.com/legal/internet-services/itunes/dev/stdeula/")!
}
